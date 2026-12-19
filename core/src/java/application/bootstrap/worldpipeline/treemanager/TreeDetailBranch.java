package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.util.TreeLodUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TreeDetailBranch extends BranchPackage {

    /*
     * Decides the LOD every tree is drawn at, whichever chunk, mega or macro
     * tile draws it, from the distance between its root chunk and the chunk
     * the nearest grid of its world is centred on, measured between chunks
     * the way grid slots measure theirs: in full within that grid's tree
     * detail distance, else the coarse level TreeLodUtility gives that
     * distance, drawn as its species' impostor from the grid's shared
     * level on. resolveLod() is the one place a tree's LOD is decided. The
     * anchors — every grid's world, active chunk, reach and shared level —
     * are published on the main thread the frame any of them changes and
     * read under their lock on any thread, so a tree first grown on a
     * streaming thread starts with its LOD set. A tree drawn in full keeps
     * its detail until its root lies a margin of chunks past the distance,
     * and a coarse level holds a margin of blocks past either end, so a
     * player pacing along a line never has the trees on it redrawn back and
     * forth. Every registered tree is judged again whenever the anchors
     * change and once a check besides, and each one whose LOD changed is
     * redrawn through TreeRebuildBranch alone, its old look standing until
     * the new one lands.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private TreeRegistryBranch treeRegistryBranch;
    private TreeRebuildBranch treeRebuildBranch;

    // Anchors
    private LongArrayList anchorChunks;
    private ObjectArrayList<WorldHandle> anchorWorlds;
    private IntArrayList anchorReachesSq;
    private IntArrayList anchorKeepsSq;
    private IntArrayList anchorSharedLevels;

    // Settings
    private int chunkSize;

    // Walk
    private ObjectArrayList<TreeInstance> trees;
    private float sinceCheck;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Anchors
        this.anchorChunks = new LongArrayList();
        this.anchorWorlds = new ObjectArrayList<>();
        this.anchorReachesSq = new IntArrayList();
        this.anchorKeepsSq = new IntArrayList();
        this.anchorSharedLevels = new IntArrayList();

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;

        // Walk
        this.trees = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.worldStreamManager = get(WorldStreamManager.class);
        this.treeRegistryBranch = get(TreeRegistryBranch.class);
        this.treeRebuildBranch = get(TreeRebuildBranch.class);
    }

    // Update \\

    void update(float deltaTime) {

        sinceCheck += deltaTime;

        if (!publishAnchors() && sinceCheck < WorldSetting.TREE_DETAIL_CHECK_SECONDS)
            return;

        sinceCheck = 0f;
        treeRegistryBranch.collectTrees(trees);

        for (int i = 0; i < trees.size(); i++)
            judge(trees.get(i));

        trees.clear();
    }

    private void judge(TreeInstance treeInstance) {

        int lod =
                resolveLod(treeInstance.getWorldHandle(), treeInstance.getRootChunkCoordinate(), treeInstance.getLod());

        if (lod == treeInstance.getLod())
            return;

        boolean impostor = TreeLodUtility.isImpostor(treeInstance.getTreeHandle(), treeInstance.getLod(),
                treeInstance.isAltered());

        treeInstance.setLod(lod);
        revision++;

        if (impostor && TreeLodUtility.isImpostor(treeInstance.getTreeHandle(), lod, treeInstance.isAltered()))
            return;

        treeRebuildBranch.rebuildTree(treeInstance, false);
    }

    // Anchors \\

    private boolean publishAnchors() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        synchronized (anchorChunks) {

            if (!hasChanged(grids))
                return false;

            anchorChunks.clear();
            anchorWorlds.clear();
            anchorReachesSq.clear();
            anchorKeepsSq.clear();
            anchorSharedLevels.clear();

            for (int i = 0; i < grids.size(); i++) {

                GridInstance gridInstance = grids.get(i);
                int distance = gridInstance.getTreeDetailDistance();
                int keep = distance + WorldSetting.TREE_DETAIL_KEEP_CHUNKS;

                anchorChunks.add(gridInstance.getActiveChunkCoordinate());
                anchorWorlds.add(gridInstance.getWorldHandle());
                anchorReachesSq.add(distance * distance);
                anchorKeepsSq.add(keep * keep);
                anchorSharedLevels.add(gridInstance.getTreeSharedLevel());
            }

            return true;
        }
    }

    private boolean hasChanged(ObjectArrayList<GridInstance> grids) {

        if (grids.size() != anchorChunks.size())
            return true;

        for (int i = 0; i < grids.size(); i++) {

            GridInstance gridInstance = grids.get(i);
            int distance = gridInstance.getTreeDetailDistance();

            if (gridInstance.getActiveChunkCoordinate() != anchorChunks.getLong(i)
                    || gridInstance.getWorldHandle() != anchorWorlds.get(i)
                    || distance * distance != anchorReachesSq.getInt(i)
                    || gridInstance.getTreeSharedLevel() != anchorSharedLevels.getInt(i))
                return true;
        }

        return false;
    }

    // Detail \\

    // Any thread
    void adopt(TreeInstance treeInstance) {
        treeInstance.setLod(resolveLod(treeInstance.getWorldHandle(), treeInstance.getRootChunkCoordinate(),
                WorldSetting.TREE_LOD_NONE));
    }

    // Any thread
    int resolveLod(WorldHandle worldHandle, long rootChunk, int currentLod) {
        synchronized (anchorChunks) {

            int nearest = EngineSetting.INDEX_NOT_FOUND;
            int nearestSq = Integer.MAX_VALUE;

            for (int i = 0; i < anchorChunks.size(); i++) {

                if (anchorWorlds.get(i) != worldHandle)
                    continue;

                long delta = WorldWrapUtility.unwrapToGridCoordinate(worldHandle, anchorChunks.getLong(i), rootChunk);
                int deltaX = Coordinate2Long.unpackX(delta);
                int deltaZ = Coordinate2Long.unpackY(delta);
                int distanceSq = deltaX * deltaX + deltaZ * deltaZ;

                if (distanceSq < nearestSq) {
                    nearest = i;
                    nearestSq = distanceSq;
                }
            }

            if (nearest == EngineSetting.INDEX_NOT_FOUND)
                return WorldSetting.TREE_LOD_FULL + 1;

            int sharedLevel = anchorSharedLevels.getInt(nearest);
            int currentLevel = currentLod == WorldSetting.TREE_LOD_IMPOSTOR
                    ? Math.min(sharedLevel, EngineSetting.TREE_LOD_LEVEL_COUNT - 1)
                    : currentLod;
            int reachSq = currentLevel == WorldSetting.TREE_LOD_FULL
                    ? anchorKeepsSq.getInt(nearest)
                    : anchorReachesSq.getInt(nearest);

            if (nearestSq <= reachSq)
                return WorldSetting.TREE_LOD_FULL;

            int level = TreeLodUtility.resolveLevel((float) Math.sqrt(nearestSq) * chunkSize, currentLevel);

            return TreeLodUtility.resolveLod(level, sharedLevel);
        }
    }

    // Accessible \\

    int getRevision() {
        return revision;
    }
}

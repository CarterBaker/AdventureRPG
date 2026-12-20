package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeSiteStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class TreePlacementBranch extends BranchPackage {

    /*
     * Async — finds every tree that reaches one chunk, on that chunk's own
     * worker thread. Where the world roots its wild trees, and which of them
     * stand once each keeps its room, is TreeSiteBranch's answer for every
     * root within the widest reach of the chunk; here only the trees that
     * truly reach it are kept, and of those only the ones on dry ground. The
     * registry then hands every chunk a tree reaches the same instance, grown
     * from the site's seed to the site's age and told how finely it is drawn.
     * Every tree a hand planted that
     * reaches the chunk is held for it too.
     */

    // Internal
    private TreeManager treeManager;
    private TreeRegistryBranch treeRegistryBranch;
    private TreeDetailBranch treeDetailBranch;
    private TreeSiteBranch treeSiteBranch;
    private WorldGenerationManager worldGenerationManager;
    private TreePlacementAsyncContainer treePlacementAsyncContainer;

    // Settings
    private int chunkSize;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.treePlacementAsyncContainer = create(TreePlacementAsyncContainer.class);

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
    }

    @Override
    protected void get() {

        this.treeManager = get(TreeManager.class);
        this.treeRegistryBranch = get(TreeRegistryBranch.class);
        this.treeDetailBranch = get(TreeDetailBranch.class);
        this.treeSiteBranch = get(TreeSiteBranch.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Placement \\

    TreeInstance[] placeTrees(
            WorldHandle worldHandle,
            long chunkCoordinate,
            GlobeFrameStruct globeFrameStruct,
            double currentDay) {

        TreePlacementAsyncContainer scratch = treePlacementAsyncContainer.getInstance();

        if (scratch.worldHandle != worldHandle)
            scratch.anchor2Ground.clear();

        scratch.reset();
        scratch.worldHandle = worldHandle;
        scratch.chunkOriginX = (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        scratch.chunkOriginZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;
        scratch.currentDay = currentDay;
        scratch.homeSurfacePointStruct.setHome(worldHandle, chunkCoordinate, globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns());

        int reach = (int) Math.ceil(treeManager.getMaxReachBlocks());

        treeSiteBranch.collectSites(
                scratch.homeSurfacePointStruct,
                scratch.chunkOriginX - reach,
                scratch.chunkOriginZ - reach,
                scratch.chunkOriginX + chunkSize - 1 + reach,
                scratch.chunkOriginZ + chunkSize - 1 + reach,
                scratch.sites);

        for (int i = 0; i < scratch.sites.size(); i++)
            placeTree(scratch, scratch.sites.get(i));

        placePlanted(scratch);

        return scratch.trees.toArray(new TreeInstance[0]);
    }

    // Tree \\

    private void placeTree(TreePlacementAsyncContainer scratch, TreeSiteStruct treeSiteStruct) {

        if (!reachesChunk(scratch, treeSiteStruct.getTreeHandle(), treeSiteStruct.getAnchorX(),
                treeSiteStruct.getAnchorZ()))
            return;

        int ground = probeGround(scratch, treeSiteStruct.getAnchorX(), treeSiteStruct.getAnchorZ());

        if (ground == WorldSetting.TREE_GROUND_FLOODED)
            return;

        TreeInstance treeInstance = treeRegistryBranch.acquire(treeSiteStruct.getRegistryKey());

        if (treeInstance == null)
            treeInstance = treeRegistryBranch.register(growTree(scratch, treeSiteStruct, ground + 1));

        scratch.trees.add(treeInstance);
    }

    private boolean reachesChunk(
            TreePlacementAsyncContainer scratch,
            TreeHandle treeHandle,
            long anchorX,
            long anchorZ) {

        int reach = (int) Math.ceil(treeHandle.getReachBlocks());
        long relativeX = WorldWrapUtility.wrappedBlockDeltaX(scratch.worldHandle, anchorX, scratch.chunkOriginX);
        long relativeZ = WorldWrapUtility.wrappedBlockDeltaZ(scratch.worldHandle, anchorZ, scratch.chunkOriginZ);

        return relativeX + reach >= 0 && relativeX - reach < chunkSize
                && relativeZ + reach >= 0 && relativeZ - reach < chunkSize;
    }

    private boolean holds(TreePlacementAsyncContainer scratch, long key) {

        for (int i = 0; i < scratch.trees.size(); i++)
            if (scratch.trees.get(i).getRegistryKey() == key)
                return true;

        return false;
    }

    private TreeInstance growTree(TreePlacementAsyncContainer scratch, TreeSiteStruct treeSiteStruct, int baseY) {

        TreeHandle treeHandle = treeSiteStruct.getTreeHandle();
        double plantedDay = scratch.currentDay - treeSiteStruct.getAge() * treeHandle.getGrowth().getDays();

        TreeInstance treeInstance = create(TreeInstance.class);

        treeInstance.constructor(treeHandle, scratch.worldHandle, treeSiteStruct.getAnchorX(),
                treeSiteStruct.getAnchorZ(), baseY,
                treeSiteStruct.getSeed(), plantedDay, false, scratch.currentDay);
        treeDetailBranch.adopt(treeInstance);

        return treeInstance;
    }

    // Planted \\

    private void placePlanted(TreePlacementAsyncContainer scratch) {

        treeRegistryBranch.collectPlanted(scratch.planted);

        for (int i = 0; i < scratch.planted.size(); i++) {

            TreeInstance treeInstance = scratch.planted.get(i);

            if (treeInstance.getWorldHandle() != scratch.worldHandle
                    || !reachesChunk(scratch, treeInstance.getTreeHandle(), treeInstance.getAnchorX(),
                    treeInstance.getAnchorZ())
                    || holds(scratch, treeInstance.getRegistryKey()))
                continue;

            treeRegistryBranch.hold(treeInstance);
            scratch.trees.add(treeInstance);
        }
    }

    // Ground \\

    private int probeGround(TreePlacementAsyncContainer scratch, long chartX, long chartZ) {

        SurfacePointStruct surfacePointStruct = scratch.homeSurfacePointStruct.resolve(
                chartX + WorldSetting.BLOCK_CENTER_OFFSET, chartZ + WorldSetting.BLOCK_CENTER_OFFSET);
        long anchorX = (long) Math.floor(surfacePointStruct.getCanonicalX());
        long anchorZ = (long) Math.floor(surfacePointStruct.getCanonicalZ());
        long key = Coordinate2Long.pack((int) anchorX, (int) anchorZ);
        int ground = scratch.anchor2Ground.get(key);

        if (ground != WorldSetting.TREE_GROUND_UNKNOWN)
            return ground;

        ground = worldGenerationManager.probeFlooded(scratch.worldHandle, anchorX, anchorZ)
                ? WorldSetting.TREE_GROUND_FLOODED
                : worldGenerationManager.probeGroundHeight(scratch.worldHandle, anchorX, anchorZ);

        scratch.anchor2Ground.put(key, ground);

        return ground;
    }
}

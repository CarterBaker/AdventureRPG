package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class TreePlantBranch extends BranchPackage {

    /*
     * Main thread — a seed set into the ground grows into a tree of the
     * species it names, rooted in the block above the one it was set on,
     * planted on this game day and grown from a seed of its own. The new tree
     * is registered for the session and handed to every loaded chunk its
     * species can reach, each holding it once, and the ground around it is
     * redrawn so the sapling shows at once.
     */

    // Internal
    private TreeManager treeManager;
    private TreeRegistryBranch treeRegistryBranch;
    private TreeDetailBranch treeDetailBranch;
    private TreeRebuildBranch treeRebuildBranch;
    private WorldStreamManager worldStreamManager;

    // Settings
    private int chunkSize;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
    }

    @Override
    protected void get() {

        this.treeManager = get(TreeManager.class);
        this.treeRegistryBranch = get(TreeRegistryBranch.class);
        this.treeDetailBranch = get(TreeDetailBranch.class);
        this.treeRebuildBranch = get(TreeRebuildBranch.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // Plant \\

    boolean plant(TreeHandle treeHandle, WorldHandle worldHandle, long anchorX, long anchorZ, int baseY) {

        long wrappedX = WorldWrapUtility.wrapBlockX(worldHandle, anchorX);
        long wrappedZ = WorldWrapUtility.wrapBlockZ(worldHandle, anchorZ);
        double currentDay = treeManager.getCurrentDay();
        long seed = BiomeFieldUtility.hashCell(
                worldHandle.getSeed() ^ WorldSetting.TREE_PLANTED_SEED_SALT
                        ^ Double.doubleToLongBits(currentDay),
                (int) wrappedX, (int) wrappedZ);

        TreeInstance treeInstance = create(TreeInstance.class);

        treeInstance.constructor(treeHandle, worldHandle, wrappedX, wrappedZ, baseY, seed, currentDay, true,
                currentDay);
        treeDetailBranch.adopt(treeInstance);

        if (!treeRegistryBranch.plant(treeInstance))
            return false;

        handToChunks(treeInstance);
        treeRebuildBranch.rebuildTree(treeInstance, true);

        return true;
    }

    private void handToChunks(TreeInstance treeInstance) {

        WorldHandle worldHandle = treeInstance.getWorldHandle();
        int reach = (int) Math.ceil(treeInstance.getTreeHandle().getReachBlocks());
        int firstX = (int) Math.floorDiv(treeInstance.getAnchorX() - reach, chunkSize);
        int firstZ = (int) Math.floorDiv(treeInstance.getAnchorZ() - reach, chunkSize);
        int lastX = (int) Math.floorDiv(treeInstance.getAnchorX() + reach, chunkSize);
        int lastZ = (int) Math.floorDiv(treeInstance.getAnchorZ() + reach, chunkSize);

        for (int chunkZ = firstZ; chunkZ <= lastZ; chunkZ++)
            for (int chunkX = firstX; chunkX <= lastX; chunkX++) {

                ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(
                        WorldWrapUtility.wrapAroundWorld(worldHandle, Coordinate2Long.pack(chunkX, chunkZ)));

                if (chunkInstance != null && chunkInstance.getWorldHandle() == worldHandle
                        && chunkInstance.getTreePaletteHandle().add(treeInstance))
                    treeRegistryBranch.hold(treeInstance);
            }
    }
}

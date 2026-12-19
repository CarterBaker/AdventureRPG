package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class TreeRebuildBranch extends BranchPackage {

    /*
     * Redraws a tree that changed, and only the tree: every loaded chunk
     * holding it whose columns the change reaches draws its trees again, and
     * the mega its root stands in rebuilds its stand-ins, while the ground
     * around it is never touched. A notch or a leaf knocked off redraws only
     * the chunks about it, never the whole of a great tree's reach. A change
     * that must show at once is drawn on the main thread; every other one
     * goes through the stream, the old tree standing until the new one lands,
     * and isTreeRedrawn() says when every chunk holding it has drawn it again.
     * Every redraw goes through WorldStreamManager.
     */

    // Internal
    private WorldStreamManager worldStreamManager;

    // Settings
    private int chunkSize;
    private int treeRenderDataIndex;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.treeRenderDataIndex = ChunkData.TREE_RENDER_DATA.index;
    }

    @Override
    protected void get() {
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // Rebuild \\

    void rebuildTree(TreeInstance treeInstance, boolean immediate) {

        float reach = treeInstance.getTreeHandle().getReachBlocks();

        rebuildAround(treeInstance, -reach, -reach, reach, reach, immediate);
    }

    void rebuildAround(TreeInstance treeInstance, float minX, float minZ, float maxX, float maxZ, boolean immediate) {

        float margin = WorldSetting.TREE_GEOMETRY_MARGIN_BLOCKS;
        float centerX = treeInstance.getAnchorX() + WorldSetting.TREE_ROOT_CENTER_BLOCKS;
        float centerZ = treeInstance.getAnchorZ() + WorldSetting.TREE_ROOT_CENTER_BLOCKS;
        int firstX = Math.floorDiv((int) Math.floor(centerX + minX - margin), chunkSize);
        int firstZ = Math.floorDiv((int) Math.floor(centerZ + minZ - margin), chunkSize);
        int lastX = Math.floorDiv((int) Math.floor(centerX + maxX + margin), chunkSize);
        int lastZ = Math.floorDiv((int) Math.floor(centerZ + maxZ + margin), chunkSize);

        for (int chunkZ = firstZ; chunkZ <= lastZ; chunkZ++)
            for (int chunkX = firstX; chunkX <= lastX; chunkX++) {

                ChunkInstance chunkInstance = resolveChunk(treeInstance, chunkX, chunkZ);

                if (chunkInstance != null)
                    worldStreamManager.refreshChunkTrees(chunkInstance, immediate);
            }

        worldStreamManager.refreshMegaTrees(treeInstance.getRootChunkCoordinate());
    }

    boolean isTreeRedrawn(TreeInstance treeInstance) {

        int reach = (int) Math.ceil(treeInstance.getTreeHandle().getReachBlocks());
        int firstX = (int) Math.floorDiv(treeInstance.getAnchorX() - reach, chunkSize);
        int firstZ = (int) Math.floorDiv(treeInstance.getAnchorZ() - reach, chunkSize);
        int lastX = (int) Math.floorDiv(treeInstance.getAnchorX() + reach, chunkSize);
        int lastZ = (int) Math.floorDiv(treeInstance.getAnchorZ() + reach, chunkSize);

        for (int chunkZ = firstZ; chunkZ <= lastZ; chunkZ++)
            for (int chunkX = firstX; chunkX <= lastX; chunkX++) {

                ChunkInstance chunkInstance = resolveChunk(treeInstance, chunkX, chunkZ);

                if (chunkInstance != null && !chunkInstance.getChunkDataSyncContainer().getData()[treeRenderDataIndex])
                    return false;
            }

        return true;
    }

    private ChunkInstance resolveChunk(TreeInstance treeInstance, int chunkX, int chunkZ) {

        WorldHandle worldHandle = treeInstance.getWorldHandle();
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(
                WorldWrapUtility.wrapAroundWorld(worldHandle, Coordinate2Long.pack(chunkX, chunkZ)));

        return chunkInstance != null && chunkInstance.getWorldHandle() == worldHandle
                && chunkInstance.getTreePaletteHandle().contains(treeInstance)
                ? chunkInstance
                : null;
    }
}

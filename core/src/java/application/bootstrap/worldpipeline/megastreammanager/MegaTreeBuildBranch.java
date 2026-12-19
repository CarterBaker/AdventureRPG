package application.bootstrap.worldpipeline.megastreammanager;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeModelUtility;
import application.bootstrap.geometrypipeline.dynamicpacket.DynamicPacketInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.megachunk.MegaChunkInstance;
import application.bootstrap.worldpipeline.megachunk.MegaData;
import application.bootstrap.worldpipeline.megachunk.MegaDataSyncContainer;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MegaTreeBuildBranch extends BranchPackage {

    /*
     * Async — draws every tree rooted in a mega's chunks into the mega's own
     * tree packet on the WorldStreaming thread, under the mega's lock alone:
     * each chunk's tree palette is read without a lock, and a coarse tree
     * never keeps a shape for itself. Each tree is drawn at its own LOD, the
     * one TreeDetailBranch judges it at wherever it stands, and a tree whose
     * LOD changes has its mega rebuilt through TreeRebuildBranch. A tree
     * reaching into several chunks is drawn once, by the mega its root
     * stands in. The mega's coordinate is captured when the build is
     * reserved, so a pooled mega that has since moved or lost its batch is
     * left be. Sets TREE_DATA on success.
     */

    // Internal
    private ThreadHandle threadHandle;
    private TreeManager treeManager;
    private MegaTreeAsyncContainer megaTreeAsyncContainer;

    // Settings
    private int chunkSize;
    private int batchDataIndex;
    private int treeDataIndex;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.megaTreeAsyncContainer = create(MegaTreeAsyncContainer.class);

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
    }

    @Override
    protected void get() {

        // Internal
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.WORLD_STREAMING_THREAD_NAME);
        this.treeManager = get(TreeManager.class);

        // Settings
        this.batchDataIndex = MegaData.BATCH_DATA.index;
        this.treeDataIndex = MegaData.TREE_DATA.index;
    }

    // Tree Build \\

    public void buildTrees(MegaChunkInstance megaChunkInstance) {

        MegaDataSyncContainer megaDataSyncContainer = megaChunkInstance.getMegaDataSyncContainer();
        long expectedMegaCoordinate = megaChunkInstance.getCoordinate();

        executeAsync(threadHandle, () -> {

            MegaTreeAsyncContainer threadMegaTreeAsyncContainer = megaTreeAsyncContainer.getInstance();

            try {
                megaDataSyncContainer.acquire();

                try {
                    if (megaChunkInstance.getCoordinate() == expectedMegaCoordinate
                            && megaDataSyncContainer.getData()[batchDataIndex])
                        megaDataSyncContainer.getData()[treeDataIndex] =
                                buildLocked(megaChunkInstance, threadMegaTreeAsyncContainer);
                } finally {
                    megaDataSyncContainer.release();
                }
            } finally {
                megaDataSyncContainer.endWork(WorldSetting.MEGA_WORK_TREE);
                threadMegaTreeAsyncContainer.reset();
            }
        });
    }

    private boolean buildLocked(MegaChunkInstance megaChunkInstance, MegaTreeAsyncContainer megaTreeAsyncContainer) {

        megaTreeAsyncContainer.reset();

        long megaCoordinate = megaChunkInstance.getCoordinate();
        WorldHandle worldHandle = megaChunkInstance.getWorldHandle();
        long originX = (long) Coordinate2Long.unpackX(megaCoordinate) * chunkSize;
        long originZ = (long) Coordinate2Long.unpackY(megaCoordinate) * chunkSize;
        ObjectArrayList<ChunkInstance> chunks = megaChunkInstance.getBatchedChunkList();

        for (int i = 0; i < chunks.size(); i++) {

            ChunkInstance chunkInstance = chunks.get(i);
            long chunkCoordinate = chunkInstance.getCoordinate();
            TreeInstance[] trees = chunkInstance.getTreePaletteHandle().getTrees();

            for (int t = 0; t < trees.length; t++) {

                TreeInstance treeInstance = trees[t];

                if (treeInstance.getRootChunkCoordinate() != chunkCoordinate)
                    continue;

                TreeModelUtility.emit(
                        treeInstance,
                        WorldWrapUtility.wrappedBlockDeltaX(worldHandle, treeInstance.getAnchorX(), originX)
                                + WorldSetting.TREE_ROOT_CENTER_BLOCKS,
                        WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, treeInstance.getAnchorZ(), originZ)
                                + WorldSetting.TREE_ROOT_CENTER_BLOCKS,
                        treeInstance.getLod(),
                        megaTreeAsyncContainer.treeModelStruct,
                        megaTreeAsyncContainer.bark,
                        megaTreeAsyncContainer.leaves);
            }
        }

        DynamicPacketInstance treeDynamicPacketInstance = megaChunkInstance.getTreePacketInstance();

        treeDynamicPacketInstance.beginGenerating();
        treeDynamicPacketInstance.clearModels();

        boolean success =
                treeDynamicPacketInstance.addVertices(treeManager.getBarkMaterialID(), megaTreeAsyncContainer.bark)
                && treeDynamicPacketInstance.addVertices(treeManager.getLeafMaterialID(),
                megaTreeAsyncContainer.leaves);

        if (treeDynamicPacketInstance.hasModels())
            treeDynamicPacketInstance.setReady();
        else
            treeDynamicPacketInstance.unlock();

        return success;
    }
}

package application.bootstrap.worldpipeline.chunkstreammanager;

import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkDataUtility;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridslot.GridSlotDetailLevel;
import application.bootstrap.worldpipeline.gridslot.GridSlotHandle;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worldrendermanager.RenderType;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate2Long;

public class DumpBranch extends BranchPackage {

    /*
     * Sheds one chunk stage per call, chosen by ChunkDataUtility from the
     * dependency graph, the slot's detail level and the same live signals
     * ChunkQueueManager uses, so a chunk still rendering for its unconfirmed
     * mega keeps RENDER_DATA. Item structs survive a GENERATION dump; the
     * trees the chunk held are let go with it, and handed back when it
     * generates again. Trees taken off the GPU take their built flag with
     * them, since an uploaded tree packet keeps no CPU copy to upload again.
     * World spawns are let go with the item structs, and the NPCs living at
     * them leave the world with the items.
     */

    // Internal
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private WorldRenderManager worldRenderManager;
    private TreeManager treeManager;
    private NpcManager npcManager;
    private RemainsManager remainsManager;
    private SaveManager saveManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.worldRenderManager = get(WorldRenderManager.class);
        this.treeManager = get(TreeManager.class);
        this.npcManager = get(NpcManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.saveManager = get(SaveManager.class);
    }

    // Dump \\

    public void dumpChunkData(GridInstance gridInstance, ChunkInstance chunkInstance, GridSlotHandle gridSlotHandle) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return;

        try {
            long chunkCoordinate = chunkInstance.getCoordinate();
            GridSlotDetailLevel gridSlotDetailLevel = gridSlotHandle.getDetailLevel();

            boolean coveredByMega = !gridInstance.getChunkRenderQueue().containsKey(chunkCoordinate);
            boolean needsIndividualRender = !coveredByMega
                    || !worldRenderManager.isMegaRendered(Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate));
            boolean partOfMegaBlock = coveredByMega && gridSlotDetailLevel.renderType == RenderType.BATCHED;
            long megaCoordinate = Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate);
            boolean treesDrawnIndividually = !coveredByMega
                    || (chunkDataSyncContainer.getData()[ChunkData.TREE_RENDER_DATA.index]
                            && !worldRenderManager.isMegaTreesDrawn(megaCoordinate));

            ChunkData toDumpChunkData = ChunkDataUtility.nextToDump(
                    chunkDataSyncContainer.getData(), gridSlotDetailLevel, needsIndividualRender,
                    treesDrawnIndividually,
                    partOfMegaBlock);

            if (toDumpChunkData == null)
                return;

            chunkDataSyncContainer.getData()[toDumpChunkData.index] = false;
            executeDump(chunkInstance, chunkDataSyncContainer, toDumpChunkData);
        } finally {
            chunkDataSyncContainer.release();
        }
    }

    private void executeDump(
            ChunkInstance chunkInstance,
            ChunkDataSyncContainer chunkDataSyncContainer,
            ChunkData stageChunkData) {
        switch (stageChunkData) {
            case GENERATION_DATA -> dumpGenerationData(chunkInstance);
            case BUILD_DATA -> dumpBuildData(chunkInstance);
            case RENDER_DATA -> dumpRenderData(chunkInstance);
            case TREE_DATA -> dumpTreeData(chunkInstance);
            case TREE_RENDER_DATA -> dumpTreeRenderData(chunkInstance, chunkDataSyncContainer);
            case ITEM_DATA -> dumpItemData(chunkInstance);
            case ITEM_STAND_DATA -> {
                npcManager.despawnResidents(chunkInstance.getCoordinate());
                remainsManager.foldRemains(chunkInstance);
                saveManager.foldVehicles(chunkInstance);
            }
            case ITEM_RENDER_DATA -> worldItemPlacementSystem.pullChunkFromRenderer(chunkInstance.getCoordinate());
            default -> {
            }
        }
    }

    private void dumpGenerationData(ChunkInstance chunkInstance) {

        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (SubChunkInstance subChunkInstance : subChunks)
            subChunkInstance.dumpInteriorToAir();

        treeManager.releaseTrees(chunkInstance.getTreePaletteHandle());
    }

    private void dumpBuildData(ChunkInstance chunkInstance) {

        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (SubChunkInstance subChunkInstance : subChunks)
            subChunkInstance.getQuadPacketInstance().release();
    }

    private void dumpRenderData(ChunkInstance chunkInstance) {
        worldRenderManager.removeChunkInstance(chunkInstance.getCoordinate());
    }

    private void dumpTreeData(ChunkInstance chunkInstance) {
        chunkInstance.getTreePacketInstance().clear();
    }

    private void dumpTreeRenderData(ChunkInstance chunkInstance, ChunkDataSyncContainer chunkDataSyncContainer) {

        worldRenderManager.removeChunkTrees(chunkInstance.getCoordinate());
        chunkDataSyncContainer.getData()[ChunkData.TREE_DATA.index] = false;
        dumpTreeData(chunkInstance);
    }

    private void dumpItemData(ChunkInstance chunkInstance) {

        chunkInstance.getWorldItemInstancePaletteHandle().clear();

        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (SubChunkInstance subChunkInstance : subChunks) {
            subChunkInstance.getWorldItemPaletteHandle().clear();
            subChunkInstance.clearWorldSpawns();
        }
    }
}
package application.bootstrap.worldpipeline.chunkstreammanager;

import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

public class GenerationBranch extends BranchPackage {

    /*
     * Async — generates a chunk on the WorldStreaming thread. computeColumn()
     * resolves the column once and caches it per chunk, every subchunk then
     * generates from it, SettlementManager lays the settlements and the
     * roads between them that reach it, ConstructManager stamps overlapping
     * constructs, SaveManager lays back every cell the world's saves keep
     * changed in it, TreeManager hands the chunk every tree that reaches it,
     * none on ground a settlement or road claims, and the tide
     * surface is recorded. Sets LOAD_DATA, ESSENTIAL_DATA and
     * GENERATION_DATA once the chunk is populated.
     */

    // Internal
    private ThreadHandle threadHandle;
    private WorldGenerationManager worldGenerationManager;
    private SettlementManager settlementManager;
    private ConstructManager constructManager;
    private TreeManager treeManager;
    private SaveManager saveManager;

    // Settings
    private int loadIndex;
    private int essentialIndex;
    private int generationIndex;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.WORLD_STREAMING_THREAD_NAME);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.constructManager = get(ConstructManager.class);
        this.treeManager = get(TreeManager.class);
        this.saveManager = get(SaveManager.class);

        // Settings
        this.loadIndex = ChunkData.LOAD_DATA.index;
        this.essentialIndex = ChunkData.ESSENTIAL_DATA.index;
        this.generationIndex = ChunkData.GENERATION_DATA.index;
    }

    // Generation \\

    public void getNewChunk(ChunkInstance chunkInstance) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        executeAsync(
                threadHandle,
                () -> {
                    try {
                        generateChunk(chunkInstance);
                    } finally {
                        chunkDataSyncContainer.endWork(WorldSetting.CHUNK_WORK_LOAD);
                    }
                });
    }

    // Any thread
    public void generateChunk(ChunkInstance chunkInstance) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        try {
            chunkDataSyncContainer.acquire();
            chunkDataSyncContainer.getData()[loadIndex] = true;
            populateChunk(chunkInstance, chunkDataSyncContainer);
        } finally {
            chunkDataSyncContainer.release();
        }
    }

    private void populateChunk(
            ChunkInstance chunkInstance,
            ChunkDataSyncContainer chunkDataSyncContainer) {

        boolean success = true;
        long chunkCoordinate = chunkInstance.getCoordinate();
        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        worldGenerationManager.computeColumn(
                worldHandle, chunkCoordinate, chunkInstance.getFrame(), chunkInstance.getTerrainCache());

        for (int i = 0; i < EngineSetting.WORLD_HEIGHT; i++) {
            SubChunkInstance subChunkInstance = subChunks[i];

            if (worldGenerationManager.generateSubChunk(worldHandle, chunkCoordinate, subChunkInstance))
                continue;

            success = false;
            break;
        }

        if (success) {
            settlementManager.generateSettlements(worldHandle, chunkCoordinate, chunkInstance.getFrame(), subChunks);
            constructManager.generateConstructs(worldHandle, chunkCoordinate, chunkInstance.getFrame(), subChunks);
            saveManager.applyEdits(worldHandle, chunkInstance.getFrame(), subChunks);
            saveManager.applyItems(worldHandle, chunkInstance.getFrame(), subChunks);
            treeManager.generateTrees(
                    worldHandle, chunkCoordinate, chunkInstance.getFrame(), chunkInstance.getTreePaletteHandle());
            chunkInstance.setTideSurfaceLevels(worldGenerationManager.getColumnTideSurfaceLevels(chunkCoordinate));
            chunkDataSyncContainer.getData()[essentialIndex] = true;
            chunkDataSyncContainer.getData()[generationIndex] = true;
        }
    }
}
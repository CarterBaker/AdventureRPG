package application.bootstrap.worldpipeline.chunkstreammanager;

import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import engine.root.BranchPackage;

class ItemStandBranch extends BranchPackage {

    /*
     * Main-thread stage that stands a chunk's world items, built by
     * ItemLoadBranch, in the world for everything that queries them, and
     * brings every NPC living at the chunk's world spawns into the world with
     * them. It reaches as far as the ground itself does, well past where items
     * are drawn, so whoever is seen near a player is there however far off
     * they live. Sets ITEM_STAND_DATA on success.
     */

    // Internal
    private NpcManager npcManager;
    private RemainsManager remainsManager;
    private SaveManager saveManager;

    // Settings
    private int itemStandDataIndex;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.saveManager = get(SaveManager.class);

        // Settings
        this.itemStandDataIndex = ChunkData.ITEM_STAND_DATA.index;
    }

    // Item Stand \\

    void standItems(ChunkInstance chunkInstance) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return;

        try {
            chunkInstance.getWorldItemInstancePaletteHandle().commitStage();
            chunkDataSyncContainer.getData()[itemStandDataIndex] = true;
            npcManager.spawnResidents(chunkInstance);
            remainsManager.unfoldRemains(chunkInstance);
            saveManager.unfoldVehicles(chunkInstance);
        } finally {
            chunkDataSyncContainer.release();
        }
    }
}

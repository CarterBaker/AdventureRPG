package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.SystemPackage;

public class PlacementPreviewSystem extends SystemPackage {

    /*
     * Shows this window's player what its actions would do where it aims:
     * the cell a held block piece goes into, the block a held tool breaks or
     * the ghost of a held item set down, green, red or black as the game
     * would answer. The preview is resolved each frame through
     * PlayerManager by the rules the actions run, and drawn into this
     * window's world target relative to the chunk the player stands in by
     * PlacementPreviewRenderSystem; this only resolves the window.
     */

    // Internal
    private PlayerManager playerManager;
    private PlacementPreviewRenderSystem placementPreviewRenderSystem;
    private WorldSystem worldSystem;

    // Preview
    private PlacementPreviewStruct placementPreviewStruct;

    // Internal \\

    @Override
    protected void create() {

        // Preview
        this.placementPreviewStruct = new PlacementPreviewStruct();
    }

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.placementPreviewRenderSystem = get(PlacementPreviewRenderSystem.class);
        this.worldSystem = get(WorldSystem.class);
    }

    // Update \\

    @Override
    protected void update() {
        playerManager.previewPlacementForWindow(context.getWindow().getWindowID(), placementPreviewStruct);
    }

    // Render \\

    @Override
    protected void render() {

        int windowID = context.getWindow().getWindowID();

        if (!playerManager.hasPlayerForWindow(windowID))
            return;

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);

        placementPreviewRenderSystem.pushPreview(
                placementPreviewStruct,
                playerEntityInstance.getWorldHandle(),
                playerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                worldSystem.getWorldFbo(),
                context.getWindow());
    }
}

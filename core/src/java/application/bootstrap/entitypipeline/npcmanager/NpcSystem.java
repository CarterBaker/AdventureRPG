package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.remainsmanager.RemainsRenderSystem;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.SystemPackage;

public class NpcSystem extends SystemPackage {

    /*
     * Draws the NPCs into this window's world target, placed relative to the
     * chunk this window's player stands in — the frame its camera sees the
     * world from, free camera included. All NPC drawing is NpcRenderSystem's;
     * this only resolves the window.
     */

    // Internal
    private PlayerManager playerManager;
    private NpcRenderSystem npcRenderSystem;
    private RemainsRenderSystem remainsRenderSystem;
    private WorldSystem worldSystem;

    // Shown
    private boolean shown;

    // Internal \\

    @Override
    protected void create() {
        this.shown = true;
    }

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.npcRenderSystem = get(NpcRenderSystem.class);
        this.remainsRenderSystem = get(RemainsRenderSystem.class);
        this.worldSystem = get(WorldSystem.class);
    }

    // Render \\

    @Override
    protected void render() {

        int windowID = context.getWindow().getWindowID();

        if (!shown || !playerManager.hasPlayerForWindow(windowID))
            return;

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);

        npcRenderSystem.pushResidents(
                playerEntityInstance.getWorldHandle(),
                playerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                worldSystem.getWorldFbo(),
                context.getWindow());
        remainsRenderSystem.pushRemains(
                playerEntityInstance.getWorldHandle(),
                playerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                worldSystem.getWorldFbo(),
                context.getWindow());
    }

    // Accessible \\

    public void setShown(boolean shown) {
        this.shown = shown;
    }
}

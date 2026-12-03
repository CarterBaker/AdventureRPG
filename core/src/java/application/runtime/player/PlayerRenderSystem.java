package application.runtime.player;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityRenderSystem;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.runtime.world.WorldSystem;
import engine.root.SystemPackage;

public class PlayerRenderSystem extends SystemPackage {

    /*
     * Resolves this window's player entity, camera and hidden head bone, and
     * hands them to EntityRenderSystem.pushCharacter(), which does all
     * character rendering, in the frame of the chunk the player stands in. A
     * player flying as a free camera is not drawn, nor one carried under the
     * view its main menu looks out from, nor one photo mode leaves out; in
     * photo mode the whole body is drawn, never the first-person view.
     */

    // Internal
    private PlayerManager playerManager;
    private EntityRenderSystem entityRenderSystem;
    private WorldSystem worldSystem;

    // Shown — whether this window draws its player, as an editor's layer eye leaves it out
    private boolean shown;

    // Internal \\

    @Override
    protected void create() {
        this.shown = true;
    }

    @Override
    protected void get() {
        this.playerManager = get(PlayerManager.class);
        this.entityRenderSystem = get(EntityRenderSystem.class);
        this.worldSystem = get(WorldSystem.class);
    }

    // Render \\

    @Override
    protected void render() {

        int windowID = context.getWindow().getWindowID();

        if (!shown || !playerManager.hasPlayerForWindow(windowID) || playerManager.isFreeCameraForWindow(windowID)
                || playerManager.isMenuViewForWindow(windowID) || playerManager.isPhotoPlayerHiddenForWindow(windowID))
            return;

        EntityInstance player = playerManager.getPlayerForWindow(windowID);

        FBOInstance worldFbo = worldSystem.getWorldFbo();

        entityRenderSystem.pushCharacter(
                player,
                playerManager.isFirstPerson(windowID) && !playerManager.isPhotoModeForWindow(windowID),
                player.getWorldPositionStruct().getChunkCoordinate(),
                worldFbo,
                context.getWindow());
    }

    // Accessible \\

    public void setShown(boolean shown) {
        this.shown = shown;
    }
}

package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityRenderSystem;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.SystemPackage;

public class PlayerRenderSystem extends SystemPackage {

    /*
     * Resolves this window's player entity, camera and hidden head bone, and
     * hands them to EntityRenderSystem.pushCharacter(), which does all
     * character rendering, in the frame of the chunk the player stands in. A
     * player flying as a free camera is not drawn, nor one carried under the
     * view its main menu looks out from, nor one photo mode leaves out; in
     * photo mode the whole body is drawn, never the first-person view. The head
     * is hidden whenever the camera sits at it, in first person or held there.
     */

    // Internal
    private PlayerManager playerManager;
    private EntityRenderSystem entityRenderSystem;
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

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);

        FBOInstance worldFBOInstance = worldSystem.getWorldFbo();

        entityRenderSystem.pushCharacter(
                playerEntityInstance,
                playerManager.isHeadHiddenForWindow(windowID),
                playerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                worldFBOInstance,
                context.getWindow());
    }

    // Accessible \\

    public void setShown(boolean shown) {
        this.shown = shown;
    }
}

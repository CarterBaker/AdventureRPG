package application.bootstrap.soundpipeline.soundmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class SoundListenerSystem extends SystemPackage {

    /*
     * Hears the world from this window's camera. Every frame, once the camera
     * has moved, the listener is placed at it — in the chunk the window's
     * player stands in, facing the way the camera faces — while this window
     * has focus, or while no window does, so in the editor the sounds of the
     * world are heard from the game window last clicked into; a window pinned
     * as the one heard is heard instead whatever has focus. Its own ambience,
     * music and heartbeat play while it is heard, unless it is pinned quiet. A
     * window with no player yet, as at the main menu, places nothing. A
     * window whose sound is left out, as an editor's layer eye leaves it,
     * is heard silenced while it is the one heard.
     */

    // Internal
    private SoundManager soundManager;
    private PlayerManager playerManager;
    private WindowManager windowManager;

    // Silenced
    private boolean silenced;

    // Internal \\

    @Override
    protected void get() {

        this.soundManager = get(SoundManager.class);
        this.playerManager = get(PlayerManager.class);
        this.windowManager = get(WindowManager.class);
    }

    // Update \\

    @Override
    protected void lateUpdate() {

        int windowID = context.getWindow().getWindowID();

        if (!isHeardHere())
            return;

        soundManager.setListenerSilenced(silenced);

        if (!playerManager.hasPlayerForWindow(windowID))
            return;

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);
        CameraInstance cameraInstance = playerManager.getCameraForWindow(windowID);

        soundManager.placeListener(
                playerEntityInstance.getWorldHandle(),
                playerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                cameraInstance.getPosition(),
                cameraInstance.getDirection(),
                cameraInstance.getUp());
    }

    // Accessible \\

    public void setSilenced(boolean silenced) {
        this.silenced = silenced;
    }

    public boolean isHeardHere() {

        int pinnedWindowID = soundManager.getPinnedWindowID();

        if (pinnedWindowID != EngineSetting.INDEX_NOT_FOUND)
            return pinnedWindowID == context.getWindow().getWindowID();

        WindowInstance focusedWindowInstance = windowManager.getFocusedWindow();

        return focusedWindowInstance == null || focusedWindowInstance == context.getWindow();
    }

    public boolean isAmbientHere() {
        return isHeardHere() && !(soundManager.isPinnedQuiet()
                && soundManager.getPinnedWindowID() == context.getWindow().getWindowID());
    }
}

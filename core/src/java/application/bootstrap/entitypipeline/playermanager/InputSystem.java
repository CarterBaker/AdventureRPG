package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.inputpipeline.inputmanager.InputManager;
import engine.assets.camera.CameraInstance;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

public class InputSystem extends SystemPackage {

    /*
     * Runtime input bridge for this context. Owns the context's RawInputHandle,
     * refreshed from InputManager each frame, and drives camera rotation and
     * the player's facing direction. The view turns by as much of the mouse's
     * travel as PlayerManager allows, less behind a raised guard. Movement
     * bindings are translated by
     * PlayerInputSystem inside PlayerManager.
     */

    // Internal
    private InputManager bootstrapInputManager;
    private PlayerManager playerManager;

    // Raw input
    private RawInputHandle rawInputHandle;

    // Scratch
    private Vector2 lookScratch;

    // Internal \\

    @Override
    protected void create() {

        this.rawInputHandle = create(RawInputHandle.class);
        this.lookScratch = new Vector2();
    }

    @Override
    protected void get() {

        this.bootstrapInputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
    }

    @Override
    protected void update() {

        bootstrapInputManager.writeRawInput(rawInputHandle, context.getWindow());

        int windowID = context.getWindow().getWindowID();

        if (!playerManager.hasPlayerForWindow(windowID))
            return;

        if (context.getWindow().getMenuListHandle().isInputLocked())
            return;

        updateCameraRotation(windowID);
        writeFacingDirection(windowID);
    }

    // Input \\

    private void updateCameraRotation(int windowID) {

        CameraInstance cameraInstance = playerManager.getCameraForWindow(windowID);

        if (cameraInstance == null)
            return;

        lookScratch.set(bootstrapInputManager.getMouseDelta(context.getWindow()));
        cameraInstance.setRotation(lookScratch.multiply(playerManager.getLookScaleForWindow(windowID)));
    }

    private void writeFacingDirection(int windowID) {

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);
        CameraInstance cameraInstance = playerManager.getCameraForWindow(windowID);

        if (playerEntityInstance == null || cameraInstance == null)
            return;

        EntityInputHandle entityInputHandle = playerEntityInstance.getEntityInputHandle();
        Vector3 direction = cameraInstance.getDirection();

        entityInputHandle.setFacingDirection(direction.x, direction.y, direction.z);
    }

    // Accessible \\

    public RawInputHandle getRawInputHandle() {
        return rawInputHandle;
    }
}
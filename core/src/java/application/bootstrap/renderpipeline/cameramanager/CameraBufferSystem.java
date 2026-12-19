package application.bootstrap.renderpipeline.cameramanager;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.assets.camera.CameraInstance;
import engine.assets.camera.OrthographicCameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

class CameraBufferSystem extends SystemPackage {

    /*
     * Pushes a window's perspective and orthographic camera data to the shared
     * GPU UBOs. Called by CameraManager.pushCamera() once per draw pass before
     * RenderSystem flushes. Takes the window directly — no WindowManager
     * dependency. All UBO knowledge is contained here within the camera pipeline.
     */

    // Internal
    private UBOManager uboManager;

    // UBOs
    private UBOHandle cameraDataUBOHandle;
    private UBOHandle orthoDataUBOHandle;

    // Internal \\

    @Override
    protected void get() {
        this.uboManager = get(UBOManager.class);
    }

    @Override
    protected void awake() {

        this.cameraDataUBOHandle = uboManager.getUBOHandleFromUBOName(RenderSetting.CAMERA_DATA_UBO);
        this.orthoDataUBOHandle = uboManager.getUBOHandleFromUBOName(RenderSetting.ORTHO_DATA_UBO);
    }

    // Push \\

    void pushForWindow(WindowInstance windowInstance) {

        pushPerspective(windowInstance);
        pushOrtho(windowInstance);
    }

    // Perspective \\

    private void pushPerspective(WindowInstance windowInstance) {

        CameraInstance cameraInstance = windowInstance.getActiveCamera();

        cameraDataUBOHandle.updateUniform(EngineSetting.UNIFORM_CAM_PROJECTION, cameraInstance.getProjection());
        cameraDataUBOHandle.updateUniform(EngineSetting.UNIFORM_CAM_VIEW, cameraInstance.getView());
        cameraDataUBOHandle.updateUniform(
                EngineSetting.UNIFORM_CAM_INVERSE_PROJECTION, cameraInstance.getInverseProjection());
        cameraDataUBOHandle.updateUniform(EngineSetting.UNIFORM_CAM_INVERSE_VIEW, cameraInstance.getInverseView());
        cameraDataUBOHandle.updateUniform(
                EngineSetting.UNIFORM_CAM_VIEW_PROJECTION, cameraInstance.getViewProjection());
        cameraDataUBOHandle.updateUniform(EngineSetting.UNIFORM_CAM_POSITION, cameraInstance.getPosition());
        cameraDataUBOHandle.updateUniform(EngineSetting.UNIFORM_CAM_FOV, cameraInstance.getFOV());
        cameraDataUBOHandle.updateUniform(EngineSetting.UNIFORM_CAM_VIEWPORT, cameraInstance.getViewport());
        cameraDataUBOHandle.updateUniform(EngineSetting.UNIFORM_CAM_NEAR_PLANE, cameraInstance.getNearPlane());
        cameraDataUBOHandle.updateUniform(EngineSetting.UNIFORM_CAM_FAR_PLANE, cameraInstance.getFarPlane());

        uboManager.push(cameraDataUBOHandle);
    }

    // Ortho \\

    private void pushOrtho(WindowInstance windowInstance) {

        OrthographicCameraInstance orthographicCameraInstance = windowInstance.getOrthoCamera();

        if (orthographicCameraInstance == null)
            return;

        orthoDataUBOHandle.updateUniform(
                EngineSetting.UNIFORM_ORTHO_PROJECTION, orthographicCameraInstance.getProjection());
        orthoDataUBOHandle.updateUniform(
                EngineSetting.UNIFORM_ORTHO_SCREEN_SIZE, orthographicCameraInstance.getScreenSize());

        uboManager.push(orthoDataUBOHandle);
    }
}
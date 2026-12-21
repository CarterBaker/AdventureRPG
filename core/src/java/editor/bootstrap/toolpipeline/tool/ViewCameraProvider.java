package editor.bootstrap.toolpipeline.tool;

public interface ViewCameraProvider {

    /*
     * Supplies what a context's view camera frames, the kind of view it shares
     * with the tabs stacked with it (EditorSetting.VIEW_CAMERA_SHARE_*: every
     * viewport names one, so tabs that look at the same kind of thing always
     * share one view when stacked, and none only where nothing else looks
     * alike) and the view itself. Every context that creates a
     * ViewCameraSystem implements it; tabs in separate docks always look
     * independently.
     */

    ViewCameraSubject getViewCameraSubject();

    String getViewCameraShare();

    ViewCameraStateStruct getViewCameraState();
}

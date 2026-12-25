package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.tool.ViewCameraProvider;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

public class ViewCameraBranch extends BranchPackage {

    /*
     * The view keys every 3D viewport shares, Blender's numpad: look along an axis or from behind it, turn the view a
     * step, turn it to the far side, switch between perspective and orthographic, and frame what is picked or
     * everything shown. They act on the 3D viewport worked in last, so they work from the panels beside it.
     */

    // Internal
    private ActiveWindowManager activeWindowManager;

    // Scratch
    private Vector3 middle;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.middle = new Vector3();
    }

    @Override
    protected void get() {
        this.activeWindowManager = get(ActiveWindowManager.class);
    }

    // View \\

    public void look(String axisName) {

        ViewCameraProvider viewCameraProvider = findProvider();

        if (viewCameraProvider == null)
            return;

        for (int i = 0; i < ToolSetting.VIEW_GIZMO_AXES.length; i++)
            if (ToolSetting.VIEW_GIZMO_AXES[i].equals(axisName))
                viewCameraProvider.getViewCameraState().snap(ToolSetting.VIEW_GIZMO_AXIS_VECTORS[i]);
    }

    public void turnYaw(String steps) {
        turn(Integer.parseInt(steps) * EditorMenuSetting.VIEW_CAMERA_TURN_DEGREES, 0f);
    }

    public void turnPitch(String steps) {
        turn(0f, Integer.parseInt(steps) * EditorMenuSetting.VIEW_CAMERA_TURN_DEGREES);
    }

    public void turnAround() {
        turn(EngineSetting.HALF_TURN_DEGREES, 0f);
    }

    private void turn(float yawDegrees, float pitchDegrees) {

        ViewCameraProvider viewCameraProvider = findProvider();

        if (viewCameraProvider != null)
            viewCameraProvider.getViewCameraState().turn(yawDegrees, pitchDegrees);
    }

    public void toggleOrthographic() {

        ViewCameraProvider viewCameraProvider = findProvider();

        if (viewCameraProvider != null)
            viewCameraProvider.getViewCameraState().toggleOrthographic();
    }

    public void frameAll() {

        ViewCameraProvider viewCameraProvider = findProvider();

        if (viewCameraProvider != null)
            frame(viewCameraProvider.getViewCameraState());
    }

    private void frame(ViewCameraStateStruct viewCameraStateStruct) {

        middle.set(0f, 0f, 0f);
        viewCameraStateStruct.frame(middle, 1f);
    }

    public void framePicked() {

        ViewCameraProvider viewCameraProvider = findProvider();

        if (viewCameraProvider == null)
            return;

        ViewCameraSubject viewCameraSubject = viewCameraProvider.getViewCameraSubject();
        float radius = viewCameraSubject.resolvePicked(middle);

        if (radius <= 0f) {
            frame(viewCameraProvider.getViewCameraState());
            return;
        }

        middle.subtract(
                viewCameraSubject.getCenter(EngineSetting.AXIS_X),
                viewCameraSubject.getCenter(EngineSetting.AXIS_Y),
                viewCameraSubject.getCenter(EngineSetting.AXIS_Z));
        viewCameraProvider.getViewCameraState().frame(middle, radius / viewCameraSubject.getBoundingRadius());
    }

    // Utility \\

    private ViewCameraProvider findProvider() {

        WindowInstance windowInstance =
                activeWindowManager.findRecent(ViewCameraProvider.class, ViewCameraProvider.class);

        return windowInstance != null ? (ViewCameraProvider) windowInstance.getContext() : null;
    }
}

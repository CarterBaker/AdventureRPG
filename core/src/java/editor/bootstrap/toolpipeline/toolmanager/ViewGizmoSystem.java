package editor.bootstrap.toolpipeline.toolmanager;

import java.util.Arrays;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class ViewGizmoSystem extends SystemPackage {

    /*
     * The axis gizmo in the corner of a 3D viewport, as Blender's navigation
     * gizmo and Unity's scene gizmo turn with the view: every axis a bubble
     * where it points on screen, the positive ones lettered discs joined to
     * the middle by an arm in the axis's colour, the negative ones rings; a
     * bubble clicked looks back along its axis (ViewCameraSystem.snap), or
     * along the opposite one when the view already looks that way, and its
     * middle centres the view (ViewCameraSystem.centre). Every
     * viewport that creates a ViewCameraSystem creates this beside it, after
     * the menu system that gives its window a menu target. Each bubble and
     * arm moves only when it crosses a step, to positions and lengths made
     * once, so the gizmo costs nothing while the view rests. While the view
     * camera has nothing shown to frame the gizmo is hidden with it.
     */

    // Internal
    private MenuManager menuManager;
    private ViewCameraSystem viewCameraSystem;

    // Menus
    private MenuInstance menuInstance;
    private boolean gizmoShown;

    // Steps
    private DimensionVector2Struct[] stepPositions;
    private DimensionVector2Struct[] armSizes;
    private int[] bubbleSteps;
    private int[] armSteps;
    private int[] armLengths;
    private int[] armDegrees;

    // Internal \\

    @Override
    protected void create() {

        int steps = ToolSetting.VIEW_GIZMO_STEPS;
        float middle = (steps - 1) * EngineSetting.HALF;
        float pitch = ToolSetting.VIEW_GIZMO_RADIUS_PIXELS / middle;
        int armCount = ToolSetting.VIEW_GIZMO_AXES.length / ToolSetting.VIEW_GIZMO_BUBBLES_PER_ARM;
        int lengthCount = Math.round(ToolSetting.VIEW_GIZMO_RADIUS_PIXELS) + 1;

        // Steps
        this.stepPositions = new DimensionVector2Struct[steps * steps];
        this.armSizes = new DimensionVector2Struct[lengthCount];
        this.bubbleSteps = new int[ToolSetting.VIEW_GIZMO_AXES.length];
        this.armSteps = new int[armCount];
        this.armLengths = new int[armCount];
        this.armDegrees = new int[armCount];

        for (int y = 0; y < steps; y++)
            for (int x = 0; x < steps; x++)
                stepPositions[x + y * steps] = new DimensionVector2Struct(
                        DimensionValueStruct.ofAbsolute((x - middle) * pitch),
                        DimensionValueStruct.ofAbsolute((y - middle) * pitch));

        for (int length = 0; length < lengthCount; length++)
            armSizes[length] = new DimensionVector2Struct(
                    DimensionValueStruct.ofAbsolute(length),
                    DimensionValueStruct.ofAbsolute(ToolSetting.VIEW_GIZMO_ARM_PIXELS));

        Arrays.fill(bubbleSteps, EngineSetting.INDEX_NOT_FOUND);
        Arrays.fill(armSteps, EngineSetting.INDEX_NOT_FOUND);
        Arrays.fill(armLengths, EngineSetting.INDEX_NOT_FOUND);
        Arrays.fill(armDegrees, EngineSetting.INDEX_NOT_FOUND);
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
    }

    @Override
    protected void awake() {

        this.menuInstance = menuManager.openMenu(ToolSetting.VIEW_GIZMO_MENU, context.getWindow());
        this.gizmoShown = true;
    }

    // Update \\

    @Override
    protected void update() {

        if (!showWithSubject())
            return;

        Vector3 right = viewCameraSystem.getRight();
        Vector3 up = viewCameraSystem.getUp();

        for (int i = 0; i < ToolSetting.VIEW_GIZMO_AXES.length; i++) {

            float[] axis = ToolSetting.VIEW_GIZMO_AXIS_VECTORS[i];
            float screenX = dot(axis, right);
            float screenY = dot(axis, up);

            placeBubble(i, screenX, screenY);

            if (i % ToolSetting.VIEW_GIZMO_BUBBLES_PER_ARM == 0)
                placeArm(i / ToolSetting.VIEW_GIZMO_BUBBLES_PER_ARM, screenX, screenY);
        }
    }

    private boolean showWithSubject() {

        boolean shown = viewCameraSystem.isSubjectShown();

        if (shown != gizmoShown) {

            if (shown)
                menuInstance.show();
            else
                menuInstance.hide();

            this.gizmoShown = shown;
        }

        return shown;
    }

    private void placeBubble(int axis, float screenX, float screenY) {

        int step = resolveStep(screenX, screenY);

        if (step == bubbleSteps[axis])
            return;

        ElementInstance elementInstance = menuInstance.getEntryPoint(ToolSetting.VIEW_GIZMO_ENTRY_BUBBLES + axis);

        if (elementInstance == null)
            return;

        bubbleSteps[axis] = step;
        elementInstance.setPositionOverride(stepPositions[step]);
    }

    private void placeArm(int arm, float screenX, float screenY) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(ToolSetting.VIEW_GIZMO_ENTRY_ARMS + arm);

        if (elementInstance == null)
            return;

        int step = resolveStep(screenX * EngineSetting.HALF, screenY * EngineSetting.HALF);
        int length = Math.min(
                Math.round((float) Math.sqrt(screenX * screenX + screenY * screenY)
                        * ToolSetting.VIEW_GIZMO_RADIUS_PIXELS),
                armSizes.length - 1);
        int degrees = Math.round((float) Math.toDegrees(Math.atan2(screenY, screenX)));

        if (step != armSteps[arm]) {
            armSteps[arm] = step;
            elementInstance.setPositionOverride(stepPositions[step]);
        }

        if (length != armLengths[arm]) {
            armLengths[arm] = length;
            elementInstance.setSizeOverride(armSizes[length]);
        }

        if (degrees != armDegrees[arm]) {
            armDegrees[arm] = degrees;
            elementInstance.setRotation(degrees);
        }
    }

    private int resolveStep(float x, float y) {

        int steps = ToolSetting.VIEW_GIZMO_STEPS;
        float middle = (steps - 1) * EngineSetting.HALF;
        int stepX = Math.clamp(Math.round(middle + x * middle), 0, steps - 1);
        int stepY = Math.clamp(Math.round(middle + y * middle), 0, steps - 1);

        return stepX + stepY * steps;
    }

    private float dot(float[] axis, Vector3 vector) {
        return axis[EngineSetting.AXIS_X] * vector.x + axis[EngineSetting.AXIS_Y] * vector.y
                + axis[EngineSetting.AXIS_Z] * vector.z;
    }

    // Menu Events \\

    public void view(String axisName) {

        int axis = findAxis(axisName);

        if (axis == EngineSetting.INDEX_NOT_FOUND)
            return;

        float[] vector = ToolSetting.VIEW_GIZMO_AXIS_VECTORS[axis];
        Vector3 direction = viewCameraSystem.getViewCameraState().getDirection();

        if (-dot(vector, direction) >= ToolSetting.VIEW_GIZMO_FACING_COSINE)
            vector = ToolSetting.VIEW_GIZMO_AXIS_VECTORS[axis ^ 1];

        viewCameraSystem.snap(vector);
    }

    public void centre() {
        viewCameraSystem.centre();
    }

    private int findAxis(String axisName) {

        for (int i = 0; i < ToolSetting.VIEW_GIZMO_AXES.length; i++)
            if (ToolSetting.VIEW_GIZMO_AXES[i].equals(axisName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }
}

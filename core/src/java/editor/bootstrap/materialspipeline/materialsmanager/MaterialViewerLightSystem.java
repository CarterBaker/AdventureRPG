package editor.bootstrap.materialspipeline.materialsmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class MaterialViewerLightSystem extends SystemPackage {

    /*
     * The Light tool: a press on the shape takes the light, and dragging
     * turns it about the shape, across the window turning it round the
     * world's up and along the window tilting it about the camera's right,
     * as a material preview's light is turned by hand. A press beside the
     * shape is left to the view camera.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private ToolManager toolManager;

    // Light
    private Vector3 lightDirection;

    // Drag
    private boolean dragging;
    private float dragX;
    private float dragY;

    // Scratch
    private Vector3 rayOrigin;
    private Vector3 rayDirection;

    // Internal \\

    @Override
    protected void create() {

        // Light
        this.lightDirection = new Vector3(
                MaterialsSetting.MATERIAL_VIEWER_LIGHT_DIRECTION_DEFAULT[EngineSetting.AXIS_X],
                MaterialsSetting.MATERIAL_VIEWER_LIGHT_DIRECTION_DEFAULT[EngineSetting.AXIS_Y],
                MaterialsSetting.MATERIAL_VIEWER_LIGHT_DIRECTION_DEFAULT[EngineSetting.AXIS_Z]).normalize();

        // Scratch
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.toolManager = get(ToolManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (dragging) {
            updateDrag(rawInputHandle);
            return;
        }

        if (toolManager.getTool(ToolCanvas.MATERIAL_VIEWER) != EditorTool.LIGHT
                || !editorInputSystem.isPointerActive()
                || viewCameraSystem.isDragging()
                || !editorInputSystem.isClicked(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)
                || !hitsShape(rawInputHandle.getMouseX(), rawInputHandle.getMouseY()))
            return;

        editorInputSystem.claim(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT);
        this.dragging = true;
        this.dragX = rawInputHandle.getMouseX();
        this.dragY = rawInputHandle.getMouseY();
    }

    private void updateDrag(RawInputHandle rawInputHandle) {

        if (!rawInputHandle.isButtonHeld(CharacterEditorSetting.CHARACTER_VIEW_BUTTON_SELECT)) {
            this.dragging = false;
            return;
        }

        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();
        Vector3 right = viewCameraSystem.getRight();

        turn(0f, 1f, 0f, (mouseX - dragX) * MaterialsSetting.MATERIAL_VIEWER_LIGHT_TURN_PER_PIXEL);
        turn(right.x, right.y, right.z, (dragY - mouseY) * MaterialsSetting.MATERIAL_VIEWER_LIGHT_TURN_PER_PIXEL);

        this.dragX = mouseX;
        this.dragY = mouseY;
    }

    private void turn(float ax, float ay, float az, float angle) {

        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        float x = lightDirection.x;
        float y = lightDirection.y;
        float z = lightDirection.z;
        float along = (ax * x + ay * y + az * z) * (1f - cos);

        lightDirection.set(
                x * cos + (ay * z - az * y) * sin + ax * along,
                y * cos + (az * x - ax * z) * sin + ay * along,
                z * cos + (ax * y - ay * x) * sin + az * along).normalize();
    }

    private boolean hitsShape(float mouseX, float mouseY) {

        CharacterPoseUtility.resolveRay(context.getWindow(), mouseX, mouseY, rayOrigin, rayDirection);

        float radius = GeometrySetting.SHAPE_MESH_RADIUS;
        float along = -(rayOrigin.x * rayDirection.x + rayOrigin.y * rayDirection.y + rayOrigin.z * rayDirection.z);
        float nearX = rayOrigin.x + rayDirection.x * along;
        float nearY = rayOrigin.y + rayDirection.y * along;
        float nearZ = rayOrigin.z + rayDirection.z * along;

        return along > 0f && nearX * nearX + nearY * nearY + nearZ * nearZ <= radius * radius;
    }

    // Accessible \\

    public Vector3 getLightDirection() {
        return lightDirection;
    }
}

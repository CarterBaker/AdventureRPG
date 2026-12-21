package editor.bootstrap.itemeditorpipeline.itemeditormanager;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelHitStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class ItemEditorToolSystem extends SystemPackage {

    /*
     * Casts the pointer into the active item each frame and applies the tool
     * chosen for the item on a press that lands on it, claiming the press
     * from the view camera; a press on nothing is the camera's, and so is
     * every press under Move, which only looks. Brush builds, or digs while
     * Ctrl (InvertStroke) is held, then strokes for as long as the button is
     * held, the ray handed on every frame so the stroke follows the layer it
     * began on, and ends when it is let go. Nothing is cast while the pointer is off the viewport or
     * the camera holds a drag. The last hit is kept for the cursor, and a
     * material dropped on the window is laid on what the pointer strikes.
     */

    // Internal
    private ItemEditorManager itemEditorManager;
    private SubVoxelManager subVoxelManager;
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private ShortcutManager shortcutManager;

    // Shortcuts
    private int invertStrokeShortcutID;

    // Pointer
    private SubVoxelHitStruct subVoxelHitStruct;
    private Vector3 rayOrigin;
    private Vector3 rayDirection;

    // Stroke
    private boolean stroking;

    // Internal \\

    @Override
    protected void create() {

        // Pointer
        this.subVoxelHitStruct = new SubVoxelHitStruct();
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();
    }

    @Override
    protected void get() {

        this.itemEditorManager = get(ItemEditorManager.class);
        this.subVoxelManager = get(SubVoxelManager.class);
        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.shortcutManager = get(ShortcutManager.class);
    }

    @Override
    protected void start() {
        this.invertStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                ItemEditorSetting.SHORTCUT_INVERT_STROKE);
    }

    // Update \\

    @Override
    protected void update() {

        subVoxelHitStruct.clear();

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (stroking) {
            updateStroke(rawInputHandle);
            return;
        }

        itemEditorManager.setInverted(shortcutManager.isHeld(invertStrokeShortcutID, context.getWindow()));

        if (!editorInputSystem.isPointerActive()
                || !itemEditorManager.hasActiveDocument()
                || viewCameraSystem.isDragging())
            return;

        castPointer(context.getWindow(), rawInputHandle);

        if (!itemEditorManager.isActingTool())
            return;

        if (!subVoxelHitStruct.hasHit() || !editorInputSystem.takeClick(ItemEditorSetting.BUTTON_APPLY))
            return;

        itemEditorManager.pressTool(subVoxelHitStruct);
        this.stroking = itemEditorManager.isStampTool();
    }

    private void updateStroke(RawInputHandle rawInputHandle) {

        if (!rawInputHandle.isButtonHeld(ItemEditorSetting.BUTTON_APPLY) || !itemEditorManager.hasActiveDocument()) {
            this.stroking = false;
            itemEditorManager.releaseTool();
            return;
        }

        editorInputSystem.claim(ItemEditorSetting.BUTTON_APPLY);

        if (castPointer(context.getWindow(), rawInputHandle))
            itemEditorManager.dragTool(rayOrigin, rayDirection);
    }

    // Pointer \\

    private boolean castPointer(WindowInstance windowInstance, RawInputHandle rawInputHandle) {

        float width = windowInstance.getWidth();
        float height = windowInstance.getHeight();

        if (width <= 0f || height <= 0f)
            return false;

        float ndcX = rawInputHandle.getMouseX() / width * EngineSetting.CLIP_SPACE_SPAN - 1f;
        float ndcY = rawInputHandle.getMouseY() / height * EngineSetting.CLIP_SPACE_SPAN - 1f;

        windowInstance.getActiveCamera().getPickRay(ndcX, ndcY, rayOrigin, rayDirection);
        subVoxelManager.raycast(
                itemEditorManager.getActiveDocument().getModel(), rayOrigin, rayDirection, subVoxelHitStruct);

        return true;
    }

    // Drop \\

    public boolean dropMaterial(String materialName) {

        if (!itemEditorManager.hasActiveDocument())
            return false;

        subVoxelHitStruct.clear();
        castPointer(context.getWindow(), editorInputSystem.getRawInputHandle());

        return itemEditorManager.dropMaterial(subVoxelHitStruct, materialName);
    }

    // Accessible \\

    public SubVoxelHitStruct getHit() {
        return subVoxelHitStruct;
    }
}

package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.constructeditor.ConstructEditorHitStruct;
import editor.bootstrap.constructeditorpipeline.constructeditor.VoxelPreviewPlacementStruct;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class ConstructEditorToolSystem extends SystemPackage {

    /*
     * Casts the pointer into the construct each frame, through whole cells
     * or, while partial blocks are laid, their octants, and hands the tool
     * chosen a press that lands on one or the ground under it, claiming the
     * press from the view camera; a press on nothing, and every press under
     * the Hand, is the camera's. Ctrl (InvertStroke) held as the press lands
     * turns the stroke to taking away. The Brush strokes for as long as the
     * button is held, but follows the pointer only once it has travelled
     * TOOL_CONSTRUCT_DRAG_THRESHOLD_PIXELS from the press, so a click lays
     * one piece however the hand shakes; the ray is then cast again every
     * frame and the stroke ends when the button is let go. Nothing is cast
     * while the pointer is off the viewport or the camera holds a drag. While
     * Place is the tool, what a press would do there by the game's rules is
     * shown every frame, as the game shows it: a frame or a ghost, green
     * where it is taken, red where it is refused and black on what breaks.
     */

    // Internal
    private ConstructEditorManager constructEditorManager;
    private ToolManager toolManager;
    private EditorInputSystem editorInputSystem;
    private ViewCameraSystem viewCameraSystem;
    private ConstructEditorViewSystem constructEditorViewSystem;
    private VoxelPreviewSystem voxelPreviewSystem;
    private ShortcutManager shortcutManager;

    // Shortcuts
    private int invertStrokeShortcutID;

    // Pointer
    private ConstructEditorHitStruct constructEditorHitStruct;
    private Vector3 rayOrigin;
    private Vector3 rayDirection;

    // Placement
    private VoxelPreviewPlacementStruct voxelPreviewPlacementStruct;

    // Stroke
    private float pressX;
    private float pressY;
    private boolean dragging;

    // Internal \\

    @Override
    protected void create() {

        // Pointer
        this.constructEditorHitStruct = new ConstructEditorHitStruct();
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();
    }

    @Override
    protected void get() {

        this.constructEditorManager = get(ConstructEditorManager.class);
        this.toolManager = get(ToolManager.class);
        this.editorInputSystem = get(EditorInputSystem.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.constructEditorViewSystem = get(ConstructEditorViewSystem.class);
        this.voxelPreviewSystem = get(VoxelPreviewSystem.class);
        this.shortcutManager = get(ShortcutManager.class);
    }

    @Override
    protected void awake() {
        this.voxelPreviewPlacementStruct = voxelPreviewSystem.getPlacement();
    }

    @Override
    protected void start() {
        this.invertStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                ConstructEditorSetting.SHORTCUT_INVERT_STROKE);
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        voxelPreviewPlacementStruct.clear();

        if (constructEditorManager.isStroking()) {
            updateStroke(rawInputHandle);
            return;
        }

        constructEditorManager.setInverted(shortcutManager.isHeld(invertStrokeShortcutID, context.getWindow()));

        EditorTool tool = toolManager.getTool(ToolCanvas.CONSTRUCT);

        if (!editorInputSystem.isPointerActive()
                || constructEditorManager.getConstructName() == null
                || viewCameraSystem.isDragging()
                || tool == EditorTool.HAND)
            return;

        if (!castPointer(context.getWindow(), rawInputHandle) || !constructEditorHitStruct.hasHit())
            return;

        if (tool == EditorTool.PLACE)
            constructEditorManager.previewPlace(
                    constructEditorHitStruct.getPlaceX(), constructEditorHitStruct.getPlaceY(),
                    constructEditorHitStruct.getPlaceZ(), constructEditorHitStruct.getFace(),
                    voxelPreviewPlacementStruct);

        if (!editorInputSystem.takeClick(ConstructEditorSetting.BUTTON_APPLY))
            return;

        this.pressX = rawInputHandle.getMouseX();
        this.pressY = rawInputHandle.getMouseY();
        this.dragging = false;
        constructEditorManager.pressTool(
                constructEditorHitStruct.getPlaceX(), constructEditorHitStruct.getPlaceY(),
                constructEditorHitStruct.getPlaceZ(), constructEditorHitStruct.getFace());
    }

    private void updateStroke(RawInputHandle rawInputHandle) {

        if (!rawInputHandle.isButtonHeld(ConstructEditorSetting.BUTTON_APPLY)) {
            constructEditorManager.releaseTool();
            return;
        }

        editorInputSystem.claim(ConstructEditorSetting.BUTTON_APPLY);

        if (!dragging && Math.hypot(rawInputHandle.getMouseX() - pressX, rawInputHandle.getMouseY() - pressY)
                < ConstructEditorSetting.TOOL_CONSTRUCT_DRAG_THRESHOLD_PIXELS)
            return;

        this.dragging = true;

        if (castPointer(context.getWindow(), rawInputHandle) && constructEditorHitStruct.hasHit())
            constructEditorManager.dragTool(
            constructEditorHitStruct.getPlaceX(), constructEditorHitStruct.getPlaceY(),
            constructEditorHitStruct.getPlaceZ(), constructEditorHitStruct.getFace());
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
        constructEditorViewSystem.cast(
                rayOrigin, rayDirection, constructEditorManager.getCastResolution(), constructEditorHitStruct);

        return true;
    }
}

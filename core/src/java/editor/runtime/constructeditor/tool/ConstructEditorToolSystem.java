package editor.runtime.constructeditor.tool;

import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConstructEditorManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.runtime.EditorSetting;
import editor.runtime.input.EditorInputSystem;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.runtime.constructeditor.view.ConstructEditorViewSystem;
import editor.runtime.viewcamera.ViewCameraSystem;
import editor.runtime.voxelpreview.VoxelPreviewPlacementStruct;
import editor.runtime.voxelpreview.VoxelPreviewSystem;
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
    private ConstructEditorHitStruct hit;
    private Vector3 rayOrigin;
    private Vector3 rayDirection;

    // Placement — the preview Place shows over what the pointer strikes, the voxel preview's own
    private VoxelPreviewPlacementStruct placement;

    // Stroke — where the press landed on the window, and whether the pointer has since travelled far enough to drag
    private float pressX;
    private float pressY;
    private boolean dragging;

    // Base \\

    @Override
    protected void create() {

        // Pointer
        this.hit = new ConstructEditorHitStruct();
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
        this.placement = voxelPreviewSystem.getPlacement();
    }

    @Override
    protected void start() {
        this.invertStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                ConstructEditorSetting.SHORTCUT_INVERT_STROKE);
    }

    // Update \\

    @Override
    protected void update() {

        RawInputHandle rawInput = editorInputSystem.getRawInputHandle();

        placement.clear();

        if (constructEditorManager.isStroking()) {
            updateStroke(rawInput);
            return;
        }

        constructEditorManager.setInverted(shortcutManager.isHeld(invertStrokeShortcutID, context.getWindow()));

        EditorTool tool = toolManager.getTool(ToolCanvas.CONSTRUCT);

        if (!editorInputSystem.isPointerActive()
                || constructEditorManager.getConstructName() == null
                || viewCameraSystem.isDragging()
                || tool == EditorTool.HAND)
            return;

        if (!castPointer(context.getWindow(), rawInput) || !hit.hasHit())
            return;

        if (tool == EditorTool.PLACE)
            constructEditorManager.previewPlace(
                    hit.getPlaceX(), hit.getPlaceY(), hit.getPlaceZ(), hit.getFace(), placement);

        if (!editorInputSystem.takeClick(ConstructEditorSetting.BUTTON_APPLY))
            return;

        this.pressX = rawInput.getMouseX();
        this.pressY = rawInput.getMouseY();
        this.dragging = false;
        constructEditorManager.pressTool(hit.getPlaceX(), hit.getPlaceY(), hit.getPlaceZ(), hit.getFace());
    }

    // The held stroke follows the pointer until the button is let go, the press kept from the camera throughout
    private void updateStroke(RawInputHandle rawInput) {

        if (!rawInput.isButtonHeld(ConstructEditorSetting.BUTTON_APPLY)) {
            constructEditorManager.releaseTool();
            return;
        }

        editorInputSystem.claim(ConstructEditorSetting.BUTTON_APPLY);

        if (!dragging && Math.hypot(rawInput.getMouseX() - pressX, rawInput.getMouseY() - pressY)
                < EditorSetting.TOOL_CONSTRUCT_DRAG_THRESHOLD_PIXELS)
            return;

        this.dragging = true;

        if (castPointer(context.getWindow(), rawInput) && hit.hasHit())
            constructEditorManager.dragTool(hit.getPlaceX(), hit.getPlaceY(), hit.getPlaceZ(), hit.getFace());
    }

    // Pointer \\

    // The pointer's ray cast into the construct, through the grid the tool works in — false while the window has
    // no size
    private boolean castPointer(WindowInstance window, RawInputHandle rawInput) {

        float width = window.getWidth();
        float height = window.getHeight();

        if (width <= 0f || height <= 0f)
            return false;

        float ndcX = rawInput.getMouseX() / width * 2f - 1f;
        float ndcY = rawInput.getMouseY() / height * 2f - 1f;

        window.getActiveCamera().getPickRay(ndcX, ndcY, rayOrigin, rayDirection);
        constructEditorViewSystem.cast(rayOrigin, rayDirection, constructEditorManager.getCastResolution(), hit);

        return true;
    }
}

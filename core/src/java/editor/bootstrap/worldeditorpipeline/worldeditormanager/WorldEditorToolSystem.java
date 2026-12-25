package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldImagePointStruct;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.settlementplannerpipeline.settlementplannermanager.SettlementPlannerManager;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayer;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldEditorToolSystem extends SystemPackage {

    /*
     * Turns the pointer into the image pixel under it each frame and drives
     * the tool ToolManager keeps for the layer picked in the Layers tab; a
     * new layer picked ends the stroke or press under way on the one before.
     * A click on the image begins a stroke, dragging carries it on wherever
     * the pointer goes, and releasing ends it as one undo step. While the
     * biome layer places, Place and Erase act once per click on the exact
     * position under the pointer, and Select follows the editor's selection
     * conventions: a click picks the placement nearest the pointer, Shift and
     * Ctrl adding and taking away, a drag from a placement moves everything
     * selected with it once released, and a drag from nothing draws a box on the window that picks every
     * placement seen inside it.
     * Move begins nothing: its press drags the view as the pan button does.
     * On a globe's Cube layer Select picks the world's entry and Rotate turns
     * the cube from the point pressed on the ball to the point under the
     * pointer, written once let go. Every press a tool takes is claimed, so
     * the view camera never orbits under a stroke.
     * Nothing begins while the view is being panned. While the Settlement
     * Planner carries a design over the window while its picked layer places,
     * focused or not, the pointer is followed for the drop instead, the
     * design previewed on every map at the column under it, and a drop stands
     * it there. The hovered pixel is kept for the brush outline and status
     * line, and the exact image position under the pointer for the placement
     * footprint and the move preview.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private InputManager inputManager;
    private WindowManager windowManager;
    private ShortcutManager shortcutManager;
    private WorldEditorManager worldEditorManager;
    private SettlementPlannerManager settlementPlannerManager;
    private WorldEditorViewSystem worldEditorViewSystem;
    private WorldEditorLayerSystem worldEditorLayerSystem;

    // Layer
    private WorldEditorLayer layer;
    private WorldHandle worldHandle;

    // Shortcuts
    private int addSelectionShortcutID;
    private int subtractSelectionShortcutID;
    private int invertStrokeShortcutID;

    // Pointer
    private boolean hovering;
    private boolean dropping;
    private int hoveredX;
    private int hoveredY;
    private double hoveredImageX;
    private double hoveredImageY;
    private float mouseX;
    private float mouseY;

    // Stroke
    private boolean stroking;
    private boolean turning;

    // Selection
    private boolean pressed;
    private boolean boxing;
    private boolean moving;
    private float pressX;
    private float pressY;
    private double pressImageX;
    private double pressImageY;
    private WorldPlacementStruct worldPlacementStruct;
    private ObjectArrayList<WorldPlacementStruct> boxedPlacements;
    private WorldImagePointStruct worldImagePointStruct;

    // Internal \\

    @Override
    protected void create() {

        // Selection
        this.boxedPlacements = new ObjectArrayList<>();
        this.worldImagePointStruct = new WorldImagePointStruct();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.shortcutManager = get(ShortcutManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.settlementPlannerManager = get(SettlementPlannerManager.class);
        this.worldEditorViewSystem = get(WorldEditorViewSystem.class);
        this.worldEditorLayerSystem = get(WorldEditorLayerSystem.class);
    }

    @Override
    protected void awake() {
        this.layer = worldEditorLayerSystem.getLayer();
    }

    @Override
    protected void start() {

        // Shortcuts
        this.addSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                WorldEditorSetting.SHORTCUT_ADD_SELECTION);
        this.subtractSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                WorldEditorSetting.SHORTCUT_SUBTRACT_SELECTION);
        this.invertStrokeShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                WorldEditorSetting.SHORTCUT_INVERT_STROKE);
    }

    @Override
    protected void dispose() {

        endStroke();
        endTurn();
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        adoptLayer();

        if (!worldEditorManager.isMapOpen()) {
            this.hovering = false;
            this.dropping = false;
            return;
        }

        dropping = layer.isPlacing()
                && settlementPlannerManager.isDragging()
                && windowManager.getHoveredWindows().contains(windowInstance);

        if (dropping) {
            hover(inputManager.getHoverMouseX(windowInstance), inputManager.getHoverMouseY(windowInstance), true);
            hoverDrop();
            return;
        }

        hover(rawInputHandle.getMouseX(), rawInputHandle.getMouseY(), editorInputSystem.isPointerActive());

        if (stroking && !rawInputHandle.isButtonHeld(WorldEditorSetting.BUTTON_APPLY))
            endStroke();

        if (stroking) {
            worldEditorManager.continueStroke(layer, hoveredX, hoveredY);
            return;
        }

        if (turning) {
            updateTurn(rawInputHandle);
            return;
        }

        if (pressed) {
            updatePress(rawInputHandle);
            return;
        }

        if (!hovering || worldEditorViewSystem.isPanning()
                || !editorInputSystem.takeClick(WorldEditorSetting.BUTTON_APPLY))
            return;

        if (layer.isCube()) {
            pressCube();
            return;
        }

        if (worldEditorManager.getTool(layer) == EditorTool.SELECT) {
            press();
            return;
        }

        if (!worldEditorManager.isPainting(layer)) {
            worldEditorManager.applyPlacement(hoveredImageX, hoveredImageY);
            return;
        }

        worldEditorManager.beginStroke(layer, hoveredX, hoveredY, isShortcutHeld(invertStrokeShortcutID));
        stroking = true;
    }

    private void adoptLayer() {

        WorldEditorLayer picked = worldEditorLayerSystem.getLayer();

        if (picked == layer && worldEditorManager.getWorldHandle() == worldHandle)
            return;

        endStroke();
        endTurn();
        pressed = false;
        boxing = false;
        moving = false;
        worldPlacementStruct = null;
        this.layer = picked;
        this.worldHandle = worldEditorManager.getWorldHandle();
    }

    private void hover(float screenX, float screenY, boolean pointerActive) {

        ImageDocumentInstance imageDocumentInstance = worldEditorManager.getWorldImage();

        worldEditorViewSystem.locate(screenX, screenY);

        mouseX = screenX;
        mouseY = screenY;
        hoveredImageX = worldEditorViewSystem.getLocatedImageX();
        hoveredImageY = worldEditorViewSystem.getLocatedImageY();
        hoveredX = (int) Math.floor(hoveredImageX);
        hoveredY = (int) Math.floor(hoveredImageY);
        hovering = pointerActive
                && worldEditorViewSystem.isLocated()
                && hoveredX >= 0 && hoveredY >= 0 && hoveredX < imageDocumentInstance.getWidth()
                && hoveredY < imageDocumentInstance.getHeight();
    }

    // Cube \\

    private void pressCube() {

        EditorTool tool = worldEditorManager.getTool(layer);

        if (tool == EditorTool.SELECT) {
            worldEditorManager.selectCube();
            return;
        }

        if (tool != EditorTool.ROTATE)
            return;

        worldEditorManager.beginCubeTurn(worldEditorViewSystem.getLocatedDirection());
        turning = true;
    }

    private void updateTurn(RawInputHandle rawInputHandle) {

        if (!rawInputHandle.isButtonHeld(WorldEditorSetting.BUTTON_APPLY)) {
            endTurn();
            return;
        }

        if (hovering)
            worldEditorManager.dragCubeTurn(worldEditorViewSystem.getLocatedDirection());
    }

    private void endTurn() {

        if (!turning)
            return;

        worldEditorManager.endCubeTurn();
        turning = false;
    }

    private void endStroke() {

        if (!stroking)
            return;

        worldEditorManager.endStroke(layer);
        stroking = false;
    }

    // Selection \\

    private void press() {

        double reach = WorldEditorSetting.SELECT_REACH_PIXELS
                * worldEditorViewSystem.resolveImagePixelsPerScreenPixel();

        pressed = true;
        boxing = false;
        moving = false;
        pressX = mouseX;
        pressY = mouseY;
        pressImageX = hoveredImageX;
        pressImageY = hoveredImageY;
        worldPlacementStruct = worldEditorManager.findPlacementNear(hoveredImageX, hoveredImageY, reach);
    }

    private void updatePress(RawInputHandle rawInputHandle) {

        boolean add = isShortcutHeld(addSelectionShortcutID);
        boolean subtract = isShortcutHeld(subtractSelectionShortcutID);

        if (rawInputHandle.isButtonHeld(WorldEditorSetting.BUTTON_APPLY)) {

            float dx = mouseX - pressX;
            float dy = mouseY - pressY;
            float drag = WorldEditorSetting.DRAG_PIXELS;

            if (!boxing && !moving && dx * dx + dy * dy > drag * drag)
                beginDrag(add, subtract);

            return;
        }

        if (moving)
            worldEditorManager.moveSelection(hoveredImageX - pressImageX, hoveredImageY - pressImageY);
        else if (boxing) {
            collectBoxed();
            worldEditorManager.boxSelection(boxedPlacements, add, subtract);
        } else
            worldEditorManager.clickSelection(worldPlacementStruct, add, subtract);

        pressed = false;
        boxing = false;
        moving = false;
        worldPlacementStruct = null;
    }

    private void collectBoxed() {

        WorldPlacementStruct[] placements = worldEditorManager.getPlacements();

        boxedPlacements.clear();

        for (int i = 0; i < placements.length; i++) {

            worldImagePointStruct.locateImage(worldHandle, placements[i].getWorldX(), placements[i].getWorldZ());

            if (!worldEditorViewSystem.project(
                    worldImagePointStruct.getImageX(), worldImagePointStruct.getImageY()))
                continue;

            float projectedX = worldEditorViewSystem.getProjectedX();
            float projectedY = worldEditorViewSystem.getProjectedY();

            if (projectedX >= getBoxLeft() && projectedX <= getBoxRight()
                    && projectedY >= getBoxBottom() && projectedY <= getBoxTop())
                boxedPlacements.add(placements[i]);
        }
    }

    private void beginDrag(boolean add, boolean subtract) {

        if (worldPlacementStruct == null || add || subtract) {
            boxing = true;
            return;
        }

        if (!worldEditorManager.isPlacementSelected(worldPlacementStruct))
            worldEditorManager.clickSelection(worldPlacementStruct, false, false);

        moving = true;
    }

    private boolean isShortcutHeld(int shortcutID) {
        return shortcutManager.isHeld(shortcutID, context.getWindow());
    }

    // Drop \\

    private void hoverDrop() {
        if (hovering)
            settlementPlannerManager.hoverDrop(
                    hoveredX,
                    hoveredY,
                    worldEditorManager.toBlockX(hoveredImageX, hoveredImageY),
                    worldEditorManager.toBlockZ(hoveredImageX, hoveredImageY));
    }

    public void drop() {

        WindowInstance windowInstance = context.getWindow();

        if (!layer.isPlacing() || !worldEditorManager.isMapOpen())
            return;

        hover(inputManager.getHoverMouseX(windowInstance), inputManager.getHoverMouseY(windowInstance), true);

        if (!hovering)
            return;

        worldEditorManager.placeDesign(hoveredImageX, hoveredImageY);
        windowManager.setFocusedWindow(windowInstance);
    }

    // Accessible \\

    public WorldEditorLayer getLayer() {
        return layer;
    }

    public boolean isHovering() {
        return hovering;
    }

    public boolean isDropping() {
        return dropping;
    }

    public int getHoveredX() {
        return hoveredX;
    }

    public int getHoveredY() {
        return hoveredY;
    }

    public double getHoveredImageX() {
        return hoveredImageX;
    }

    public double getHoveredImageY() {
        return hoveredImageY;
    }

    public boolean isBoxing() {
        return boxing;
    }

    public float getBoxLeft() {
        return Math.min(pressX, mouseX);
    }

    public float getBoxRight() {
        return Math.max(pressX, mouseX);
    }

    public float getBoxBottom() {
        return Math.min(pressY, mouseY);
    }

    public float getBoxTop() {
        return Math.max(pressY, mouseY);
    }

    public boolean isMoving() {
        return moving;
    }

    public double getPressImageX() {
        return pressImageX;
    }

    public double getPressImageY() {
        return pressImageY;
    }
}

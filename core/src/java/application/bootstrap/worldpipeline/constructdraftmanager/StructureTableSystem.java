package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.NameInputUtility;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftStoreyStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftTool;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.input.Binding;
import engine.input.Buttons;
import engine.input.Input;
import engine.input.InputNameUtility;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;

public class StructureTableSystem extends SystemPackage {

    /*
     * The structure drafting table in this window, the same in the game and
     * the editor, on the ship table's paper. open() lays the table menu over
     * the window, with the authoring menu while the table writes the game's
     * constructs and the leave menu while it writes the player's saves; the
     * session it opens is kept, so a table opened again shows the structure
     * left on it. Everything is worked through a cursor on the sheet so the
     * table can be driven without a pointer: the movement bindings step it a
     * cell at a time, repeating while held, and the pointer moves it whenever
     * it passes over the sheet. The jump binding or the left button lays with
     * the tool in hand while held and the sprint binding or the right button
     * takes away, a stroke at a time; the activate binding takes up the next
     * tool, the turn bindings turn what is set down next, the cycle bindings
     * step what the tool lays, the level bindings step the storey and, with
     * the walk binding held, zoom, as the wheel does over the sheet, so every
     * change the menu makes can also be made from the bindings alone. Undo,
     * redo and save work as everywhere else, a save that cannot be made
     * saying why through StructureTableDialogSystem; the pause binding walks
     * away from a table in the game, asking first over unsaved work, and
     * while any dialog is open the table takes no input of its own. While the
     * name is typed the keys type it, Enter keeps it and the pause binding
     * drops it. Whenever the session changes the labels are rewritten: the
     * tool in hand lit among the tools, what it does, the storey, what it
     * lays, and the cell under the cursor with what laying there does or why
     * it cannot.
     */

    // Internal
    private ConstructDraftManager constructDraftManager;
    private MenuManager menuManager;
    private InputManager inputManager;
    private WindowManager windowManager;
    private ElementHitSystem elementHitSystem;
    private StructureTableDialogSystem structureTableDialogSystem;

    // Session
    private ConstructDraftSessionInstance constructDraftSessionInstance;

    // Menus
    private MenuInstance tableMenuInstance;
    private MenuInstance authoringMenuInstance;
    private MenuInstance leaveMenuInstance;

    // Input
    private boolean opening;
    private boolean focused;
    private boolean focusedLastFrame;
    private float pointerX;
    private float pointerY;

    // Cursor
    private float repeatCountdown;
    private boolean stepping;

    // Sheet
    private float sheetLeft;
    private float sheetBottom;
    private float sheetSize;
    private float cellSize;

    // Labels
    private int shownRevision;
    private StringBuilder textStringBuilder;

    // Colors
    private MenuColorStruct pickedToolMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Labels
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.textStringBuilder = new StringBuilder();

        // Colors
        this.pickedToolMenuColorStruct = new MenuColorStruct(ShipwrightSetting.SHIPWRIGHT_PICKED_TOOL_COLOR);
    }

    @Override
    protected void get() {

        this.constructDraftManager = get(ConstructDraftManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
        this.structureTableDialogSystem = get(StructureTableDialogSystem.class);
    }

    // Open / Close \\

    public void open(DraftStorage storage, EntityInstance crafterEntityInstance) {

        if (isOpen())
            return;

        WindowInstance windowInstance = context.getWindow();

        if (constructDraftSessionInstance == null || constructDraftSessionInstance.getStorage() != storage)
            this.constructDraftSessionInstance = constructDraftManager.openSession(storage);

        constructDraftSessionInstance.setCrafter(crafterEntityInstance);

        this.tableMenuInstance = menuManager.openMenu(WorldSetting.STRUCTURE_TABLE_MENU_TABLE, windowInstance);

        if (storage == DraftStorage.ASSETS)
            this.authoringMenuInstance =
                    menuManager.openMenu(WorldSetting.STRUCTURE_TABLE_MENU_AUTHORING, windowInstance);
        else
            this.leaveMenuInstance = menuManager.openMenu(WorldSetting.STRUCTURE_TABLE_MENU_LEAVE, windowInstance);

        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.opening = true;
        this.focused = false;
        this.focusedLastFrame = false;
        this.stepping = false;
    }

    public void close() {

        if (!isOpen())
            return;

        constructDraftManager.endStroke(constructDraftSessionInstance);
        structureTableDialogSystem.closeDialog();

        if (constructDraftSessionInstance.isNaming())
            constructDraftSessionInstance.endNaming();

        this.tableMenuInstance = menuManager.closeMenu(tableMenuInstance);

        if (authoringMenuInstance != null)
            this.authoringMenuInstance = menuManager.closeMenu(authoringMenuInstance);

        if (leaveMenuInstance != null)
            this.leaveMenuInstance = menuManager.closeMenu(leaveMenuInstance);
    }

    public void setMenusShown(boolean shown) {

        if (!isOpen())
            return;

        setShown(tableMenuInstance, shown);
        setShown(authoringMenuInstance, shown);
        setShown(leaveMenuInstance, shown);
    }

    private static void setShown(MenuInstance menuInstance, boolean shown) {

        if (menuInstance == null)
            return;

        if (shown)
            menuInstance.show();
        else
            menuInstance.hide();
    }

    // Update \\

    @Override
    protected void update() {

        if (!isOpen())
            return;

        WindowInstance windowInstance = context.getWindow();
        Input rawInput = inputManager.getRawInput(windowInstance);

        this.focusedLastFrame = focused;
        this.focused = windowManager.getFocusedWindow() == windowInstance;

        fitSheet();

        if (opening) {
            this.opening = false;
            this.pointerX = inputManager.getHoverMouseX(windowInstance);
            this.pointerY = inputManager.getHoverMouseY(windowInstance);
        } else if (structureTableDialogSystem.isOpen())
            constructDraftManager.endStroke(constructDraftSessionInstance);
        else if (constructDraftSessionInstance.isNaming())
            updateNaming(windowInstance, rawInput);
        else if (updateBindings(windowInstance))
            return;
        else
            updateCursor(windowInstance, rawInput);

        refreshLabels();
    }

    private boolean updateBindings(WindowInstance windowInstance) {

        if (isClosable() && inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)) {
            structureTableDialogSystem.requestLeave(DraftLeave.CLOSE, CraftingSetting.DRAFTING_NAME_NONE);
            return true;
        }

        if (inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance)) {
            constructDraftManager.endStroke(constructDraftSessionInstance);
            constructDraftManager.stepTool(constructDraftSessionInstance, 1);
        }

        if (inputManager.bindingClicked(KeyBindings.ROTATE_ITEM, windowInstance)
                || inputManager.bindingClicked(KeyBindings.TURN_RIGHT, windowInstance))
            constructDraftManager.turn(constructDraftSessionInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.TURN_LEFT, windowInstance))
            constructDraftManager.turn(constructDraftSessionInstance, -1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_NEXT, windowInstance))
            constructDraftManager.stepOption(constructDraftSessionInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_PREVIOUS, windowInstance))
            constructDraftManager.stepOption(constructDraftSessionInstance, -1);

        int level = (inputManager.bindingClicked(KeyBindings.LEVEL_UP, windowInstance) ? 1 : 0)
                - (inputManager.bindingClicked(KeyBindings.LEVEL_DOWN, windowInstance) ? 1 : 0);

        if (level != 0 && inputManager.bindingHeld(KeyBindings.WALK, windowInstance))
            constructDraftManager.zoom(constructDraftSessionInstance, level);
        else if (level != 0)
            constructDraftManager.stepStorey(constructDraftSessionInstance, level);

        if (inputManager.bindingClicked(KeyBindings.UNDO, windowInstance))
            constructDraftManager.undo(constructDraftSessionInstance);

        if (inputManager.bindingClicked(KeyBindings.REDO, windowInstance))
            constructDraftManager.redo(constructDraftSessionInstance);

        if (inputManager.bindingClicked(KeyBindings.SAVE, windowInstance))
            structureTableDialogSystem.save();

        return false;
    }

    // Naming \\

    public void beginNaming() {
        if (isOpen() && !constructDraftSessionInstance.isNaming())
            constructDraftSessionInstance.beginNaming();
    }

    private void updateNaming(WindowInstance windowInstance, Input rawInput) {

        if (inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)) {
            constructDraftSessionInstance.endNaming();
            return;
        }

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            constructDraftManager.confirmName(
                    constructDraftSessionInstance, constructDraftSessionInstance.getNameBuffer().toString().trim());
            return;
        }

        if (NameInputUtility.typeName(
                rawInput, constructDraftSessionInstance.getNameBuffer(), WorldSetting.CONSTRUCT_DRAFT_NAME_MAX_LENGTH))
            constructDraftSessionInstance.markChanged();
    }

    // Cursor \\

    private void fitSheet() {

        ElementInstance areaElementInstance = tableMenuInstance.getEntryPoint(WorldSetting.STRUCTURE_TABLE_ENTRY_SHEET);

        this.sheetSize = Math.max(0f, Math.min(areaElementInstance.getComputedW(), areaElementInstance.getComputedH()));
        this.cellSize = sheetSize / Math.max(1, constructDraftSessionInstance.getViewSpan());
        this.sheetLeft =
                areaElementInstance.getComputedLeft()
                        + (areaElementInstance.getComputedW() - sheetSize) * EngineSetting.HALF;
        this.sheetBottom =
                areaElementInstance.getComputedTop()
                        + (areaElementInstance.getComputedH() - sheetSize) * EngineSetting.HALF;
    }

    private void updateCursor(WindowInstance windowInstance, Input rawInput) {

        boolean pointerOver = updatePointer(windowInstance, rawInput);

        stepCursor(windowInstance);

        boolean laying = inputManager.bindingHeld(KeyBindings.JUMP, windowInstance)
                || pointerOver && rawInput.isMouseDown(Buttons.LEFT);
        boolean erasing = inputManager.bindingHeld(KeyBindings.SPRINT, windowInstance)
                || pointerOver && rawInput.isMouseDown(Buttons.RIGHT);

        if (constructDraftSessionInstance.isStroking() && !laying && !erasing) {
            constructDraftManager.endStroke(constructDraftSessionInstance);
            return;
        }

        if (!constructDraftSessionInstance.isStroking() && focusedLastFrame && (laying || erasing))
            constructDraftManager.beginStroke(constructDraftSessionInstance, erasing && !laying);

        if (constructDraftSessionInstance.isStroking())
            constructDraftManager.strokeAt(
                    constructDraftSessionInstance, constructDraftSessionInstance.getCursorU(),
                    constructDraftSessionInstance.getCursorV());
    }

    private boolean updatePointer(WindowInstance windowInstance, Input rawInput) {

        float mouseX = inputManager.getHoverMouseX(windowInstance);
        float mouseY = inputManager.getHoverMouseY(windowInstance);
        boolean moved = mouseX != pointerX || mouseY != pointerY;
        boolean over = isPointerFree(windowInstance) && cellSize > 0f
                && mouseX >= sheetLeft && mouseX < sheetLeft + sheetSize
                && mouseY >= sheetBottom && mouseY < sheetBottom + sheetSize;

        this.pointerX = mouseX;
        this.pointerY = mouseY;

        if (!over)
            return false;

        if (moved || rawInput.isMouseDown(Buttons.LEFT) || rawInput.isMouseDown(Buttons.RIGHT))
            constructDraftManager.moveCursor(constructDraftSessionInstance,
                    constructDraftSessionInstance.getViewLeft() + (int) ((mouseX - sheetLeft) / cellSize),
                    constructDraftSessionInstance.getViewBottom() + (int) ((mouseY - sheetBottom) / cellSize));

        float wheel = rawInput.getScrollY();

        if (wheel != 0f)
            constructDraftManager.zoom(constructDraftSessionInstance, wheel > 0f ? 1 : -1);

        return true;
    }

    private void stepCursor(WindowInstance windowInstance) {

        int stepU = (inputManager.bindingHeld(KeyBindings.MOVE_RIGHT, windowInstance) ? 1 : 0)
                - (inputManager.bindingHeld(KeyBindings.MOVE_LEFT, windowInstance) ? 1 : 0);
        int stepV = (inputManager.bindingHeld(KeyBindings.MOVE_FORWARD, windowInstance) ? 1 : 0)
                - (inputManager.bindingHeld(KeyBindings.MOVE_BACK, windowInstance) ? 1 : 0);

        if (stepU == 0 && stepV == 0) {
            this.stepping = false;
            return;
        }

        if (stepping) {

            repeatCountdown -= internal.getDeltaTime();

            if (repeatCountdown > 0f)
                return;

            repeatCountdown += ShipwrightSetting.SHIPWRIGHT_CURSOR_REPEAT_INTERVAL;
        } else {
            this.stepping = true;
            this.repeatCountdown = ShipwrightSetting.SHIPWRIGHT_CURSOR_REPEAT_DELAY;
        }

        constructDraftManager.moveCursor(
                constructDraftSessionInstance, constructDraftSessionInstance.getCursorU() + stepU,
                constructDraftSessionInstance.getCursorV() + stepV);
    }

    private boolean isPointerFree(WindowInstance windowInstance) {

        if (windowManager.getHoveredWindow() != windowInstance)
            return false;

        MenuInstance hoveredMenuInstance = elementHitSystem.getHoveredMenu();

        return hoveredMenuInstance == null || hoveredMenuInstance.getWindow() != windowInstance;
    }

    // Labels \\

    private void refreshLabels() {

        if (constructDraftSessionInstance.getRevision() == shownRevision)
            return;

        this.shownRevision = constructDraftSessionInstance.getRevision();

        constructDraftManager.inspect(constructDraftSessionInstance);
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_NAME, resolveName());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_STATUS, constructDraftSessionInstance.getStatus());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_TOOL, resolveToolHint());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_STOREY, resolveStorey());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_HAND, resolveHand());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_INSPECT, resolveInspection());
        refreshTools();
    }

    private String resolveName() {

        textStringBuilder.setLength(0);

        if (constructDraftSessionInstance.isNaming())
            return textStringBuilder.append(constructDraftSessionInstance.getNameBuffer())
                    .append(ShipwrightSetting.SHIPWRIGHT_NAME_CARET).toString();

        String displayName = constructDraftSessionInstance.getBlueprint().getDisplayName();

        textStringBuilder.append(displayName.isEmpty() ? WorldSetting.STRUCTURE_TABLE_NAME_UNNAMED : displayName);

        if (constructDraftSessionInstance.isDirty())
            textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_NAME_DIRTY);

        return textStringBuilder.toString();
    }

    private String resolveToolHint() {

        textStringBuilder.setLength(0);

        int tool = constructDraftSessionInstance.getTool().ordinal();

        return textStringBuilder.append(WorldSetting.STRUCTURE_TABLE_TOOL_NAMES[tool])
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_SEPARATOR)
                .append(WorldSetting.STRUCTURE_TABLE_TOOL_HINTS[tool]).toString();
    }

    private String resolveStorey() {

        textStringBuilder.setLength(0);

        return textStringBuilder.append(WorldSetting.STRUCTURE_TABLE_TEXT_STOREY)
                .append(constructDraftSessionInstance.getStorey() + 1).append(ShipwrightSetting.SHIPWRIGHT_TEXT_OF)
                .append(constructDraftSessionInstance.getBlueprint().getStoreyCount()).toString();
    }

    private String resolveHand() {

        textStringBuilder.setLength(0);

        return switch (constructDraftSessionInstance.getTool()) {
            case ROOF -> textStringBuilder
                    .append(WorldSetting.STRUCTURE_TABLE_ROOF_NAMES[
                            constructDraftSessionInstance.getRoofKind().ordinal()])
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                    .append(String.format(
                            WorldSetting.STRUCTURE_TABLE_FORMAT_PITCH, constructDraftSessionInstance.getRoofPitch()))
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                    .append(WorldSetting.STRUCTURE_TABLE_FACINGS[constructDraftSessionInstance.getSpin()])
                    .toString();
            case STAIR -> textStringBuilder
                    .append(WorldSetting.STRUCTURE_TABLE_FACINGS[constructDraftSessionInstance.getSpin()])
                    .toString();
            case FURNITURE -> appendFurniture().toString();
            case WEAR ->
                    String.format(
                            WorldSetting.STRUCTURE_TABLE_FORMAT_WEAR, constructDraftSessionInstance.getWear(),
                            WorldSetting.CONSTRUCT_DRAWING_WEAR_MAX);
            case FILL -> constructDraftManager.getFillingCount() == 0
                    ? WorldSetting.CONSTRUCT_DRAFT_PROBLEM_NO_FILLING
                    : constructDraftManager.getFillingName(constructDraftSessionInstance.getFillingIndex());
            default -> WorldSetting.STRUCTURE_TABLE_TEXT_NOTHING_TO_CHOOSE;
        };
    }

    private StringBuilder appendFurniture() {

        if (constructDraftManager.getFurnitureCount() == 0)
            return textStringBuilder.append(WorldSetting.CONSTRUCT_DRAFT_PROBLEM_NO_FURNITURE);

        return textStringBuilder.append(
                constructDraftManager.getFurnishingName(constructDraftSessionInstance.getFurnitureIndex()))
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(WorldSetting.STRUCTURE_TABLE_FACINGS[constructDraftSessionInstance.getSpin()]);
    }

    private String resolveInspection() {

        textStringBuilder.setLength(0);
        textStringBuilder.append(WorldSetting.STRUCTURE_TABLE_TEXT_CELL)
                .append(constructDraftSessionInstance.getCursorU()).append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(constructDraftSessionInstance.getCursorV()).append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH);

        if (!constructDraftSessionInstance.getPlacementProblem().isEmpty())
            return textStringBuilder.append(constructDraftSessionInstance.getPlacementProblem()).toString();

        appendFilling();
        appendKeys(KeyBindings.JUMP, ShipwrightSetting.SHIPWRIGHT_TEXT_LEFT_CLICK)
                .append(WorldSetting.STRUCTURE_TABLE_TEXT_LAYS).append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA);

        return appendKeys(KeyBindings.SPRINT, ShipwrightSetting.SHIPWRIGHT_TEXT_RIGHT_CLICK)
                .append(WorldSetting.STRUCTURE_TABLE_TEXT_TAKES_AWAY).toString();
    }

    private void appendFilling() {

        ConstructDraftStoreyStruct constructDraftStoreyStruct = constructDraftSessionInstance.getDrawnStorey();
        int index = constructDraftStoreyStruct.findFurniture(ConstructDraftStoreyStruct.packCell(
                constructDraftSessionInstance.getCursorU(), constructDraftSessionInstance.getCursorV()));

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return;

        String fillingName = constructDraftStoreyStruct.getFurniture().get(index).getFillingName();

        if (!fillingName.equals(FurnishingSetting.FILLING_NAME_NONE))
            textStringBuilder.append(WorldSetting.STRUCTURE_TABLE_TEXT_FILLED_WITH).append(fillingName)
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA);
    }

    private StringBuilder appendKeys(Binding binding, String pointer) {
        return textStringBuilder.append(InputNameUtility.getName(binding)).append(pointer);
    }

    private void refreshTools() {

        int authoring = 0;

        for (int i = 0; i < ConstructDraftTool.VALUES.length; i++) {

            ConstructDraftTool tool = ConstructDraftTool.VALUES[i];
            ElementInstance buttonElementInstance = tool.isAuthoring()
                    ? findEntry(authoringMenuInstance, WorldSetting.STRUCTURE_TABLE_ENTRY_AUTHORING_TOOLS + authoring++)
                    : tableMenuInstance.getEntryPoint(WorldSetting.STRUCTURE_TABLE_ENTRY_TOOLS + i);

            if (buttonElementInstance != null)
                buttonElementInstance.setColorOverride(
                        tool == constructDraftSessionInstance.getTool() ? pickedToolMenuColorStruct : null);
        }
    }

    private static ElementInstance findEntry(MenuInstance menuInstance, int entryPoint) {
        return menuInstance != null ? menuInstance.getEntryPoint(entryPoint) : null;
    }

    private void setLabel(int entryPoint, String value) {

        ElementInstance labelElementInstance = tableMenuInstance.getEntryPoint(entryPoint);

        if (labelElementInstance != null)
            labelElementInstance.setFontText(value);
    }

    // Accessible \\

    public boolean isOpen() {
        return tableMenuInstance != null;
    }

    public boolean isClosable() {
        return isOpen() && constructDraftSessionInstance.getStorage() == DraftStorage.SAVES;
    }

    public ConstructDraftSessionInstance getSession() {
        return constructDraftSessionInstance;
    }

    public MenuInstance getTableMenu() {
        return tableMenuInstance;
    }

    public float getSheetLeft() {
        return sheetLeft;
    }

    public float getSheetBottom() {
        return sheetBottom;
    }

    public float getSheetSize() {
        return sheetSize;
    }
}

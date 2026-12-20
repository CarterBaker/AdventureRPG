package application.runtime.structuretable;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftTool;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import application.runtime.menueventsmanager.util.NameInputUtility;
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
    private ConstructDraftSessionInstance session;

    // Menus
    private MenuInstance tableMenu;
    private MenuInstance authoringMenu;
    private MenuInstance leaveMenu;

    // Input — the bindings that opened the table are ignored the frame it opens
    private boolean opening;
    private boolean focused;
    private boolean focusedLastFrame;
    private float pointerX;
    private float pointerY;

    // Cursor — seconds until a held movement binding steps the cursor again
    private float repeatCountdown;
    private boolean stepping;

    // Sheet — the window square the view's cells are drawn in, and the side of one cell in pixels
    private float sheetLeft;
    private float sheetBottom;
    private float sheetSize;
    private float cellSize;

    // Labels
    private int shownRevision;
    private StringBuilder text;

    // Colors
    private MenuColorStruct pickedToolColor;

    // Base \\

    @Override
    protected void create() {

        // Labels
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.text = new StringBuilder();

        // Colors
        this.pickedToolColor = new MenuColorStruct(ShipwrightSetting.SHIPWRIGHT_PICKED_TOOL_COLOR);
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

    // The table opened for a being working it, whose unlocked recipes decide what it may lay; none at the editor's
    // table
    public void open(DraftStorage storage, EntityInstance crafter) {

        if (isOpen())
            return;

        WindowInstance window = context.getWindow();

        if (session == null || session.getStorage() != storage)
            this.session = constructDraftManager.openSession(storage);

        session.setCrafter(crafter);

        this.tableMenu = menuManager.openMenu(WorldSetting.STRUCTURE_TABLE_MENU_TABLE, window);

        if (storage == DraftStorage.ASSETS)
            this.authoringMenu = menuManager.openMenu(WorldSetting.STRUCTURE_TABLE_MENU_AUTHORING, window);
        else
            this.leaveMenu = menuManager.openMenu(WorldSetting.STRUCTURE_TABLE_MENU_LEAVE, window);

        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.opening = true;
        this.focused = false;
        this.focusedLastFrame = false;
        this.stepping = false;
    }

    public void close() {

        if (!isOpen())
            return;

        constructDraftManager.endStroke(session);
        structureTableDialogSystem.closeDialog();

        if (session.isNaming())
            session.endNaming();

        this.tableMenu = menuManager.closeMenu(tableMenu);

        if (authoringMenu != null)
            this.authoringMenu = menuManager.closeMenu(authoringMenu);

        if (leaveMenu != null)
            this.leaveMenu = menuManager.closeMenu(leaveMenu);
    }

    // Shows the table's menus, or hides them while a dialog stands over the table
    public void setMenusShown(boolean shown) {

        if (!isOpen())
            return;

        setShown(tableMenu, shown);
        setShown(authoringMenu, shown);
        setShown(leaveMenu, shown);
    }

    private static void setShown(MenuInstance menu, boolean shown) {

        if (menu == null)
            return;

        if (shown)
            menu.show();
        else
            menu.hide();
    }

    // Update \\

    @Override
    protected void update() {

        if (!isOpen())
            return;

        WindowInstance window = context.getWindow();
        Input rawInput = inputManager.getRawInput(window);

        this.focusedLastFrame = focused;
        this.focused = windowManager.getFocusedWindow() == window;

        fitSheet();

        if (opening) {
            this.opening = false;
            this.pointerX = inputManager.getHoverMouseX(window);
            this.pointerY = inputManager.getHoverMouseY(window);
        } else if (structureTableDialogSystem.isOpen())
            constructDraftManager.endStroke(session);
        else if (session.isNaming())
            updateNaming(window, rawInput);
        else if (updateBindings(window))
            return;
        else
            updateCursor(window, rawInput);

        refreshLabels();
    }

    // The table's bindings, true when the pause binding asked to walk away from a table in the game
    private boolean updateBindings(WindowInstance window) {

        if (isClosable() && inputManager.bindingClicked(KeyBindings.PAUSE, window)) {
            structureTableDialogSystem.requestLeave(DraftLeave.CLOSE, CraftingSetting.DRAFTING_NAME_NONE);
            return true;
        }

        if (inputManager.bindingClicked(KeyBindings.ACTIVATE, window)) {
            constructDraftManager.endStroke(session);
            constructDraftManager.stepTool(session, 1);
        }

        if (inputManager.bindingClicked(KeyBindings.ROTATE_ITEM, window)
                || inputManager.bindingClicked(KeyBindings.TURN_RIGHT, window))
            constructDraftManager.turn(session, 1);

        if (inputManager.bindingClicked(KeyBindings.TURN_LEFT, window))
            constructDraftManager.turn(session, -1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_NEXT, window))
            constructDraftManager.stepOption(session, 1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_PREVIOUS, window))
            constructDraftManager.stepOption(session, -1);

        int level = (inputManager.bindingClicked(KeyBindings.LEVEL_UP, window) ? 1 : 0)
                - (inputManager.bindingClicked(KeyBindings.LEVEL_DOWN, window) ? 1 : 0);

        if (level != 0 && inputManager.bindingHeld(KeyBindings.WALK, window))
            constructDraftManager.zoom(session, level);
        else if (level != 0)
            constructDraftManager.stepStorey(session, level);

        if (inputManager.bindingClicked(KeyBindings.UNDO, window))
            constructDraftManager.undo(session);

        if (inputManager.bindingClicked(KeyBindings.REDO, window))
            constructDraftManager.redo(session);

        if (inputManager.bindingClicked(KeyBindings.SAVE, window))
            structureTableDialogSystem.save();

        return false;
    }

    // Naming \\

    public void beginNaming() {

        if (isOpen() && !session.isNaming())
            session.beginNaming();
    }

    private void updateNaming(WindowInstance window, Input rawInput) {

        if (inputManager.bindingClicked(KeyBindings.PAUSE, window)) {
            session.endNaming();
            return;
        }

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            constructDraftManager.confirmName(session, session.getNameBuffer().toString().trim());
            return;
        }

        if (NameInputUtility.typeName(rawInput, session.getNameBuffer(), WorldSetting.CONSTRUCT_DRAFT_NAME_MAX_LENGTH))
            session.markChanged();
    }

    // Cursor \\

    // The view's cells fitted into the sheet's area at the largest square that fits, centred
    private void fitSheet() {

        ElementInstance area = tableMenu.getEntryPoint(WorldSetting.STRUCTURE_TABLE_ENTRY_SHEET);

        this.sheetSize = Math.max(0f, Math.min(area.getComputedW(), area.getComputedH()));
        this.cellSize = sheetSize / Math.max(1, session.getViewSpan());
        this.sheetLeft = area.getComputedLeft() + (area.getComputedW() - sheetSize) * 0.5f;
        this.sheetBottom = area.getComputedTop() + (area.getComputedH() - sheetSize) * 0.5f;
    }

    // Moves the cursor by the pointer and the movement bindings, then starts, carries and ends a stroke at it
    private void updateCursor(WindowInstance window, Input rawInput) {

        boolean pointerOver = updatePointer(window, rawInput);

        stepCursor(window);

        boolean laying = inputManager.bindingHeld(KeyBindings.JUMP, window)
                || pointerOver && rawInput.isMouseDown(Buttons.LEFT);
        boolean erasing = inputManager.bindingHeld(KeyBindings.SPRINT, window)
                || pointerOver && rawInput.isMouseDown(Buttons.RIGHT);

        if (session.isStroking() && !laying && !erasing) {
            constructDraftManager.endStroke(session);
            return;
        }

        if (!session.isStroking() && focusedLastFrame && (laying || erasing))
            constructDraftManager.beginStroke(session, erasing && !laying);

        if (session.isStroking())
            constructDraftManager.strokeAt(session, session.getCursorU(), session.getCursorV());
    }

    // The cursor put on the cell under the pointer once it moves over the sheet, the wheel zooming; true while the
    // pointer lies over the sheet
    private boolean updatePointer(WindowInstance window, Input rawInput) {

        float mouseX = inputManager.getHoverMouseX(window);
        float mouseY = inputManager.getHoverMouseY(window);
        boolean moved = mouseX != pointerX || mouseY != pointerY;
        boolean over = isPointerFree(window) && cellSize > 0f
                && mouseX >= sheetLeft && mouseX < sheetLeft + sheetSize
                && mouseY >= sheetBottom && mouseY < sheetBottom + sheetSize;

        this.pointerX = mouseX;
        this.pointerY = mouseY;

        if (!over)
            return false;

        if (moved || rawInput.isMouseDown(Buttons.LEFT) || rawInput.isMouseDown(Buttons.RIGHT))
            constructDraftManager.moveCursor(session,
                    session.getViewLeft() + (int) ((mouseX - sheetLeft) / cellSize),
                    session.getViewBottom() + (int) ((mouseY - sheetBottom) / cellSize));

        float wheel = rawInput.getScrollY();

        if (wheel != 0f)
            constructDraftManager.zoom(session, wheel > 0f ? 1 : -1);

        return true;
    }

    // A cell a press of a movement binding, then again and again while it is held
    private void stepCursor(WindowInstance window) {

        int stepU = (inputManager.bindingHeld(KeyBindings.MOVE_RIGHT, window) ? 1 : 0)
                - (inputManager.bindingHeld(KeyBindings.MOVE_LEFT, window) ? 1 : 0);
        int stepV = (inputManager.bindingHeld(KeyBindings.MOVE_FORWARD, window) ? 1 : 0)
                - (inputManager.bindingHeld(KeyBindings.MOVE_BACK, window) ? 1 : 0);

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

        constructDraftManager.moveCursor(session, session.getCursorU() + stepU, session.getCursorV() + stepV);
    }

    // True while this window is hovered and no menu element of its own lies under the pointer
    private boolean isPointerFree(WindowInstance window) {

        if (windowManager.getHoveredWindow() != window)
            return false;

        MenuInstance hoveredMenu = elementHitSystem.getHoveredMenu();

        return hoveredMenu == null || hoveredMenu.getWindow() != window;
    }

    // Labels \\

    private void refreshLabels() {

        if (session.getRevision() == shownRevision)
            return;

        this.shownRevision = session.getRevision();

        constructDraftManager.inspect(session);
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_NAME, resolveName());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_STATUS, session.getStatus());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_TOOL, resolveToolHint());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_STOREY, resolveStorey());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_HAND, resolveHand());
        setLabel(WorldSetting.STRUCTURE_TABLE_ENTRY_INSPECT, resolveInspection());
        refreshTools();
    }

    private String resolveName() {

        text.setLength(0);

        if (session.isNaming())
            return text.append(session.getNameBuffer()).append(ShipwrightSetting.SHIPWRIGHT_NAME_CARET).toString();

        String displayName = session.getBlueprint().getDisplayName();

        text.append(displayName.isEmpty() ? WorldSetting.STRUCTURE_TABLE_NAME_UNNAMED : displayName);

        if (session.isDirty())
            text.append(ShipwrightSetting.SHIPWRIGHT_NAME_DIRTY);

        return text.toString();
    }

    private String resolveToolHint() {

        text.setLength(0);
        int tool = session.getTool().ordinal();

        return text.append(WorldSetting.STRUCTURE_TABLE_TOOL_NAMES[tool])
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_SEPARATOR)
                .append(WorldSetting.STRUCTURE_TABLE_TOOL_HINTS[tool]).toString();
    }

    private String resolveStorey() {

        text.setLength(0);

        return text.append(WorldSetting.STRUCTURE_TABLE_TEXT_STOREY).append(session.getStorey() + 1)
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_OF).append(session.getBlueprint().getStoreyCount())
                        .toString();
    }

    // What the tool in hand lays: a roof's kind, pitch and turn, a stair's turn, the furniture, or how worn
    private String resolveHand() {

        text.setLength(0);

        return switch (session.getTool()) {
            case ROOF -> text.append(WorldSetting.STRUCTURE_TABLE_ROOF_NAMES[session.getRoofKind().ordinal()])
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                    .append(String.format(WorldSetting.STRUCTURE_TABLE_FORMAT_PITCH, session.getRoofPitch()))
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                    .append(WorldSetting.STRUCTURE_TABLE_FACINGS[session.getSpin()]).toString();
            case STAIR -> text.append(WorldSetting.STRUCTURE_TABLE_FACINGS[session.getSpin()]).toString();
            case FURNITURE -> appendFurniture().toString();
            case WEAR -> String.format(WorldSetting.STRUCTURE_TABLE_FORMAT_WEAR, session.getWear(),
                    WorldSetting.CONSTRUCT_DRAWING_WEAR_MAX);
            default -> WorldSetting.STRUCTURE_TABLE_TEXT_NOTHING_TO_CHOOSE;
        };
    }

    private StringBuilder appendFurniture() {

        if (constructDraftManager.getFurnitureCount() == 0)
            return text.append(WorldSetting.CONSTRUCT_DRAFT_PROBLEM_NO_FURNITURE);

        return text.append(constructDraftManager.getFurnishingName(session.getFurnitureIndex()))
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(WorldSetting.STRUCTURE_TABLE_FACINGS[session.getSpin()]);
    }

    // The cell under the cursor, then why the tool in hand cannot lay there, or what laying and erasing do
    private String resolveInspection() {

        text.setLength(0);
        text.append(WorldSetting.STRUCTURE_TABLE_TEXT_CELL).append(session.getCursorU())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA).append(session.getCursorV())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH);

        if (!session.getPlacementProblem().isEmpty())
            return text.append(session.getPlacementProblem()).toString();

        appendKeys(KeyBindings.JUMP, ShipwrightSetting.SHIPWRIGHT_TEXT_LEFT_CLICK)
                .append(WorldSetting.STRUCTURE_TABLE_TEXT_LAYS).append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA);

        return appendKeys(KeyBindings.SPRINT, ShipwrightSetting.SHIPWRIGHT_TEXT_RIGHT_CLICK)
                .append(WorldSetting.STRUCTURE_TABLE_TEXT_TAKES_AWAY).toString();
    }

    // A binding's keys, then the pointer's button that does the same
    private StringBuilder appendKeys(Binding binding, String pointer) {
        return text.append(InputNameUtility.getName(binding)).append(pointer);
    }

    // The tool in hand lit among the tools, an authoring tool's button in the authoring menu
    private void refreshTools() {

        int authoring = 0;

        for (int i = 0; i < ConstructDraftTool.VALUES.length; i++) {

            ConstructDraftTool tool = ConstructDraftTool.VALUES[i];
            ElementInstance button = tool.isAuthoring()
                    ? findEntry(authoringMenu, WorldSetting.STRUCTURE_TABLE_ENTRY_AUTHORING_TOOLS + authoring++)
                    : tableMenu.getEntryPoint(WorldSetting.STRUCTURE_TABLE_ENTRY_TOOLS + i);

            if (button != null)
                button.setColorOverride(tool == session.getTool() ? pickedToolColor : null);
        }
    }

    private static ElementInstance findEntry(MenuInstance menu, int entryPoint) {
        return menu != null ? menu.getEntryPoint(entryPoint) : null;
    }

    private void setLabel(int entryPoint, String value) {

        ElementInstance label = tableMenu.getEntryPoint(entryPoint);

        if (label != null)
            label.setFontText(value);
    }

    // Accessible \\

    public boolean isOpen() {
        return tableMenu != null;
    }

    // True for a table in the game, which the player walks away from; the editor's stays as its tab
    public boolean isClosable() {
        return isOpen() && session.getStorage() == DraftStorage.SAVES;
    }

    public ConstructDraftSessionInstance getSession() {
        return session;
    }

    public MenuInstance getTableMenu() {
        return tableMenu;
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

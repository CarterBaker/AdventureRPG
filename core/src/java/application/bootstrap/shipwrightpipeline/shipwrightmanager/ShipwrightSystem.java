package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.NameInputUtility;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipBlueprintStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipClimb;
import application.bootstrap.shipwrightpipeline.shipwright.ShipLayoutStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipMachine;
import application.bootstrap.shipwrightpipeline.shipwright.ShipOpening;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPickStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipSurveyStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTab;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTool;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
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

public class ShipwrightSystem extends SystemPackage {

    /*
     * The drafting table in this window, the same in the game and the editor.
     * open() lays the table menu over the window, with its leave menu when the
     * table writes to the player's saves; the session it opens is kept, so a
     * table opened again shows the ship left on it. Everything is worked
     * through a cursor on the sheet so the table can be driven without a
     * pointer: the movement bindings step it an octant at a time, repeating
     * while held, and the pointer moves it whenever it passes over the sheet.
     * The jump binding or the left button draws with the tool in hand while
     * held and the sprint binding or the right button erases, a stroke at a
     * time; the activate binding opens the next tab of the catalogue, the turn
     * bindings turn what is set down next either way and the rotate binding
     * turns it on, the cycle bindings step through the tab open and the level
     * bindings or the wheel step the deck, so every change the
     * menu makes can also be made from the bindings alone, a controller's
     * among them. Undo, redo and save work as everywhere else, a save that
     * cannot be made saying why through ShipwrightDialogSystem; the pause
     * binding walks away from a table in the game, asking first over unsaved
     * work, and while any dialog is open the table takes no input of its
     * own. While the name is typed
     * the keys type it, Enter keeps it and the pause binding drops it.
     * Whenever the session changes, what stands under the cursor is looked
     * at again and the labels are rewritten: the tab open lit among the tabs,
     * the line under the sheet naming what stands under the cursor and what
     * draw and erase will do there, or why the thing in hand cannot stand
     * there, and every measure of the ship. The catalogue of the tab open is
     * ShipwrightCatalogueSystem's.
     */

    // Internal
    private ShipwrightManager shipwrightManager;
    private MenuManager menuManager;
    private InputManager inputManager;
    private WindowManager windowManager;
    private ElementHitSystem elementHitSystem;
    private ShipwrightDialogSystem shipwrightDialogSystem;

    // Session
    private ShipwrightSessionInstance shipwrightSessionInstance;

    // Menus
    private MenuInstance tableMenuInstance;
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
    private float sheetWidth;
    private float sheetHeight;
    private float cellSize;

    // Labels
    private int shownRevision;
    private StringBuilder textStringBuilder;

    // Colors
    private MenuColorStruct pickedTabMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Labels
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.textStringBuilder = new StringBuilder();

        // Colors
        this.pickedTabMenuColorStruct = new MenuColorStruct(ShipwrightSetting.SHIPWRIGHT_PICKED_TOOL_COLOR);
    }

    @Override
    protected void get() {

        this.shipwrightManager = get(ShipwrightManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
        this.shipwrightDialogSystem = get(ShipwrightDialogSystem.class);
    }

    // Open / Close \\

    public void open(DraftStorage storage, EntityInstance crafterEntityInstance) {

        if (isOpen())
            return;

        WindowInstance windowInstance = context.getWindow();

        if (shipwrightSessionInstance == null || shipwrightSessionInstance.getStorage() != storage)
            this.shipwrightSessionInstance = shipwrightManager.openSession(storage);

        shipwrightSessionInstance.setCrafter(crafterEntityInstance);

        this.tableMenuInstance = menuManager.openMenu(ShipwrightSetting.SHIPWRIGHT_MENU_TABLE, windowInstance);

        if (storage == DraftStorage.SAVES)
            this.leaveMenuInstance = menuManager.openMenu(ShipwrightSetting.SHIPWRIGHT_MENU_LEAVE, windowInstance);

        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.opening = true;
        this.focused = false;
        this.focusedLastFrame = false;
        this.stepping = false;
    }

    public void close() {

        if (!isOpen())
            return;

        shipwrightManager.endStroke(shipwrightSessionInstance);
        shipwrightDialogSystem.closeDialog();

        if (shipwrightSessionInstance.isNaming())
            shipwrightSessionInstance.endNaming();

        this.tableMenuInstance = menuManager.closeMenu(tableMenuInstance);

        if (leaveMenuInstance != null)
            this.leaveMenuInstance = menuManager.closeMenu(leaveMenuInstance);
    }

    public void setMenusShown(boolean shown) {

        if (!isOpen())
            return;

        if (shown)
            tableMenuInstance.show();
        else
            tableMenuInstance.hide();

        if (leaveMenuInstance == null)
            return;

        if (shown)
            leaveMenuInstance.show();
        else
            leaveMenuInstance.hide();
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

        shipwrightManager.resolveSheetSize(shipwrightSessionInstance);
        fitSheet();

        if (opening) {
            this.opening = false;
            this.pointerX = inputManager.getHoverMouseX(windowInstance);
            this.pointerY = inputManager.getHoverMouseY(windowInstance);
        } else if (shipwrightDialogSystem.isOpen())
            shipwrightManager.endStroke(shipwrightSessionInstance);
        else if (shipwrightSessionInstance.isNaming())
            updateNaming(windowInstance, rawInput);
        else if (updateBindings(windowInstance))
            return;
        else
            updateCursor(windowInstance, rawInput);

        shipwrightManager.updateSurvey(shipwrightSessionInstance, internal.getDeltaTime());
        refreshLabels();
    }

    private boolean updateBindings(WindowInstance windowInstance) {

        if (isClosable() && inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)) {
            shipwrightDialogSystem.requestLeave(DraftLeave.CLOSE, ShipwrightSetting.SHIP_NAME_NONE);
            return true;
        }

        if (inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance)) {
            shipwrightManager.endStroke(shipwrightSessionInstance);
            shipwrightManager.nextTab(shipwrightSessionInstance);
        }

        if (inputManager.bindingClicked(KeyBindings.ROTATE_ITEM, windowInstance)
                || inputManager.bindingClicked(KeyBindings.TURN_RIGHT, windowInstance))
            shipwrightManager.turn(shipwrightSessionInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.TURN_LEFT, windowInstance))
            shipwrightManager.turn(shipwrightSessionInstance, -1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_NEXT, windowInstance))
            shipwrightManager.stepOption(shipwrightSessionInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_PREVIOUS, windowInstance))
            shipwrightManager.stepOption(shipwrightSessionInstance, -1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_UP, windowInstance))
            shipwrightManager.stepDeck(shipwrightSessionInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_DOWN, windowInstance))
            shipwrightManager.stepDeck(shipwrightSessionInstance, -1);

        if (inputManager.bindingClicked(KeyBindings.UNDO, windowInstance))
            shipwrightManager.undo(shipwrightSessionInstance);

        if (inputManager.bindingClicked(KeyBindings.REDO, windowInstance))
            shipwrightManager.redo(shipwrightSessionInstance);

        if (inputManager.bindingClicked(KeyBindings.SAVE, windowInstance))
            shipwrightDialogSystem.save();

        return false;
    }

    // Naming \\

    public void beginNaming() {
        if (isOpen() && !shipwrightSessionInstance.isNaming())
            shipwrightSessionInstance.beginNaming();
    }

    private void updateNaming(WindowInstance windowInstance, Input rawInput) {

        if (inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)) {
            shipwrightSessionInstance.endNaming();
            return;
        }

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            shipwrightManager.confirmName(
                    shipwrightSessionInstance, shipwrightSessionInstance.getNameBuffer().toString().trim());
            return;
        }

        if (NameInputUtility.typeName(
                rawInput, shipwrightSessionInstance.getNameBuffer(), ShipwrightSetting.SHIP_NAME_MAX_LENGTH))
            shipwrightSessionInstance.markChanged();
    }

    // Cursor \\

    private void fitSheet() {

        ElementInstance areaElementInstance = tableMenuInstance.getEntryPoint(ShipwrightSetting.SHIPWRIGHT_ENTRY_SHEET);
        int columns = Math.max(1, shipwrightSessionInstance.getSheetWidth());
        int rows = Math.max(1, shipwrightSessionInstance.getSheetHeight());

        this.cellSize = Math.max(
                0f,
                Math.min(
                        areaElementInstance.getComputedW() / columns,
                        areaElementInstance.getComputedH() / rows));
        this.sheetWidth = columns * cellSize;
        this.sheetHeight = rows * cellSize;
        this.sheetLeft =
                areaElementInstance.getComputedLeft()
                        + (areaElementInstance.getComputedW() - sheetWidth) * EngineSetting.HALF;
        this.sheetBottom =
                areaElementInstance.getComputedTop()
                        + (areaElementInstance.getComputedH() - sheetHeight) * EngineSetting.HALF;
    }

    private void updateCursor(WindowInstance windowInstance, Input rawInput) {

        boolean pointerOver = updatePointer(windowInstance, rawInput);

        stepCursor(windowInstance);

        boolean drawing = inputManager.bindingHeld(KeyBindings.JUMP, windowInstance)
                || pointerOver && rawInput.isMouseDown(Buttons.LEFT);
        boolean erasing = inputManager.bindingHeld(KeyBindings.SPRINT, windowInstance)
                || pointerOver && rawInput.isMouseDown(Buttons.RIGHT);

        if (shipwrightSessionInstance.isStroking() && !drawing && !erasing) {
            shipwrightManager.endStroke(shipwrightSessionInstance);
            return;
        }

        if (!shipwrightSessionInstance.isStroking() && focusedLastFrame && (drawing || erasing))
            shipwrightManager.beginStroke(shipwrightSessionInstance, erasing && !drawing);

        if (shipwrightSessionInstance.isStroking())
            shipwrightManager.strokeAt(
                    shipwrightSessionInstance, shipwrightSessionInstance.getCursorU(),
                    shipwrightSessionInstance.getCursorV());
    }

    private boolean updatePointer(WindowInstance windowInstance, Input rawInput) {

        float mouseX = inputManager.getHoverMouseX(windowInstance);
        float mouseY = inputManager.getHoverMouseY(windowInstance);
        boolean moved = mouseX != pointerX || mouseY != pointerY;
        boolean over = isPointerFree(windowInstance) && cellSize > 0f
                && mouseX >= sheetLeft && mouseX < sheetLeft + sheetWidth
                && mouseY >= sheetBottom && mouseY < sheetBottom + sheetHeight;

        this.pointerX = mouseX;
        this.pointerY = mouseY;

        if (!over)
            return false;

        if (moved || rawInput.isMouseDown(Buttons.LEFT) || rawInput.isMouseDown(Buttons.RIGHT))
            shipwrightSessionInstance.moveCursor(
                    (int) ((mouseX - sheetLeft) / cellSize), (int) ((mouseY - sheetBottom) / cellSize));

        float wheel = rawInput.getScrollY();

        if (wheel != 0f)
            shipwrightManager.stepDeck(shipwrightSessionInstance, wheel > 0f ? 1 : -1);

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

        shipwrightSessionInstance.moveCursor(
                Math.max(
                        0,
                        Math.min(
                                shipwrightSessionInstance.getSheetWidth() - 1,
                                shipwrightSessionInstance.getCursorU() + stepU)),
                Math.max(
                        0,
                        Math.min(
                                shipwrightSessionInstance.getSheetHeight() - 1,
                                shipwrightSessionInstance.getCursorV() + stepV)));
    }

    private boolean isPointerFree(WindowInstance windowInstance) {

        if (windowManager.getHoveredWindow() != windowInstance)
            return false;

        MenuInstance hoveredMenuInstance = elementHitSystem.getHoveredMenu();

        return hoveredMenuInstance == null || hoveredMenuInstance.getWindow() != windowInstance;
    }

    // Labels \\

    private void refreshLabels() {

        if (shipwrightSessionInstance.getRevision() == shownRevision)
            return;

        this.shownRevision = shipwrightSessionInstance.getRevision();

        shipwrightManager.inspect(shipwrightSessionInstance);
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_NAME, resolveName());
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_STATUS, shipwrightSessionInstance.getStatus());
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_TOOL, resolveToolHint());
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_DECK, resolveDeck());
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_INSPECT, resolveInspection());
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_CATALOGUE_TITLE, resolveCatalogueTitle());
        refreshTabs();
        writeSurvey();
    }

    private String resolveName() {

        textStringBuilder.setLength(0);

        if (shipwrightSessionInstance.isNaming())
            return textStringBuilder.append(shipwrightSessionInstance.getNameBuffer())
                    .append(ShipwrightSetting.SHIPWRIGHT_NAME_CARET).toString();

        String displayName = shipwrightSessionInstance.getBlueprint().getDisplayName();

        textStringBuilder.append(displayName.isEmpty() ? ShipwrightSetting.SHIPWRIGHT_NAME_UNNAMED : displayName);

        if (shipwrightSessionInstance.isDirty())
            textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_NAME_DIRTY);

        return textStringBuilder.toString();
    }

    private String resolveToolHint() {

        textStringBuilder.setLength(0);

        return textStringBuilder.append(shipwrightSessionInstance.getTab().getTitle())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_SEPARATOR)
                .append(ShipwrightSetting.SHIPWRIGHT_HINTS[shipwrightSessionInstance.getTab().ordinal()]).toString();
    }

    private String resolveDeck() {

        textStringBuilder.setLength(0);

        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();
        int deck = shipwrightSessionInstance.getDeck();

        textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_DECK).append(deck + 1)
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_OF)
                .append(shipwrightSessionInstance.getBlueprint().getDeckCount());

        if (!shipLayoutStruct.isAfloat() || shipwrightSessionInstance.getBlueprint().getCategory().isFlying())
            return textStringBuilder.toString();

        boolean under = (deck * ShipwrightSetting.SHIP_DECK_HEIGHT + 1) * GeometrySetting.SUB_BLOCK_SIZE
                <= shipLayoutStruct.getDraft();

        return textStringBuilder.append(under
                ? ShipwrightSetting.SHIPWRIGHT_TEXT_UNDER_WATER
                : ShipwrightSetting.SHIPWRIGHT_TEXT_ABOVE_WATER).toString();
    }

    private String resolveInspection() {

        textStringBuilder.setLength(0);

        ShipPickStruct hoverShipPickStruct = shipwrightSessionInstance.getHover();
        ShipwrightTool tool = shipwrightSessionInstance.getTool();
        boolean painted = shipwrightManager.isPaintedHand(shipwrightSessionInstance);

        if (!hoverShipPickStruct.isEmpty()) {

            appendThing(
                    textStringBuilder, hoverShipPickStruct.getTool(), hoverShipPickStruct.getOption(),
                    ShipCellUtility.unpackSpin(hoverShipPickStruct.getCell()));

            if (painted)
                return textStringBuilder.toString();

            appendKeys(textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH), KeyBindings.JUMP,
                    ShipwrightSetting.SHIPWRIGHT_TEXT_LEFT_CLICK).append(ShipwrightSetting.SHIPWRIGHT_TEXT_PICKS_UP)
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA);
            return appendKeys(textStringBuilder, KeyBindings.SPRINT, ShipwrightSetting.SHIPWRIGHT_TEXT_RIGHT_CLICK)
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_TAKES_AWAY).toString();
        }

        if (painted) {

            appendKeys(textStringBuilder, KeyBindings.JUMP, ShipwrightSetting.SHIPWRIGHT_TEXT_LEFT_CLICK)
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_PAINTS).append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA);
            return appendKeys(textStringBuilder, KeyBindings.SPRINT, ShipwrightSetting.SHIPWRIGHT_TEXT_RIGHT_CLICK)
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_ERASES).toString();
        }

        int option = shipwrightManager.getHeldOption(shipwrightSessionInstance);

        if (tool == ShipwrightTool.KIND)
            return textStringBuilder.append(VehicleCategory.VALUES[option].getTitle()).toString();

        if (tool == ShipwrightTool.STYLES)
            return textStringBuilder.append(shipwrightManager.getStyleName(option))
                    .append(shipwrightManager.isDesignOption(option)
                            ? ShipwrightSetting.SHIPWRIGHT_TEXT_GOES_ON_CLOTH
                            : ShipwrightSetting.SHIPWRIGHT_TEXT_DRESSES)
                    .toString();

        if (option == EngineSetting.INDEX_NOT_FOUND && tool != ShipwrightTool.MASTS)
            return textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_NOTHING_IN_HAND).toString();

        if (tool == ShipwrightTool.MASTS)
            textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_NEW_MAST);
        else
            appendThing(textStringBuilder, tool, option, shipwrightSessionInstance.getSpin());

        if (!shipwrightSessionInstance.getPlacementProblem().isEmpty())
            return textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH)
                    .append(shipwrightSessionInstance.getPlacementProblem()).toString();

        return appendKeys(textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH), KeyBindings.JUMP,
                ShipwrightSetting.SHIPWRIGHT_TEXT_LEFT_CLICK).append(ShipwrightSetting.SHIPWRIGHT_TEXT_SETS_DOWN)
                .toString();
    }

    private StringBuilder appendThing(StringBuilder outStringBuilder, ShipwrightTool tool, int option, int spin) {

        outStringBuilder.append(shipwrightManager.getOptionName(shipwrightSessionInstance, tool, option));

        boolean turned = tool == ShipwrightTool.FURNITURE
                || tool == ShipwrightTool.STAIRS && option != ShipClimb.BOARDING.ordinal()
                || tool == ShipwrightTool.OPENINGS && ShipOpening.VALUES[option].isTurned();

        if (turned)
            outStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                    .append(ShipwrightSetting.SHIPWRIGHT_FACINGS[spin]);

        if (tool == ShipwrightTool.MASTS)
            appendMast(outStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA), option);

        return outStringBuilder;
    }

    private StringBuilder appendMast(StringBuilder outStringBuilder, int mastIndex) {

        ShipLayoutStruct shipLayoutStruct = shipwrightSessionInstance.getLayout();

        if (mastIndex < 0 || mastIndex >= shipLayoutStruct.getMastCount())
            return outStringBuilder;

        outStringBuilder.append(shipLayoutStruct.getMastHeight(mastIndex) * GeometrySetting.SUB_BLOCK_SIZE)
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_BLOCKS)
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(shipLayoutStruct.getMastSailCount(mastIndex))
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_SAILS);

        if (shipLayoutStruct.hasCrowsNest(mastIndex))
            outStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_NEST);

        return outStringBuilder;
    }

    private StringBuilder appendKeys(StringBuilder outStringBuilder, Binding binding, String pointer) {
        return outStringBuilder.append(InputNameUtility.getName(binding)).append(pointer);
    }

    private String resolveCatalogueTitle() {

        textStringBuilder.setLength(0);

        int count = shipwrightManager.getOptionCount(shipwrightSessionInstance);

        textStringBuilder.append(shipwrightSessionInstance.getTab().getTitle());

        if (count == 0)
            return textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH)
                    .append(shipwrightSessionInstance.getTab() == ShipwrightTab.MASTS
                            ? ShipwrightSetting.SHIPWRIGHT_TEXT_NO_MASTS
                            : ShipwrightSetting.SHIPWRIGHT_TEXT_NO_CATALOGUE).toString();

        textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH).append(count)
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_TO_CHOOSE);

        return textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH)
                .append(InputNameUtility.getName(KeyBindings.CYCLE_PREVIOUS))
                        .append(ShipwrightSetting.SHIPWRIGHT_TEXT_SLASH)
                .append(InputNameUtility.getName(KeyBindings.CYCLE_NEXT))
                        .append(ShipwrightSetting.SHIPWRIGHT_TEXT_CHOOSES)
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(InputNameUtility.getName(KeyBindings.TURN_LEFT)).append(ShipwrightSetting.SHIPWRIGHT_TEXT_SLASH)
                .append(InputNameUtility.getName(KeyBindings.TURN_RIGHT))
                        .append(ShipwrightSetting.SHIPWRIGHT_TEXT_TURNS)
                .toString();
    }

    private void refreshTabs() {
        for (int i = 0; i < ShipwrightTab.VALUES.length; i++) {

            ElementInstance buttonElementInstance =
                    tableMenuInstance.getEntryPoint(ShipwrightSetting.SHIPWRIGHT_ENTRY_TABS + i);

            if (buttonElementInstance != null)
                buttonElementInstance.setColorOverride(
                        ShipwrightTab.VALUES[i] == shipwrightSessionInstance.getTab()
                                ? pickedTabMenuColorStruct
                                : null);
        }
    }

    // Survey \\

    private void writeSurvey() {

        ShipSurveyStruct shipSurveyStruct = shipwrightSessionInstance.getSurvey();
        ShipBlueprintStruct shipBlueprintStruct = shipwrightSessionInstance.getBlueprint();

        if (shipBlueprintStruct.getCategory().isFlying()) {
            writeFlight(shipSurveyStruct, shipBlueprintStruct);
        } else if (shipSurveyStruct.getDraft() <= 0f) {
            setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_WATER, ShipwrightSetting.SHIPWRIGHT_TEXT_NOT_AFLOAT);
            setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_BUOYANCY,
                    String.format(ShipwrightSetting.SHIPWRIGHT_FORMAT_WEIGHT,
                    shipSurveyStruct.getMass()));
            setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_STABILITY, CraftingSetting.DRAFTING_STATUS_NONE);
            setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_SPEED, CraftingSetting.DRAFTING_STATUS_NONE);
        } else {
            setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_WATER, String.format(ShipwrightSetting.SHIPWRIGHT_FORMAT_WATER,
                    shipSurveyStruct.getDraft(), shipSurveyStruct.getFreeboard()));
            setLabel(
                    ShipwrightSetting.SHIPWRIGHT_ENTRY_BUOYANCY,
                    String.format(
                            ShipwrightSetting.SHIPWRIGHT_FORMAT_BUOYANCY, shipSurveyStruct.getMass(),
                            shipSurveyStruct.getBallast(), shipSurveyStruct.getReserve() * EngineSetting.PERCENT_MAX));
            setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_STABILITY, resolveStability(shipSurveyStruct));
            setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_SPEED, String.format(ShipwrightSetting.SHIPWRIGHT_FORMAT_SPEED,
                    shipSurveyStruct.getBreezeSpeed(), shipSurveyStruct.getGaleSpeed()));
        }

        setLabel(
                ShipwrightSetting.SHIPWRIGHT_ENTRY_SIZE,
                String.format(
                        ShipwrightSetting.SHIPWRIGHT_FORMAT_SIZE, shipSurveyStruct.getLength(),
                        shipSurveyStruct.getBeam(), shipBlueprintStruct.getDeckCount(),
                        shipSurveyStruct.getSailCount()));
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_TRIANGLES,
                String.format(ShipwrightSetting.SHIPWRIGHT_FORMAT_TRIANGLES,
                shipSurveyStruct.getTriangles(), ShipwrightSetting.SHIP_TRIANGLE_LIMIT));
    }

    private void writeFlight(ShipSurveyStruct shipSurveyStruct, ShipBlueprintStruct shipBlueprintStruct) {

        float lift = shipSurveyStruct.getGasLift() + shipSurveyStruct.getThrustLift();

        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_WATER, String.format(shipSurveyStruct.isLifted()
                ? ShipwrightSetting.SHIPWRIGHT_FORMAT_LIFT
                : ShipwrightSetting.SHIPWRIGHT_FORMAT_GROUNDED, lift, shipSurveyStruct.getMass()));
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_BUOYANCY,
                String.format(ShipwrightSetting.SHIPWRIGHT_FORMAT_LIFT_SHARES, shipSurveyStruct.getGasLift(),
                shipSurveyStruct.getThrustLift()));
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_STABILITY, resolveSpace(shipSurveyStruct, shipBlueprintStruct));
        setLabel(ShipwrightSetting.SHIPWRIGHT_ENTRY_SPEED, resolveLanding(shipBlueprintStruct));
    }

    private static String resolveSpace(ShipSurveyStruct shipSurveyStruct, ShipBlueprintStruct shipBlueprintStruct) {

        if (shipSurveyStruct.getThrustLift() <= shipSurveyStruct.getMass())
            return ShipwrightSetting.SHIPWRIGHT_TEXT_SPACE_THRUST;

        if (shipSurveyStruct.isAirtight())
            return ShipwrightSetting.SHIPWRIGHT_TEXT_SPACE_SEALED;

        return shipBlueprintStruct.getMachines(ShipMachine.SHIELD).isEmpty()
                || shipBlueprintStruct.getMachines(ShipMachine.LIFE_SUPPORT).isEmpty()
                        ? ShipwrightSetting.SHIPWRIGHT_TEXT_SPACE_AIR
                        : ShipwrightSetting.SHIPWRIGHT_TEXT_SPACE_SHIELDED;
    }

    private static String resolveLanding(ShipBlueprintStruct shipBlueprintStruct) {

        int legs = shipBlueprintStruct.getMachines(ShipMachine.GEAR).size();

        if (legs > 0)
            return String.format(ShipwrightSetting.SHIPWRIGHT_FORMAT_LEGS, legs);

        return shipBlueprintStruct.getRamps().isEmpty() ? ShipwrightSetting.SHIPWRIGHT_TEXT_NO_LEGS
                : ShipwrightSetting.SHIPWRIGHT_TEXT_RAMP_LEGS;
    }

    private String resolveStability(ShipSurveyStruct shipSurveyStruct) {

        float stable = shipSurveyStruct.getStableDegrees();

        if (stable <= 0f)
            return ShipwrightSetting.SHIPWRIGHT_TEXT_CAPSIZES;

        String format = stable < ShipwrightSetting.SHIPWRIGHT_TENDER_DEGREES
                ? ShipwrightSetting.SHIPWRIGHT_FORMAT_TENDER
                : ShipwrightSetting.SHIPWRIGHT_FORMAT_STABLE;

        return String.format(format, stable);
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
        return isOpen() && shipwrightSessionInstance.getStorage() == DraftStorage.SAVES;
    }

    public ShipwrightSessionInstance getSession() {
        return shipwrightSessionInstance;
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

    public float getSheetWidth() {
        return sheetWidth;
    }

    public float getSheetHeight() {
        return sheetHeight;
    }
}

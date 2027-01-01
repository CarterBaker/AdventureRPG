package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructSiteInstance;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.input.Buttons;
import engine.input.Input;
import engine.input.InputNameUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StructureBenchSystem extends SystemPackage {

    /*
     * The builder's bench in this window, on the ship table's paper. open()
     * surveys the ground about the being using it through
     * ConstructDraftManager and lays the bench menu over the window, a row
     * for every structure offered. The map is worked through a cursor so the
     * bench can be driven without a pointer: the movement bindings step it a
     * block at a time, repeating while held, and the pointer moves it
     * whenever it passes over the map. The jump binding or the left button
     * places the structure chosen at the cursor and the sprint binding or the
     * right button picks up the player's own structure under it to place
     * again, the cycle bindings step the structure chosen and the turn
     * bindings turn it; the pause binding walks away. Whenever the site changes the labels are rewritten and the row
     * of the structure chosen is lit.
     */

    // Internal
    private ConstructDraftManager constructDraftManager;
    private MenuManager menuManager;
    private InputManager inputManager;
    private WindowManager windowManager;
    private ElementHitSystem elementHitSystem;

    // Site
    private ConstructSiteInstance constructSiteInstance;

    // Menu
    private MenuInstance benchMenuInstance;
    private ObjectArrayList<ElementInstance> rows;

    // Input
    private boolean opening;
    private float pointerX;
    private float pointerY;

    // Cursor
    private float repeatCountdown;
    private boolean stepping;

    // Map
    private float mapLeft;
    private float mapBottom;
    private float mapSize;
    private float blockSize;

    // Labels
    private int shownRevision;
    private StringBuilder textStringBuilder;

    // Colors
    private MenuColorStruct chosenMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Menu
        this.rows = new ObjectArrayList<>();

        // Labels
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.textStringBuilder = new StringBuilder();

        // Colors
        this.chosenMenuColorStruct = new MenuColorStruct(ShipwrightSetting.SHIPWRIGHT_PICKED_TOOL_COLOR);
    }

    @Override
    protected void get() {

        this.constructDraftManager = get(ConstructDraftManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
    }

    // Open / Close \\

    public void open(EntityInstance entityInstance) {

        if (isOpen())
            return;

        if (constructSiteInstance == null)
            this.constructSiteInstance = constructDraftManager.createSite();

        if (!constructDraftManager.openSite(constructSiteInstance, entityInstance))
            return;

        this.benchMenuInstance = menuManager.openMenu(WorldSetting.STRUCTURE_BENCH_MENU, context.getWindow());
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.opening = true;
        this.stepping = false;
        injectRows();
    }

    private void injectRows() {

        ObjectArrayList<String> constructNames = constructSiteInstance.getConstructNames();
        ObjectArrayList<String> labels = constructSiteInstance.getLabels();

        rows.clear();

        for (int i = 0; i < constructNames.size(); i++) {

            String constructName = constructNames.get(i);
            String label = labels.get(i);

            rows.add(menuManager.inject(benchMenuInstance, WorldSetting.STRUCTURE_BENCH_ENTRY_LIST,
                    WorldSetting.STRUCTURE_BENCH_TEMPLATE_ROW, element -> {
                        element.setActionArgOverride(constructName);
                        element.findChildById(WorldSetting.STRUCTURE_BENCH_ELEMENT_ROW_LABEL).setFontText(label);
                    }));
        }
    }

    public void close() {

        if (!isOpen())
            return;

        rows.clear();
        this.benchMenuInstance = menuManager.closeMenu(benchMenuInstance);
    }

    // Update \\

    @Override
    protected void update() {

        if (!isOpen())
            return;

        WindowInstance windowInstance = context.getWindow();
        Input rawInput = inputManager.getRawInput(windowInstance);

        constructDraftManager.updateSite(constructSiteInstance);
        fitMap();

        if (opening) {
            this.opening = false;
            this.pointerX = inputManager.getHoverMouseX(windowInstance);
            this.pointerY = inputManager.getHoverMouseY(windowInstance);
        } else if (inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)) {
            close();
            return;
        } else
            updateBindings(windowInstance, rawInput);

        refreshLabels();
    }

    private void updateBindings(WindowInstance windowInstance, Input rawInput) {

        boolean pointerOver = updatePointer(windowInstance, rawInput);

        stepCursor(windowInstance);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_NEXT, windowInstance))
            constructDraftManager.stepSite(constructSiteInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_PREVIOUS, windowInstance))
            constructDraftManager.stepSite(constructSiteInstance, -1);

        if (inputManager.bindingClicked(KeyBindings.ROTATE_ITEM, windowInstance)
                || inputManager.bindingClicked(KeyBindings.TURN_RIGHT, windowInstance))
            constructDraftManager.turnSite(constructSiteInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.TURN_LEFT, windowInstance))
            constructDraftManager.turnSite(constructSiteInstance, -1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_UP, windowInstance))
            constructDraftManager.stepSiteLevel(constructSiteInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_DOWN, windowInstance))
            constructDraftManager.stepSiteLevel(constructSiteInstance, -1);

        if (inputManager.bindingClicked(KeyBindings.JUMP, windowInstance)
                || pointerOver && rawInput.isMouseClicked(Buttons.LEFT))
            constructDraftManager.placeSite(constructSiteInstance);

        if (inputManager.bindingClicked(KeyBindings.SPRINT, windowInstance)
                || pointerOver && rawInput.isMouseClicked(Buttons.RIGHT))
            constructDraftManager.pickUpSite(constructSiteInstance);
    }

    // Cursor \\

    private void fitMap() {

        ElementInstance areaElementInstance = benchMenuInstance.getEntryPoint(WorldSetting.STRUCTURE_BENCH_ENTRY_MAP);

        this.mapSize = Math.max(0f, Math.min(areaElementInstance.getComputedW(), areaElementInstance.getComputedH()));
        this.blockSize = mapSize / WorldSetting.CONSTRUCT_SITE_BLOCKS;
        this.mapLeft =
                areaElementInstance.getComputedLeft()
                        + (areaElementInstance.getComputedW() - mapSize) * EngineSetting.HALF;
        this.mapBottom =
                areaElementInstance.getComputedTop()
                        + (areaElementInstance.getComputedH() - mapSize) * EngineSetting.HALF;
    }

    private boolean updatePointer(WindowInstance windowInstance, Input rawInput) {

        float mouseX = inputManager.getHoverMouseX(windowInstance);
        float mouseY = inputManager.getHoverMouseY(windowInstance);
        boolean moved = mouseX != pointerX || mouseY != pointerY;
        boolean over = isPointerFree(windowInstance) && blockSize > 0f
                && mouseX >= mapLeft && mouseX < mapLeft + mapSize
                && mouseY >= mapBottom && mouseY < mapBottom + mapSize;

        this.pointerX = mouseX;
        this.pointerY = mouseY;

        if (over && (moved || rawInput.isMouseDown(Buttons.LEFT) || rawInput.isMouseDown(Buttons.RIGHT)))
            constructSiteInstance.moveCursor(
                    (int) ((mouseX - mapLeft) / blockSize), (int) ((mouseY - mapBottom) / blockSize));

        return over;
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

        constructSiteInstance.moveCursor(
                constructSiteInstance.getCursorU() + stepU, constructSiteInstance.getCursorV() + stepV);
    }

    private boolean isPointerFree(WindowInstance windowInstance) {

        if (windowManager.getHoveredWindow() != windowInstance)
            return false;

        MenuInstance hoveredMenuInstance = elementHitSystem.getHoveredMenu();

        return hoveredMenuInstance == null || hoveredMenuInstance.getWindow() != windowInstance;
    }

    // Labels \\

    private void refreshLabels() {

        if (constructSiteInstance.getRevision() == shownRevision)
            return;

        this.shownRevision = constructSiteInstance.getRevision();

        setLabel(WorldSetting.STRUCTURE_BENCH_ENTRY_CHOSEN, resolveChosen());
        setLabel(WorldSetting.STRUCTURE_BENCH_ENTRY_STATUS, constructSiteInstance.getStatus());
        setLabel(WorldSetting.STRUCTURE_BENCH_ENTRY_INSPECT, resolveInspection());

        for (int i = 0; i < rows.size(); i++)
            rows.get(i).setColorOverride(i == constructSiteInstance.getChosen() ? chosenMenuColorStruct : null);
    }

    private String resolveChosen() {

        if (!constructSiteInstance.hasChosen())
            return WorldSetting.STRUCTURE_BENCH_TEXT_NONE;

        textStringBuilder.setLength(0);

        return textStringBuilder.append(constructSiteInstance.getLabels().get(constructSiteInstance.getChosen()))
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(WorldSetting.STRUCTURE_TABLE_FACINGS[constructSiteInstance.getCursorTurns()])
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA).append(WorldSetting.STRUCTURE_TABLE_TEXT_STOREY)
                .append(constructSiteInstance.getLevel() + 1).toString();
    }

    private String resolveInspection() {

        textStringBuilder.setLength(0);
        textStringBuilder.append(WorldSetting.STRUCTURE_BENCH_TEXT_BLOCK).append(constructSiteInstance.getCursorU())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA).append(constructSiteInstance.getCursorV())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH);

        if (!constructSiteInstance.isSurveyed())
            return textStringBuilder.append(WorldSetting.CONSTRUCT_SITE_STATUS_SURVEYING).toString();

        int owner = constructSiteInstance.getOwnerAtCursor();

        if (owner != EngineSetting.INDEX_NOT_FOUND)
            return textStringBuilder.append(
                    constructDraftManager.toSiteLabel(constructSiteInstance.getPlacement(owner).getName()))
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH).append(InputNameUtility.getName(KeyBindings.SPRINT))
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_RIGHT_CLICK)
                    .append(WorldSetting.STRUCTURE_BENCH_TEXT_PICKS_UP).toString();

        if (!constructSiteInstance.hasChosen())
            return textStringBuilder.append(WorldSetting.CONSTRUCT_SITE_STATUS_NOTHING).toString();

        if (!constructSiteInstance.fitsAtCursor())
            return textStringBuilder.append(WorldSetting.CONSTRUCT_SITE_REFUSAL_GROUND).toString();

        return textStringBuilder.append(InputNameUtility.getName(KeyBindings.JUMP))
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_LEFT_CLICK)
                .append(constructSiteInstance.getJoinAtCursor() != EngineSetting.INDEX_NOT_FOUND
                        ? WorldSetting.STRUCTURE_BENCH_TEXT_JOINS
                        : WorldSetting.STRUCTURE_BENCH_TEXT_PLACES)
                .append(constructSiteInstance.getPrice()).toString();
    }

    private void setLabel(int entryPoint, String value) {

        ElementInstance labelElementInstance = benchMenuInstance.getEntryPoint(entryPoint);

        if (labelElementInstance != null)
            labelElementInstance.setFontText(value);
    }

    // Accessible \\

    public boolean isOpen() {
        return benchMenuInstance != null;
    }

    public ConstructSiteInstance getSite() {
        return constructSiteInstance;
    }

    public MenuInstance getBenchMenu() {
        return benchMenuInstance;
    }

    public float getMapLeft() {
        return mapLeft;
    }

    public float getMapBottom() {
        return mapBottom;
    }

    public float getMapSize() {
        return mapSize;
    }
}

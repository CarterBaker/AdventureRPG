package application.runtime.structurebench;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructSiteInstance;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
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
    private ConstructSiteInstance site;

    // Menu
    private MenuInstance benchMenu;
    private ObjectArrayList<ElementInstance> rows;

    // Input — the binding that opened the bench is ignored the frame it opens
    private boolean opening;
    private float pointerX;
    private float pointerY;

    // Cursor — seconds until a held movement binding steps the cursor again
    private float repeatCountdown;
    private boolean stepping;

    // Map — the window square the site's blocks are drawn in, and the side of one block in pixels
    private float mapLeft;
    private float mapBottom;
    private float mapSize;
    private float blockSize;

    // Labels
    private int shownRevision;
    private StringBuilder text;

    // Colors
    private MenuColorStruct chosenColor;

    // Base \\

    @Override
    protected void create() {

        // Menu
        this.rows = new ObjectArrayList<>();

        // Labels
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.text = new StringBuilder();

        // Colors
        this.chosenColor = new MenuColorStruct(ShipwrightSetting.SHIPWRIGHT_PICKED_TOOL_COLOR);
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

    // The bench opened about a being; nothing happens while its last survey still runs
    public void open(EntityInstance entity) {

        if (isOpen())
            return;

        if (site == null)
            this.site = constructDraftManager.createSite();

        if (!constructDraftManager.openSite(site, entity))
            return;

        this.benchMenu = menuManager.openMenu(WorldSetting.STRUCTURE_BENCH_MENU, context.getWindow());
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.opening = true;
        this.stepping = false;
        injectRows();
    }

    private void injectRows() {

        ObjectArrayList<String> constructNames = site.getConstructNames();
        ObjectArrayList<String> labels = site.getLabels();

        rows.clear();

        for (int i = 0; i < constructNames.size(); i++) {

            String constructName = constructNames.get(i);
            String label = labels.get(i);

            rows.add(menuManager.inject(benchMenu, WorldSetting.STRUCTURE_BENCH_ENTRY_LIST,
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
        this.benchMenu = menuManager.closeMenu(benchMenu);
    }

    // Update \\

    @Override
    protected void update() {

        if (!isOpen())
            return;

        WindowInstance window = context.getWindow();
        Input rawInput = inputManager.getRawInput(window);

        constructDraftManager.updateSite(site);
        fitMap();

        if (opening) {
            this.opening = false;
            this.pointerX = inputManager.getHoverMouseX(window);
            this.pointerY = inputManager.getHoverMouseY(window);
        } else if (inputManager.bindingClicked(KeyBindings.PAUSE, window)) {
            close();
            return;
        } else
            updateBindings(window, rawInput);

        refreshLabels();
    }

    private void updateBindings(WindowInstance window, Input rawInput) {

        boolean pointerOver = updatePointer(window, rawInput);

        stepCursor(window);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_NEXT, window))
            constructDraftManager.stepSite(site, 1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_PREVIOUS, window))
            constructDraftManager.stepSite(site, -1);

        if (inputManager.bindingClicked(KeyBindings.ROTATE_ITEM, window)
                || inputManager.bindingClicked(KeyBindings.TURN_RIGHT, window))
            constructDraftManager.turnSite(site, 1);

        if (inputManager.bindingClicked(KeyBindings.TURN_LEFT, window))
            constructDraftManager.turnSite(site, -1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_UP, window))
            constructDraftManager.stepSiteLevel(site, 1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_DOWN, window))
            constructDraftManager.stepSiteLevel(site, -1);

        if (inputManager.bindingClicked(KeyBindings.JUMP, window)
                || pointerOver && rawInput.isMouseClicked(Buttons.LEFT))
            constructDraftManager.placeSite(site);

        if (inputManager.bindingClicked(KeyBindings.SPRINT, window)
                || pointerOver && rawInput.isMouseClicked(Buttons.RIGHT))
            constructDraftManager.pickUpSite(site);
    }

    // Cursor \\

    // The site's blocks fitted into the map's area at the largest square that fits, centred
    private void fitMap() {

        ElementInstance area = benchMenu.getEntryPoint(WorldSetting.STRUCTURE_BENCH_ENTRY_MAP);

        this.mapSize = Math.max(0f, Math.min(area.getComputedW(), area.getComputedH()));
        this.blockSize = mapSize / WorldSetting.CONSTRUCT_SITE_BLOCKS;
        this.mapLeft = area.getComputedLeft() + (area.getComputedW() - mapSize) * 0.5f;
        this.mapBottom = area.getComputedTop() + (area.getComputedH() - mapSize) * 0.5f;
    }

    // The cursor put on the block under the pointer once it moves over the map; true while the pointer lies over it
    private boolean updatePointer(WindowInstance window, Input rawInput) {

        float mouseX = inputManager.getHoverMouseX(window);
        float mouseY = inputManager.getHoverMouseY(window);
        boolean moved = mouseX != pointerX || mouseY != pointerY;
        boolean over = isPointerFree(window) && blockSize > 0f
                && mouseX >= mapLeft && mouseX < mapLeft + mapSize
                && mouseY >= mapBottom && mouseY < mapBottom + mapSize;

        this.pointerX = mouseX;
        this.pointerY = mouseY;

        if (over && (moved || rawInput.isMouseDown(Buttons.LEFT) || rawInput.isMouseDown(Buttons.RIGHT)))
            site.moveCursor((int) ((mouseX - mapLeft) / blockSize), (int) ((mouseY - mapBottom) / blockSize));

        return over;
    }

    // A block a press of a movement binding, then again and again while it is held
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

        site.moveCursor(site.getCursorU() + stepU, site.getCursorV() + stepV);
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

        if (site.getRevision() == shownRevision)
            return;

        this.shownRevision = site.getRevision();

        setLabel(WorldSetting.STRUCTURE_BENCH_ENTRY_CHOSEN, resolveChosen());
        setLabel(WorldSetting.STRUCTURE_BENCH_ENTRY_STATUS, site.getStatus());
        setLabel(WorldSetting.STRUCTURE_BENCH_ENTRY_INSPECT, resolveInspection());

        for (int i = 0; i < rows.size(); i++)
            rows.get(i).setColorOverride(i == site.getChosen() ? chosenColor : null);
    }

    // The structure chosen, the way it faces and the storey it is set on
    private String resolveChosen() {

        if (!site.hasChosen())
            return WorldSetting.STRUCTURE_BENCH_TEXT_NONE;

        text.setLength(0);

        return text.append(site.getLabels().get(site.getChosen()))
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(WorldSetting.STRUCTURE_TABLE_FACINGS[site.getCursorTurns()])
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(WorldSetting.STRUCTURE_TABLE_TEXT_STOREY).append(site.getLevel() + 1).toString();
    }

    // The block under the cursor, then the player's structure standing there and how to pick it up, or what placing
    // there does or why it cannot
    private String resolveInspection() {

        text.setLength(0);
        text.append(WorldSetting.STRUCTURE_BENCH_TEXT_BLOCK).append(site.getCursorU())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA).append(site.getCursorV())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH);

        if (!site.isSurveyed())
            return text.append(WorldSetting.CONSTRUCT_SITE_STATUS_SURVEYING).toString();

        int owner = site.getOwnerAtCursor();

        if (owner != EngineSetting.INDEX_NOT_FOUND)
            return text.append(constructDraftManager.toSiteLabel(site.getPlacement(owner).getName()))
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_DASH)
                    .append(InputNameUtility.getName(KeyBindings.SPRINT))
                    .append(ShipwrightSetting.SHIPWRIGHT_TEXT_RIGHT_CLICK)
                    .append(WorldSetting.STRUCTURE_BENCH_TEXT_PICKS_UP).toString();

        if (!site.hasChosen())
            return text.append(WorldSetting.CONSTRUCT_SITE_STATUS_NOTHING).toString();

        if (!site.fitsAtCursor())
            return text.append(WorldSetting.CONSTRUCT_SITE_REFUSAL_GROUND).toString();

        return text.append(InputNameUtility.getName(KeyBindings.JUMP))
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_LEFT_CLICK)
                .append(site.getJoinAtCursor() != EngineSetting.INDEX_NOT_FOUND
                        ? WorldSetting.STRUCTURE_BENCH_TEXT_JOINS
                        : WorldSetting.STRUCTURE_BENCH_TEXT_PLACES).toString();
    }

    private void setLabel(int entryPoint, String value) {

        ElementInstance label = benchMenu.getEntryPoint(entryPoint);

        if (label != null)
            label.setFontText(value);
    }

    // Accessible \\

    public boolean isOpen() {
        return benchMenu != null;
    }

    public ConstructSiteInstance getSite() {
        return site;
    }

    public MenuInstance getBenchMenu() {
        return benchMenu;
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

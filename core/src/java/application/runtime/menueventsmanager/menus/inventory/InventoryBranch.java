package application.runtime.menueventsmanager.menus.inventory;

import application.bootstrap.entitypipeline.player.UseTargetStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import application.runtime.RuntimeSetting;
import application.runtime.inventory.InventoryViewUtility;
import engine.input.Input;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InventoryBranch extends BranchPackage {

    /*
     * Runs the inventory for this context's window. The inventory key shows
     * the equipment board around the framed character preview — turned and
     * panned by dragging, zoomed with the wheel — with the worn bag open in
     * its panel beside it. Activating a chest or bag that lies in the world,
     * or aboard a vehicle, opens it where it lies instead, once nothing rests
     * in its lid's way, the camera left where it was: its panel on the right,
     * the worn bag's on the left. Either closes on the inventory key or Pause,
     * and a container also on being activated again or leaving where it lay,
     * returning any carried item and the camera. Each frame the drag,
     * container and equipment branches settle and redraw what changed. A new
     * item handed in while the cursor is over the open inventory lands where
     * it points. findOpenableContainer() is the one place that decides which
     * container the activate binding would open, from what PlayerManager says
     * that binding would use: the nearer of cargo aboard a vehicle and a world
     * item. setCovered() hides every inventory menu that
     * is showing while another menu, such as the character sheet, stands over
     * the inventory, and shows exactly those again once it is gone; the
     * inventory neither closes nor draws while covered.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private WindowManager windowManager;
    private PlayerManager playerManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private VehicleCargoSystem vehicleCargoSystem;
    private InventoryEquipmentBranch inventoryEquipmentBranch;
    private InventoryContainerBranch inventoryContainerBranch;
    private InventoryDragBranch inventoryDragBranch;

    // State
    private InventorySessionStruct session;

    // Cover — the menus setCovered() hid, shown again when uncovered
    private ObjectArrayList<MenuInstance> coveredMenus;

    // Openable — the container findOpenableContainer() last found, from what the activate binding would use
    private UseTargetStruct useTarget;
    private WorldItemInstance openableWorldItem;
    private VehicleCargoInstance openableCargo;
    private VehicleInstance openableVehicle;

    // Base \\

    @Override
    protected void create() {

        // Cover
        this.coveredMenus = new ObjectArrayList<>();

        // Openable
        this.useTarget = new UseTargetStruct();
    }

    @Override
    protected void get() {
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.playerManager = get(PlayerManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.inventoryEquipmentBranch = get(InventoryEquipmentBranch.class);
        this.inventoryContainerBranch = get(InventoryContainerBranch.class);
        this.inventoryDragBranch = get(InventoryDragBranch.class);
    }

    @Override
    protected void update() {

        WindowInstance window = context.getWindow();

        if (session == null) {
            updateClosed(window);
            return;
        }

        if (session.hasChest() && !isChestWhereItLies(session)) {
            closeMenu();
            return;
        }

        boolean closePressed = inputManager.bindingClicked(KeyBindings.INVENTORY, window)
                || inputManager.bindingClicked(KeyBindings.PAUSE, window)
                || session.hasChest() && inputManager.bindingClicked(KeyBindings.ACTIVATE, window);

        if (closePressed && session.isCloseArmed() && !session.isHolding()) {
            closeMenu();
            return;
        }

        inventoryContainerBranch.update(session);
        inventoryDragBranch.update(session);
        inventoryEquipmentBranch.update(session);

        if (session.hasEquipment()) {
            zoomPreview(session);
            framePreview(session);
        }

        session.setCloseArmed(session.getSceneMenu().isVisible());
    }

    @Override
    protected void dispose() {

        if (session != null)
            inventoryDragBranch.cancel(session);
    }

    // Open / Close \\

    private void updateClosed(WindowInstance window) {

        if (!canOpen(window))
            return;

        if (inputManager.bindingClicked(KeyBindings.INVENTORY, window)) {
            openMenu(window, null, null, null);
            return;
        }

        if (!inputManager.bindingClicked(KeyBindings.ACTIVATE, window))
            return;

        if (findOpenableContainer(window))
            openMenu(window, openableWorldItem, openableCargo, openableVehicle);
    }

    // True when the player faces a container it could open where it lies — whatever the activate binding would
    // use, kept as the openable container — false when it faces none or nothing is open to it now
    public boolean findOpenableContainer(WindowInstance window) {

        this.openableWorldItem = null;
        this.openableCargo = null;
        this.openableVehicle = null;

        if (session != null || !canOpen(window)
                || !playerManager.findUseTargetForWindow(window.getWindowID(), useTarget))
            return false;

        if (useTarget.isAboard()) {

            if (!vehicleCargoSystem.canOpen(useTarget.getVehicle(), useTarget.getCargo()))
                return false;

            this.openableCargo = useTarget.getCargo();
            this.openableVehicle = useTarget.getVehicle();

            return true;
        }

        if (!worldItemPlacementSystem.canOpen(useTarget.getWorldItem()))
            return false;

        this.openableWorldItem = useTarget.getWorldItem();

        return true;
    }

    // True while the opened container still lies where it was opened, in the world or aboard its vehicle
    private boolean isChestWhereItLies(InventorySessionStruct session) {

        if (session.isChestAboard())
            return vehicleCargoSystem.isAboard(session.getChestVehicle(), session.getChestCargo());

        return worldItemPlacementSystem.isPlaced(session.getChestWorldItem());
    }

    private boolean canOpen(WindowInstance window) {
        return playerManager.isPlayingForWindow(window.getWindowID());
    }

    // The scene menu opens first, so its drag surface lies under every other inventory menu
    private void openMenu(
            WindowInstance window,
            WorldItemInstance chestWorldItem,
            VehicleCargoInstance chestCargo,
            VehicleInstance chestVehicle) {

        int windowID = window.getWindowID();
        MenuInstance sceneMenu = menuManager.openMenu(RuntimeSetting.MENU_INVENTORY_SCENE, window);
        MenuInstance equipmentMenu = chestWorldItem == null && chestCargo == null
                ? menuManager.openMenu(RuntimeSetting.MENU_INVENTORY_EQUIPMENT, window)
                : null;

        this.session = new InventorySessionStruct(
                window,
                playerManager.getPlayerForWindow(windowID),
                playerManager.getCameraForWindow(windowID).getDirection(),
                sceneMenu,
                equipmentMenu,
                chestWorldItem,
                chestCargo,
                chestVehicle);

        if (session.hasEquipment()) {
            playerManager.beginCharacterPreview(windowID);
            inventoryEquipmentBranch.populate(session);
        }

        inventoryContainerBranch.update(session);
    }

    public void closeMenu() {

        if (session == null)
            return;

        int windowID = session.getWindow().getWindowID();

        inventoryDragBranch.cancel(session);
        inventoryContainerBranch.closeAll(session);

        if (session.hasEquipment()) {
            menuManager.closeMenu(session.getEquipmentMenu());
            playerManager.endCharacterPreview(windowID);
            playerManager.getCameraForWindow(windowID).setDirection(session.getCameraDirection());
        }

        menuManager.closeMenu(session.getSceneMenu());
        coveredMenus.clear();

        this.session = null;
    }

    // Cover \\

    public void setCovered(boolean covered) {

        if (session == null || session.isCovered() == covered)
            return;

        session.setCovered(covered);

        if (!covered) {

            for (int i = 0; i < coveredMenus.size(); i++)
                coveredMenus.get(i).show();

            coveredMenus.clear();
            return;
        }

        cover(session.getSceneMenu());
        cover(session.getEquipmentMenu());

        for (InventoryViewStruct view : session.getViews()) {
            cover(view.getPanelMenu());
            cover(view.getListMenu());
        }
    }

    private void cover(MenuInstance menu) {

        if (menu == null || !menu.isVisible())
            return;

        menu.hide();
        coveredMenus.add(menu);
    }

    // Receive \\

    // Lands a new item where the cursor points in this window's open inventory, false when it lands nowhere
    public boolean receiveItem(WindowInstance window, ItemInstance itemInstance) {

        InventorySessionStruct session = getSession(window);

        if (session == null || !windowManager.getHoveredWindows().contains(window))
            return false;

        return inventoryDragBranch.receive(
                session,
                itemInstance,
                inputManager.getHoverMouseX(window),
                inputManager.getHoverMouseY(window));
    }

    // Preview \\

    // Dragging across the preview turns the character; dragging up or down pans while zoomed in
    public void rotatePreview(WindowInstance window) {

        InventorySessionStruct session = getSession(window);

        if (session == null || !session.hasEquipment())
            return;

        Input rawInput = inputManager.getRawInput(window);

        playerManager.rotateCharacterPreview(
                window.getWindowID(),
                rawInput.getDeltaX() * RuntimeSetting.INVENTORY_ROTATE_DEGREES_PER_PIXEL);
        session.setPreviewFocus(clampFocus(session, session.getPreviewFocus()
                + rawInput.getDeltaY() * RuntimeSetting.INVENTORY_PREVIEW_PAN_PER_PIXEL / session.getPreviewZoom()));
    }

    // The mouse wheel over the preview zooms in on the character
    private void zoomPreview(InventorySessionStruct session) {

        WindowInstance window = session.getWindow();
        float wheel = inputManager.getRawInput(window).getScrollY();
        ElementInstance preview = session.getEquipmentMenu().getEntryPoint(RuntimeSetting.ENTRY_INVENTORY_PREVIEW);

        if (wheel == 0f || !InventoryViewUtility.isInside(
                preview, inputManager.getHoverMouseX(window), inputManager.getHoverMouseY(window)))
            return;

        float zoom = session.getPreviewZoom() * (float) Math.pow(RuntimeSetting.INVENTORY_PREVIEW_ZOOM_STEP, wheel);

        session.setPreviewZoom(Math.max(
                RuntimeSetting.INVENTORY_PREVIEW_ZOOM_MIN,
                Math.min(RuntimeSetting.INVENTORY_PREVIEW_ZOOM_MAX, zoom)));
        session.setPreviewFocus(clampFocus(session, session.getPreviewFocus()));
    }

    // Keeps the framed share of the character on the character itself at the current zoom
    private float clampFocus(InventorySessionStruct session, float focus) {

        float center = RenderSetting.CHARACTER_PREVIEW_CENTER_HEIGHT;
        float slack = 1f - 1f / session.getPreviewZoom();

        return Math.max(center - slack * center, Math.min(center + slack * (1f - center), focus));
    }

    // Centres the character's focus in the preview window at the largest scale its proportions fit, times the zoom
    private void framePreview(InventorySessionStruct session) {

        WindowInstance window = session.getWindow();
        ElementInstance preview = session.getEquipmentMenu().getEntryPoint(RuntimeSetting.ENTRY_INVENTORY_PREVIEW);
        Vector3 size = session.getPlayer().getSize();
        float width = Math.max(1f, window.getWidth());
        float height = Math.max(1f, window.getHeight());

        if (preview.getComputedW() <= 0f || preview.getComputedH() <= 0f)
            return;

        float characterHeight = Math.min(
                preview.getComputedH(),
                preview.getComputedW() * size.y / Math.max(size.x, size.z))
                * RuntimeSetting.INVENTORY_PREVIEW_FILL * session.getPreviewZoom();
        float centerY = preview.getComputedTop() + preview.getComputedH() * 0.5f
                - (session.getPreviewFocus() - RenderSetting.CHARACTER_PREVIEW_CENTER_HEIGHT) * characterHeight;

        playerManager.frameCharacterPreview(
                window.getWindowID(),
                (preview.getComputedLeft() + preview.getComputedW() * 0.5f) / width * 2f - 1f,
                centerY / height * 2f - 1f,
                characterHeight / height);
    }

    // Accessible \\

    public InventorySessionStruct getSession() {
        return session;
    }

    public InventorySessionStruct getSession(WindowInstance window) {
        return session != null && session.getWindow() == window ? session : null;
    }
}

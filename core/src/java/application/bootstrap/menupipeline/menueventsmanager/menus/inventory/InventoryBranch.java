package application.bootstrap.menupipeline.menueventsmanager.menus.inventory;

import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.entitypipeline.placementmanager.PlacementManager;
import application.bootstrap.entitypipeline.player.UseTargetStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.itempipeline.util.InventoryViewUtility;
import application.bootstrap.menupipeline.MenuSetting;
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
import engine.input.Input;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InventoryBranch extends BranchPackage {

    /*
     * Runs the inventory for this context's window. The inventory key shows the
     * equipment board around the framed character preview — turned and panned
     * by dragging, zoomed with the wheel — with the worn bag open in its panel
     * beside it. Activating a chest or bag that lies in the world, or aboard a
     * vehicle, opens it where it lies instead, once nothing rests in its lid's
     * way, the camera left where it was: its panel on the right, the worn bag's
     * on the left. Either closes on the inventory key or Pause, and a container
     * also on being activated again or leaving where it lay, returning any
     * carried item and the camera. Each frame the drag, container and equipment
     * branches settle and redraw what changed. A new item handed in while the
     * cursor is over the open inventory lands where it points.
     * findOpenableContainer() is the one place that decides which container the
     * activate binding would open, from what PlayerManager says that binding
     * would use: the nearest of cargo aboard a vehicle, one of the dead and a
     * world item. setCovered() hides every inventory menu that is showing while
     * another menu, such as the character sheet, stands over the inventory, and
     * shows exactly those again once it is gone; the inventory neither closes
     * nor draws while covered. At a workshop station the activate key lays a
     * material held in hand on it, and otherwise opens it as a container is,
     * its open top in the middle and the crafting panel of WorkshopBranch where
     * a chest would be; moveTo() has it follow the piece to another station.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private WindowManager windowManager;
    private PlayerManager playerManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private VehicleCargoSystem vehicleCargoSystem;
    private RemainsManager remainsManager;
    private InventoryEquipmentBranch inventoryEquipmentBranch;
    private InventoryContainerBranch inventoryContainerBranch;
    private InventoryDragBranch inventoryDragBranch;
    private InventoryWorkBranch inventoryWorkBranch;
    private PlacementManager placementManager;

    // State
    private InventorySessionInstance inventorySessionInstance;

    // Cover
    private ObjectArrayList<MenuInstance> coveredMenus;

    // Openable
    private UseTargetStruct useTargetStruct;
    private WorldItemInstance openableWorldItemInstance;
    private VehicleCargoInstance openableVehicleCargoInstance;
    private VehicleInstance openableVehicleInstance;
    private RemainsInstance openableRemainsInstance;
    private StationStruct stationStruct;

    // Internal \\

    @Override
    protected void create() {

        // Cover
        this.coveredMenus = new ObjectArrayList<>();

        // Openable
        this.useTargetStruct = new UseTargetStruct();
        this.stationStruct = new StationStruct();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.playerManager = get(PlayerManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.remainsManager = get(RemainsManager.class);
        this.inventoryEquipmentBranch = get(InventoryEquipmentBranch.class);
        this.inventoryContainerBranch = get(InventoryContainerBranch.class);
        this.inventoryDragBranch = get(InventoryDragBranch.class);
        this.inventoryWorkBranch = get(InventoryWorkBranch.class);
        this.placementManager = get(PlacementManager.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (inventorySessionInstance == null) {
            updateClosed(windowInstance);
            return;
        }

        if (inventorySessionInstance.hasChest() && !isChestWhereItLies(inventorySessionInstance)) {
            closeMenu();
            return;
        }

        boolean closePressed =
                inputManager.bindingClicked(KeyBindings.INVENTORY, windowInstance)
                        || inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)
                        || inventorySessionInstance.hasChest()
                                && inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance);

        if (closePressed && inventorySessionInstance.isCloseArmed() && !inventorySessionInstance.isHolding()) {
            closeMenu();
            return;
        }

        inventoryContainerBranch.update(inventorySessionInstance);
        inventoryWorkBranch.update(inventorySessionInstance);
        inventoryDragBranch.update(inventorySessionInstance);
        inventoryEquipmentBranch.update(inventorySessionInstance);

        if (inventorySessionInstance.hasEquipment()) {
            zoomPreview(inventorySessionInstance);
            framePreview(inventorySessionInstance);
        }

        inventorySessionInstance.setCloseArmed(inventorySessionInstance.getSceneMenu().isVisible());
    }

    @Override
    protected void dispose() {
        if (inventorySessionInstance != null)
            inventoryDragBranch.cancel(inventorySessionInstance);
    }

    // Open / Close \\

    private void updateClosed(WindowInstance windowInstance) {

        if (!canOpen(windowInstance))
            return;

        if (inputManager.bindingClicked(KeyBindings.INVENTORY, windowInstance)) {
            openMenu(windowInstance, null, null, null, null);
            return;
        }

        if (!inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance))
            return;

        if (findOpenableContainer(windowInstance)
                && !(fillOpenableStation(stationStruct) && layOnStation(windowInstance)))
            openMenu(
                    windowInstance, openableWorldItemInstance, openableVehicleCargoInstance, openableVehicleInstance,
                    openableRemainsInstance);
    }

    private boolean layOnStation(WindowInstance windowInstance) {
        return placementManager.layOnStation(
                playerManager.getPlayerForWindow(windowInstance.getWindowID()), stationStruct);
    }

    public boolean fillOpenableStation(StationStruct stationStruct) {

        if (openableVehicleCargoInstance != null)
            stationStruct.setCargo(openableVehicleInstance, openableVehicleCargoInstance);
        else if (openableWorldItemInstance != null)
            stationStruct.setWorldItem(openableWorldItemInstance);
        else
            return false;

        return stationStruct.getItemDefinitionHandle().getStation() == ItemStation.WORKSHOP;
    }

    public void moveTo(StationStruct stationStruct) {
        if (inventorySessionInstance != null)
            inventorySessionInstance.moveChest(stationStruct);
    }

    public boolean findOpenableContainer(WindowInstance windowInstance) {

        this.openableWorldItemInstance = null;
        this.openableVehicleCargoInstance = null;
        this.openableVehicleInstance = null;
        this.openableRemainsInstance = null;

        if (inventorySessionInstance != null || !canOpen(windowInstance)
                || !playerManager.findUseTargetForWindow(windowInstance.getWindowID(), useTargetStruct))
            return false;

        if (useTargetStruct.isRemains()) {
            this.openableRemainsInstance = useTargetStruct.getRemains();
            return true;
        }

        if (useTargetStruct.isAboard()) {

            if (!vehicleCargoSystem.canOpen(useTargetStruct.getVehicle(), useTargetStruct.getCargo()))
                return false;

            this.openableVehicleCargoInstance = useTargetStruct.getCargo();
            this.openableVehicleInstance = useTargetStruct.getVehicle();
            return true;
        }

        if (!worldItemPlacementSystem.canOpen(useTargetStruct.getWorldItem()))
            return false;

        this.openableWorldItemInstance = useTargetStruct.getWorldItem();

        return true;
    }

    private boolean isChestWhereItLies(InventorySessionInstance inventorySessionInstance) {

        if (inventorySessionInstance.getChestRemains() != null)
            return remainsManager.isLying(inventorySessionInstance.getChestRemains());

        if (inventorySessionInstance.isChestAboard())
            return vehicleCargoSystem.isAboard(
                    inventorySessionInstance.getChestVehicle(), inventorySessionInstance.getChestCargo());

        return worldItemPlacementSystem.isPlaced(inventorySessionInstance.getChestWorldItem());
    }

    private boolean canOpen(WindowInstance windowInstance) {
        return playerManager.isPlayingForWindow(windowInstance.getWindowID());
    }

    private void openMenu(
            WindowInstance windowInstance,
            WorldItemInstance chestWorldItemInstance,
            VehicleCargoInstance chestVehicleCargoInstance,
            VehicleInstance chestVehicleInstance,
            RemainsInstance chestRemainsInstance) {

        int windowID = windowInstance.getWindowID();
        MenuInstance sceneMenuInstance = menuManager.openMenu(MenuSetting.MENU_INVENTORY_SCENE, windowInstance);
        MenuInstance equipmentMenuInstance = chestWorldItemInstance == null && chestVehicleCargoInstance == null
                && chestRemainsInstance == null
                ? menuManager.openMenu(MenuSetting.MENU_INVENTORY_EQUIPMENT, windowInstance)
                : null;

        this.inventorySessionInstance = create(InventorySessionInstance.class);

        inventorySessionInstance.constructor(
                windowInstance,
                playerManager.getPlayerForWindow(windowID),
                playerManager.getCameraForWindow(windowID).getDirection(),
                sceneMenuInstance,
                equipmentMenuInstance,
                chestWorldItemInstance,
                chestVehicleCargoInstance,
                chestVehicleInstance,
                chestRemainsInstance);

        if (inventorySessionInstance.hasEquipment()) {
            playerManager.beginCharacterPreview(windowID);
            inventoryEquipmentBranch.populate(inventorySessionInstance);
        }

        inventoryContainerBranch.update(inventorySessionInstance);
    }

    public void closeMenu() {

        if (inventorySessionInstance == null)
            return;

        int windowID = inventorySessionInstance.getWindow().getWindowID();

        inventoryDragBranch.cancel(inventorySessionInstance);
        inventoryContainerBranch.closeAll(inventorySessionInstance);

        if (inventorySessionInstance.hasEquipment()) {
            menuManager.closeMenu(inventorySessionInstance.getEquipmentMenu());
            playerManager.endCharacterPreview(windowID);
            playerManager.getCameraForWindow(windowID).setDirection(inventorySessionInstance.getCameraDirection());
        }

        menuManager.closeMenu(inventorySessionInstance.getSceneMenu());
        coveredMenus.clear();

        this.inventorySessionInstance = null;
    }

    // Cover \\

    public void setCovered(boolean covered) {

        if (inventorySessionInstance == null || inventorySessionInstance.isCovered() == covered)
            return;

        inventorySessionInstance.setCovered(covered);

        if (!covered) {

            for (int i = 0; i < coveredMenus.size(); i++)
                coveredMenus.get(i).show();

            coveredMenus.clear();
            return;
        }

        cover(inventorySessionInstance.getSceneMenu());
        cover(inventorySessionInstance.getEquipmentMenu());

        for (InventoryViewStruct inventoryViewStruct : inventorySessionInstance.getViews()) {
            cover(inventoryViewStruct.getPanelMenu());
            cover(inventoryViewStruct.getListMenu());
        }
    }

    private void cover(MenuInstance menuInstance) {

        if (menuInstance == null || !menuInstance.isVisible())
            return;

        menuInstance.hide();
        coveredMenus.add(menuInstance);
    }

    // Receive \\

    public boolean receiveItem(WindowInstance windowInstance, ItemInstance itemInstance) {

        InventorySessionInstance inventorySessionInstance = getSession(windowInstance);

        if (inventorySessionInstance == null || !windowManager.getHoveredWindows().contains(windowInstance))
            return false;

        return inventoryDragBranch.receive(
                inventorySessionInstance,
                itemInstance,
                inputManager.getHoverMouseX(windowInstance),
                inputManager.getHoverMouseY(windowInstance));
    }

    // Preview \\

    public void rotatePreview(WindowInstance windowInstance) {

        InventorySessionInstance inventorySessionInstance = getSession(windowInstance);

        if (inventorySessionInstance == null || !inventorySessionInstance.hasEquipment())
            return;

        Input rawInput = inputManager.getRawInput(windowInstance);

        playerManager.rotateCharacterPreview(
                windowInstance.getWindowID(),
                rawInput.getDeltaX() * ItemSetting.INVENTORY_ROTATE_DEGREES_PER_PIXEL,
                0f);

        float panFocus = rawInput.getDeltaY() * ItemSetting.INVENTORY_PREVIEW_PAN_PER_PIXEL
                / inventorySessionInstance.getPreviewZoom();

        inventorySessionInstance.setPreviewFocus(
                clampFocus(inventorySessionInstance, inventorySessionInstance.getPreviewFocus() + panFocus));
    }

    private void zoomPreview(InventorySessionInstance inventorySessionInstance) {

        WindowInstance windowInstance = inventorySessionInstance.getWindow();
        float wheel = inputManager.getRawInput(windowInstance).getScrollY();
        ElementInstance previewElementInstance =
                inventorySessionInstance.getEquipmentMenu().getEntryPoint(MenuSetting.ENTRY_INVENTORY_PREVIEW);

        if (wheel == 0f
                || !InventoryViewUtility.isInside(
                        previewElementInstance, inputManager.getHoverMouseX(windowInstance),
                        inputManager.getHoverMouseY(windowInstance)))
            return;

        float zoom = inventorySessionInstance.getPreviewZoom()
                * (float) Math.pow(ItemSetting.INVENTORY_PREVIEW_ZOOM_STEP, wheel);

        inventorySessionInstance.setPreviewZoom(Math.max(
                ItemSetting.INVENTORY_PREVIEW_ZOOM_MIN,
                Math.min(ItemSetting.INVENTORY_PREVIEW_ZOOM_MAX, zoom)));
        inventorySessionInstance.setPreviewFocus(
                clampFocus(inventorySessionInstance, inventorySessionInstance.getPreviewFocus()));
    }

    private float clampFocus(InventorySessionInstance inventorySessionInstance, float focus) {

        float center = RenderSetting.CHARACTER_PREVIEW_CENTER_HEIGHT;
        float slack = 1f - 1f / inventorySessionInstance.getPreviewZoom();

        return Math.max(center - slack * center, Math.min(center + slack * (1f - center), focus));
    }

    private void framePreview(InventorySessionInstance inventorySessionInstance) {

        WindowInstance windowInstance = inventorySessionInstance.getWindow();
        ElementInstance previewElementInstance =
                inventorySessionInstance.getEquipmentMenu().getEntryPoint(MenuSetting.ENTRY_INVENTORY_PREVIEW);
        Vector3 size = inventorySessionInstance.getPlayer().getSize();
        float width = Math.max(1f, windowInstance.getWidth());
        float height = Math.max(1f, windowInstance.getHeight());

        if (previewElementInstance.getComputedW() <= 0f || previewElementInstance.getComputedH() <= 0f)
            return;

        float characterHeight = Math.min(
                previewElementInstance.getComputedH(),
                previewElementInstance.getComputedW() * size.y / Math.max(size.x, size.z))
                * ItemSetting.INVENTORY_PREVIEW_FILL * inventorySessionInstance.getPreviewZoom();
        float focusOffset = inventorySessionInstance.getPreviewFocus() - RenderSetting.CHARACTER_PREVIEW_CENTER_HEIGHT;
        float centerY = previewElementInstance.getComputedTop()
                + previewElementInstance.getComputedH() * EngineSetting.HALF - focusOffset * characterHeight;

        float centerX = previewElementInstance.getComputedLeft()
                + previewElementInstance.getComputedW() * EngineSetting.HALF;

        playerManager.frameCharacterPreview(
                windowInstance.getWindowID(),
                centerX / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                centerY / height * EngineSetting.CLIP_SPACE_SPAN - 1f,
                characterHeight / height);
    }

    // Accessible \\

    public InventorySessionInstance getSession() {
        return inventorySessionInstance;
    }

    public InventorySessionInstance getSession(WindowInstance windowInstance) {
        return inventorySessionInstance != null && inventorySessionInstance.getWindow() == windowInstance
                ? inventorySessionInstance
                : null;
    }
}

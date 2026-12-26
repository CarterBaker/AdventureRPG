package application.bootstrap.menupipeline.menueventsmanager.menus.inventory;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemcategory.ItemCategoryHandle;
import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.itempipeline.itemdefinition.ContainerSpaceStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.itempipeline.util.InventoryViewUtility;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.ProgressionDisplayBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;
import engine.input.InputNameUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InventoryContainerBranch extends BranchPackage {

    /*
     * Opens containers, each in its own panel: the worn bag on the left and,
     * on the right, a chest or bag opened where it lies. A panel shows its
     * container from above through its own camera, so the whole inside is in
     * reach — tilted and turned by dragging beside it, brought closer with the
     * wheel — and a list of its contents, grouped by category, toggles over
     * it. A container opened where it lies, in the world or aboard a vehicle,
     * is drawn open where it stands: its lid is left off, and only a space
     * inside its own model is ever shown there, never a pocket. Every frame
     * each open view is framed anew, and lists rebuild only when their
     * container changes. Gear in a list is named in its tier's colour.
     * Pressing an item in any panel picks it up. A workshop station shows its
     * open top in the middle, in a panel of its own without a list, saying
     * what comes next, and is never hidden where it stands; the piece worked
     * on lies fast on it.
     */

    // Internal
    private MenuManager menuManager;
    private ItemCategoryManager itemCategoryManager;
    private InputManager inputManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private VehicleCargoSystem vehicleCargoSystem;
    private InventoryBranch inventoryBranch;
    private InventoryDragBranch inventoryDragBranch;
    private InventoryWorkBranch inventoryWorkBranch;
    private ProgressionDisplayBranch progressionDisplayBranch;

    // State
    private boolean[] container2ListShown;

    // Scratch
    private Vector3 rayOrigin;
    private Vector3 rayDirection;
    private ObjectArrayList<ContainerSlotStruct> categorySlots;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.container2ListShown = new boolean[InventoryContainer.VALUES.length];

        // Scratch
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();
        this.categorySlots = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.itemCategoryManager = get(ItemCategoryManager.class);
        this.inputManager = get(InputManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.inventoryBranch = get(InventoryBranch.class);
        this.inventoryDragBranch = get(InventoryDragBranch.class);
        this.inventoryWorkBranch = get(InventoryWorkBranch.class);
        this.progressionDisplayBranch = get(ProgressionDisplayBranch.class);
    }

    // Update \\

    void update(InventorySessionInstance inventorySessionInstance) {
        for (InventoryViewStruct inventoryViewStruct : inventorySessionInstance.getViews()) {

            syncView(inventorySessionInstance, inventoryViewStruct);

            if (!inventoryViewStruct.isOpen())
                continue;

            syncList(inventorySessionInstance, inventoryViewStruct);
            placeView(inventorySessionInstance, inventoryViewStruct);
            refreshView(inventoryViewStruct);
            zoomView(inventorySessionInstance, inventoryViewStruct);
        }
    }

    // Views \\

    private void syncView(InventorySessionInstance inventorySessionInstance, InventoryViewStruct inventoryViewStruct) {

        ItemInstance containerItemInstance =
                resolveContainerItem(inventorySessionInstance, inventoryViewStruct.getInventoryContainer());

        if (inventoryViewStruct.getContainerItem() == containerItemInstance)
            return;

        closeView(inventoryViewStruct);

        if (containerItemInstance != null)
            openView(inventorySessionInstance, inventoryViewStruct, containerItemInstance);
    }

    private ItemInstance resolveContainerItem(
            InventorySessionInstance inventorySessionInstance,
            InventoryContainer inventoryContainer) {

        if (inventoryContainer == InventoryContainer.BACKPACK)
            return inventorySessionInstance.getInventory().getItem(
                    inventorySessionInstance.getInventory().getPackBox());

        if (!inventorySessionInstance.hasChest())
            return null;

        if (inventorySessionInstance.getChestRemains() != null)
            return inventorySessionInstance.getChestRemains().getVessel();

        return inventorySessionInstance.isChestAboard()
                ? inventorySessionInstance.getChestCargo().getItemInstance()
                : worldItemPlacementSystem.resolveItemInstance(inventorySessionInstance.getChestWorldItem());
    }

    private void openView(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct,
            ItemInstance containerItemInstance) {

        InventoryContainer inventoryContainer = inventoryViewStruct.getInventoryContainer();
        boolean chest = inventoryContainer == InventoryContainer.CHEST;
        WorldItemInstance worldItemInstance = chest ? inventorySessionInstance.getChestWorldItem() : null;
        VehicleCargoInstance vehicleCargoInstance = chest ? inventorySessionInstance.getChestCargo() : null;
        VehicleInstance vehicleInstance = chest ? inventorySessionInstance.getChestVehicle() : null;
        MenuInstance panelMenuInstance =
                menuManager.openMenu(resolvePanelMenuName(inventoryContainer, containerItemInstance),
                        inventorySessionInstance.getWindow());

        inventoryViewStruct.open(
                containerItemInstance, worldItemInstance, vehicleCargoInstance, vehicleInstance, panelMenuInstance);

        panelMenuInstance.getEntryPoint(MenuSetting.ENTRY_CONTAINER_TITLE)
                .setFontText(containerItemInstance.getItemDefinitionHandle().getDisplayName());
        panelMenuInstance.getEntryPoint(
                MenuSetting.ENTRY_CONTAINER_HINT).setFontText(resolveHint(inventoryViewStruct));

        if (inventoryViewStruct.isStation())
            return;

        panelMenuInstance.getEntryPoint(MenuSetting.ENTRY_CONTAINER_TOGGLE_LABEL)
                .setFontText(MenuSetting.INVENTORY_TEXT_SHOW_LIST);

        if (inventoryViewStruct.isInWorld())
            setOpenWhereItLies(inventoryViewStruct, true);
    }

    private String resolvePanelMenuName(InventoryContainer inventoryContainer, ItemInstance containerItemInstance) {
        return containerItemInstance.getItemDefinitionHandle().getStation() == ItemStation.WORKSHOP
                ? MenuSetting.MENU_INVENTORY_STATION
                : inventoryContainer.getPanelMenuName();
    }

    private String resolveHint(InventoryViewStruct inventoryViewStruct) {

        if (inventoryViewStruct.isStation())
            return MenuSetting.WORKSHOP_TEXT_HINT;

        if (inventoryViewStruct.getInventoryContainer() == InventoryContainer.BACKPACK)
            return String.format(
                    MenuSetting.INVENTORY_FORMAT_VIEW_HINT, InputNameUtility.getName(KeyBindings.ROTATE_ITEM));

        return String.format(
                MenuSetting.INVENTORY_FORMAT_CHEST_HINT,
                InputNameUtility.getName(KeyBindings.ACTIVATE),
                InputNameUtility.getName(KeyBindings.INVENTORY),
                InputNameUtility.getName(KeyBindings.PAUSE));
    }

    private void closeView(InventoryViewStruct inventoryViewStruct) {

        if (!inventoryViewStruct.isOpen())
            return;

        closeList(inventoryViewStruct);
        menuManager.closeMenu(inventoryViewStruct.getPanelMenu());

        if (inventoryViewStruct.isInWorld() && !inventoryViewStruct.isStation())
            setOpenWhereItLies(inventoryViewStruct, false);

        inventoryViewStruct.close();
    }

    private void setOpenWhereItLies(InventoryViewStruct inventoryViewStruct, boolean open) {
        if (inventoryViewStruct.isAboard())
            vehicleCargoSystem.setOpen(inventoryViewStruct.getCargo(), open);
        else
            worldItemPlacementSystem.setItemOpen(inventoryViewStruct.getWorldItem(), open);
    }

    void closeAll(InventorySessionInstance inventorySessionInstance) {
        for (InventoryViewStruct inventoryViewStruct : inventorySessionInstance.getViews())
            closeView(inventoryViewStruct);
    }

    // Placement \\

    private void placeView(InventorySessionInstance inventorySessionInstance, InventoryViewStruct inventoryViewStruct) {

        WindowInstance windowInstance = inventorySessionInstance.getWindow();
        ElementInstance areaElementInstance = inventoryViewStruct.getAreaElement();

        if (inventoryViewStruct.isInWorld())
            inventoryViewStruct.setWorldPlaced(placeInWorld(inventorySessionInstance, inventoryViewStruct));

        inventoryViewStruct.setShown(
                !inventoryViewStruct.hasList() && areaElementInstance.getComputedW() > 0f
                        && areaElementInstance.getComputedH() > 0f);

        if (!inventoryViewStruct.isShown())
            return;

        ContainerSpaceStruct containerSpaceStruct =
                inventoryViewStruct.getContainerItem().getItemDefinitionHandle().getContainerSpace();

        InventoryViewUtility.composeContainerMatrix(
                inventoryViewStruct.getYaw(), containerSpaceStruct,
                inventoryViewStruct.getContainerMatrix());
        InventoryViewUtility.composePanelViewProjection(
                areaElementInstance,
                containerSpaceStruct,
                inventoryViewStruct.getPitch(),
                inventoryViewStruct.getZoom() * Math.min(1f, containerSpaceStruct.getFrameReach()
                        / Math.max(1f, inventoryViewStruct.getContainerInstance().resolveReach(
                        containerSpaceStruct.getFrameCenter()))),
                windowInstance.getWidth(),
                windowInstance.getHeight(),
                inventoryViewStruct.getViewProjection());
        inventoryViewStruct.resolvePickMatrix();
    }

    private boolean placeInWorld(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct) {

        EntityInstance playerEntityInstance = inventorySessionInstance.getPlayer();

        if (inventoryViewStruct.isAboard())
            return vehicleCargoSystem.composeTransform(
                    inventoryViewStruct.getVehicle(),
                    inventoryViewStruct.getCargo(),
                    playerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                    inventoryViewStruct.getWorldItemMatrix());

        return worldItemPlacementSystem.composeTransform(
                inventoryViewStruct.getWorldItem(),
                playerEntityInstance.getWorldHandle(),
                playerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                inventoryViewStruct.getWorldItemMatrix());
    }

    private void zoomView(InventorySessionInstance inventorySessionInstance, InventoryViewStruct inventoryViewStruct) {

        WindowInstance windowInstance = inventorySessionInstance.getWindow();
        float wheel = inputManager.getRawInput(windowInstance).getScrollY();

        if (wheel == 0f || !inventoryViewStruct.isShown() || !InventoryViewUtility.isInside(
                inventoryViewStruct.getAreaElement(),
                inputManager.getHoverMouseX(windowInstance),
                inputManager.getHoverMouseY(windowInstance)))
            return;

        inventoryViewStruct.zoom((float) Math.pow(ItemSetting.INVENTORY_VIEW_ZOOM_STEP, wheel));
    }

    // List \\

    private void syncList(InventorySessionInstance inventorySessionInstance, InventoryViewStruct inventoryViewStruct) {

        boolean listShown = container2ListShown[inventoryViewStruct.getInventoryContainer().ordinal()]
                && !inventoryViewStruct.isStation();

        if (listShown && !inventoryViewStruct.hasList())
            inventoryViewStruct.setListMenu(openList(inventorySessionInstance, inventoryViewStruct));

        if (!listShown)
            closeList(inventoryViewStruct);
    }

    private MenuInstance openList(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct) {

        MenuInstance menuInstance = menuManager.openMenu(
                inventoryViewStruct.getInventoryContainer().getListMenuName(), inventorySessionInstance.getWindow());

        menuInstance.getEntryPoint(MenuSetting.ENTRY_LIST_TITLE)
                .setFontText(inventoryViewStruct.getContainerItem().getItemDefinitionHandle().getDisplayName());
        menuInstance.getEntryPoint(
                MenuSetting.ENTRY_LIST_TOGGLE_LABEL).setFontText(MenuSetting.INVENTORY_TEXT_HIDE_LIST);

        return menuInstance;
    }

    private void closeList(InventoryViewStruct inventoryViewStruct) {

        if (!inventoryViewStruct.hasList())
            return;

        menuManager.closeMenu(inventoryViewStruct.getListMenu());
        inventoryViewStruct.setListMenu(null);
    }

    private void refreshView(InventoryViewStruct inventoryViewStruct) {

        ContainerInstance containerInstance = inventoryViewStruct.getContainerInstance();

        if (containerInstance.getRevision() == inventoryViewStruct.getListedRevision())
            return;

        String weight = String.format(MenuSetting.INVENTORY_FORMAT_HOLDING, containerInstance.getContentWeight());

        inventoryViewStruct.setListedRevision(containerInstance.getRevision());
        inventoryViewStruct.getPanelMenu().getEntryPoint(MenuSetting.ENTRY_CONTAINER_WEIGHT).setFontText(weight);

        if (!inventoryViewStruct.hasList())
            return;

        MenuInstance menuInstance = inventoryViewStruct.getListMenu();

        menuInstance.getEntryPoint(MenuSetting.ENTRY_LIST_WEIGHT).setFontText(weight);
        menuManager.ejectAll(menuInstance, MenuSetting.ENTRY_LIST_ROWS);
        inventoryViewStruct.clearRows();

        if (containerInstance.isEmpty()) {
            menuManager.inject(menuInstance, MenuSetting.ENTRY_LIST_ROWS, MenuSetting.MENU_INVENTORY_LIST_EMPTY);
            return;
        }

        for (short itemCategoryID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                itemCategoryID < itemCategoryManager.getItemCategoryIDCount(); itemCategoryID++)
            injectCategory(
                    inventoryViewStruct, itemCategoryManager.getItemCategoryHandleFromItemCategoryID(itemCategoryID));
    }

    private void injectCategory(InventoryViewStruct inventoryViewStruct, ItemCategoryHandle itemCategoryHandle) {

        ObjectArrayList<ContainerSlotStruct> slots = inventoryViewStruct.getContainerInstance().getSlots();

        categorySlots.clear();

        for (int i = 0; i < slots.size(); i++)
            if (slots.get(i).getItemInstance().getItemDefinitionHandle().getItemCategoryID()
                    == itemCategoryHandle.getItemCategoryID())
                categorySlots.add(slots.get(i));

        if (categorySlots.isEmpty())
            return;

        categorySlots.sort((first, second) -> first.getItemInstance().getItemDefinitionHandle().getDisplayName()
                .compareTo(second.getItemInstance().getItemDefinitionHandle().getDisplayName()));

        menuManager.inject(
                inventoryViewStruct.getListMenu(), MenuSetting.ENTRY_LIST_ROWS,
                MenuSetting.MENU_INVENTORY_LIST_HEADER,
                header -> header.setFontText(itemCategoryHandle.getDisplayName()));

        for (int i = 0; i < categorySlots.size(); i++)
            injectRow(inventoryViewStruct, categorySlots.get(i).getItemInstance());
    }

    private void injectRow(InventoryViewStruct inventoryViewStruct, ItemInstance itemInstance) {

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();
        String argument = inventoryViewStruct.getInventoryContainer().name()
                + MenuSetting.INVENTORY_ARGUMENT_SEPARATOR
                + inventoryViewStruct.getRowItems().size();

        ElementInstance rowElementInstance =
                menuManager.inject(inventoryViewStruct.getListMenu(), MenuSetting.ENTRY_LIST_ROWS,
                        MenuSetting.MENU_INVENTORY_LIST_ROW, element -> {
                    ElementInstance nameElementInstance =
                            element.findChildById(MenuSetting.ELEMENT_INVENTORY_ROW_NAME);
                    MenuColorStruct tierMenuColorStruct =
                            progressionDisplayBranch.getTierColor(itemInstance.getTierID());

                    element.setOnDragArgOverride(argument);
                    nameElementInstance.setFontText(toRowName(itemInstance));
                    element.findChildById(MenuSetting.ELEMENT_INVENTORY_ROW_WEIGHT).setFontText(
                            String.format(MenuSetting.INVENTORY_FORMAT_WEIGHT, itemInstance.getTotalWeight()));

                    if (tierMenuColorStruct != null)
                        nameElementInstance.setColorOverride(tierMenuColorStruct);
                });

        inventoryViewStruct.addRow(itemInstance, rowElementInstance);
    }

    private String toRowName(ItemInstance itemInstance) {

        String displayName = itemInstance.getItemDefinitionHandle().getDisplayName();

        if (itemInstance.getStackCount() == 1)
            return displayName;

        return String.format(MenuSetting.INVENTORY_FORMAT_STACK_NAME, displayName, itemInstance.getStackCount());
    }

    // Toggle \\

    public void toggleList(String inventoryContainerName, WindowInstance windowInstance) {

        if (inventoryBranch.getSession(windowInstance) == null)
            return;

        int index = InventoryContainer.valueOf(inventoryContainerName).ordinal();

        container2ListShown[index] = !container2ListShown[index];
    }

    // Drag \\

    public void dragView(String inventoryContainerName, WindowInstance windowInstance) {

        InventorySessionInstance inventorySessionInstance = inventoryBranch.getSession(windowInstance);

        if (inventorySessionInstance == null)
            return;

        InventoryViewStruct inventoryViewStruct =
                inventorySessionInstance.getView(InventoryContainer.valueOf(inventoryContainerName));

        switch (inventorySessionInstance.getDragMode()) {

            case NONE -> {

                if (pickUpAt(inventorySessionInstance, windowInstance))
                    return;

                inventorySessionInstance.setDragMode(
                        inventoryViewStruct.isShown() ? InventoryDragMode.TURN_VIEW : InventoryDragMode.SPENT);
            }

            case TURN_VIEW -> {

                Input rawInput = inputManager.getRawInput(windowInstance);

                inventoryViewStruct.turn(
                        rawInput.getDeltaX() * ItemSetting.INVENTORY_VIEW_TURN_DEGREES_PER_PIXEL,
                        rawInput.getDeltaY() * ItemSetting.INVENTORY_VIEW_TURN_DEGREES_PER_PIXEL);
            }

            default -> {
            }
        }
    }

    public void dragScene(WindowInstance windowInstance) {

        InventorySessionInstance inventorySessionInstance = inventoryBranch.getSession(windowInstance);

        if (inventorySessionInstance == null || inventorySessionInstance.getDragMode() != InventoryDragMode.NONE)
            return;

        if (!pickUpAt(inventorySessionInstance, windowInstance))
            inventorySessionInstance.setDragMode(InventoryDragMode.SPENT);
    }

    private boolean pickUpAt(InventorySessionInstance inventorySessionInstance, WindowInstance windowInstance) {

        float x = inputManager.getHoverMouseX(windowInstance);
        float y = inputManager.getHoverMouseY(windowInstance);

        for (InventoryViewStruct inventoryViewStruct : inventorySessionInstance.getViews()) {

            ContainerSlotStruct containerSlotStruct = pickSlot(inventorySessionInstance, inventoryViewStruct, x, y);

            if (containerSlotStruct == null)
                continue;

            if (inventoryWorkBranch.isPiece(inventoryViewStruct, containerSlotStruct.getItemInstance())) {
                inventorySessionInstance.setDragMode(InventoryDragMode.WORK);
                return true;
            }

            inventoryDragBranch.pickUpFromView(
                    inventorySessionInstance, inventoryViewStruct, containerSlotStruct, x, y);
            return true;
        }

        return false;
    }

    public void dragRow(String argument, WindowInstance windowInstance) {

        InventorySessionInstance inventorySessionInstance = inventoryBranch.getSession(windowInstance);

        if (inventorySessionInstance == null || inventorySessionInstance.getDragMode() != InventoryDragMode.NONE)
            return;

        String[] parts = argument.split(MenuSetting.INVENTORY_ARGUMENT_SEPARATOR);
        InventoryViewStruct inventoryViewStruct =
                inventorySessionInstance.getView(InventoryContainer.valueOf(parts[0]));
        int rowIndex = Integer.parseInt(parts[1]);

        if (!inventoryViewStruct.isOpen() || rowIndex >= inventoryViewStruct.getRowItems().size()) {
            inventorySessionInstance.setDragMode(InventoryDragMode.SPENT);
            return;
        }

        ContainerSlotStruct containerSlotStruct =
                inventoryViewStruct.getContainerInstance().findSlot(inventoryViewStruct.getRowItems().get(rowIndex));

        if (containerSlotStruct == null) {
            inventorySessionInstance.setDragMode(InventoryDragMode.SPENT);
            return;
        }

        inventoryDragBranch.pickUpFromList(inventorySessionInstance, inventoryViewStruct, containerSlotStruct);
    }

    // Picking \\

    boolean pointsInto(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct,
            float x,
            float y) {

        if (!inventoryViewStruct.isShown())
            return false;

        castRay(inventorySessionInstance, inventoryViewStruct, x, y);

        return inventoryViewStruct.getContainerInstance().intersects(rayOrigin, rayDirection);
    }

    ContainerSlotStruct pickSlot(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct,
            float x,
            float y) {

        if (!pointsInto(inventorySessionInstance, inventoryViewStruct, x, y))
            return null;

        return inventoryViewStruct.getContainerInstance().raycast(rayOrigin, rayDirection);
    }

    boolean pickPoint(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct,
            float x,
            float y,
            Vector3 out) {

        castRay(inventorySessionInstance, inventoryViewStruct, x, y);

        return inventoryViewStruct.getContainerInstance().raycastPoint(rayOrigin, rayDirection, out)
                || InventoryViewUtility.intersectFloor(rayOrigin, rayDirection, out);
    }

    private void castRay(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct,
            float x,
            float y) {

        WindowInstance windowInstance = inventorySessionInstance.getWindow();

        InventoryViewUtility.castRay(
                inventoryViewStruct.getInversePickMatrix(),
                windowInstance.getWidth(),
                windowInstance.getHeight(),
                x,
                y,
                rayOrigin,
                rayDirection);
    }
}

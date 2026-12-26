package application.bootstrap.menupipeline.menueventsmanager.menus.inventory;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.util.InventoryViewUtility;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Buttons;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InventoryDragBranch extends BranchPackage {

    /*
     * Carries items under the cursor, the same way in every container's
     * panel. A picked item leaves its place at once; pointed into an open
     * container it previews where it would land and can be turned a quarter;
     * dropping over an equipment box, container or list places it. A piece
     * put in a box knocks off every piece it shares a body slot with: the
     * box's own trades places with it where it fits, and the rest go to the
     * pack or a free hand, else drop at the wearer's feet. Anything that
     * cannot land goes back. A new item handed in from outside lands as if carried to the
     * cursor and let go. Also finds the item under the cursor for the
     * details panel. A tool over a piece it works on a workshop station does
     * not land there but works it, as InventoryWorkBranch does, and one that
     * has worked goes back where it came from when let go.
     */

    // Internal
    private InputManager inputManager;
    private InventoryContainerBranch inventoryContainerBranch;
    private SoundCueManager soundCueManager;
    private ProjectileManager projectileManager;
    private InventoryWorkBranch inventoryWorkBranch;

    // Cues
    private int equipCueID;
    private int stowCueID;

    // Scratch
    private Vector3 aimPoint;
    private ObjectArrayList<ItemInstance> displacedScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.aimPoint = new Vector3();
        this.displacedScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.inputManager = get(InputManager.class);
        this.inventoryContainerBranch = get(InventoryContainerBranch.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.inventoryWorkBranch = get(InventoryWorkBranch.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.equipCueID = soundCueManager.getCueIDFromCueName(MenuSetting.SOUND_CUE_EQUIP);
        this.stowCueID = soundCueManager.getCueIDFromCueName(MenuSetting.SOUND_CUE_STOW);
    }

    // Update \\

    void update(InventorySessionInstance inventorySessionInstance) {

        WindowInstance windowInstance = inventorySessionInstance.getWindow();
        float x = inputManager.getHoverMouseX(windowInstance);
        float y = inputManager.getHoverMouseY(windowInstance);

        if (inventorySessionInstance.isHolding()
                && inputManager.bindingClicked(KeyBindings.ROTATE_ITEM, windowInstance))
            inventorySessionInstance.getHeld().turn();

        resolveDrop(inventorySessionInstance, x, y);

        if (!inputManager.getRawInput(windowInstance).isMouseDown(Buttons.LEFT)) {

            if (inventorySessionInstance.isHolding())
                drop(inventorySessionInstance, x, y);

            inventorySessionInstance.clearDrop();
            inventorySessionInstance.setDragMode(InventoryDragMode.NONE);
            inventorySessionInstance.restRubbing(false);
        }

        inventorySessionInstance.setHoveredItem(resolveHoveredItem(inventorySessionInstance, x, y));
    }

    // Pick Up \\

    void pickUpFromBox(InventorySessionInstance inventorySessionInstance, EquipmentBoxStruct equipmentBoxStruct) {

        InventoryHandle inventoryHandle = inventorySessionInstance.getInventory();

        if (!inventoryHandle.hasItem(equipmentBoxStruct)) {
            inventorySessionInstance.setDragMode(InventoryDragMode.SPENT);
            return;
        }

        hold(inventorySessionInstance,
                new InventoryHeldStruct(inventoryHandle.unequip(equipmentBoxStruct), equipmentBoxStruct));
    }

    void pickUpFromView(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct,
            ContainerSlotStruct containerSlotStruct,
            float x,
            float y) {

        InventoryHeldStruct inventoryHeldStruct =
                takeFromContainer(inventoryViewStruct.getContainerInstance(), containerSlotStruct);

        if (inventoryContainerBranch.pickPoint(inventorySessionInstance, inventoryViewStruct, x, y, aimPoint))
            inventoryHeldStruct.setGrabOffset(
                    containerSlotStruct.getX() - aimPoint.x, containerSlotStruct.getZ() - aimPoint.z);

        hold(inventorySessionInstance, inventoryHeldStruct);
    }

    void pickUpFromList(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct,
            ContainerSlotStruct containerSlotStruct) {
        hold(
                inventorySessionInstance,
                takeFromContainer(inventoryViewStruct.getContainerInstance(), containerSlotStruct));
    }

    private InventoryHeldStruct takeFromContainer(
            ContainerInstance containerInstance,
            ContainerSlotStruct containerSlotStruct) {

        containerInstance.remove(containerSlotStruct);

        return new InventoryHeldStruct(
                containerSlotStruct.getItemInstance(),
                containerInstance,
                containerSlotStruct.getX(),
                containerSlotStruct.getY(),
                containerSlotStruct.getZ(),
                containerSlotStruct.getRotation());
    }

    private void hold(InventorySessionInstance inventorySessionInstance, InventoryHeldStruct inventoryHeldStruct) {

        inventorySessionInstance.setHeld(inventoryHeldStruct);
        inventorySessionInstance.setDragMode(InventoryDragMode.CARRY);
    }

    // Drop Preview \\

    private void resolveDrop(InventorySessionInstance inventorySessionInstance, float x, float y) {

        inventorySessionInstance.clearDrop();

        if (!inventorySessionInstance.isHolding() || findListAt(inventorySessionInstance, x, y) != null
                || inventoryWorkBranch.isWorking(inventorySessionInstance))
            return;

        for (InventoryViewStruct inventoryViewStruct : inventorySessionInstance.getViews())
            if (inventoryContainerBranch.pointsInto(inventorySessionInstance, inventoryViewStruct, x, y)) {
                resolveViewDrop(inventorySessionInstance, inventoryViewStruct, x, y);
                return;
            }
    }

    private void resolveViewDrop(
            InventorySessionInstance inventorySessionInstance,
            InventoryViewStruct inventoryViewStruct,
            float x,
            float y) {

        if (!inventoryContainerBranch.pickPoint(inventorySessionInstance, inventoryViewStruct, x, y, aimPoint))
            return;

        InventoryHeldStruct inventoryHeldStruct = inventorySessionInstance.getHeld();
        ItemInstance itemInstance = inventoryHeldStruct.getItemInstance();
        ItemShapeStruct itemShapeStruct = itemInstance.getItemDefinitionHandle().getShape();
        ContainerInstance containerInstance = inventoryViewStruct.getContainerInstance();
        int rotation = inventoryHeldStruct.getRotation();
        int sizeX = itemShapeStruct.getRotatedSizeX(rotation);
        int sizeZ = itemShapeStruct.getRotatedSizeZ(rotation);

        float cornerX =
                inventoryHeldStruct.isGrabbed()
                        ? aimPoint.x + inventoryHeldStruct.getGrabOffsetX()
                        : aimPoint.x - sizeX * EngineSetting.HALF;
        float cornerZ =
                inventoryHeldStruct.isGrabbed()
                        ? aimPoint.z + inventoryHeldStruct.getGrabOffsetZ()
                        : aimPoint.z - sizeZ * EngineSetting.HALF;
        int dropX = Math.max(0, Math.min(containerInstance.getSizeX() - sizeX, Math.round(cornerX)));
        int dropZ = Math.max(0, Math.min(containerInstance.getSizeZ() - sizeZ, Math.round(cornerZ)));
        int dropY = containerInstance.accepts(itemInstance)
                ? containerInstance.findRestingY(itemInstance, dropX, dropZ, rotation)
                : EngineSetting.INDEX_NOT_FOUND;
        boolean valid = dropY != EngineSetting.INDEX_NOT_FOUND;

        if (!valid)
            dropY = Math.max(0, containerInstance.getSizeY() - itemShapeStruct.getSizeY());

        inventorySessionInstance.setDrop(inventoryViewStruct, dropX, dropY, dropZ, valid);
    }

    // Drop \\

    private void drop(InventorySessionInstance inventorySessionInstance, float x, float y) {

        InventoryHeldStruct inventoryHeldStruct = inventorySessionInstance.getHeld();

        inventorySessionInstance.setHeld(null);

        if (inventorySessionInstance.hasWorked() || !land(inventorySessionInstance, inventoryHeldStruct, x, y))
            returnToSource(inventorySessionInstance, inventoryHeldStruct);
    }

    private boolean land(
            InventorySessionInstance inventorySessionInstance,
            InventoryHeldStruct inventoryHeldStruct,
            float x,
            float y) {

        EquipmentBoxStruct equipmentBoxStruct = findBoxAt(inventorySessionInstance, x, y);

        if (equipmentBoxStruct != null)
            return equipInto(inventorySessionInstance, inventoryHeldStruct, equipmentBoxStruct);

        if (inventorySessionInstance.hasDrop()) {

            if (!inventorySessionInstance.isDropValid())
                return false;

            inventorySessionInstance.getDropView().getContainerInstance().place(
                    inventoryHeldStruct.getItemInstance(),
                    inventorySessionInstance.getDropX(),
                    inventorySessionInstance.getDropY(),
                    inventorySessionInstance.getDropZ(),
                    inventoryHeldStruct.getRotation());
            soundCueManager.playCue(stowCueID);
            return true;
        }

        InventoryViewStruct listInventoryViewStruct = findListAt(inventorySessionInstance, x, y);

        if (listInventoryViewStruct == null
                || listInventoryViewStruct.getContainerInstance().autoPlace(
                        inventoryHeldStruct.getItemInstance()) == null)
            return false;

        soundCueManager.playCue(stowCueID);

        return true;
    }

    // Receive \\

    boolean receive(InventorySessionInstance inventorySessionInstance, ItemInstance itemInstance, float x, float y) {

        if (inventorySessionInstance.isHolding())
            return false;

        InventoryHeldStruct inventoryHeldStruct = new InventoryHeldStruct(itemInstance);

        inventorySessionInstance.setHeld(inventoryHeldStruct);
        resolveDrop(inventorySessionInstance, x, y);
        inventorySessionInstance.setHeld(null);

        boolean landed = land(inventorySessionInstance, inventoryHeldStruct, x, y);

        inventorySessionInstance.clearDrop();

        return landed;
    }

    private boolean equipInto(
            InventorySessionInstance inventorySessionInstance,
            InventoryHeldStruct inventoryHeldStruct,
            EquipmentBoxStruct equipmentBoxStruct) {

        InventoryHandle inventoryHandle = inventorySessionInstance.getInventory();
        ItemInstance itemInstance = inventoryHeldStruct.getItemInstance();

        if (!inventoryHandle.canHold(equipmentBoxStruct, itemInstance))
            return false;

        ItemInstance occupantItemInstance = inventoryHandle.getItem(equipmentBoxStruct);

        inventoryHandle.equipDisplacing(equipmentBoxStruct, itemInstance, displacedScratch);

        for (int i = 0; i < displacedScratch.size(); i++)
            stowDisplaced(inventorySessionInstance, inventoryHeldStruct, displacedScratch.get(i),
                    displacedScratch.get(i) == occupantItemInstance);

        displacedScratch.clear();
        soundCueManager.playCue(equipCueID);

        return true;
    }

    private void stowDisplaced(
            InventorySessionInstance inventorySessionInstance,
            InventoryHeldStruct inventoryHeldStruct,
            ItemInstance itemInstance,
            boolean occupant) {

        if (occupant && placeAtSource(inventorySessionInstance, inventoryHeldStruct, itemInstance))
            return;

        if (!inventorySessionInstance.getInventory().give(itemInstance))
            projectileManager.dropAround(inventorySessionInstance.getPlayer(), itemInstance, 0, 1);
    }

    private boolean placeAtSource(
            InventorySessionInstance inventorySessionInstance,
            InventoryHeldStruct inventoryHeldStruct,
            ItemInstance itemInstance) {

        if (!inventoryHeldStruct.hasSource()) {

            ContainerInstance backpackContainerInstance =
                    inventorySessionInstance.getInventory().getBackpackContainer();

            return backpackContainerInstance != null && backpackContainerInstance.autoPlace(itemInstance) != null;
        }

        if (inventoryHeldStruct.isFromBox()) {

            InventoryHandle inventoryHandle = inventorySessionInstance.getInventory();

            if (!inventoryHandle.canEquip(inventoryHeldStruct.getSourceBox(), itemInstance))
                return false;

            inventoryHandle.equip(inventoryHeldStruct.getSourceBox(), itemInstance);
            return true;
        }

        ContainerInstance containerInstance = inventoryHeldStruct.getSourceContainer();

        if (containerInstance.accepts(itemInstance)
                && containerInstance.fits(
                        itemInstance, inventoryHeldStruct.getSourceX(), inventoryHeldStruct.getSourceY(),
                        inventoryHeldStruct.getSourceZ(), inventoryHeldStruct.getSourceRotation())) {
            containerInstance.place(
                    itemInstance, inventoryHeldStruct.getSourceX(), inventoryHeldStruct.getSourceY(),
                    inventoryHeldStruct.getSourceZ(), inventoryHeldStruct.getSourceRotation());
            return true;
        }

        return containerInstance.autoPlace(itemInstance) != null;
    }

    private void returnToSource(
            InventorySessionInstance inventorySessionInstance,
            InventoryHeldStruct inventoryHeldStruct) {

        if (placeAtSource(inventorySessionInstance, inventoryHeldStruct, inventoryHeldStruct.getItemInstance())
                || inventorySessionInstance.getInventory().give(inventoryHeldStruct.getItemInstance()))
            return;

        throwException("Carried item '" + inventoryHeldStruct.getItemInstance().getItemDefinitionHandle().getItemName()
                + "' could not be returned to where it was picked up.");
    }

    void cancel(InventorySessionInstance inventorySessionInstance) {

        if (inventorySessionInstance.isHolding()) {
            InventoryHeldStruct inventoryHeldStruct = inventorySessionInstance.getHeld();

            inventorySessionInstance.setHeld(null);
            returnToSource(inventorySessionInstance, inventoryHeldStruct);
        }

        inventorySessionInstance.clearDrop();
        inventorySessionInstance.setDragMode(InventoryDragMode.NONE);
    }

    // Targets \\

    private EquipmentBoxStruct findBoxAt(InventorySessionInstance inventorySessionInstance, float x, float y) {

        if (!inventorySessionInstance.hasEquipment())
            return null;

        for (EquipmentBoxStruct equipmentBoxStruct : inventorySessionInstance.getInventory().getEquipmentBoxes())
            if (InventoryViewUtility.isInside(inventorySessionInstance.getSlotElement(equipmentBoxStruct), x, y))
                return equipmentBoxStruct;

        return null;
    }

    private InventoryViewStruct findListAt(InventorySessionInstance inventorySessionInstance, float x, float y) {

        for (InventoryViewStruct inventoryViewStruct : inventorySessionInstance.getViews())
            if (inventoryViewStruct.isOpen() && inventoryViewStruct.hasList()
                    && inventoryViewStruct.getListMenu().isVisible()
                    && InventoryViewUtility.isInside(inventoryViewStruct.getListElement(), x, y))
                return inventoryViewStruct;

        return null;
    }

    private ItemInstance resolveHoveredItem(InventorySessionInstance inventorySessionInstance, float x, float y) {

        if (inventorySessionInstance.isHolding())
            return inventorySessionInstance.getHeld().getItemInstance();

        EquipmentBoxStruct equipmentBoxStruct = findBoxAt(inventorySessionInstance, x, y);

        if (equipmentBoxStruct != null)
            return inventorySessionInstance.getInventory().getItem(equipmentBoxStruct);

        InventoryViewStruct listInventoryViewStruct = findListAt(inventorySessionInstance, x, y);

        if (listInventoryViewStruct != null)
            return findRowItemAt(listInventoryViewStruct, x, y);

        for (InventoryViewStruct inventoryViewStruct : inventorySessionInstance.getViews()) {

            ContainerSlotStruct containerSlotStruct =
                    inventoryContainerBranch.pickSlot(inventorySessionInstance, inventoryViewStruct, x, y);

            if (containerSlotStruct != null)
                return containerSlotStruct.getItemInstance();
        }

        return null;
    }

    private ItemInstance findRowItemAt(InventoryViewStruct inventoryViewStruct, float x, float y) {

        for (int i = 0; i < inventoryViewStruct.getRowElements().size(); i++) {

            ElementInstance rowElementInstance = inventoryViewStruct.getRowElements().get(i);

            if (InventoryViewUtility.isInside(rowElementInstance, x, y))
                return inventoryViewStruct.getRowItems().get(i);
        }

        return null;
    }
}

package application.bootstrap.entitypipeline.inventory;

import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.fit.FitHandle;
import application.bootstrap.itempipeline.fit.FitOptionStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.EngineSetting;
import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InventoryHandle extends HandlePackage {

    /*
     * Per-entity inventory: the piece in every equipment box of its body, the
     * option each is worn by, and which boxes are hidden. A piece goes in a
     * box when its fit has an option taking up every slot the box stands
     * for, or the box is a hand, which carries anything; it then takes up
     * that option's slots, or a hand's own, and two pieces never share a
     * slot. canEquip() asks for a box that is free; equipDisplacing() puts a
     * piece in and hands back every piece it knocks off, for the caller to
     * stow. give() is the one path an item is handed over: a stack tops up
     * the matching stacks already carried when they have room for all of it,
     * and anything else goes into the pack if it fits and otherwise a free
     * hand, so a give either takes the whole item or nothing at all. wear()
     * puts an item on only in a free box its fit suits, and restore() puts
     * back what a save says was worn, whatever its level. Gear above the wield
     * level, the highest item level its owner's level reaches, is never worn,
     * though the hands still carry it. A piece is shown unless its box is
     * hidden or every slot of the box is covered by another piece's option,
     * as a bulky glove covers the rings under it. takeOne() is the one path a
     * single item leaves a box, split off its stack through ItemManager. The
     * revision counts every change so views know when to redraw and stats
     * when to rebuild. The boxes are the body's, assigned with its race.
     * Lives on EntityInstance.
     */

    // Internal
    private ItemManager itemManager;

    // Boxes
    private EquipmentBoxStruct[] equipmentBoxes;
    private EquipmentBoxStruct mainHandEquipmentBoxStruct;
    private EquipmentBoxStruct offHandEquipmentBoxStruct;
    private EquipmentBoxStruct packEquipmentBoxStruct;

    // Equipment
    private ItemInstance[] box2Item;
    private long[] box2SlotMask;
    private long[] box2HideMask;
    private boolean[] box2Hidden;

    // Cover
    private long coverMask;
    private int coverRevision;

    // Wield
    private int wieldLevel;

    // Revision
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Boxes
        this.equipmentBoxes = new EquipmentBoxStruct[0];

        // Equipment
        this.box2Item = new ItemInstance[0];
        this.box2SlotMask = new long[0];
        this.box2HideMask = new long[0];
        this.box2Hidden = new boolean[0];

        // Cover
        this.coverRevision = EngineSetting.INDEX_NOT_FOUND;

        // Wield
        this.wieldLevel = ProgressionSetting.LEVEL_START;
    }

    @Override
    protected void get() {

        // Internal
        this.itemManager = get(ItemManager.class);
    }

    // Boxes \\

    public void assignEquipmentBoxes(EquipmentBoxStruct[] equipmentBoxes) {

        if (equipmentBoxes == this.equipmentBoxes)
            return;

        EquipmentBoxStruct[] previousBoxes = this.equipmentBoxes;
        ItemInstance[] previousItems = this.box2Item;
        boolean[] previousHidden = this.box2Hidden;

        this.equipmentBoxes = equipmentBoxes;
        this.box2Item = new ItemInstance[equipmentBoxes.length];
        this.box2SlotMask = new long[equipmentBoxes.length];
        this.box2HideMask = new long[equipmentBoxes.length];
        this.box2Hidden = new boolean[equipmentBoxes.length];
        this.mainHandEquipmentBoxStruct = null;
        this.offHandEquipmentBoxStruct = null;
        this.packEquipmentBoxStruct = null;

        for (int i = 0; i < equipmentBoxes.length; i++) {

            EquipmentBoxStruct equipmentBoxStruct = equipmentBoxes[i];

            if (equipmentBoxStruct.isHand() && mainHandEquipmentBoxStruct == null)
                this.mainHandEquipmentBoxStruct = equipmentBoxStruct;
            else if (equipmentBoxStruct.isHand() && offHandEquipmentBoxStruct == null)
                this.offHandEquipmentBoxStruct = equipmentBoxStruct;

            if (equipmentBoxStruct.isPack() && packEquipmentBoxStruct == null)
                this.packEquipmentBoxStruct = equipmentBoxStruct;
        }

        revision++;
        carryOver(previousBoxes, previousItems, previousHidden);
    }

    private void carryOver(EquipmentBoxStruct[] previousBoxes, ItemInstance[] previousItems, boolean[] previousHidden) {
        for (int i = 0; i < previousBoxes.length; i++) {

            ItemInstance itemInstance = previousItems[i];

            if (itemInstance == null)
                continue;

            EquipmentBoxStruct equipmentBoxStruct = findBox(previousBoxes[i].getBoxName());

            if (equipmentBoxStruct != null && canEquip(equipmentBoxStruct, itemInstance)) {
                equip(equipmentBoxStruct, itemInstance);
                box2Hidden[equipmentBoxStruct.getBoxIndex()] = previousHidden[i];
            } else
                give(itemInstance);
        }
    }

    public EquipmentBoxStruct findBox(String boxName) {

        for (int i = 0; i < equipmentBoxes.length; i++)
            if (equipmentBoxes[i].getBoxName().equals(boxName))
                return equipmentBoxes[i];

        return null;
    }

    // Equipment \\

    public boolean canHold(EquipmentBoxStruct equipmentBoxStruct, ItemInstance itemInstance) {
        return fits(equipmentBoxStruct, itemInstance)
                && (equipmentBoxStruct.isHand() || !isAboveWieldLevel(itemInstance));
    }

    private boolean fits(EquipmentBoxStruct equipmentBoxStruct, ItemInstance itemInstance) {
        return equipmentBoxStruct != null
                && (equipmentBoxStruct.isHand() || findOption(equipmentBoxStruct, itemInstance) != null);
    }

    public boolean canEquip(EquipmentBoxStruct equipmentBoxStruct, ItemInstance itemInstance) {
        return canHold(equipmentBoxStruct, itemInstance)
                && (findConflicts(resolveSlotMask(equipmentBoxStruct, itemInstance)) == 0L);
    }

    public void equip(EquipmentBoxStruct equipmentBoxStruct, ItemInstance itemInstance) {

        if (!canEquip(equipmentBoxStruct, itemInstance))
            throwException("Item '" + itemInstance.getItemDefinitionHandle().getItemName()
                    + "' cannot be equipped in box " + equipmentBoxStruct.getBoxName() + ".");

        place(equipmentBoxStruct, itemInstance);
    }

    public boolean restore(EquipmentBoxStruct equipmentBoxStruct, ItemInstance itemInstance) {

        if (!fits(equipmentBoxStruct, itemInstance)
                || findConflicts(resolveSlotMask(equipmentBoxStruct, itemInstance)) != 0L)
            return false;

        place(equipmentBoxStruct, itemInstance);

        return true;
    }

    public void equipDisplacing(
            EquipmentBoxStruct equipmentBoxStruct,
            ItemInstance itemInstance,
            ObjectArrayList<ItemInstance> displaced) {

        if (!canHold(equipmentBoxStruct, itemInstance))
            throwException("Item '" + itemInstance.getItemDefinitionHandle().getItemName()
                    + "' cannot be held in box " + equipmentBoxStruct.getBoxName() + ".");

        long slotMask = resolveSlotMask(equipmentBoxStruct, itemInstance);

        for (int i = 0; i < equipmentBoxes.length; i++)
            if (box2Item[i] != null && (i == equipmentBoxStruct.getBoxIndex() || (box2SlotMask[i] & slotMask) != 0L))
                displaced.add(unequip(equipmentBoxes[i]));

        place(equipmentBoxStruct, itemInstance);
    }

    private void place(EquipmentBoxStruct equipmentBoxStruct, ItemInstance itemInstance) {

        int boxIndex = equipmentBoxStruct.getBoxIndex();
        FitOptionStruct fitOptionStruct = findOption(equipmentBoxStruct, itemInstance);

        box2Item[boxIndex] = itemInstance;
        box2SlotMask[boxIndex] = fitOptionStruct != null
                ? fitOptionStruct.getSlotMask()
                : equipmentBoxStruct.getSlotMask();
        box2HideMask[boxIndex] = fitOptionStruct != null ? fitOptionStruct.getHideMask() : 0L;
        revision++;
    }

    public ItemInstance unequip(EquipmentBoxStruct equipmentBoxStruct) {

        if (equipmentBoxStruct == null)
            return null;

        int boxIndex = equipmentBoxStruct.getBoxIndex();
        ItemInstance itemInstance = box2Item[boxIndex];

        box2Item[boxIndex] = null;
        box2SlotMask[boxIndex] = 0L;
        box2HideMask[boxIndex] = 0L;
        revision++;

        return itemInstance;
    }

    public ItemInstance takeOne(EquipmentBoxStruct equipmentBoxStruct) {

        ItemInstance itemInstance = getItem(equipmentBoxStruct);

        if (itemInstance == null || itemInstance.getStackCount() == 1)
            return unequip(equipmentBoxStruct);

        revision++;

        return itemManager.splitStack(itemInstance, 1);
    }

    public ItemInstance unequipMainHand() {
        return unequip(mainHandEquipmentBoxStruct);
    }

    public ItemInstance takeOneFromMainHand() {
        return takeOne(mainHandEquipmentBoxStruct);
    }

    public EquipmentBoxStruct findBox(ItemInstance itemInstance) {

        for (int i = 0; i < box2Item.length; i++)
            if (box2Item[i] == itemInstance)
                return equipmentBoxes[i];

        return null;
    }

    public void clear() {

        for (int i = 0; i < box2Item.length; i++) {
            box2Item[i] = null;
            box2SlotMask[i] = 0L;
            box2HideMask[i] = 0L;
            box2Hidden[i] = false;
        }

        revision++;
    }

    private FitOptionStruct findOption(EquipmentBoxStruct equipmentBoxStruct, ItemInstance itemInstance) {

        FitHandle fitHandle = itemInstance.getItemDefinitionHandle().getFitHandle();

        return fitHandle != null ? fitHandle.findOption(equipmentBoxStruct.getSlotMask()) : null;
    }

    private long resolveSlotMask(EquipmentBoxStruct equipmentBoxStruct, ItemInstance itemInstance) {

        FitOptionStruct fitOptionStruct = findOption(equipmentBoxStruct, itemInstance);

        return fitOptionStruct != null ? fitOptionStruct.getSlotMask() : equipmentBoxStruct.getSlotMask();
    }

    private long findConflicts(long slotMask) {

        long conflicts = 0L;

        for (int i = 0; i < box2SlotMask.length; i++)
            conflicts |= box2SlotMask[i] & slotMask;

        return conflicts;
    }

    // Carry \\

    public boolean wear(ItemInstance itemInstance) {

        for (int i = 0; i < equipmentBoxes.length; i++) {

            EquipmentBoxStruct equipmentBoxStruct = equipmentBoxes[i];

            if (findOption(equipmentBoxStruct, itemInstance) == null || !canEquip(equipmentBoxStruct, itemInstance))
                continue;

            equip(equipmentBoxStruct, itemInstance);
            return true;
        }

        return false;
    }

    public boolean give(ItemInstance itemInstance) {

        if (getStackRoom(itemInstance) >= itemInstance.getStackCount()) {
            mergeStack(itemInstance);
            return true;
        }

        if (hasBackpack() && getBackpackContainer().autoPlace(itemInstance) != null)
            return true;

        return hold(itemInstance);
    }

    public boolean hold(ItemInstance itemInstance) {

        for (int i = 0; i < equipmentBoxes.length; i++) {

            EquipmentBoxStruct equipmentBoxStruct = equipmentBoxes[i];

            if (!equipmentBoxStruct.isHand() || !canEquip(equipmentBoxStruct, itemInstance))
                continue;

            equip(equipmentBoxStruct, itemInstance);
            return true;
        }

        return false;
    }

    private int getStackRoom(ItemInstance itemInstance) {

        if (!itemInstance.getItemDefinitionHandle().isStackable())
            return 0;

        int room = hasBackpack() ? getBackpackContainer().getStackRoom(itemInstance) : 0;

        for (int i = 0; i < equipmentBoxes.length; i++) {

            ItemInstance carriedItemInstance = box2Item[i];

            if (equipmentBoxes[i].isHand() && carriedItemInstance != null
                    && carriedItemInstance.stacksWith(itemInstance))
                room += carriedItemInstance.getStackRoom();
        }

        return room;
    }

    private void mergeStack(ItemInstance itemInstance) {

        for (int i = 0; i < equipmentBoxes.length; i++) {

            ItemInstance carriedItemInstance = box2Item[i];

            if (!equipmentBoxes[i].isHand() || carriedItemInstance == null
                    || !carriedItemInstance.stacksWith(itemInstance))
                continue;

            if (carriedItemInstance.absorb(itemInstance) > 0)
                revision++;

            if (itemInstance.isSpent())
                return;
        }

        if (hasBackpack())
            getBackpackContainer().mergeStack(itemInstance);
    }

    // Visibility \\

    public boolean isHidden(EquipmentBoxStruct equipmentBoxStruct) {
        return box2Hidden[equipmentBoxStruct.getBoxIndex()];
    }

    public void setHidden(EquipmentBoxStruct equipmentBoxStruct, boolean hidden) {

        if (!equipmentBoxStruct.isHideable())
            return;

        box2Hidden[equipmentBoxStruct.getBoxIndex()] = hidden;
        revision++;
    }

    public boolean isShown(EquipmentBoxStruct equipmentBoxStruct) {
        return hasItem(equipmentBoxStruct) && !isHidden(equipmentBoxStruct) && !isCovered(equipmentBoxStruct);
    }

    public boolean isCovered(EquipmentBoxStruct equipmentBoxStruct) {

        if (coverRevision != revision) {

            this.coverMask = 0L;

            for (int i = 0; i < box2HideMask.length; i++)
                coverMask |= box2HideMask[i];

            this.coverRevision = revision;
        }

        long boxSlotMask = equipmentBoxStruct.getSlotMask();

        return (coverMask & boxSlotMask) == boxSlotMask;
    }

    // Wield \\

    public boolean isAboveWieldLevel(ItemInstance itemInstance) {
        return itemInstance.getItemDefinitionHandle().isGear() && itemInstance.getLevel() > wieldLevel;
    }

    public void setWieldLevel(int wieldLevel) {
        this.wieldLevel = wieldLevel;
    }

    // Totals \\

    public float getCarriedWeight() {

        float weight = 0f;

        for (int i = 0; i < box2Item.length; i++)
            if (box2Item[i] != null)
                weight += box2Item[i].getTotalWeight();

        return weight;
    }

    // Revision \\

    public void markChanged() {
        revision++;
    }

    // Accessible \\

    public int getRevision() {
        return revision;
    }

    public EquipmentBoxStruct[] getEquipmentBoxes() {
        return equipmentBoxes;
    }

    public EquipmentBoxStruct getMainHandBox() {
        return mainHandEquipmentBoxStruct;
    }

    public EquipmentBoxStruct getPackBox() {
        return packEquipmentBoxStruct;
    }

    public ItemInstance getItem(EquipmentBoxStruct equipmentBoxStruct) {
        return equipmentBoxStruct != null ? box2Item[equipmentBoxStruct.getBoxIndex()] : null;
    }

    public boolean hasItem(EquipmentBoxStruct equipmentBoxStruct) {
        return getItem(equipmentBoxStruct) != null;
    }

    public ItemInstance getMainHand() {
        return getItem(mainHandEquipmentBoxStruct);
    }

    public boolean hasMainHand() {
        return hasItem(mainHandEquipmentBoxStruct);
    }

    public EquipmentBoxStruct getOffHandBox() {
        return offHandEquipmentBoxStruct;
    }

    public ItemInstance getOffHand() {
        return getItem(offHandEquipmentBoxStruct);
    }

    public boolean hasOffHand() {
        return hasItem(offHandEquipmentBoxStruct);
    }

    public boolean hasBackpack() {
        return getBackpackContainer() != null;
    }

    public ContainerInstance getBackpackContainer() {

        ItemInstance packItemInstance = getItem(packEquipmentBoxStruct);

        return packItemInstance != null ? packItemInstance.getContainerInstance() : null;
    }
}

package application.bootstrap.itempipeline.item;

import java.util.Arrays;

import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.kingdompipeline.heraldry.ArmsStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.InstancePackage;

public class ItemInstance extends InstancePackage {

    /*
     * One real item — worn, held, lying in a container, or standing in the world. Handed out by ItemManager. A
     * container item carries its own ContainerInstance, so a backpack or chest keeps what it holds wherever it goes,
     * and its weight includes everything inside it. A stackable item stands for a whole stack of its kind, up to its
     * stack size; absorb() is the one path that moves count from one stack into another, and a stack absorbed down to
     * nothing is spent and dropped by whoever held it; only items alike in their gear stack. A piece of gear also
     * carries its own level, tier, condition, rolled bonuses and look, which parts and finishes of its pattern it is
     * made of, set when it is forged through ProgressionManager; everything else stays at level one, the lowest tier
     * and new. Condition wears from one toward zero, and at zero the gear is old, never broken. An item is whoever
     * carries it's unless it still belongs to another, as a shop's goods do until they are paid for: it then names its
     * owner by identity, and stacks only with that owner's. Carried out of that owner's place unpaid it is stolen, and
     * whoever has it may use it as its own, though it names its owner still. One made by a being's own hands is marked
     * so, and a workshop station carries the work lying on it. A journal written in carries an identity of its own,
     * which whatever is written in it names.
     */

    // Internal
    private ItemDefinitionHandle itemDefinitionHandle;

    // Stack
    private int stackCount;

    // Storage
    private ContainerInstance containerInstance;

    // Gear
    private int level;
    private short tierID;
    private long look;
    private float condition;
    private short[] bonusStatIDs;
    private float[] bonusValues;

    // Owner
    private long ownerIdentity;
    private boolean stolen;

    // Craft
    private boolean crafted;
    private WorkInstance workInstance;

    // Journal
    private long journalIdentity;

    // Constructor \\

    public void constructor(ItemDefinitionHandle itemDefinitionHandle) {

        // Internal
        this.itemDefinitionHandle = itemDefinitionHandle;

        // Stack
        this.stackCount = 1;

        // Gear
        this.level = ProgressionSetting.LEVEL_START;
        this.tierID = ProgressionSetting.TIER_NONE;
        this.look = ItemSetting.ITEM_LOOK_DEFAULT;
        this.condition = ProgressionSetting.CONDITION_NEW;
        this.bonusStatIDs = ProgressionSetting.GEAR_BONUS_IDS_NONE;
        this.bonusValues = ProgressionSetting.GEAR_BONUS_VALUES_NONE;

        // Owner
        this.ownerIdentity = ProgressionSetting.IDENTITY_NONE;

        // Journal
        this.journalIdentity = ItemSetting.ITEM_JOURNAL_NONE;

        // Storage
        if (!itemDefinitionHandle.isContainer())
            return;

        this.containerInstance = create(ContainerInstance.class);
        this.containerInstance.constructor(itemDefinitionHandle.getContainerSpace().getSize());
    }

    // Stack \\

    public boolean stacksWith(ItemInstance itemInstance) {
        return itemInstance != this
                && itemDefinitionHandle.isStackable()
                && itemInstance.getItemDefinitionHandle() == itemDefinitionHandle
                && itemInstance.ownerIdentity == ownerIdentity
                && itemInstance.stolen == stolen
                && itemInstance.crafted == crafted
                && isSameGear(itemInstance);
    }

    public int absorb(ItemInstance itemInstance) {

        if (!stacksWith(itemInstance))
            throwException("Item '" + itemInstance.getItemDefinitionHandle().getItemName()
                    + "' cannot stack onto '" + itemDefinitionHandle.getItemName() + "'.");

        int moved = Math.min(getStackRoom(), itemInstance.stackCount);

        stackCount += moved;
        itemInstance.stackCount -= moved;

        return moved;
    }

    public void setStackCount(int stackCount) {

        if (stackCount < 1 || stackCount > itemDefinitionHandle.getStackSize())
            throwException("Item '" + itemDefinitionHandle.getItemName() + "' cannot stack " + stackCount
                    + " — its stack holds 1 to " + itemDefinitionHandle.getStackSize() + ".");

        this.stackCount = stackCount;
    }

    public int getStackCount() {
        return stackCount;
    }

    public int getStackRoom() {
        return itemDefinitionHandle.getStackSize() - stackCount;
    }

    public boolean isSpent() {
        return stackCount == 0;
    }

    // Gear \\

    public void copyGear(ItemInstance itemInstance) {

        forge(itemInstance.level, itemInstance.tierID, itemInstance.look, itemInstance.bonusStatIDs,
                itemInstance.bonusValues);
        this.condition = itemInstance.condition;
        this.crafted = itemInstance.crafted;
    }

    private boolean isSameGear(ItemInstance itemInstance) {
        return level == itemInstance.level
                && tierID == itemInstance.tierID
                && look == itemInstance.look
                && condition == itemInstance.condition
                && Arrays.equals(bonusStatIDs, itemInstance.bonusStatIDs)
                && Arrays.equals(bonusValues, itemInstance.bonusValues);
    }

    public void forge(int level, short tierID, long look, short[] bonusStatIDs, float[] bonusValues) {

        this.level = level;
        this.tierID = tierID;
        this.look = look;
        this.bonusStatIDs = bonusStatIDs;
        this.bonusValues = bonusValues;
    }

    public int getLevel() {
        return level;
    }

    public short getTierID() {
        return tierID;
    }

    public long getLook() {
        return look;
    }

    public void setLook(long look) {
        this.look = look;
    }

    public void showArms(ArmsStruct armsStruct) {
        if (itemDefinitionHandle.hasItemPattern())
            this.look = itemDefinitionHandle.getItemPatternHandle().showArms(look, armsStruct);
    }

    public float getCondition() {
        return condition;
    }

    public void setCondition(float condition) {
        this.condition = Math.max(ProgressionSetting.CONDITION_WORN_OUT,
                Math.min(ProgressionSetting.CONDITION_NEW, condition));
    }

    public int getBonusCount() {
        return bonusStatIDs.length;
    }

    public short getBonusStatID(int index) {
        return bonusStatIDs[index];
    }

    public float getBonusValue(int index) {
        return bonusValues[index];
    }

    // Owner \\

    public long getOwnerIdentity() {
        return ownerIdentity;
    }

    public boolean isOwned() {
        return ownerIdentity != ProgressionSetting.IDENTITY_NONE;
    }

    public boolean isStolen() {
        return stolen;
    }

    public boolean isUnpaid() {
        return isOwned() && !stolen;
    }

    public void setOwnerIdentity(long ownerIdentity) {

        this.ownerIdentity = ownerIdentity;
        this.stolen = false;
    }

    public void setStolen(boolean stolen) {
        this.stolen = stolen;
    }

    public void copyOwner(ItemInstance itemInstance) {

        this.ownerIdentity = itemInstance.ownerIdentity;
        this.stolen = itemInstance.stolen;
    }

    // Craft \\

    public boolean isCrafted() {
        return crafted;
    }

    public void setCrafted(boolean crafted) {
        this.crafted = crafted;
    }

    public WorkInstance getWork() {
        return workInstance;
    }

    public void setWork(WorkInstance workInstance) {
        this.workInstance = workInstance;
    }

    // Journal \\

    public long getJournalIdentity() {
        return journalIdentity;
    }

    public void setJournalIdentity(long journalIdentity) {
        this.journalIdentity = journalIdentity;
    }

    // Accessible \\

    public ItemDefinitionHandle getItemDefinitionHandle() {
        return itemDefinitionHandle;
    }

    public boolean hasContainer() {
        return containerInstance != null;
    }

    public ContainerInstance getContainerInstance() {
        return containerInstance;
    }

    public float getTotalWeight() {
        return itemDefinitionHandle.getWeight() * stackCount
                + (containerInstance != null ? containerInstance.getContentWeight() : 0f);
    }
}

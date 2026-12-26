package application.bootstrap.progressionpipeline.deedmanager;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deed.DeedHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DeedManager extends ManagerPackage {

    /*
     * Owns the deed palette: every notable action the world weighs, and what doing one is worth in experience, morality
     * and trade. Code performs a deed by the ID it resolved once from its name; the data decides its worth. IDs are
     * assigned in registration order, and a name declared twice is rejected. Every deed is resolved in awake(), so a
     * being's deed counts can be held in one array indexed by ID.
     */

    // Palette
    private Object2IntOpenHashMap<String> deedName2DeedID;
    private ObjectArrayList<DeedHandle> deedID2DeedHandle;

    // Engine Deeds
    private short killDeedID;
    private short tradePracticeDeedID;
    private short tradeAdvanceDeedID;
    private short skillAdvanceDeedID;
    private short itemBoughtDeedID;
    private short itemSoldDeedID;
    private short craftedItemSoldDeedID;
    private short haggledDeedID;
    private short questCompleteDeedID;
    private short favorEarnedDeedID;
    private short charityDeedID;
    private short lawBrokenDeedID;
    private short theftDeedID;
    private short slippedByDeedID;
    private short banishedDeedID;
    private short villageRaidedDeedID;
    private short contrabandSoldDeedID;
    private short shopBoughtDeedID;
    private short landBoughtDeedID;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.deedName2DeedID = RegistryUtility.createNameIndex();
        this.deedID2DeedHandle = RegistryUtility.createPalette();
        create(DeedLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        // Engine Deeds
        this.killDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_KILL);
        this.tradePracticeDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_TRADE_PRACTICE);
        this.tradeAdvanceDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_TRADE_ADVANCE);
        this.skillAdvanceDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_SKILL_ADVANCE);
        this.itemBoughtDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_ITEM_BOUGHT);
        this.itemSoldDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_ITEM_SOLD);
        this.craftedItemSoldDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_CRAFTED_ITEM_SOLD);
        this.haggledDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_HAGGLED);
        this.questCompleteDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_QUEST_COMPLETE);
        this.favorEarnedDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_FAVOR_EARNED);
        this.charityDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_CHARITY);
        this.lawBrokenDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_LAW_BROKEN);
        this.theftDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_THEFT);
        this.slippedByDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_SLIPPED_BY);
        this.banishedDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_BANISHED);
        this.villageRaidedDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_VILLAGE_RAIDED);
        this.contrabandSoldDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_CONTRABAND_SOLD);
        this.shopBoughtDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_SHOP_BOUGHT);
        this.landBoughtDeedID = getDeedIDFromDeedName(ProgressionSetting.DEED_LAND_BOUGHT);
    }

    // Management \\

    short registerDeedName(String deedName) {
        return (short) RegistryUtility.registerID(
                deedName2DeedID, deedID2DeedHandle, deedName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addDeedHandle(DeedHandle deedHandle) {

        short deedID = deedHandle.getDeedID();

        if (deedID2DeedHandle.get(deedID) != null)
            throwException("Duplicate deed name: '" + deedHandle.getDeedName()
                    + "' is declared more than once — every deed name must be unique");

        deedID2DeedHandle.set(deedID, deedHandle);
    }

    // Engine Deeds \\

    public short getKillDeedID() {
        return killDeedID;
    }

    public short getTradePracticeDeedID() {
        return tradePracticeDeedID;
    }

    public short getTradeAdvanceDeedID() {
        return tradeAdvanceDeedID;
    }

    public short getSkillAdvanceDeedID() {
        return skillAdvanceDeedID;
    }

    public short getItemBoughtDeedID() {
        return itemBoughtDeedID;
    }

    public short getItemSoldDeedID() {
        return itemSoldDeedID;
    }

    public short getCraftedItemSoldDeedID() {
        return craftedItemSoldDeedID;
    }

    public short getHaggledDeedID() {
        return haggledDeedID;
    }

    public short getQuestCompleteDeedID() {
        return questCompleteDeedID;
    }

    public short getFavorEarnedDeedID() {
        return favorEarnedDeedID;
    }

    public short getCharityDeedID() {
        return charityDeedID;
    }

    public short getLawBrokenDeedID() {
        return lawBrokenDeedID;
    }

    public short getTheftDeedID() {
        return theftDeedID;
    }

    public short getSlippedByDeedID() {
        return slippedByDeedID;
    }

    public short getBanishedDeedID() {
        return banishedDeedID;
    }

    public short getVillageRaidedDeedID() {
        return villageRaidedDeedID;
    }

    public short getContrabandSoldDeedID() {
        return contrabandSoldDeedID;
    }

    public short getShopBoughtDeedID() {
        return shopBoughtDeedID;
    }

    public short getLandBoughtDeedID() {
        return landBoughtDeedID;
    }

    // Accessible \\

    public boolean hasDeed(String deedName) {
        return RegistryUtility.getHandle(deedName2DeedID, deedID2DeedHandle, deedName) != null;
    }

    public short getDeedIDFromDeedName(String deedName) {

        if (!hasDeed(deedName) && internalLoader != null)
            ((DeedLoader) internalLoader).request(deedName);

        if (!hasDeed(deedName))
            throwException("Deed not found after load: \"" + deedName + "\"");

        return (short) deedName2DeedID.getInt(deedName);
    }

    public DeedHandle getDeedHandleFromDeedID(short deedID) {

        DeedHandle deedHandle = RegistryUtility.getHandle(deedID2DeedHandle, deedID);

        if (deedHandle == null)
            throwException("Deed ID not found: " + deedID);

        return deedHandle;
    }

    public int getDeedIDCount() {
        return deedID2DeedHandle.size();
    }
}

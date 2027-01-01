package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.shoppipeline.ShopSetting;
import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class NpcHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded NPC definition. Registered and owned by NpcManager. Delegates all accessors
     * through NpcData.
     */

    // Internal
    private NpcData npcData;

    // Constructor \\

    public void constructor(NpcData npcData) {

        // Internal
        this.npcData = npcData;
    }

    // Accessible \\

    public String getNpcName() {
        return npcData.getNpcName();
    }

    public short getNpcID() {
        return npcData.getNpcID();
    }

    public int getEntityTemplateID() {
        return npcData.getEntityTemplateID();
    }

    public short[] getGearTableIDs() {
        return npcData.getGearTableIDs();
    }

    public short getLootTableID() {
        return npcData.getLootTableID();
    }

    public boolean hasLoot() {
        return npcData.getLootTableID() != LootSetting.LOOT_TABLE_NONE;
    }

    public float getWanderBlocks() {
        return npcData.getWanderBlocks();
    }

    public boolean hasSchedule() {
        return npcData.getScheduleID() != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public short getScheduleID() {
        return npcData.getScheduleID();
    }

    public boolean worksAt(String[] constructTags) {

        String[] workTags = npcData.getWorkTags();

        for (int i = 0; i < workTags.length; i++)
            for (int j = 0; j < constructTags.length; j++)
                if (workTags[i].equals(constructTags[j]))
                    return true;

        return false;
    }

    public boolean isMending() {
        return npcData.isMending();
    }

    public NpcTemperamentStruct getTemperament() {
        return npcData.getTemperament();
    }

    public short getProfessionID() {
        return npcData.getProfessionID();
    }

    public int getLevelMin() {
        return npcData.getLevelMin();
    }

    public int getLevelMax() {
        return npcData.getLevelMax();
    }

    public short[] getTraitIDs() {
        return npcData.getTraitIDs();
    }

    public short[] getTraitPoolIDs() {
        return npcData.getTraitPoolIDs();
    }

    public int getTraitDraws() {
        return npcData.getTraitDraws();
    }

    public short[] getPossessionIDs() {
        return npcData.getPossessionIDs();
    }

    public short getShopID() {
        return npcData.getShopID();
    }

    public boolean hasShop() {
        return npcData.getShopID() != ShopSetting.SHOP_NONE;
    }

    public short[] getRankIDs() {
        return npcData.getRankIDs();
    }

    public boolean isRuler() {
        return npcData.getRuling() > EntitySetting.NPC_RULING_NONE;
    }

    public int getRuling() {
        return npcData.getRuling();
    }

    public boolean hasVassal() {
        return npcData.getVassalNpcID() != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public short getVassalNpcID() {
        return npcData.getVassalNpcID();
    }

    public boolean hasSlainUnseenDeed() {
        return npcData.getSlainUnseenDeedID() != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public boolean wearsArms() {
        return npcData.wearsArms();
    }

    public short getSlainUnseenDeedID() {
        return npcData.getSlainUnseenDeedID();
    }

    public NpcBondStruct[] getBonds() {
        return npcData.getBonds();
    }
}

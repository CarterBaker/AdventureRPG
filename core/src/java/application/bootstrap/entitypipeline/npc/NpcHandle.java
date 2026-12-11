package application.bootstrap.entitypipeline.npc;

import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class NpcHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded NPC definition. Registered and owned by
     * NpcManager. Delegates all accessors through NpcData.
     */

    // Internal
    private NpcData npcData;

    // Constructor \\

    public void constructor(NpcData npcData) {

        // Internal
        this.npcData = npcData;
    }

    // Accessible \\

    public NpcData getNpcData() {
        return npcData;
    }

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
        return npcData.getLootTableID() != EngineSetting.LOOT_TABLE_NONE;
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

    // True when a construct carrying any of the tags is somewhere its residents work
    public boolean worksAt(String[] constructTags) {

        String[] workTags = npcData.getWorkTags();

        for (int i = 0; i < workTags.length; i++)
            for (int j = 0; j < constructTags.length; j++)
                if (workTags[i].equals(constructTags[j]))
                    return true;

        return false;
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

    public NpcBondStruct[] getBonds() {
        return npcData.getBonds();
    }
}

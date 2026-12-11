package application.bootstrap.entitypipeline.npc;

import engine.root.DataPackage;

public class NpcData extends DataPackage {

    /*
     * Immutable NPC definition loaded from ARPG: the entity template it walks
     * the world as, the loot tables it is dressed and armed from as it comes
     * into the world, the loot table it drops when it falls, how far from its
     * spot it wanders, the temper it fights with, the profession it holds and
     * the range of levels a resident of it is drawn from, the traits every
     * resident of it has, the pool more are drawn from and how many, and the
     * bonds it holds residents of other NPCs by, the schedule its residents
     * keep their days by (the reserved ID for none, wandering about their
     * spot), the tags of the constructs its residents work at, and the
     * possessions a household of it keeps. Owned by NpcHandle for the engine
     * lifetime.
     */

    // Identity
    private final String npcName;
    private final short npcID;

    // Entity
    private final int entityTemplateID;

    // Loot
    private final short[] gearTableIDs;
    private final short lootTableID;

    // Behavior
    private final float wanderBlocks;
    private final NpcTemperamentStruct temperament;

    // Progression
    private final short professionID;
    private final int levelMin;
    private final int levelMax;

    // Nature
    private final short[] traitIDs;
    private final short[] traitPoolIDs;
    private final int traitDraws;
    private final NpcBondStruct[] bonds;

    // Days
    private final short scheduleID;
    private final String[] workTags;

    // Possessions
    private final short[] possessionIDs;

    // Constructor \\

    public NpcData(
            String npcName,
            short npcID,
            int entityTemplateID,
            short[] gearTableIDs,
            short lootTableID,
            float wanderBlocks,
            NpcTemperamentStruct temperament,
            short professionID,
            int levelMin,
            int levelMax,
            short[] traitIDs,
            short[] traitPoolIDs,
            int traitDraws,
            NpcBondStruct[] bonds,
            short scheduleID,
            String[] workTags,
            short[] possessionIDs) {

        // Identity
        this.npcName = npcName;
        this.npcID = npcID;

        // Entity
        this.entityTemplateID = entityTemplateID;

        // Loot
        this.gearTableIDs = gearTableIDs;
        this.lootTableID = lootTableID;

        // Behavior
        this.wanderBlocks = wanderBlocks;
        this.temperament = temperament;

        // Progression
        this.professionID = professionID;
        this.levelMin = levelMin;
        this.levelMax = levelMax;

        // Nature
        this.traitIDs = traitIDs;
        this.traitPoolIDs = traitPoolIDs;
        this.traitDraws = traitDraws;
        this.bonds = bonds;

        // Days
        this.scheduleID = scheduleID;
        this.workTags = workTags;

        // Possessions
        this.possessionIDs = possessionIDs;
    }

    public short getScheduleID() {
        return scheduleID;
    }

    public String[] getWorkTags() {
        return workTags;
    }

    // The possessions a household of it keeps
    public short[] getPossessionIDs() {
        return possessionIDs;
    }

    // Accessible \\

    public String getNpcName() {
        return npcName;
    }

    public short getNpcID() {
        return npcID;
    }

    public int getEntityTemplateID() {
        return entityTemplateID;
    }

    public short[] getGearTableIDs() {
        return gearTableIDs;
    }

    public short getLootTableID() {
        return lootTableID;
    }

    public float getWanderBlocks() {
        return wanderBlocks;
    }

    public NpcTemperamentStruct getTemperament() {
        return temperament;
    }

    public short getProfessionID() {
        return professionID;
    }

    public int getLevelMin() {
        return levelMin;
    }

    public int getLevelMax() {
        return levelMax;
    }

    public short[] getTraitIDs() {
        return traitIDs;
    }

    public short[] getTraitPoolIDs() {
        return traitPoolIDs;
    }

    public int getTraitDraws() {
        return traitDraws;
    }

    public NpcBondStruct[] getBonds() {
        return bonds;
    }
}

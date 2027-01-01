package application.bootstrap.entitypipeline.npc;

import engine.root.DataPackage;

public class NpcData extends DataPackage {

    /*
     * Immutable NPC definition loaded from ARPG: the entity template it walks the world as, the loot tables it is
     * dressed and armed from as it comes into the world, the loot table it drops when it falls, how far from its spot
     * it wanders, the temper it fights with, the profession it holds and the range of levels a resident of it is drawn
     * from, the traits every resident of it has, the pool more are drawn from and how many, and the bonds it holds
     * residents of other NPCs by, the schedule its residents keep their days by (the reserved ID for none, wandering
     * about their spot), the tags of the constructs its residents work at, whether they mend buildings, their own and
     * for whoever hires them, the possessions a household of it keeps, the ranks it can raise others to, how strongly
     * it rules the land about it (nothing for one who does not), the NPC that holds its seat where no kingdom has its
     * crown (the reserved ID where it holds it anywhere), whether it serves in the arms of whoever holds its land, and
     * the deed that killing it unseen is (the reserved ID for none). Owned by NpcHandle for the engine lifetime.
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
    private final NpcTemperamentStruct npcTemperamentStruct;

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
    private final boolean mending;

    // Possessions
    private final short[] possessionIDs;

    // Shop
    private final short shopID;

    // Standing
    private final short[] rankIDs;
    private final int ruling;
    private final short vassalNpcID;
    private final boolean wearsArms;
    private final short slainUnseenDeedID;

    // Constructor \\

    public NpcData(
            String npcName,
            short npcID,
            int entityTemplateID,
            short[] gearTableIDs,
            short lootTableID,
            float wanderBlocks,
            NpcTemperamentStruct npcTemperamentStruct,
            short professionID,
            int levelMin,
            int levelMax,
            short[] traitIDs,
            short[] traitPoolIDs,
            int traitDraws,
            NpcBondStruct[] bonds,
            short scheduleID,
            String[] workTags,
            boolean mending,
            short[] possessionIDs,
            short shopID,
            short[] rankIDs,
            int ruling,
            short vassalNpcID,
            boolean wearsArms,
            short slainUnseenDeedID) {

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
        this.npcTemperamentStruct = npcTemperamentStruct;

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
        this.mending = mending;

        // Possessions
        this.possessionIDs = possessionIDs;

        // Shop
        this.shopID = shopID;

        // Standing
        this.rankIDs = rankIDs;
        this.ruling = ruling;
        this.vassalNpcID = vassalNpcID;
        this.wearsArms = wearsArms;
        this.slainUnseenDeedID = slainUnseenDeedID;
    }

    public short getScheduleID() {
        return scheduleID;
    }

    public String[] getWorkTags() {
        return workTags;
    }

    public boolean isMending() {
        return mending;
    }

    public short[] getPossessionIDs() {
        return possessionIDs;
    }

    public short getShopID() {
        return shopID;
    }

    public short[] getRankIDs() {
        return rankIDs;
    }

    public int getRuling() {
        return ruling;
    }

    public short getVassalNpcID() {
        return vassalNpcID;
    }

    public boolean wearsArms() {
        return wearsArms;
    }

    public short getSlainUnseenDeedID() {
        return slainUnseenDeedID;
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
        return npcTemperamentStruct;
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

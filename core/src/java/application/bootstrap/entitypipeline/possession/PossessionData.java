package application.bootstrap.entitypipeline.possession;

import engine.root.DataPackage;

public class PossessionData extends DataPackage {

    /*
     * Immutable possession built from ARPG by PossessionBuilder: one kind of
     * thing a household keeps — a bed, a chest, a chair, a broom — and the
     * need for it. The furnishing table it is drawn from (the architecture's
     * own piece where it fills the table), the tags activities ask for it by,
     * the household roles, ages and traits of the members it serves (holding
     * one of its traits when it names any, none of its shunned ones) and how
     * many one serves, the chance a household gets one each time the need
     * arises and how many days after, how many years one lasts (none for
     * good), the loot table one found is filled from, and how high above its
     * base a being rests on it (its top when it names none).
     */

    // Identity
    private final String possessionName;
    private final short possessionID;
    private final int nameSeed;

    // Item
    private final short furnishingID;
    private final short lootTableID;
    private final short[] tagIDs;
    private final float restBlocks;

    // Need
    private final int roleMask;
    private final short[] traitIDs;
    private final short[] notTraitIDs;
    private final float ageMinYears;
    private final float ageMaxYears;
    private final int serves;

    // Getting
    private final float chance;
    private final float delayMinDays;
    private final float delayMaxDays;
    private final float lastsYears;

    // Constructor \\

    public PossessionData(
            String possessionName,
            short possessionID,
            int nameSeed,
            short furnishingID,
            short lootTableID,
            short[] tagIDs,
            float restBlocks,
            int roleMask,
            short[] traitIDs,
            short[] notTraitIDs,
            float ageMinYears,
            float ageMaxYears,
            int serves,
            float chance,
            float delayMinDays,
            float delayMaxDays,
            float lastsYears) {

        // Identity
        this.possessionName = possessionName;
        this.possessionID = possessionID;
        this.nameSeed = nameSeed;

        // Item
        this.furnishingID = furnishingID;
        this.lootTableID = lootTableID;
        this.tagIDs = tagIDs;
        this.restBlocks = restBlocks;

        // Need
        this.roleMask = roleMask;
        this.traitIDs = traitIDs;
        this.notTraitIDs = notTraitIDs;
        this.ageMinYears = ageMinYears;
        this.ageMaxYears = ageMaxYears;
        this.serves = serves;

        // Getting
        this.chance = chance;
        this.delayMinDays = delayMinDays;
        this.delayMaxDays = delayMaxDays;
        this.lastsYears = lastsYears;
    }

    // Accessible \\

    public String getPossessionName() {
        return possessionName;
    }

    public short getPossessionID() {
        return possessionID;
    }

    // The 32-bit hash of its name, which its units are known by
    public int getNameSeed() {
        return nameSeed;
    }

    public short getFurnishingID() {
        return furnishingID;
    }

    public short getLootTableID() {
        return lootTableID;
    }

    public short[] getTagIDs() {
        return tagIDs;
    }

    // How high above its base a being rests on it, in blocks, below zero for its top
    public float getRestBlocks() {
        return restBlocks;
    }

    // The household roles it serves, one bit to each by its ordinal
    public int getRoleMask() {
        return roleMask;
    }

    // The traits a member it serves holds one of, any member when none
    public short[] getTraitIDs() {
        return traitIDs;
    }

    // The traits a member it serves holds none of
    public short[] getNotTraitIDs() {
        return notTraitIDs;
    }

    public float getAgeMinYears() {
        return ageMinYears;
    }

    public float getAgeMaxYears() {
        return ageMaxYears;
    }

    public int getServes() {
        return serves;
    }

    public float getChance() {
        return chance;
    }

    public float getDelayMinDays() {
        return delayMinDays;
    }

    public float getDelayMaxDays() {
        return delayMaxDays;
    }

    // How many years one lasts, none for good
    public float getLastsYears() {
        return lastsYears;
    }
}

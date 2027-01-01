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
     * good), the loot table one found is filled from, the filling set out on
     * one where its place names none, and how high above its
     * base a being rests on it (its top when it names none), and what a member
     * without one asks for (nothing for what nobody asks others for).
     */

    // Identity
    private final String possessionName;
    private final short possessionID;
    private final int nameSeed;
    private final String called;

    // Item
    private final short furnishingID;
    private final short lootTableID;
    private final short fillingID;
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
            String called,
            short furnishingID,
            short lootTableID,
            short fillingID,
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
        this.called = called;

        // Item
        this.furnishingID = furnishingID;
        this.lootTableID = lootTableID;
        this.fillingID = fillingID;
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

    public int getNameSeed() {
        return nameSeed;
    }

    public String getCalled() {
        return called;
    }

    public short getFurnishingID() {
        return furnishingID;
    }

    public short getLootTableID() {
        return lootTableID;
    }

    public short getFillingID() {
        return fillingID;
    }

    public short[] getTagIDs() {
        return tagIDs;
    }

    public float getRestBlocks() {
        return restBlocks;
    }

    public int getRoleMask() {
        return roleMask;
    }

    public short[] getTraitIDs() {
        return traitIDs;
    }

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

    public float getLastsYears() {
        return lastsYears;
    }
}

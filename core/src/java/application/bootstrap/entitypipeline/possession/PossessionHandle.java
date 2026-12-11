package application.bootstrap.entitypipeline.possession;

import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class PossessionHandle extends HandlePackage {

    /*
     * Persistent possession. Wraps PossessionData and delegates all access
     * through it.
     */

    // Internal
    private PossessionData possessionData;

    // Constructor \\

    public void constructor(PossessionData possessionData) {
        this.possessionData = possessionData;
    }

    // Need \\

    // True when a member in a role, of an age and holding so many of its traits is one the possession serves
    public boolean serves(NpcHouseholdRole role, float ageYears, short[] traitIDs, int traitCount) {
        return (possessionData.getRoleMask() & (1 << role.ordinal())) != 0
                && ageYears >= possessionData.getAgeMinYears()
                && ageYears <= possessionData.getAgeMaxYears()
                && (possessionData.getTraitIDs().length == 0
                        || holdsAny(possessionData.getTraitIDs(), traitIDs, traitCount))
                && !holdsAny(possessionData.getNotTraitIDs(), traitIDs, traitCount);
    }

    // True when any of the traits held is among those asked for
    private static boolean holdsAny(short[] asked, short[] traitIDs, int traitCount) {

        for (int i = 0; i < traitCount; i++)
            for (int j = 0; j < asked.length; j++)
                if (traitIDs[i] == asked[j])
                    return true;

        return false;
    }

    // True when activities may ask for it by a tag
    public boolean hasTag(short tagID) {

        short[] tagIDs = possessionData.getTagIDs();

        for (int i = 0; i < tagIDs.length; i++)
            if (tagIDs[i] == tagID)
                return true;

        return false;
    }

    // Accessible \\

    public PossessionData getPossessionData() {
        return possessionData;
    }

    public String getPossessionName() {
        return possessionData.getPossessionName();
    }

    public short getPossessionID() {
        return possessionData.getPossessionID();
    }

    public int getNameSeed() {
        return possessionData.getNameSeed();
    }

    public short getFurnishingID() {
        return possessionData.getFurnishingID();
    }

    public short getLootTableID() {
        return possessionData.getLootTableID();
    }

    public boolean hasLoot() {
        return possessionData.getLootTableID() != EngineSetting.LOOT_TABLE_NONE;
    }

    public short[] getTagIDs() {
        return possessionData.getTagIDs();
    }

    public float getRestBlocks() {
        return possessionData.getRestBlocks();
    }

    // True when a being rests on its top rather than at a height of its own
    public boolean restsOnTop() {
        return possessionData.getRestBlocks() < 0f;
    }

    public float getAgeMinYears() {
        return possessionData.getAgeMinYears();
    }

    public float getAgeMaxYears() {
        return possessionData.getAgeMaxYears();
    }

    public int getServes() {
        return possessionData.getServes();
    }

    public float getChance() {
        return possessionData.getChance();
    }

    public float getDelayMinDays() {
        return possessionData.getDelayMinDays();
    }

    public float getDelayMaxDays() {
        return possessionData.getDelayMaxDays();
    }

    public float getLastsYears() {
        return possessionData.getLastsYears();
    }

    // True when one never wears out
    public boolean lastsForGood() {
        return possessionData.getLastsYears() <= 0f;
    }
}

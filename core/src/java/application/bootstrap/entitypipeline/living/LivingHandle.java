package application.bootstrap.entitypipeline.living;

import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class LivingHandle extends HandlePackage {

    /*
     * Persistent living. Wraps LivingData and delegates all access through
     * it, and says whether a being of an age and traits may take it up.
     */

    // Internal
    private LivingData livingData;

    // Constructor \\

    public void constructor(LivingData livingData) {
        this.livingData = livingData;
    }

    // Accessible \\

    public LivingData getLivingData() {
        return livingData;
    }

    public String getLivingName() {
        return livingData.getLivingName();
    }

    public short getLivingID() {
        return livingData.getLivingID();
    }

    public LivingPlace getPlace() {
        return livingData.getPlace();
    }

    public float getWeight() {
        return livingData.getWeight();
    }

    public float getAgeMinYears() {
        return livingData.getAgeMinYears();
    }

    public float getAgeMaxYears() {
        return livingData.getAgeMaxYears();
    }

    // True when beings living it roam the world rather than staying in a place
    public boolean isRoaming() {
        return !livingData.getRoamNpcName().equals(EngineSetting.LIVING_ROAM_NONE);
    }

    public String getRoamNpcName() {
        return livingData.getRoamNpcName();
    }

    public float getRoamSpacingBlocks() {
        return livingData.getRoamSpacingBlocks();
    }

    public float getRoamDriftBlocks() {
        return livingData.getRoamDriftBlocks();
    }

    public float getRoamSwayBlocks() {
        return livingData.getRoamSwayBlocks();
    }

    public float getRoamSwayDays() {
        return livingData.getRoamSwayDays();
    }

    // True when a being of an age, holding the traits given, may take it up: within its ages, holding every trait it
    // asks for and none it forbids
    public boolean admits(float ageYears, short[] traitIDs, int traitCount) {

        if (ageYears < livingData.getAgeMinYears() || ageYears > livingData.getAgeMaxYears())
            return false;

        short[] required = livingData.getTraitIDs();
        short[] forbidden = livingData.getNotTraitIDs();

        for (int i = 0; i < required.length; i++)
            if (!holds(required[i], traitIDs, traitCount))
                return false;

        for (int i = 0; i < forbidden.length; i++)
            if (holds(forbidden[i], traitIDs, traitCount))
                return false;

        return true;
    }

    private static boolean holds(short traitID, short[] traitIDs, int traitCount) {

        for (int i = 0; i < traitCount; i++)
            if (traitIDs[i] == traitID)
                return true;

        return false;
    }
}

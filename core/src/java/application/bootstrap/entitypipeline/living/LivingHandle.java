package application.bootstrap.entitypipeline.living;

import application.bootstrap.dialoguepipeline.util.TraitUtility;
import application.bootstrap.entitypipeline.EntitySetting;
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

    public boolean isRoaming() {
        return !livingData.getRoamNpcName().equals(EntitySetting.LIVING_ROAM_NONE);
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

    public float getRoamFromHour() {
        return livingData.getRoamFromHour();
    }

    public float getRoamToHour() {
        return livingData.getRoamToHour();
    }

    public short getRoamScheduleID() {
        return livingData.getRoamScheduleID();
    }

    public boolean admits(float ageYears, short[] traitIDs, int traitCount) {
        return ageYears >= livingData.getAgeMinYears() && ageYears <= livingData.getAgeMaxYears()
                && TraitUtility.admits(livingData.getTraitIDs(), livingData.getNotTraitIDs(), traitIDs, traitCount);
    }
}

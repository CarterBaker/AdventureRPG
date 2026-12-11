package application.bootstrap.worldpipeline.awaylife;

import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import engine.root.HandlePackage;

public class AwayLifeHandle extends HandlePackage {

    /*
     * Persistent away life. Wraps AwayLifeData and delegates all access
     * through it.
     */

    // Internal
    private AwayLifeData awayLifeData;

    // Constructor \\

    public void constructor(AwayLifeData awayLifeData) {
        this.awayLifeData = awayLifeData;
    }

    // Accessible \\

    public AwayLifeData getAwayLifeData() {
        return awayLifeData;
    }

    public String getAwayLifeName() {
        return awayLifeData.getAwayLifeName();
    }

    public short getAwayLifeID() {
        return awayLifeData.getAwayLifeID();
    }

    public float getPerilPerDay() {
        return awayLifeData.getPerilPerDay();
    }

    // True when a day spent here may be the last
    public boolean isPerilous() {
        return awayLifeData.getPerilPerDay() > 0f;
    }

    public String getWarning() {
        return awayLifeData.getWarning();
    }

    public EquipmentSlot[] getSetDownSlots() {
        return awayLifeData.getSetDownSlots();
    }

    public float getSetDownDays() {
        return awayLifeData.getSetDownDays();
    }

    public AwayLifeStageStruct[] getStages(String raceName) {
        return awayLifeData.getStages(raceName);
    }
}

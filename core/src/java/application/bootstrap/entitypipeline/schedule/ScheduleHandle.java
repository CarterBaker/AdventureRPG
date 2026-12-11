package application.bootstrap.entitypipeline.schedule;

import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class ScheduleHandle extends HandlePackage {

    /*
     * Persistent schedule. Wraps ScheduleData and delegates all access
     * through it.
     */

    // Internal
    private ScheduleData scheduleData;

    // Constructor \\

    public void constructor(ScheduleData scheduleData) {
        this.scheduleData = scheduleData;
    }

    // Accessible \\

    public ScheduleData getScheduleData() {
        return scheduleData;
    }

    public String getScheduleName() {
        return scheduleData.getScheduleName();
    }

    public short getScheduleID() {
        return scheduleData.getScheduleID();
    }

    public ScheduleBlockStruct[] getBlocks() {
        return scheduleData.getBlocks();
    }

    public boolean hasDeathbed() {
        return scheduleData.getDeathbedActivityID() != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public short getDeathbedActivityID() {
        return scheduleData.getDeathbedActivityID();
    }

    public float getDeathbedDays() {
        return scheduleData.getDeathbedDays();
    }

    public boolean hasFear() {
        return scheduleData.getFearActivityID() != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public short getFearActivityID() {
        return scheduleData.getFearActivityID();
    }

    public short getFearReplacesActivityID() {
        return scheduleData.getFearReplacesActivityID();
    }

    public float getFearAgeMaxYears() {
        return scheduleData.getFearAgeMaxYears();
    }

    public float getFearChance() {
        return scheduleData.getFearChance();
    }
}

package application.bootstrap.craftingpipeline.worktype;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.worldpipeline.particle.PuffStyleStruct;
import engine.root.HandlePackage;

public class WorkTypeHandle extends HandlePackage {

    /*
     * Persistent kind of work. Registered and owned by WorkTypeManager, wraps WorkTypeData and delegates all access
     * through it.
     */

    // Internal
    private WorkTypeData workTypeData;

    // Constructor \\

    public void constructor(WorkTypeData workTypeData) {
        this.workTypeData = workTypeData;
    }

    // Accessible \\

    public String getWorkTypeName() {
        return workTypeData.getWorkTypeName();
    }

    public short getWorkTypeID() {
        return workTypeData.getWorkTypeID();
    }

    public String getDisplayName() {
        return workTypeData.getDisplayName();
    }

    public String getHint() {
        return workTypeData.getHint();
    }

    public short getToolTypeID() {
        return workTypeData.getToolTypeID();
    }

    public boolean needsTool() {
        return workTypeData.getToolTypeID() != ItemSetting.TOOL_NONE;
    }

    public short getSkillID() {
        return workTypeData.getSkillID();
    }

    public int getStrokeCount() {
        return workTypeData.getStrokeCount();
    }

    public float getSeconds() {
        return workTypeData.getSeconds();
    }

    public boolean isBurning() {
        return workTypeData.isBurning();
    }

    public boolean isDrawing() {
        return workTypeData.isDrawing();
    }

    public short[] getDrawnParticleIDs() {
        return workTypeData.getDrawnParticleIDs();
    }

    public boolean isHeating() {
        return workTypeData.isHeating();
    }

    public boolean isHot() {
        return workTypeData.isHot();
    }

    public int getCueID() {
        return workTypeData.getCueID();
    }

    public PuffStyleStruct getPuffStyle() {
        return workTypeData.getPuffStyle();
    }

    public int getFlakeCount() {
        return workTypeData.getFlakeCount();
    }

    public float getFlakeSpeed() {
        return workTypeData.getFlakeSpeed();
    }

    public String[] getStationNames() {
        return workTypeData.getStationNames();
    }

    public boolean isDoneAt(String stationName) {

        for (String name : workTypeData.getStationNames())
            if (name.equals(stationName))
                return true;

        return false;
    }
}

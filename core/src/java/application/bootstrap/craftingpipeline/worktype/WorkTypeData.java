package application.bootstrap.craftingpipeline.worktype;

import application.bootstrap.worldpipeline.particle.PuffStyleStruct;
import engine.root.DataPackage;

public class WorkTypeData extends DataPackage {

    /*
     * Immutable kind of work, as sawing or forging is, loaded from ARPG. Names itself and the word a being is told to
     * do it with, the tool it takes when it takes one and the skill it trains, how many strokes it is and how many
     * seconds it then goes on by itself, whether it burns and so needs air to burn in, whether it heats what is worked
     * and whether what is worked must be hot, what it sounds like and throws up, and every item it can be done at.
     */

    // Identity
    private final String workTypeName;
    private final short workTypeID;
    private final String displayName;
    private final String hint;

    // Hands
    private final short toolTypeID;
    private final short skillID;

    // Length
    private final int strokeCount;
    private final float seconds;

    // Air and Heat
    private final boolean burning;
    private final short[] drawnParticleIDs;
    private final boolean heating;
    private final boolean hot;

    // Effect
    private final int cueID;
    private final PuffStyleStruct puffStyleStruct;
    private final int flakeCount;
    private final float flakeSpeed;

    // Stations
    private final String[] stationNames;

    // Constructor \\

    public WorkTypeData(
            String workTypeName,
            short workTypeID,
            String displayName,
            String hint,
            short toolTypeID,
            short skillID,
            int strokeCount,
            float seconds,
            boolean burning,
            short[] drawnParticleIDs,
            boolean heating,
            boolean hot,
            int cueID,
            PuffStyleStruct puffStyleStruct,
            int flakeCount,
            float flakeSpeed,
            String[] stationNames) {

        // Identity
        this.workTypeName = workTypeName;
        this.workTypeID = workTypeID;
        this.displayName = displayName;
        this.hint = hint;

        // Hands
        this.toolTypeID = toolTypeID;
        this.skillID = skillID;

        // Length
        this.strokeCount = strokeCount;
        this.seconds = seconds;

        // Air and Heat
        this.burning = burning;
        this.drawnParticleIDs = drawnParticleIDs;
        this.heating = heating;
        this.hot = hot;

        // Effect
        this.cueID = cueID;
        this.puffStyleStruct = puffStyleStruct;
        this.flakeCount = flakeCount;
        this.flakeSpeed = flakeSpeed;

        // Stations
        this.stationNames = stationNames;
    }

    // Accessible \\

    public String getWorkTypeName() {
        return workTypeName;
    }

    public short getWorkTypeID() {
        return workTypeID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getHint() {
        return hint;
    }

    public short getToolTypeID() {
        return toolTypeID;
    }

    public short getSkillID() {
        return skillID;
    }

    public int getStrokeCount() {
        return strokeCount;
    }

    public float getSeconds() {
        return seconds;
    }

    public boolean isBurning() {
        return burning;
    }

    public boolean isDrawing() {
        return drawnParticleIDs.length > 0;
    }

    public short[] getDrawnParticleIDs() {
        return drawnParticleIDs;
    }

    public boolean isHeating() {
        return heating;
    }

    public boolean isHot() {
        return hot;
    }

    public int getCueID() {
        return cueID;
    }

    public PuffStyleStruct getPuffStyle() {
        return puffStyleStruct;
    }

    public int getFlakeCount() {
        return flakeCount;
    }

    public float getFlakeSpeed() {
        return flakeSpeed;
    }

    public String[] getStationNames() {
        return stationNames;
    }
}

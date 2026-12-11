package application.bootstrap.entitypipeline.schedule;

import engine.root.DataPackage;

public class ScheduleData extends DataPackage {

    /*
     * Immutable schedule built from ARPG by ScheduleBuilder: how a being of
     * an NPC keeps its day — its blocks, the first that admits it at an hour
     * deciding what it keeps to — and the stages of life that override them:
     * the activity it keeps through its last days before it dies and how many
     * days that is, and the activity a young child afraid in the night keeps
     * in place of one of its own, how young it must be and the chance of a
     * night it is afraid. An override naming the reserved ID is none.
     */

    // Identity
    private final String scheduleName;
    private final short scheduleID;

    // Blocks
    private final ScheduleBlockStruct[] blocks;

    // Deathbed
    private final short deathbedActivityID;
    private final float deathbedDays;

    // Night Fear
    private final short fearActivityID;
    private final short fearReplacesActivityID;
    private final float fearAgeMaxYears;
    private final float fearChance;

    // Constructor \\

    public ScheduleData(
            String scheduleName,
            short scheduleID,
            ScheduleBlockStruct[] blocks,
            short deathbedActivityID,
            float deathbedDays,
            short fearActivityID,
            short fearReplacesActivityID,
            float fearAgeMaxYears,
            float fearChance) {

        // Identity
        this.scheduleName = scheduleName;
        this.scheduleID = scheduleID;

        // Blocks
        this.blocks = blocks;

        // Deathbed
        this.deathbedActivityID = deathbedActivityID;
        this.deathbedDays = deathbedDays;

        // Night Fear
        this.fearActivityID = fearActivityID;
        this.fearReplacesActivityID = fearReplacesActivityID;
        this.fearAgeMaxYears = fearAgeMaxYears;
        this.fearChance = fearChance;
    }

    // Accessible \\

    public String getScheduleName() {
        return scheduleName;
    }

    public short getScheduleID() {
        return scheduleID;
    }

    public ScheduleBlockStruct[] getBlocks() {
        return blocks;
    }

    public short getDeathbedActivityID() {
        return deathbedActivityID;
    }

    public float getDeathbedDays() {
        return deathbedDays;
    }

    public short getFearActivityID() {
        return fearActivityID;
    }

    public short getFearReplacesActivityID() {
        return fearReplacesActivityID;
    }

    public float getFearAgeMaxYears() {
        return fearAgeMaxYears;
    }

    public float getFearChance() {
        return fearChance;
    }
}

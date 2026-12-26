package application.bootstrap.entitypipeline.schedule;

import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import engine.root.StructPackage;

public class ScheduleBlockStruct extends StructPackage {

    /*
     * One stretch of a schedule's day: the hours it runs from and to in the
     * calendar's hours, running past midnight when it ends before it starts,
     * the places in a household it is kept by (none naming every place) and
     * the ages it is kept at, in calendar years, and the activities one of
     * which is kept through each stretch of hours, each as likely as its
     * weight.
     */

    // Values
    private final float fromHour;
    private final float toHour;
    private final int roleMask;
    private final float ageMinYears;
    private final float ageMaxYears;
    private final short[] activityIDs;
    private final float[] cumulativeWeights;

    // Constructor \\

    public ScheduleBlockStruct(
            float fromHour,
            float toHour,
            int roleMask,
            float ageMinYears,
            float ageMaxYears,
            short[] activityIDs,
            float[] cumulativeWeights) {

        this.fromHour = fromHour;
        this.toHour = toHour;
        this.roleMask = roleMask;
        this.ageMinYears = ageMinYears;
        this.ageMaxYears = ageMaxYears;
        this.activityIDs = activityIDs;
        this.cumulativeWeights = cumulativeWeights;
    }

    // Accessible \\

    public boolean admits(float hour, NpcHouseholdRole role, float ageYears) {

        boolean inHours = fromHour <= toHour
                ? hour >= fromHour && hour < toHour
                : hour >= fromHour || hour < toHour;

        return inHours
                && (roleMask == 0 || (roleMask & (1 << role.ordinal())) != 0)
                && ageYears >= ageMinYears && ageYears <= ageMaxYears;
    }

    public float getFromHour() {
        return fromHour;
    }

    public float getToHour() {
        return toHour;
    }

    public short[] getActivityIDs() {
        return activityIDs;
    }

    public float[] getCumulativeWeights() {
        return cumulativeWeights;
    }
}

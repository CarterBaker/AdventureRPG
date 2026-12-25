package application.bootstrap.universepipeline.planet;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3Double;

public class MeteorShowerStruct extends StructPackage {

    /*
     * One meteor shower a planet passes through every year: the date it
     * begins, how many days it lasts, how many meteors an hour fall at its
     * peak in the middle of them, and the radiant, the point among the stars
     * all of them seem to stream from.
     */

    // Date
    private final int startMonth;
    private final int startDayOfMonth;
    private final int days;

    // Shower
    private final float hourlyCount;
    private final Vector3Double radiant;

    // Constructor \\

    public MeteorShowerStruct(
            int startMonth,
            int startDayOfMonth,
            int days,
            float hourlyCount,
            Vector3Double radiant) {

            // Date
        this.startMonth = startMonth;
        this.startDayOfMonth = startDayOfMonth;
        this.days = days;

        // Shower
        this.hourlyCount = hourlyCount;
        this.radiant = radiant;
    }

    // Accessible \\

    public int getStartMonth() {
        return startMonth;
    }

    public int getStartDayOfMonth() {
        return startDayOfMonth;
    }

    public int getDays() {
        return days;
    }

    public float getHourlyCount() {
        return hourlyCount;
    }

    public Vector3Double getRadiant() {
        return radiant;
    }
}

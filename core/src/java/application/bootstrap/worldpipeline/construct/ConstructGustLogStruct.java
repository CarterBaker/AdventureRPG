package application.bootstrap.worldpipeline.construct;

import java.util.Arrays;

import engine.root.StructPackage;

public class ConstructGustLogStruct extends StructPackage {

    /*
     * How hard it gusts over one settlement, hour by hour, for ConstructWeatheringBranch: the work a gust of each hour
     * of the calendar can do, zero in a calm one, and how far the settlement's own clock runs ahead of the calendar's.
     * The hours lie in a ring, each kept with the hour it is of, so a new day only has its own to work out.
     */

    // Clock
    private final double aheadDays;

    // Hours
    private final long[] hours;
    private final float[] works;

    // Constructor \\

    public ConstructGustLogStruct(double aheadDays, int hourCount) {

        // Clock
        this.aheadDays = aheadDays;

        // Hours
        this.hours = new long[hourCount];
        this.works = new float[hourCount];

        Arrays.fill(hours, Long.MIN_VALUE);
    }

    // Management \\

    public void set(long hour, float work) {

        int index = Math.floorMod(hour, hours.length);

        hours[index] = hour;
        works[index] = work;
    }

    // Accessible \\

    public double getAheadDays() {
        return aheadDays;
    }

    public boolean holds(long hour) {
        return hours[Math.floorMod(hour, hours.length)] == hour;
    }

    public float getWork(long hour) {
        return works[Math.floorMod(hour, hours.length)];
    }
}

package application.bootstrap.calendarpipeline.calendar;

import engine.root.StructPackage;

public class CalendarTimeStruct extends StructPackage {

    /*
     * The shape of a day and a year for this calendar — game days per real
     * day, hours per day, minutes per hour, the middayOffset (the fraction of
     * the calendar day at which the sun peaks, 0.5 for a clock-face noon). Each
     * calendar defines its own.
     */

    // Internal
    private final int daysPerDay;
    private final int hoursPerDay;
    private final int minutesPerHour;
    private final float middayOffset;

    // Constructor \\

    public CalendarTimeStruct(
            int daysPerDay,
            int hoursPerDay,
            int minutesPerHour,
            float middayOffset) {

        // Internal
        this.daysPerDay = daysPerDay;
        this.hoursPerDay = hoursPerDay;
        this.minutesPerHour = minutesPerHour;
        this.middayOffset = middayOffset;
    }

    // Accessible \\

    public int getDaysPerDay() {
        return daysPerDay;
    }

    public int getHoursPerDay() {
        return hoursPerDay;
    }

    public int getMinutesPerHour() {
        return minutesPerHour;
    }

    public float getMiddayOffset() {
        return middayOffset;
    }
}

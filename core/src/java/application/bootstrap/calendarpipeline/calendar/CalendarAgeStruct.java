package application.bootstrap.calendarpipeline.calendar;

import engine.root.StructPackage;

public class CalendarAgeStruct extends StructPackage {

    /*
     * One age of a calendar: what people call it and the calendar year it began in, counted from the calendar's first
     * year. It lasts until the next one begins, and the last of them has no end written.
     */

    // Internal
    private final String ageName;
    private final int firstYear;

    // Constructor \\

    public CalendarAgeStruct(String ageName, int firstYear) {

        // Internal
        this.ageName = ageName;
        this.firstYear = firstYear;
    }

    // Accessible \\

    public String getAgeName() {
        return ageName;
    }

    public int getFirstYear() {
        return firstYear;
    }
}

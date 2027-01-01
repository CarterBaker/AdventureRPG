package application.bootstrap.calendarpipeline.calendar;

import application.bootstrap.calendarpipeline.CalendarSetting;
import engine.root.DataPackage;
import it.unimi.dsi.fastutil.objects.Object2ByteOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CalendarData extends DataPackage {

    /*
     * Immutable calendar definition loaded from ARPG. Holds the day and month layout for one named calendar, the ages
     * its years fall into, the exact starting point in the calendar's own units of time, and the shape of its day and
     * year. Years are counted on from the calendar's first, and each age counts its own from the year it began in, so
     * writing another age renames years and never moves a day. The seasons that divide its year are each planet's own.
     * Owned by CalendarHandle for the engine lifetime.
     */

    // Internal
    private final String calendarName;
    private final ObjectArrayList<String> daysOfWeek;
    private final ObjectArrayList<String> monthNames;
    private final Object2ByteOpenHashMap<String> monthDays;

    // Calculated
    private final int totalDaysInYear;

    // Ages
    private final ObjectArrayList<CalendarAgeStruct> calendarAgeStructs;

    // Starting Point
    private final CalendarStartStruct calendarStartStruct;

    // Time Structure
    private final CalendarTimeStruct calendarTimeStruct;

    // Constructor \\

    public CalendarData(
            String calendarName,
            ObjectArrayList<String> daysOfWeek,
            ObjectArrayList<String> monthNames,
            Object2ByteOpenHashMap<String> monthDays,
            int totalDaysInYear,
            ObjectArrayList<CalendarAgeStruct> calendarAgeStructs,
            CalendarStartStruct calendarStartStruct,
            CalendarTimeStruct calendarTimeStruct) {

        // Internal
        this.calendarName = calendarName;
        this.daysOfWeek = daysOfWeek;
        this.monthNames = monthNames;
        this.monthDays = monthDays;

        // Calculated
        this.totalDaysInYear = totalDaysInYear;

        // Ages
        this.calendarAgeStructs = calendarAgeStructs;

        // Starting Point
        this.calendarStartStruct = calendarStartStruct;

        // Time Structure
        this.calendarTimeStruct = calendarTimeStruct;
    }

    // Date \\

    public int getDayOfYearZeroIndexed(int month, int dayOfMonth) {

        int dayOfYear = 0;

        for (int i = 0; i < month; i++)
            dayOfYear += monthDays.getByte(monthNames.get(i));

        dayOfYear += dayOfMonth - 1;

        return dayOfYear;
    }

    // Ages \\

    public int getAgeOfYear(long calendarYear) {

        int age = calendarAgeStructs.size();

        while (age > CalendarSetting.CALENDAR_AGE_NONE && calendarAgeStructs.get(age - 1).getFirstYear() > calendarYear)
            age--;

        return age;
    }

    public int getFirstYearOfAge(int age) {

        if (age > calendarAgeStructs.size())
            return CalendarSetting.CALENDAR_YEAR_NOT_COME;

        return age > CalendarSetting.CALENDAR_AGE_NONE ? calendarAgeStructs.get(age - 1).getFirstYear() : 0;
    }

    // Accessible \\

    public String getCalendarName() {
        return calendarName;
    }

    public ObjectArrayList<String> getDaysOfWeek() {
        return daysOfWeek;
    }

    public ObjectArrayList<String> getMonthNames() {
        return monthNames;
    }

    public Object2ByteOpenHashMap<String> getMonthDays() {
        return monthDays;
    }

    public int getTotalDaysInYear() {
        return totalDaysInYear;
    }

    public ObjectArrayList<CalendarAgeStruct> getAges() {
        return calendarAgeStructs;
    }

    public CalendarStartStruct getStart() {
        return calendarStartStruct;
    }

    public CalendarTimeStruct getTime() {
        return calendarTimeStruct;
    }
}

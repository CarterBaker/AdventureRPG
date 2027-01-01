package application.bootstrap.calendarpipeline.calendar;

import application.bootstrap.calendarpipeline.CalendarSetting;
import engine.root.HandlePackage;

public class CalendarHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded calendar definition. Registered and
     * owned by CalendarManager. Delegates all accessors through CalendarData,
     * including the calendar's ages and starting point, and its own day/year
     * shape.
     */

    // Internal
    private CalendarData calendarData;

    // Constructor \\

    public void constructor(CalendarData calendarData) {

        // Internal
        this.calendarData = calendarData;
    }

    // Starting Point \\

    public int getStartYear() {
        return calendarData.getFirstYearOfAge(calendarData.getStart().getAge()) + calendarData.getStart().getYear();
    }

    public int getStartMonth() {
        return calendarData.getStart().getMonth();
    }

    public int getStartDayOfMonth() {
        return calendarData.getStart().getDayOfMonth();
    }

    public int getStartHour() {
        return calendarData.getStart().getHour();
    }

    public int getStartMinute() {
        return calendarData.getStart().getMinute();
    }

    // Time Structure \\

    public int getDaysPerDay() {
        return calendarData.getTime().getDaysPerDay();
    }

    public int getHoursPerDay() {
        return calendarData.getTime().getHoursPerDay();
    }

    public int getMinutesPerHour() {
        return calendarData.getTime().getMinutesPerHour();
    }

    public float getMiddayOffset() {
        return calendarData.getTime().getMiddayOffset();
    }

    // Ages \\

    public int getAgeCount() {
        return calendarData.getAges().size();
    }

    public int getAgeOfYear(long calendarYear) {
        return calendarData.getAgeOfYear(calendarYear);
    }

    public int getFirstYearOfAge(int age) {
        return calendarData.getFirstYearOfAge(age);
    }

    public void appendAge(int age, StringBuilder stringBuilder) {
        if (age != CalendarSetting.CALENDAR_AGE_NONE)
            stringBuilder.append(CalendarSetting.CALENDAR_AGE_JOIN)
                    .append(calendarData.getAges().get(age - 1).getAgeName());
    }

    // Accessible \\

    public String getCalendarName() {
        return calendarData.getCalendarName();
    }

    public int getDaysPerWeek() {
        return calendarData.getDaysOfWeek().size();
    }

    public int getMonthCount() {
        return calendarData.getMonthNames().size();
    }

    public int getTotalDaysInYear() {
        return calendarData.getTotalDaysInYear();
    }

    public String getDay(int index) {
        return calendarData.getDaysOfWeek().get(index);
    }

    public String getMonthName(int index) {
        return calendarData.getMonthNames().get(index);
    }

    public byte getMonthDays(int index) {
        return calendarData.getMonthDays().getByte(calendarData.getMonthNames().get(index));
    }

    public byte getMonthDays(String monthName) {
        return calendarData.getMonthDays().getByte(monthName);
    }

    public int getDayOfYearZeroIndexed(int month, int dayOfMonth) {
        return calendarData.getDayOfYearZeroIndexed(month, dayOfMonth);
    }
}

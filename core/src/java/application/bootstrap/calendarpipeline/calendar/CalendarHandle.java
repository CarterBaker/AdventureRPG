package application.bootstrap.calendarpipeline.calendar;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CalendarHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded calendar definition. Registered and
     * owned by CalendarManager. Delegates all accessors through CalendarData,
     * including the calendar's starting point, its own day/year shape, the
     * star its world orbits, the orbit of its moon, and its own named
     * seasons. A calendar with no lunar cycle has no moon.
     */

    // Internal
    private CalendarData calendarData;

    // Constructor \\

    public void constructor(CalendarData calendarData) {

        // Internal
        this.calendarData = calendarData;
    }

    // Accessible \\

    public CalendarData getCalendarData() {
        return calendarData;
    }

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

    // Starting Point \\

    public int getStartYear() {
        return calendarData.getStart().getYear();
    }

    public int getStartAge() {
        return calendarData.getStart().getAge();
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

    public int getLunarCycleDays() {
        return calendarData.getTime().getLunarCycleDays();
    }

    public float getMiddayOffset() {
        return calendarData.getTime().getMiddayOffset();
    }

    public int getYearsPerAge() {
        return calendarData.getTime().getYearsPerAge();
    }

    // Star \\

    public float getStarDistance() {
        return calendarData.getStar().getDistance();
    }

    public float getStarLuminosity() {
        return calendarData.getStar().getLuminosity();
    }

    public float getStarEccentricity() {
        return calendarData.getStar().getEccentricity();
    }

    public float getStarPerihelion() {
        return calendarData.getStar().getPerihelion();
    }

    public float getStarEquinox() {
        return calendarData.getStar().getEquinox();
    }

    public float getStarTemperatureScale() {
        return calendarData.getStar().getTemperatureScale();
    }

    public float getStarApparentScale() {
        return calendarData.getStar().getApparentScale();
    }

    // Moon \\

    public boolean hasMoon() {
        return calendarData.getTime().getLunarCycleDays() > 0;
    }

    public float getMoonPhaseOffset() {
        return calendarData.getMoon().getPhaseOffset();
    }

    public float getMoonInclinationRadians() {
        return calendarData.getMoon().getInclinationRadians();
    }

    public float getMoonNodalCycleDays() {
        return calendarData.getMoon().getNodalCycleDays();
    }

    public float getMoonDistanceCycleDays() {
        return calendarData.getMoon().getDistanceCycleDays();
    }

    public float getMoonSizeVariation() {
        return calendarData.getMoon().getSizeVariation();
    }

    // The moon's mean distance from the world's centre, in the world's radii
    public float getMoonDistance() {
        return calendarData.getMoon().getDistance();
    }

    // The moon's radius, in the world's radii
    public float getMoonRadius() {
        return calendarData.getMoon().getRadius();
    }

    // Seasons \\

    public ObjectArrayList<SeasonRangeStruct> getSeasons() {
        return calendarData.getSeasons();
    }

    public String getSeasonNameForDate(int monthIndex, int dayOfMonth) {
        return calendarData.getSeasonNameForDate(monthIndex, dayOfMonth);
    }

    public SeasonKeyframeStruct getSeasonKeyframes() {
        return calendarData.getSeasonKeyframes();
    }

    public float getDayLengthForYearProgress(double yearProgress) {
        return calendarData.getDayLengthForYearProgress(yearProgress);
    }
}
package application.bootstrap.calendarpipeline.clock;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import engine.root.HandlePackage;
import engine.util.mathematics.vectors.Vector3Double;

public class ClockHandle extends HandlePackage {

    /*
     * Runtime handle wrapping ClockData. Owned by ClockManager and passed to
     * all clock branches for reading and writing time state each frame.
     * Delegates all accessors and mutators through ClockData. The current
     * season is resolved live from the active calendar rather than a fixed
     * enum — see CalendarData.getSeasonNameForDate() — so it reflects
     * whatever seasons that calendar defines. Everything here is global and
     * location-independent, the moon's place in its orbit included;
     * per-location visual time of day lives on each grid's own ClockInstance
     * instead.
     */

    // Internal
    private ClockData clockData;

    // Constructor \\

    public void constructor(ClockData clockData) {

        // Internal
        this.clockData = clockData;
    }

    // Accessible \\

    public ClockData getClockData() {
        return clockData;
    }

    public CalendarHandle getCalendarHandle() {
        return clockData.getCalendarHandle();
    }

    public void setCalendarHandle(CalendarHandle calendarHandle) {
        clockData.setCalendarHandle(calendarHandle);
    }

    public long getWorldEpochStart() {
        return clockData.getWorldEpochStart();
    }

    public void setWorldEpochStart(long worldEpochStart) {
        clockData.setWorldEpochStart(worldEpochStart);
    }

    public double getWorldSecondsElapsed() {
        return clockData.getWorldSecondsElapsed();
    }

    public void setWorldSecondsElapsed(double worldSecondsElapsed) {
        clockData.setWorldSecondsElapsed(worldSecondsElapsed);
    }

    public double getGameSecondsElapsed() {
        return clockData.getGameSecondsElapsed();
    }

    public void setGameSecondsElapsed(double gameSecondsElapsed) {
        clockData.setGameSecondsElapsed(gameSecondsElapsed);
    }

    public long getTotalDaysElapsed() {
        return clockData.getTotalDaysElapsed();
    }

    public void setTotalDaysElapsed(long totalDaysElapsed) {
        clockData.setTotalDaysElapsed(totalDaysElapsed);
    }

    public long getTotalDaysWithOffset() {
        return clockData.getTotalDaysWithOffset();
    }

    public void setTotalDaysWithOffset(long totalDaysWithOffset) {
        clockData.setTotalDaysWithOffset(totalDaysWithOffset);
    }

    public double getDayProgress() {
        return clockData.getDayProgress();
    }

    public void setDayProgress(double dayProgress) {
        clockData.setDayProgress(dayProgress);
    }

    public double getRawTimeOfDay() {
        return clockData.getRawTimeOfDay();
    }

    public void setRawTimeOfDay(double rawTimeOfDay) {
        clockData.setRawTimeOfDay(rawTimeOfDay);
    }

    public double getYearProgress() {
        return clockData.getYearProgress();
    }

    public void setYearProgress(double yearProgress) {
        clockData.setYearProgress(yearProgress);
    }

    public double getVisualYearProgress() {
        return clockData.getVisualYearProgress();
    }

    public void setVisualYearProgress(double visualYearProgress) {
        clockData.setVisualYearProgress(visualYearProgress);
    }

    public String getCurrentSeason() {

        CalendarHandle calendarHandle = clockData.getCalendarHandle();

        if (calendarHandle == null)
            return null;

        return calendarHandle.getSeasonNameForDate(clockData.getCurrentMonth(), clockData.getCurrentDayOfMonth());
    }

    public int getCurrentMinute() {
        return clockData.getCurrentMinute();
    }

    public void setCurrentMinute(int currentMinute) {
        clockData.setCurrentMinute(currentMinute);
    }

    public int getCurrentHour() {
        return clockData.getCurrentHour();
    }

    public void setCurrentHour(int currentHour) {
        clockData.setCurrentHour(currentHour);
    }

    public int getCurrentDayOfWeek() {
        return clockData.getCurrentDayOfWeek();
    }

    public void setCurrentDayOfWeek(int currentDayOfWeek) {
        clockData.setCurrentDayOfWeek(currentDayOfWeek);
    }

    public int getCurrentDayOfMonth() {
        return clockData.getCurrentDayOfMonth();
    }

    public void setCurrentDayOfMonth(int currentDayOfMonth) {
        clockData.setCurrentDayOfMonth(currentDayOfMonth);
    }

    public int getCurrentMonth() {
        return clockData.getCurrentMonth();
    }

    public void setCurrentMonth(int currentMonth) {
        clockData.setCurrentMonth(currentMonth);
    }

    public int getCurrentYear() {
        return clockData.getCurrentYear();
    }

    public void setCurrentYear(int currentYear) {
        clockData.setCurrentYear(currentYear);
    }

    public int getCurrentAge() {
        return clockData.getCurrentAge();
    }

    public void setCurrentAge(int currentAge) {
        clockData.setCurrentAge(currentAge);
    }

    public long getCurrentDaySeed() {
        return clockData.getCurrentDaySeed();
    }

    public void setCurrentDaySeed(long currentDaySeed) {
        clockData.setCurrentDaySeed(currentDaySeed);
    }

    public float getRandomNoiseFromDay() {
        return clockData.getRandomNoiseFromDay();
    }

    public void setRandomNoiseFromDay(float randomNoiseFromDay) {
        clockData.setRandomNoiseFromDay(randomNoiseFromDay);
    }

    // The sun's place on the equatorial sphere, x toward the vernal equinox and z the north celestial pole
    public Vector3Double getSolarPlace() {
        return clockData.getSolarPlace();
    }

    // The sun's ecliptic longitude in radians, 0 at the vernal equinox
    public double getSolarLongitude() {
        return clockData.getSolarLongitude();
    }

    public void setSolarLongitude(double solarLongitude) {
        clockData.setSolarLongitude(solarLongitude);
    }

    // The world's distance from its star as a share of its orbit's mean distance
    public double getSolarDistance() {
        return clockData.getSolarDistance();
    }

    public void setSolarDistance(double solarDistance) {
        clockData.setSolarDistance(solarDistance);
    }

    // The moon's place on the equatorial sphere, in the sun's frame
    public Vector3Double getLunarPlace() {
        return clockData.getLunarPlace();
    }

    public double getLunarPhase() {
        return clockData.getLunarPhase();
    }

    public void setLunarPhase(double lunarPhase) {
        clockData.setLunarPhase(lunarPhase);
    }

    public float getLunarIllumination() {
        return clockData.getLunarIllumination();
    }

    public void setLunarIllumination(float lunarIllumination) {
        clockData.setLunarIllumination(lunarIllumination);
    }

    public float getLunarLatitude() {
        return clockData.getLunarLatitude();
    }

    public void setLunarLatitude(float lunarLatitude) {
        clockData.setLunarLatitude(lunarLatitude);
    }

    public float getLunarSizeScale() {
        return clockData.getLunarSizeScale();
    }

    public void setLunarSizeScale(float lunarSizeScale) {
        clockData.setLunarSizeScale(lunarSizeScale);
    }
}
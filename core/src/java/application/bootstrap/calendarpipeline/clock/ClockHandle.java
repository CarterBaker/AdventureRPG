package application.bootstrap.calendarpipeline.clock;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.calendar.SeasonCycleStruct;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import engine.root.HandlePackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class ClockHandle extends HandlePackage {

    /*
     * Runtime handle wrapping ClockData. Owned by ClockManager and passed to
     * all clock branches for reading and writing time state each frame.
     * Delegates all accessors and mutators through ClockData. The current
     * season is resolved live from the seasons of the planet being played on,
     * so it is always one that planet has. Everything here is global and
     * location-independent, the moons' places in their orbits included;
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

    public SeasonCycleStruct getSeasonCycle() {
        return clockData.getSeasonCycle();
    }

    public void setSeasonCycle(SeasonCycleStruct seasonCycleStruct) {
        clockData.setSeasonCycle(seasonCycleStruct);
    }

    public long getEpochStart() {
        return clockData.getEpochStart();
    }

    public void setEpochStart(long epochStart) {
        clockData.setEpochStart(epochStart);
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
        return clockData.getSeasonCycle().getSeasonNameForDate(
                clockData.getCurrentMonth(), clockData.getCurrentDayOfMonth());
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

    public Vector3Double getSolarPlace() {
        return clockData.getSolarPlace();
    }

    public double getSolarLongitude() {
        return clockData.getSolarLongitude();
    }

    public void setSolarLongitude(double solarLongitude) {
        clockData.setSolarLongitude(solarLongitude);
    }

    public double getSolarDistance() {
        return clockData.getSolarDistance();
    }

    public void setSolarDistance(double solarDistance) {
        clockData.setSolarDistance(solarDistance);
    }

    public float getStarTemperatureScale() {
        return clockData.getStarTemperatureScale();
    }

    public float getStarApparentScale() {
        return clockData.getStarApparentScale();
    }

    public float getStarBrightness() {
        return clockData.getStarBrightness();
    }

    public Vector3 getStarColor() {
        return clockData.getStarColor();
    }

    public void setStarlight(
            float starTemperatureScale,
            float starApparentScale,
            float starBrightness,
            Vector3 starColor) {
        clockData.setStarlight(starTemperatureScale, starApparentScale, starBrightness, starColor);
    }

    public PlanetMoonStruct[] getMoons() {
        return clockData.getMoons();
    }

    public void setMoons(PlanetMoonStruct[] planetMoonStructs) {
        clockData.setMoons(planetMoonStructs);
    }

    public Vector3Double getLunarPlace(int moon) {
        return clockData.getLunarPlace(moon);
    }

    public float getLunarIllumination(int moon) {
        return clockData.getLunarIllumination(moon);
    }

    public float getLunarSizeScale(int moon) {
        return clockData.getLunarSizeScale(moon);
    }

    public void setLunarState(int moon, float illumination, float sizeScale) {
        clockData.setLunarState(moon, illumination, sizeScale);
    }
}

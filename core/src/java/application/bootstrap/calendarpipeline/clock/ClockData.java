package application.bootstrap.calendarpipeline.clock;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.calendar.SeasonCycleStruct;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import engine.root.DataPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class ClockData extends DataPackage {

    /*
     * Global clock state for the universe: the epoch, its calendar, the
     * seasons of the planet being played on, every current time value derived
     * from them each frame, and where that planet's moons stand in their
     * orbits. Location-specific time of day lives in each grid's
     * ClockInstance.
     */

    // Epoch
    private long epochStart;

    // Calendar
    private CalendarHandle calendarHandle;
    private SeasonCycleStruct seasonCycleStruct;

    // Time State
    private double worldSecondsElapsed;
    private double gameSecondsElapsed;
    private long totalDaysElapsed;
    private long totalDaysWithOffset;
    private double dayProgress;
    private double rawTimeOfDay;
    private double yearProgress;
    private double visualYearProgress;

    // Current Time
    private int currentMinute;
    private int currentHour;
    private int currentDayOfWeek;
    private int currentDayOfMonth;
    private int currentMonth;
    private int currentYear;
    private int currentAge;

    // Day Seed
    private long currentDaySeed;

    // Noise
    private float randomNoiseFromDay;

    // Solar State
    private final Vector3Double solarPlace;
    private double solarLongitude;
    private double solarDistance;

    // Starlight
    private float starTemperatureScale;
    private float starApparentScale;
    private float starBrightness;
    private Vector3 starColor;

    // Lunar State
    private PlanetMoonStruct[] planetMoonStructs;
    private final Vector3Double[] lunarPlaces;
    private final float[] lunarIlluminations;
    private final float[] lunarSizeScales;

    // Constructor \\

    public ClockData(long epochStart) {

        // Epoch
        this.epochStart = epochStart;

        // Solar State
        this.solarPlace = new Vector3Double();
        this.solarDistance = 1.0;

        // Lunar State
        this.planetMoonStructs = new PlanetMoonStruct[0];
        this.lunarPlaces = new Vector3Double[UniverseSetting.PLANET_MAX_MOONS];
        this.lunarIlluminations = new float[UniverseSetting.PLANET_MAX_MOONS];
        this.lunarSizeScales = new float[UniverseSetting.PLANET_MAX_MOONS];

        for (int i = 0; i < lunarPlaces.length; i++)
            lunarPlaces[i] = new Vector3Double();
    }

    // Accessible \\

    public long getEpochStart() {
        return epochStart;
    }

    public void setEpochStart(long epochStart) {
        this.epochStart = epochStart;
    }

    public CalendarHandle getCalendarHandle() {
        return calendarHandle;
    }

    public void setCalendarHandle(CalendarHandle calendarHandle) {
        this.calendarHandle = calendarHandle;
    }

    public SeasonCycleStruct getSeasonCycle() {
        return seasonCycleStruct;
    }

    public void setSeasonCycle(SeasonCycleStruct seasonCycleStruct) {
        this.seasonCycleStruct = seasonCycleStruct;
    }

    public double getWorldSecondsElapsed() {
        return worldSecondsElapsed;
    }

    public void setWorldSecondsElapsed(double worldSecondsElapsed) {
        this.worldSecondsElapsed = worldSecondsElapsed;
    }

    public double getGameSecondsElapsed() {
        return gameSecondsElapsed;
    }

    public void setGameSecondsElapsed(double gameSecondsElapsed) {
        this.gameSecondsElapsed = gameSecondsElapsed;
    }

    public long getTotalDaysElapsed() {
        return totalDaysElapsed;
    }

    public void setTotalDaysElapsed(long totalDaysElapsed) {
        this.totalDaysElapsed = totalDaysElapsed;
    }

    public long getTotalDaysWithOffset() {
        return totalDaysWithOffset;
    }

    public void setTotalDaysWithOffset(long totalDaysWithOffset) {
        this.totalDaysWithOffset = totalDaysWithOffset;
    }

    public double getDayProgress() {
        return dayProgress;
    }

    public void setDayProgress(double dayProgress) {
        this.dayProgress = dayProgress;
    }

    public double getRawTimeOfDay() {
        return rawTimeOfDay;
    }

    public void setRawTimeOfDay(double rawTimeOfDay) {
        this.rawTimeOfDay = rawTimeOfDay;
    }

    public double getYearProgress() {
        return yearProgress;
    }

    public void setYearProgress(double yearProgress) {
        this.yearProgress = yearProgress;
    }

    public double getVisualYearProgress() {
        return visualYearProgress;
    }

    public void setVisualYearProgress(double visualYearProgress) {
        this.visualYearProgress = visualYearProgress;
    }

    public int getCurrentMinute() {
        return currentMinute;
    }

    public void setCurrentMinute(int currentMinute) {
        this.currentMinute = currentMinute;
    }

    public int getCurrentHour() {
        return currentHour;
    }

    public void setCurrentHour(int currentHour) {
        this.currentHour = currentHour;
    }

    public int getCurrentDayOfWeek() {
        return currentDayOfWeek;
    }

    public void setCurrentDayOfWeek(int currentDayOfWeek) {
        this.currentDayOfWeek = currentDayOfWeek;
    }

    public int getCurrentDayOfMonth() {
        return currentDayOfMonth;
    }

    public void setCurrentDayOfMonth(int currentDayOfMonth) {
        this.currentDayOfMonth = currentDayOfMonth;
    }

    public int getCurrentMonth() {
        return currentMonth;
    }

    public void setCurrentMonth(int currentMonth) {
        this.currentMonth = currentMonth;
    }

    public int getCurrentYear() {
        return currentYear;
    }

    public void setCurrentYear(int currentYear) {
        this.currentYear = currentYear;
    }

    public int getCurrentAge() {
        return currentAge;
    }

    public void setCurrentAge(int currentAge) {
        this.currentAge = currentAge;
    }

    public long getCurrentDaySeed() {
        return currentDaySeed;
    }

    public void setCurrentDaySeed(long currentDaySeed) {
        this.currentDaySeed = currentDaySeed;
    }

    public float getRandomNoiseFromDay() {
        return randomNoiseFromDay;
    }

    public void setRandomNoiseFromDay(float randomNoiseFromDay) {
        this.randomNoiseFromDay = randomNoiseFromDay;
    }

    public Vector3Double getSolarPlace() {
        return solarPlace;
    }

    public double getSolarLongitude() {
        return solarLongitude;
    }

    public void setSolarLongitude(double solarLongitude) {
        this.solarLongitude = solarLongitude;
    }

    public double getSolarDistance() {
        return solarDistance;
    }

    public void setSolarDistance(double solarDistance) {
        this.solarDistance = solarDistance;
    }

    public float getStarTemperatureScale() {
        return starTemperatureScale;
    }

    public float getStarApparentScale() {
        return starApparentScale;
    }

    public float getStarBrightness() {
        return starBrightness;
    }

    public Vector3 getStarColor() {
        return starColor;
    }

    public void setStarlight(
            float starTemperatureScale,
            float starApparentScale,
            float starBrightness,
            Vector3 starColor) {

        this.starTemperatureScale = starTemperatureScale;
        this.starApparentScale = starApparentScale;
        this.starBrightness = starBrightness;
        this.starColor = starColor;
    }

    public PlanetMoonStruct[] getMoons() {
        return planetMoonStructs;
    }

    public void setMoons(PlanetMoonStruct[] planetMoonStructs) {
        this.planetMoonStructs = planetMoonStructs;
    }

    public Vector3Double getLunarPlace(int moon) {
        return lunarPlaces[moon];
    }

    public float getLunarIllumination(int moon) {
        return lunarIlluminations[moon];
    }

    public float getLunarSizeScale(int moon) {
        return lunarSizeScales[moon];
    }

    public void setLunarState(int moon, float illumination, float sizeScale) {

        lunarIlluminations[moon] = illumination;
        lunarSizeScales[moon] = sizeScale;
    }
}

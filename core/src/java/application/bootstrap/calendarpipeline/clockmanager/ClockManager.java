// ClockManager.java
package application.bootstrap.calendarpipeline.clockmanager;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.calendarmanager.CalendarManager;
import application.bootstrap.calendarpipeline.clock.ClockData;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ClockManager extends ManagerPackage {

    /*
     * Drives the in-game clock for the active world. Owns the global
     * ClockHandle and calendar wiring; each grid holds its own
     * ClockInstance, handed out by this manager, so time of day resolves
     * independently per location. A world's clock counts from a moment of
     * real time the world's saves keep, so time passes there while no one
     * plays and every session picks up where the world now stands; a world
     * never saved yet starts the moment it is wired, on its calendar's own
     * start date and time. The sun's and
     * the moon's places on the sky advance with the clock, and every grid's
     * clock turns them onto its own horizon. Loading and switching
     * worlds share one wiring path, and the clock is solved immediately
     * afterward so every value is already correct before the first frame
     * reads it. Any place on the world can ask its visual time of day, so a
     * map can shade the whole world by the same shared clock every grid
     * follows; each grid reads it on its own world, and a world whose time
     * does not tick always answers noon. Moving the clock to another day and minute is one path too:
     * every tracker forgets what it last saw and the clock is solved again at
     * once, so a jump of any size lands on the right date in one step. A
     * clock can also be held at any moment, to the millisecond, by the time
     * elapsed since its epoch — the one number every date and time falls out
     * of — so a recording replays it smoothly. While any window holds the
     * game paused, world time stands still: the clock keeps the moment the
     * pause began, and every system that runs the world reads isPaused() and
     * waits with it. Every life is measured on one count of calendar days,
     * from the first day of the calendar's starting age, with the fraction of
     * the day gone: getCalendarDay() is now on it, getStartCalendarDay() the
     * day the world starts on, and any day of it falls into its month, day
     * of the month, year and age the way the clock's own date does.
     */

    // Internal
    private CalendarManager calendarManager;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;
    private SaveManager saveManager;

    // Branches
    private CurrentTrackerBranch currentTracker;
    private DayTrackerBranch dayTracker;
    private MonthTrackerBranch monthTracker;
    private YearTrackerBranch yearTracker;
    private SolarTrackerBranch solarTracker;
    private LunarTrackerBranch lunarTracker;
    private ClockBufferSystem internalBuffer;

    // Clock
    private CalendarHandle calendarHandle;
    private ClockHandle clockHandle;
    private ClockInstance fallbackLocationTime;

    // Location — main-thread scratch for a globe place's direction
    private Vector3Double locationDirection;

    // Pause
    private IntOpenHashSet pausingWindowIDs;
    private long pausedElapsedMillis;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.currentTracker = create(CurrentTrackerBranch.class);
        this.dayTracker = create(DayTrackerBranch.class);
        this.monthTracker = create(MonthTrackerBranch.class);
        this.yearTracker = create(YearTrackerBranch.class);
        this.solarTracker = create(SolarTrackerBranch.class);
        this.lunarTracker = create(LunarTrackerBranch.class);
        this.internalBuffer = create(ClockBufferSystem.class);

        // Clock
        this.clockHandle = create(ClockHandle.class);
        this.fallbackLocationTime = createClockInstance();
        this.locationDirection = new Vector3Double();

        // Pause
        this.pausingWindowIDs = new IntOpenHashSet();
    }

    @Override
    protected void get() {

        // Internal
        this.calendarManager = get(CalendarManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.saveManager = get(SaveManager.class);
    }

    @Override
    protected void awake() {

        clockHandle.constructor(new ClockData(internal.getTime()));
        internalBuffer.assignData(clockHandle);

        wireData(worldManager.getActiveWorld());
    }

    @Override
    protected void update() {

        if (isPaused())
            clockHandle.setWorldEpochStart(internal.getTime() - pausedElapsedMillis);

        advanceGameClock();
    }

    // Clock \\

    private void wireData(WorldHandle world) {

        this.calendarHandle = calendarManager.getCalendarHandleFromCalendarName(world.getCalendarName());

        long epoch = saveManager.getWorldEpoch(world);

        clockHandle.setWorldEpochStart(epoch != EngineSetting.WORLD_EPOCH_NONE ? epoch : internal.getTime());
        clockHandle.setCalendarHandle(calendarHandle);

        currentTracker.assignData(calendarHandle, clockHandle);
        dayTracker.assignData(calendarHandle, clockHandle, world.getSeed());
        monthTracker.assignData(clockHandle);
        yearTracker.assignData(calendarHandle, clockHandle);
        solarTracker.assignData(calendarHandle, clockHandle, world.getAxialTilt());
        lunarTracker.assignData(calendarHandle, clockHandle, solarTracker.getObliquity());

        advanceGameClock();
    }

    private void advanceGameClock() {

        boolean dayChanged = currentTracker.advanceGlobalTime();

        if (dayChanged)
            if (dayTracker.advanceTime())
                if (monthTracker.advanceTime())
                    yearTracker.advanceTime();

        currentTracker.advanceVisualYear();
        solarTracker.advanceOrbit();
        dayTracker.advanceDayBlend();
        lunarTracker.advanceOrbit();

        updateLocationTimes();
    }

    private void updateLocationTimes() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {

            GridInstance grid = (GridInstance) elements[i];
            WorldHandle locationWorld = grid.getWorldHandle();
            long chunkCoordinate = grid.getActiveCanonicalCoordinate();

            grid.getClockInstance().update(
                    computeVisualTimeOfDay(locationWorld, chunkCoordinate),
                    computeLocalTimeOfDay(locationWorld, chunkCoordinate),
                    WorldWrapUtility.wrappedPlanetaryOffset(locationWorld, chunkCoordinate, locationDirection),
                    WorldWrapUtility.wrappedLatitudeFactor(locationWorld, chunkCoordinate, locationDirection),
                    WorldWrapUtility.wrappedNorthHeading(locationWorld, chunkCoordinate, locationDirection),
                    clockHandle,
                    grid.getTemperatureInstance().getTemperature());
        }
    }

    // Location Time \\

    public double computeVisualTimeOfDay(WorldHandle world, long chunkCoordinate) {

        if (!world.isTickTime())
            return EngineSetting.CLOCK_NOON;

        return currentTracker.computeVisualTimeOfDay(
                computeLocalTimeOfDay(world, chunkCoordinate),
                WorldWrapUtility.wrappedLatitudeFactor(world, chunkCoordinate, locationDirection));
    }

    // The solar time of day at a place, noon on a world whose time does not tick
    public double computeLocalTimeOfDay(WorldHandle world, long chunkCoordinate) {

        if (!world.isTickTime())
            return EngineSetting.CLOCK_NOON;

        return currentTracker.computeLocalTimeOfDay(
                WorldWrapUtility.wrappedPlanetaryOffset(world, chunkCoordinate, locationDirection));
    }

    // Move \\

    // totalDaysWithOffset counts from the first day of year 0 of the calendar's starting age
    public void moveClock(long totalDaysWithOffset, int minuteOfDay) {

        if (totalDaysWithOffset < 0)
            throwException("Cannot move the clock to day " + totalDaysWithOffset
                    + ", before the first day of the calendar's starting age.");

        currentTracker.moveTo(totalDaysWithOffset - dayTracker.getStartDayOffset(), minuteOfDay);

        resetTracking();
        advanceGameClock();
        notePausedTime();
    }

    // Reads the milliseconds given since the epoch right now; landing on an earlier day, or more than a day on,
    // every tracker forgets what it last saw as a move does
    public void holdClock(long elapsedMillis) {

        long previousDay = clockHandle.getTotalDaysElapsed();
        long day = currentTracker.resolveTotalDays(elapsedMillis);

        clockHandle.setWorldEpochStart(internal.getTime() - elapsedMillis);

        if (day < previousDay || day > previousDay + 1)
            resetTracking();

        advanceGameClock();
        notePausedTime();
    }

    private void resetTracking() {
        currentTracker.resetTracking();
        dayTracker.resetTracking();
        monthTracker.resetTracking();
        yearTracker.resetTracking();
    }

    // Pause \\

    // The one way the game pauses and resumes; it stays paused while any window still holds it
    public void setPausedForWindow(int windowID, boolean paused) {

        boolean wasPaused = isPaused();

        if (paused)
            pausingWindowIDs.add(windowID);
        else
            pausingWindowIDs.remove(windowID);

        if (!wasPaused && isPaused())
            this.pausedElapsedMillis = getElapsedMillis();
    }

    // A clock moved or held while paused stands still at its new moment
    private void notePausedTime() {
        if (isPaused())
            this.pausedElapsedMillis = getElapsedMillis();
    }

    public boolean isPaused() {
        return !pausingWindowIDs.isEmpty();
    }

    // World Switch \\

    public void switchWorld(WorldHandle newWorld) {
        wireData(newWorld);
    }

    // Location Clocks \\

    public ClockInstance createClockInstance() {
        return create(ClockInstance.class);
    }

    // Calendar Days \\

    // Now, in calendar days from the first day of the calendar's starting age, the day's fraction gone included
    public double getCalendarDay() {
        return clockHandle.getTotalDaysWithOffset() + clockHandle.getDayProgress();
    }

    // The calendar day the world starts on
    public long getStartCalendarDay() {
        return dayTracker.getStartDayOffset();
    }

    public int getDaysPerYear() {
        return calendarHandle.getTotalDaysInYear();
    }

    // The month a calendar day falls in, the first month 0
    public int getMonthOfDay(long calendarDay) {
        return dayTracker.getMonthFromDayOfYear(resolveDayOfYear(calendarDay));
    }

    public int getDayOfMonthOfDay(long calendarDay) {
        return dayTracker.getDayOfMonthFromDayOfYear(resolveDayOfYear(calendarDay));
    }

    // The season a calendar day falls in
    public String getSeasonOfDay(long calendarDay) {
        return calendarHandle.getSeasonNameForDate(getMonthOfDay(calendarDay), getDayOfMonthOfDay(calendarDay));
    }

    // The world's time in game seconds at a calendar day, counted as the shared clock counts it now
    public double resolveGameSecondsAt(double calendarDay) {
        return clockHandle.getGameSecondsElapsed() + (calendarDay - getCalendarDay())
                * EngineSetting.MILLIS_PER_REAL_DAY / EngineSetting.MILLIS_PER_SECOND;
    }

    // The year of its age a calendar day falls in, counted as the clock counts the current year
    public int getYearOfDay(long calendarDay) {
        return (int) (Math.floorMod(calendarDay, resolveDaysPerAge()) / calendarHandle.getTotalDaysInYear());
    }

    public int getAgeOfDay(long calendarDay) {
        return (int) Math.floorDiv(calendarDay, resolveDaysPerAge()) + calendarHandle.getStartAge();
    }

    private int resolveDayOfYear(long calendarDay) {
        return (int) Math.floorMod(calendarDay, (long) calendarHandle.getTotalDaysInYear()) + 1;
    }

    private long resolveDaysPerAge() {
        return (long) calendarHandle.getYearsPerAge() * calendarHandle.getTotalDaysInYear();
    }

    // Accessible \\

    public ClockHandle getClockHandle() {
        return clockHandle;
    }

    // The seconds the shaders' u_time reads, for whatever times a shader's fade against it
    public float getShaderTime() {
        return internalBuffer.getElapsedTime();
    }

    public long getElapsedMillis() {
        return internal.getTime() - clockHandle.getWorldEpochStart();
    }

    public CalendarHandle getCalendarHandle() {
        return calendarHandle;
    }

    public float getDailyRandom(long stream) {
        return dayTracker.resolveDailyRandom(stream);
    }

    public float getDayLengthForYearProgress(double yearProgress) {
        return calendarHandle.getDayLengthForYearProgress(yearProgress);
    }

    public ClockInstance getPrimaryLocationTime() {

        if (!worldStreamManager.hasGrids())
            return fallbackLocationTime;

        return worldStreamManager.getGrids().get(0).getClockInstance();
    }
}

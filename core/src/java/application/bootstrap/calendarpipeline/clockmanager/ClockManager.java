package application.bootstrap.calendarpipeline.clockmanager;

import application.bootstrap.calendarpipeline.CalendarSetting;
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
    private CurrentTrackerBranch currentTrackerBranch;
    private DayTrackerBranch dayTrackerBranch;
    private MonthTrackerBranch monthTrackerBranch;
    private YearTrackerBranch yearTrackerBranch;
    private SolarTrackerBranch solarTrackerBranch;
    private LunarTrackerBranch lunarTrackerBranch;
    private ClockBufferSystem clockBufferSystem;

    // Clock
    private CalendarHandle calendarHandle;
    private ClockHandle clockHandle;
    private ClockInstance clockInstance;

    // Location
    private Vector3Double locationDirection;

    // Pause
    private IntOpenHashSet pausingWindowIDs;
    private long pausedElapsedMillis;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.currentTrackerBranch = create(CurrentTrackerBranch.class);
        this.dayTrackerBranch = create(DayTrackerBranch.class);
        this.monthTrackerBranch = create(MonthTrackerBranch.class);
        this.yearTrackerBranch = create(YearTrackerBranch.class);
        this.solarTrackerBranch = create(SolarTrackerBranch.class);
        this.lunarTrackerBranch = create(LunarTrackerBranch.class);
        this.clockBufferSystem = create(ClockBufferSystem.class);

        // Clock
        this.clockHandle = create(ClockHandle.class);
        this.clockInstance = createClockInstance();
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
        clockBufferSystem.assignData(clockHandle);

        wireData(worldManager.getActiveWorld());
    }

    @Override
    protected void update() {

        if (isPaused())
            clockHandle.setWorldEpochStart(internal.getTime() - pausedElapsedMillis);

        advanceGameClock();
    }

    // Clock \\

    private void wireData(WorldHandle worldHandle) {

        this.calendarHandle = calendarManager.getCalendarHandleFromCalendarName(worldHandle.getCalendarName());

        long epoch = saveManager.getWorldEpoch(worldHandle);

        clockHandle.setWorldEpochStart(epoch != EngineSetting.WORLD_EPOCH_NONE ? epoch : internal.getTime());
        clockHandle.setCalendarHandle(calendarHandle);

        currentTrackerBranch.assignData(calendarHandle, clockHandle);
        dayTrackerBranch.assignData(calendarHandle, clockHandle, worldHandle.getSeed());
        monthTrackerBranch.assignData(clockHandle);
        yearTrackerBranch.assignData(calendarHandle, clockHandle);
        solarTrackerBranch.assignData(calendarHandle, clockHandle, worldHandle.getAxialTilt());
        lunarTrackerBranch.assignData(calendarHandle, clockHandle, solarTrackerBranch.getObliquity());

        advanceGameClock();
    }

    private void advanceGameClock() {

        boolean dayChanged = currentTrackerBranch.advanceGlobalTime();

        if (dayChanged)
            if (dayTrackerBranch.advanceTime())
                if (monthTrackerBranch.advanceTime())
                    yearTrackerBranch.advanceTime();

        currentTrackerBranch.advanceVisualYear();
        solarTrackerBranch.advanceOrbit();
        dayTrackerBranch.advanceDayBlend();
        lunarTrackerBranch.advanceOrbit();

        updateLocationTimes();
    }

    private void updateLocationTimes() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];
            WorldHandle worldHandle = gridInstance.getWorldHandle();
            long chunkCoordinate = gridInstance.getActiveCanonicalCoordinate();

            gridInstance.getClockInstance().update(
                    computeVisualTimeOfDay(worldHandle, chunkCoordinate),
                    computeLocalTimeOfDay(worldHandle, chunkCoordinate),
                    WorldWrapUtility.wrappedPlanetaryOffset(worldHandle, chunkCoordinate, locationDirection),
                    WorldWrapUtility.wrappedLatitudeFactor(worldHandle, chunkCoordinate, locationDirection),
                    WorldWrapUtility.wrappedNorthHeading(worldHandle, chunkCoordinate, locationDirection),
                    clockHandle,
                    gridInstance.getTemperatureInstance().getTemperature());
        }
    }

    // Location Time \\

    public double computeVisualTimeOfDay(WorldHandle worldHandle, long chunkCoordinate) {

        if (!worldHandle.isTickTime())
            return CalendarSetting.CLOCK_NOON;

        return currentTrackerBranch.computeVisualTimeOfDay(
                computeLocalTimeOfDay(worldHandle, chunkCoordinate),
                WorldWrapUtility.wrappedLatitudeFactor(worldHandle, chunkCoordinate, locationDirection));
    }

    public double computeLocalTimeOfDay(WorldHandle worldHandle, long chunkCoordinate) {

        if (!worldHandle.isTickTime())
            return CalendarSetting.CLOCK_NOON;

        return currentTrackerBranch.computeLocalTimeOfDay(
                WorldWrapUtility.wrappedPlanetaryOffset(worldHandle, chunkCoordinate, locationDirection));
    }

    // Move \\

    public void moveClock(long totalDaysWithOffset, int minuteOfDay) {

        if (totalDaysWithOffset < 0)
            throwException("Cannot move the clock to day " + totalDaysWithOffset
                    + ", before the first day of the calendar's starting age.");

        currentTrackerBranch.moveTo(totalDaysWithOffset - dayTrackerBranch.getStartDayOffset(), minuteOfDay);

        resetTracking();
        advanceGameClock();
        notePausedTime();
    }

    public void holdClock(long elapsedMillis) {

        long previousDay = clockHandle.getTotalDaysElapsed();
        long day = currentTrackerBranch.resolveTotalDays(elapsedMillis);

        clockHandle.setWorldEpochStart(internal.getTime() - elapsedMillis);

        if (day < previousDay || day > previousDay + 1)
            resetTracking();

        advanceGameClock();
        notePausedTime();
    }

    private void resetTracking() {

        currentTrackerBranch.resetTracking();
        dayTrackerBranch.resetTracking();
        monthTrackerBranch.resetTracking();
        yearTrackerBranch.resetTracking();
    }

    // Pause \\

    public void setPausedForWindow(int windowID, boolean paused) {

        boolean wasPaused = isPaused();

        if (paused)
            pausingWindowIDs.add(windowID);
        else
            pausingWindowIDs.remove(windowID);

        if (!wasPaused && isPaused())
            this.pausedElapsedMillis = getElapsedMillis();
    }

    private void notePausedTime() {
        if (isPaused())
            this.pausedElapsedMillis = getElapsedMillis();
    }

    public boolean isPaused() {
        return !pausingWindowIDs.isEmpty();
    }

    // World Switch \\

    public void switchWorld(WorldHandle worldHandle) {
        wireData(worldHandle);
    }

    // Location Clocks \\

    public ClockInstance createClockInstance() {

        ClockInstance clockInstance = create(ClockInstance.class);

        clockInstance.constructor();

        return clockInstance;
    }

    // Calendar Days \\

    public double getCalendarDay() {
        return clockHandle.getTotalDaysWithOffset() + clockHandle.getDayProgress();
    }

    public long getStartCalendarDay() {
        return dayTrackerBranch.getStartDayOffset();
    }

    public int getDaysPerYear() {
        return calendarHandle.getTotalDaysInYear();
    }

    public int getMonthOfDay(long calendarDay) {
        return dayTrackerBranch.getMonthFromDayOfYear(resolveDayOfYear(calendarDay));
    }

    public int getDayOfMonthOfDay(long calendarDay) {
        return dayTrackerBranch.getDayOfMonthFromDayOfYear(resolveDayOfYear(calendarDay));
    }

    public String getSeasonOfDay(long calendarDay) {
        return calendarHandle.getSeasonNameForDate(getMonthOfDay(calendarDay), getDayOfMonthOfDay(calendarDay));
    }

    public double resolveGameSecondsAt(double calendarDay) {
        return clockHandle.getGameSecondsElapsed() + (calendarDay - getCalendarDay())
                * CalendarSetting.MILLIS_PER_REAL_DAY / EngineSetting.MILLIS_PER_SECOND;
    }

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

    public float getShaderTime() {
        return clockBufferSystem.getElapsedTime();
    }

    public long getElapsedMillis() {
        return internal.getTime() - clockHandle.getWorldEpochStart();
    }

    public CalendarHandle getCalendarHandle() {
        return calendarHandle;
    }

    public float getDailyRandom(long stream) {
        return dayTrackerBranch.resolveDailyRandom(stream);
    }

    public float getDayLengthForYearProgress(double yearProgress) {
        return calendarHandle.getDayLengthForYearProgress(yearProgress);
    }

    public ClockInstance getPrimaryLocationTime() {

        if (!worldStreamManager.hasGrids())
            return clockInstance;

        return worldStreamManager.getGrids().get(0).getClockInstance();
    }
}

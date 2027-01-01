package application.bootstrap.calendarpipeline.clockmanager;

import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.calendar.SeasonCycleStruct;
import application.bootstrap.calendarpipeline.calendarmanager.CalendarManager;
import application.bootstrap.calendarpipeline.clock.ClockData;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.universepipeline.planet.PlanetOrbitStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.universe.StarSystemStruct;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.PeriodUtility;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ClockManager extends ManagerPackage {

    /*
     * Drives the one clock every planet of the universe keeps time by. Owns
     * the global ClockHandle and the wiring of the universe's calendar; each
     * grid holds its own ClockInstance, handed out by this manager, so time of
     * day resolves independently per location. The clock counts from a moment
     * of real time the saves keep once for the whole universe, so time passes
     * everywhere while no one plays and every session picks up where it now
     * stands; a universe never saved yet starts the moment it is wired, on its
     * calendar's own start date and time. The date is the same on every
     * planet, but the sky and the seasons are each planet's own: its orbit,
     * its star's light, its moons and its seasons are wired the frame the
     * active world changes, and the clock is solved at once, so every value is
     * already correct before anything reads it. The sun's and the moons'
     * places advance with the clock, and every grid's clock turns them onto
     * its own horizon. Any place on the world can ask its visual time of day,
     * so a map can shade the whole world by the same shared clock every grid
     * follows; each grid reads it on its own world, and a world whose time
     * does not tick always answers noon. A planet turns once in the clock's
     * day; a moon with a ground of its own turns with its month instead, so
     * its days are as long as that. Moving the clock to another day and minute
     * is one path too: every tracker forgets what it last saw and the clock is
     * solved again at once, so a jump of any size lands on the right date in
     * one step. A clock can also be held at any moment, to the millisecond, by
     * the time elapsed since its epoch — the one number every date and time
     * falls out of — so a recording replays it smoothly. While any window
     * holds the game paused, world time stands still: the clock keeps the
     * moment the pause began, and every system that runs the world reads
     * isPaused() and waits with it. Every life is measured on one count of
     * calendar days, from the first day of the calendar's starting age, with
     * the fraction of the day gone: getCalendarDay() is now on it,
     * getStartCalendarDay() the day the world starts on, and any day of it
     * falls into its month, day of the month, year and age the way the clock's
     * own date does.
     */

    // Internal
    private CalendarManager calendarManager;
    private UniverseManager universeManager;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;
    private SaveManager saveManager;
    private SpaceManager spaceManager;

    // Branches
    private CurrentTrackerBranch currentTrackerBranch;
    private DayTrackerBranch dayTrackerBranch;
    private MonthTrackerBranch monthTrackerBranch;
    private YearTrackerBranch yearTrackerBranch;
    private SolarTrackerBranch solarTrackerBranch;
    private LunarTrackerBranch lunarTrackerBranch;
    private ClockBufferSystem clockBufferSystem;

    // Clock
    private WorldHandle wiredWorldHandle;
    private CalendarHandle calendarHandle;
    private ClockHandle clockHandle;
    private ClockInstance clockInstance;

    // Sky
    private Object2ObjectOpenHashMap<WorldHandle, ClockHandle> worldHandle2SkyClockHandle;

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

        // Sky
        this.worldHandle2SkyClockHandle = new Object2ObjectOpenHashMap<>();

        // Location
        this.locationDirection = new Vector3Double();

        // Pause
        this.pausingWindowIDs = new IntOpenHashSet();
    }

    @Override
    protected void get() {

        // Internal
        this.calendarManager = get(CalendarManager.class);
        this.universeManager = get(UniverseManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.saveManager = get(SaveManager.class);
        this.spaceManager = get(SpaceManager.class);
    }

    @Override
    protected void awake() {

        clockHandle.constructor(new ClockData(internal.getTime()));
        clockBufferSystem.assignData(clockHandle);

        wireCalendar();
        wireWorld(worldManager.getActiveWorld());
    }

    @Override
    protected void update() {

        if (worldManager.getActiveWorld() != wiredWorldHandle)
            wireWorld(worldManager.getActiveWorld());

        if (isPaused())
            clockHandle.setEpochStart(internal.getTime() - pausedElapsedMillis);

        advanceGameClock();
    }

    // Clock \\

    private void wireCalendar() {

        long epoch = saveManager.getEpoch();

        this.calendarHandle =
                calendarManager.getCalendarHandleFromCalendarName(universeManager.getCalendarName());

        clockHandle.setEpochStart(epoch != SaveSetting.EPOCH_NONE ? epoch : internal.getTime());
        clockHandle.setCalendarHandle(calendarHandle);
        currentTrackerBranch.assignData(calendarHandle, clockHandle);
        monthTrackerBranch.assignData(clockHandle);
        yearTrackerBranch.assignData(calendarHandle, clockHandle);
    }

    private void wireWorld(WorldHandle worldHandle) {

        this.wiredWorldHandle = worldHandle;

        saveManager.openWorld(worldHandle);
        wireSky(worldHandle, clockHandle);

        dayTrackerBranch.assignData(calendarHandle, clockHandle, worldHandle.getSeed());

        resetTracking();
        advanceGameClock();
    }

    private void advanceGameClock() {

        boolean dayChanged = currentTrackerBranch.advanceGlobalTime();

        if (dayChanged)
            if (dayTrackerBranch.advanceTime())
                if (monthTrackerBranch.advanceTime())
                    yearTrackerBranch.advanceTime();

        currentTrackerBranch.advanceVisualYear();
        advanceSky(wiredWorldHandle, clockHandle);
        dayTrackerBranch.advanceDayBlend();

        updateLocationTimes();
        spaceManager.advance();
    }

    // Sky \\

    private void wireSky(WorldHandle worldHandle, ClockHandle wiredClockHandle) {

        PlanetOrbitStruct planetOrbitStruct = worldHandle.getOrbit();
        StarSystemStruct starSystemStruct =
                universeManager.getStarSystemFromPlanetName(worldHandle.getWorldName());

        wiredClockHandle.setStarlight(
                starSystemStruct.resolveTemperatureScale(planetOrbitStruct.getDistance()),
                starSystemStruct.resolveApparentScale(planetOrbitStruct.getDistance()),
                starSystemStruct.resolveBrightness(planetOrbitStruct.getDistance()),
                starSystemStruct.getLightColor());
        wiredClockHandle.setMoons(worldHandle.getMoons());
        wiredClockHandle.setSeasonCycle(new SeasonCycleStruct(
                worldHandle.getWorldName(), worldHandle.getSeasons(), calendarHandle));
    }

    private void advanceSky(WorldHandle worldHandle, ClockHandle advancedClockHandle) {

        double obliquity = Math.toRadians(worldHandle.getAxialTilt());

        advancedClockHandle.setRawTimeOfDay(resolveTurnOfDay(worldHandle));
        solarTrackerBranch.advanceOrbit(worldHandle.getOrbit(), obliquity, advancedClockHandle);
        lunarTrackerBranch.advanceOrbits(obliquity, advancedClockHandle);
    }

    private double resolveTurnOfDay(WorldHandle worldHandle) {
        return worldHandle.isMoon()
                ? lunarTrackerBranch.resolvePhase(
                worldHandle.getParent().getMoons()[worldHandle.getParentMoonIndex()], getCalendarDay())
                : currentTrackerBranch.resolveRawTimeOfDay();
    }

    public void resolveGlobeSunDirection(WorldHandle worldHandle, Vector3 out) {

        ClockHandle skyClockHandle = resolveSkyClock(worldHandle);

        CelestialUtility.resolveGlobeDirection(
                skyClockHandle.getSolarPlace(),
                CelestialUtility.resolveReferenceSiderealTime(skyClockHandle, worldHandle.getPlanetaryOffset()), out);
    }

    public double resolveDeclination(WorldHandle worldHandle, double calendarDay) {

        PlanetOrbitStruct planetOrbitStruct = worldHandle.getOrbit();
        double yearProgress = PeriodUtility.wrapFraction(calendarDay / getDaysPerYear());
        double longitude = CelestialUtility.resolveSolarLongitude(
                planetOrbitStruct, CelestialUtility.resolveEccentricAnomaly(
                        CelestialUtility.resolveMeanAnomaly(planetOrbitStruct, yearProgress),
                        planetOrbitStruct.getEccentricity()));

        return Math.asin(Math.sin(longitude) * Math.sin(Math.toRadians(worldHandle.getAxialTilt())));
    }

    public ClockHandle resolveSkyClock(WorldHandle worldHandle) {

        if (worldHandle == wiredWorldHandle)
            return clockHandle;

        ClockHandle skyClockHandle = worldHandle2SkyClockHandle.get(worldHandle);

        if (skyClockHandle == null) {
            skyClockHandle = create(ClockHandle.class);
            skyClockHandle.constructor(new ClockData(internal.getTime()));
            wireSky(worldHandle, skyClockHandle);
            worldHandle2SkyClockHandle.put(worldHandle, skyClockHandle);
        }

        skyClockHandle.setTotalDaysWithOffset(clockHandle.getTotalDaysWithOffset());
        skyClockHandle.setDayProgress(clockHandle.getDayProgress());
        skyClockHandle.setVisualYearProgress(clockHandle.getVisualYearProgress());
        advanceSky(worldHandle, skyClockHandle);

        return skyClockHandle;
    }

    // Location Time \\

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
                resolveTurnOfDay(worldHandle),
                WorldWrapUtility.wrappedPlanetaryOffset(worldHandle, chunkCoordinate, locationDirection));
    }

    // Move \\

    public void moveClock(long totalDaysWithOffset, int minuteOfDay) {

        if (totalDaysWithOffset < 0)
            throwException("Cannot move the clock to day " + totalDaysWithOffset
                    + ", before the calendar's first day.");

        currentTrackerBranch.moveTo(totalDaysWithOffset - dayTrackerBranch.getStartDayOffset(), minuteOfDay);

        resetTracking();
        advanceGameClock();
        notePausedTime();
    }

    public void holdClock(long elapsedMillis) {

        long previousDay = clockHandle.getTotalDaysElapsed();
        long day = currentTrackerBranch.resolveTotalDays(elapsedMillis);

        clockHandle.setEpochStart(internal.getTime() - elapsedMillis);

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

    public int getDaysPerYear() {
        return calendarHandle.getTotalDaysInYear();
    }

    public int getMonthOfDay(long calendarDay) {
        return dayTrackerBranch.getMonthFromDayOfYear(resolveDayOfYear(calendarDay));
    }

    public int getDayOfMonthOfDay(long calendarDay) {
        return dayTrackerBranch.getDayOfMonthFromDayOfYear(resolveDayOfYear(calendarDay));
    }

    public String getSeasonOfDay(WorldHandle worldHandle, long calendarDay) {
        return resolveSkyClock(worldHandle).getSeasonCycle().getSeasonNameForDate(
                getMonthOfDay(calendarDay), getDayOfMonthOfDay(calendarDay));
    }

    public int getCalendarYearOfDay(long calendarDay) {
        return (int) Math.floorDiv(calendarDay, (long) calendarHandle.getTotalDaysInYear());
    }

    public int getYearOfDay(long calendarDay) {

        int calendarYear = getCalendarYearOfDay(calendarDay);

        return calendarYear - calendarHandle.getFirstYearOfAge(calendarHandle.getAgeOfYear(calendarYear));
    }

    public int getAgeOfDay(long calendarDay) {
        return calendarHandle.getAgeOfYear(getCalendarYearOfDay(calendarDay));
    }

    private int resolveDayOfYear(long calendarDay) {
        return (int) Math.floorMod(calendarDay, (long) calendarHandle.getTotalDaysInYear()) + 1;
    }

    // Accessible \\

    public ClockHandle getClockHandle() {
        return clockHandle;
    }

    public float getShaderTime() {
        return clockBufferSystem.getElapsedTime();
    }

    public long getElapsedMillis() {
        return internal.getTime() - clockHandle.getEpochStart();
    }

    public CalendarHandle getCalendarHandle() {
        return calendarHandle;
    }

    public float getDailyRandom(long stream) {
        return dayTrackerBranch.resolveDailyRandom(stream);
    }

    public float getDayLengthForYearProgress(double yearProgress) {
        return clockHandle.getSeasonCycle().getDayLengthForYearProgress(yearProgress);
    }
}

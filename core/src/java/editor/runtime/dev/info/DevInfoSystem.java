package editor.runtime.dev.info;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.progression.LifeHandle;
import application.bootstrap.weatherpipeline.util.SkyColorUtility;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.dev.time.DevTimeUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DevInfoSystem extends SystemPackage {

    /*
     * Reads out where this Preview window's player stands and what the world
     * is doing around it, for testing: its world, chunk, place in the chunk
     * and whole position, the biome, latitude and north heading there, the
     * clock, local solar time and day length, its altitude, the air above it
     * and how far the horizon dips, where the sun and moon stand on its sky,
     * how far the sun is and how much the air flattens it, the weather,
     * temperature and wind, and the life of the resident its player faces:
     * its name, age, the days it was born and dies on, where it stands in
     * the line of its spot or home, the place it holds in its household and
     * how many things its household keeps and lacks.
     * The Properties tab lists it while the Preview was
     * worked in last.
     * Its revision moves a few times a second, so the rows refresh in place
     * without rebuilding the panel every frame.
     */

    // Internal
    private PlayerManager playerManager;
    private NpcManager npcManager;
    private ActivityManager activityManager;
    private ClockManager clockManager;
    private BiomeManager biomeManager;
    private WorldSystem worldSystem;

    // Refresh
    private float refreshElapsed;
    private int revision;

    // Base \\

    @Override
    protected void get() {
        this.playerManager = get(PlayerManager.class);
        this.npcManager = get(NpcManager.class);
        this.activityManager = get(ActivityManager.class);
        this.clockManager = get(ClockManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.worldSystem = get(WorldSystem.class);
    }

    @Override
    protected void update() {

        refreshElapsed += internal.getDeltaTime();

        if (refreshElapsed < EditorSetting.DEV_INFO_REFRESH_SECONDS)
            return;

        refreshElapsed = 0f;
        revision++;
    }

    // Rows \\

    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        GridInstance grid = worldSystem.getGridInstance();
        WorldPositionStruct position = playerManager.getPlayerPositionForWindow(context.getWindow().getWindowID());

        if (grid == null || position == null) {
            rows.add(CharacterViewRowStruct.header(EditorSetting.DEV_INFO_HEADER_POSITION));
            rows.add(text(EditorSetting.DEV_INFO_ROW_WORLD, EditorSetting.DEV_INFO_NO_PLAYER));
            return;
        }

        addPositionRows(grid, position, rows);
        addPlaceRows(grid, rows);
        addTimeRows(grid.getClockInstance(), rows);
        addSkyRows(grid, position, rows);
        addWeatherRows(grid, rows);
        addResidentRows(rows);
    }

    private void addPositionRows(
            GridInstance grid,
            WorldPositionStruct position,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        long chunkCoordinate = position.getChunkCoordinate();
        long canonicalCoordinate = grid.getActiveCanonicalCoordinate();
        int chunkX = Coordinate2Long.unpackX(chunkCoordinate);
        int chunkZ = Coordinate2Long.unpackY(chunkCoordinate);
        Vector3 local = position.getPosition();

        rows.add(CharacterViewRowStruct.header(EditorSetting.DEV_INFO_HEADER_POSITION));
        rows.add(text(EditorSetting.DEV_INFO_ROW_WORLD, grid.getWorldHandle().getWorldName()));
        rows.add(text(EditorSetting.DEV_INFO_ROW_CHUNK, String.format(
                EditorSetting.DEV_INFO_FORMAT_PAIR, chunkX, chunkZ)));
        rows.add(text(EditorSetting.DEV_INFO_ROW_CANONICAL_CHUNK, String.format(
                EditorSetting.DEV_INFO_FORMAT_PAIR,
                Coordinate2Long.unpackX(canonicalCoordinate),
                Coordinate2Long.unpackY(canonicalCoordinate))));
        rows.add(text(EditorSetting.DEV_INFO_ROW_IN_CHUNK, String.format(
                EditorSetting.DEV_INFO_FORMAT_TRIPLE, local.x, local.y, local.z)));
        rows.add(text(EditorSetting.DEV_INFO_ROW_POSITION, String.format(
                EditorSetting.DEV_INFO_FORMAT_TRIPLE,
                (double) chunkX * EngineSetting.CHUNK_SIZE + local.x,
                local.y,
                (double) chunkZ * EngineSetting.CHUNK_SIZE + local.z)));
    }

    private void addPlaceRows(GridInstance grid, ObjectArrayList<CharacterViewRowStruct> rows) {

        ClockInstance clockInstance = grid.getClockInstance();

        rows.add(CharacterViewRowStruct.header(EditorSetting.DEV_INFO_HEADER_PLACE));
        rows.add(text(EditorSetting.DEV_INFO_ROW_BIOME, biomeManager.getBiome(
                grid.getWorldHandle(),
                grid.getActiveCanonicalCoordinate()).getDisplayName()));
        rows.add(text(EditorSetting.DEV_INFO_ROW_LATITUDE, formatDegrees(
                CelestialUtility.resolveObserverLatitude(clockInstance.getLatitudeFactor()))));
        rows.add(text(EditorSetting.DEV_INFO_ROW_NORTH_HEADING, formatDegrees(clockInstance.getNorthHeading())));
    }

    private void addTimeRows(ClockInstance clockInstance, ObjectArrayList<CharacterViewRowStruct> rows) {

        ClockHandle clockHandle = clockManager.getClockHandle();
        CalendarHandle calendarHandle = clockHandle.getCalendarHandle();
        double dayLength = CelestialUtility.resolveDayLength(
                CelestialUtility.resolveObserverLatitude(clockInstance.getLatitudeFactor()),
                CelestialUtility.resolveDeclination(clockHandle.getSolarPlace()));

        rows.add(CharacterViewRowStruct.header(EditorSetting.DEV_INFO_HEADER_TIME));
        rows.add(text(EditorSetting.DEV_INFO_ROW_CLOCK, DevTimeUtility.describeClock(clockHandle, calendarHandle)));
        rows.add(text(EditorSetting.DEV_INFO_ROW_LOCAL_TIME, formatMinuteOfDay(
                DevTimeUtility.resolveMinuteOfDayAtRawTime(clockInstance.getLocalTimeOfDay(), calendarHandle),
                calendarHandle)));
        rows.add(text(EditorSetting.DEV_INFO_ROW_DAY_LENGTH, String.format(
                EditorSetting.DEV_INFO_FORMAT_HOURS,
                dayLength * calendarHandle.getHoursPerDay())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_YEAR, formatPercent(clockHandle.getVisualYearProgress())));
    }

    private void addSkyRows(
            GridInstance grid,
            WorldPositionStruct position,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        ClockInstance clockInstance = grid.getClockInstance();
        ClockHandle clockHandle = clockManager.getClockHandle();
        WorldHandle world = grid.getWorldHandle();
        float altitude = position.getPosition().y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;

        rows.add(CharacterViewRowStruct.header(EditorSetting.DEV_INFO_HEADER_SKY));
        rows.add(text(EditorSetting.DEV_INFO_ROW_ALTITUDE, String.format(
                EditorSetting.DEV_INFO_FORMAT_DECIMAL,
                altitude)));
        rows.add(text(EditorSetting.DEV_INFO_ROW_AIR_ABOVE, formatPercent(
                SkyColorUtility.resolveAirAbove(altitude, world.getAtmosphereScaleHeight()))));
        rows.add(text(EditorSetting.DEV_INFO_ROW_HORIZON_DIP, formatDegrees(Math.asin(
                SkyColorUtility.resolveHorizonDip(altitude, GlobeUtility.resolvePlanetRadiusBlocks(world))))));
        rows.add(text(EditorSetting.DEV_INFO_ROW_SUN_ELEVATION, formatElevation(clockInstance.getSunDirection())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_SUN_DECLINATION, formatDegrees(
                CelestialUtility.resolveDeclination(clockHandle.getSolarPlace()))));
        rows.add(text(EditorSetting.DEV_INFO_ROW_SUN_FLATTENING, formatPercent(1.0 - clockInstance.getSunSquash())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_SUN_DISTANCE, String.format(
                EditorSetting.DEV_INFO_FORMAT_SHARE,
                clockHandle.getSolarDistance())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_MOON_ELEVATION, formatElevation(clockInstance.getMoonDirection())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_MOON_LIT, formatPercent(clockHandle.getLunarIllumination())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_MOON_SIZE, String.format(
                EditorSetting.DEV_INFO_FORMAT_SHARE,
                clockHandle.getLunarSizeScale())));
    }

    private void addWeatherRows(GridInstance grid, ObjectArrayList<CharacterViewRowStruct> rows) {

        WeatherInstance weather = grid.getWeatherInstance();

        rows.add(CharacterViewRowStruct.header(EditorSetting.DEV_INFO_HEADER_WEATHER));
        rows.add(text(EditorSetting.DEV_INFO_ROW_WEATHER, weather.getWeatherHandle() == null
                ? EditorSetting.DEV_INFO_NONE
                : weather.getWeatherHandle().getWeatherName()));
        rows.add(text(EditorSetting.DEV_INFO_ROW_TEMPERATURE, String.format(
                EditorSetting.DEV_INFO_FORMAT_TEMPERATURE,
                grid.getTemperatureInstance().getTemperature())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_WIND, String.format(
                EditorSetting.DEV_INFO_FORMAT_DECIMAL,
                grid.getWindInstance().getLocalWindSpeed())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_HUMIDITY, formatPercent(weather.getBlendedHumidity())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_CLOUDS, formatPercent(weather.getBlendedCloudCoverage())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_PRECIPITATION, formatPercent(
                weather.getBlendedPrecipitationIntensity())));
    }

    private void addResidentRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        EntityInstance faced = playerManager.findFacedEntityForWindow(
                context.getWindow().getWindowID(), EditorSetting.DEV_INFO_FACED_REACH_BLOCKS);

        rows.add(CharacterViewRowStruct.header(EditorSetting.DEV_INFO_HEADER_RESIDENT));

        if (faced == null || !faced.getLifeHandle().isKnown()) {
            rows.add(text(EditorSetting.DEV_INFO_ROW_RESIDENT, EditorSetting.DEV_INFO_NONE));
            return;
        }

        LifeHandle lifeHandle = faced.getLifeHandle();

        rows.add(text(EditorSetting.DEV_INFO_ROW_NAME, faced.getDispositionHandle().getName()));
        rows.add(text(EditorSetting.DEV_INFO_ROW_AGE, String.format(
                EditorSetting.DEV_INFO_FORMAT_YEARS,
                lifeHandle.resolveAgeYears(clockManager.getCalendarDay(), clockManager.getDaysPerYear()))));
        rows.add(text(EditorSetting.DEV_INFO_ROW_BORN, formatCalendarDay(lifeHandle.getBirthDay())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_DIES, formatCalendarDay(lifeHandle.getDeathDay())));
        rows.add(text(EditorSetting.DEV_INFO_ROW_LINE, String.format(
                EditorSetting.DEV_INFO_FORMAT_LINE,
                lifeHandle.getGeneration(),
                resolveLineName(lifeHandle))));

        int resident = npcManager.findResident(faced);

        if (resident == EntitySetting.NPC_TABLE_SLOT_NONE)
            return;

        NpcTableStruct residents = npcManager.getResidents();
        ActivityHandle activity = activityManager.getActivityHandleFromActivityID(residents.getActivityID(resident));

        rows.add(text(EditorSetting.DEV_INFO_ROW_HOUSEHOLD,
                EditorSetting.DEV_INFO_HOUSEHOLD_ROLES[residents.getRole(resident).ordinal()]));
        rows.add(text(EditorSetting.DEV_INFO_ROW_ACTIVITY,
                activity != null ? activity.getActivityName() : EditorSetting.DEV_INFO_NONE));
        rows.add(text(EditorSetting.DEV_INFO_ROW_POSSESSIONS, String.format(
                EditorSetting.DEV_INFO_FORMAT_POSSESSIONS,
                npcManager.countPossessions(resident),
                npcManager.countLacking(resident))));
    }

    // How the resident came to live where it does
    private String resolveLineName(LifeHandle lifeHandle) {
        return lifeHandle.isBornToSpot() ? EditorSetting.DEV_INFO_LINE_CHILD : EditorSetting.DEV_INFO_LINE_NEWCOMER;
    }

    // Format \\

    private String formatCalendarDay(double calendarDay) {

        long day = (long) Math.floor(calendarDay);

        return DevTimeUtility.describeDate(
                clockManager.getDayOfMonthOfDay(day),
                clockManager.getMonthOfDay(day),
                clockManager.getYearOfDay(day),
                clockManager.getAgeOfDay(day),
                clockManager.getCalendarHandle());
    }

    private CharacterViewRowStruct text(String label, String value) {
        return CharacterViewRowStruct.text(label, label, value);
    }

    private String formatDegrees(double radians) {
        return String.format(EditorSetting.DEV_INFO_FORMAT_DEGREES, Math.toDegrees(radians));
    }

    private String formatElevation(Vector3 direction) {
        return formatDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, direction.y))));
    }

    private String formatPercent(double share) {
        return String.format(EditorSetting.DEV_INFO_FORMAT_PERCENT, share * 100.0);
    }

    private String formatMinuteOfDay(int minuteOfDay, CalendarHandle calendarHandle) {
        return String.format(
                EditorSetting.DEV_INFO_FORMAT_CLOCK,
                minuteOfDay / calendarHandle.getMinutesPerHour(),
                minuteOfDay % calendarHandle.getMinutesPerHour());
    }

    // Accessible \\

    public int getRevision() {
        return revision;
    }
}

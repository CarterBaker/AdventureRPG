package editor.bootstrap.infopipeline.infomanager;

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
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.commandpipeline.util.DevTimeUtility;
import editor.bootstrap.infopipeline.InfoSetting;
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

    // Internal \\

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

        if (refreshElapsed < InfoSetting.DEV_INFO_REFRESH_SECONDS)
            return;

        refreshElapsed = 0f;
        revision++;
    }

    // Rows \\

    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        GridInstance gridInstance = worldSystem.getGridInstance();
        WorldPositionStruct worldPositionStruct =
                playerManager.getPlayerPositionForWindow(context.getWindow().getWindowID());

        if (gridInstance == null || worldPositionStruct == null) {
            rows.add(CharacterViewRowStruct.header(InfoSetting.DEV_INFO_HEADER_POSITION));
            rows.add(text(InfoSetting.DEV_INFO_ROW_WORLD, InfoSetting.DEV_INFO_NO_PLAYER));
            return;
        }

        addPositionRows(gridInstance, worldPositionStruct, rows);
        addPlaceRows(gridInstance, rows);
        addTimeRows(gridInstance.getClockInstance(), rows);
        addSkyRows(gridInstance, worldPositionStruct, rows);
        addWeatherRows(gridInstance, rows);
        addResidentRows(rows);
    }

    private void addPositionRows(
            GridInstance gridInstance,
            WorldPositionStruct worldPositionStruct,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        long canonicalCoordinate = gridInstance.getActiveCanonicalCoordinate();
        int chunkX = Coordinate2Long.unpackX(chunkCoordinate);
        int chunkZ = Coordinate2Long.unpackY(chunkCoordinate);
        Vector3 local = worldPositionStruct.getPosition();

        rows.add(CharacterViewRowStruct.header(InfoSetting.DEV_INFO_HEADER_POSITION));
        rows.add(text(InfoSetting.DEV_INFO_ROW_WORLD, gridInstance.getWorldHandle().getWorldName()));
        rows.add(text(InfoSetting.DEV_INFO_ROW_CHUNK, String.format(
                InfoSetting.DEV_INFO_FORMAT_PAIR, chunkX, chunkZ)));
        rows.add(text(InfoSetting.DEV_INFO_ROW_CANONICAL_CHUNK, String.format(
                InfoSetting.DEV_INFO_FORMAT_PAIR,
                Coordinate2Long.unpackX(canonicalCoordinate),
                Coordinate2Long.unpackY(canonicalCoordinate))));
        rows.add(text(InfoSetting.DEV_INFO_ROW_IN_CHUNK, String.format(
                InfoSetting.DEV_INFO_FORMAT_TRIPLE, local.x, local.y, local.z)));
        rows.add(text(InfoSetting.DEV_INFO_ROW_POSITION, String.format(
                InfoSetting.DEV_INFO_FORMAT_TRIPLE,
                (double) chunkX * EngineSetting.CHUNK_SIZE + local.x,
                local.y,
                (double) chunkZ * EngineSetting.CHUNK_SIZE + local.z)));
    }

    private void addPlaceRows(GridInstance gridInstance, ObjectArrayList<CharacterViewRowStruct> rows) {

        ClockInstance clockInstance = gridInstance.getClockInstance();

        rows.add(CharacterViewRowStruct.header(InfoSetting.DEV_INFO_HEADER_PLACE));
        rows.add(text(InfoSetting.DEV_INFO_ROW_BIOME, biomeManager.getBiome(
                gridInstance.getWorldHandle(),
                gridInstance.getActiveCanonicalCoordinate()).getDisplayName()));
        rows.add(text(InfoSetting.DEV_INFO_ROW_LATITUDE, formatDegrees(
                CelestialUtility.resolveObserverLatitude(clockInstance.getLatitudeFactor()))));
        rows.add(text(InfoSetting.DEV_INFO_ROW_NORTH_HEADING, formatDegrees(clockInstance.getNorthHeading())));
    }

    private void addTimeRows(ClockInstance clockInstance, ObjectArrayList<CharacterViewRowStruct> rows) {

        ClockHandle clockHandle = clockManager.getClockHandle();
        CalendarHandle calendarHandle = clockHandle.getCalendarHandle();
        double dayLength = CelestialUtility.resolveDayLength(
                CelestialUtility.resolveObserverLatitude(clockInstance.getLatitudeFactor()),
                CelestialUtility.resolveDeclination(clockHandle.getSolarPlace()));

        rows.add(CharacterViewRowStruct.header(InfoSetting.DEV_INFO_HEADER_TIME));
        rows.add(text(InfoSetting.DEV_INFO_ROW_CLOCK, DevTimeUtility.describeClock(clockHandle, calendarHandle)));
        rows.add(text(InfoSetting.DEV_INFO_ROW_LOCAL_TIME, formatMinuteOfDay(
                DevTimeUtility.resolveMinuteOfDayAtRawTime(clockInstance.getLocalTimeOfDay(), calendarHandle),
                calendarHandle)));
        rows.add(text(InfoSetting.DEV_INFO_ROW_DAY_LENGTH, String.format(
                InfoSetting.DEV_INFO_FORMAT_HOURS,
                dayLength * calendarHandle.getHoursPerDay())));
        rows.add(text(InfoSetting.DEV_INFO_ROW_YEAR, formatPercent(clockHandle.getVisualYearProgress())));
    }

    private void addSkyRows(
            GridInstance gridInstance,
            WorldPositionStruct worldPositionStruct,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        ClockInstance clockInstance = gridInstance.getClockInstance();
        ClockHandle clockHandle = clockManager.getClockHandle();
        WorldHandle worldHandle = gridInstance.getWorldHandle();
        float altitude = worldPositionStruct.getPosition().y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;

        rows.add(CharacterViewRowStruct.header(InfoSetting.DEV_INFO_HEADER_SKY));
        rows.add(text(InfoSetting.DEV_INFO_ROW_ALTITUDE, String.format(
                InfoSetting.DEV_INFO_FORMAT_DECIMAL,
                altitude)));
        rows.add(text(InfoSetting.DEV_INFO_ROW_AIR_ABOVE, formatPercent(
                SkyColorUtility.resolveAirAbove(altitude, worldHandle.getAtmosphere()))));
        rows.add(text(InfoSetting.DEV_INFO_ROW_HORIZON_DIP, formatDegrees(Math.asin(
                SkyColorUtility.resolveHorizonDip(altitude, GlobeUtility.resolvePlanetRadiusBlocks(worldHandle))))));
        rows.add(text(InfoSetting.DEV_INFO_ROW_SUN_ELEVATION, formatElevation(clockInstance.getSunDirection())));
        rows.add(text(InfoSetting.DEV_INFO_ROW_SUN_DECLINATION, formatDegrees(
                CelestialUtility.resolveDeclination(clockHandle.getSolarPlace()))));
        rows.add(text(InfoSetting.DEV_INFO_ROW_SUN_FLATTENING, formatPercent(1.0 - clockInstance.getSunSquash())));
        rows.add(text(InfoSetting.DEV_INFO_ROW_SUN_DISTANCE, String.format(
                InfoSetting.DEV_INFO_FORMAT_SHARE,
                clockHandle.getSolarDistance())));

        for (int i = 0; i < clockHandle.getMoons().length; i++)
            addMoonRows(clockHandle, clockInstance, i, rows);
    }

    private void addMoonRows(
            ClockHandle clockHandle,
            ClockInstance clockInstance,
            int moon,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        String moonName = clockHandle.getMoons()[moon].getMoonName();

        rows.add(text(moonName + InfoSetting.DEV_INFO_ROW_MOON_ELEVATION,
                formatElevation(clockInstance.getMoonDirection(moon))));
        rows.add(text(moonName + InfoSetting.DEV_INFO_ROW_MOON_LIT,
                formatPercent(clockHandle.getLunarIllumination(moon))));
        rows.add(text(moonName + InfoSetting.DEV_INFO_ROW_MOON_SIZE, String.format(
                InfoSetting.DEV_INFO_FORMAT_SHARE,
                clockHandle.getMoons()[moon].getApparentScale() * clockHandle.getLunarSizeScale(moon))));
    }

    private void addWeatherRows(GridInstance gridInstance, ObjectArrayList<CharacterViewRowStruct> rows) {

        WeatherInstance weatherInstance = gridInstance.getWeatherInstance();

        rows.add(CharacterViewRowStruct.header(InfoSetting.DEV_INFO_HEADER_WEATHER));
        rows.add(text(InfoSetting.DEV_INFO_ROW_WEATHER, weatherInstance.getWeatherHandle() == null
                ? InfoSetting.DEV_INFO_NONE
                : weatherInstance.getWeatherHandle().getWeatherName()));
        rows.add(text(InfoSetting.DEV_INFO_ROW_TEMPERATURE, String.format(
                InfoSetting.DEV_INFO_FORMAT_TEMPERATURE,
                gridInstance.getTemperatureInstance().getTemperature())));
        rows.add(text(InfoSetting.DEV_INFO_ROW_WIND, String.format(
                InfoSetting.DEV_INFO_FORMAT_DECIMAL,
                gridInstance.getWindInstance().getLocalWindSpeed())));
        rows.add(text(InfoSetting.DEV_INFO_ROW_HUMIDITY, formatPercent(weatherInstance.getBlendedHumidity())));
        rows.add(text(InfoSetting.DEV_INFO_ROW_CLOUDS, formatPercent(weatherInstance.getBlendedCloudCoverage())));
        rows.add(text(InfoSetting.DEV_INFO_ROW_PRECIPITATION, formatPercent(
                weatherInstance.getBlendedPrecipitationIntensity())));
    }

    private void addResidentRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        EntityInstance entityInstance = playerManager.findFacedEntityForWindow(
                context.getWindow().getWindowID(), InfoSetting.DEV_INFO_FACED_REACH_BLOCKS);

        rows.add(CharacterViewRowStruct.header(InfoSetting.DEV_INFO_HEADER_RESIDENT));

        if (entityInstance == null || !entityInstance.getLifeHandle().isKnown()) {
            rows.add(text(InfoSetting.DEV_INFO_ROW_RESIDENT, InfoSetting.DEV_INFO_NONE));
            return;
        }

        LifeHandle lifeHandle = entityInstance.getLifeHandle();

        rows.add(text(InfoSetting.DEV_INFO_ROW_NAME, entityInstance.getDispositionHandle().getName()));
        rows.add(text(InfoSetting.DEV_INFO_ROW_AGE, String.format(
                InfoSetting.DEV_INFO_FORMAT_YEARS,
                lifeHandle.resolveAgeYears(clockManager.getCalendarDay(), clockManager.getDaysPerYear()))));
        rows.add(text(InfoSetting.DEV_INFO_ROW_BORN, formatCalendarDay(lifeHandle.getBirthDay())));
        rows.add(text(InfoSetting.DEV_INFO_ROW_DIES, formatCalendarDay(lifeHandle.getDeathDay())));
        rows.add(text(InfoSetting.DEV_INFO_ROW_LINE, String.format(
                InfoSetting.DEV_INFO_FORMAT_LINE,
                lifeHandle.getGeneration(),
                resolveLineName(lifeHandle))));

        int resident = npcManager.findResident(entityInstance);

        if (resident == EntitySetting.NPC_TABLE_SLOT_NONE)
            return;

        NpcTableStruct npcTableStruct = npcManager.getResidents();
        ActivityHandle activityHandle =
                activityManager.getActivityHandleFromActivityID(npcTableStruct.getActivityID(resident));

        rows.add(text(InfoSetting.DEV_INFO_ROW_HOUSEHOLD,
                InfoSetting.DEV_INFO_HOUSEHOLD_ROLES[npcTableStruct.getRole(resident).ordinal()]));
        rows.add(text(InfoSetting.DEV_INFO_ROW_ACTIVITY,
                activityHandle != null ? activityHandle.getActivityName() : InfoSetting.DEV_INFO_NONE));
        rows.add(text(InfoSetting.DEV_INFO_ROW_POSSESSIONS, String.format(
                InfoSetting.DEV_INFO_FORMAT_POSSESSIONS,
                npcManager.countPossessions(resident),
                npcManager.countLacking(resident))));
    }

    private String resolveLineName(LifeHandle lifeHandle) {
        return lifeHandle.isBornToSpot() ? InfoSetting.DEV_INFO_LINE_CHILD : InfoSetting.DEV_INFO_LINE_NEWCOMER;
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
        return String.format(InfoSetting.DEV_INFO_FORMAT_DEGREES, Math.toDegrees(radians));
    }

    private String formatElevation(Vector3 direction) {
        return formatDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, direction.y))));
    }

    private String formatPercent(double share) {
        return String.format(InfoSetting.DEV_INFO_FORMAT_PERCENT, share * EngineSetting.PERCENT_MAX);
    }

    private String formatMinuteOfDay(int minuteOfDay, CalendarHandle calendarHandle) {
        return String.format(
                InfoSetting.DEV_INFO_FORMAT_CLOCK,
                minuteOfDay / calendarHandle.getMinutesPerHour(),
                minuteOfDay % calendarHandle.getMinutesPerHour());
    }

    // Accessible \\

    public int getRevision() {
        return revision;
    }
}

package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.weatherpipeline.climate.StormFieldStruct;
import application.bootstrap.weatherpipeline.climatemanager.ClimateManager;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructWeatheringBranch extends BranchPackage {

    /*
     * What the weather has done to a settlement's buildings, for
     * ConstructManager, derived and never saved. The weather that stood over
     * a lot for every hour of the last STORM_MEND_MAX_DAYS is worked out from
     * the weather's own history (WeatherPatternManager.sampleWeatherAt), so
     * the storm a player saw is the one that did the damage; the planet's
     * storms of each of those hours are laid out once and kept for every lot
     * until the hour falls out of that window. In an hour whose
     * weather gusts, each block open to the sky is struck at
     * STORM_STRIKE_CHANCE by a gust of a drawn share of the weather's gust
     * momentum, the same work a blow or a cannonball does, and breaks when
     * that work reaches its durability, falling as rubble at its foot; the
     * settlement mends it from the rubble a drawn while later. Every draw is
     * by the lot, the block and the hour, so a building stands alike every
     * visit and a world left alone is found as the weather left it.
     * ConstructStormWatchBranch lays each hour's changes into the world that
     * is already standing.
     */

    // Internal
    private ClockManager clockManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ClimateManager climateManager;
    private WeatherPatternManager weatherPatternManager;

    // Storms
    private Long2ObjectOpenHashMap<DoubleArrayList> site2Hours;
    private Long2ObjectOpenHashMap<FloatArrayList> site2Works;
    private ObjectArrayList<StormFieldStruct> stormFieldStructs;
    private long stormHour;

    // Internal \\

    @Override
    protected void create() {

        // Storms
        this.site2Hours = new Long2ObjectOpenHashMap<>();
        this.site2Works = new Long2ObjectOpenHashMap<>();
        this.stormFieldStructs = new ObjectArrayList<>();
        this.stormHour = Long.MIN_VALUE;
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.climateManager = get(ClimateManager.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
    }

    @Override
    protected void awake() {
        itemDefinitionManager.prepareBlockPieces();
    }

    // Broken \\

    boolean isBroken(
            WorldHandle worldHandle,
            long siteX,
            long siteZ,
            int block,
            int durability,
            double day) {

        long siteKey = toSiteKey(siteX, siteZ);
        long cellKey = BiomeFieldUtility.hashCell(siteKey ^ WorldSetting.STORM_CELL_SALT, block, durability);
        double mendedDay = Double.NEGATIVE_INFINITY;

        synchronized (site2Hours) {

            DoubleArrayList hours = resolveHours(worldHandle, siteX, siteZ, siteKey);
            FloatArrayList works = site2Works.get(siteKey);

            for (int i = 0; i < hours.size(); i++) {

                double hourDay = hours.getDouble(i);

                if (hourDay > day)
                    break;

                if (hourDay < mendedDay)
                    continue;

                long hourKey = (long) Math.floor(hourDay * clockManager.getCalendarHandle().getHoursPerDay());

                if (BiomeFieldUtility.hash01(cellKey ^ hourKey ^ WorldSetting.STORM_STRIKE_SALT)
                        >= WorldSetting.STORM_STRIKE_CHANCE)
                    continue;

                float work = works.getFloat(i)
                        * BiomeFieldUtility.hash01(cellKey ^ hourKey ^ WorldSetting.STORM_GUST_SALT);

                if (work < durability)
                    continue;

                mendedDay = hourDay + WorldSetting.STORM_MEND_MIN_DAYS
                        + BiomeFieldUtility.hash01(cellKey ^ hourKey ^ WorldSetting.STORM_MEND_SALT)
                                * (WorldSetting.STORM_MEND_MAX_DAYS - WorldSetting.STORM_MEND_MIN_DAYS);
            }
        }

        return day < mendedDay;
    }

    // Storms \\

    private DoubleArrayList resolveHours(WorldHandle worldHandle, long siteX, long siteZ, long siteKey) {

        int hoursPerDay = clockManager.getCalendarHandle().getHoursPerDay();
        long hour = (long) Math.floor(clockManager.getCalendarDay() * hoursPerDay);

        if (hour != stormHour) {
            site2Hours.clear();
            site2Works.clear();
            this.stormHour = hour;
        }

        DoubleArrayList hours = site2Hours.get(siteKey);

        if (hours != null)
            return hours;

        hours = new DoubleArrayList();

        FloatArrayList works = new FloatArrayList();
        int window = (int) Math.ceil(WorldSetting.STORM_MEND_MAX_DAYS * hoursPerDay);

        if (!weatherPatternManager.hasActiveMap() || weatherPatternManager.getMapWorld() != worldHandle)
            return hours;

        for (long sample = hour - window; sample <= hour; sample++) {

            double sampleDay = (double) sample / hoursPerDay;
            WeatherHandle weatherHandle = weatherPatternManager.sampleWeatherAt(
                    resolveStorms(worldHandle, sample, window + 1, sampleDay),
                    siteX + WorldSetting.BLOCK_CENTER_OFFSET, siteZ + WorldSetting.BLOCK_CENTER_OFFSET);

            if (weatherHandle.getGustMomentum() <= 0f)
                continue;

            hours.add(sampleDay);
            works.add(weatherHandle.getGustMomentum() / CombatSetting.BLOW_MOMENTUM_PER_DURABILITY);
        }

        site2Hours.put(siteKey, hours);
        site2Works.put(siteKey, works);

        return hours;
    }

    private StormFieldStruct resolveStorms(WorldHandle worldHandle, long hour, int hours, double day) {

        while (stormFieldStructs.size() < hours)
            stormFieldStructs.add(new StormFieldStruct());

        StormFieldStruct stormFieldStruct = stormFieldStructs.get(Math.floorMod(hour, hours));

        if (!stormFieldStruct.holds(worldHandle, day, 0.0))
            climateManager.layStorms(worldHandle, day, stormFieldStruct);

        return stormFieldStruct;
    }

    private static long toSiteKey(long siteX, long siteZ) {
        return BiomeFieldUtility.hashCell(WorldSetting.STORM_SITE_SALT, (int) siteX, (int) siteZ);
    }
}

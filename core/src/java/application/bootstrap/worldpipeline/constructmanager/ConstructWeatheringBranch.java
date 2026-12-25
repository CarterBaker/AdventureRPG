package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructPartStruct;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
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
     * the storm a player saw is the one that did the damage. In an hour whose
     * weather gusts, each block open to the sky is struck at
     * STORM_STRIKE_CHANCE by a gust of a drawn share of the weather's gust
     * momentum, the same work a blow or a cannonball does, and breaks when
     * that work reaches its durability, falling as rubble at its foot; the
     * settlement mends it from the rubble a drawn while later. Every draw is
     * by the lot, the block and the hour, so a building stands alike every
     * visit and a world left alone is found as the weather left it. Once a
     * game hour, every lot near a player whose blocks changed since the hour
     * before is built again, so storms break and settlements mend while they
     * are watched.
     */

    // Internal
    private ClockManager clockManager;
    private BlockManager blockManager;
    private ItemDefinitionManager itemDefinitionManager;
    private WeatherPatternManager weatherPatternManager;
    private SettlementManager settlementManager;
    private WorldStreamManager worldStreamManager;
    private ConstructDraftManager constructDraftManager;

    // Storms
    private Long2ObjectOpenHashMap<DoubleArrayList> site2Hours;
    private Long2ObjectOpenHashMap<FloatArrayList> site2Works;
    private long stormHour;

    // Watch
    private long watchedHour;
    private ObjectArrayList<LayoutPlanStruct> layouts;
    private GlobeFrameStruct globeFrameStruct;

    // Internal \\

    @Override
    protected void create() {

        // Storms
        this.site2Hours = new Long2ObjectOpenHashMap<>();
        this.site2Works = new Long2ObjectOpenHashMap<>();
        this.stormHour = Long.MIN_VALUE;

        // Watch
        this.watchedHour = Long.MIN_VALUE;
        this.layouts = new ObjectArrayList<>();
        this.globeFrameStruct = new GlobeFrameStruct();
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.blockManager = get(BlockManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.constructDraftManager = get(ConstructDraftManager.class);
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
                    siteX + WorldSetting.BLOCK_CENTER_OFFSET, siteZ + WorldSetting.BLOCK_CENTER_OFFSET, sampleDay);

            if (weatherHandle.getGustMomentum() <= 0f)
                continue;

            hours.add(sampleDay);
            works.add(weatherHandle.getGustMomentum() / CombatSetting.BLOW_MOMENTUM_PER_DURABILITY);
        }

        site2Hours.put(siteKey, hours);
        site2Works.put(siteKey, works);

        return hours;
    }

    private static long toSiteKey(long siteX, long siteZ) {
        return BiomeFieldUtility.hashCell(WorldSetting.STORM_SITE_SALT, (int) siteX, (int) siteZ);
    }

    // Watch \\

    void watch() {

        int hoursPerDay = clockManager.getCalendarHandle().getHoursPerDay();
        long hour = (long) Math.floor(clockManager.getCalendarDay() * hoursPerDay);

        if (hour == watchedHour)
            return;

        boolean first = watchedHour == Long.MIN_VALUE;

        this.watchedHour = hour;

        if (first)
            return;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        for (int i = 0; i < grids.size(); i++)
            watchGrid(grids.get(i), (double) hour / hoursPerDay, (double) (hour - 1) / hoursPerDay);
    }

    private void watchGrid(GridInstance gridInstance, double day, double dayBefore) {

        WorldHandle worldHandle = gridInstance.getWorldHandle();

        gridInstance.resolveFrame(gridInstance.getActiveChunkCoordinate(), globeFrameStruct);

        long canonical = globeFrameStruct.getCanonicalCoordinate();
        double centerX = (Coordinate2Long.unpackX(canonical) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                * EngineSetting.CHUNK_SIZE;
        double centerZ = (Coordinate2Long.unpackY(canonical) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                * EngineSetting.CHUNK_SIZE;
        double reach = WorldSetting.STORM_WATCH_REACH_BLOCKS;

        layouts.clear();
        settlementManager.collectLayouts(
                worldHandle, centerX - reach, centerZ - reach, centerX + reach, centerZ + reach, layouts);

        for (int i = 0; i < layouts.size(); i++) {

            LayoutLotStruct[] lots = layouts.get(i).getLots();

            for (int j = 0; j < lots.length; j++)
                if (lots[j].covers(centerX, centerZ, reach)
                        && hasChanged(worldHandle, layouts.get(i), lots[j], day, dayBefore))
                    constructDraftManager.restreamAround(
                            worldHandle,
                            lots[j].getAnchorX() + WorldSetting.BLOCK_CENTER_OFFSET,
                            lots[j].getAnchorZ() + WorldSetting.BLOCK_CENTER_OFFSET,
                            lots[j].getConstructHandle().getHorizontalReachBlocks());
        }
    }

    private boolean hasChanged(
            WorldHandle worldHandle,
            LayoutPlanStruct layoutPlanStruct,
            LayoutLotStruct layoutLotStruct,
            double day,
            double dayBefore) {

        ConstructHandle constructHandle = layoutLotStruct.getConstructHandle();
        ConstructPartStruct[] parts = constructHandle.getParts();

        if (hasChangedRun(worldHandle, layoutPlanStruct, layoutLotStruct, day, dayBefore, 0,
                constructHandle.getCertainBlockCount()))
            return true;

        for (int part = 0; part < parts.length; part++)
            if (ConstructPlacementUtility.isPartLaid(constructHandle, part, worldHandle.getSeed(),
                    layoutLotStruct.getAnchorX(), layoutLotStruct.getAnchorZ())
                    && hasChangedRun(worldHandle, layoutPlanStruct, layoutLotStruct, day, dayBefore,
                            parts[part].getFirstBlock(), parts[part].getEndBlock()))
                return true;

        return false;
    }

    private boolean hasChangedRun(
            WorldHandle worldHandle,
            LayoutPlanStruct layoutPlanStruct,
            LayoutLotStruct layoutLotStruct,
            double day,
            double dayBefore,
            int firstBlock,
            int endBlock) {

        ConstructHandle constructHandle = layoutLotStruct.getConstructHandle();
        short[] blockIDs = constructHandle.getBlockIDs();
        short[] slotIDs = constructHandle.getBlockSlotIDs();

        for (int block = firstBlock; block < endBlock; block++) {

            short blockID = ConstructPlacementUtility.resolveBlockID(
                    layoutPlanStruct.getArchitectureHandle(), slotIDs[block], blockIDs[block]);

            if (blockID == EngineSetting.REGISTRY_RESERVED_ID)
                continue;

            int durability = blockManager.getBlockHandleFromBlockID(blockID).getDurability();

            if (isBroken(worldHandle, layoutLotStruct.getAnchorX(), layoutLotStruct.getAnchorZ(), block, durability,
                    day)
                    != isBroken(worldHandle, layoutLotStruct.getAnchorX(), layoutLotStruct.getAnchorZ(), block,
                    durability, dayBefore))
                return true;
        }

        return false;
    }
}

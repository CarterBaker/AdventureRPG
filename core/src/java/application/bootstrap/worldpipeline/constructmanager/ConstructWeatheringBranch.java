package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.weatherpipeline.climate.StormFieldStruct;
import application.bootstrap.weatherpipeline.climatemanager.ClimateManager;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructDamageStruct;
import application.bootstrap.worldpipeline.construct.ConstructGustLogStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlacement;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.ints.IntComparator;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructWeatheringBranch extends BranchPackage {

    /*
     * What the weather and the years bring down of a settlement's buildings and when each block of it is mended, for
     * ConstructManager, worked out from the seeds, the place and the day and never saved. Only the blocks open to the
     * sky are worn. In an hour that gusts each is struck at STORM_STRIKE_CHANCE by a drawn share of the gust, which
     * brings it down when its work reaches the block's durability, as a blow does; and on any day age takes one at
     * AGE_STRIKE_CHANCE, the more durable the more seldom. How hard it gusts is read once for a whole settlement from
     * the weather's own history (WeatherPatternManager.sampleWeatherAt), so the storm somebody saw is the one that did
     * the damage, and as that history runs into the days to come, so does this: whatever falls on one day is seen to
     * on the first after it, and after a drawn wait of up to STORM_MEND_DELAY_DAYS, whose working hours are calm, no
     * later than STORM_MEND_MAX_DAYS. That morning the pieces are picked up, and from STORM_MEND_FROM_HOUR on the
     * blocks are set back one after another by as many hands as there is work for. A block struck again before it is
     * mended waits for the later day. NpcMendBranch says whose hands they are from the same record. A record is kept
     * per building for a day of its settlement and reaches a day ahead, so nothing depends on who looks or when.
     */

    // Internal
    private ClockManager clockManager;
    private BlockManager blockManager;
    private ClimateManager climateManager;
    private WeatherPatternManager weatherPatternManager;
    private ConstructManager constructManager;

    // Records
    private Long2ObjectLinkedOpenHashMap<ConstructDamageStruct> lotKey2Damage;
    private Long2ObjectLinkedOpenHashMap<ConstructGustLogStruct> planKey2GustLog;
    private WorldHandle worldHandle;
    private int hoursPerDay;

    // Storms
    private ObjectArrayList<StormFieldStruct> stormFieldStructs;

    // Falls
    private IntArrayList fallExposures;
    private DoubleArrayList fallDays;
    private LongArrayList fallLocalDays;
    private IntArrayList fallOrder;
    private IntComparator exposureOrder;

    // Work
    private long[] workDays;
    private IntArrayList workExposures;
    private DoubleArrayList workFallenDays;
    private LongArrayList workLocalDays;
    private IntArrayList workOrder;
    private IntComparator workDayOrder;

    // Scratch
    private Vector3Double directionScratch;

    // Internal \\

    @Override
    protected void create() {

        // Records
        this.lotKey2Damage = new Long2ObjectLinkedOpenHashMap<>();
        this.planKey2GustLog = new Long2ObjectLinkedOpenHashMap<>();

        // Storms
        this.stormFieldStructs = new ObjectArrayList<>();

        // Falls
        this.fallExposures = new IntArrayList();
        this.fallDays = new DoubleArrayList();
        this.fallLocalDays = new LongArrayList();
        this.fallOrder = new IntArrayList();
        this.exposureOrder = this::compareExposures;

        // Work
        this.workDays = new long[WorldSetting.STORM_LOGGED_DAYS];
        this.workExposures = new IntArrayList();
        this.workFallenDays = new DoubleArrayList();
        this.workLocalDays = new LongArrayList();
        this.workOrder = new IntArrayList();
        this.workDayOrder = this::compareWorkDays;

        // Scratch
        this.directionScratch = new Vector3Double();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.blockManager = get(BlockManager.class);
        this.climateManager = get(ClimateManager.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.constructManager = get(ConstructManager.class);
    }

    // Damage \\

    ConstructDamageStruct resolveDamage(
            WorldHandle worldHandle,
            LayoutPlanStruct layoutPlanStruct,
            LayoutLotStruct layoutLotStruct) {

        if (layoutLotStruct.isBuried() || layoutLotStruct.getConstructHandle().getExposedBlocks().length == 0
                || layoutPlanStruct.getLayoutHandle() != null
                        && layoutPlanStruct.getLayoutHandle().getPlacement() != LayoutPlacement.FREE)
            return null;

        synchronized (lotKey2Damage) {

            if (!weatherPatternManager.hasActiveMap() || weatherPatternManager.getMapWorld() != worldHandle)
                return null;

            if (this.worldHandle != worldHandle)
                begin(worldHandle);

            ConstructHandle constructHandle = layoutLotStruct.getConstructHandle();
            ConstructGustLogStruct constructGustLogStruct = resolveGustLog(layoutPlanStruct);
            long localDay = (long) Math.floor(
                    clockManager.getCalendarDay() + constructGustLogStruct.getAheadDays());
            long lotKey = RandomUtility.mix64(BiomeFieldUtility.hashCell(
                    WorldSetting.STORM_SITE_SALT ^ worldHandle.getSeed(), (int) layoutLotStruct.getAnchorX(),
                    (int) layoutLotStruct.getAnchorZ()));
            ConstructDamageStruct constructDamageStruct = lotKey2Damage.getAndMoveToLast(lotKey);

            if (constructDamageStruct != null
                    && constructDamageStruct.holds(constructHandle, constructManager.getRevision(), localDay))
                return constructDamageStruct;

            logGusts(layoutPlanStruct, constructGustLogStruct, localDay);
            collectFalls(constructGustLogStruct, constructHandle, layoutPlanStruct.getArchitectureHandle(), lotKey,
                    localDay);
            collectWork(constructGustLogStruct, lotKey, localDay);
            constructDamageStruct = schedule(constructGustLogStruct, constructHandle, localDay);

            if (lotKey2Damage.putAndMoveToLast(lotKey, constructDamageStruct) == null
                    && lotKey2Damage.size() > WorldSetting.STORM_DAMAGE_CACHE_MAX)
                lotKey2Damage.removeFirst();

            return constructDamageStruct;
        }
    }

    private void begin(WorldHandle worldHandle) {

        this.worldHandle = worldHandle;
        this.hoursPerDay = clockManager.getCalendarHandle().getHoursPerDay();
        lotKey2Damage.clear();
        planKey2GustLog.clear();
    }

    private static long resolveFirstDay(long localDay) {
        return localDay - WorldSetting.STORM_KEPT_DAYS - WorldSetting.STORM_MEND_MAX_DAYS;
    }

    // Gusts \\

    private ConstructGustLogStruct resolveGustLog(LayoutPlanStruct layoutPlanStruct) {

        ConstructGustLogStruct constructGustLogStruct =
                planKey2GustLog.getAndMoveToLast(layoutPlanStruct.getPlanKey());

        if (constructGustLogStruct != null)
            return constructGustLogStruct;

        if (planKey2GustLog.size() >= WorldSetting.STORM_LOG_CACHE_MAX)
            planKey2GustLog.removeFirst();

        constructGustLogStruct = new ConstructGustLogStruct(
                WorldWrapUtility.wrappedDaysAhead(
                        worldHandle, layoutPlanStruct.getReferenceX(), layoutPlanStruct.getReferenceZ(),
                        directionScratch),
                WorldSetting.STORM_LOGGED_DAYS * hoursPerDay);
        planKey2GustLog.putAndMoveToLast(layoutPlanStruct.getPlanKey(), constructGustLogStruct);

        return constructGustLogStruct;
    }

    private void logGusts(
            LayoutPlanStruct layoutPlanStruct,
            ConstructGustLogStruct constructGustLogStruct,
            long localDay) {

        long end = toHour(constructGustLogStruct, localDay + WorldSetting.STORM_FORESEEN_DAYS + 1, 0.0);

        for (long hour = toHour(constructGustLogStruct, resolveFirstDay(localDay), 0.0); hour <= end; hour++)
            if (!constructGustLogStruct.holds(hour))
                constructGustLogStruct.set(hour, weatherPatternManager.sampleWeatherAt(
                        resolveStorms(hour), layoutPlanStruct.getReferenceX(), layoutPlanStruct.getReferenceZ())
                        .getGustMomentum() / CombatSetting.BLOW_MOMENTUM_PER_DURABILITY);
    }

    private long toHour(ConstructGustLogStruct constructGustLogStruct, long localDay, double localHour) {
        return (long) Math.floor(
                (localDay - constructGustLogStruct.getAheadDays()) * hoursPerDay + localHour);
    }

    private StormFieldStruct resolveStorms(long hour) {

        int hours = WorldSetting.STORM_LOGGED_DAYS * hoursPerDay;
        double day = (double) hour / hoursPerDay;

        while (stormFieldStructs.size() < hours)
            stormFieldStructs.add(new StormFieldStruct());

        StormFieldStruct stormFieldStruct = stormFieldStructs.get(Math.floorMod(hour, hours));

        if (!stormFieldStruct.holds(worldHandle, day, 0.0))
            climateManager.layStorms(worldHandle, day, stormFieldStruct);

        return stormFieldStruct;
    }

    // Falls \\

    private void collectFalls(
            ConstructGustLogStruct constructGustLogStruct,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long lotKey,
            long localDay) {

        double aheadDays = constructGustLogStruct.getAheadDays();
        long firstDay = resolveFirstDay(localDay);
        long lastDay = localDay + WorldSetting.STORM_FORESEEN_DAYS;
        long end = toHour(constructGustLogStruct, lastDay + 1, 0.0);

        fallExposures.clear();
        fallDays.clear();
        fallLocalDays.clear();

        for (long day = firstDay; day <= lastDay; day++)
            strike(constructHandle, architectureHandle,
                    RandomUtility.mix64(lotKey ^ WorldSetting.AGE_STRIKE_SALT ^ day * WorldSetting.STORM_STREAM_STEP),
                    WorldSetting.AGE_STRIKE_CHANCE, 0f, day - aheadDays, 1.0, aheadDays);

        for (long hour = toHour(constructGustLogStruct, firstDay, 0.0); hour <= end; hour++)
            if (constructGustLogStruct.getWork(hour) > 0f)
                strike(constructHandle, architectureHandle,
                        RandomUtility.mix64(lotKey ^ WorldSetting.STORM_STRIKE_SALT
                                ^ hour * WorldSetting.STORM_STREAM_STEP),
                        WorldSetting.STORM_STRIKE_CHANCE, constructGustLogStruct.getWork(hour),
                        (double) hour / hoursPerDay, 1.0 / hoursPerDay, aheadDays);
    }

    private void strike(
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long stream,
            float chance,
            float work,
            double fromDay,
            double spanDays,
            double aheadDays) {

        int[] exposedBlocks = constructHandle.getExposedBlocks();
        double skipped = Math.log1p(-chance);
        int exposure = 0;

        while (true) {

            stream += WorldSetting.STORM_STREAM_STEP;
            exposure += (int) (Math.log1p(-BiomeFieldUtility.hash01(stream)) / skipped);

            if (exposure >= exposedBlocks.length || exposure < 0)
                return;

            stream += WorldSetting.STORM_STREAM_STEP;

            float share = BiomeFieldUtility.hash01(stream);

            stream += WorldSetting.STORM_STREAM_STEP;

            double fallDay = fromDay + BiomeFieldUtility.hash01(stream) * spanDays;
            int durability = resolveDurability(constructHandle, architectureHandle, exposedBlocks[exposure]);

            if (work > 0f ? share * work >= durability : share * durability < 1f) {
                fallExposures.add(exposure);
                fallDays.add(fallDay);
                fallLocalDays.add((long) Math.floor(fallDay + aheadDays));
            }

            exposure++;
        }
    }

    private int resolveDurability(ConstructHandle constructHandle, ArchitectureHandle architectureHandle, int block) {
        return blockManager.getBlockHandleFromBlockID(ConstructPlacementUtility.resolveBlockID(
                architectureHandle, constructHandle.getBlockSlotIDs()[block],
                constructHandle.getBlockIDs()[block])).getDurability();
    }

    // Work \\

    private void collectWork(ConstructGustLogStruct constructGustLogStruct, long lotKey, long localDay) {

        long firstDay = resolveFirstDay(localDay);
        long lastDay = localDay + WorldSetting.STORM_FORESEEN_DAYS;

        for (long day = firstDay; day <= lastDay; day++)
            workDays[(int) (day - firstDay)] = resolveWorkDay(constructGustLogStruct, lotKey, day, lastDay);

        workExposures.clear();
        workFallenDays.clear();
        workLocalDays.clear();
        fallOrder.clear();

        for (int fall = 0; fall < fallExposures.size(); fall++)
            if (fallLocalDays.getLong(fall) >= firstDay && fallLocalDays.getLong(fall) <= lastDay)
                fallOrder.add(fall);

        IntArrays.quickSort(fallOrder.elements(), 0, fallOrder.size(), exposureOrder);

        for (int i = 0; i < fallOrder.size(); ) {

            int first = fallOrder.getInt(i);
            long workDay = resolveWorkDay(first, firstDay);

            i++;

            while (i < fallOrder.size() && fallExposures.getInt(fallOrder.getInt(i)) == fallExposures.getInt(first)
                    && fallLocalDays.getLong(fallOrder.getInt(i)) <= workDay) {
                workDay = Math.max(workDay, resolveWorkDay(fallOrder.getInt(i), firstDay));
                i++;
            }

            if (workDay < localDay - WorldSetting.STORM_KEPT_DAYS)
                continue;

            workExposures.add(fallExposures.getInt(first));
            workFallenDays.add(fallDays.getDouble(first));
            workLocalDays.add(workDay);
        }
    }

    private int compareExposures(int first, int second) {

        int order = Integer.compare(fallExposures.getInt(first), fallExposures.getInt(second));

        return order != 0 ? order : Double.compare(fallDays.getDouble(first), fallDays.getDouble(second));
    }

    private long resolveWorkDay(int fall, long firstDay) {
        return workDays[(int) (fallLocalDays.getLong(fall) - firstDay)];
    }

    private long resolveWorkDay(
            ConstructGustLogStruct constructGustLogStruct,
            long lotKey,
            long fallDay,
            long knownDay) {

        long lastDay = fallDay + WorldSetting.STORM_MEND_MAX_DAYS;
        long day = fallDay + 1 + (long) (BiomeFieldUtility.hash01(
                lotKey ^ WorldSetting.STORM_MEND_SALT ^ fallDay * WorldSetting.STORM_STREAM_STEP)
                * WorldSetting.STORM_MEND_DELAY_DAYS);

        while (day < lastDay && day <= knownDay && !isCalm(constructGustLogStruct, day))
            day++;

        return day <= knownDay ? day : WorldSetting.STORM_MEND_UNKNOWN;
    }

    private boolean isCalm(ConstructGustLogStruct constructGustLogStruct, long localDay) {

        long end = toHour(constructGustLogStruct, localDay, WorldSetting.STORM_MEND_TO_HOUR);

        for (long hour = toHour(constructGustLogStruct, localDay, WorldSetting.STORM_CLEAR_FROM_HOUR); hour <= end;
                hour++)
            if (constructGustLogStruct.getWork(hour) > 0f)
                return false;

        return true;
    }

    // Schedule \\

    private ConstructDamageStruct schedule(
            ConstructGustLogStruct constructGustLogStruct,
            ConstructHandle constructHandle,
            long localDay) {

        int count = workExposures.size();
        ConstructDamageStruct constructDamageStruct = new ConstructDamageStruct(
                constructHandle, constructManager.getRevision(), localDay, count);

        workOrder.clear();

        for (int i = 0; i < count; i++)
            workOrder.add(i);

        IntArrays.quickSort(workOrder.elements(), 0, count, workDayOrder);

        for (int first = 0; first < count; ) {

            long workDay = workLocalDays.getLong(workOrder.getInt(first));
            int end = first + 1;

            while (end < count && workLocalDays.getLong(workOrder.getInt(end)) == workDay)
                end++;

            scheduleDay(constructGustLogStruct, constructHandle, workDay, first, end, constructDamageStruct);
            first = end;
        }

        return constructDamageStruct;
    }

    private int compareWorkDays(int first, int second) {

        int order = Long.compare(workLocalDays.getLong(first), workLocalDays.getLong(second));

        return order != 0 ? order : Integer.compare(first, second);
    }

    private void scheduleDay(
            ConstructGustLogStruct constructGustLogStruct,
            ConstructHandle constructHandle,
            long workDay,
            int first,
            int end,
            ConstructDamageStruct constructDamageStruct) {

        int[] exposedBlocks = constructHandle.getExposedBlocks();
        int handCount = Math.min(WorldSetting.STORM_MEND_HANDS_MAX,
                Math.ceilDiv(end - first, WorldSetting.STORM_MEND_BLOCKS_PER_HAND));
        int perHand = Math.ceilDiv(end - first, handCount);
        double blockHours = Math.min(WorldSetting.STORM_MEND_BLOCK_HOURS,
                (WorldSetting.STORM_MEND_TO_HOUR - WorldSetting.STORM_MEND_FROM_HOUR) / perHand);
        double clearHours = (WorldSetting.STORM_CLEAR_TO_HOUR - WorldSetting.STORM_CLEAR_FROM_HOUR) / perHand;
        boolean known = workDay != WorldSetting.STORM_MEND_UNKNOWN;
        double startDay = workDay - constructGustLogStruct.getAheadDays();

        for (int entry = first; entry < end; entry++) {

            int work = workOrder.getInt(entry);
            int turn = (entry - first) % perHand + 1;

            constructDamageStruct.set(
                    entry, exposedBlocks[workExposures.getInt(work)], workFallenDays.getDouble(work),
                    known ? startDay + (WorldSetting.STORM_CLEAR_FROM_HOUR + clearHours * turn) / hoursPerDay
                            : Double.POSITIVE_INFINITY,
                    known ? startDay + (WorldSetting.STORM_MEND_FROM_HOUR + blockHours * turn) / hoursPerDay
                            : Double.POSITIVE_INFINITY,
                    workDay, (entry - first) / perHand);
        }
    }
}

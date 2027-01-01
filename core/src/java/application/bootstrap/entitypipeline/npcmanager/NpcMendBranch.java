package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activity.ActivityRepair;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcMendJobStruct;
import application.bootstrap.entitypipeline.npc.NpcMendLedgerStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcStationStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.schedule.ScheduleHandle;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructDamageStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcMendBranch extends BranchPackage {

    /*
     * Who mends what storms and age bring down of a town's buildings, for NpcRoutineBranch, worked out from the same
     * record that says when each block falls and when it is set back (ConstructManager.resolveDamage()), so whoever
     * stands under a hole is setting the very block that closes it, and nothing of it is followed or kept. A day of a
     * town has one ledger, gathered a few buildings a frame once everybody away that day is known: every building with
     * blocks to be set back that day asks for as many hands as the record gives the work, one of those living there
     * whose NPC mends comes first, and every other hand is hired, in a drawn order, from the homes within
     * NPC_VISIT_REACH_BLOCKS whose NPC does, one hand to a home while there are such homes and then a second of them,
     * one job to a day; a building nobody can be found for is mended all the same. Whoever is hired for the first is
     * asked by one of the building's own that morning. resolveWork() tells what a resident's part in it has it do at
     * any moment: the hirer goes to the mender's home, the mender picks up the pieces about the building, gathers what
     * it is made of and then stands to one hole after another until its last is closed, and between those hours the two
     * keep the day they always would. What a mender needs from home that day is lent to the first hand of it
     * (isLent()), so nobody else there takes it up and a second works without. The next day's ledger is asked for once
     * half the day is gone.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ActivityManager activityManager;
    private ScheduleManager scheduleManager;
    private BuildMaterialManager buildMaterialManager;
    private WeatherPatternManager weatherPatternManager;
    private BlockManager blockManager;
    private ConstructManager constructManager;
    private SettlementManager settlementManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcFrameBranch npcFrameBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcTripBranch npcTripBranch;
    private NpcHouseholdBranch npcHouseholdBranch;
    private NpcRoutineBranch npcRoutineBranch;

    // Ledgers
    private WorldHandle worldHandle;
    private Long2ObjectLinkedOpenHashMap<NpcMendLedgerStruct> key2Ledger;
    private ObjectArrayList<NpcMendLedgerStruct> pendingLedgers;

    // Work
    private long workStart;
    private long workEnd;

    // Scratch
    private NpcHouseholdStruct npcHouseholdStruct;

    // Internal \\

    @Override
    protected void create() {

        // Ledgers
        this.key2Ledger = new Long2ObjectLinkedOpenHashMap<>();
        this.pendingLedgers = new ObjectArrayList<>();

        // Scratch
        this.npcHouseholdStruct = new NpcHouseholdStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.npcTableStruct = npcManager.getResidents();
        this.activityManager = get(ActivityManager.class);
        this.scheduleManager = get(ScheduleManager.class);
        this.buildMaterialManager = get(BuildMaterialManager.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.blockManager = get(BlockManager.class);
        this.constructManager = get(ConstructManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcTripBranch = get(NpcTripBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
        this.npcRoutineBranch = get(NpcRoutineBranch.class);
    }

    // Ledgers \\

    void begin(WorldHandle worldHandle) {

        this.worldHandle = worldHandle;
        forget();
    }

    void forget() {

        key2Ledger.clear();
        pendingLedgers.clear();
    }

    boolean isReady(int resident, long startWindow, long endWindow) {

        long cell = resolveCell(resident);

        if (cell == WorldSetting.SETTLEMENT_CELL_NONE || !isWeathered())
            return true;

        long day = resolveDay(startWindow);
        int windowsPerDay = npcRoutineBranch.resolveWindowsPerDay();

        if (startWindow - day * windowsPerDay >= windowsPerDay >> 1)
            resolveLedger(cell, day + 1);

        return !isWorked(startWindow, endWindow) || resolveLedger(cell, day).isGathered();
    }

    private boolean isWorked(long startWindow, long endWindow) {

        long dayStart = resolveDay(startWindow) * npcRoutineBranch.resolveWindowsPerDay();

        return endWindow > dayStart + toWindows(EntitySetting.NPC_MEND_HIRE_FROM_HOUR)
                && startWindow < dayStart + toWindows(EntitySetting.NPC_MEND_DONE_HOUR);
    }

    private boolean isWeathered() {
        return weatherPatternManager.hasActiveMap() && weatherPatternManager.getMapWorld() == worldHandle;
    }

    private long resolveCell(int resident) {

        int home = npcRoutineBranch.resolveHomePlace(resident);

        return home == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE ? WorldSetting.SETTLEMENT_CELL_NONE
                : npcPlaceBranch.getPlaces().getTownCell(home);
    }

    private long resolveDay(long window) {
        return Math.floorDiv(window, npcRoutineBranch.resolveWindowsPerDay());
    }

    private static int toWindows(double hour) {
        return (int) Math.round(hour * EntitySetting.NPC_WINDOWS_PER_HOUR);
    }

    private NpcMendLedgerStruct resolveLedger(long cell, long day) {

        long key = RandomUtility.mix64(cell) ^ day;
        NpcMendLedgerStruct npcMendLedgerStruct = key2Ledger.getAndMoveToLast(key);

        if (npcMendLedgerStruct != null)
            return npcMendLedgerStruct;

        if (key2Ledger.size() >= EntitySetting.NPC_MEND_LEDGER_CACHE_MAX)
            pendingLedgers.remove(key2Ledger.removeFirst());

        LayoutPlanStruct layoutPlanStruct = settlementManager.getTown(worldHandle, cell);

        npcMendLedgerStruct = new NpcMendLedgerStruct(
                cell, day, layoutPlanStruct, npcPlaceBranch.resolvePlanPlaces(worldHandle, layoutPlanStruct));
        key2Ledger.putAndMoveToLast(key, npcMendLedgerStruct);
        pendingLedgers.add(npcMendLedgerStruct);

        return npcMendLedgerStruct;
    }

    // Gather \\

    void advance() {

        if (!isWeathered())
            return;

        for (int i = 0; i < pendingLedgers.size(); i++) {

            NpcMendLedgerStruct npcMendLedgerStruct = pendingLedgers.get(i);

            if (!npcTripBranch.isKnown(npcMendLedgerStruct.getCell(), npcMendLedgerStruct.getDay()))
                continue;

            for (int step = 0; step < EntitySetting.NPC_MEND_LOTS_PER_FRAME && !npcMendLedgerStruct.isGathered();
                    step++)
                if (npcMendLedgerStruct.hasPlace())
                    survey(npcMendLedgerStruct, npcMendLedgerStruct.takePlace());
                else
                    hire(npcMendLedgerStruct, npcMendLedgerStruct.takeJob());

            if (npcMendLedgerStruct.isGathered())
                pendingLedgers.remove(i);

            return;
        }
    }

    private void survey(NpcMendLedgerStruct npcMendLedgerStruct, int lot) {

        LayoutPlanStruct layoutPlanStruct = npcMendLedgerStruct.getPlan();
        ConstructDamageStruct constructDamageStruct = constructManager.resolveDamage(
                worldHandle, layoutPlanStruct, layoutPlanStruct.getLots()[lot]);

        if (constructDamageStruct == null)
            return;

        int place = npcMendLedgerStruct.getPlace(lot);

        for (int hand = 0; hand < WorldSetting.STORM_MEND_HANDS_MAX; hand++) {

            int first = constructDamageStruct.findFirst(npcMendLedgerStruct.getDay(), hand);

            if (first == EngineSetting.INDEX_NOT_FOUND)
                return;

            NpcMendJobStruct npcMendJobStruct = new NpcMendJobStruct(
                    place, constructDamageStruct, first, constructDamageStruct.findLast(first),
                    resolveMaterialID(layoutPlanStruct, place, constructDamageStruct.getBlock(first)));

            npcMendLedgerStruct.add(npcMendJobStruct);

            if (hand == 0 && npcPlaceBranch.getPlaces().getKind(place) == NpcPlaceKind.HOME)
                take(npcMendLedgerStruct, npcMendJobStruct, place);
        }
    }

    private short resolveMaterialID(LayoutPlanStruct layoutPlanStruct, int place, int block) {

        ConstructHandle constructHandle = npcPlaceBranch.getPlaces().getConstruct(place);

        return buildMaterialManager.getMaterialOfBlock(blockManager.getBlockHandleFromBlockID(
                ConstructPlacementUtility.resolveBlockID(
                        layoutPlanStruct.getArchitectureHandle(), constructHandle.getBlockSlotIDs()[block],
                        constructHandle.getBlockIDs()[block]))).getMaterialID();
    }

    private void take(NpcMendLedgerStruct npcMendLedgerStruct, NpcMendJobStruct npcMendJobStruct, int home) {

        long identity = findHand(npcMendLedgerStruct, home, true);

        if (identity != ProgressionSetting.IDENTITY_NONE)
            npcMendLedgerStruct.give(npcMendJobStruct, identity, home);
    }

    private void hire(NpcMendLedgerStruct npcMendLedgerStruct, NpcMendJobStruct npcMendJobStruct) {

        if (npcMendJobStruct.isGiven())
            return;

        int place = npcMendJobStruct.getPlace();
        IntArrayList near = npcHouseholdBranch.resolveNear(place);

        seek(npcMendLedgerStruct, npcMendJobStruct, near, false);
        seek(npcMendLedgerStruct, npcMendJobStruct, near, true);

        if (!npcMendJobStruct.isGiven() || npcMendLedgerStruct.isAskedFor(place)
                || npcPlaceBranch.getPlaces().getKind(place) != NpcPlaceKind.HOME)
            return;

        long hirerIdentity = findHand(npcMendLedgerStruct, place, false);

        if (hirerIdentity != ProgressionSetting.IDENTITY_NONE)
            npcMendLedgerStruct.sendToHire(npcMendJobStruct, hirerIdentity);
    }

    private void seek(
            NpcMendLedgerStruct npcMendLedgerStruct,
            NpcMendJobStruct npcMendJobStruct,
            IntArrayList near,
            boolean taken) {

        int place = npcMendJobStruct.getPlace();
        float past = EntitySetting.NPC_MEND_FIRST_DRAW;

        for (int i = 0; i < EntitySetting.NPC_MEND_HIRE_TRIES && !npcMendJobStruct.isGiven(); i++) {

            int home = findHome(npcMendLedgerStruct, near, place, past, taken);

            if (home == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
                return;

            past = drawHome(npcMendLedgerStruct, home, place);
            take(npcMendLedgerStruct, npcMendJobStruct, home);
        }
    }

    private int findHome(
            NpcMendLedgerStruct npcMendLedgerStruct,
            IntArrayList near,
            int place,
            float past,
            boolean taken) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        int found = EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
        float least = 1f;

        for (int i = 0; i < near.size(); i++) {

            int home = near.getInt(i);

            if (home == place || npcPlaceTableStruct.getKind(home) != NpcPlaceKind.HOME
                    || npcPlaceTableStruct.getTownCell(home) != npcMendLedgerStruct.getCell()
                    || !npcManager.getNpcHandleFromNpcID(npcPlaceTableStruct.getNpcID(home)).isMending()
                    || npcMendLedgerStruct.findJobFrom(home) != null != taken
                    || !npcRoutineBranch.isWithinVisit(worldHandle, home, place))
                continue;

            float drawn = drawHome(npcMendLedgerStruct, home, place);

            if (drawn <= past || drawn >= least)
                continue;

            found = home;
            least = drawn;
        }

        return found;
    }

    private float drawHome(NpcMendLedgerStruct npcMendLedgerStruct, int home, int place) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();

        return npcLifeBranch.drawAt(
                npcPlaceTableStruct.getLineIdentity(home) ^ npcPlaceTableStruct.getIdentity(place),
                EntitySetting.NPC_MEND_HOME_SALT, npcMendLedgerStruct.getDay());
    }

    // Hands \\

    private long findHand(NpcMendLedgerStruct npcMendLedgerStruct, int home, boolean mending) {

        LayoutPlanStruct layoutPlanStruct = npcMendLedgerStruct.getPlan();
        long day = npcMendLedgerStruct.getDay();
        double noon = day + EngineSetting.HALF_DOUBLE - npcRoutineBranch.resolveAheadDays(
                worldHandle, layoutPlanStruct.getReferenceX(), layoutPlanStruct.getReferenceZ());
        long found = ProgressionSetting.IDENTITY_NONE;
        float least = 1f;

        npcHouseholdBranch.gatherFamily(home, noon, npcHouseholdStruct);

        for (int i = 0; i < npcHouseholdStruct.getCount(); i++) {

            NpcLineageStruct npcLineageStruct = npcHouseholdStruct.get(i);
            float drawn = npcLifeBranch.drawAt(
                    npcLineageStruct.getIdentity(), EntitySetting.NPC_MEND_HAND_SALT, day);

            if (drawn >= least || !isAble(npcLineageStruct, home, noon, mending)
                    || npcMendLedgerStruct.findJob(npcLineageStruct.getIdentity()) != null
                    || npcTripBranch.isAwayOn(npcMendLedgerStruct.getCell(), day, npcLineageStruct.getIdentity()))
                continue;

            found = npcLineageStruct.getIdentity();
            least = drawn;
        }

        return found;
    }

    private boolean isAble(NpcLineageStruct npcLineageStruct, int home, double noon, boolean mending) {

        NpcHandle npcHandle = npcManager.getNpcHandleFromNpcID(npcLineageStruct.getNpcID());

        return !npcTripBranch.isYoung(home, npcLineageStruct, noon)
                && npcLineageStruct.getLeaveDay() > noon + 1.0
                && npcLineageStruct.getDeathDay() > noon + 1.0 + resolveDeathbedDays(npcHandle)
                && (!mending || npcHandle.isMending() && npcLineageStruct.getRole() != NpcHouseholdRole.ELDER);
    }

    private double resolveDeathbedDays(NpcHandle npcHandle) {

        ScheduleHandle scheduleHandle = npcHandle.hasSchedule()
                ? scheduleManager.getScheduleHandleFromScheduleID(npcHandle.getScheduleID()) : null;

        return scheduleHandle != null && scheduleHandle.hasDeathbed() ? scheduleHandle.getDeathbedDays() : 0.0;
    }

    // Work \\

    ActivityHandle resolveWork(int resident, long window, long startWindow, long endWindow) {

        this.workStart = startWindow;
        this.workEnd = endWindow;

        NpcMendJobStruct npcMendJobStruct = findJob(resident, startWindow, endWindow);

        if (npcMendJobStruct == null)
            return null;

        long dayStart = resolveDay(window) * npcRoutineBranch.resolveWindowsPerDay();

        if (npcMendJobStruct.getHirerIdentity() == resolveIdentity(resident))
            return keep(window, dayStart + toWindows(EntitySetting.NPC_MEND_HIRE_FROM_HOUR),
                    dayStart + toWindows(EntitySetting.NPC_MEND_HIRE_TO_HOUR))
                            ? resolveActivity(ActivityRepair.HIRE, npcMendJobStruct) : null;

        long gatherStart = dayStart + toWindows(EntitySetting.NPC_MEND_GATHER_FROM_HOUR);
        long mendStart = dayStart + toWindows(EntitySetting.NPC_MEND_FROM_HOUR);
        long mendEnd = npcRoutineBranch.resolveWindow(resident, npcMendJobStruct.getEndDay()) + 1;

        if (keep(window, dayStart + toWindows(EntitySetting.NPC_MEND_COLLECT_FROM_HOUR), gatherStart))
            return resolveActivity(ActivityRepair.COLLECT, npcMendJobStruct);

        if (keep(window, gatherStart, mendStart))
            return resolveActivity(ActivityRepair.GATHER, npcMendJobStruct);

        if (!keep(window, mendStart, mendEnd))
            return null;

        long spell = window - (window - mendStart) % EntitySetting.NPC_MEND_SPELL_WINDOWS;

        keep(window, spell, spell + EntitySetting.NPC_MEND_SPELL_WINDOWS);

        return resolveActivity(ActivityRepair.MEND, npcMendJobStruct);
    }

    private NpcMendJobStruct findJob(int resident, long startWindow, long endWindow) {

        long cell = resolveCell(resident);

        return cell == WorldSetting.SETTLEMENT_CELL_NONE || !isWeathered() || !isWorked(startWindow, endWindow) ? null
                : resolveLedger(cell, resolveDay(startWindow)).findJob(resolveIdentity(resident));
    }

    private boolean keep(long window, long from, long to) {

        if (window < from) {
            this.workEnd = Math.min(workEnd, from);
            return false;
        }

        if (window >= to) {
            this.workStart = Math.max(workStart, to);
            return false;
        }

        this.workStart = Math.max(workStart, from);
        this.workEnd = Math.min(workEnd, to);

        return true;
    }

    private ActivityHandle resolveActivity(ActivityRepair activityRepair, NpcMendJobStruct npcMendJobStruct) {
        return activityManager.getRepairActivity(activityRepair, npcMendJobStruct.getMaterialID());
    }

    long getWorkStart() {
        return workStart;
    }

    long getWorkEnd() {
        return workEnd;
    }

    void aim(int resident, NpcStationStruct npcStationStruct) {

        NpcMendJobStruct npcMendJobStruct = findJob(
                resident, npcStationStruct.getStartWindow(), npcStationStruct.getEndWindow());
        ActivityRepair activityRepair = npcStationStruct.getActivityHandle().getRepair();
        int place = activityRepair == ActivityRepair.HIRE
                ? npcMendJobStruct.getMenderHome() : npcMendJobStruct.getPlace();
        Vector3 aim = npcStationStruct.getAim();

        if (activityRepair == ActivityRepair.MEND) {

            int block = npcMendJobStruct.resolveBlockInHand(
                    npcRoutineBranch.resolveDay(resident, npcStationStruct.getStartWindow()));

            npcStationStruct.face(resolveHole(resident, place, block, aim));
            aim.y -= EntitySetting.NPC_MEND_REACH_BLOCKS;
        }
        else if (activityRepair == ActivityRepair.HIRE)
            npcRoutineBranch.resolvePlaceSpot(resident, place, resolveIdentity(resident), aim);
        else
            resolveOutside(resident, place, resolveDay(npcStationStruct.getStartWindow()), aim);

        npcStationStruct.getOrigin().set(aim);
        npcStationStruct.setPlace(place);

        if (findHomeJob(resident, npcStationStruct.getStartWindow()) != npcMendJobStruct)
            npcStationStruct.leaveThing();
    }

    private Vector3 resolveHole(int resident, int place, int block, Vector3 out) {

        ConstructHandle constructHandle = npcPlaceBranch.getPlaces().getConstruct(place);

        return resolveOffset(
                resident, place, constructHandle.getBlockOffsetX()[block], constructHandle.getBlockOffsetY()[block],
                constructHandle.getBlockOffsetZ()[block], out);
    }

    private Vector3 resolveOutside(int resident, int place, long day, Vector3 out) {

        ConstructHandle constructHandle = npcPlaceBranch.getPlaces().getConstruct(place);
        double angle = EngineSetting.FULL_TURN_RADIANS_DOUBLE * npcLifeBranch.drawAt(
                resolveIdentity(resident), EntitySetting.NPC_MEND_SIDE_SALT, day);

        return resolveOffset(
                resident, place,
                resolveReach(constructHandle.getMinOffsetX(), constructHandle.getMaxOffsetX(), Math.cos(angle)), 0,
                resolveReach(constructHandle.getMinOffsetZ(), constructHandle.getMaxOffsetZ(), Math.sin(angle)), out);
    }

    private static int resolveReach(int least, int most, double share) {

        double half = (most - least) * EngineSetting.HALF_DOUBLE;

        return (int) Math.round(least + half + (half + EntitySetting.NPC_MEND_OUTSIDE_BLOCKS) * share);
    }

    private Vector3 resolveOffset(int resident, int place, int offsetX, int offsetY, int offsetZ, Vector3 out) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        int turns = npcPlaceTableStruct.getTurns(place);

        return npcFrameBranch.toFrame(
                worldHandle, npcTableStruct.getHomeChunkCoordinate(resident),
                npcPlaceTableStruct.getAnchorX(place) + ConstructPlacementUtility.rotateX(offsetX, offsetZ, turns)
                        + WorldSetting.BLOCK_CENTER_OFFSET,
                npcPlaceTableStruct.getAnchorY(place) + offsetY,
                npcPlaceTableStruct.getAnchorZ(place) + ConstructPlacementUtility.rotateZ(offsetX, offsetZ, turns)
                        + WorldSetting.BLOCK_CENTER_OFFSET,
                out);
    }

    boolean isBusyAt(int resident, int place, long startWindow, long endWindow) {

        NpcMendJobStruct npcMendJobStruct = findJob(resident, startWindow, endWindow);

        return npcMendJobStruct != null
                && (npcMendJobStruct.getHirerIdentity() == resolveIdentity(resident)
                        ? npcMendJobStruct.getMenderHome() : npcMendJobStruct.getPlace()) == place;
    }

    boolean isLent(int resident, short tagID, long startWindow, long endWindow) {

        if (resolveCell(resident) == WorldSetting.SETTLEMENT_CELL_NONE || !isWeathered()
                || !isWorked(startWindow, endWindow))
            return false;

        NpcMendJobStruct npcMendJobStruct = findHomeJob(resident, startWindow);

        return npcMendJobStruct != null
                && (resolveActivity(ActivityRepair.GATHER, npcMendJobStruct).getUsesTagID() == tagID
                        || resolveActivity(ActivityRepair.MEND, npcMendJobStruct).getUsesTagID() == tagID);
    }

    private NpcMendJobStruct findHomeJob(int resident, long startWindow) {
        return resolveLedger(resolveCell(resident), resolveDay(startWindow)).findJobFrom(
                npcRoutineBranch.resolveHomePlace(resident));
    }

    private long resolveIdentity(int resident) {
        return npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();
    }
}

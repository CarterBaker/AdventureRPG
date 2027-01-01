package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcCrossingStruct;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcRouteStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTripStruct;
import application.bootstrap.entitypipeline.trip.TripDestination;
import application.bootstrap.entitypipeline.trip.TripHandle;
import application.bootstrap.entitypipeline.tripmanager.TripManager;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.LiquidColumnUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcTripBranch extends BranchPackage {

    /*
     * Who is away from home, where and until when, for NpcManager, worked out from the home, the calendar and the
     * planet's seeds alone. Nobody is ever moved or followed: a home answers for itself that one of its people is out,
     * and the place where that one is found answers for itself that they are there, both from the same draws. The
     * calendar is cut into periods of NPC_TRIP_PERIOD_DAYS, in each of which a home by a draw sends one of its people
     * on a trip that starts and ends within it: to a town along the roads, by the route NpcRouteBranch lays for the
     * stream the home draws, staying at a place there and a night at one in every town between, or to the family it
     * came from, when that lives close by. A crossing holds every trip that touches one town, found by looking back
     * along the roads to the homes that could have sent somebody there, a few homes a frame; until it has them all
     * isReady() says the town's places are not to be peopled yet, and isAwayOn() tells who has any part of a day away.
     * visit() then takes those away out of a household and puts those visiting into it, collectTravellers() finds who
     * is on the road about a player, and resolvePost() where on it one stands at any window. A death in play is taken
     * up by hearFall().
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private TripManager tripManager;
    private SettlementManager settlementManager;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private NpcManager npcManager;
    private NpcRouteBranch npcRouteBranch;
    private NpcFrameBranch npcFrameBranch;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;
    private NpcRoutineBranch npcRoutineBranch;

    // Crossings
    private WorldHandle worldHandle;
    private ObjectArrayList<NpcCrossingStruct> pendingCrossings;

    // Road
    private RoadQueryStruct roadQueryStruct;
    private double roadX;
    private double roadZ;

    // Scratch
    private NpcHouseholdStruct npcHouseholdStruct;
    private ObjectArrayList<LayoutPlanStruct> layoutScratch;
    private LongArrayList cellScratch;
    private IntArrayList choiceScratch;
    private Vector3 footScratch;

    // Internal \\

    @Override
    protected void create() {

        // Crossings
        this.pendingCrossings = new ObjectArrayList<>();

        // Road
        this.roadQueryStruct = new RoadQueryStruct();

        // Scratch
        this.npcHouseholdStruct = new NpcHouseholdStruct();
        this.layoutScratch = new ObjectArrayList<>();
        this.cellScratch = new LongArrayList();
        this.choiceScratch = new IntArrayList();
        this.footScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.npcTableStruct = npcManager.getResidents();
        this.clockManager = get(ClockManager.class);
        this.tripManager = get(TripManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.npcRouteBranch = get(NpcRouteBranch.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
        this.npcRoutineBranch = get(NpcRoutineBranch.class);
    }

    // Crossings \\

    void begin(WorldHandle worldHandle) {

        this.worldHandle = worldHandle;
        pendingCrossings.clear();
        npcRouteBranch.forget();
    }

    boolean isReady(int place) {

        long cell = npcPlaceBranch.getPlaces().getTownCell(place);

        if (cell == WorldSetting.SETTLEMENT_CELL_NONE)
            return true;

        double day = clockManager.getCalendarDay();
        long period = resolvePeriod(day);
        long nextPeriod = resolvePeriod(day + EntitySetting.NPC_TRIP_MARGIN_DAYS);

        if (nextPeriod != period)
            resolveCrossing(cell, nextPeriod);

        return resolveCrossing(cell, period).isGathered();
    }

    boolean isKnown(long cell, long day) {
        return resolveCrossing(cell, resolvePeriod(day)).isGathered();
    }

    boolean isAwayOn(long cell, long day, long identity) {

        ObjectArrayList<NpcTripStruct> trips = resolveCrossing(cell, resolvePeriod(day)).getTrips();
        int windowsPerDay = npcRoutineBranch.resolveWindowsPerDay();

        for (int i = 0; i < trips.size(); i++)
            if (trips.get(i).getIdentity() == identity
                    && trips.get(i).isUnderWay(day * windowsPerDay, (day + 1) * windowsPerDay))
                return true;

        return false;
    }

    private static long resolvePeriod(double day) {
        return (long) Math.floor(day / EntitySetting.NPC_TRIP_PERIOD_DAYS);
    }

    private NpcCrossingStruct resolveCrossing(long cell, long period) {

        NpcCrossingStruct npcCrossingStruct = npcRouteBranch.resolve(worldHandle, cell, period);

        if (!npcCrossingStruct.isGathered() && !pendingCrossings.contains(npcCrossingStruct))
            pendingCrossings.add(npcCrossingStruct);

        return npcCrossingStruct;
    }

    boolean advance() {

        for (int i = 0; i < pendingCrossings.size(); i++) {

            NpcCrossingStruct npcCrossingStruct = pendingCrossings.get(i);

            if (!npcCrossingStruct.isLaid())
                continue;

            if (npcCrossingStruct.isListed())
                gatherTrips(npcCrossingStruct);
            else
                npcCrossingStruct.setHomes(listHomes(npcCrossingStruct));

            if (!npcCrossingStruct.isGathered())
                return false;

            pendingCrossings.remove(i);
            return true;
        }

        return false;
    }

    private IntArrayList listHomes(NpcCrossingStruct npcCrossingStruct) {

        IntArrayList homes = new IntArrayList();

        cellScratch.clear();
        cellScratch.add(npcCrossingStruct.getCell());
        listTown(settlementManager.getTown(worldHandle, npcCrossingStruct.getCell()), homes);

        for (NpcRouteStruct npcRouteStruct : npcCrossingStruct.getRoutes()) {

            if (cellScratch.contains(npcRouteStruct.getFrom()))
                continue;

            cellScratch.add(npcRouteStruct.getFrom());
            listTown(npcRouteStruct.getTown(0), homes);
        }

        return homes;
    }

    private void listTown(LayoutPlanStruct layoutPlanStruct, IntArrayList homes) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        IntArrayList planPlaces = npcPlaceBranch.resolvePlanPlaces(worldHandle, layoutPlanStruct);

        for (int i = 0; i < planPlaces.size(); i++)
            if (npcPlaceTableStruct.getKind(planPlaces.getInt(i)) == NpcPlaceKind.HOME)
                homes.add(planPlaces.getInt(i));
    }

    private void gatherTrips(NpcCrossingStruct npcCrossingStruct) {
        for (int i = 0; i < EntitySetting.NPC_TRIP_HOMES_PER_FRAME && !npcCrossingStruct.isGathered(); i++) {

            NpcTripStruct npcTripStruct = resolveTrip(npcCrossingStruct.takeHome(), npcCrossingStruct);

            if (npcTripStruct != null)
                npcCrossingStruct.getTrips().add(npcTripStruct);
        }
    }

    void hearFall(long identity) {
        for (NpcCrossingStruct npcCrossingStruct : npcRouteBranch.getCrossings()) {

            ObjectArrayList<NpcTripStruct> trips = npcCrossingStruct.getTrips();

            for (int i = trips.size() - 1; i >= 0; i--) {

                if (trips.get(i).getIdentity() != identity)
                    continue;

                NpcTripStruct npcTripStruct = resolveTrip(trips.get(i).getHome(), npcCrossingStruct);

                if (npcTripStruct != null)
                    trips.set(i, npcTripStruct);
                else
                    trips.remove(i);
            }
        }
    }

    // Trips \\

    private NpcTripStruct resolveTrip(int home, NpcCrossingStruct npcCrossingStruct) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        long lineIdentity = npcPlaceTableStruct.getLineIdentity(home);
        long period = npcCrossingStruct.getPeriod();

        if (npcLifeBranch.drawAt(lineIdentity, EntitySetting.NPC_TRIP_SALT, period) >= EntitySetting.NPC_TRIP_CHANCE)
            return null;

        TripHandle tripHandle = tripManager.drawTrip(
                npcLifeBranch.drawAt(lineIdentity, EntitySetting.NPC_TRIP_KIND_SALT, period));
        boolean toTown = tripHandle.getDestination() == TripDestination.TOWN;
        NpcRouteStruct npcRouteStruct = toTown ? npcCrossingStruct.findRoute(
                npcPlaceTableStruct.getTownCell(home), npcLifeBranch.drawIndex(
                        lineIdentity, EntitySetting.NPC_TRIP_STREAM_SALT, period, EntitySetting.NPC_ROUTE_STREAMS))
                : null;
        int towns = npcRouteStruct == null ? 1 : Math.min(tripHandle.getTownsMax(), npcRouteStruct.getLegCount());

        if (toTown ? npcRouteStruct == null || !npcRouteStruct.passes(npcCrossingStruct.getCell(), towns)
                : npcPlaceTableStruct.getTownCell(home) != npcCrossingStruct.getCell())
            return null;

        int nights = tripHandle.getNightsMin() + npcLifeBranch.drawIndex(
                lineIdentity, EntitySetting.NPC_TRIP_NIGHTS_SALT, period,
                tripHandle.getNightsMax() - tripHandle.getNightsMin() + 1);
        int days = EntitySetting.NPC_TRIP_LEGS_PER_TOWN * towns - 1 + nights;
        int spareDays = EntitySetting.NPC_TRIP_PERIOD_DAYS
                - EntitySetting.NPC_TRIP_LEGS_PER_TOWN * EntitySetting.NPC_TRIP_MARGIN_DAYS - days;
        long startDay = period * EntitySetting.NPC_TRIP_PERIOD_DAYS + EntitySetting.NPC_TRIP_MARGIN_DAYS
                + npcLifeBranch.drawIndex(lineIdentity, EntitySetting.NPC_TRIP_START_SALT, period, spareDays + 1);
        int member = drawMember(home, tripHandle, startDay, startDay + days, lineIdentity, period);

        if (member == EngineSetting.INDEX_NOT_FOUND)
            return null;

        NpcLineageStruct npcLineageStruct = new NpcLineageStruct();

        npcLineageStruct.copyFrom(npcHouseholdStruct.get(member));

        int[] stops = toTown ? drawLodgings(home, tripHandle, npcRouteStruct, towns, startDay, lineIdentity, period)
                : new int[] { findKin(home, npcLineageStruct, startDay), home };

        if (stops == null)
            return null;

        NpcTripStruct npcTripStruct = new NpcTripStruct(
                home, tripHandle, npcLineageStruct,
                npcRoutineBranch.resolveLeadSeconds(worldHandle, npcPlaceTableStruct.getIdentity(home),
                        npcPlaceTableStruct.getAnchorX(home), npcPlaceTableStruct.getAnchorZ(home)),
                npcRouteStruct, stops);

        return schedule(npcTripStruct, startDay, nights, lineIdentity) ? npcTripStruct : null;
    }

    private int drawMember(
            int home,
            TripHandle tripHandle,
            long startDay,
            long endDay,
            long lineIdentity,
            long period) {

        int adults = 0;

        npcHouseholdBranch.gatherFamily(home, startDay, npcHouseholdStruct);
        choiceScratch.clear();

        for (int i = 0; i < npcHouseholdStruct.getCount(); i++)
            if (!isYoung(home, npcHouseholdStruct.get(i), startDay))
                adults++;

        for (int i = 0; i < npcHouseholdStruct.getCount(); i++) {

            NpcLineageStruct npcLineageStruct = npcHouseholdStruct.get(i);

            if (npcLineageStruct.getLeaveDay() < endDay
                    || adults == 1 && npcHouseholdStruct.getCount() > 1 && !isYoung(home, npcLineageStruct, startDay)
                    || !tripHandle.admits(
                            npcLineageStruct.getRole(),
                            npcManager.getNpcHandleFromNpcID(npcLineageStruct.getNpcID()).getProfessionID(),
                            resolveAgeYears(npcLineageStruct, startDay), npcLineageStruct.getTraitIDs(),
                            npcLineageStruct.getTraitCount())
                    || tripHandle.getDestination() == TripDestination.KIN
                            && findKin(home, npcLineageStruct, startDay) == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
                continue;

            choiceScratch.add(i);
        }

        return choiceScratch.isEmpty() ? EngineSetting.INDEX_NOT_FOUND : choiceScratch.getInt(npcLifeBranch.drawIndex(
                lineIdentity, EntitySetting.NPC_TRIP_WHO_SALT, period, choiceScratch.size()));
    }

    boolean isYoung(int home, NpcLineageStruct npcLineageStruct, double day) {
        return resolveAgeYears(npcLineageStruct, day) < npcHouseholdBranch.resolveRace(home).getAdultYears();
    }

    private float resolveAgeYears(NpcLineageStruct npcLineageStruct, double day) {
        return (float) ((day - npcLineageStruct.getBirthDay()) / clockManager.getDaysPerYear());
    }

    private int findKin(int home, NpcLineageStruct npcLineageStruct, long day) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();

        npcHouseholdBranch.readBackstory(home, npcLineageStruct);

        int kin = npcPlaceTableStruct.find(npcLineageStruct.getOriginIdentity());

        return kin != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE && kin != home
                && npcPlaceTableStruct.getTownCell(kin) == npcPlaceTableStruct.getTownCell(home)
                && npcPlaceBranch.measureBlocks(
                        worldHandle, kin, npcPlaceTableStruct.getAnchorX(home), npcPlaceTableStruct.getAnchorZ(home))
                                <= EntitySetting.NPC_TRIP_KIN_BLOCKS
                && !npcHouseholdBranch.isVacant(kin, day) ? kin : EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
    }

    private int[] drawLodgings(
            int home,
            TripHandle tripHandle,
            NpcRouteStruct npcRouteStruct,
            int towns,
            long day,
            long lineIdentity,
            long period) {

        int[] stops = new int[towns * EntitySetting.NPC_TRIP_LEGS_PER_TOWN];

        for (int town = 1; town <= towns; town++) {

            int lodging = drawLodging(tripHandle, npcRouteStruct.getTown(town), day, lineIdentity, period);

            if (lodging == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
                return null;

            stops[town - 1] = lodging;

            if (town < towns)
                stops[stops.length - 1 - town] = lodging;
        }

        stops[stops.length - 1] = home;

        return stops;
    }

    private int drawLodging(
            TripHandle tripHandle,
            LayoutPlanStruct layoutPlanStruct,
            long day,
            long lineIdentity,
            long period) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        IntArrayList planPlaces = npcPlaceBranch.resolvePlanPlaces(worldHandle, layoutPlanStruct);

        for (NpcPlaceKind lodging : tripHandle.getLodgings()) {

            choiceScratch.clear();

            for (int i = 0; i < planPlaces.size(); i++)
                if (npcPlaceTableStruct.getKind(planPlaces.getInt(i)) == lodging)
                    choiceScratch.add(planPlaces.getInt(i));

            if (choiceScratch.isEmpty())
                continue;

            int place = choiceScratch.getInt(npcLifeBranch.drawIndex(
                    lineIdentity, EntitySetting.NPC_TRIP_LODGING_SALT, period, choiceScratch.size()));

            if (lodging != NpcPlaceKind.HOME || !npcHouseholdBranch.isVacant(place, day))
                return place;
        }

        return EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
    }

    // Schedule \\

    private boolean schedule(NpcTripStruct npcTripStruct, long startDay, int nights, long lineIdentity) {

        int windowsPerDay = npcRoutineBranch.resolveWindowsPerDay();
        int windowsPerSlot = NpcRoutineBranch.resolveWindowsPerSlot();
        int firstSlot = Math.round((float) windowsPerDay / windowsPerSlot * EntitySetting.NPC_TRIP_SET_OUT_DAY_SHARE);
        int legs = npcTripStruct.getLegCount();

        for (int leg = 0; leg < legs; leg++) {

            long day = startDay + leg + (leg << 1 < legs ? 0 : nights - 1);
            long setOut = day * windowsPerDay + (long) windowsPerSlot * (firstSlot + npcLifeBranch.drawIndex(
                    lineIdentity, EntitySetting.NPC_TRIP_SET_OUT_SALT, day, EntitySetting.NPC_TRIP_SET_OUT_SLOTS));
            long depart = setOut + resolveWalkWindows(npcTripStruct, leg, false);
            long arrive = depart + resolveRoadWindows(npcTripStruct, leg);

            if (arrive - depart > windowsPerDay * EntitySetting.NPC_TRIP_ROAD_DAY_SHARE)
                return false;

            npcTripStruct.setLeg(leg, setOut, depart, arrive, npcRoutineBranch.resolveSlotEnd(
                    arrive + resolveWalkWindows(npcTripStruct, leg, true) - 1));
        }

        return true;
    }

    private long resolveRoadWindows(NpcTripStruct npcTripStruct, int leg) {

        if (npcTripStruct.getRoute() == null)
            return 0L;

        return (long) Math.ceil(npcTripStruct.getRoute().getRoad(npcTripStruct.getRoadIndex(leg)).getLength()
                / (EntitySetting.DEFAULT_WALK_SPEED * EntitySetting.NPC_ROAM_PACE_SHARE)
                / npcRoutineBranch.resolveWindowSeconds());
    }

    private long resolveWalkWindows(NpcTripStruct npcTripStruct, int leg, boolean arriving) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        int stop = npcTripStruct.getStop(leg);
        int from = leg == 0 ? npcTripStruct.getHome() : npcTripStruct.getStop(leg - 1);
        double blocks;

        if (npcTripStruct.getRoute() != null) {

            LayoutPlanStruct layoutPlanStruct = sampleRoad(npcTripStruct, leg, arriving ? 1f : 0f);
            int place = arriving ? stop : from;

            blocks = npcFrameBranch.measureBlocks(
                    worldHandle, layoutPlanStruct.getReferenceX(), layoutPlanStruct.getReferenceZ(), roadX, roadZ,
                    npcPlaceTableStruct.getAnchorX(place), npcPlaceTableStruct.getAnchorZ(place));
        }
        else if (arriving)
            return 0L;
        else
            blocks = npcPlaceBranch.measureBlocks(
                    worldHandle, stop, npcPlaceTableStruct.getAnchorX(from), npcPlaceTableStruct.getAnchorZ(from));

        return Math.clamp((long) Math.ceil(blocks * EntitySetting.NPC_JOURNEY_BEND_SCALE
                / EntitySetting.DEFAULT_WALK_SPEED / npcRoutineBranch.resolveWindowSeconds()),
                1L, NpcRoutineBranch.resolveWindowsPerSlot());
    }

    private long resolveWindow(NpcTripStruct npcTripStruct, double day) {
        return (long) Math.floor((day * npcLifeBranch.resolveSecondsPerDay() + npcTripStruct.getLeadSeconds())
                / npcRoutineBranch.resolveWindowSeconds());
    }

    // Places \\

    void visit(int place, double day, NpcHouseholdStruct npcHouseholdStruct) {

        long cell = npcPlaceBranch.getPlaces().getTownCell(place);

        if (cell == WorldSetting.SETTLEMENT_CELL_NONE)
            return;

        ObjectArrayList<NpcTripStruct> trips = resolveCrossing(cell, resolvePeriod(day)).getTrips();

        for (int i = 0; i < trips.size(); i++) {

            NpcTripStruct npcTripStruct = trips.get(i);
            long window = resolveWindow(npcTripStruct, day);

            if (npcTripStruct.getHome() == place)
                sendOff(npcTripStruct, window, npcHouseholdStruct);
            else if (npcTripStruct.findStop(window) == place && day < npcTripStruct.getLineage().getDeathDay()
                    && npcHouseholdStruct.getCount() < EntitySetting.NPC_HOUSEHOLD_MAX) {
                npcHouseholdStruct.add(npcTripStruct.getLineage(), NpcHouseholdRole.VISITOR);
                npcHouseholdStruct.setTrip(npcHouseholdStruct.getCount() - 1, npcTripStruct);
            }
        }
    }

    private static void sendOff(NpcTripStruct npcTripStruct, long window, NpcHouseholdStruct npcHouseholdStruct) {

        int member = npcHouseholdStruct.find(npcTripStruct.getIdentity());

        if (member == EngineSetting.INDEX_NOT_FOUND)
            return;

        if (npcTripStruct.isAway(window))
            npcHouseholdStruct.remove(member);
        else
            npcHouseholdStruct.setTrip(member, npcTripStruct);
    }

    // Road \\

    void collectTravellers(EntityInstance entityInstance, double day, ObjectArrayList<NpcTripStruct> out) {

        double reach = EntitySetting.NPC_ROAM_SPAWN_BLOCKS;

        npcHouseholdBranch.prepare(entityInstance.getWorldHandle());
        npcFrameBranch.locate(entityInstance);

        double x = npcFrameBranch.getLocatedX();
        double z = npcFrameBranch.getLocatedZ();

        out.clear();
        settlementManager.collectLayouts(worldHandle, x - reach, z - reach, x + reach, z + reach, layoutScratch);

        for (int i = 0; i < layoutScratch.size(); i++) {

            NpcCrossingStruct npcCrossingStruct = resolveCrossing(
                    settlementManager.findTownCell(layoutScratch.get(i)), resolvePeriod(day));

            if (npcCrossingStruct.isGathered())
                collectOnRoad(npcCrossingStruct.getTrips(), day, x, z, reach, out);
        }
    }

    private void collectOnRoad(
            ObjectArrayList<NpcTripStruct> trips,
            double day,
            double x,
            double z,
            double reach,
            ObjectArrayList<NpcTripStruct> out) {
        for (int i = 0; i < trips.size(); i++) {

            NpcTripStruct npcTripStruct = trips.get(i);
            long window = resolveWindow(npcTripStruct, day);

            if (!npcTripStruct.isOnRoad(window) || day >= npcTripStruct.getLineage().getDeathDay())
                continue;

            LayoutPlanStruct layoutPlanStruct = sampleRoad(npcTripStruct, window);

            if (npcFrameBranch.measureBlocks(
                    worldHandle, layoutPlanStruct.getReferenceX(), layoutPlanStruct.getReferenceZ(), roadX, roadZ, x,
                    z) <= reach)
                out.add(npcTripStruct);
        }
    }

    boolean isOnRoad(int resident, double day) {

        NpcTripStruct npcTripStruct = npcTableStruct.getTrip(resident);

        return npcTripStruct != null && npcTripStruct.isOnRoad(resolveWindow(npcTripStruct, day));
    }

    boolean resolveStand(EntityInstance entityInstance, NpcTripStruct npcTripStruct, double day, Vector3 out) {
        return standOnRoad(
                entityInstance.getWorldPositionStruct().getChunkCoordinate(), npcTripStruct,
                resolveWindow(npcTripStruct, day), out);
    }

    boolean resolvePost(int resident, long window, Vector3 out) {
        return standOnRoad(
                npcTableStruct.getHomeChunkCoordinate(resident), npcTableStruct.getTrip(resident), window, out);
    }

    void resolveGate(long chunkCoordinate, NpcTripStruct npcTripStruct, int leg, boolean arriving, Vector3 out) {
        toFrame(chunkCoordinate, sampleRoad(npcTripStruct, leg, arriving ? 1f : 0f), out);
    }

    private boolean standOnRoad(long chunkCoordinate, NpcTripStruct npcTripStruct, long window, Vector3 out) {

        toFrame(chunkCoordinate, sampleRoad(npcTripStruct, window), out);

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(
                npcFrameBranch.settleChunk(worldHandle, chunkCoordinate, footScratch.set(out)));

        if (chunkInstance == null || !chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA))
            return false;

        int feet = findFeet(chunkInstance, (int) footScratch.x, Math.round(footScratch.y), (int) footScratch.z);

        out.set((float) Math.floor(out.x) + EngineSetting.HALF, feet, (float) Math.floor(out.z) + EngineSetting.HALF);

        return feet != EngineSetting.INDEX_NOT_FOUND;
    }

    private int findFeet(ChunkInstance chunkInstance, int blockX, int blockY, int blockZ) {

        for (int y = blockY + EntitySetting.NPC_TRIP_FEET_BLOCKS; y >= blockY - EntitySetting.NPC_TRIP_FEET_BLOCKS; y--)
            if (isOpen(chunkInstance, blockX, y, blockZ) && !isOpen(chunkInstance, blockX, y - 1, blockZ))
                return y;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean isOpen(ChunkInstance chunkInstance, int blockX, int blockY, int blockZ) {

        BlockHandle blockHandle = LiquidColumnUtility.getBlockAt(chunkInstance, blockManager, blockX, blockY, blockZ);

        return blockHandle == null || blockHandle.getGeometry() == DynamicGeometryType.NONE;
    }

    private void toFrame(long chunkCoordinate, LayoutPlanStruct layoutPlanStruct, Vector3 out) {
        npcFrameBranch.toFrame(
                worldHandle, chunkCoordinate, layoutPlanStruct.getReferenceX(), layoutPlanStruct.getReferenceZ(),
                roadX, roadQueryStruct.getSurfaceY() + 1f, roadZ, out);
    }

    private LayoutPlanStruct sampleRoad(NpcTripStruct npcTripStruct, long window) {

        int leg = npcTripStruct.findLeg(window);
        long depart = npcTripStruct.getDepartWindow(leg);

        return sampleRoad(npcTripStruct, leg, Math.clamp(
                (float) (window - depart) / (npcTripStruct.getArriveWindow(leg) - depart), 0f, 1f));
    }

    private LayoutPlanStruct sampleRoad(NpcTripStruct npcTripStruct, int leg, float share) {

        NpcRouteStruct npcRouteStruct = npcTripStruct.getRoute();
        int road = npcTripStruct.getRoadIndex(leg);
        RoadPathStruct roadPathStruct = npcRouteStruct.getRoad(road);
        boolean forward = npcTripStruct.isForward(leg);
        double aside = forward ? EntitySetting.NPC_TRIP_ASIDE_BLOCKS : -EntitySetting.NPC_TRIP_ASIDE_BLOCKS;

        RoadPathUtility.sampleAlong(
                roadPathStruct, roadPathStruct.getLength() * (forward ? share : 1f - share), roadQueryStruct);

        this.roadX = roadQueryStruct.getCenterX() - roadQueryStruct.getHeadingZ() * aside;
        this.roadZ = roadQueryStruct.getCenterZ() + roadQueryStruct.getHeadingX() * aside;

        return npcRouteStruct.getRoadTown(road);
    }
}

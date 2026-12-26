package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityUse;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcSpotStruct;
import application.bootstrap.entitypipeline.npc.NpcStationStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.pathfindingmanager.PathfindingManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcSpotBranch extends BranchPackage {

    /*
     * Gives everybody whose day has them at a place a spot of their own there, for NpcJourneyBranch, so nobody stands,
     * sits or lies where another does. A home, a workplace, an inn or a commons is shared out once for each activity
     * slot, to everybody whose stations have them there at any time in it: PathfindingManager lists the ground about
     * its floors once for all of them, and they choose in turn, those by a thing first and by identity among
     * themselves, each the free column nearest to where it makes for, or nearest to a column drawn for it where the
     * place has no floor of its own. A thing that is sat or lain on takes as many as it serves, side by side, and
     * whoever is left over goes without. Those who wander part what is left among them, so no two ever make for the
     * same column. It all follows from who is there and the ground alone, so it comes out the same whoever looks.
     * Whoever lives at no place keeps its own spot, and the others leave it that. A place is not shared out until
     * everybody who could be there is in the world, unless nobody is near enough to see: then it is done with whoever
     * is, and isSettledWhole() says once that can be put right. The slots shared out last are kept in a bounded cache.
     */

    // Internal
    private NpcManager npcManager;
    private NpcTableStruct npcTableStruct;
    private PathfindingManager pathfindingManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;
    private NpcPossessionBranch npcPossessionBranch;
    private NpcRoutineBranch npcRoutineBranch;

    // Spots
    private Long2ObjectLinkedOpenHashMap<NpcSpotStruct> key2Spot;
    private ObjectArrayList<NpcSpotStruct> spotPool;

    // Scratch
    private NpcStationStruct npcStationStruct;
    private LongArrayList starts;
    private LongArrayList outsideColumns;
    private IntArrayList claims;
    private Vector3 aimScratch;
    private Vector3 columnScratch;

    // Internal \\

    @Override
    protected void create() {

        // Spots
        this.key2Spot = new Long2ObjectLinkedOpenHashMap<>();
        this.spotPool = new ObjectArrayList<>();

        // Scratch
        this.npcStationStruct = new NpcStationStruct();
        this.starts = new LongArrayList();
        this.outsideColumns = new LongArrayList();
        this.claims = new IntArrayList();
        this.aimScratch = new Vector3();
        this.columnScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.npcTableStruct = npcManager.getResidents();
        this.pathfindingManager = get(PathfindingManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
        this.npcPossessionBranch = get(NpcPossessionBranch.class);
        this.npcRoutineBranch = get(NpcRoutineBranch.class);
    }

    // Management \\

    void forget() {

        spotPool.addAll(key2Spot.values());
        key2Spot.clear();

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            npcTableStruct.getJourney(npcTableStruct.get(i)).forgetVisited();
    }

    // Settle \\

    boolean settle(int resident, NpcStationStruct npcStationStruct, boolean seen) {

        NpcSpotStruct npcSpotStruct = resolveSpots(
                resident, npcStationStruct.getPlace(), npcStationStruct.getStartWindow(), seen);

        if (npcSpotStruct == null)
            return false;

        int row = npcSpotStruct.findRow(resolveIdentity(resident), npcStationStruct.getStartWindow());

        if (row == EntitySetting.NPC_SPOT_NONE) {
            key2Spot.remove(resolveKey(npcStationStruct.getPlace(), npcStationStruct.getStartWindow()));
            spotPool.add(npcSpotStruct);
            return false;
        }

        if (npcStationStruct.getCarriedEntry() != EntitySetting.NPC_LEDGER_HOLDER_NONE
                && !settleFetch(resident, npcStationStruct))
            return false;

        boolean grounded = !npcSpotStruct.getColumns().isEmpty();

        npcStationStruct.settle(grounded, npcSpotStruct.isWhole());

        if (npcStationStruct.usesThing(ActivityUse.ON))
            settleSeat(resident, npcStationStruct, npcSpotStruct.getSeat(row));

        if (!grounded)
            npcStationStruct.getPost().set(npcStationStruct.getAim());
        else if (npcStationStruct.isWandering())
            settleWander(resident, npcStationStruct, npcSpotStruct, npcSpotStruct.getSpot(row));
        else
            toHomeFrame(resident, npcSpotStruct,
                    toPoint(npcSpotStruct.getColumns().getLong(npcSpotStruct.getSpot(row)),
                            npcStationStruct.getPost()));

        return true;
    }

    private void settleSeat(int resident, NpcStationStruct npcStationStruct, int seat) {
        if (seat == EntitySetting.NPC_SPOT_NONE)
            npcStationStruct.leaveThing();
        else
            npcPossessionBranch.takeSeat(
                    resident, npcStationStruct.getThingEntry(), seat, npcStationStruct.getActivityHandle().isAsleep(),
                    npcStationStruct.getThing());
    }

    private void settleWander(
            int resident,
            NpcStationStruct npcStationStruct,
            NpcSpotStruct npcSpotStruct,
            int wanderer) {

        LongArrayList freeColumns = npcSpotStruct.getFreeColumns();
        LongArrayList wandered = npcStationStruct.getColumns();
        int step = npcSpotStruct.getWandererCount();
        int first = wanderer % freeColumns.size();
        Vector3 origin = npcStationStruct.getOrigin();
        int reach = npcStationStruct.getWanderBlocks();

        for (int i = first; i < freeColumns.size(); i += step) {

            Vector3 point = toHomeFrame(resident, npcSpotStruct, toPoint(freeColumns.getLong(i), columnScratch));
            float x = point.x - origin.x;
            float z = point.z - origin.z;

            if (x * x + z * z <= reach * reach)
                wandered.add(toColumn(point));
        }

        if (wandered.isEmpty())
            wandered.add(toColumn(toHomeFrame(
                    resident, npcSpotStruct, toPoint(freeColumns.getLong(first), columnScratch))));
    }

    private boolean settleFetch(int resident, NpcStationStruct npcStationStruct) {

        NpcSpotStruct npcSpotStruct = resolveSpots(
                resident, npcRoutineBranch.resolveHomePlace(resident), npcStationStruct.getStartWindow(), false);

        if (npcSpotStruct == null)
            return false;

        LongArrayList columns = npcSpotStruct.getColumns();

        npcStationStruct.getFetch().set(npcStationStruct.getThing());

        if (columns.isEmpty())
            return true;

        toPlaceFrame(resident, npcSpotStruct.getFrameChunkCoordinate(), aimScratch.set(npcStationStruct.getThing()));
        toHomeFrame(resident, npcSpotStruct,
                toPoint(columns.getLong(findNearest(columns, aimScratch)), npcStationStruct.getFetch()));

        return true;
    }

    boolean isSettledWhole(int resident, NpcStationStruct npcStationStruct) {
        return npcStationStruct.isWhole() || npcStationStruct.getPlace() == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE
                || !isWhole(npcTableStruct.getEntityInstance(resident).getWorldHandle(), npcStationStruct.getPlace());
    }

    // Share \\

    private NpcSpotStruct resolveSpots(int resident, int place, long window, boolean seen) {

        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();
        long slotStart = npcRoutineBranch.resolveSlotStart(window);
        long key = resolveKey(place, window);
        NpcSpotStruct npcSpotStruct = key2Spot.getAndMoveToLast(key);

        if (npcSpotStruct != null && npcSpotStruct.holds(slotStart)
                && (npcSpotStruct.isWhole() || !seen && !isWhole(worldHandle, place)))
            return npcSpotStruct;

        boolean whole = isWhole(worldHandle, place);

        if (seen && !whole)
            return null;

        if (npcSpotStruct == null) {
            npcSpotStruct = acquireSpots();
            key2Spot.putAndMoveToLast(key, npcSpotStruct);
        }

        if (share(worldHandle, place, slotStart, whole, npcSpotStruct))
            return npcSpotStruct;

        key2Spot.remove(key);
        spotPool.add(npcSpotStruct);

        return null;
    }

    private NpcSpotStruct acquireSpots() {

        if (!spotPool.isEmpty())
            return spotPool.pop();

        if (key2Spot.size() >= EntitySetting.NPC_SPOT_CACHE_MAX)
            return key2Spot.removeFirst();

        return new NpcSpotStruct();
    }

    private long resolveKey(int place, long window) {
        return ((long) place << 1) | (npcRoutineBranch.resolveSlot(window) & 1L);
    }

    private boolean isWhole(WorldHandle worldHandle, int place) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        IntArrayList near = npcHouseholdBranch.resolveNear(place);

        if (npcManager.isAwaited(place))
            return false;

        for (int i = 0; i < near.size(); i++)
            if (npcPlaceTableStruct.getKind(near.getInt(i)) != NpcPlaceKind.SITE
                    && npcRoutineBranch.isWithinVisit(worldHandle, near.getInt(i), place)
                    && npcManager.isAwaited(near.getInt(i)))
                return false;

        return true;
    }

    private boolean share(
            WorldHandle worldHandle,
            int place,
            long slotStart,
            boolean whole,
            NpcSpotStruct npcSpotStruct) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        long frameChunkCoordinate = Coordinate2Long.pack(
                (int) Math.floorDiv(npcPlaceTableStruct.getAnchorX(place), (long) EngineSetting.CHUNK_SIZE),
                (int) Math.floorDiv(npcPlaceTableStruct.getAnchorZ(place), (long) EngineSetting.CHUNK_SIZE));

        npcSpotStruct.begin(slotStart, frameChunkCoordinate, whole);

        float height = gather(place, npcSpotStruct);

        collectStarts(worldHandle, place, frameChunkCoordinate);

        if (!pathfindingManager.collectGround(
                worldHandle, height, frameChunkCoordinate, starts, EntitySetting.NPC_JOURNEY_POST_REACH_BLOCKS,
                npcSpotStruct.getColumns()))
            return false;

        if (npcSpotStruct.getColumns().size() < npcSpotStruct.getRowCount()
                && !openOut(worldHandle, height, npcSpotStruct))
            return false;

        if (!npcSpotStruct.getColumns().isEmpty())
            choose(place, npcSpotStruct, npcPlaceTableStruct.getConstruct(place).getFloorCellCount() == 0);

        return true;
    }

    private void collectStarts(WorldHandle worldHandle, int place, long frameChunkCoordinate) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        ConstructHandle constructHandle = npcPlaceTableStruct.getConstruct(place);
        int turns = npcPlaceTableStruct.getTurns(place);
        float anchorX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, npcPlaceTableStruct.getAnchorX(place),
                (long) Coordinate2Long.unpackX(frameChunkCoordinate) * EngineSetting.CHUNK_SIZE);
        float anchorY = npcPlaceTableStruct.getAnchorY(place);
        float anchorZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, npcPlaceTableStruct.getAnchorZ(place),
                (long) Coordinate2Long.unpackY(frameChunkCoordinate) * EngineSetting.CHUNK_SIZE);

        starts.clear();

        for (int i = 0; i < constructHandle.getFloorCellCount(); i++) {

            int cellX = constructHandle.getFloorCellX(i);
            int cellZ = constructHandle.getFloorCellZ(i);

            starts.add(PathfindingManager.toStart(
                    anchorX + ConstructPlacementUtility.rotateX(cellX, cellZ, turns),
                    anchorY + constructHandle.getFloorCellY(i),
                    anchorZ + ConstructPlacementUtility.rotateZ(cellX, cellZ, turns)));
        }

        if (starts.isEmpty())
            starts.add(PathfindingManager.toStart(anchorX, anchorY, anchorZ));
    }

    private boolean openOut(WorldHandle worldHandle, float height, NpcSpotStruct npcSpotStruct) {

        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        int layer = Coordinate3Long.unpackY(starts.getLong(0));

        for (int i = 0; i < starts.size(); i++) {

            long start = starts.getLong(i);

            minX = Math.min(minX, Coordinate3Long.unpackX(start));
            minZ = Math.min(minZ, Coordinate3Long.unpackZ(start));
            maxX = Math.max(maxX, Coordinate3Long.unpackX(start));
            maxZ = Math.max(maxZ, Coordinate3Long.unpackZ(start));
        }

        int apart = EntitySetting.NPC_SPOT_OUTSIDE_BLOCKS;
        LongArrayList columns = npcSpotStruct.getColumns();

        starts.clear();
        starts.add(Coordinate3Long.pack(minX - apart, layer, (minZ + maxZ) >> 1));
        starts.add(Coordinate3Long.pack(maxX + apart, layer, (minZ + maxZ) >> 1));
        starts.add(Coordinate3Long.pack((minX + maxX) >> 1, layer, minZ - apart));
        starts.add(Coordinate3Long.pack((minX + maxX) >> 1, layer, maxZ + apart));

        if (!pathfindingManager.collectGround(
                worldHandle, height, npcSpotStruct.getFrameChunkCoordinate(), starts,
                EntitySetting.NPC_JOURNEY_POST_REACH_BLOCKS, outsideColumns))
            return false;

        for (int i = 0; i < outsideColumns.size(); i++)
            if (!columns.contains(outsideColumns.getLong(i)))
                columns.add(outsideColumns.getLong(i));

        return true;
    }

    // Gather \\

    private float gather(int place, NpcSpotStruct npcSpotStruct) {

        float height = 0f;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.isRoaming(resident))
                continue;

            EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

            if (npcTableStruct.getHomeIdentity(resident) == ProgressionSetting.IDENTITY_NONE)
                gatherLoner(resident, npcSpotStruct);
            else if (npcRoutineBranch.isKeptAt(resident, place)
                    && gatherStations(resident, place, npcSpotStruct))
                height = Math.max(height, entityInstance.getSize().y);
        }

        return height;
    }

    private void gatherLoner(int resident, NpcSpotStruct npcSpotStruct) {

        toPlaceFrame(resident, npcSpotStruct.getFrameChunkCoordinate(), aimScratch.set(
                npcTableStruct.getHomeX(resident), npcTableStruct.getHomeY(resident),
                npcTableStruct.getHomeZ(resident)));

        if (Math.abs(aimScratch.x) <= EntitySetting.NPC_SPOT_LONER_REACH_BLOCKS
                && Math.abs(aimScratch.z) <= EntitySetting.NPC_SPOT_LONER_REACH_BLOCKS)
            npcSpotStruct.add(
                    resolveIdentity(resident), 0L, EntitySetting.NPC_SPOT_ORDER_LONER,
                    EntitySetting.NPC_LEDGER_HOLDER_NONE, aimScratch.x, aimScratch.y, aimScratch.z);
    }

    private boolean gatherStations(int resident, int place, NpcSpotStruct npcSpotStruct) {

        long window = npcSpotStruct.getSlotStart();
        long end = npcRoutineBranch.resolveSlotEnd(window);
        boolean gathered = false;

        while (window < end && npcRoutineBranch.resolveStation(resident, window, npcStationStruct)) {

            window = npcStationStruct.getEndWindow();

            if (npcStationStruct.getPlace() != place)
                continue;

            toPlaceFrame(
                    resident, npcSpotStruct.getFrameChunkCoordinate(), aimScratch.set(npcStationStruct.getAim()));
            npcSpotStruct.add(
                    resolveIdentity(resident), npcStationStruct.getStartWindow(), resolveOrder(npcStationStruct),
                    npcStationStruct.getThingEntry(), aimScratch.x, aimScratch.y, aimScratch.z);
            gathered = true;
        }

        return gathered;
    }

    private static int resolveOrder(NpcStationStruct npcStationStruct) {

        if (npcStationStruct.usesThing(ActivityUse.ON))
            return EntitySetting.NPC_SPOT_ORDER_SEATED;

        if (npcStationStruct.usesThing(ActivityUse.BESIDE))
            return EntitySetting.NPC_SPOT_ORDER_BESIDE;

        return npcStationStruct.isWandering()
                ? EntitySetting.NPC_SPOT_ORDER_WANDERING : EntitySetting.NPC_SPOT_ORDER_STANDING;
    }

    // Choose \\

    private void choose(int place, NpcSpotStruct npcSpotStruct, boolean drawn) {

        LongArrayList columns = npcSpotStruct.getColumns();

        claims.clear();
        claims.size(columns.size());

        for (int row = 0; row < npcSpotStruct.getRowCount(); row++) {

            Vector3 aim = npcSpotStruct.getAim(row, aimScratch);

            switch (npcSpotStruct.getOrder(row)) {
                case EntitySetting.NPC_SPOT_ORDER_LONER -> claimLoner(columns, aim);
                case EntitySetting.NPC_SPOT_ORDER_SEATED -> chooseSeat(place, npcSpotStruct, row, aim);
                case EntitySetting.NPC_SPOT_ORDER_WANDERING -> npcSpotStruct.giveWander(row);
                default -> {

                    if (drawn)
                        toPoint(columns.getLong(npcLifeBranch.drawIndex(
                                npcSpotStruct.getIdentity(row), EntitySetting.NPC_JOURNEY_SPREAD_SALT,
                                npcSpotStruct.getSlotStart(), columns.size())), aim);

                    npcSpotStruct.give(row, claim(columns, aim), EntitySetting.NPC_SPOT_NONE);
                }
            }
        }

        for (int i = 0; i < columns.size(); i++)
            if (claims.getInt(i) == 0)
                npcSpotStruct.getFreeColumns().add(columns.getLong(i));

        if (npcSpotStruct.getFreeColumns().isEmpty())
            npcSpotStruct.getFreeColumns().addAll(columns);
    }

    private void claimLoner(LongArrayList columns, Vector3 aim) {

        int nearest = findNearest(columns, aim);

        if (resolveColumnBlocks(columns.getLong(nearest), aim) <= EntitySetting.NPC_SPOT_LONER_STAND_BLOCKS)
            claims.set(nearest, claims.getInt(nearest) + 1);
    }

    private void chooseSeat(int place, NpcSpotStruct npcSpotStruct, int row, Vector3 aim) {

        LongArrayList columns = npcSpotStruct.getColumns();
        int entry = npcSpotStruct.getEntry(row);
        int seat = 0;

        for (int before = 0; before < row; before++)
            if (npcSpotStruct.getOrder(before) == EntitySetting.NPC_SPOT_ORDER_SEATED
                    && npcSpotStruct.getEntry(before) == entry
                    && npcSpotStruct.getIdentity(before) != npcSpotStruct.getIdentity(row)
                    && npcSpotStruct.getSeat(before) == seat)
                seat++;

        if (seat < npcPossessionBranch.resolveSeats(place, entry))
            npcSpotStruct.give(row, findNearest(columns, aim), seat);
        else
            npcSpotStruct.give(row, claim(columns, aim), EntitySetting.NPC_SPOT_NONE);
    }

    private int claim(LongArrayList columns, Vector3 aim) {

        int chosen = 0;
        float nearest = Float.POSITIVE_INFINITY;

        for (int i = 0; i < columns.size(); i++) {

            float blocks = resolveColumnBlocks(columns.getLong(i), aim);

            if (claims.getInt(i) < claims.getInt(chosen)
                    || claims.getInt(i) == claims.getInt(chosen) && blocks < nearest) {
                chosen = i;
                nearest = blocks;
            }
        }

        claims.set(chosen, claims.getInt(chosen) + 1);

        return chosen;
    }

    // Column \\

    static int findNearest(LongArrayList columns, Vector3 aim) {

        int chosen = 0;
        float nearest = Float.POSITIVE_INFINITY;

        for (int i = 0; i < columns.size(); i++) {

            float blocks = resolveColumnBlocks(columns.getLong(i), aim);

            if (blocks < nearest) {
                chosen = i;
                nearest = blocks;
            }
        }

        return chosen;
    }

    private static float resolveColumnBlocks(long column, Vector3 aim) {

        float x = Coordinate3Long.unpackX(column) + EntitySetting.PATH_COLUMN_CENTER - aim.x;
        float y = Coordinate3Long.unpackY(column) * GeometrySetting.SUB_BLOCK_SIZE - aim.y;
        float z = Coordinate3Long.unpackZ(column) + EntitySetting.PATH_COLUMN_CENTER - aim.z;

        return (float) Math.sqrt(x * x + y * y * EntitySetting.NPC_JOURNEY_FLOOR_WEIGHT + z * z);
    }

    static Vector3 toPoint(long column, Vector3 out) {
        return out.set(
                Coordinate3Long.unpackX(column) + EntitySetting.PATH_COLUMN_CENTER,
                Coordinate3Long.unpackY(column) * GeometrySetting.SUB_BLOCK_SIZE,
                Coordinate3Long.unpackZ(column) + EntitySetting.PATH_COLUMN_CENTER);
    }

    private static long toColumn(Vector3 point) {
        return PathfindingManager.toStart(point.x, point.y, point.z);
    }

    // Frame \\

    private Vector3 toPlaceFrame(int resident, long frameChunkCoordinate, Vector3 point) {
        return shift(resident, frameChunkCoordinate, npcTableStruct.getHomeChunkCoordinate(resident), point);
    }

    private Vector3 toHomeFrame(int resident, NpcSpotStruct npcSpotStruct, Vector3 point) {
        return shift(resident, npcTableStruct.getHomeChunkCoordinate(resident),
                npcSpotStruct.getFrameChunkCoordinate(), point);
    }

    private Vector3 shift(int resident, long toChunkCoordinate, long fromChunkCoordinate, Vector3 point) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                npcTableStruct.getEntityInstance(resident).getWorldHandle(), toChunkCoordinate, fromChunkCoordinate);

        return point.set(
                point.x + Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE,
                point.y,
                point.z + Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE);
    }

    private long resolveIdentity(int resident) {
        return npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();
    }
}

package application.bootstrap.entitypipeline.npcmanager;

import java.util.Arrays;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.npc.NpcCrossingStruct;
import application.bootstrap.entitypipeline.npc.NpcRouteStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectCollection;

class NpcRouteBranch extends BranchPackage {

    /*
     * Which ways people take from town to town, for NpcTripBranch, drawn from the world's seed and the trip period
     * alone. In every period each town sends out NPC_ROUTE_STREAMS streams of travellers, each along one route: from
     * town to town by the roads that join them, up to NPC_ROUTE_TOWNS_MAX away, every next one drawn among the roads
     * out of the last. A town answers for itself who comes through it: resolve() goes back along the roads from it to
     * every town near enough, lays each one's routes and keeps those that touch it, so nobody need ever be followed.
     * That plans the towns and roads the kept routes run by, so it is done on the thread pipeline, and the crossing
     * says when it is laid. The crossings asked for last are kept in a bounded cache.
     */

    // Internal
    private SettlementManager settlementManager;
    private ThreadHandle threadHandle;
    private NpcRouteAsyncContainer npcRouteAsyncContainer;

    // Crossings
    private Long2ObjectLinkedOpenHashMap<NpcCrossingStruct> key2Crossing;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.npcRouteAsyncContainer = create(NpcRouteAsyncContainer.class);

        // Crossings
        this.key2Crossing = new Long2ObjectLinkedOpenHashMap<>();
    }

    @Override
    protected void get() {

        // Internal
        this.settlementManager = get(SettlementManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);
    }

    // Crossings \\

    NpcCrossingStruct resolve(WorldHandle worldHandle, long cell, long period) {

        long key = resolveKey(cell, period);
        NpcCrossingStruct knownNpcCrossingStruct = key2Crossing.getAndMoveToLast(key);

        if (knownNpcCrossingStruct != null && knownNpcCrossingStruct.holds(cell, period))
            return knownNpcCrossingStruct;

        NpcCrossingStruct npcCrossingStruct = new NpcCrossingStruct(cell, period);

        key2Crossing.putAndMoveToLast(key, npcCrossingStruct);

        if (key2Crossing.size() > EntitySetting.NPC_CROSSING_CACHE_MAX)
            key2Crossing.removeFirst();

        executeAsync(threadHandle, () -> find(worldHandle, cell, period, npcCrossingStruct));

        return npcCrossingStruct;
    }

    void forget() {
        key2Crossing.clear();
    }

    private static long resolveKey(long cell, long period) {
        return cell ^ period * EntitySetting.NPC_WINDOW_MIX;
    }

    // Find \\

    private void find(WorldHandle worldHandle, long cell, long period, NpcCrossingStruct npcCrossingStruct) {

        NpcRouteAsyncContainer scratch = npcRouteAsyncContainer.getInstance();

        try {
            gatherTowns(scratch, worldHandle, cell);

            for (int i = 0; i < scratch.towns.size(); i++)
                for (int stream = 0; stream < EntitySetting.NPC_ROUTE_STREAMS; stream++) {

                    NpcRouteStruct npcRouteStruct = lay(
                            scratch, worldHandle, scratch.towns.getLong(i), stream, period, cell);

                    if (npcRouteStruct != null && npcRouteStruct.passes(cell))
                        scratch.routes.add(npcRouteStruct);
                }

            npcCrossingStruct.setRoutes(scratch.routes.toArray(new NpcRouteStruct[0]));
        } finally {
            scratch.reset();
        }
    }

    private void gatherTowns(NpcRouteAsyncContainer scratch, WorldHandle worldHandle, long cell) {

        LongArrayList towns = scratch.towns;
        int first = 0;

        towns.add(cell);

        for (int away = 0; away < EntitySetting.NPC_ROUTE_TOWNS_MAX; away++) {

            int end = towns.size();

            for (int i = first; i < end; i++)
                for (int side = 0; side < WorldSetting.SETTLEMENT_LINK_SIDES; side++) {

                    long next = settlementManager.findNextTown(worldHandle, towns.getLong(i), side);

                    if (next != WorldSetting.SETTLEMENT_CELL_NONE && !towns.contains(next))
                        towns.add(next);
                }

            first = end;
        }
    }

    // Lay \\

    private NpcRouteStruct lay(
            NpcRouteAsyncContainer scratch,
            WorldHandle worldHandle,
            long origin,
            int stream,
            long period,
            long through) {

        long seed = BiomeFieldUtility.hashCell(
                worldHandle.getSeed() ^ EntitySetting.NPC_ROUTE_SALT,
                Coordinate2Long.unpackX(origin) * EntitySetting.NPC_ROUTE_STREAMS + stream,
                Coordinate2Long.unpackY(origin)) ^ period * EntitySetting.NPC_WINDOW_MIX;
        int wanted = 1 + (int) (BiomeFieldUtility.hash01(seed) * EntitySetting.NPC_ROUTE_TOWNS_MAX);
        int legs = 0;
        boolean passing = origin == through;

        scratch.cells[0] = origin;

        while (legs < wanted) {

            int side = drawSide(worldHandle, scratch.cells[legs],
                    legs == 0 ? WorldSetting.SETTLEMENT_CELL_NONE : scratch.cells[legs - 1], seed + legs + 1);

            if (side == EngineSetting.INDEX_NOT_FOUND)
                break;

            scratch.sides[legs] = side;
            scratch.cells[legs + 1] = settlementManager.findNextTown(worldHandle, scratch.cells[legs], side);
            legs++;
            passing |= scratch.cells[legs] == through;
        }

        return passing && legs > 0 ? plan(scratch, worldHandle, stream, legs) : null;
    }

    private int drawSide(WorldHandle worldHandle, long cell, long from, long seed) {

        int count = 0;

        for (int side = 0; side < WorldSetting.SETTLEMENT_LINK_SIDES; side++)
            if (isOpen(worldHandle, cell, from, side))
                count++;

        int chosen = (int) (BiomeFieldUtility.hash01(seed) * count);

        for (int side = 0; side < WorldSetting.SETTLEMENT_LINK_SIDES; side++)
            if (isOpen(worldHandle, cell, from, side) && chosen-- == 0)
                return side;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean isOpen(WorldHandle worldHandle, long cell, long from, int side) {

        long next = settlementManager.findNextTown(worldHandle, cell, side);

        return next != WorldSetting.SETTLEMENT_CELL_NONE && next != from;
    }

    private NpcRouteStruct plan(NpcRouteAsyncContainer scratch, WorldHandle worldHandle, int stream, int legs) {

        LayoutPlanStruct[] towns = new LayoutPlanStruct[legs + 1];
        RoadPathStruct[] roads = new RoadPathStruct[legs];
        boolean[] forward = new boolean[legs];

        towns[0] = settlementManager.getTown(worldHandle, scratch.cells[0]);

        for (int leg = 0; leg < legs; leg++) {

            LayoutPlanStruct roadLayoutPlanStruct = settlementManager.getRoad(
                    worldHandle, scratch.cells[leg], scratch.sides[leg]);

            if (roadLayoutPlanStruct == null)
                return cut(scratch, stream, towns, roads, forward, leg);

            towns[leg + 1] = settlementManager.getTown(worldHandle, scratch.cells[leg + 1]);
            roads[leg] = roadLayoutPlanStruct.getPaths()[0];
            forward[leg] = roadLayoutPlanStruct.getReferenceX() == towns[leg].getReferenceX()
                    && roadLayoutPlanStruct.getReferenceZ() == towns[leg].getReferenceZ();
        }

        return cut(scratch, stream, towns, roads, forward, legs);
    }

    private static NpcRouteStruct cut(
            NpcRouteAsyncContainer scratch,
            int stream,
            LayoutPlanStruct[] towns,
            RoadPathStruct[] roads,
            boolean[] forward,
            int legs) {
        return legs == 0 ? null : new NpcRouteStruct(
                stream,
                Arrays.copyOf(scratch.cells, legs + 1),
                Arrays.copyOf(towns, legs + 1),
                Arrays.copyOf(roads, legs),
                Arrays.copyOf(forward, legs));
    }

    // Accessible \\

    ObjectCollection<NpcCrossingStruct> getCrossings() {
        return key2Crossing.values();
    }
}

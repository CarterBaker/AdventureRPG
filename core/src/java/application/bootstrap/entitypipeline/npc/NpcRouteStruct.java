package application.bootstrap.entitypipeline.npc;

import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import engine.root.StructPackage;

public class NpcRouteStruct extends StructPackage {

    /*
     * One way out of a town along the roads, immutable once NpcRouteBranch has laid it: the stream of the town's
     * travellers that takes it, the settlement cells of the towns on it from the one it sets out from, how each is
     * laid out, and the road each leg takes with whether it is walked the way the road runs.
     */

    // Route
    private final int stream;
    private final long[] cells;
    private final LayoutPlanStruct[] towns;
    private final RoadPathStruct[] roads;
    private final boolean[] forward;

    // Constructor \\

    public NpcRouteStruct(
            int stream,
            long[] cells,
            LayoutPlanStruct[] towns,
            RoadPathStruct[] roads,
            boolean[] forward) {

        // Route
        this.stream = stream;
        this.cells = cells;
        this.towns = towns;
        this.roads = roads;
        this.forward = forward;
    }

    // Accessible \\

    public int getStream() {
        return stream;
    }

    public int getLegCount() {
        return roads.length;
    }

    public LayoutPlanStruct getTown(int index) {
        return towns[index];
    }

    public RoadPathStruct getRoad(int leg) {
        return roads[leg];
    }

    public LayoutPlanStruct getRoadTown(int leg) {
        return towns[forward[leg] ? leg : leg + 1];
    }

    public boolean isForward(int leg) {
        return forward[leg];
    }

    public long getFrom() {
        return cells[0];
    }

    public boolean isFrom(long cell) {
        return cells[0] == cell;
    }

    public boolean passes(long cell) {
        return passes(cell, roads.length);
    }

    public boolean passes(long cell, int legs) {

        for (int i = 0; i <= legs; i++)
            if (cells[i] == cell)
                return true;

        return false;
    }
}

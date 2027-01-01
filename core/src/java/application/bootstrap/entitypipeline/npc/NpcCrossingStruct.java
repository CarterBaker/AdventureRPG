package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.EntitySetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NpcCrossingStruct extends StructPackage {

    /*
     * Everybody who comes and goes at one town in one trip period: the routes that touch it, which NpcRouteBranch lays
     * on the thread pipeline and hands over whole, and once those are known the trips made from it, to it and through
     * it, which NpcTripBranch works out home by home, a few a frame, and which are known once the last home is done.
     */

    // Identity
    private final long cell;
    private final long period;

    // Routes
    private volatile NpcRouteStruct[] routes;

    // Homes
    private IntArrayList homes;
    private int nextHome;

    // Trips
    private final ObjectArrayList<NpcTripStruct> trips;

    // Constructor \\

    public NpcCrossingStruct(long cell, long period) {

        // Identity
        this.cell = cell;
        this.period = period;

        // Trips
        this.trips = new ObjectArrayList<>();
    }

    // Management \\

    public void setRoutes(NpcRouteStruct[] routes) {
        this.routes = routes;
    }

    public void setHomes(IntArrayList homes) {
        this.homes = homes;
    }

    public int takeHome() {
        return nextHome < homes.size() ? homes.getInt(nextHome++) : EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
    }

    // Accessible \\

    public boolean holds(long cell, long period) {
        return this.cell == cell && this.period == period;
    }

    public long getCell() {
        return cell;
    }

    public long getPeriod() {
        return period;
    }

    public boolean isLaid() {
        return routes != null;
    }

    public NpcRouteStruct[] getRoutes() {
        return routes;
    }

    public NpcRouteStruct findRoute(long from, int stream) {

        for (NpcRouteStruct npcRouteStruct : routes)
            if (npcRouteStruct.isFrom(from) && npcRouteStruct.getStream() == stream)
                return npcRouteStruct;

        return null;
    }

    public boolean isListed() {
        return homes != null;
    }

    public boolean isGathered() {
        return homes != null && nextHome == homes.size();
    }

    public ObjectArrayList<NpcTripStruct> getTrips() {
        return trips;
    }
}

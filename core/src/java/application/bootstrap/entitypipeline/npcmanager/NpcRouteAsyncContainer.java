package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.npc.NpcRouteStruct;
import engine.root.AsyncContainerPackage;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NpcRouteAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for finding the routes that touch a town: the towns within reach of it by road, the towns
     * of the route being laid with the side each is left by, and the routes found so far.
     */

    // Towns
    LongArrayList towns;

    // Route
    long[] cells;
    int[] sides;

    // Routes
    ObjectArrayList<NpcRouteStruct> routes;

    // Internal \\

    @Override
    protected void create() {

        // Towns
        this.towns = new LongArrayList();

        // Route
        this.cells = new long[EntitySetting.NPC_ROUTE_TOWNS_MAX + 1];
        this.sides = new int[EntitySetting.NPC_ROUTE_TOWNS_MAX];

        // Routes
        this.routes = new ObjectArrayList<>();
    }

    // Accessible \\

    @Override
    public void reset() {

        towns.clear();
        routes.clear();
    }
}

package application.bootstrap.worldpipeline.layoutmanager;

import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import engine.root.AsyncContainerPackage;

public class LayoutLotAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for fitting one lot: the surface sample the ground
     * under it is read through, and where each point of it stands against a
     * centreline it must keep clear of.
     */

    // Surface
    TerrainSurfaceSampleStruct terrainSurfaceSampleStruct;

    // Query
    RoadQueryStruct roadQueryStruct;

    // Internal \\

    @Override
    protected void create() {

        this.terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        this.roadQueryStruct = new RoadQueryStruct();
    }

    // Accessible \\

    @Override
    public void reset() {
        terrainSurfaceSampleStruct.getBlend().reset();
    }
}

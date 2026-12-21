package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import engine.root.AsyncContainerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructSiteAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for surveying a builder's bench square on the map
     * thread: the square's home, the terrain sample and the settlements and
     * roads reaching the square with what they show at a block, and the
     * footprint of a placed construct.
     */

    // Home
    SurfacePointStruct surfacePointStruct;

    // Surface
    TerrainSurfaceSampleStruct terrainSurfaceSampleStruct;

    // Layouts
    ObjectArrayList<LayoutPlanStruct> layouts;
    LayoutSurfaceStruct layoutSurfaceStruct;

    // Footprint
    int[] footprint;

    // Internal \\

    @Override
    protected void create() {

        this.surfacePointStruct = new SurfacePointStruct();
        this.terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        this.layouts = new ObjectArrayList<>();
        this.layoutSurfaceStruct = new LayoutSurfaceStruct();
        this.footprint = new int[WorldSetting.FOOTPRINT_BOUNDS];
    }

    // Accessible \\

    @Override
    public void reset() {

        terrainSurfaceSampleStruct.getBlend().reset();
        layouts.clear();
    }
}

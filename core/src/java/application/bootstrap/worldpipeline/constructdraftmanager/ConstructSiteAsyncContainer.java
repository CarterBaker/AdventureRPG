package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceStruct;
import application.bootstrap.worldpipeline.util.SurfacePointStruct;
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
    SurfacePointStruct home;

    // Surface
    TerrainSurfaceSampleStruct sample;

    // Layouts
    ObjectArrayList<LayoutPlanStruct> layouts;
    LayoutSurfaceStruct layoutSurface;

    // Footprint — a placed construct's bounds about its anchor
    int[] footprint;

    @Override
    protected void create() {
        this.home = new SurfacePointStruct();
        this.sample = new TerrainSurfaceSampleStruct();
        this.layouts = new ObjectArrayList<>();
        this.layoutSurface = new LayoutSurfaceStruct();
        this.footprint = new int[4];
    }

    @Override
    public void reset() {
        sample.getBlend().reset();
        layouts.clear();
    }
}

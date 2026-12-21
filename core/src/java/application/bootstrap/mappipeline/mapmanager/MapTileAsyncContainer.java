package application.bootstrap.mappipeline.mapmanager;

import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import engine.root.AsyncContainerPackage;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MapTileAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for one map tile: the terrain lattice the tile is
     * sampled on, one sample beyond the tile on every side, and the ground,
     * water cover, water surface, colors and light resolved at every texel, one texel beyond the tile
     * on every side so each inner texel finds its slope, and the settlement
     * and road layouts reaching the tile with the sample each point is read
     * against them through. Filled and read by MapGenerationBranch on the
     * WorldMap pool, so a tile allocates nothing.
     */

    // Lattice
    int samplesPerSide;
    float[] sampleHeights;
    float[] sampleWater;
    float[] sampleWaterSurfaces;
    int[] sampleTopColors;
    int[] sampleSideColors;
    float[] sampleLightX;
    float[] sampleLightZ;

    // Texels
    float[] texelHeights;
    float[] texelWater;
    float[] texelWaterSurfaces;
    int[] texelTopColors;
    int[] texelSideColors;
    float[] texelLightX;
    float[] texelLightZ;

    // Layouts
    ObjectArrayList<LayoutPlanStruct> layouts;
    LayoutSurfaceStruct layoutSurfaceStruct;

    // Surface
    TerrainSurfaceSampleStruct terrainSurfaceSampleStruct;
    Vector3Double direction;

    // Internal \\

    @Override
    protected void create() {

        int sampleCount = MapSetting.MAP_TILE_MAX_SAMPLES_PER_SIDE * MapSetting.MAP_TILE_MAX_SAMPLES_PER_SIDE;
        int texelCount = MapSetting.MAP_TILE_TEXELS_PER_SIDE * MapSetting.MAP_TILE_TEXELS_PER_SIDE;

        this.sampleHeights = new float[sampleCount];
        this.sampleWater = new float[sampleCount];
        this.sampleWaterSurfaces = new float[sampleCount];
        this.sampleTopColors = new int[sampleCount];
        this.sampleSideColors = new int[sampleCount];
        this.sampleLightX = new float[sampleCount];
        this.sampleLightZ = new float[sampleCount];
        this.texelHeights = new float[texelCount];
        this.texelWater = new float[texelCount];
        this.texelWaterSurfaces = new float[texelCount];
        this.texelTopColors = new int[texelCount];
        this.texelSideColors = new int[texelCount];
        this.texelLightX = new float[texelCount];
        this.texelLightZ = new float[texelCount];
        this.layouts = new ObjectArrayList<>();
        this.layoutSurfaceStruct = new LayoutSurfaceStruct();
        this.terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        this.direction = new Vector3Double();
    }

    // Accessible \\

    @Override
    public void reset() {

        terrainSurfaceSampleStruct.getBlend().reset();
        layouts.clear();
    }
}

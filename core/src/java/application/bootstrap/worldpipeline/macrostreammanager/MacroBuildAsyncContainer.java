package application.bootstrap.worldpipeline.macrostreammanager;

import application.bootstrap.geometrypipeline.dynamicgeometry.MacroStandInStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceStruct;
import application.bootstrap.worldpipeline.tree.TreeModelStruct;
import application.bootstrap.worldpipeline.tree.TreeSiteStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import engine.root.AsyncContainerPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MacroBuildAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for one macro build, sized for the finest lattice
     * a tile can take: the ground height, packed top and side colors and open
     * sea and still water flags at every lattice point, the lattice's lowest
     * ground, the canopy its woods raise over it with that canopy's colors,
     * the stand-in shapes its trees are drawn as with the sites they stand on
     * and the crown and lumps each is sized by, or the models of themselves
     * the trees of a tile near the grid are drawn as instead, what settlements and their roads raise
     * over it with their colors, the layouts reaching the tile with the
     * sample each point is read against them through, and the surface sample
     * each point is read through. Filled by MacroBuildBranch,
     * MacroCanopyBranch, MacroTreeBranch and MacroSettlementBranch and read
     * by MacroMeshBranch, so a build allocates nothing once its lists have
     * grown.
     */

    // Lattice
    int cellsPerSide;
    float[] heightBlocks;
    float[] topColors;
    float[] sideColors;
    boolean[] openWater;
    boolean[] stillWater;
    float minHeightBlocks;
    int openWaterCount;

    // Canopy
    float[] canopyHeights;
    float[] canopyTopColors;
    float[] canopySideColors;
    int canopyCount;

    // Stand-Ins
    boolean standIns;
    MacroStandInStruct crownsMacroStandInStruct;
    MacroStandInStruct trunksMacroStandInStruct;
    ObjectArrayList<TreeSiteStruct> sites;
    float[] crown;
    float[] lumps;

    // Tree Models
    boolean treeModels;
    FloatArrayList modelBark;
    FloatArrayList modelLeaves;
    FloatArrayList modelImpostors;
    float[] impostor;
    TreeModelStruct treeModelStruct;

    // Settlements
    float[] constructHeights;
    float[] constructTopColors;
    float[] constructSideColors;
    int constructCount;

    // Layouts
    ObjectArrayList<LayoutPlanStruct> layouts;
    LayoutSurfaceStruct layoutSurfaceStruct;

    // Surface
    TerrainSurfaceSampleStruct terrainSurfaceSampleStruct;
    SurfacePointStruct homeSurfacePointStruct;

    @Override
    protected void create() {

        this.heightBlocks = new float[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.topColors = new float[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.sideColors = new float[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.openWater = new boolean[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.stillWater = new boolean[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.canopyHeights = new float[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.canopyTopColors = new float[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.canopySideColors = new float[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.crownsMacroStandInStruct = new MacroStandInStruct();
        this.trunksMacroStandInStruct = new MacroStandInStruct();
        this.sites = new ObjectArrayList<>();
        this.crown = new float[WorldSetting.TREE_IMPOSTOR_CROWN_FLOATS];
        this.lumps = new float[WorldSetting.TREE_IMPOSTOR_LUMPS_MAX_FLOATS];
        this.modelBark = new FloatArrayList();
        this.modelLeaves = new FloatArrayList();
        this.modelImpostors = new FloatArrayList();
        this.impostor = new float[WorldSetting.TREE_IMPOSTOR_INSTANCE_FLOATS];
        this.treeModelStruct = new TreeModelStruct();
        this.constructHeights = new float[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.constructTopColors = new float[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.constructSideColors = new float[WorldSetting.MACRO_MAX_SAMPLE_COUNT];
        this.layouts = new ObjectArrayList<>();
        this.layoutSurfaceStruct = new LayoutSurfaceStruct();
        this.terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        this.homeSurfacePointStruct = new SurfacePointStruct();
    }

    @Override
    public void reset() {

        terrainSurfaceSampleStruct.getBlend().reset();
        this.openWaterCount = 0;
        this.canopyCount = 0;
        this.constructCount = 0;
        this.layouts.clear();
        crownsMacroStandInStruct.clear();
        trunksMacroStandInStruct.clear();
        sites.clear();
        modelBark.clear();
        modelLeaves.clear();
        modelImpostors.clear();
    }

    // Lattice \\

    int getSamplesPerSide() {
        return cellsPerSide + 1;
    }

    int getSampleCount() {
        return (cellsPerSide + 1) * (cellsPerSide + 1);
    }
}

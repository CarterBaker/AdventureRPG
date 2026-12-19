package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.river.RiverColumnStruct;
import application.bootstrap.worldpipeline.river.RiverGatherStruct;
import application.bootstrap.worldpipeline.util.LatticePointStruct;
import application.bootstrap.worldpipeline.util.SurfacePointStruct;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import application.bootstrap.worldpipeline.util.TerrainFeatureStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.AsyncContainerPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TerrainColumnAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch holding one resolved chunk column. Biome-dependent
     * values are evaluated per macro grid point and interpolated to all block
     * columns, with the tide surface and the corner height grids, shaped and
     * raw, that drive sub-block edge smoothing, slope and shore distance.
     * Each block column carries its ground, dressing, water, the band its
     * caves and sea caves may hollow with how much of each kind of cave it
     * holds and how far the sea is walled off below it, its veins, the
     * lowest cell the tide reaches and the tunnel a cave river hollows
     * through it, with the reaches of river that touch the chunk gathered
     * once and the column a river last shaped. The vein palette holds the surface's
     * veins and those of every cave biome lining the chunk's regions, each
     * with the heights it can reach. The cave and vein lattices are refilled
     * per subchunk. Filled once per chunk by computeColumn() and read by
     * every generateSubChunk() call. Its point is homed on the chunk the
     * column belongs to, so every sample around it resolves where it truly
     * stands, and its sample point serves the single-point samplers.
     */

    boolean hasComputedColumn;
    WorldHandle computedWorldHandle;
    long computedChunkCoordinate;

    // Macro Grid
    BiomeBlendStruct[] macroBlend;
    TerrainFeatureStruct[] macroFeatures;
    float[] macroShapeGridBlocks;
    short[] macroBiomeIDGrid;
    TerrainSurfaceProfileStruct[] macroProfile;
    TerrainSurfaceProfileStruct[] macroInlandProfile;

    // Detail Grid
    float[] detailGridBlocks;
    float[] ridgeGridBlocks;

    // Corner Grid
    float[] cornerHeightBlocks;
    float[] cornerRawHeightBlocks;
    TerrainFeatureStruct terrainFeatureStruct;

    // Per Block Column
    int[] groundHeightBlocks;
    short[] columnTopBlockID;
    short[] columnFillBlockID;
    short[] columnRockBlockID;
    short[] columnTopCoverage;
    boolean[] columnOceanWater;
    int[] columnLakeLevelBlocks;
    byte[] columnFlow;
    byte[] columnGroundMask;
    byte[] columnCapMask;
    TerrainSurfaceProfileStruct[] columnProfile;

    // Per Block Column
    byte[] columnSeaZone;
    int[] columnCaveFloorY;
    int[] columnCaveCeilingY;
    float[] columnCaveTunnels;
    float[] columnCaveCaverns;
    float[] columnCaveNoodles;
    float[] columnCaveBarrier;
    int[] columnSeaCeilingY;
    float[] columnShoreDistanceBlocks;
    float[] columnFaceDistanceBlocks;
    float[] columnOverhangBlocks;
    float[] columnSeaCaves;
    int[] columnTideFloorY;

    // Per Block Column
    int[] columnTunnelFloorY;
    int[] columnTunnelCeilingY;
    int[] columnTunnelLevelY;
    short[] columnTunnelBedBlockID;

    // Rivers
    RiverGatherStruct riverGatherStruct;
    RiverColumnStruct riverColumnStruct;

    // Surface
    SurfacePointStruct surfacePointStruct;
    SurfacePointStruct sampleSurfacePointStruct;

    // Whole Column
    int columnTopBlocks;
    int columnMinGroundHeightBlocks;
    int columnMaxGroundHeightBlocks;
    int carveMinY;
    int carveMaxY;
    float maxCaveTunnels;
    float maxCaveCaverns;
    float maxCaveNoodles;
    boolean hasSeaFeatures;
    int veinMinY;
    int veinMaxY;
    int riverMinY;
    int riverMaxY;

    short biomeID;
    boolean allOceanWater;
    boolean hasTidalColumns;
    boolean allFillBlocksFullGeometry;

    // Vein Palette
    long[] veinSeeds;
    int[] veinSlotMinY;
    int[] veinSlotMaxY;
    int veinCount;
    ObjectArrayList<TerrainCaveProfileStruct> regionProfiles;

    // Lattices
    float[] caveLattice;
    float[] veinLattice;
    LatticePointStruct veinLatticePointStruct;
    boolean[] activeVeins;
    int[] veinSlots;

    // Tide
    int tideSurfaceLevels;

    @Override
    protected void create() {

        this.macroBlend = new BiomeBlendStruct[WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLE_COUNT];
        this.macroFeatures = new TerrainFeatureStruct[WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLE_COUNT];

        for (int i = 0; i < WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLE_COUNT; i++) {
            this.macroBlend[i] = new BiomeBlendStruct();
            this.macroFeatures[i] = new TerrainFeatureStruct();
        }

        this.macroShapeGridBlocks = new float[WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLE_COUNT];
        this.macroBiomeIDGrid = new short[WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLE_COUNT];
        this.macroProfile = new TerrainSurfaceProfileStruct[WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLE_COUNT];
        this.macroInlandProfile = new TerrainSurfaceProfileStruct[WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLE_COUNT];

        this.detailGridBlocks = new float[WorldSetting.TERRAIN_COLUMN_DETAIL_SAMPLE_COUNT];
        this.ridgeGridBlocks = new float[WorldSetting.TERRAIN_COLUMN_DETAIL_SAMPLE_COUNT];

        this.cornerHeightBlocks = new float[WorldSetting.TERRAIN_COLUMN_CORNER_COUNT];
        this.cornerRawHeightBlocks = new float[WorldSetting.TERRAIN_COLUMN_CORNER_COUNT];
        this.terrainFeatureStruct = new TerrainFeatureStruct();

        this.groundHeightBlocks = new int[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnTopBlockID = new short[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnFillBlockID = new short[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnRockBlockID = new short[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnTopCoverage = new short[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnOceanWater = new boolean[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnLakeLevelBlocks = new int[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnFlow = new byte[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnGroundMask = new byte[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnCapMask = new byte[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnProfile = new TerrainSurfaceProfileStruct[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];

        this.columnSeaZone = new byte[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnCaveFloorY = new int[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnCaveCeilingY = new int[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnCaveTunnels = new float[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnCaveCaverns = new float[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnCaveNoodles = new float[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnCaveBarrier = new float[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnSeaCeilingY = new int[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnShoreDistanceBlocks = new float[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnFaceDistanceBlocks = new float[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnOverhangBlocks = new float[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnSeaCaves = new float[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnTideFloorY = new int[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];

        this.columnTunnelFloorY = new int[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnTunnelCeilingY = new int[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnTunnelLevelY = new int[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];
        this.columnTunnelBedBlockID = new short[WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT];

        this.riverGatherStruct = new RiverGatherStruct();
        this.riverColumnStruct = new RiverColumnStruct();
        this.surfacePointStruct = new SurfacePointStruct();
        this.sampleSurfacePointStruct = new SurfacePointStruct();

        this.veinSeeds = new long[WorldSetting.TERRAIN_VEIN_PALETTE_MAX];
        this.veinSlotMinY = new int[WorldSetting.TERRAIN_VEIN_PALETTE_MAX];
        this.veinSlotMaxY = new int[WorldSetting.TERRAIN_VEIN_PALETTE_MAX];
        this.regionProfiles = new ObjectArrayList<>();

        this.caveLattice = new float[WorldSetting.TERRAIN_COLUMN_LATTICE_POINTS * WorldSetting.CAVE_CHANNELS];
        this.veinLattice = new float[WorldSetting.TERRAIN_COLUMN_LATTICE_POINTS * WorldSetting.TERRAIN_VEIN_PALETTE_MAX
                * WorldSetting.CAVE_VEIN_CHANNELS_PER_VEIN];
        this.veinLatticePointStruct = new LatticePointStruct();
        this.activeVeins = new boolean[WorldSetting.TERRAIN_VEIN_PALETTE_MAX];
        this.veinSlots = new int[WorldSetting.BIOME_MAX_VEINS];

        this.hasComputedColumn = false;
    }
}

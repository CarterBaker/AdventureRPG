package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.util.PlacementLatticeStruct;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import application.bootstrap.worldpipeline.util.TerrainFeatureStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.AsyncContainerPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class CaveProbeAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for reading caves away from any chunk being built:
     * the biome field and ground at a single point, the frame and lattice
     * down a single column, and two small rings of memos. A lake cell keeps
     * what the ground holds around its basin, and a region cell keeps the
     * surface biome whose cave biomes line it, since neighbouring chunks on
     * the same worker ask the same cells over and over. Every memo carries
     * the world and biome revision it was read under.
     */

    // Point
    BiomeBlendStruct biomeBlendStruct;
    TerrainFeatureStruct terrainFeatureStruct;
    CaveSiteProbeStruct pointCaveSiteProbeStruct;

    // Column
    CaveFrameStruct caveFrameStruct;
    float[] lattice;

    // Lake Cells
    IntArrayList lakeCellsX;
    IntArrayList lakeCellsZ;
    PlacementLatticeStruct lakePlacementLatticeStruct;
    long[] lakeCellKeys;
    WorldHandle[] lakeCellWorlds;
    int[] lakeCellRevisions;
    boolean[] lakeCellDry;
    int[] lakeCellGround;
    float[] lakeCellLakes;
    int[] lakeCellFloor;
    int lakeCellNext;

    // Region Cells
    long[] regionCellKeys;
    WorldHandle[] regionCellWorlds;
    int[] regionCellRevisions;
    TerrainSurfaceProfileStruct[] regionCellProfiles;
    int regionCellNext;

    @Override
    protected void create() {

        this.biomeBlendStruct = new BiomeBlendStruct();
        this.terrainFeatureStruct = new TerrainFeatureStruct();
        this.pointCaveSiteProbeStruct = new CaveSiteProbeStruct();

        this.caveFrameStruct = new CaveFrameStruct();
        this.lattice = new float[WorldSetting.CAVE_COLUMN_LATTICE_SIDE * WorldSetting.CAVE_COLUMN_LATTICE_SIDE
                * WorldSetting.CAVE_PROBE_COLUMN_LATTICE_ROWS * WorldSetting.CAVE_CHANNELS];

        this.lakeCellsX = new IntArrayList();
        this.lakeCellsZ = new IntArrayList();
        this.lakePlacementLatticeStruct = new PlacementLatticeStruct();
        this.lakeCellKeys = new long[WorldSetting.CAVE_LAKE_PROBE_CACHE_SIZE];
        this.lakeCellWorlds = new WorldHandle[WorldSetting.CAVE_LAKE_PROBE_CACHE_SIZE];
        this.lakeCellRevisions = new int[WorldSetting.CAVE_LAKE_PROBE_CACHE_SIZE];
        this.lakeCellDry = new boolean[WorldSetting.CAVE_LAKE_PROBE_CACHE_SIZE];
        this.lakeCellGround = new int[WorldSetting.CAVE_LAKE_PROBE_CACHE_SIZE];
        this.lakeCellLakes = new float[WorldSetting.CAVE_LAKE_PROBE_CACHE_SIZE];
        this.lakeCellFloor = new int[WorldSetting.CAVE_LAKE_PROBE_CACHE_SIZE];

        this.regionCellKeys = new long[WorldSetting.CAVE_REGION_CACHE_SIZE];
        this.regionCellWorlds = new WorldHandle[WorldSetting.CAVE_REGION_CACHE_SIZE];
        this.regionCellRevisions = new int[WorldSetting.CAVE_REGION_CACHE_SIZE];
        this.regionCellProfiles = new TerrainSurfaceProfileStruct[WorldSetting.CAVE_REGION_CACHE_SIZE];
    }
}

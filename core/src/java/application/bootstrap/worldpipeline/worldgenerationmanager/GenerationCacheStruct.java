package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.StructPackage;

public class GenerationCacheStruct extends StructPackage {

    /*
     * Per-chunk memo of computeColumn(): the identity biome and, per block
     * column, ground height, dressing blocks, sea reach and still water, the
     * way a river's water runs there, smoothing octants, the band its caves and sea caves may hollow with how
     * much of each kind of cave it holds, its veins, the lowest cell the
     * tide reaches and the tunnel a cave river hollows through it, with the
     * chunk's vein palette, the heights each vein
     * reaches, and its carve ranges. Output is a pure function of seed and
     * coordinate, so this only skips recomputation on a reload; heights are
     * stored as shorts.
     */

    // Status
    private boolean valid;
    private long cachedChunkCoordinate;

    // Biome
    private short biomeID;

    // Per Block Column
    private final short[] groundHeightBlocks;
    private final short[] topBlockID;
    private final short[] fillBlockID;
    private final short[] rockBlockID;
    private final short[] topCoverage;
    private final boolean[] oceanWater;
    private final int[] lakeLevelBlocks;
    private final byte[] flow;
    private final byte[] groundMask;
    private final byte[] capMask;
    private final TerrainSurfaceProfileStruct[] profile =
            new TerrainSurfaceProfileStruct[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
    private final byte[] seaZone;
    private final int[] caveFloorY;
    private final int[] caveCeilingY;
    private final float[] caveTunnels;
    private final float[] caveCaverns;
    private final float[] caveNoodles;
    private final float[] caveBarrier;
    private final int[] seaCeilingY;
    private final float[] shoreDistanceBlocks;
    private final float[] faceDistanceBlocks;
    private final float[] overhangBlocks;
    private final float[] seaCaves;
    private final int[] tideFloorY;
    private final short[] tunnelFloorY;
    private final short[] tunnelCeilingY;
    private final short[] tunnelLevelY;
    private final short[] tunnelBedBlockID;

    // Whole Column
    private short columnMinGroundHeightBlocks;
    private short columnMaxGroundHeightBlocks;
    private short columnTopBlocks;
    private int carveMinY;
    private int carveMaxY;
    private float maxCaveTunnels;
    private float maxCaveCaverns;
    private float maxCaveNoodles;
    private boolean hasSeaFeatures;
    private int veinMinY;
    private int veinMaxY;
    private int riverMinY;
    private int riverMaxY;

    // Column Flags
    private boolean allOceanWater;
    private boolean hasTidalColumns;
    private boolean allFillBlocksFullGeometry;

    // Vein Palette
    private final long[] veinSeeds;
    private final int[] veinSlotMinY;
    private final int[] veinSlotMaxY;
    private int veinCount;

    // Constructor \\

    public GenerationCacheStruct() {

        // Per Block Column
        this.groundHeightBlocks = new short[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.topBlockID = new short[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.fillBlockID = new short[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.rockBlockID = new short[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.topCoverage = new short[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.oceanWater = new boolean[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.lakeLevelBlocks = new int[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.flow = new byte[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.groundMask = new byte[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.capMask = new byte[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.seaZone = new byte[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.caveFloorY = new int[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.caveCeilingY = new int[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.caveTunnels = new float[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.caveCaverns = new float[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.caveNoodles = new float[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.caveBarrier = new float[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.seaCeilingY = new int[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.shoreDistanceBlocks = new float[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.faceDistanceBlocks = new float[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.overhangBlocks = new float[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.seaCaves = new float[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.tideFloorY = new int[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.tunnelFloorY = new short[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.tunnelCeilingY = new short[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.tunnelLevelY = new short[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];
        this.tunnelBedBlockID = new short[WorldSetting.GENERATION_CACHE_COLUMN_COUNT];

        // Vein Palette
        this.veinSeeds = new long[WorldSetting.TERRAIN_VEIN_PALETTE_MAX];
        this.veinSlotMinY = new int[WorldSetting.TERRAIN_VEIN_PALETTE_MAX];
        this.veinSlotMaxY = new int[WorldSetting.TERRAIN_VEIN_PALETTE_MAX];
    }

    // Management \\

    void setFlow(int columnIndex, byte flow) {
        this.flow[columnIndex] = flow;
    }

    // Store \\

    void store(TerrainColumnAsyncContainer terrainColumnAsyncContainer) {

        this.cachedChunkCoordinate = terrainColumnAsyncContainer.computedChunkCoordinate;
        this.biomeID = terrainColumnAsyncContainer.biomeID;

        for (int i = 0; i < WorldSetting.GENERATION_CACHE_COLUMN_COUNT; i++)
            this.groundHeightBlocks[i] = (short) terrainColumnAsyncContainer.groundHeightBlocks[i];

        System.arraycopy(terrainColumnAsyncContainer.columnTopBlockID, 0, topBlockID, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnFillBlockID, 0, fillBlockID, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnRockBlockID, 0, rockBlockID, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnTopCoverage, 0, topCoverage, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnOceanWater, 0, oceanWater, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnLakeLevelBlocks, 0, lakeLevelBlocks, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnFlow, 0, flow, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnGroundMask, 0, groundMask, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnCapMask, 0, capMask, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnProfile, 0, profile, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);

        System.arraycopy(terrainColumnAsyncContainer.columnSeaZone, 0, seaZone, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnCaveFloorY, 0, caveFloorY, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnCaveCeilingY, 0, caveCeilingY, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnCaveTunnels, 0, caveTunnels, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnCaveCaverns, 0, caveCaverns, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnCaveNoodles, 0, caveNoodles, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnCaveBarrier, 0, caveBarrier, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnSeaCeilingY, 0, seaCeilingY, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnShoreDistanceBlocks, 0, shoreDistanceBlocks, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnFaceDistanceBlocks, 0, faceDistanceBlocks, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnOverhangBlocks, 0, overhangBlocks, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnSeaCaves, 0, seaCaves, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(terrainColumnAsyncContainer.columnTideFloorY, 0, tideFloorY, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);

        for (int i = 0; i < WorldSetting.GENERATION_CACHE_COLUMN_COUNT; i++) {
            this.tunnelFloorY[i] = (short) terrainColumnAsyncContainer.columnTunnelFloorY[i];
            this.tunnelCeilingY[i] = (short) terrainColumnAsyncContainer.columnTunnelCeilingY[i];
            this.tunnelLevelY[i] = (short) terrainColumnAsyncContainer.columnTunnelLevelY[i];
        }

        System.arraycopy(terrainColumnAsyncContainer.columnTunnelBedBlockID, 0, tunnelBedBlockID, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);

        this.columnMinGroundHeightBlocks = (short) terrainColumnAsyncContainer.columnMinGroundHeightBlocks;
        this.columnMaxGroundHeightBlocks = (short) terrainColumnAsyncContainer.columnMaxGroundHeightBlocks;
        this.columnTopBlocks = (short) terrainColumnAsyncContainer.columnTopBlocks;
        this.carveMinY = terrainColumnAsyncContainer.carveMinY;
        this.carveMaxY = terrainColumnAsyncContainer.carveMaxY;
        this.maxCaveTunnels = terrainColumnAsyncContainer.maxCaveTunnels;
        this.maxCaveCaverns = terrainColumnAsyncContainer.maxCaveCaverns;
        this.maxCaveNoodles = terrainColumnAsyncContainer.maxCaveNoodles;
        this.hasSeaFeatures = terrainColumnAsyncContainer.hasSeaFeatures;
        this.veinMinY = terrainColumnAsyncContainer.veinMinY;
        this.veinMaxY = terrainColumnAsyncContainer.veinMaxY;
        this.riverMinY = terrainColumnAsyncContainer.riverMinY;
        this.riverMaxY = terrainColumnAsyncContainer.riverMaxY;

        this.allOceanWater = terrainColumnAsyncContainer.allOceanWater;
        this.hasTidalColumns = terrainColumnAsyncContainer.hasTidalColumns;
        this.allFillBlocksFullGeometry = terrainColumnAsyncContainer.allFillBlocksFullGeometry;

        System.arraycopy(terrainColumnAsyncContainer.veinSeeds, 0, veinSeeds, 0, terrainColumnAsyncContainer.veinCount);
        System.arraycopy(terrainColumnAsyncContainer.veinSlotMinY, 0, veinSlotMinY, 0,
                terrainColumnAsyncContainer.veinCount);
        System.arraycopy(terrainColumnAsyncContainer.veinSlotMaxY, 0, veinSlotMaxY, 0,
                terrainColumnAsyncContainer.veinCount);
        this.veinCount = terrainColumnAsyncContainer.veinCount;

        this.valid = true;
    }

    void applyTo(TerrainColumnAsyncContainer terrainColumnAsyncContainer) {

        terrainColumnAsyncContainer.biomeID = biomeID;

        for (int i = 0; i < WorldSetting.GENERATION_CACHE_COLUMN_COUNT; i++)
            terrainColumnAsyncContainer.groundHeightBlocks[i] = groundHeightBlocks[i];

        System.arraycopy(topBlockID, 0, terrainColumnAsyncContainer.columnTopBlockID, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(fillBlockID, 0, terrainColumnAsyncContainer.columnFillBlockID, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(rockBlockID, 0, terrainColumnAsyncContainer.columnRockBlockID, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(topCoverage, 0, terrainColumnAsyncContainer.columnTopCoverage, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(oceanWater, 0, terrainColumnAsyncContainer.columnOceanWater, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(lakeLevelBlocks, 0, terrainColumnAsyncContainer.columnLakeLevelBlocks, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(flow, 0, terrainColumnAsyncContainer.columnFlow, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(groundMask, 0, terrainColumnAsyncContainer.columnGroundMask, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(capMask, 0, terrainColumnAsyncContainer.columnCapMask, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(profile, 0, terrainColumnAsyncContainer.columnProfile, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);

        System.arraycopy(seaZone, 0, terrainColumnAsyncContainer.columnSeaZone, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(caveFloorY, 0, terrainColumnAsyncContainer.columnCaveFloorY, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(caveCeilingY, 0, terrainColumnAsyncContainer.columnCaveCeilingY, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(caveTunnels, 0, terrainColumnAsyncContainer.columnCaveTunnels, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(caveCaverns, 0, terrainColumnAsyncContainer.columnCaveCaverns, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(caveNoodles, 0, terrainColumnAsyncContainer.columnCaveNoodles, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(caveBarrier, 0, terrainColumnAsyncContainer.columnCaveBarrier, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(seaCeilingY, 0, terrainColumnAsyncContainer.columnSeaCeilingY, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(shoreDistanceBlocks, 0, terrainColumnAsyncContainer.columnShoreDistanceBlocks, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(faceDistanceBlocks, 0, terrainColumnAsyncContainer.columnFaceDistanceBlocks, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(overhangBlocks, 0, terrainColumnAsyncContainer.columnOverhangBlocks, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(seaCaves, 0, terrainColumnAsyncContainer.columnSeaCaves, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);
        System.arraycopy(tideFloorY, 0, terrainColumnAsyncContainer.columnTideFloorY, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);

        for (int i = 0; i < WorldSetting.GENERATION_CACHE_COLUMN_COUNT; i++) {
            terrainColumnAsyncContainer.columnTunnelFloorY[i] = tunnelFloorY[i];
            terrainColumnAsyncContainer.columnTunnelCeilingY[i] = tunnelCeilingY[i];
            terrainColumnAsyncContainer.columnTunnelLevelY[i] = tunnelLevelY[i];
        }

        System.arraycopy(tunnelBedBlockID, 0, terrainColumnAsyncContainer.columnTunnelBedBlockID, 0,
                WorldSetting.GENERATION_CACHE_COLUMN_COUNT);

        terrainColumnAsyncContainer.columnMinGroundHeightBlocks = columnMinGroundHeightBlocks;
        terrainColumnAsyncContainer.columnMaxGroundHeightBlocks = columnMaxGroundHeightBlocks;
        terrainColumnAsyncContainer.columnTopBlocks = columnTopBlocks;
        terrainColumnAsyncContainer.carveMinY = carveMinY;
        terrainColumnAsyncContainer.carveMaxY = carveMaxY;
        terrainColumnAsyncContainer.maxCaveTunnels = maxCaveTunnels;
        terrainColumnAsyncContainer.maxCaveCaverns = maxCaveCaverns;
        terrainColumnAsyncContainer.maxCaveNoodles = maxCaveNoodles;
        terrainColumnAsyncContainer.hasSeaFeatures = hasSeaFeatures;
        terrainColumnAsyncContainer.veinMinY = veinMinY;
        terrainColumnAsyncContainer.veinMaxY = veinMaxY;
        terrainColumnAsyncContainer.riverMinY = riverMinY;
        terrainColumnAsyncContainer.riverMaxY = riverMaxY;

        terrainColumnAsyncContainer.allOceanWater = allOceanWater;
        terrainColumnAsyncContainer.hasTidalColumns = hasTidalColumns;
        terrainColumnAsyncContainer.allFillBlocksFullGeometry = allFillBlocksFullGeometry;

        System.arraycopy(veinSeeds, 0, terrainColumnAsyncContainer.veinSeeds, 0, veinCount);
        System.arraycopy(veinSlotMinY, 0, terrainColumnAsyncContainer.veinSlotMinY, 0, veinCount);
        System.arraycopy(veinSlotMaxY, 0, terrainColumnAsyncContainer.veinSlotMaxY, 0, veinCount);
        terrainColumnAsyncContainer.veinCount = veinCount;
    }

    public void invalidate() {
        this.valid = false;
    }

    public boolean isValidFor(long chunkCoordinate) {
        return valid && cachedChunkCoordinate == chunkCoordinate;
    }

    // Accessible \\

    public int getGroundHeightBlocks(int columnIndex) {
        return groundHeightBlocks[columnIndex];
    }

    public boolean hasOceanWater(int columnIndex) {
        return oceanWater[columnIndex];
    }

    public byte getFlow(int columnIndex) {
        return flow[columnIndex];
    }

    public int getTideFloorY(int columnIndex) {
        return tideFloorY[columnIndex];
    }

    public boolean hasTidalColumns() {
        return hasTidalColumns;
    }
}

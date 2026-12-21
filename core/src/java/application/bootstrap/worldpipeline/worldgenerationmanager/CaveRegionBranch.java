package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CaveRegionBranch extends BranchPackage {

    /*
     * Async — decides which cave biome lines each stretch of the underground.
     * The underground is cut into broad, squat cells whose walls wander with
     * the cave field, and each cell belongs to the surface biome standing
     * over its centre: one roll per cell picks among the cave biomes that
     * biome holds beneath it by their chances, or none. A block keeps its
     * cell's cave biome only within the band of heights and depth below its
     * own ground the cave biome is listed for. Pure in seed and position, so
     * every chunk agrees on every region.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private BiomeManager biomeManager;
    private CaveCarveBranch caveCarveBranch;

    // Settings
    private int cellBlocks;
    private int cellHeightBlocks;
    private float warpBlocks;
    private float warpVerticalBlocks;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.cellBlocks = WorldSetting.CAVE_REGION_CELL_BLOCKS;
        this.cellHeightBlocks = WorldSetting.CAVE_REGION_CELL_HEIGHT_BLOCKS;
        this.warpBlocks = WorldSetting.CAVE_REGION_WARP_BLOCKS;
        this.warpVerticalBlocks = WorldSetting.CAVE_REGION_WARP_VERTICAL_BLOCKS;
    }

    @Override
    protected void get() {

        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.caveCarveBranch = get(CaveCarveBranch.class);
    }

    // Region \\

    TerrainCaveProfileStruct resolveProfile(
            WorldHandle worldHandle,
            SurfacePointStruct homeSurfacePointStruct,
            CaveFrameStruct caveFrameStruct,
            long frameOriginX,
            long frameOriginZ,
            float frameX,
            int worldY,
            float frameZ,
            int groundHeight) {

        float pointY = worldY + EngineSetting.CELL_CENTER_OFFSET;

        caveCarveBranch.resolveFramePoint(caveFrameStruct, frameX, pointY, frameZ);

        double warpedX = frameOriginX + frameX
                + caveCarveBranch.sampleFramePoint(caveFrameStruct, WorldSetting.CAVE_CHANNEL_SPAGHETTI_A) * warpBlocks;
        double warpedY = pointY
                + caveCarveBranch.sampleFramePoint(caveFrameStruct, WorldSetting.CAVE_CHANNEL_CHEESE)
                * warpVerticalBlocks;
        double warpedZ = frameOriginZ + frameZ
                + caveCarveBranch.sampleFramePoint(caveFrameStruct, WorldSetting.CAVE_CHANNEL_SPAGHETTI_B) * warpBlocks;

        long cell = resolveRegionCell(homeSurfacePointStruct, warpedX, warpedZ);
        int cellX = Coordinate2Long.unpackX(cell);
        int cellY = Math.floorDiv((int) Math.floor(warpedY), cellHeightBlocks);
        int cellZ = Coordinate2Long.unpackY(cell);

        TerrainCaveEntryStruct terrainCaveEntryStruct = pickEntry(
                worldHandle, resolveCellSurface(worldHandle, cellX, cellZ), cellX, cellY, cellZ);

        if (terrainCaveEntryStruct == null || !terrainCaveEntryStruct.reaches(worldY, groundHeight))
            return null;

        return terrainCaveEntryStruct.terrainCaveProfileStruct;
    }

    void collectProfiles(
            SurfacePointStruct homeSurfacePointStruct,
            long chunkOriginX,
            long chunkOriginZ,
            ObjectArrayList<TerrainCaveProfileStruct> outProfiles) {

        outProfiles.clear();

        double fromX = chunkOriginX - warpBlocks;
        double toX = chunkOriginX + EngineSetting.CHUNK_SIZE + warpBlocks;
        double fromZ = chunkOriginZ - warpBlocks;
        double toZ = chunkOriginZ + EngineSetting.CHUNK_SIZE + warpBlocks;

        addCellProfiles(homeSurfacePointStruct.getWorldHandle(),
                resolveRegionCell(homeSurfacePointStruct, fromX, fromZ), outProfiles);
        addCellProfiles(homeSurfacePointStruct.getWorldHandle(), resolveRegionCell(homeSurfacePointStruct, toX, fromZ),
                outProfiles);
        addCellProfiles(homeSurfacePointStruct.getWorldHandle(), resolveRegionCell(homeSurfacePointStruct, fromX, toZ),
                outProfiles);
        addCellProfiles(homeSurfacePointStruct.getWorldHandle(), resolveRegionCell(homeSurfacePointStruct, toX, toZ),
                outProfiles);
    }

    private void addCellProfiles(
            WorldHandle worldHandle,
            long cell,
            ObjectArrayList<TerrainCaveProfileStruct> outProfiles) {

        TerrainCaveEntryStruct[] entries = resolveCellSurface(
                worldHandle, Coordinate2Long.unpackX(cell), Coordinate2Long.unpackY(cell)).caveEntries;

        for (int i = 0; i < entries.length; i++)
            if (!outProfiles.contains(entries[i].terrainCaveProfileStruct))
                outProfiles.add(entries[i].terrainCaveProfileStruct);
    }

    // Cells \\

    private long resolveRegionCell(SurfacePointStruct homeSurfacePointStruct, double x, double z) {

        WorldHandle worldHandle = homeSurfacePointStruct.getWorldHandle();

        if (!worldHandle.isGlobe())
            return Coordinate2Long.pack(
                    resolveCell(x, worldHandle.getWorldScale().x), resolveCell(z, worldHandle.getWorldScale().y));

        homeSurfacePointStruct.resolveFace(x, z);

        int cellsPerFace = resolveCellsPerFace(worldHandle);

        return Coordinate2Long.pack(
                (int) GlobeUtility.faceOriginX(homeSurfacePointStruct.getFace(), cellsPerFace)
                        + Math.min((int) (homeSurfacePointStruct.getFaceU() / cellBlocks), cellsPerFace - 1),
                Math.min((int) (homeSurfacePointStruct.getFaceV() / cellBlocks), cellsPerFace - 1));
    }

    private int resolveCellsPerFace(WorldHandle worldHandle) {
        return Math.max(1, GlobeUtility.getFaceBlocks(worldHandle) / cellBlocks);
    }

    private int resolveCell(double coordinate, int worldSizeBlocks) {

        int cellCount = Math.max(1, worldSizeBlocks / cellBlocks);
        long wrapped = Math.floorMod((long) Math.floor(coordinate), (long) worldSizeBlocks);

        return (int) Math.min(wrapped / cellBlocks, cellCount - 1);
    }

    private TerrainCaveEntryStruct pickEntry(
            WorldHandle worldHandle,
            TerrainSurfaceProfileStruct terrainSurfaceProfileStruct,
            int cellX,
            int cellY,
            int cellZ) {

        TerrainCaveEntryStruct[] entries = terrainSurfaceProfileStruct.caveEntries;

        if (entries.length == 0)
            return null;

        float roll = TerrainCarveUtility.rollCell(
                worldHandle.getSeed(), WorldSetting.CAVE_REGION_SEED_SALT, cellX, cellY, cellZ);

        for (int i = 0; i < entries.length; i++) {

            if (roll < entries[i].chance)
                return entries[i];

            roll -= entries[i].chance;
        }

        return null;
    }

    private TerrainSurfaceProfileStruct resolveCellSurface(WorldHandle worldHandle, int cellX, int cellZ) {

        CaveProbeAsyncContainer caveProbeAsyncContainer = worldGenerationManager.getCaveProbeContainer().getInstance();
        long key = Coordinate2Long.pack(cellX, cellZ);
        int revision = biomeManager.getRevision();

        for (int slot = 0; slot < WorldSetting.CAVE_REGION_CACHE_SIZE; slot++)
            if (caveProbeAsyncContainer.regionCellWorlds[slot] == worldHandle
                    && caveProbeAsyncContainer.regionCellKeys[slot] == key
                    && caveProbeAsyncContainer.regionCellRevisions[slot] == revision)
                return caveProbeAsyncContainer.regionCellProfiles[slot];

        double centerX = (double) cellX * cellBlocks + cellBlocks * EngineSetting.HALF_DOUBLE;
        double centerZ = (double) cellZ * cellBlocks + cellBlocks * EngineSetting.HALF_DOUBLE;

        if (worldHandle.isGlobe()) {

            int cellsPerFace = resolveCellsPerFace(worldHandle);
            int face = GlobeUtility.faceOf(cellX, cellsPerFace);

            centerX = GlobeUtility.faceOriginX(face, GlobeUtility.getFaceBlocks(worldHandle))
                    + (cellX - GlobeUtility.faceOriginX(face, cellsPerFace) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                    * cellBlocks;
        }

        biomeManager.sampleBiomeField(worldHandle, centerX, centerZ, caveProbeAsyncContainer.biomeBlendStruct);

        TerrainSurfaceProfileStruct terrainSurfaceProfileStruct = worldGenerationManager.resolveSurfaceProfile(
                caveProbeAsyncContainer.biomeBlendStruct.getDominantBiome());
        int slot = caveProbeAsyncContainer.regionCellNext;

        caveProbeAsyncContainer.regionCellNext = (slot + 1) % WorldSetting.CAVE_REGION_CACHE_SIZE;
        caveProbeAsyncContainer.regionCellKeys[slot] = key;
        caveProbeAsyncContainer.regionCellWorlds[slot] = worldHandle;
        caveProbeAsyncContainer.regionCellRevisions[slot] = revision;
        caveProbeAsyncContainer.regionCellProfiles[slot] = terrainSurfaceProfileStruct;

        return terrainSurfaceProfileStruct;
    }
}

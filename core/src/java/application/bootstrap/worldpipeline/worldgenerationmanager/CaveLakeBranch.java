package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.PlacementLatticeStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class CaveLakeBranch extends BranchPackage {

    /*
     * Async — finds the underground lakes reaching a frame. The world is cut
     * into tall cells, each holding at most one lake, its basin kept far
     * enough inside the cell that no two lakes' guards ever meet. A column of
     * cells shares one footprint, read once from the ground around it: a
     * lake stands only where all of that ground is dry, away from the sea
     * and from still water on the surface, and rises high enough above the
     * dome to keep a full roof of rock. Each cell then rolls the share of
     * lakes its biomes hold and sets its waterline anywhere its basin fits,
     * so lakes lie at every height, on mountains and below sea level alike.
     * Every value is pure in seed and cell, so every chunk agrees.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private BiomeManager biomeManager;

    // Settings
    private int cellBlocks;
    private int cellHeightBlocks;
    private float anchorMargin;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.cellBlocks = WorldSetting.CAVE_LAKE_CELL_BLOCKS;
        this.cellHeightBlocks = WorldSetting.CAVE_LAKE_CELL_HEIGHT_BLOCKS;
        this.anchorMargin = WorldSetting.CAVE_LAKE_MAX_RADIUS_BLOCKS + WorldSetting.CAVE_LAKE_GUARD_BLOCKS
                + WorldSetting.CAVE_LAKE_TAPER_BLOCKS;
    }

    @Override
    protected void get() {

        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.biomeManager = get(BiomeManager.class);
    }

    // Collection \\

    void collectLakes(
            WorldHandle worldHandle,
            SurfacePointStruct homeSurfacePointStruct,
            CaveFrameStruct caveFrameStruct,
            long frameOriginX,
            long frameOriginZ,
            int widthBlocks,
            int minY,
            int maxY) {

        CaveProbeAsyncContainer caveProbeAsyncContainer = worldGenerationManager.getCaveProbeContainer().getInstance();
        int reach = (int) Math.ceil(anchorMargin);

        caveFrameStruct.clearLakeSites();

        caveProbeAsyncContainer.lakePlacementLatticeStruct.setHome(homeSurfacePointStruct);
        caveProbeAsyncContainer.lakePlacementLatticeStruct.configure(cellBlocks);
        caveProbeAsyncContainer.lakePlacementLatticeStruct.collectCells(
                frameOriginX - reach, frameOriginZ - reach,
                frameOriginX + widthBlocks - 1 + reach, frameOriginZ + widthBlocks - 1 + reach,
                caveProbeAsyncContainer.lakeCellsX, caveProbeAsyncContainer.lakeCellsZ);

        int lowestCellY = Math.floorDiv(minY, cellHeightBlocks);
        int highestCellY = Math.floorDiv(maxY, cellHeightBlocks);

        for (int indexZ = 0; indexZ < caveProbeAsyncContainer.lakeCellsZ.size(); indexZ++)
            for (int indexX = 0; indexX < caveProbeAsyncContainer.lakeCellsX.size(); indexX++)
                collectColumn(
                        worldHandle, homeSurfacePointStruct, caveProbeAsyncContainer, caveFrameStruct, frameOriginX,
                        frameOriginZ,
                        caveProbeAsyncContainer.lakeCellsX.getInt(indexX),
                        caveProbeAsyncContainer.lakeCellsZ.getInt(indexZ),
                        lowestCellY, highestCellY, minY, maxY);
    }

    private void collectColumn(
            WorldHandle worldHandle,
            SurfacePointStruct homeSurfacePointStruct,
            CaveProbeAsyncContainer caveProbeAsyncContainer,
            CaveFrameStruct caveFrameStruct,
            long frameOriginX,
            long frameOriginZ,
            int latticeX,
            int latticeZ,
            int lowestCellY,
            int highestCellY,
            int minY,
            int maxY) {

        PlacementLatticeStruct placementLatticeStruct = caveProbeAsyncContainer.lakePlacementLatticeStruct;
        long seed = worldHandle.getSeed() ^ WorldSetting.CAVE_LAKE_SEED_SALT;

        placementLatticeStruct.resolveCell(latticeX, latticeZ);

        int cellX = placementLatticeStruct.getKeyX();
        int cellZ = placementLatticeStruct.getKeyZ();
        float offsetRollX = TerrainCarveUtility.rollCell(seed, WorldSetting.CAVE_LAKE_OFFSET_X_SALT, cellX, 0, cellZ);
        float offsetRollZ = TerrainCarveUtility.rollCell(seed, WorldSetting.CAVE_LAKE_OFFSET_Z_SALT, cellX, 0, cellZ);
        int separation = EngineSetting.HALVES_PER_WHOLE * (int) Math.ceil(anchorMargin);
        long anchorX = worldHandle.isGlobe()
                ? placementLatticeStruct.anchorX(offsetRollX, offsetRollZ, separation)
                : computeAnchor(cellX, offsetRollX);
        long anchorZ = worldHandle.isGlobe()
                ? placementLatticeStruct.anchorZ(offsetRollX, offsetRollZ, separation)
                : computeAnchor(cellZ, offsetRollZ);
        float rollRadiusX = lerp(
                WorldSetting.CAVE_LAKE_MIN_RADIUS_BLOCKS, WorldSetting.CAVE_LAKE_MAX_RADIUS_BLOCKS,
                TerrainCarveUtility.rollCell(seed, WorldSetting.CAVE_LAKE_RADIUS_X_SALT, cellX, 0, cellZ));
        float rollRadiusZ = lerp(
                WorldSetting.CAVE_LAKE_MIN_RADIUS_BLOCKS, WorldSetting.CAVE_LAKE_MAX_RADIUS_BLOCKS,
                TerrainCarveUtility.rollCell(seed, WorldSetting.CAVE_LAKE_RADIUS_Z_SALT, cellX, 0, cellZ));
        boolean across = (placementLatticeStruct.getChartTurns() & 1) != 0;
        float radiusX = across ? rollRadiusZ : rollRadiusX;
        float radiusZ = across ? rollRadiusX : rollRadiusZ;

        int slot = resolveCellGround(
                worldHandle, homeSurfacePointStruct, caveProbeAsyncContainer, cellX, cellZ, anchorX, anchorZ, radiusX,
                radiusZ);

        if (!caveProbeAsyncContainer.lakeCellDry[slot] || caveProbeAsyncContainer.lakeCellLakes[slot] <= 0f)
            return;

        float centerX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, anchorX, frameOriginX)
                + EngineSetting.CELL_CENTER_OFFSET;
        float centerZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, anchorZ, frameOriginZ)
                + EngineSetting.CELL_CENTER_OFFSET;

        for (int cellY = lowestCellY; cellY <= highestCellY; cellY++) {

            if (TerrainCarveUtility.rollCell(seed, WorldSetting.CAVE_LAKE_CHANCE_SALT, cellX, cellY, cellZ)
                    >= caveProbeAsyncContainer.lakeCellLakes[slot])
                continue;

            float depth = lerp(
                    WorldSetting.CAVE_LAKE_MIN_DEPTH_BLOCKS, WorldSetting.CAVE_LAKE_MAX_DEPTH_BLOCKS,
                    TerrainCarveUtility.rollCell(seed, WorldSetting.CAVE_LAKE_DEPTH_SALT, cellX, cellY, cellZ));
            float headroom = lerp(
                    WorldSetting.CAVE_LAKE_MIN_HEADROOM_BLOCKS, WorldSetting.CAVE_LAKE_MAX_HEADROOM_BLOCKS,
                    TerrainCarveUtility.rollCell(seed, WorldSetting.CAVE_LAKE_HEADROOM_SALT, cellX, cellY, cellZ));

            float lowestSurface = cellY * cellHeightBlocks + depth
                    + WorldSetting.CAVE_LAKE_GUARD_BLOCKS + WorldSetting.CAVE_LAKE_TAPER_BLOCKS;
            float highestSurface = (cellY + 1) * cellHeightBlocks - headroom - 1f;

            if (highestSurface <= lowestSurface)
                continue;

            int waterY = (int) Math.floor(lerp(lowestSurface, highestSurface, TerrainCarveUtility.rollCell(
                    seed, WorldSetting.CAVE_LAKE_OFFSET_Y_SALT, cellX, cellY, cellZ))) - 1;

            if (!fitsGround(caveProbeAsyncContainer, slot, waterY, depth, headroom))
                continue;

            CaveLakeSiteStruct caveLakeSiteStruct = caveFrameStruct.addLakeSite();

            if (caveLakeSiteStruct == null)
                return;

            caveLakeSiteStruct.set(centerX, centerZ, waterY, radiusX, radiusZ, depth, headroom);

            if (caveLakeSiteStruct.getHighestY() < minY || caveLakeSiteStruct.getLowestY() > maxY + 1)
                caveFrameStruct.lakeSiteCount--;
        }
    }

    private long computeAnchor(int cell, float roll) {
        return (long) cell * cellBlocks + (long) Math.ceil(anchorMargin)
                + (long) (roll * (cellBlocks - EngineSetting.HALVES_PER_WHOLE * Math.ceil(anchorMargin)));
    }

    private boolean fitsGround(
            CaveProbeAsyncContainer caveProbeAsyncContainer,
            int slot,
            int waterY,
            float depth,
            float headroom) {

        float surfaceY = waterY + 1f;

        return surfaceY - depth - WorldSetting.CAVE_LAKE_GUARD_BLOCKS
                >= caveProbeAsyncContainer.lakeCellFloor[slot] + WorldSetting.CAVE_FLOOR_FADE_BLOCKS
                && surfaceY + headroom + WorldSetting.CAVE_LAKE_ROOF_BLOCKS
                <= caveProbeAsyncContainer.lakeCellGround[slot];
    }

    // Ground \\

    private int resolveCellGround(
            WorldHandle worldHandle,
            SurfacePointStruct homeSurfacePointStruct,
            CaveProbeAsyncContainer caveProbeAsyncContainer,
            int cellX,
            int cellZ,
            long anchorX,
            long anchorZ,
            float radiusX,
            float radiusZ) {

        long key = Coordinate2Long.pack(cellX, cellZ);
        int revision = biomeManager.getRevision();

        for (int slot = 0; slot < WorldSetting.CAVE_LAKE_PROBE_CACHE_SIZE; slot++)
            if (caveProbeAsyncContainer.lakeCellWorlds[slot] == worldHandle
                    && caveProbeAsyncContainer.lakeCellKeys[slot] == key
                    && caveProbeAsyncContainer.lakeCellRevisions[slot] == revision)
                return slot;

        int slot = caveProbeAsyncContainer.lakeCellNext;

        caveProbeAsyncContainer.lakeCellNext = (slot + 1) % WorldSetting.CAVE_LAKE_PROBE_CACHE_SIZE;

        long reachX = (long) Math.ceil(radiusX + WorldSetting.CAVE_LAKE_GUARD_BLOCKS);
        long reachZ = (long) Math.ceil(radiusZ + WorldSetting.CAVE_LAKE_GUARD_BLOCKS);

        CaveSiteProbeStruct pointCaveSiteProbeStruct = caveProbeAsyncContainer.pointCaveSiteProbeStruct;

        probeSite(worldHandle, homeSurfacePointStruct, caveProbeAsyncContainer, anchorX, anchorZ);

        boolean dry = pointCaveSiteProbeStruct.dry;
        int ground = pointCaveSiteProbeStruct.groundHeight;
        float lakes = pointCaveSiteProbeStruct.caveLakes;
        int floor = pointCaveSiteProbeStruct.caveFloorY;

        for (int edge = 0; edge < WorldSetting.CAVE_LAKE_EDGE_STEP_X.length && dry; edge++) {

            long edgeX = anchorX + reachX * WorldSetting.CAVE_LAKE_EDGE_STEP_X[edge];
            long edgeZ = anchorZ + reachZ * WorldSetting.CAVE_LAKE_EDGE_STEP_Z[edge];

            probeSite(worldHandle, homeSurfacePointStruct, caveProbeAsyncContainer, edgeX, edgeZ);

            dry = pointCaveSiteProbeStruct.dry;
            ground = Math.min(ground, pointCaveSiteProbeStruct.groundHeight);
            floor = Math.max(floor, pointCaveSiteProbeStruct.caveFloorY);
        }

        caveProbeAsyncContainer.lakeCellKeys[slot] = key;
        caveProbeAsyncContainer.lakeCellWorlds[slot] = worldHandle;
        caveProbeAsyncContainer.lakeCellRevisions[slot] = revision;
        caveProbeAsyncContainer.lakeCellDry[slot] = dry;
        caveProbeAsyncContainer.lakeCellGround[slot] = ground;
        caveProbeAsyncContainer.lakeCellLakes[slot] = lakes;
        caveProbeAsyncContainer.lakeCellFloor[slot] = floor;

        return slot;
    }

    private void probeSite(
            WorldHandle worldHandle,
            SurfacePointStruct homeSurfacePointStruct,
            CaveProbeAsyncContainer caveProbeAsyncContainer,
            long chartX,
            long chartZ) {

        SurfacePointStruct siteSurfacePointStruct = homeSurfacePointStruct.resolveBlock(chartX, chartZ);

        worldGenerationManager.probeCaveSite(
                worldHandle, siteSurfacePointStruct.getCanonicalBlockX(), siteSurfacePointStruct.getCanonicalBlockZ(),
                caveProbeAsyncContainer);
    }

    // Math \\

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }
}

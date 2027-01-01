package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.contentpipeline.util.ContentUtility;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.biome.BiomeCaveBiomeStruct;
import application.bootstrap.worldpipeline.biome.BiomeCoveringStruct;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeRiverStruct;
import application.bootstrap.worldpipeline.biome.BiomeVeinStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.BlockPaletteHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.cavebiome.CaveBiomeHandle;
import application.bootstrap.worldpipeline.cavebiome.CaveSpeleothemStruct;
import application.bootstrap.worldpipeline.cavebiomemanager.CaveBiomeManager;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.river.RiverColumnStruct;
import application.bootstrap.worldpipeline.rivermanager.RiverManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import application.bootstrap.worldpipeline.util.LiquidFlowUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import application.bootstrap.worldpipeline.util.TideUtility;
import application.bootstrap.worldpipeline.util.WorldElevationUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.TerrainFeatureStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.graphics.color.Color;
import engine.graphics.color.PackedColorUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

public class WorldGenerationManager extends ManagerPackage {

    /*
     * Generates terrain per chunk column. computeColumn() samples the biome
     * field and the world's height layer on a macro grid, shapes the ground
     * through cliffs, sea cliffs and still water, and resolves every block
     * column's ground, dressing, water,
     * the band its caves and sea caves may hollow, its veins and the lowest
     * cell the tide reaches, with a vein palette holding the veins of every
     * cave biome that can line the chunk's underground. A column's top block
     * takes the coverage its biome lays over that ground, thinned per column by
     * the covering's variance. Rivers cut each column's ground and stand
     * their still water over it before it is dressed, line their beds,
     * banks and walls with their biome's blocks and keep caves clear of their
     * water, and a cave river's tunnel is hollowed through the solid ground.
     * generateSubChunk() fills subchunks, has
     * CaveCarveBranch hollow them and CaveDressingBranch line their caves and
     * grow their speleothems, threads them with veins through world-aligned
     * noise lattices — a vein sets its content into every whole block it runs
     * through that the content can be held by, more of it the nearer the
     * seam's heart, the surface biome's veins before
     * those of the cave biome lining the cell — and leaves fully empty or
     * uniform ones unrealized. The sea stands at sea level and rides the tide,
     * carried into caves that open on it; still water keeps the level its biome
     * declares or, for a lake laid relative to its host, the level of the host
     * ground at the heart of its patch, and an underground lake the level of
     * its own basin.
     * sampleSurface() gives the ground, the water over it and its colors at any
     * point for distant macro terrain and maps, rivers included, sampleLand()
     * the bare land rivers are planned against, and sampleOpenWater() whether
     * the sea covers it. Output is a pure function of seed and coordinate, so
     * it is cached per chunk and agrees across chunk borders. Surface profiles
     * are cached per biome and dropped whenever a biome is rebuilt live.
     */

    // Internal
    private BlockManager blockManager;
    private BiomeManager biomeManager;
    private CoveringManager coveringManager;
    private ContentManager contentManager;
    private CaveBiomeManager caveBiomeManager;
    private TideManager tideManager;
    private RiverManager riverManager;
    private CaveCarveBranch caveCarveBranch;
    private CaveRegionBranch caveRegionBranch;
    private CaveDressingBranch caveDressingBranch;

    // Async
    private TerrainColumnAsyncContainer terrainColumnAsyncContainer;
    private TerrainColumnAsyncContainer probeTerrainColumnAsyncContainer;
    private CaveVolumeAsyncContainer caveVolumeAsyncContainer;
    private CaveProbeAsyncContainer caveProbeAsyncContainer;
    private StillWaterAsyncContainer stillWaterAsyncContainer;
    private volatile Short2ObjectOpenHashMap<TerrainSurfaceProfileStruct> biomeID2SurfaceProfile =
            new Short2ObjectOpenHashMap<>();
    private volatile int surfaceProfileRevision;
    private volatile Short2ObjectOpenHashMap<TerrainCaveProfileStruct> caveBiomeID2CaveProfile =
            new Short2ObjectOpenHashMap<>();

    // Sea
    private int CHUNK_SIZE;
    private int seaLevel;
    private int seaFeatureFloorY;
    private int seaFeatureCeilingY;

    // Blocks
    private short airBlockId;
    private short stoneBlockId;
    private short waterBlockId;

    // Internal \\

    @Override
    protected void create() {

        this.CHUNK_SIZE = EngineSetting.CHUNK_SIZE;
        this.seaLevel = WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;
        this.seaFeatureFloorY = TerrainCarveUtility.getSeaFeatureFloorY();
        this.seaFeatureCeilingY = TerrainCarveUtility.getSeaFeatureCeilingY();
        this.terrainColumnAsyncContainer = create(TerrainColumnAsyncContainer.class);
        this.probeTerrainColumnAsyncContainer = create(TerrainColumnAsyncContainer.class);
        this.caveVolumeAsyncContainer = create(CaveVolumeAsyncContainer.class);
        this.caveProbeAsyncContainer = create(CaveProbeAsyncContainer.class);
        this.stillWaterAsyncContainer = create(StillWaterAsyncContainer.class);
        this.caveCarveBranch = create(CaveCarveBranch.class);
        create(CaveLakeBranch.class);
        this.caveRegionBranch = create(CaveRegionBranch.class);
        this.caveDressingBranch = create(CaveDressingBranch.class);
    }

    @Override
    protected void get() {

        this.blockManager = get(BlockManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.contentManager = get(ContentManager.class);
        this.caveBiomeManager = get(CaveBiomeManager.class);
        this.tideManager = get(TideManager.class);
        this.riverManager = get(RiverManager.class);
    }

    @Override
    protected void awake() {

        this.airBlockId = (short) blockManager.getBlockIDFromBlockName(WorldSetting.AIR_BLOCK_NAME);
        this.stoneBlockId = (short) blockManager.getBlockIDFromBlockName(WorldSetting.DEFAULT_STONE_BLOCK_NAME);
        this.waterBlockId = (short) blockManager.getBlockIDFromBlockName(WorldSetting.DEFAULT_WATER_BLOCK_NAME);
    }

    // Column — once per chunk \\

    public void computeColumn(
            WorldHandle worldHandle,
            long chunkCoordinate,
            GlobeFrameStruct globeFrameStruct,
            GenerationCacheStruct terrainGenerationCacheStruct) {

        TerrainColumnAsyncContainer column = terrainColumnAsyncContainer.getInstance();

        column.generationCacheStruct = terrainGenerationCacheStruct;
        column.tideSurfaceLevels = tideManager.getSurfaceLevels();
        column.surfacePointStruct.setHome(worldHandle, chunkCoordinate, globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns());

        if (terrainGenerationCacheStruct.isValidFor(chunkCoordinate)) {
            applyCachedColumn(column, worldHandle, chunkCoordinate, terrainGenerationCacheStruct);
            return;
        }

        int chunkX = Coordinate2Long.unpackX(chunkCoordinate);
        int chunkZ = Coordinate2Long.unpackY(chunkCoordinate);

        long seed = worldHandle.getSeed();
        long worldOffsetX = (long) chunkX * CHUNK_SIZE;
        long worldOffsetZ = (long) chunkZ * CHUNK_SIZE;

        sampleMacroGrid(column, seed, worldOffsetX, worldOffsetZ);
        sampleDetailGrid(column, seed, worldOffsetX, worldOffsetZ);
        resolveCornerHeights(column);
        riverManager.gatherChunk(worldHandle, globeFrameStruct.getCanonicalCoordinate(), column.riverGatherStruct);
        resolveBlockColumns(worldHandle, column, seed, worldOffsetX, worldOffsetZ);
        resolveVeinPalette(worldHandle, column, worldOffsetX, worldOffsetZ);
        resolveTideFloors(worldHandle, chunkCoordinate, column);

        column.biomeID = column.macroBiomeIDGrid[WorldSetting.TERRAIN_COLUMN_MACRO_CENTER_INDEX];
        column.allFillBlocksFullGeometry = resolveFillGeometryUniformity(column);

        column.computedWorldHandle = worldHandle;
        column.computedChunkCoordinate = chunkCoordinate;
        column.hasComputedColumn = true;

        terrainGenerationCacheStruct.store(column);
    }

    private void sampleMacroGrid(
            TerrainColumnAsyncContainer column,
            long seed,
            long worldOffsetX, long worldOffsetZ) {

        int stride = WorldSetting.TERRAIN_MACRO_SAMPLE_STRIDE_BLOCKS;
        int samplesPerAxis = WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS;

        for (int gz = 0; gz < samplesPerAxis; gz++) {
            for (int gx = 0; gx < samplesPerAxis; gx++) {

                int index = gz * samplesPerAxis + gx;

                double sampleWorldX = worldOffsetX + gx * stride;
                double sampleWorldZ = worldOffsetZ + gz * stride;

                BiomeBlendStruct biomeBlendStruct = column.macroBlend[index];
                SurfacePointStruct surfacePointStruct = column.surfacePointStruct.resolve(sampleWorldX, sampleWorldZ);

                sampleTerrainField(surfacePointStruct, biomeBlendStruct);

                TerrainShapeUtility.resolveFeatures(seed, surfacePointStruct, biomeBlendStruct,
                        column.macroFeatures[index]);

                column.macroShapeGridBlocks[index] = TerrainShapeUtility.computeMacroShapeBlocks(
                        seed, surfacePointStruct, biomeBlendStruct,
                        WorldElevationUtility.sampleElevation(surfacePointStruct));

                BiomeHandle dominantBiomeHandle = biomeBlendStruct.getDominantBiome();

                column.macroBiomeIDGrid[index] = dominantBiomeHandle.getBiomeID();
                column.macroProfile[index] = resolveSurfaceProfile(dominantBiomeHandle);
                column.macroInlandProfile[index] = resolveSurfaceProfile(biomeBlendStruct.getDominantLandBiome());
            }
        }
    }

    private void sampleDetailGrid(
            TerrainColumnAsyncContainer column,
            long seed,
            long worldOffsetX, long worldOffsetZ) {

        int stride = WorldSetting.TERRAIN_DETAIL_SAMPLE_STRIDE_BLOCKS;
        int samplesPerAxis = WorldSetting.TERRAIN_COLUMN_DETAIL_SAMPLES_PER_AXIS;
        TerrainFeatureStruct terrainFeatureStruct = column.terrainFeatureStruct;

        for (int gz = 0; gz < samplesPerAxis; gz++) {
            for (int gx = 0; gx < samplesPerAxis; gx++) {

                int localX = gx * stride;
                int localZ = gz * stride;

                blendFeatures(column, localX, localZ);

                int index = gz * samplesPerAxis + gx;
                SurfacePointStruct surfacePointStruct =
                        column.surfacePointStruct.resolve(worldOffsetX + localX, worldOffsetZ + localZ);

                column.detailGridBlocks[index] =
                        TerrainShapeUtility.computeDetailBlocks(seed, surfacePointStruct, terrainFeatureStruct);
                column.ridgeGridBlocks[index] =
                        TerrainShapeUtility.computeRidgeBlocks(seed, surfacePointStruct, terrainFeatureStruct);
            }
        }
    }

    private void resolveCornerHeights(TerrainColumnAsyncContainer column) {

        int cornersPerAxis = WorldSetting.TERRAIN_COLUMN_CORNERS_PER_AXIS;

        for (int cornerZ = 0; cornerZ < cornersPerAxis; cornerZ++)
            for (int cornerX = 0; cornerX < cornersPerAxis; cornerX++)
                resolveCornerHeight(column, cornerX, cornerZ);
    }

    private void resolveCornerHeight(TerrainColumnAsyncContainer column, int cornerX, int cornerZ) {

        int cornerIndex = cornerZ * WorldSetting.TERRAIN_COLUMN_CORNERS_PER_AXIS + cornerX;
        float macroShape = sampleMacroBilinear(column.macroShapeGridBlocks, cornerX, cornerZ);
        float ridge = sampleDetailBilinear(column.ridgeGridBlocks, cornerX, cornerZ);
        float detail = sampleDetailBilinear(column.detailGridBlocks, cornerX, cornerZ);

        blendFeatures(column, cornerX, cornerZ);

        column.cornerRawHeightBlocks[cornerIndex] = macroShape + ridge;
        column.cornerHeightBlocks[cornerIndex] = TerrainShapeUtility.shapeGroundHeightBlocks(
                macroShape, ridge, detail, column.terrainFeatureStruct);
    }

    private float resolveShapedHeight(TerrainColumnAsyncContainer column, int localX, int localZ) {

        blendFeatures(column, localX, localZ);

        return TerrainShapeUtility.shapeGroundHeightBlocks(
                sampleMacroBilinear(column.macroShapeGridBlocks, localX, localZ),
                sampleDetailBilinear(column.ridgeGridBlocks, localX, localZ),
                sampleDetailBilinear(column.detailGridBlocks, localX, localZ),
                column.terrainFeatureStruct);
    }

    private void resolveBlockColumns(
            WorldHandle worldHandle,
            TerrainColumnAsyncContainer column,
            long seed,
            long worldOffsetX, long worldOffsetZ) {

        int maxGroundHeight = Integer.MIN_VALUE;
        int minGroundHeight = Integer.MAX_VALUE;
        int columnTop = Integer.MIN_VALUE;
        boolean allOceanWater = true;

        column.carveMinY = Integer.MAX_VALUE;
        column.carveMaxY = Integer.MIN_VALUE;
        column.hasSeaFeatures = false;
        column.maxCaveTunnels = 0f;
        column.maxCaveCaverns = 0f;
        column.maxCaveNoodles = 0f;
        column.riverMinY = Integer.MAX_VALUE;
        column.riverMaxY = Integer.MIN_VALUE;

        for (int localX = 0; localX < CHUNK_SIZE; localX++) {
            for (int localZ = 0; localZ < CHUNK_SIZE; localZ++) {

                int columnIndex = localZ * CHUNK_SIZE + localX;
                int cornerIndex = localZ * WorldSetting.TERRAIN_COLUMN_CORNERS_PER_AXIS + localX;

                blendFeatures(column, localX, localZ);

                TerrainFeatureStruct terrainFeatureStruct = column.terrainFeatureStruct;
                int groundHeight = TerrainShapeUtility.finalizeGroundHeightBlocks(
                        column.cornerHeightBlocks[cornerIndex]);
                boolean oceanWater = TerrainShapeUtility.isOceanReached(terrainFeatureStruct);
                boolean lakeWater = TerrainShapeUtility.isLakeCovered(terrainFeatureStruct, groundHeight);

                column.groundHeightBlocks[columnIndex] = groundHeight;
                column.columnOceanWater[columnIndex] = oceanWater;
                column.columnLakeLevelBlocks[columnIndex] = lakeWater
                        ? terrainFeatureStruct.getLakeLevelBlocks()
                        : WorldSetting.LAKE_LEVEL_UNDEFINED;

                int landHeight = groundHeight;
                long canonicalX = column.surfacePointStruct.toHomeBlockX(localX, localZ);
                long canonicalZ = column.surfacePointStruct.toHomeBlockZ(localX, localZ);

                resolveColumnRiver(column, worldHandle, canonicalX, canonicalZ, columnIndex, terrainFeatureStruct,
                        true);
                groundHeight = column.groundHeightBlocks[columnIndex];

                int macroCorner = pickMacroCorner(seed, canonicalX, canonicalZ, localX, localZ);

                resolveColumnDressing(
                        column, seed, canonicalX, canonicalZ, localX, localZ, columnIndex, macroCorner,
                        terrainFeatureStruct);
                resolveRiverDressing(column, columnIndex, landHeight);
                resolveColumnSmoothing(column, localX, localZ, columnIndex, terrainFeatureStruct);
                resolveColumnCarving(
                        column, seed, worldOffsetX + localX, worldOffsetZ + localZ,
                        localX, localZ, columnIndex, terrainFeatureStruct);

                int top = resolveColumnTop(column, columnIndex, OceanSetting.OCEAN_TIDE_BAND_MAX_Y);

                if (column.columnTunnelFloorY[columnIndex] != WorldSetting.RIVER_LEVEL_NONE) {
                    column.riverMinY = Math.min(column.riverMinY, column.columnTunnelFloorY[columnIndex] - 1);
                    column.riverMaxY = Math.max(column.riverMaxY, column.columnTunnelCeilingY[columnIndex]);
                }

                if (groundHeight > maxGroundHeight)
                    maxGroundHeight = groundHeight;

                if (groundHeight < minGroundHeight)
                    minGroundHeight = groundHeight;

                if (top > columnTop)
                    columnTop = top;

                if (!oceanWater)
                    allOceanWater = false;
            }
        }

        column.columnMaxGroundHeightBlocks = maxGroundHeight;
        column.columnMinGroundHeightBlocks = minGroundHeight;
        column.columnTopBlocks = columnTop;
        column.allOceanWater = allOceanWater;
    }

    private void resolveColumnRiver(
            TerrainColumnAsyncContainer column,
            WorldHandle worldHandle,
            long worldX,
            long worldZ,
            int columnIndex,
            TerrainFeatureStruct terrainFeatureStruct,
            boolean chunkGathered) {

        RiverColumnStruct riverColumnStruct = resolveRiver(
                column, worldHandle, worldX, worldZ, column.groundHeightBlocks[columnIndex], terrainFeatureStruct,
                chunkGathered);

        column.groundHeightBlocks[columnIndex] = riverColumnStruct.getGroundHeightBlocks();

        if (riverColumnStruct.hasWater())
            column.columnLakeLevelBlocks[columnIndex] = riverColumnStruct.getWaterLevelBlocks();

        column.columnFlow[columnIndex] =
                LiquidFlowUtility.turn(riverColumnStruct.getFlow(), -column.surfacePointStruct.getHomeTurns());

        column.columnTunnelFloorY[columnIndex] = riverColumnStruct.getTunnelFloorY();
        column.columnTunnelCeilingY[columnIndex] = riverColumnStruct.getTunnelCeilingY();
        column.columnTunnelLevelY[columnIndex] = riverColumnStruct.getTunnelLevelY();
        column.columnTunnelBedBlockID[columnIndex] = riverColumnStruct.hasTunnel()
                ? resolveSurfaceProfile(riverColumnStruct.getBiome()).riverBedBlockID
                : stoneBlockId;
    }

    private RiverColumnStruct resolveRiver(
            TerrainColumnAsyncContainer column,
            WorldHandle worldHandle,
            long worldX,
            long worldZ,
            int groundHeight,
            TerrainFeatureStruct terrainFeatureStruct,
            boolean chunkGathered) {

        boolean oceanWater = TerrainShapeUtility.isOceanReached(terrainFeatureStruct);
        boolean lakeWater = TerrainShapeUtility.isLakeCovered(terrainFeatureStruct, groundHeight);
        int lakeRimLevel = resolveLakeRimLevel(terrainFeatureStruct, groundHeight);

        if (chunkGathered)
            riverManager.resolveColumn(column.riverGatherStruct, worldX, worldZ,
                    groundHeight, oceanWater, lakeWater, lakeRimLevel, column.riverColumnStruct);
        else
            riverManager.resolvePoint(worldHandle, worldX, worldZ,
                    groundHeight, oceanWater, lakeWater, lakeRimLevel, column.riverColumnStruct);

        return column.riverColumnStruct;
    }

    private int resolveLakeRimLevel(TerrainFeatureStruct terrainFeatureStruct, int groundHeight) {
        return terrainFeatureStruct.hasLake()
                && groundHeight <= terrainFeatureStruct.getLakeLevelBlocks() + WorldSetting.LAKE_RIM_BLOCKS
                ? groundHeight
                : WorldSetting.RIVER_LEVEL_NONE;
    }

    private void resolveRiverDressing(TerrainColumnAsyncContainer column, int columnIndex, int landHeight) {

        RiverColumnStruct riverColumnStruct = column.riverColumnStruct;
        byte zone = riverColumnStruct.getZone();

        if (zone == WorldSetting.RIVER_COLUMN_ZONE_NONE || zone == WorldSetting.RIVER_COLUMN_ZONE_TUNNEL)
            return;

        if (zone == WorldSetting.RIVER_COLUMN_ZONE_WALL
                && landHeight - column.groundHeightBlocks[columnIndex] < WorldSetting.RIVER_WALL_DRESS_BLOCKS)
            return;

        TerrainSurfaceProfileStruct terrainSurfaceProfileStruct = resolveSurfaceProfile(riverColumnStruct.getBiome());

        switch (zone) {

            case WorldSetting.RIVER_COLUMN_ZONE_BANK -> {
                boolean surface = terrainSurfaceProfileStruct.riverBankBlockID
                        == terrainSurfaceProfileStruct.surfaceBlockID;

                column.columnTopBlockID[columnIndex] = terrainSurfaceProfileStruct.riverBankBlockID;
                column.columnFillBlockID[columnIndex] = surface ? terrainSurfaceProfileStruct.subsurfaceBlockID
                        : terrainSurfaceProfileStruct.riverBankBlockID;
                column.columnTopCoverage[columnIndex] = surface ? terrainSurfaceProfileStruct.surfaceCoverage
                        : WorldSetting.COVERAGE_NONE;
            }

            case WorldSetting.RIVER_COLUMN_ZONE_WALL -> {
                column.columnTopBlockID[columnIndex] = terrainSurfaceProfileStruct.riverWallBlockID;
                column.columnFillBlockID[columnIndex] = terrainSurfaceProfileStruct.riverWallBlockID;
                column.columnTopCoverage[columnIndex] = terrainSurfaceProfileStruct.riverWallBlockID
                        == terrainSurfaceProfileStruct.rockBlockID
                        ? terrainSurfaceProfileStruct.rockCoverage
                        : WorldSetting.COVERAGE_NONE;
            }

            default -> {
                column.columnTopBlockID[columnIndex] = terrainSurfaceProfileStruct.riverBedBlockID;
                column.columnFillBlockID[columnIndex] = terrainSurfaceProfileStruct.riverBedBlockID;
                column.columnTopCoverage[columnIndex] = WorldSetting.COVERAGE_NONE;
            }
        }
    }

    private void resolveColumnDressing(
            TerrainColumnAsyncContainer column,
            long seed,
            long worldX, long worldZ,
            int localX, int localZ,
            int columnIndex,
            int macroCorner,
            TerrainFeatureStruct terrainFeatureStruct) {

        int groundHeight = column.groundHeightBlocks[columnIndex];
        float slope = computeColumnSlope(column.cornerHeightBlocks, localX, localZ);
        boolean oceanWater = column.columnOceanWater[columnIndex];

        int waterLevel = WorldSetting.LAKE_LEVEL_UNDEFINED;

        if (oceanWater)
            waterLevel = OceanSetting.OCEAN_TIDE_BAND_MAX_Y;
        else if (terrainFeatureStruct.hasLake()
                && terrainFeatureStruct.getLakeWeight() >= WorldSetting.LAKE_RIM_FULL_WEIGHT)
            waterLevel = terrainFeatureStruct.getLakeLevelBlocks();

        boolean submerged = (oceanWater && groundHeight < OceanSetting.OCEAN_TIDE_BAND_MAX_Y)
                || column.columnLakeLevelBlocks[columnIndex] != WorldSetting.LAKE_LEVEL_UNDEFINED;
        boolean shore = waterLevel != WorldSetting.LAKE_LEVEL_UNDEFINED
                && groundHeight <= waterLevel + WorldSetting.TERRAIN_BEACH_HEIGHT_RANGE_BLOCKS
                && slope <= WorldSetting.TERRAIN_BEACH_MAX_SLOPE;

        TerrainSurfaceProfileStruct waterTerrainSurfaceProfileStruct = column.macroProfile[macroCorner];
        TerrainSurfaceProfileStruct inlandTerrainSurfaceProfileStruct = column.macroInlandProfile[macroCorner];
        TerrainSurfaceProfileStruct terrainSurfaceProfileStruct = submerged
                || shore ? waterTerrainSurfaceProfileStruct : inlandTerrainSurfaceProfileStruct;

        if (slope >= terrainSurfaceProfileStruct.rockSlope) {
            column.columnTopBlockID[columnIndex] = terrainSurfaceProfileStruct.rockBlockID;
            column.columnFillBlockID[columnIndex] = terrainSurfaceProfileStruct.rockBlockID;
            column.columnTopCoverage[columnIndex] = resolveColumnCoverage(
                    terrainSurfaceProfileStruct.rockCoverage, terrainSurfaceProfileStruct.rockCoverageVariance, seed,
                    worldX, worldZ);
        } else if (submerged || shore) {
            column.columnTopBlockID[columnIndex] = waterTerrainSurfaceProfileStruct.underwaterBlockID;
            column.columnFillBlockID[columnIndex] = waterTerrainSurfaceProfileStruct.underwaterBlockID;
            column.columnTopCoverage[columnIndex] = resolveColumnCoverage(
                    waterTerrainSurfaceProfileStruct.underwaterCoverage,
                    waterTerrainSurfaceProfileStruct.underwaterCoverageVariance, seed, worldX, worldZ);
        } else {
            column.columnTopBlockID[columnIndex] = inlandTerrainSurfaceProfileStruct.surfaceBlockID;
            column.columnFillBlockID[columnIndex] = inlandTerrainSurfaceProfileStruct.subsurfaceBlockID;
            column.columnTopCoverage[columnIndex] = resolveColumnCoverage(
                    inlandTerrainSurfaceProfileStruct.surfaceCoverage,
                    inlandTerrainSurfaceProfileStruct.surfaceCoverageVariance, seed, worldX, worldZ);
        }

        column.columnRockBlockID[columnIndex] = terrainSurfaceProfileStruct.rockBlockID;
        column.columnProfile[columnIndex] = terrainSurfaceProfileStruct;
    }

    private short resolveColumnCoverage(short coverage, int variance, long seed, long worldX, long worldZ) {

        if (variance == 0 || !CoverageUtility.isCovered(coverage))
            return coverage;

        int patch = WorldSetting.BIOME_COVERING_VARIANCE_PATCH_BLOCKS;
        float roll = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                seed ^ WorldSetting.BIOME_COVERING_VARIANCE_SALT,
                (int) Math.floorDiv(worldX, patch),
                (int) Math.floorDiv(worldZ, patch)));

        return CoverageUtility.addLevels(coverage, -(int) (roll * (variance + 1)));
    }

    private float computeColumnSlope(float[] cornerHeights, int localX, int localZ) {

        int cornersPerAxis = WorldSetting.TERRAIN_COLUMN_CORNERS_PER_AXIS;
        int corner00 = localZ * cornersPerAxis + localX;
        int corner01 = corner00 + cornersPerAxis;

        float height00 = cornerHeights[corner00];
        float height10 = cornerHeights[corner00 + 1];
        float height01 = cornerHeights[corner01];
        float height11 = cornerHeights[corner01 + 1];

        float slopeX = ((height10 + height11) - (height00 + height01)) * EngineSetting.HALF;
        float slopeZ = ((height01 + height11) - (height00 + height10)) * EngineSetting.HALF;

        return (float) Math.sqrt(slopeX * slopeX + slopeZ * slopeZ);
    }

    private void resolveColumnSmoothing(
            TerrainColumnAsyncContainer column,
            int localX, int localZ,
            int columnIndex,
            TerrainFeatureStruct terrainFeatureStruct) {

        int groundHeight = column.groundHeightBlocks[columnIndex];
        int groundMask = GeometrySetting.SUB_BLOCK_MASK_FULL;
        int capMask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        boolean besideStillWater = terrainFeatureStruct.hasLake()
                && groundHeight <= terrainFeatureStruct.getLakeLevelBlocks() + WorldSetting.LAKE_RIM_BLOCKS;
        byte riverZone = column.riverColumnStruct.getZone();
        boolean riverShaped = riverZone != WorldSetting.RIVER_COLUMN_ZONE_NONE
                && riverZone != WorldSetting.RIVER_COLUMN_ZONE_TUNNEL;

        if (groundHeight > OceanSetting.OCEAN_TIDE_BAND_MAX_Y && !besideStillWater && !riverShaped) {

            int cornersPerAxis = WorldSetting.TERRAIN_COLUMN_CORNERS_PER_AXIS;
            float threshold = GeometrySetting.SUB_BLOCK_SMOOTHING_THRESHOLD_BLOCKS;

            for (int quadrantZ = 0; quadrantZ < EngineSetting.SUB_BLOCK_DIVISIONS; quadrantZ++) {
                for (int quadrantX = 0; quadrantX < EngineSetting.SUB_BLOCK_DIVISIONS; quadrantX++) {

                    int cornerIndex = (localZ + quadrantZ) * cornersPerAxis + (localX + quadrantX);
                    float rise = column.cornerHeightBlocks[cornerIndex] - groundHeight;

                    if (rise >= threshold)
                        capMask |= SubBlockUtility.getOctantBit(
                                SubBlockUtility.getOctant(quadrantX, 0, quadrantZ));
                    else if (-rise >= threshold)
                        groundMask &= ~SubBlockUtility.getOctantBit(
                                SubBlockUtility.getOctant(quadrantX, 1, quadrantZ));
                }
            }
        }

        column.columnGroundMask[columnIndex] = (byte) groundMask;
        column.columnCapMask[columnIndex] = (byte) capMask;
    }

    private void resolveColumnCarving(
            TerrainColumnAsyncContainer column,
            long seed,
            long worldX, long worldZ,
            int localX, int localZ,
            int columnIndex,
            TerrainFeatureStruct terrainFeatureStruct) {

        int groundHeight = column.groundHeightBlocks[columnIndex];
        boolean oceanWater = column.columnOceanWater[columnIndex];
        boolean oceanFlooded = oceanWater && groundHeight < seaLevel;
        boolean lakeWater = column.columnLakeLevelBlocks[columnIndex] != WorldSetting.LAKE_LEVEL_UNDEFINED;
        float coastalWeight = terrainFeatureStruct.getCoastalWeight();

        byte seaZone = WorldSetting.TERRAIN_COLUMN_SEA_ZONE_NONE;

        if (coastalWeight >= WorldSetting.CAVE_SEA_FLOOD_WEIGHT)
            seaZone = WorldSetting.TERRAIN_COLUMN_SEA_ZONE_FLOOD;
        else if (coastalWeight >= WorldSetting.CAVE_SEA_BARRIER_WEIGHT)
            seaZone = WorldSetting.TERRAIN_COLUMN_SEA_ZONE_BARRIER;

        boolean seaFlood = seaZone == WorldSetting.TERRAIN_COLUMN_SEA_ZONE_FLOOD;
        boolean waterCovered = oceanFlooded || lakeWater
                || (seaFlood && groundHeight < OceanSetting.OCEAN_TIDE_BAND_MAX_Y + WorldSetting.CAVE_ROOF_BLOCKS);
        boolean entrance = terrainFeatureStruct.hasCaveEntrances() && !lakeWater && (seaFlood || !waterCovered)
                && TerrainCarveUtility.isEntrance(seed, column.surfacePointStruct.resolve(worldX, worldZ));

        int roof = TerrainCarveUtility.computeRoofBlocks(
                computeColumnSlope(column.cornerHeightBlocks, localX, localZ));

        if (entrance)
            roof = 0;
        else if (waterCovered)
            roof = Math.max(roof, WorldSetting.CAVE_WATER_ROOF_BLOCKS);

        int caveCeiling = groundHeight - roof;

        if (terrainFeatureStruct.hasLake() && !oceanWater
                && terrainFeatureStruct.getLakeWeight() >= WorldSetting.CAVE_SURFACE_LAKE_GUARD_WEIGHT)
            caveCeiling = Math.min(
                    caveCeiling, terrainFeatureStruct.getLakeLevelBlocks()
                    - WorldSetting.CAVE_SURFACE_LAKE_GUARD_DEPTH_BLOCKS);

        caveCeiling = Math.min(caveCeiling, column.riverColumnStruct.getCaveCeilingMaxY());

        int caveFloor = Math.max(
                WorldSetting.CAVE_WORLD_FLOOR_BLOCKS,
                Math.max(terrainFeatureStruct.getCaveMinHeightBlocks(),
                groundHeight - terrainFeatureStruct.getCaveMaxDepthBlocks()));

        caveFloor = Math.max(caveFloor, column.riverColumnStruct.getCaveFloorMinY());

        if (!terrainFeatureStruct.hasCaves())
            caveCeiling = WorldSetting.TERRAIN_COLUMN_NO_CARVE;

        float rawHeight = column.cornerRawHeightBlocks[localZ * WorldSetting.TERRAIN_COLUMN_CORNERS_PER_AXIS + localX];
        float rawSlope = computeColumnSlope(column.cornerRawHeightBlocks, localX, localZ);
        float shoreDistance = TerrainShapeUtility.computeShoreDistanceBlocks(rawHeight, rawSlope);
        boolean seaFeatures = seaFlood
                && shoreDistance >= 0f
                && (terrainFeatureStruct.getCoastOverhangBlocks() > 0f || terrainFeatureStruct.getSeaCaves() > 0f);
        int seaCeiling = seaFeatures
                ? Math.min(groundHeight - WorldSetting.CAVE_ROOF_BLOCKS, seaFeatureCeilingY)
                : WorldSetting.TERRAIN_COLUMN_NO_CARVE;

        column.columnSeaZone[columnIndex] = seaZone;
        column.columnCaveFloorY[columnIndex] = caveFloor;
        column.columnCaveCeilingY[columnIndex] = caveCeiling;
        column.columnCaveTunnels[columnIndex] = terrainFeatureStruct.getCaveTunnels();
        column.columnCaveCaverns[columnIndex] = terrainFeatureStruct.getCaveCaverns();
        column.columnCaveNoodles[columnIndex] = terrainFeatureStruct.getCaveNoodles();
        column.columnCaveBarrier[columnIndex] = TerrainCarveUtility.computeBarrierWeight(coastalWeight);
        column.columnSeaCeilingY[columnIndex] = seaCeiling;
        column.columnShoreDistanceBlocks[columnIndex] = shoreDistance;
        column.columnFaceDistanceBlocks[columnIndex] = TerrainShapeUtility.computeCliffFaceDistanceBlocks(
                rawHeight, rawSlope);
        column.columnOverhangBlocks[columnIndex] = terrainFeatureStruct.getCoastOverhangBlocks();
        column.columnSeaCaves[columnIndex] = terrainFeatureStruct.getSeaCaves();

        column.maxCaveTunnels = Math.max(column.maxCaveTunnels, terrainFeatureStruct.getCaveTunnels());
        column.maxCaveCaverns = Math.max(column.maxCaveCaverns, terrainFeatureStruct.getCaveCaverns());
        column.maxCaveNoodles = Math.max(column.maxCaveNoodles, terrainFeatureStruct.getCaveNoodles());

        if (caveFloor <= caveCeiling) {
            column.carveMinY = Math.min(column.carveMinY, caveFloor);
            column.carveMaxY = Math.max(column.carveMaxY, caveCeiling);
        }

        if (seaCeiling >= seaFeatureFloorY) {
            column.carveMinY = Math.min(column.carveMinY, seaFeatureFloorY);
            column.carveMaxY = Math.max(column.carveMaxY, seaCeiling);
            column.hasSeaFeatures = true;
        }
    }

    private void resolveVeinPalette(
            WorldHandle worldHandle,
            TerrainColumnAsyncContainer column,
            long worldOffsetX,
            long worldOffsetZ) {

        column.veinCount = 0;
        column.veinMinY = Integer.MAX_VALUE;
        column.veinMaxY = Integer.MIN_VALUE;

        for (int columnIndex = 0; columnIndex < WorldSetting.TERRAIN_COLUMN_COLUMN_COUNT; columnIndex++) {

            int groundHeight = column.groundHeightBlocks[columnIndex];
            BiomeVeinStruct[] veins = column.columnProfile[columnIndex].veins;

            for (int i = 0; i < veins.length; i++)
                addVeinSlot(column, veins[i], groundHeight, groundHeight);
        }

        caveRegionBranch.collectProfiles(column.surfacePointStruct, worldOffsetX, worldOffsetZ, column.regionProfiles);

        for (int i = 0; i < column.regionProfiles.size(); i++) {

            BiomeVeinStruct[] veins = column.regionProfiles.get(i).veins;

            for (int j = 0; j < veins.length; j++)
                addVeinSlot(
                        column, veins[j], column.columnMinGroundHeightBlocks, column.columnMaxGroundHeightBlocks);
        }
    }

    private void addVeinSlot(
            TerrainColumnAsyncContainer column,
            BiomeVeinStruct biomeVeinStruct,
            int lowestGround,
            int highestGround) {

        int fromY = Math.max(biomeVeinStruct.getMinHeightBlocks(), lowestGround - biomeVeinStruct.getMaxDepthBlocks());
        int toY = Math.min(biomeVeinStruct.getMaxHeightBlocks(), highestGround);

        if (fromY > toY)
            return;

        int slot = findVeinSlot(column, biomeVeinStruct.getFieldSeed());

        if (slot == EngineSetting.INDEX_NOT_FOUND) {

            if (column.veinCount >= WorldSetting.TERRAIN_VEIN_PALETTE_MAX)
                return;

            slot = column.veinCount++;
            column.veinSeeds[slot] = biomeVeinStruct.getFieldSeed();
            column.veinSlotMinY[slot] = fromY;
            column.veinSlotMaxY[slot] = toY;
        } else {
            column.veinSlotMinY[slot] = Math.min(column.veinSlotMinY[slot], fromY);
            column.veinSlotMaxY[slot] = Math.max(column.veinSlotMaxY[slot], toY);
        }

        column.veinMinY = Math.min(column.veinMinY, fromY);
        column.veinMaxY = Math.max(column.veinMaxY, toY);
    }

    private int findVeinSlot(TerrainColumnAsyncContainer column, long fieldSeed) {

        for (int slot = 0; slot < column.veinCount; slot++)
            if (column.veinSeeds[slot] == fieldSeed)
                return slot;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void resolveTideFloors(WorldHandle worldHandle, long chunkCoordinate, TerrainColumnAsyncContainer column) {

        int bandMinY = OceanSetting.OCEAN_TIDE_BAND_MIN_Y;
        int bandMaxY = OceanSetting.OCEAN_TIDE_BAND_MAX_Y;
        boolean carvesBand = column.carveMinY <= bandMaxY && column.carveMaxY >= bandMinY;
        boolean hasTidalColumns = false;
        CaveFrameStruct caveFrameStruct =
                caveVolumeAsyncContainer.<CaveVolumeAsyncContainer>getInstance().chunkCaveFrameStruct;
        CaveDensityAsyncContainer fieldCaveDensityAsyncContainer = null;

        if (carvesBand) {
            caveCarveBranch.fillChunkFrame(worldHandle, chunkCoordinate, column, caveFrameStruct, bandMinY,
                    bandMaxY + 1);
            caveFrameStruct.clearLakeSites();
            fieldCaveDensityAsyncContainer = caveCarveBranch.bindField(caveFrameStruct, column);
        }

        for (int localX = 0; localX < CHUNK_SIZE; localX++) {
            for (int localZ = 0; localZ < CHUNK_SIZE; localZ++) {

                int columnIndex = localZ * CHUNK_SIZE + localX;
                int groundHeight = column.groundHeightBlocks[columnIndex];
                int tideFloor = WorldSetting.TERRAIN_COLUMN_NO_TIDE;

                if (column.columnOceanWater[columnIndex])
                    tideFloor = Math.max(groundHeight + 1, bandMinY);

                if (carvesBand && column.columnSeaZone[columnIndex] == WorldSetting.TERRAIN_COLUMN_SEA_ZONE_FLOOD) {

                    int topY = Math.min(Math.min(bandMaxY, groundHeight), tideFloor - 1);

                    fieldCaveDensityAsyncContainer.clearPoints();
                    caveCarveBranch.queueColumn(fieldCaveDensityAsyncContainer, columnIndex,
                            localX + EngineSetting.CELL_CENTER_OFFSET, localZ
                            + EngineSetting.CELL_CENTER_OFFSET, bandMinY, topY);
                    caveCarveBranch.computeField(fieldCaveDensityAsyncContainer);

                    for (int worldY = bandMinY; worldY <= topY; worldY++) {

                        float density = fieldCaveDensityAsyncContainer.getDensity(worldY - bandMinY);

                        if (caveCarveBranch.isCarved(caveFrameStruct, column, columnIndex, localX, worldY, localZ,
                                density)) {
                            tideFloor = worldY;
                            break;
                        }
                    }
                }

                column.columnTideFloorY[columnIndex] = tideFloor;

                if (tideFloor <= bandMaxY)
                    hasTidalColumns = true;
            }
        }

        column.hasTidalColumns = hasTidalColumns;
    }

    private int resolveColumnTop(TerrainColumnAsyncContainer column, int columnIndex, int topWaterY) {

        int groundHeight = column.groundHeightBlocks[columnIndex];
        int lakeLevel = column.columnLakeLevelBlocks[columnIndex];
        int top = column.columnOceanWater[columnIndex] ? Math.max(groundHeight, topWaterY) : groundHeight;

        if (lakeLevel != WorldSetting.LAKE_LEVEL_UNDEFINED)
            top = Math.max(top, lakeLevel);

        if (readMask(column.columnCapMask, columnIndex) != GeometrySetting.SUB_BLOCK_MASK_EMPTY)
            top = Math.max(top, groundHeight + 1);

        return top;
    }

    private int readMask(byte[] masks, int columnIndex) {
        return masks[columnIndex] & GeometrySetting.SUB_BLOCK_MASK_FULL;
    }

    private void applyCachedColumn(
            TerrainColumnAsyncContainer column,
            WorldHandle worldHandle,
            long chunkCoordinate,
            GenerationCacheStruct terrainGenerationCacheStruct) {

        terrainGenerationCacheStruct.applyTo(column);

        column.computedWorldHandle = worldHandle;
        column.computedChunkCoordinate = chunkCoordinate;
        column.hasComputedColumn = true;
    }

    // Veins \\

    private void resolveVeinSlots(TerrainColumnAsyncContainer column, int columnIndex) {

        BiomeVeinStruct[] veins = column.columnProfile[columnIndex].veins;

        for (int i = 0; i < veins.length; i++)
            column.veinSlots[i] = findVeinSlot(column, veins[i].getFieldSeed());
    }

    private short resolveCellContent(
            TerrainColumnAsyncContainer column,
            int columnIndex,
            TerrainCaveProfileStruct terrainCaveProfileStruct,
            int localX, int localZ,
            int worldY,
            int latticeOriginY,
            short blockID) {

        TerrainSurfaceProfileStruct terrainSurfaceProfileStruct = column.columnProfile[columnIndex];
        int groundHeight = column.groundHeightBlocks[columnIndex];

        TerrainCarveUtility.resolveLatticePoint(
                column.veinLatticePointStruct, WorldSetting.CAVE_LATTICE_SIDE, WorldSetting.CAVE_LATTICE_SIDE,
                column.veinCount * WorldSetting.CAVE_VEIN_CHANNELS_PER_VEIN,
                localX, worldY - latticeOriginY, localZ);

        for (int i = 0; i < terrainSurfaceProfileStruct.veins.length; i++) {

            if (!canHold(terrainSurfaceProfileStruct.veinContentIDs[i], blockID))
                continue;

            float richness = sampleVeinRichness(
                    column, terrainSurfaceProfileStruct.veins[i], column.veinSlots[i], worldY, groundHeight);

            if (richness > 0f)
                return packCellContent(terrainSurfaceProfileStruct.veinContentIDs[i], richness);
        }

        if (terrainCaveProfileStruct == null)
            return ContentSetting.CONTENT_NONE;

        for (int i = 0; i < terrainCaveProfileStruct.veins.length; i++) {

            if (!canHold(terrainCaveProfileStruct.veinContentIDs[i], blockID))
                continue;

            float richness = sampleVeinRichness(column, terrainCaveProfileStruct.veins[i],
                    findVeinSlot(column, terrainCaveProfileStruct.veins[i].getFieldSeed()), worldY, groundHeight);

            if (richness > 0f)
                return packCellContent(terrainCaveProfileStruct.veinContentIDs[i], richness);
        }

        return ContentSetting.CONTENT_NONE;
    }

    private boolean canHold(short contentID, short blockID) {
        return contentManager.getContentHandleFromContentID(contentID).canHost(blockID);
    }

    private short packCellContent(short contentID, float richness) {

        int maxAmount = contentManager.getContentHandleFromContentID(contentID).getMaxAmount();
        int amount = 1 + Math.round(Math.min(richness, 1f) * (maxAmount - 1));

        return ContentUtility.pack(contentID, amount);
    }

    private float sampleVeinRichness(
            TerrainColumnAsyncContainer column,
            BiomeVeinStruct biomeVeinStruct,
            int slot,
            int worldY,
            int groundHeight) {

        if (slot == EngineSetting.INDEX_NOT_FOUND
                || !column.activeVeins[slot]
                || worldY < biomeVeinStruct.getMinHeightBlocks()
                || worldY > biomeVeinStruct.getMaxHeightBlocks()
                || worldY < groundHeight - biomeVeinStruct.getMaxDepthBlocks())
            return 0f;

        int channel = slot * WorldSetting.CAVE_VEIN_CHANNELS_PER_VEIN;
        float gate = TerrainCarveUtility.sampleLatticePoint(
                column.veinLattice, column.veinLatticePointStruct, channel + WorldSetting.CAVE_CHANNEL_VEIN_GATE);

        if (!TerrainCarveUtility.isVeinGateOpen(gate, biomeVeinStruct))
            return 0f;

        float ribbon = TerrainCarveUtility.sampleLatticePoint(
                column.veinLattice, column.veinLatticePointStruct, channel + WorldSetting.CAVE_CHANNEL_VEIN_RIBBON);

        return TerrainCarveUtility.resolveVeinRichness(ribbon, biomeVeinStruct);
    }

    // Probe — any single block column \\

    public int probeGroundHeight(WorldHandle worldHandle, long worldX, long worldZ) {

        long wrappedX = WorldWrapUtility.wrapBlockX(worldHandle, worldX);
        long wrappedZ = WorldWrapUtility.wrapBlockZ(worldHandle, worldZ);

        TerrainColumnAsyncContainer probe = resolveProbeColumn(worldHandle, wrappedX, wrappedZ);

        int groundHeight = TerrainShapeUtility.finalizeGroundHeightBlocks(resolveShapedHeight(
                probe, (int) (wrappedX % CHUNK_SIZE), (int) (wrappedZ % CHUNK_SIZE)));

        return resolveRiver(probe, worldHandle, wrappedX, wrappedZ, groundHeight, probe.terrainFeatureStruct, false)
                .getGroundHeightBlocks();
    }

    public boolean probeFlooded(WorldHandle worldHandle, long worldX, long worldZ) {

        long wrappedX = WorldWrapUtility.wrapBlockX(worldHandle, worldX);
        long wrappedZ = WorldWrapUtility.wrapBlockZ(worldHandle, worldZ);

        TerrainColumnAsyncContainer probe = resolveProbeColumn(worldHandle, wrappedX, wrappedZ);

        int groundHeight = TerrainShapeUtility.finalizeGroundHeightBlocks(resolveShapedHeight(
                probe, (int) (wrappedX % CHUNK_SIZE), (int) (wrappedZ % CHUNK_SIZE)));

        if ((TerrainShapeUtility.isOceanReached(probe.terrainFeatureStruct) && groundHeight < seaLevel)
                || TerrainShapeUtility.isLakeCovered(probe.terrainFeatureStruct, groundHeight))
            return true;

        return resolveRiver(probe, worldHandle, wrappedX, wrappedZ, groundHeight, probe.terrainFeatureStruct,
                false).hasWater();
    }

    private TerrainColumnAsyncContainer resolveProbeColumn(WorldHandle worldHandle, long wrappedX, long wrappedZ) {

        TerrainColumnAsyncContainer probe = probeTerrainColumnAsyncContainer.getInstance();

        int chunkX = (int) (wrappedX / CHUNK_SIZE);
        int chunkZ = (int) (wrappedZ / CHUNK_SIZE);
        long chunkCoordinate = Coordinate2Long.pack(chunkX, chunkZ);

        if (probe.hasComputedColumn
                && probe.computedWorldHandle == worldHandle
                && probe.computedChunkCoordinate == chunkCoordinate)
            return probe;

        long seed = worldHandle.getSeed();
        long worldOffsetX = (long) chunkX * CHUNK_SIZE;
        long worldOffsetZ = (long) chunkZ * CHUNK_SIZE;

        probe.surfacePointStruct.setHome(worldHandle, chunkCoordinate, chunkCoordinate, 0);
        sampleMacroGrid(probe, seed, worldOffsetX, worldOffsetZ);
        sampleDetailGrid(probe, seed, worldOffsetX, worldOffsetZ);

        probe.computedWorldHandle = worldHandle;
        probe.computedChunkCoordinate = chunkCoordinate;
        probe.hasComputedColumn = true;

        return probe;
    }

    // Probe — caves down any single column \\

    public int probeCaveFloor(
            WorldHandle worldHandle,
            long worldX,
            long worldZ,
            int minY,
            int maxY,
            int clearanceBlocks) {
        return caveCarveBranch.probeCaveFloor(worldHandle, worldX, worldZ, minY, maxY, clearanceBlocks);
    }

    TerrainColumnAsyncContainer resolveProbeCaveColumn(WorldHandle worldHandle, long wrappedX, long wrappedZ) {

        TerrainColumnAsyncContainer probe = resolveProbeColumn(worldHandle, wrappedX, wrappedZ);

        int localX = (int) (wrappedX % CHUNK_SIZE);
        int localZ = (int) (wrappedZ % CHUNK_SIZE);
        int columnIndex = localZ * CHUNK_SIZE + localX;

        for (int cornerZ = localZ; cornerZ <= localZ + 1; cornerZ++)
            for (int cornerX = localX; cornerX <= localX + 1; cornerX++)
                resolveCornerHeight(probe, cornerX, cornerZ);

        blendFeatures(probe, localX, localZ);

        TerrainFeatureStruct terrainFeatureStruct = probe.terrainFeatureStruct;
        int groundHeight = TerrainShapeUtility.finalizeGroundHeightBlocks(
                probe.cornerHeightBlocks[localZ * WorldSetting.TERRAIN_COLUMN_CORNERS_PER_AXIS + localX]);

        probe.groundHeightBlocks[columnIndex] = groundHeight;
        probe.columnOceanWater[columnIndex] = TerrainShapeUtility.isOceanReached(terrainFeatureStruct);
        probe.columnLakeLevelBlocks[columnIndex] = TerrainShapeUtility.isLakeCovered(terrainFeatureStruct, groundHeight)
                ? terrainFeatureStruct.getLakeLevelBlocks()
                : WorldSetting.LAKE_LEVEL_UNDEFINED;
        probe.hasSeaFeatures = false;

        resolveColumnRiver(probe, worldHandle, wrappedX, wrappedZ, columnIndex, terrainFeatureStruct, false);

        resolveColumnCarving(probe, worldHandle.getSeed(), wrappedX, wrappedZ, localX, localZ, columnIndex,
                terrainFeatureStruct);

        return probe;
    }

    void probeCaveSite(WorldHandle worldHandle, long worldX, long worldZ, CaveProbeAsyncContainer probe) {

        TerrainFeatureStruct terrainFeatureStruct = probe.terrainFeatureStruct;
        CaveSiteProbeStruct pointCaveSiteProbeStruct = probe.pointCaveSiteProbeStruct;

        float shapedHeight = sampleShapedHeight(
                resolveSamplePoint(
                        worldHandle,
                        WorldWrapUtility.wrapBlockX(worldHandle, worldX),
                        WorldWrapUtility.wrapBlockZ(worldHandle, worldZ)),
                probe.biomeBlendStruct, terrainFeatureStruct);
        int groundHeight = TerrainShapeUtility.finalizeGroundHeightBlocks(shapedHeight);

        pointCaveSiteProbeStruct.groundHeight = groundHeight;
        pointCaveSiteProbeStruct.dry = !TerrainShapeUtility.isOceanReached(terrainFeatureStruct)
                && !terrainFeatureStruct.hasLake()
                && terrainFeatureStruct.getCoastalWeight()
                        < WorldSetting.CAVE_SEA_BARRIER_WEIGHT - WorldSetting.CAVE_SEA_BARRIER_EDGE;
        pointCaveSiteProbeStruct.caveLakes = terrainFeatureStruct.hasCaves() ? terrainFeatureStruct.getCaveLakes() : 0f;
        pointCaveSiteProbeStruct.caveFloorY = Math.max(
                WorldSetting.CAVE_WORLD_FLOOR_BLOCKS,
                Math.max(terrainFeatureStruct.getCaveMinHeightBlocks(),
                groundHeight - terrainFeatureStruct.getCaveMaxDepthBlocks()));
    }

    // Surface — any single point \\

    public void sampleSurface(
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            TerrainSurfaceSampleStruct outTerrainSurfaceSampleStruct) {
        sampleSurface(worldHandle, worldX, worldZ, 0.0, outTerrainSurfaceSampleStruct);
    }

    public void sampleSurface(
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            double spacingBlocks,
            TerrainSurfaceSampleStruct outTerrainSurfaceSampleStruct) {

        sampleLand(worldHandle, worldX, worldZ, outTerrainSurfaceSampleStruct);
        overlayRiver(worldHandle, worldX, worldZ, spacingBlocks, outTerrainSurfaceSampleStruct);

        TerrainFeatureStruct terrainFeatureStruct = outTerrainSurfaceSampleStruct.getFeatures();
        int groundHeight =
                TerrainShapeUtility.finalizeGroundHeightBlocks(outTerrainSurfaceSampleStruct.groundHeightBlocks);
        boolean lakeShore = terrainFeatureStruct.hasLake()
                && terrainFeatureStruct.getLakeWeight() >= WorldSetting.LAKE_RIM_FULL_WEIGHT
                && groundHeight
                <= terrainFeatureStruct.getLakeLevelBlocks() + WorldSetting.TERRAIN_BEACH_HEIGHT_RANGE_BLOCKS;

        resolveSurfaceColors(outTerrainSurfaceSampleStruct, outTerrainSurfaceSampleStruct.lakeWater || lakeShore
                || (TerrainShapeUtility.isOceanReached(terrainFeatureStruct)
                        && groundHeight <= OceanSetting.OCEAN_TIDE_BAND_MAX_Y
                                + WorldSetting.TERRAIN_BEACH_HEIGHT_RANGE_BLOCKS));
    }

    public void sampleLand(
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            TerrainSurfaceSampleStruct outTerrainSurfaceSampleStruct) {

        TerrainFeatureStruct terrainFeatureStruct = outTerrainSurfaceSampleStruct.getFeatures();
        SurfacePointStruct surfacePointStruct = outTerrainSurfaceSampleStruct.getPoint();

        surfacePointStruct.setCanonicalHome(worldHandle, worldX, worldZ);

        float shapedHeight = sampleShapedHeight(surfacePointStruct.resolve(worldX, worldZ),
                outTerrainSurfaceSampleStruct.getBlend(), terrainFeatureStruct);
        int groundHeight = TerrainShapeUtility.finalizeGroundHeightBlocks(shapedHeight);
        boolean oceanReached = TerrainShapeUtility.isOceanReached(terrainFeatureStruct);
        boolean lakeWater = TerrainShapeUtility.isLakeCovered(terrainFeatureStruct, groundHeight);

        outTerrainSurfaceSampleStruct.groundHeightBlocks = shapedHeight;
        outTerrainSurfaceSampleStruct.openWater = oceanReached && groundHeight < seaLevel;
        outTerrainSurfaceSampleStruct.lakeWater = lakeWater;

        if (outTerrainSurfaceSampleStruct.openWater)
            outTerrainSurfaceSampleStruct.waterSurfaceBlocks = seaLevel;
        else if (lakeWater)
            outTerrainSurfaceSampleStruct.waterSurfaceBlocks = terrainFeatureStruct.getLakeLevelBlocks();
        else
            outTerrainSurfaceSampleStruct.waterSurfaceBlocks = shapedHeight;
    }

    private void overlayRiver(
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            double spacingBlocks,
            TerrainSurfaceSampleStruct terrainSurfaceSampleStruct) {

        if (terrainSurfaceSampleStruct.openWater)
            return;

        TerrainFeatureStruct terrainFeatureStruct = terrainSurfaceSampleStruct.getFeatures();
        int groundHeight =
                TerrainShapeUtility.finalizeGroundHeightBlocks(terrainSurfaceSampleStruct.groundHeightBlocks);
        RiverColumnStruct riverColumnStruct =
                probeTerrainColumnAsyncContainer.<TerrainColumnAsyncContainer>getInstance().riverColumnStruct;

        riverManager.resolveSample(worldHandle, worldX, worldZ, spacingBlocks, groundHeight,
                TerrainShapeUtility.isOceanReached(terrainFeatureStruct), terrainSurfaceSampleStruct.lakeWater,
                resolveLakeRimLevel(terrainFeatureStruct, groundHeight), riverColumnStruct);

        if (riverColumnStruct.getGroundHeightBlocks() != groundHeight)
            terrainSurfaceSampleStruct.groundHeightBlocks = riverColumnStruct.getGroundHeightBlocks();

        if (riverColumnStruct.hasWater()) {
            terrainSurfaceSampleStruct.lakeWater = true;
            terrainSurfaceSampleStruct.waterSurfaceBlocks = riverColumnStruct.getWaterLevelBlocks();
        }
    }

    private float sampleShapedHeight(
            SurfacePointStruct surfacePointStruct,
            BiomeBlendStruct outBiomeBlendStruct,
            TerrainFeatureStruct outTerrainFeatureStruct) {

        long seed = surfacePointStruct.getWorldHandle().getSeed();

        sampleTerrainField(surfacePointStruct, outBiomeBlendStruct);
        TerrainShapeUtility.resolveFeatures(seed, surfacePointStruct, outBiomeBlendStruct, outTerrainFeatureStruct);

        float macroShape = TerrainShapeUtility.computeMacroShapeBlocks(
                seed, surfacePointStruct, outBiomeBlendStruct,
                WorldElevationUtility.sampleElevation(surfacePointStruct));
        float ridge = TerrainShapeUtility.computeRidgeBlocks(seed, surfacePointStruct, outTerrainFeatureStruct);
        float detail = TerrainShapeUtility.computeDetailBlocks(seed, surfacePointStruct, outTerrainFeatureStruct);

        return TerrainShapeUtility.shapeGroundHeightBlocks(macroShape, ridge, detail, outTerrainFeatureStruct);
    }

    private void resolveSurfaceColors(
            TerrainSurfaceSampleStruct terrainSurfaceSampleStruct,
            boolean underwaterSurface) {

        BiomeBlendStruct biomeBlendStruct = terrainSurfaceSampleStruct.getBlend();
        boolean landDressing = !underwaterSurface && biomeBlendStruct.getOceanWeight() < 1f;

        float topRed = 0f;
        float topGreen = 0f;
        float topBlue = 0f;
        float sideRed = 0f;
        float sideGreen = 0f;
        float sideBlue = 0f;
        float weightSum = 0f;

        for (int i = 0; i < biomeBlendStruct.getCount(); i++) {

            BiomeHandle biomeHandle = biomeBlendStruct.getBiome(i);

            if (landDressing && biomeHandle.hasOceanWater())
                continue;

            TerrainSurfaceProfileStruct terrainSurfaceProfileStruct = resolveSurfaceProfile(biomeHandle);
            float weight = underwaterSurface ? biomeBlendStruct.getWeight(i) : biomeBlendStruct.getNaturalWeight(i);
            int topColor = underwaterSurface ? terrainSurfaceProfileStruct.underwaterTopColor
                    : terrainSurfaceProfileStruct.surfaceTopColor;
            int sideColor = underwaterSurface ? terrainSurfaceProfileStruct.underwaterSideColor
                    : terrainSurfaceProfileStruct.rockSideColor;

            topRed += PackedColorUtility.red(topColor) * weight;
            topGreen += PackedColorUtility.green(topColor) * weight;
            topBlue += PackedColorUtility.blue(topColor) * weight;
            sideRed += PackedColorUtility.red(sideColor) * weight;
            sideGreen += PackedColorUtility.green(sideColor) * weight;
            sideBlue += PackedColorUtility.blue(sideColor) * weight;
            weightSum += weight;
        }

        float inverse = weightSum > 0f ? 1f / weightSum : 0f;

        terrainSurfaceSampleStruct.topColor =
                PackedColorUtility.pack(topRed * inverse, topGreen * inverse, topBlue * inverse);
        terrainSurfaceSampleStruct.sideColor =
                PackedColorUtility.pack(sideRed * inverse, sideGreen * inverse, sideBlue * inverse);
    }

    public boolean sampleOpenWater(
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            BiomeBlendStruct outBiomeBlendStruct) {

        TerrainColumnAsyncContainer probe = probeTerrainColumnAsyncContainer.getInstance();
        float groundHeight =
                sampleGroundHeight(worldHandle, worldX, worldZ, outBiomeBlendStruct, probe.terrainFeatureStruct);

        return TerrainShapeUtility.isOceanReached(probe.terrainFeatureStruct) && groundHeight < seaLevel;
    }

    private float sampleGroundHeight(
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            BiomeBlendStruct outBiomeBlendStruct,
            TerrainFeatureStruct outTerrainFeatureStruct) {

        long seed = worldHandle.getSeed();
        SurfacePointStruct surfacePointStruct = resolveSamplePoint(worldHandle, worldX, worldZ);

        sampleTerrainField(surfacePointStruct, outBiomeBlendStruct);
        TerrainShapeUtility.resolveFeatures(seed, surfacePointStruct, outBiomeBlendStruct, outTerrainFeatureStruct);

        float macroShape = TerrainShapeUtility.computeMacroShapeBlocks(
                seed, surfacePointStruct, outBiomeBlendStruct,
                WorldElevationUtility.sampleElevation(surfacePointStruct));

        return TerrainShapeUtility.shapeGroundHeightBlocks(macroShape, 0f, 0f, outTerrainFeatureStruct);
    }

    // Still Water \\

    private SurfacePointStruct resolveSamplePoint(WorldHandle worldHandle, double worldX, double worldZ) {

        SurfacePointStruct surfacePointStruct =
                probeTerrainColumnAsyncContainer.<TerrainColumnAsyncContainer>getInstance().sampleSurfacePointStruct;

        surfacePointStruct.setCanonicalHome(worldHandle, worldX, worldZ);

        return surfacePointStruct.resolve(worldX, worldZ);
    }

    private void sampleTerrainField(SurfacePointStruct surfacePointStruct, BiomeBlendStruct outBiomeBlendStruct) {

        biomeManager.sampleBiomeField(surfacePointStruct, outBiomeBlendStruct);

        for (int i = 0; i < outBiomeBlendStruct.getCount(); i++)
            if (outBiomeBlendStruct.getBiome(i).hasRelativeStillWater())
                outBiomeBlendStruct.setWaterLevelBlocks(i,
                        resolveLakeLevel(surfacePointStruct.getWorldHandle(), outBiomeBlendStruct, i));
    }

    private int resolveLakeLevel(WorldHandle worldHandle, BiomeBlendStruct biomeBlendStruct, int index) {

        StillWaterAsyncContainer scratch = stillWaterAsyncContainer.getInstance();
        long lakeHash = biomeBlendStruct.getLakeHash(index);
        int revision = biomeManager.getRevision();

        for (int slot = 0; slot < WorldSetting.LAKE_LEVEL_CACHE_SIZE; slot++)
            if (scratch.lakeWorlds[slot] == worldHandle
                    && scratch.lakeHashes[slot] == lakeHash
                    && scratch.lakeRevisions[slot] == revision)
                return scratch.lakeLevels[slot];

        double centerX = WorldWrapUtility.wrapBlockX(worldHandle, biomeBlendStruct.getLakeCenterX(index));
        double centerZ = WorldWrapUtility.wrapBlockZ(worldHandle, biomeBlendStruct.getLakeCenterZ(index));
        SurfacePointStruct heartSurfacePointStruct = scratch.surfacePointStruct;

        heartSurfacePointStruct.setCanonicalHome(worldHandle, centerX, centerZ);
        heartSurfacePointStruct.resolve(centerX, centerZ);
        biomeManager.sampleBiomeField(heartSurfacePointStruct, scratch.biomeBlendStruct);

        float groundBlocks = TerrainShapeUtility.computeBaseShapeBlocks(
                worldHandle.getSeed(), heartSurfacePointStruct, scratch.biomeBlendStruct,
                WorldElevationUtility.sampleElevation(heartSurfacePointStruct));

        int level = Math.max(
                WorldSetting.TERRAIN_MIN_HEIGHT_BLOCKS + 1,
                Math.min(WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS - 1,
                        Math.round(groundBlocks) + biomeBlendStruct.getLakeOffsetBlocks(index)));

        int slot = scratch.lakeNext;

        scratch.lakeNext = (slot + 1) % WorldSetting.LAKE_LEVEL_CACHE_SIZE;
        scratch.lakeHashes[slot] = lakeHash;
        scratch.lakeWorlds[slot] = worldHandle;
        scratch.lakeRevisions[slot] = revision;
        scratch.lakeLevels[slot] = level;

        return level;
    }

    // Grid Interpolation \\

    private void blendFeatures(TerrainColumnAsyncContainer column, int localX, int localZ) {

        int stride = WorldSetting.TERRAIN_MACRO_SAMPLE_STRIDE_BLOCKS;
        int samplesPerAxis = WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS;
        int maxCell = samplesPerAxis - EngineSetting.POINTS_PER_SEGMENT;

        int cellX = Math.min(localX / stride, maxCell);
        int cellZ = Math.min(localZ / stride, maxCell);

        float tx = (localX - cellX * stride) / (float) stride;
        float tz = (localZ - cellZ * stride) / (float) stride;

        int index00 = cellZ * samplesPerAxis + cellX;
        int index01 = index00 + samplesPerAxis;

        column.terrainFeatureStruct.blendBilinear(
                column.macroFeatures[index00],
                column.macroFeatures[index00 + 1],
                column.macroFeatures[index01],
                column.macroFeatures[index01 + 1],
                tx, tz);
    }

    private float sampleMacroBilinear(float[] grid, int localX, int localZ) {
        return sampleGridBilinear(
                grid, localX, localZ,
                WorldSetting.TERRAIN_MACRO_SAMPLE_STRIDE_BLOCKS,
                WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS);
    }

    private float sampleDetailBilinear(float[] grid, int localX, int localZ) {
        return sampleGridBilinear(
                grid, localX, localZ,
                WorldSetting.TERRAIN_DETAIL_SAMPLE_STRIDE_BLOCKS,
                WorldSetting.TERRAIN_COLUMN_DETAIL_SAMPLES_PER_AXIS);
    }

    private float sampleGridBilinear(float[] grid, int localX, int localZ, int stride, int samplesPerAxis) {

        int maxCell = samplesPerAxis - EngineSetting.POINTS_PER_SEGMENT;

        int cellX = Math.min(localX / stride, maxCell);
        int cellZ = Math.min(localZ / stride, maxCell);

        float tx = (localX - cellX * stride) / (float) stride;
        float tz = (localZ - cellZ * stride) / (float) stride;

        float v00 = grid[cellZ * samplesPerAxis + cellX];
        float v10 = grid[cellZ * samplesPerAxis + (cellX + 1)];
        float v01 = grid[(cellZ + 1) * samplesPerAxis + cellX];
        float v11 = grid[(cellZ + 1) * samplesPerAxis + (cellX + 1)];

        float top = v00 * (1f - tx) + v10 * tx;
        float bottom = v01 * (1f - tx) + v11 * tx;

        return top * (1f - tz) + bottom * tz;
    }

    private int pickMacroCorner(long seed, long worldX, long worldZ, int localX, int localZ) {

        int samplesPerAxis = WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS;
        int stride = WorldSetting.TERRAIN_MACRO_SAMPLE_STRIDE_BLOCKS;
        int maxCell = samplesPerAxis - EngineSetting.POINTS_PER_SEGMENT;

        int cellX = Math.min(localX / stride, maxCell);
        int cellZ = Math.min(localZ / stride, maxCell);

        float tx = (localX - cellX * stride) / (float) stride;
        float tz = (localZ - cellZ * stride) / (float) stride;

        int index00 = cellZ * samplesPerAxis + cellX;
        int index10 = index00 + 1;
        int index01 = index00 + samplesPerAxis;
        int index11 = index01 + 1;

        float weight00 = (1f - tx) * (1f - tz);
        float weight10 = tx * (1f - tz);
        float weight01 = (1f - tx) * tz;

        float roll = BiomeFieldUtility.hash01(
                seed ^ WorldSetting.BIOME_MATERIAL_DITHER_SEED
                        ^ (worldX * EngineSetting.HASH_FINALIZER_MULTIPLIER_1)
                        ^ (worldZ * EngineSetting.HASH_FINALIZER_MULTIPLIER_2));

        if (roll < weight00)
            return index00;

        roll -= weight00;

        if (roll < weight10)
            return index10;

        roll -= weight10;

        if (roll < weight01)
            return index01;

        return index11;
    }

    // Surface Profile \\

    TerrainSurfaceProfileStruct resolveSurfaceProfile(BiomeHandle biomeHandle) {

        if (surfaceProfileRevision == biomeManager.getRevision()) {

            TerrainSurfaceProfileStruct terrainSurfaceProfileStruct =
                    biomeID2SurfaceProfile.get(biomeHandle.getBiomeID());

            if (terrainSurfaceProfileStruct != null && terrainSurfaceProfileStruct.biomeHandle == biomeHandle)
                return terrainSurfaceProfileStruct;
        }

        return createSurfaceProfile(biomeHandle);
    }

    private synchronized TerrainSurfaceProfileStruct createSurfaceProfile(BiomeHandle biomeHandle) {

        int biomeRevision = biomeManager.getRevision();

        if (surfaceProfileRevision != biomeRevision) {
            biomeID2SurfaceProfile = new Short2ObjectOpenHashMap<>();
            surfaceProfileRevision = biomeRevision;
        }

        TerrainSurfaceProfileStruct terrainSurfaceProfileStruct = biomeID2SurfaceProfile.get(biomeHandle.getBiomeID());

        if (terrainSurfaceProfileStruct != null && terrainSurfaceProfileStruct.biomeHandle == biomeHandle)
            return terrainSurfaceProfileStruct;

        short surfaceBlockID = (short) blockManager.getBlockIDFromBlockName(biomeHandle.getSurfaceBlockName());
        short underwaterBlockID = (short) blockManager.getBlockIDFromBlockName(
                biomeHandle.getUnderwaterBlockName());
        short rockBlockID = (short) blockManager.getBlockIDFromBlockName(biomeHandle.getRockBlockName());

        String biomeName = biomeHandle.getBiomeName();
        short surfaceCoverage = resolveProfileCoverage(biomeName, biomeHandle.getSurfaceCovering(), surfaceBlockID);
        short underwaterCoverage = resolveProfileCoverage(
                biomeName, biomeHandle.getUnderwaterCovering(), underwaterBlockID);
        short rockCoverage = resolveProfileCoverage(biomeName, biomeHandle.getRockCovering(), rockBlockID);

        BiomeVeinStruct[] veins = biomeHandle.getVeins().toArray(new BiomeVeinStruct[0]);
        BiomeRiverStruct biomeRiverStruct = biomeHandle.getRiver();

        terrainSurfaceProfileStruct = new TerrainSurfaceProfileStruct(
                biomeHandle,
                surfaceBlockID,
                (short) blockManager.getBlockIDFromBlockName(biomeHandle.getSubsurfaceBlockName()),
                underwaterBlockID,
                rockBlockID,
                biomeHandle.getRockSlope(),
                (short) blockManager.getBlockIDFromBlockName(biomeRiverStruct.getBedBlockName()),
                (short) blockManager.getBlockIDFromBlockName(biomeRiverStruct.getBankBlockName()),
                (short) blockManager.getBlockIDFromBlockName(biomeRiverStruct.getWallBlockName()),
                surfaceCoverage,
                resolveProfileVariance(biomeHandle.getSurfaceCovering()),
                underwaterCoverage,
                resolveProfileVariance(biomeHandle.getUnderwaterCovering()),
                rockCoverage,
                resolveProfileVariance(biomeHandle.getRockCovering()),
                veins,
                resolveVeinContentIDs(veins),
                resolveCaveEntries(biomeHandle),
                resolveCoveredMapColor(biomeHandle, surfaceBlockID, surfaceCoverage, Direction3Vector.UP),
                resolveCoveredMapColor(biomeHandle, underwaterBlockID, underwaterCoverage, Direction3Vector.UP),
                resolveCoveredMapColor(biomeHandle, underwaterBlockID, underwaterCoverage, Direction3Vector.NORTH),
                resolveCoveredMapColor(biomeHandle, rockBlockID, rockCoverage, Direction3Vector.NORTH));

        Short2ObjectOpenHashMap<TerrainSurfaceProfileStruct> next = new Short2ObjectOpenHashMap<>(
                biomeID2SurfaceProfile);

        next.put(biomeHandle.getBiomeID(), terrainSurfaceProfileStruct);
        biomeID2SurfaceProfile = next;

        return terrainSurfaceProfileStruct;
    }

    private short[] resolveVeinContentIDs(BiomeVeinStruct[] veins) {

        short[] veinContentIDs = new short[veins.length];

        for (int i = 0; i < veins.length; i++)
            veinContentIDs[i] = contentManager.getContentHandleFromContentName(veins[i].getContentName())
                    .getContentID();

        return veinContentIDs;
    }

    private short resolveProfileCoverage(String ownerName, BiomeCoveringStruct biomeCoveringStruct, short hostBlockID) {

        if (biomeCoveringStruct == null)
            return WorldSetting.COVERAGE_NONE;

        return coveringManager.resolveCoverage(
                biomeCoveringStruct.getCoveringName(), biomeCoveringStruct.getLevel(), hostBlockID, ownerName);
    }

    private int resolveProfileVariance(BiomeCoveringStruct biomeCoveringStruct) {
        return biomeCoveringStruct != null ? biomeCoveringStruct.getVariance()
                : WorldSetting.DEFAULT_BIOME_COVERING_VARIANCE;
    }

    private int resolveCoveredMapColor(BiomeHandle biomeHandle, short blockID, short coverage, Direction3Vector face) {

        Color biomeTint = biomeHandle.getBiomeColor();

        return coveringManager.resolveCoveredColor(
                resolveMapColor(biomeHandle, blockID, face),
                coverage,
                PackedColorUtility.packUnit(biomeTint.r, biomeTint.g, biomeTint.b),
                face != Direction3Vector.UP);
    }

    private int resolveMapColor(BiomeHandle biomeHandle, short blockID, Direction3Vector face) {

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(blockID);

        if (blockHandle.hasMapColor())
            return blockHandle.getMapColorForFace(face);

        int biomeMapColor = biomeManager.getMapColor(biomeHandle);

        if (biomeMapColor != WorldSetting.BIOME_MAP_COLOR_UNDEFINED)
            return biomeMapColor;

        Color biomeColor = biomeHandle.getBiomeColor();

        return PackedColorUtility.packUnit(biomeColor.r, biomeColor.g, biomeColor.b);
    }

    private boolean resolveFillGeometryUniformity(TerrainColumnAsyncContainer column) {

        if (!isFullGeometry(stoneBlockId))
            return false;

        for (int i = 0; i < WorldSetting.TERRAIN_COLUMN_MACRO_SAMPLE_COUNT; i++)
            if (!isFullGeometryProfile(column.macroProfile[i]) || !isFullGeometryProfile(column.macroInlandProfile[i]))
                return false;

        return true;
    }

    private boolean isFullGeometryProfile(TerrainSurfaceProfileStruct terrainSurfaceProfileStruct) {

        if (!isFullGeometry(terrainSurfaceProfileStruct.surfaceBlockID)
                || !isFullGeometry(terrainSurfaceProfileStruct.subsurfaceBlockID)
                || !isFullGeometry(terrainSurfaceProfileStruct.underwaterBlockID)
                || !isFullGeometry(terrainSurfaceProfileStruct.rockBlockID))
            return false;

        return true;
    }

    private boolean isFullGeometry(short blockID) {
        return blockManager.getBlockHandleFromBlockID(blockID).getGeometry() == DynamicGeometryType.FULL;
    }

    // Cave Profile \\

    private TerrainCaveEntryStruct[] resolveCaveEntries(BiomeHandle biomeHandle) {

        ObjectArrayList<BiomeCaveBiomeStruct> caveBiomes = biomeHandle.getCaveBiomes();
        TerrainCaveEntryStruct[] caveEntries = new TerrainCaveEntryStruct[caveBiomes.size()];

        for (int i = 0; i < caveEntries.length; i++) {

            BiomeCaveBiomeStruct biomeCaveBiomeStruct = caveBiomes.get(i);

            caveEntries[i] = new TerrainCaveEntryStruct(
                    resolveCaveProfile(caveBiomeManager.getCaveBiomeHandleFromCaveBiomeName(
                            biomeCaveBiomeStruct.getCaveBiomeName())),
                    biomeCaveBiomeStruct.getChance(),
                    biomeCaveBiomeStruct.getMinHeightBlocks(),
                    biomeCaveBiomeStruct.getMaxHeightBlocks(),
                    biomeCaveBiomeStruct.getMaxDepthBlocks());
        }

        return caveEntries;
    }

    private synchronized TerrainCaveProfileStruct resolveCaveProfile(CaveBiomeHandle caveBiomeHandle) {

        TerrainCaveProfileStruct terrainCaveProfileStruct =
                caveBiomeID2CaveProfile.get(caveBiomeHandle.getCaveBiomeID());

        if (terrainCaveProfileStruct != null)
            return terrainCaveProfileStruct;

        String caveBiomeName = caveBiomeHandle.getCaveBiomeName();
        short rockBlockID = (short) blockManager.getBlockIDFromBlockName(caveBiomeHandle.getRockBlockName());
        short floorBlockID = (short) blockManager.getBlockIDFromBlockName(caveBiomeHandle.getFloorBlockName());
        short ceilingBlockID = (short) blockManager.getBlockIDFromBlockName(caveBiomeHandle.getCeilingBlockName());
        CaveSpeleothemStruct caveSpeleothemStruct = caveBiomeHandle.getSpeleothems();

        BiomeVeinStruct[] veins = caveBiomeHandle.getVeins().toArray(new BiomeVeinStruct[0]);

        terrainCaveProfileStruct = new TerrainCaveProfileStruct(
                caveBiomeHandle,
                rockBlockID,
                floorBlockID,
                ceilingBlockID,
                (short) blockManager.getBlockIDFromBlockName(caveBiomeHandle.getBedBlockName()),
                caveBiomeHandle.getShellBlocks(),
                resolveProfileCoverage(caveBiomeName, caveBiomeHandle.getFloorCovering(), floorBlockID),
                resolveProfileVariance(caveBiomeHandle.getFloorCovering()),
                resolveProfileCoverage(caveBiomeName, caveBiomeHandle.getWallCovering(), rockBlockID),
                resolveProfileVariance(caveBiomeHandle.getWallCovering()),
                resolveProfileCoverage(caveBiomeName, caveBiomeHandle.getCeilingCovering(), ceilingBlockID),
                resolveProfileVariance(caveBiomeHandle.getCeilingCovering()),
                caveSpeleothemStruct.hasSpeleothems(),
                caveSpeleothemStruct.hasSpeleothems()
                        ? (short) blockManager.getBlockIDFromBlockName(caveSpeleothemStruct.getBlockName())
                        : EngineSetting.REGISTRY_RESERVED_ID,
                caveSpeleothemStruct.getStalactites(),
                caveSpeleothemStruct.getStalagmites(),
                caveSpeleothemStruct.getMaxLengthBlocks(),
                caveSpeleothemStruct.getGiants(),
                caveSpeleothemStruct.getMaxGiantRadiusBlocks(),
                veins,
                resolveVeinContentIDs(veins));

        Short2ObjectOpenHashMap<TerrainCaveProfileStruct> next = new Short2ObjectOpenHashMap<>(
                caveBiomeID2CaveProfile);

        next.put(caveBiomeHandle.getCaveBiomeID(), terrainCaveProfileStruct);
        caveBiomeID2CaveProfile = next;

        return terrainCaveProfileStruct;
    }

    // Generator — once per subchunk \\

    public boolean generateSubChunk(WorldHandle worldHandle, long chunkCoordinate, SubChunkInstance subChunkInstance) {

        TerrainColumnAsyncContainer column = requireComputedColumn(chunkCoordinate);

        subChunkInstance.beginGeneration(column.biomeID);

        int offsetY = (int) subChunkInstance.getCoordinate() * CHUNK_SIZE;

        if (offsetY > column.columnTopBlocks) {
            subChunkInstance.markKnownEmpty();
            return true;
        }

        int surfaceDepth = WorldSetting.TERRAIN_SURFACE_DEPTH_BLOCKS;
        int subChunkTopY = offsetY + CHUNK_SIZE - 1;
        int lining = WorldSetting.CAVE_BIOME_MAX_SHELL_BLOCKS;

        boolean carves = offsetY <= column.carveMaxY + lining && subChunkTopY >= column.carveMinY - lining;
        boolean veins = column.veinCount > 0 && offsetY <= column.veinMaxY && subChunkTopY >= column.veinMinY;
        boolean tunnels = offsetY <= column.riverMaxY && subChunkTopY >= column.riverMinY;

        if (!carves && !veins && !tunnels && subChunkTopY + surfaceDepth <= column.columnMinGroundHeightBlocks) {
            subChunkInstance.markUniformFill(DynamicGeometryType.FULL, stoneBlockId);
            return true;
        }

        if (column.allOceanWater
                && offsetY > column.columnMaxGroundHeightBlocks
                && subChunkTopY < OceanSetting.OCEAN_TIDE_BAND_MIN_Y) {
            subChunkInstance.markUniformFill(DynamicGeometryType.LIQUID, waterBlockId);
            return true;
        }

        if (veins)
            fillVeinLattice(worldHandle, chunkCoordinate, column, offsetY);

        CaveVolumeAsyncContainer volume = null;

        if (carves) {
            volume = caveCarveBranch.carveVolume(worldHandle, chunkCoordinate, column, offsetY);
            caveDressingBranch.prepareFormations(worldHandle, chunkCoordinate, column, volume, offsetY);
        }

        BlockPaletteHandle blockPaletteHandle = subChunkInstance.getBlockPaletteHandle();

        int tideSurfaceLevels = column.tideSurfaceLevels;
        int topWaterY = TideUtility.getTopWaterY(tideSurfaceLevels);

        short uniformBlockID = airBlockId;
        boolean uniformKnown = false;
        boolean isUniform = true;
        boolean hasAirOrWater = false;

        for (int localX = 0; localX < CHUNK_SIZE; localX++) {
            for (int localZ = 0; localZ < CHUNK_SIZE; localZ++) {

                int columnIndex = localZ * CHUNK_SIZE + localX;

                int groundHeight = column.groundHeightBlocks[columnIndex];
                int lakeLevel = column.columnLakeLevelBlocks[columnIndex];
                int columnTop = resolveColumnTop(column, columnIndex, topWaterY);
                int groundMask = readMask(column.columnGroundMask, columnIndex);
                int capMask = readMask(column.columnCapMask, columnIndex);
                boolean seaFlood = column.columnSeaZone[columnIndex] == WorldSetting.TERRAIN_COLUMN_SEA_ZONE_FLOOD;

                if (offsetY > columnTop) {
                    hasAirOrWater = true;

                    if (isUniform) {
                        if (!uniformKnown) {
                            uniformBlockID = airBlockId;
                            uniformKnown = true;
                        } else if (uniformBlockID != airBlockId) {
                            isUniform = false;
                        }
                    }
                    continue;
                }

                short topBlockID = column.columnTopBlockID[columnIndex];
                short topCoverage = column.columnTopCoverage[columnIndex];
                short fillBlockID = column.columnFillBlockID[columnIndex];
                int tunnelFloorY = column.columnTunnelFloorY[columnIndex];
                int tunnelCeilingY = column.columnTunnelCeilingY[columnIndex];
                int tunnelLevelY = column.columnTunnelLevelY[columnIndex];
                boolean tunneled = tunnelFloorY != WorldSetting.RIVER_LEVEL_NONE;

                if (veins)
                    resolveVeinSlots(column, columnIndex);

                for (int localY = 0; localY < CHUNK_SIZE; localY++) {

                    int worldY = localY + offsetY;
                    int packedXYZ = Coordinate3Int.pack(localX, localY, localZ);
                    short resultBlockID;

                    if (worldY > columnTop) {
                        resultBlockID = airBlockId;
                        hasAirOrWater = true;
                    } else if (worldY == groundHeight + 1 && capMask != GeometrySetting.SUB_BLOCK_MASK_EMPTY) {
                        hasAirOrWater = true;
                        isUniform = false;

                        if (carves && volume.getSolidMask(localX, groundHeight, localZ)
                                == GeometrySetting.SUB_BLOCK_MASK_EMPTY) {
                            resultBlockID = airBlockId;
                        } else {
                            resultBlockID = topBlockID;
                            subChunkInstance.setSubBlocks(packedXYZ, topBlockID, capMask);
                            subChunkInstance.setCoverage(packedXYZ, topCoverage);
                        }
                    } else if (worldY > groundHeight && lakeLevel != WorldSetting.LAKE_LEVEL_UNDEFINED) {
                        resultBlockID = waterBlockId;
                        hasAirOrWater = true;
                        isUniform = false;
                        subChunkInstance.writeStillLiquid(packedXYZ, waterBlockId);
                    } else if (worldY > groundHeight) {
                        short level = TideUtility.getFillLevel(tideSurfaceLevels, worldY);

                        resultBlockID = waterBlockId;
                        hasAirOrWater = true;
                        subChunkInstance.writeTidalLiquid(packedXYZ, waterBlockId, level);

                        if (level < WorldSetting.LIQUID_LEVEL_MAX)
                            isUniform = false;
                    } else if (tunneled && worldY >= tunnelFloorY && worldY <= tunnelCeilingY) {
                        hasAirOrWater = true;
                        resultBlockID = airBlockId;

                        if (worldY <= tunnelLevelY) {
                            resultBlockID = waterBlockId;
                            isUniform = false;
                            subChunkInstance.writeStillLiquid(packedXYZ, waterBlockId);
                        }
                    } else {
                        byte state = carves
                                ? volume.getState(localX, worldY, localZ)
                                : WorldSetting.CAVE_VOLUME_STATE_SOLID;

                        if (state == WorldSetting.CAVE_VOLUME_STATE_HOLLOW
                                || state == WorldSetting.CAVE_VOLUME_STATE_LAKE
                                || state == WorldSetting.CAVE_VOLUME_STATE_SEA) {
                            hasAirOrWater = true;
                            resultBlockID = airBlockId;

                            if (state == WorldSetting.CAVE_VOLUME_STATE_LAKE) {
                                resultBlockID = waterBlockId;
                                isUniform = false;
                                subChunkInstance.writeStillLiquid(packedXYZ, waterBlockId);
                            } else if (seaFlood && worldY <= topWaterY) {
                                short level = TideUtility.getFillLevel(tideSurfaceLevels, worldY);

                                if (level > WorldSetting.LIQUID_LEVEL_EMPTY) {
                                    resultBlockID = waterBlockId;
                                    subChunkInstance.writeTidalLiquid(packedXYZ, waterBlockId, level);

                                    if (level < WorldSetting.LIQUID_LEVEL_MAX)
                                        isUniform = false;
                                }
                            } else if (state == WorldSetting.CAVE_VOLUME_STATE_HOLLOW) {
                                int speleothemMask = caveDressingBranch.resolveSpeleothemMask(
                                        worldHandle, chunkCoordinate, column, volume, localX, worldY, localZ);

                                if (speleothemMask != GeometrySetting.SUB_BLOCK_MASK_EMPTY) {
                                    resultBlockID = volume.speleothemBlockID;
                                    isUniform = false;
                                    subChunkInstance.setSubBlocks(packedXYZ, resultBlockID, speleothemMask);
                                }
                            }
                        } else {
                            int mask = worldY == groundHeight ? groundMask : GeometrySetting.SUB_BLOCK_MASK_FULL;

                            if (worldY == groundHeight)
                                resultBlockID = topBlockID;
                            else if (tunneled && worldY == tunnelFloorY - 1)
                                resultBlockID = column.columnTunnelBedBlockID[columnIndex];
                            else if (worldY > groundHeight - surfaceDepth)
                                resultBlockID = fillBlockID;
                            else
                                resultBlockID = stoneBlockId;

                            if (state == WorldSetting.CAVE_VOLUME_STATE_PARTIAL)
                                mask &= volume.getSolidMask(localX, worldY, localZ);

                            short coverage = worldY == groundHeight && resultBlockID == topBlockID
                                    ? topCoverage
                                    : WorldSetting.COVERAGE_NONE;
                            TerrainCaveProfileStruct terrainCaveProfileStruct = null;

                            if (carves) {
                                short dressedBlockID = caveDressingBranch.resolveRock(
                                        worldHandle, chunkCoordinate, column, volume, localX, worldY, localZ,
                                        resultBlockID, mask, stoneBlockId);

                                if (dressedBlockID != resultBlockID || CoverageUtility.isCovered(volume.cellCoverage))
                                    coverage = volume.cellCoverage;

                                resultBlockID = dressedBlockID;
                                terrainCaveProfileStruct = volume.cellTerrainCaveProfileStruct;

                                if (state == WorldSetting.CAVE_VOLUME_STATE_PARTIAL) {
                                    int speleothemMask = caveDressingBranch.resolveSpeleothemMask(
                                            worldHandle, chunkCoordinate, column, volume, localX, worldY, localZ);

                                    if ((speleothemMask & ~mask) != GeometrySetting.SUB_BLOCK_MASK_EMPTY) {
                                        mask |= speleothemMask;
                                        resultBlockID = volume.speleothemBlockID;
                                        coverage = WorldSetting.COVERAGE_NONE;
                                    }
                                }
                            }

                            if (mask == GeometrySetting.SUB_BLOCK_MASK_EMPTY) {
                                resultBlockID = airBlockId;
                                hasAirOrWater = true;
                            } else if (mask == GeometrySetting.SUB_BLOCK_MASK_FULL) {
                                blockPaletteHandle.setBlock(localX, localY, localZ, resultBlockID);
                            } else {
                                hasAirOrWater = true;
                                isUniform = false;
                                subChunkInstance.setSubBlocks(packedXYZ, resultBlockID, mask);
                            }

                            if (mask != GeometrySetting.SUB_BLOCK_MASK_EMPTY && CoverageUtility.isCovered(coverage)) {
                                subChunkInstance.setCoverage(packedXYZ, coverage);
                                isUniform = false;
                            }

                            short content = veins && mask == GeometrySetting.SUB_BLOCK_MASK_FULL
                                    ? resolveCellContent(
                                            column, columnIndex, terrainCaveProfileStruct, localX, localZ, worldY,
                                            offsetY,
                                            resultBlockID)
                                    : ContentSetting.CONTENT_NONE;

                            if (ContentUtility.isContained(content)) {
                                subChunkInstance.setContent(packedXYZ, content);
                                isUniform = false;
                            }
                        }
                    }

                    if (isUniform) {
                        if (!uniformKnown) {
                            uniformBlockID = resultBlockID;
                            uniformKnown = true;
                        } else if (uniformBlockID != resultBlockID) {
                            isUniform = false;
                        }
                    }
                }
            }
        }

        if (isUniform) {
            DynamicGeometryType uniformGeometry = uniformBlockID == airBlockId
                    ? DynamicGeometryType.NONE
                    : blockManager.getBlockHandleFromBlockID(uniformBlockID).getGeometry();

            subChunkInstance.collapseGeneratedUniform(uniformBlockID, uniformGeometry);
        } else if (!hasAirOrWater && column.allFillBlocksFullGeometry) {
            subChunkInstance.markOpaqueInterior();
        }

        return true;
    }

    private void fillVeinLattice(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer column,
            int offsetY) {

        int subChunkTopY = offsetY + CHUNK_SIZE - 1;

        for (int slot = 0; slot < column.veinCount; slot++)
            column.activeVeins[slot] = column.veinSlotMinY[slot] <= subChunkTopY
                    && column.veinSlotMaxY[slot] >= offsetY;

        TerrainCarveUtility.fillVeinLattice(
                worldHandle.getSeed(), column.surfacePointStruct,
                (long) Coordinate2Long.unpackX(chunkCoordinate) * CHUNK_SIZE, offsetY,
                (long) Coordinate2Long.unpackY(chunkCoordinate) * CHUNK_SIZE,
                WorldSetting.CAVE_LATTICE_SIDE, column.veinSeeds, column.activeVeins, column.veinCount,
                column.veinLattice);
    }

    private TerrainColumnAsyncContainer requireComputedColumn(long chunkCoordinate) {

        TerrainColumnAsyncContainer column = terrainColumnAsyncContainer.getInstance();

        if (!column.hasComputedColumn || column.computedChunkCoordinate != chunkCoordinate)
            throwException("Column data was read for a chunk whose column was never computed on this thread — "
                    + "computeColumn() must run once for this exact chunk coordinate first.");

        return column;
    }

    private TerrainSurfaceProfileStruct requireColumnProfile(long chunkCoordinate, int localX, int localZ) {
        return requireComputedColumn(chunkCoordinate).columnProfile[localZ * CHUNK_SIZE + localX];
    }

    // Accessible \\

    CaveVolumeAsyncContainer getCaveVolumeContainer() {
        return caveVolumeAsyncContainer;
    }

    CaveProbeAsyncContainer getCaveProbeContainer() {
        return caveProbeAsyncContainer;
    }

    public int getColumnGroundHeight(long chunkCoordinate, int localX, int localZ) {
        return requireComputedColumn(chunkCoordinate).groundHeightBlocks[localZ * CHUNK_SIZE + localX];
    }

    public int getColumnSurfaceTopY(long chunkCoordinate, int localX, int localZ) {

        TerrainColumnAsyncContainer column = requireComputedColumn(chunkCoordinate);
        int columnIndex = localZ * CHUNK_SIZE + localX;

        return readMask(column.columnCapMask, columnIndex) == GeometrySetting.SUB_BLOCK_MASK_EMPTY
                ? column.groundHeightBlocks[columnIndex]
                : column.groundHeightBlocks[columnIndex] + 1;
    }

    public int getColumnTopLayer(long chunkCoordinate, int localX, int localZ, int quadrantX, int quadrantZ) {

        TerrainColumnAsyncContainer column = requireComputedColumn(chunkCoordinate);
        int columnIndex = localZ * CHUNK_SIZE + localX;
        int groundTopLayer = (column.groundHeightBlocks[columnIndex] + 1) * EngineSetting.SUB_BLOCK_DIVISIONS;

        if (SubBlockUtility.hasOctant(
                readMask(column.columnCapMask, columnIndex), SubBlockUtility.getOctant(quadrantX, 0, quadrantZ)))
            return groundTopLayer + 1;

        return SubBlockUtility.hasOctant(
                readMask(column.columnGroundMask, columnIndex), SubBlockUtility.getOctant(quadrantX, 1, quadrantZ))
                        ? groundTopLayer
                        : groundTopLayer - 1;
    }

    public boolean isColumnFlooded(long chunkCoordinate, int localX, int localZ) {

        TerrainColumnAsyncContainer column = requireComputedColumn(chunkCoordinate);
        int columnIndex = localZ * CHUNK_SIZE + localX;

        return column.columnOceanWater[columnIndex]
                || column.columnLakeLevelBlocks[columnIndex] != WorldSetting.LAKE_LEVEL_UNDEFINED;
    }

    public short getColumnTopBlockID(long chunkCoordinate, int localX, int localZ) {
        return requireComputedColumn(chunkCoordinate).columnTopBlockID[localZ * CHUNK_SIZE + localX];
    }

    public short getColumnTopCoverage(long chunkCoordinate, int localX, int localZ) {
        return requireComputedColumn(chunkCoordinate).columnTopCoverage[localZ * CHUNK_SIZE + localX];
    }

    public short getColumnFillBlockID(long chunkCoordinate, int localX, int localZ) {
        return requireComputedColumn(chunkCoordinate).columnFillBlockID[localZ * CHUNK_SIZE + localX];
    }

    public short getColumnSoilBlockID(long chunkCoordinate, int localX, int localZ) {
        return requireColumnProfile(chunkCoordinate, localX, localZ).surfaceBlockID;
    }

    public short getColumnCliffBlockID(long chunkCoordinate, int localX, int localZ) {
        return requireColumnProfile(chunkCoordinate, localX, localZ).riverWallBlockID;
    }

    public short getColumnBankBlockID(long chunkCoordinate, int localX, int localZ) {
        return requireColumnProfile(chunkCoordinate, localX, localZ).riverBankBlockID;
    }

    public short getColumnBedBlockID(long chunkCoordinate, int localX, int localZ) {
        return requireColumnProfile(chunkCoordinate, localX, localZ).riverBedBlockID;
    }

    public void setColumnFlow(long chunkCoordinate, int localX, int localZ, byte flow) {

        TerrainColumnAsyncContainer column = requireComputedColumn(chunkCoordinate);
        int columnIndex = localZ * CHUNK_SIZE + localX;

        column.columnFlow[columnIndex] = flow;
        column.generationCacheStruct.setFlow(columnIndex, flow);
    }

    public int getColumnTideSurfaceLevels(long chunkCoordinate) {
        return requireComputedColumn(chunkCoordinate).tideSurfaceLevels;
    }
}

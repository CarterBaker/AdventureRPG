package application.bootstrap.worldpipeline.macrostreammanager;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.MacroMeshBranch;
import application.bootstrap.mappipeline.util.MapShadeUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.macrochunk.MacroChunkInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroDataSyncContainer;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

public class MacroBuildBranch extends BranchPackage {

    /*
     * Async — builds a macro's mesh on the MacroStreaming pool, away from
     * chunk streaming. The tile's lattice is sampled straight from the terrain
     * through WorldGenerationManager.sampleSurface(), at the resolution its
     * distance calls for: the ground with its detail, down to the sea floor,
     * colored from the average albedo of the blocks a chunk would dress it
     * with, and where the sea stands over it, which becomes the tile's patch
     * of the open water mask. Still water at its own level is no part of the
     * sea's plane, so the lattice rises to its surface and wears its water,
     * shaded by depth as the map shades it. A tile sampled finely enough
     * stands its trees in one by one through MacroTreeBranch, each where
     * chunk placement roots it, as a model of itself in its own bark and
     * leaves while the tile lies near the grid and as a flat stand-in beyond;
     * a coarser one raises a jagged canopy over the
     * woods instead, sampled by MacroCanopyBranch.
     * Either is laid into the tile's tree mesh apart from the land, and
     * settlements raise their buildings, walls and bridges and lay their
     * roads, sampled by MacroSettlementBranch from their plans and laid
     * after the land. No block, neighbor or chunk
     * is ever touched, and no tree is ever grown.
     * The target is read on the main thread when the build is reserved,
     * sampling runs outside the macro's lock since a reserved build pins the
     * macro, and only the assembly into its shared buffers runs under it.
     */

    // Internal
    private ThreadHandle threadHandle;
    private WorldGenerationManager worldGenerationManager;
    private MacroMeshBranch macroMeshBranch;
    private MacroCanopyBranch macroCanopyBranch;
    private MacroSettlementBranch macroSettlementBranch;
    private MacroTreeBranch macroTreeBranch;
    private MacroBuildAsyncContainer macroBuildAsyncContainer;

    // Settings
    private float tileSizeBlocks;
    private float surfaceOffsetBlocks;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.macroBuildAsyncContainer = create(MacroBuildAsyncContainer.class);

        // Settings
        this.tileSizeBlocks = WorldSetting.MACRO_TILE_SIZE_BLOCKS;
        this.surfaceOffsetBlocks = WorldSetting.MACRO_SURFACE_OFFSET_BLOCKS;
    }

    @Override
    protected void get() {

        // Internal
        this.threadHandle = getThreadHandleFromThreadName(WorldSetting.MACRO_STREAMING_THREAD_NAME);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.macroMeshBranch = get(MacroMeshBranch.class);
        this.macroCanopyBranch = get(MacroCanopyBranch.class);
        this.macroSettlementBranch = get(MacroSettlementBranch.class);
        this.macroTreeBranch = get(MacroTreeBranch.class);
    }

    // Build \\

    public void buildMacro(MacroChunkInstance macroChunkInstance) {

        MacroDataSyncContainer macroDataSyncContainer = macroChunkInstance.getMacroDataSyncContainer();
        WorldHandle worldHandle = macroChunkInstance.getWorldHandle();
        long coordinate = macroChunkInstance.getCoordinate();
        long homeChunk = macroChunkInstance.getHomeChunk();
        long homeCanonical = macroChunkInstance.getFrame().getCanonicalCoordinate();
        int homeTurns = macroChunkInstance.getFrame().getTurns();
        int cellsPerSide = macroChunkInstance.getTargetCellsPerSide();
        boolean treeModels = macroChunkInstance.isTargetTreeModels();

        executeAsync(threadHandle, () -> {

            MacroBuildAsyncContainer threadMacroBuildAsyncContainer = macroBuildAsyncContainer.getInstance();

            try {
                threadMacroBuildAsyncContainer.cellsPerSide = cellsPerSide;
                threadMacroBuildAsyncContainer.standIns = macroTreeBranch.drawsStandIns(cellsPerSide) || treeModels;
                threadMacroBuildAsyncContainer.treeModels = treeModels;
                threadMacroBuildAsyncContainer.homeSurfacePointStruct.setHome(worldHandle, homeChunk, homeCanonical,
                        homeTurns);
                sampleLattice(threadMacroBuildAsyncContainer, worldHandle, coordinate);
                macroTreeBranch.sampleStandIns(threadMacroBuildAsyncContainer, worldHandle, coordinate);

                macroDataSyncContainer.acquire();

                try {
                    macroMeshBranch.assembleLand(
                            threadMacroBuildAsyncContainer.cellsPerSide, threadMacroBuildAsyncContainer.heightBlocks,
                            threadMacroBuildAsyncContainer.topColors, threadMacroBuildAsyncContainer.sideColors,
                            threadMacroBuildAsyncContainer.minHeightBlocks, macroDataSyncContainer.getVertices(),
                            macroDataSyncContainer.getIndices());
                    macroMeshBranch.assembleRaised(
                            threadMacroBuildAsyncContainer.cellsPerSide, threadMacroBuildAsyncContainer.heightBlocks,
                            threadMacroBuildAsyncContainer.topColors, threadMacroBuildAsyncContainer.sideColors,
                            threadMacroBuildAsyncContainer.constructHeights,
                            threadMacroBuildAsyncContainer.constructTopColors,
                            threadMacroBuildAsyncContainer.constructSideColors,
                            threadMacroBuildAsyncContainer.constructCount, WorldSetting.SETTLEMENT_MACRO_SINK_BLOCKS,
                            macroDataSyncContainer.getVertices(), macroDataSyncContainer.getIndices());
                    macroDataSyncContainer.getTreeVertices().clear();
                    macroDataSyncContainer.getTreeIndices().clear();
                    macroMeshBranch.assembleRaised(
                            threadMacroBuildAsyncContainer.cellsPerSide, threadMacroBuildAsyncContainer.heightBlocks,
                            threadMacroBuildAsyncContainer.topColors, threadMacroBuildAsyncContainer.sideColors,
                            threadMacroBuildAsyncContainer.canopyHeights,
                            threadMacroBuildAsyncContainer.canopyTopColors,
                            threadMacroBuildAsyncContainer.canopySideColors,
                            threadMacroBuildAsyncContainer.canopyCount, WorldSetting.TREE_CANOPY_SINK_BLOCKS,
                            macroDataSyncContainer.getTreeVertices(), macroDataSyncContainer.getTreeIndices());
                    macroMeshBranch.assembleStandIns(
                            threadMacroBuildAsyncContainer.crownsMacroStandInStruct,
                            threadMacroBuildAsyncContainer.trunksMacroStandInStruct,
                            macroDataSyncContainer.getTreeVertices(), macroDataSyncContainer.getTreeIndices());
                    assembleWaterMask(threadMacroBuildAsyncContainer, macroDataSyncContainer.getWaterMask());
                    macroDataSyncContainer.getTreeBark().clear();
                    macroDataSyncContainer.getTreeBark().addAll(threadMacroBuildAsyncContainer.modelBark);
                    macroDataSyncContainer.getTreeLeaves().clear();
                    macroDataSyncContainer.getTreeLeaves().addAll(threadMacroBuildAsyncContainer.modelLeaves);
                    macroDataSyncContainer.getTreeImpostors().clear();
                    macroDataSyncContainer.getTreeImpostors().addAll(threadMacroBuildAsyncContainer.modelImpostors);
                    macroDataSyncContainer.markBuilt(cellsPerSide, treeModels);
                } finally {
                    macroDataSyncContainer.release();
                }
            } finally {
                macroDataSyncContainer.endWork();
                threadMacroBuildAsyncContainer.reset();
            }
        });
    }

    // Lattice \\

    private void sampleLattice(
            MacroBuildAsyncContainer macroBuildAsyncContainer,
            WorldHandle worldHandle,
            long coordinate) {

        double originX = (double) Coordinate2Long.unpackX(coordinate) * EngineSetting.CHUNK_SIZE;
        double originZ = (double) Coordinate2Long.unpackY(coordinate) * EngineSetting.CHUNK_SIZE;
        int samplesPerSide = macroBuildAsyncContainer.getSamplesPerSide();
        float cellSizeBlocks = tileSizeBlocks / macroBuildAsyncContainer.cellsPerSide;
        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = macroBuildAsyncContainer.terrainSurfaceSampleStruct;
        SurfacePointStruct homeSurfacePointStruct = macroBuildAsyncContainer.homeSurfacePointStruct;

        macroBuildAsyncContainer.minHeightBlocks = Float.MAX_VALUE;
        macroBuildAsyncContainer.openWaterCount = 0;
        macroBuildAsyncContainer.canopyCount = 0;
        macroBuildAsyncContainer.constructCount = 0;

        homeSurfacePointStruct.resolve(
                originX + tileSizeBlocks * EngineSetting.HALF,
                originZ + tileSizeBlocks * EngineSetting.HALF);
        macroSettlementBranch.gatherLayouts(
                macroBuildAsyncContainer, worldHandle, homeSurfacePointStruct.getCanonicalX(),
                homeSurfacePointStruct.getCanonicalZ(),
                cellSizeBlocks);

        for (int z = 0; z < samplesPerSide; z++) {
            for (int x = 0; x < samplesPerSide; x++) {

                int index = z * samplesPerSide + x;

                homeSurfacePointStruct.resolve(originX + x * cellSizeBlocks, originZ + z * cellSizeBlocks);

                double sampleX = homeSurfacePointStruct.getCanonicalX();
                double sampleZ = homeSurfacePointStruct.getCanonicalZ();

                worldGenerationManager.sampleSurface(worldHandle, sampleX, sampleZ, cellSizeBlocks,
                        terrainSurfaceSampleStruct);

                boolean lakeWater = terrainSurfaceSampleStruct.isLakeWater();
                int topColor = resolveTopColor(terrainSurfaceSampleStruct);
                float height = (lakeWater ? terrainSurfaceSampleStruct.getWaterSurfaceBlocks()
                        : terrainSurfaceSampleStruct.getGroundHeightBlocks())
                        + surfaceOffsetBlocks;

                macroBuildAsyncContainer.heightBlocks[index] = height;
                macroBuildAsyncContainer.topColors[index] = topColor;
                macroBuildAsyncContainer.sideColors[index] = lakeWater ? topColor
                        : terrainSurfaceSampleStruct.getSideColor();
                macroBuildAsyncContainer.openWater[index] = terrainSurfaceSampleStruct.isOpenWater();
                macroBuildAsyncContainer.stillWater[index] = lakeWater;
                macroBuildAsyncContainer.minHeightBlocks = Math.min(macroBuildAsyncContainer.minHeightBlocks, height);

                if (terrainSurfaceSampleStruct.isOpenWater())
                    macroBuildAsyncContainer.openWaterCount++;

                if (!macroBuildAsyncContainer.standIns)
                    macroCanopyBranch.sampleCanopy(macroBuildAsyncContainer, worldHandle, index, sampleX, sampleZ);

                macroSettlementBranch.sampleSettlement(macroBuildAsyncContainer, worldHandle, index, sampleX, sampleZ,
                        cellSizeBlocks);
            }
        }
    }

    private int resolveTopColor(TerrainSurfaceSampleStruct terrainSurfaceSampleStruct) {

        if (!terrainSurfaceSampleStruct.isLakeWater())
            return terrainSurfaceSampleStruct.getTopColor();

        return MapShadeUtility.shadeWater(
                terrainSurfaceSampleStruct.getTopColor(),
                terrainSurfaceSampleStruct.getWaterSurfaceBlocks()
                        - terrainSurfaceSampleStruct.getGroundHeightBlocks());
    }

    // Water Mask \\

    private void assembleWaterMask(MacroBuildAsyncContainer macroBuildAsyncContainer, byte[] waterMask) {

        int texelsPerTile = WorldSetting.MACRO_WATER_MASK_TEXELS_PER_TILE;
        int samplesPerSide = macroBuildAsyncContainer.getSamplesPerSide();
        int lastCell = macroBuildAsyncContainer.cellsPerSide - 1;
        float cellsPerTexel = (float) macroBuildAsyncContainer.cellsPerSide / texelsPerTile;
        boolean anyOpen = macroBuildAsyncContainer.openWaterCount > 0;

        for (int z = 0; z < texelsPerTile; z++) {
            for (int x = 0; x < texelsPerTile; x++) {

                int cellX = Math.min((int) ((x + EngineSetting.CELL_CENTER_OFFSET) * cellsPerTexel), lastCell);
                int cellZ = Math.min((int) ((z + EngineSetting.CELL_CENTER_OFFSET) * cellsPerTexel), lastCell);
                int corner = cellZ * samplesPerSide + cellX;

                boolean open = anyOpen && (macroBuildAsyncContainer.openWater[corner]
                        || macroBuildAsyncContainer.openWater[corner + 1]
                        || macroBuildAsyncContainer.openWater[corner + samplesPerSide]
                        || macroBuildAsyncContainer.openWater[corner + samplesPerSide + 1]);

                writeMaskTexel(waterMask, z * texelsPerTile + x, open);
            }
        }
    }

    private void writeMaskTexel(byte[] waterMask, int texel, boolean open) {

        int offset = texel * EngineSetting.COLOR_CHANNEL_COUNT;
        byte full = (byte) EngineSetting.PACKED_COLOR_CHANNEL_MASK;

        waterMask[offset + EngineSetting.RGBA_RED_OFFSET] = open ? full : 0;
        waterMask[offset + EngineSetting.RGBA_GREEN_OFFSET] = 0;
        waterMask[offset + EngineSetting.RGBA_BLUE_OFFSET] = 0;
        waterMask[offset + EngineSetting.RGBA_ALPHA_OFFSET] = full;
    }
}

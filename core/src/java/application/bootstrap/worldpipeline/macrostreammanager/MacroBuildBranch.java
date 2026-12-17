package application.bootstrap.worldpipeline.macrostreammanager;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.MacroMeshBranch;
import application.bootstrap.mappipeline.util.MapShadeUtility;
import application.bootstrap.worldpipeline.macrochunk.MacroChunkInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroDataSyncContainer;
import application.bootstrap.worldpipeline.util.SurfacePointStruct;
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

    // Base \\

    @Override
    protected void create() {

        // Internal
        this.macroBuildAsyncContainer = create(MacroBuildAsyncContainer.class);

        // Settings
        this.tileSizeBlocks = EngineSetting.MACRO_TILE_SIZE_BLOCKS;
        this.surfaceOffsetBlocks = EngineSetting.MACRO_SURFACE_OFFSET_BLOCKS;
    }

    @Override
    protected void get() {

        // Internal
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.MACRO_STREAMING_THREAD_NAME);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.macroMeshBranch = get(MacroMeshBranch.class);
        this.macroCanopyBranch = get(MacroCanopyBranch.class);
        this.macroSettlementBranch = get(MacroSettlementBranch.class);
        this.macroTreeBranch = get(MacroTreeBranch.class);
    }

    // Build \\

    public void buildMacro(MacroChunkInstance macro) {

        MacroDataSyncContainer sync = macro.getMacroDataSyncContainer();
        WorldHandle worldHandle = macro.getWorldHandle();
        long coordinate = macro.getCoordinate();
        long homeChunk = macro.getHomeChunk();
        long homeCanonical = macro.getFrame().getCanonicalCoordinate();
        int homeTurns = macro.getFrame().getTurns();
        int cellsPerSide = macro.getTargetCellsPerSide();
        boolean treeModels = macro.isTargetTreeModels();

        executeAsync(threadHandle, () -> {

            MacroBuildAsyncContainer scratch = macroBuildAsyncContainer.getInstance();

            try {
                scratch.cellsPerSide = cellsPerSide;
                scratch.standIns = macroTreeBranch.drawsStandIns(cellsPerSide) || treeModels;
                scratch.treeModels = treeModels;
                scratch.home.setHome(worldHandle, homeChunk, homeCanonical, homeTurns);
                sampleLattice(scratch, worldHandle, coordinate);
                macroTreeBranch.sampleStandIns(scratch, worldHandle, coordinate);

                sync.acquire();
                try {
                    macroMeshBranch.assembleLand(
                            scratch.cellsPerSide, scratch.heightBlocks, scratch.topColors, scratch.sideColors,
                            scratch.minHeightBlocks, sync.getVertices(), sync.getIndices());
                    macroMeshBranch.assembleRaised(
                            scratch.cellsPerSide, scratch.heightBlocks, scratch.topColors, scratch.sideColors,
                            scratch.constructHeights, scratch.constructTopColors, scratch.constructSideColors,
                            scratch.constructCount, EngineSetting.SETTLEMENT_MACRO_SINK_BLOCKS,
                            sync.getVertices(), sync.getIndices());
                    sync.getTreeVertices().clear();
                    sync.getTreeIndices().clear();
                    macroMeshBranch.assembleRaised(
                            scratch.cellsPerSide, scratch.heightBlocks, scratch.topColors, scratch.sideColors,
                            scratch.canopyHeights, scratch.canopyTopColors, scratch.canopySideColors,
                            scratch.canopyCount, EngineSetting.TREE_CANOPY_SINK_BLOCKS,
                            sync.getTreeVertices(), sync.getTreeIndices());
                    macroMeshBranch.assembleStandIns(
                            scratch.standInCrowns, scratch.standInTrunks, sync.getTreeVertices(), sync.getTreeIndices());
                    assembleWaterMask(scratch, sync.getWaterMask());
                    sync.getTreeBark().clear();
                    sync.getTreeBark().addAll(scratch.modelBark);
                    sync.getTreeLeaves().clear();
                    sync.getTreeLeaves().addAll(scratch.modelLeaves);
                    sync.getTreeImpostors().clear();
                    sync.getTreeImpostors().addAll(scratch.modelImpostors);
                    sync.markBuilt(cellsPerSide, treeModels);
                } finally {
                    sync.release();
                }
            } finally {
                sync.endWork();
                scratch.reset();
            }
        });
    }

    // Lattice \\

    private void sampleLattice(MacroBuildAsyncContainer scratch, WorldHandle worldHandle, long coordinate) {

        double originX = (double) Coordinate2Long.unpackX(coordinate) * EngineSetting.CHUNK_SIZE;
        double originZ = (double) Coordinate2Long.unpackY(coordinate) * EngineSetting.CHUNK_SIZE;
        int samplesPerSide = scratch.getSamplesPerSide();
        float cellSizeBlocks = tileSizeBlocks / scratch.cellsPerSide;
        TerrainSurfaceSampleStruct sample = scratch.sample;
        SurfacePointStruct home = scratch.home;

        scratch.minHeightBlocks = Float.MAX_VALUE;
        scratch.openWaterCount = 0;
        scratch.canopyCount = 0;
        scratch.constructCount = 0;

        home.resolve(originX + tileSizeBlocks * 0.5, originZ + tileSizeBlocks * 0.5);
        macroSettlementBranch.gatherLayouts(
                scratch, worldHandle, home.getCanonicalX(), home.getCanonicalZ(), cellSizeBlocks);

        for (int z = 0; z < samplesPerSide; z++) {
            for (int x = 0; x < samplesPerSide; x++) {

                int index = z * samplesPerSide + x;

                home.resolve(originX + x * cellSizeBlocks, originZ + z * cellSizeBlocks);

                double sampleX = home.getCanonicalX();
                double sampleZ = home.getCanonicalZ();

                worldGenerationManager.sampleSurface(worldHandle, sampleX, sampleZ, cellSizeBlocks, sample);

                boolean lakeWater = sample.isLakeWater();
                int topColor = resolveTopColor(sample);
                float height = (lakeWater ? sample.getWaterSurfaceBlocks() : sample.getGroundHeightBlocks())
                        + surfaceOffsetBlocks;

                scratch.heightBlocks[index] = height;
                scratch.topColors[index] = topColor;
                scratch.sideColors[index] = lakeWater ? topColor : sample.getSideColor();
                scratch.openWater[index] = sample.isOpenWater();
                scratch.stillWater[index] = lakeWater;
                scratch.minHeightBlocks = Math.min(scratch.minHeightBlocks, height);

                if (sample.isOpenWater())
                    scratch.openWaterCount++;

                if (!scratch.standIns)
                    macroCanopyBranch.sampleCanopy(scratch, worldHandle, index, sampleX, sampleZ);
                macroSettlementBranch.sampleSettlement(scratch, worldHandle, index, sampleX, sampleZ, cellSizeBlocks);
            }
        }
    }

    // Still water wears the map's water shade over its floor; everything else its own top
    private int resolveTopColor(TerrainSurfaceSampleStruct sample) {

        if (!sample.isLakeWater())
            return sample.getTopColor();

        return MapShadeUtility.shadeWater(
                sample.getTopColor(), sample.getWaterSurfaceBlocks() - sample.getGroundHeightBlocks());
    }

    // Water Mask \\

    private void assembleWaterMask(MacroBuildAsyncContainer scratch, byte[] waterMask) {

        int texelsPerTile = EngineSetting.MACRO_WATER_MASK_TEXELS_PER_TILE;
        int samplesPerSide = scratch.getSamplesPerSide();
        int lastCell = scratch.cellsPerSide - 1;
        float cellsPerTexel = (float) scratch.cellsPerSide / texelsPerTile;
        boolean anyOpen = scratch.openWaterCount > 0;

        for (int z = 0; z < texelsPerTile; z++) {
            for (int x = 0; x < texelsPerTile; x++) {

                int cellX = Math.min((int) ((x + 0.5f) * cellsPerTexel), lastCell);
                int cellZ = Math.min((int) ((z + 0.5f) * cellsPerTexel), lastCell);
                int corner = cellZ * samplesPerSide + cellX;

                boolean open = anyOpen && (scratch.openWater[corner]
                        || scratch.openWater[corner + 1]
                        || scratch.openWater[corner + samplesPerSide]
                        || scratch.openWater[corner + samplesPerSide + 1]);

                writeMaskTexel(waterMask, z * texelsPerTile + x, open);
            }
        }
    }

    private void writeMaskTexel(byte[] waterMask, int texel, boolean open) {

        int offset = texel * EngineSetting.COLOR_CHANNEL_COUNT;
        byte full = (byte) EngineSetting.PACKED_COLOR_CHANNEL_MASK;

        waterMask[offset] = open ? full : 0;
        waterMask[offset + 1] = 0;
        waterMask[offset + 2] = 0;
        waterMask[offset + 3] = full;
    }
}

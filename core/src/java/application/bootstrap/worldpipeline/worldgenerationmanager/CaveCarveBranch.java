package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.kernelpipeline.kernel.KernelArgumentInstance;
import application.kernel.kernelpipeline.kernelmanager.KernelManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class CaveCarveBranch extends BranchPackage {

    /*
     * Async — hollows the ground. Cave density is read through a frame: the
     * cave lattice filled over a chunk or down a single column, with the
     * underground lakes reaching it. A point's density is the widest of its
     * tunnels, passages and caverns, held shut within any lake's guard and
     * eased shut through its taper, merged with the lake chambers
     * themselves, then closed toward the floor and roof of its column's band
     * and below the tide where the sea is walled off; the CaveDensity kernel
     * computes it for a whole field of points per call, so every caller
     * queues its points, runs computeField() once and reads the results back
     * in its own order. carveVolume() resolves
     * a subchunk and a margin around it: lattice cells whose corners prove
     * them solid are skipped whole, a cell near a wall is cut at octant
     * precision wherever no water can stand against it, and lone crumbs of
     * rock left floating in the hollow are cleared. probeCaveFloor() finds a
     * cave floor down any single column exactly as generation lays it.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private CaveLakeBranch caveLakeBranch;
    private KernelManager kernelManager;
    private CaveDensityAsyncContainer caveDensityAsyncContainer;

    // Kernels
    private int caveDensityKernelID;

    // Settings
    private int chunkSize;
    private int seaFeatureFloorY;
    private int seaFeatureCeilingY;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.caveDensityAsyncContainer = create(CaveDensityAsyncContainer.class);

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.seaFeatureFloorY = TerrainCarveUtility.getSeaFeatureFloorY();
        this.seaFeatureCeilingY = TerrainCarveUtility.getSeaFeatureCeilingY();
    }

    @Override
    protected void get() {

        // Internal
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.caveLakeBranch = get(CaveLakeBranch.class);
        this.kernelManager = get(KernelManager.class);

        // Kernels
        this.caveDensityKernelID = kernelManager.getKernelIDFromKernelName(EngineSetting.KERNEL_CAVE_DENSITY);
    }

    // Frames \\

    void fillChunkFrame(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveFrameStruct caveFrameStruct,
            int fromY,
            int toY) {

        int originY = TerrainCarveUtility.alignDown(fromY);
        int rows = TerrainCarveUtility.computeLatticeRows(fromY, toY);

        TerrainCarveUtility.fillCaveLattice(
                worldHandle.getSeed(), terrainColumnAsyncContainer.surfacePointStruct,
                (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize, originY,
                (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize,
                WorldSetting.CAVE_LATTICE_SIDE, rows, terrainColumnAsyncContainer.hasSeaFeatures,
                terrainColumnAsyncContainer.caveLattice);

        caveFrameStruct.setLattice(terrainColumnAsyncContainer.caveLattice, WorldSetting.CAVE_LATTICE_SIDE, rows,
                originY, 0f, 0f);
    }

    void fillColumnFrame(
            WorldHandle worldHandle,
            SurfacePointStruct surfacePointStruct,
            long latticeOriginX,
            long latticeOriginZ,
            float offsetX,
            float offsetZ,
            boolean seaChannel,
            float[] lattice,
            CaveFrameStruct caveFrameStruct,
            int fromY,
            int toY) {

        int originY = TerrainCarveUtility.alignDown(fromY);
        int rows = TerrainCarveUtility.computeLatticeRows(fromY, toY);

        TerrainCarveUtility.fillCaveLattice(
                worldHandle.getSeed(), surfacePointStruct,
                latticeOriginX, originY, latticeOriginZ,
                WorldSetting.CAVE_COLUMN_LATTICE_SIDE, rows, seaChannel, lattice);

        caveFrameStruct.setLattice(lattice, WorldSetting.CAVE_COLUMN_LATTICE_SIDE, rows, originY, offsetX, offsetZ);
    }

    void resolveFramePoint(CaveFrameStruct caveFrameStruct, float frameX, float pointY, float frameZ) {
        TerrainCarveUtility.resolveLatticePoint(
                caveFrameStruct.latticePointStruct, caveFrameStruct.side, caveFrameStruct.rows,
                WorldSetting.CAVE_CHANNELS,
                frameX - caveFrameStruct.latticeOffsetX, pointY - caveFrameStruct.originY, frameZ
                - caveFrameStruct.latticeOffsetZ);
    }

    float sampleFramePoint(CaveFrameStruct caveFrameStruct, int channel) {
        return TerrainCarveUtility.sampleLatticePoint(caveFrameStruct.lattice, caveFrameStruct.latticePointStruct,
                channel);
    }

    // Density \\

    CaveDensityAsyncContainer bindField(
            CaveFrameStruct caveFrameStruct,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer) {

        CaveDensityAsyncContainer fieldCaveDensityAsyncContainer = caveDensityAsyncContainer.getInstance();

        fieldCaveDensityAsyncContainer.bind(caveFrameStruct, terrainColumnAsyncContainer);

        return fieldCaveDensityAsyncContainer;
    }

    void queueColumn(
            CaveDensityAsyncContainer fieldCaveDensityAsyncContainer,
            int columnIndex,
            float pointX,
            float pointZ,
            int fromY,
            int toY) {
        for (int worldY = fromY; worldY <= toY; worldY++)
            fieldCaveDensityAsyncContainer.addPoint(pointX, worldY + EngineSetting.CELL_CENTER_OFFSET, pointZ,
                    columnIndex, worldY);
    }

    void computeField(CaveDensityAsyncContainer fieldCaveDensityAsyncContainer) {

        if (fieldCaveDensityAsyncContainer.getPointCount() == 0)
            return;

        KernelArgumentInstance kernelArgumentInstance = fieldCaveDensityAsyncContainer.kernelArgumentInstance;

        kernelArgumentInstance.reset();

        // Lattice
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.lattice);
        kernelArgumentInstance.putInt(fieldCaveDensityAsyncContainer.latticeSide);
        kernelArgumentInstance.putInt(fieldCaveDensityAsyncContainer.latticeRows);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHANNELS);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_LATTICE_STEP_BLOCKS);
        kernelArgumentInstance.putInt(fieldCaveDensityAsyncContainer.latticeOriginY);
        kernelArgumentInstance.putFloat(fieldCaveDensityAsyncContainer.latticeOffsetX);
        kernelArgumentInstance.putFloat(fieldCaveDensityAsyncContainer.latticeOffsetZ);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHANNEL_SPAGHETTI_A);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHANNEL_SPAGHETTI_B);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHANNEL_SPAGHETTI_RADIUS);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHANNEL_CHEESE);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHANNEL_NOODLE_A);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHANNEL_NOODLE_B);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHANNEL_NOODLE_GATE);

        // Lakes
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.lakes);
        kernelArgumentInstance.putInt(fieldCaveDensityAsyncContainer.lakeCount);

        // Columns
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.columnFloorY);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.columnCeilingY);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.columnGroundY);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.columnTunnels);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.columnNoodles);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.columnCaverns);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.columnBarrier);

        // Points
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.pointX);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.pointY);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.pointZ);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.pointColumn);
        kernelArgumentInstance.putInt(fieldCaveDensityAsyncContainer.getPointCount());

        // Results
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.densities);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.lakeWater);

        // Scratch
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.radiusScratch);
        kernelArgumentInstance.putBuffer(fieldCaveDensityAsyncContainer.lakeScratch);

        // Settings
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_DENSITY_SOLID);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_SPAGHETTI_SCALE);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_SPAGHETTI_MIN_RADIUS_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_SPAGHETTI_MAX_RADIUS_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_SPAGHETTI_CLOSE_SHARE);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_SPAGHETTI_AMOUNT_FLOOR);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_NOODLE_SCALE);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_NOODLE_MIN_RADIUS_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_NOODLE_MAX_RADIUS_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_NOODLE_GATE_THRESHOLD);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_NOODLE_GATE_RANGE);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_NOODLE_GATE_EDGE);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_CHEESE_SCALE);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHEESE_MIN_DEPTH_BLOCKS);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_CHEESE_DEPTH_RAMP_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_CHEESE_SHALLOW_SHARE);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_CHEESE_THRESHOLD_MAX);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_CHEESE_THRESHOLD_MIN);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_FLOOR_FADE_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_FLOOR_FADE_STRENGTH);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_ROOF_TAPER_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_ROOF_TAPER_STRENGTH);
        kernelArgumentInstance.putInt(OceanSetting.OCEAN_TIDE_BAND_MAX_Y);
        kernelArgumentInstance.putInt(WorldSetting.CAVE_SEA_BARRIER_RISE_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_SEA_BARRIER_PENALTY_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_LAKE_SHORE_WOBBLE);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_LAKE_GUARD_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_LAKE_TAPER_BLOCKS);
        kernelArgumentInstance.putFloat(WorldSetting.CAVE_LAKE_TAPER_PENALTY_BLOCKS);
        kernelArgumentInstance.putFloat(EngineSetting.DIVISION_EPSILON);

        kernelManager.invoke(caveDensityKernelID, kernelArgumentInstance);
    }

    boolean isSeaFeature(
            CaveFrameStruct caveFrameStruct,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            int columnIndex,
            float frameX,
            int worldY,
            float frameZ) {

        if (worldY < seaFeatureFloorY || worldY > terrainColumnAsyncContainer.columnSeaCeilingY[columnIndex])
            return false;

        return TerrainCarveUtility.isNotch(
                worldY,
                terrainColumnAsyncContainer.columnFaceDistanceBlocks[columnIndex],
                terrainColumnAsyncContainer.columnOverhangBlocks[columnIndex])
                || isSeaCave(caveFrameStruct, terrainColumnAsyncContainer, columnIndex, frameX, worldY, frameZ);
    }

    private boolean isSeaCave(
            CaveFrameStruct caveFrameStruct,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            int columnIndex,
            float frameX,
            int worldY,
            float frameZ) {

        resolveFramePoint(caveFrameStruct, frameX, worldY + EngineSetting.CELL_CENTER_OFFSET, frameZ);

        return TerrainCarveUtility.isSeaCave(
                sampleFramePoint(caveFrameStruct, WorldSetting.CAVE_CHANNEL_SEA),
                terrainColumnAsyncContainer.columnSeaCaves[columnIndex], worldY,
                terrainColumnAsyncContainer.columnShoreDistanceBlocks[columnIndex]);
    }

    boolean isCarved(
            CaveFrameStruct caveFrameStruct,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            int columnIndex,
            float frameX,
            int worldY,
            float frameZ,
            float density) {
        return density > 0f
                || isSeaFeature(caveFrameStruct, terrainColumnAsyncContainer, columnIndex,
                frameX + EngineSetting.CELL_CENTER_OFFSET, worldY, frameZ + EngineSetting.CELL_CENTER_OFFSET);
    }

    // Volume \\

    CaveVolumeAsyncContainer carveVolume(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            int offsetY) {

        CaveVolumeAsyncContainer caveVolumeAsyncContainer =
                worldGenerationManager.getCaveVolumeContainer().getInstance();
        CaveFrameStruct caveFrameStruct = caveVolumeAsyncContainer.chunkCaveFrameStruct;

        caveVolumeAsyncContainer.originY = offsetY - WorldSetting.CAVE_VOLUME_MARGIN;
        caveVolumeAsyncContainer.formationCount = 0;

        fillChunkFrame(
                worldHandle, chunkCoordinate, terrainColumnAsyncContainer, caveFrameStruct,
                caveVolumeAsyncContainer.originY, caveVolumeAsyncContainer.originY + WorldSetting.CAVE_VOLUME_HEIGHT);

        caveLakeBranch.collectLakes(
                worldHandle, terrainColumnAsyncContainer.surfacePointStruct, caveFrameStruct,
                (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize,
                (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize,
                chunkSize,
                offsetY - WorldSetting.CAVE_VOLUME_SCAN_MARGIN,
                offsetY + chunkSize - 1 + WorldSetting.CAVE_VOLUME_SCAN_MARGIN);

        resetVolume(terrainColumnAsyncContainer, caveVolumeAsyncContainer);

        CaveDensityAsyncContainer fieldCaveDensityAsyncContainer =
                bindField(caveFrameStruct, terrainColumnAsyncContainer);
        int topY = caveVolumeAsyncContainer.originY + WorldSetting.CAVE_VOLUME_HEIGHT - 1;
        int cellsPerAxis = WorldSetting.CAVE_LATTICE_SIDE - 1;

        for (int cellRow = 0; cellRow < caveFrameStruct.rows - 1; cellRow++) {

            int cellBottomY = Math.max(caveFrameStruct.originY + cellRow * WorldSetting.CAVE_LATTICE_STEP_BLOCKS,
                    caveVolumeAsyncContainer.originY);
            int cellTopY = Math.min(
                    caveFrameStruct.originY + (cellRow + 1) * WorldSetting.CAVE_LATTICE_STEP_BLOCKS - 1, topY);

            if (cellBottomY > cellTopY)
                continue;

            for (int cellZ = 0; cellZ < cellsPerAxis; cellZ++)
                for (int cellX = 0; cellX < cellsPerAxis; cellX++)
                    if (isCellOpen(caveFrameStruct, terrainColumnAsyncContainer, cellX, cellRow, cellZ, cellBottomY,
                            cellTopY))
                        queueCell(fieldCaveDensityAsyncContainer, caveVolumeAsyncContainer, cellX, cellZ, cellBottomY,
                                cellTopY);
        }

        computeField(fieldCaveDensityAsyncContainer);
        carveBlocks(fieldCaveDensityAsyncContainer, caveFrameStruct, terrainColumnAsyncContainer,
                caveVolumeAsyncContainer);
        clearCrumbs(caveVolumeAsyncContainer);

        return caveVolumeAsyncContainer;
    }

    private void resetVolume(
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer) {
        for (int localZ = 0; localZ < chunkSize; localZ++) {
            for (int localX = 0; localX < chunkSize; localX++) {

                int groundHeight = terrainColumnAsyncContainer.groundHeightBlocks[localZ * chunkSize + localX];

                for (int step = 0; step < WorldSetting.CAVE_VOLUME_HEIGHT; step++) {

                    int worldY = caveVolumeAsyncContainer.originY + step;
                    int cell = caveVolumeAsyncContainer.index(localX, worldY, localZ);

                    caveVolumeAsyncContainer.states[cell] = worldY > groundHeight
                            ? WorldSetting.CAVE_VOLUME_STATE_OPEN
                            : WorldSetting.CAVE_VOLUME_STATE_SOLID;
                    caveVolumeAsyncContainer.densities[cell] = WorldSetting.CAVE_DENSITY_SOLID;
                }
            }
        }
    }

    private boolean isCellOpen(
            CaveFrameStruct caveFrameStruct,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            int cellX,
            int cellRow,
            int cellZ,
            int cellBottomY,
            int cellTopY) {

        if (terrainColumnAsyncContainer.hasSeaFeatures && cellBottomY <= seaFeatureCeilingY
                && cellTopY >= seaFeatureFloorY)
            return true;

        if (isLakeNearCell(caveFrameStruct, cellX, cellZ, cellBottomY, cellTopY))
            return true;

        float bound = Math.max(
                TerrainCarveUtility.boundSpaghetti(
                        readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_SPAGHETTI_A, cellX, cellRow, cellZ,
                        false),
                        readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_SPAGHETTI_A, cellX, cellRow, cellZ,
                        true),
                        readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_SPAGHETTI_B, cellX, cellRow, cellZ,
                        false),
                        readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_SPAGHETTI_B, cellX, cellRow, cellZ,
                        true),
                        terrainColumnAsyncContainer.maxCaveTunnels),
                TerrainCarveUtility.boundNoodle(
                        readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_NOODLE_A, cellX, cellRow, cellZ, false),
                        readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_NOODLE_A, cellX, cellRow, cellZ, true),
                        readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_NOODLE_B, cellX, cellRow, cellZ, false),
                        readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_NOODLE_B, cellX, cellRow, cellZ, true),
                        readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_NOODLE_GATE, cellX, cellRow, cellZ,
                        true),
                        terrainColumnAsyncContainer.maxCaveNoodles));

        bound = Math.max(bound, TerrainCarveUtility.boundCheese(
                readCorners(caveFrameStruct, WorldSetting.CAVE_CHANNEL_CHEESE, cellX, cellRow, cellZ, true),
                terrainColumnAsyncContainer.maxCaveCaverns));

        return bound > -WorldSetting.CAVE_BIOME_MAX_SHELL_BLOCKS;
    }

    private float readCorners(
            CaveFrameStruct caveFrameStruct,
            int channel,
            int cellX,
            int cellRow,
            int cellZ,
            boolean highest) {

        float extreme = highest ? -Float.MAX_VALUE : Float.MAX_VALUE;

        for (int corner = 0; corner < GeometrySetting.SUB_BLOCK_OCTANT_COUNT; corner++) {

            float value = TerrainCarveUtility.readLattice(
                    caveFrameStruct.lattice, caveFrameStruct.side, WorldSetting.CAVE_CHANNELS, channel,
                    cellX + SubBlockUtility.getOctantX(corner),
                    cellRow + SubBlockUtility.getOctantY(corner),
                    cellZ + SubBlockUtility.getOctantZ(corner));

            extreme = highest ? Math.max(extreme, value) : Math.min(extreme, value);
        }

        return extreme;
    }

    private boolean isLakeNearCell(
            CaveFrameStruct caveFrameStruct,
            int cellX,
            int cellZ,
            int cellBottomY,
            int cellTopY) {

        float minX = cellX * WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
        float minZ = cellZ * WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
        float maxX = minX + WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
        float maxZ = minZ + WorldSetting.CAVE_LATTICE_STEP_BLOCKS;

        for (int i = 0; i < caveFrameStruct.lakeSiteCount; i++) {

            CaveLakeSiteStruct caveLakeSiteStruct = caveFrameStruct.lakeSites[i];
            float reach = caveLakeSiteStruct.getReachBlocks();

            if (caveLakeSiteStruct.centerX + reach >= minX && caveLakeSiteStruct.centerX - reach <= maxX
                    && caveLakeSiteStruct.centerZ + reach >= minZ && caveLakeSiteStruct.centerZ - reach <= maxZ
                    && caveLakeSiteStruct.getHighestY() >= cellBottomY
                    && caveLakeSiteStruct.getLowestY() <= cellTopY + 1)
                return true;
        }

        return false;
    }

    private void queueCell(
            CaveDensityAsyncContainer fieldCaveDensityAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int cellX,
            int cellZ,
            int cellBottomY,
            int cellTopY) {

        int fromX = cellX * WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
        int fromZ = cellZ * WorldSetting.CAVE_LATTICE_STEP_BLOCKS;

        for (int localZ = fromZ; localZ < fromZ + WorldSetting.CAVE_LATTICE_STEP_BLOCKS; localZ++)
            for (int localX = fromX; localX < fromX + WorldSetting.CAVE_LATTICE_STEP_BLOCKS; localX++)
                for (int worldY = cellBottomY; worldY <= cellTopY; worldY++) {

                    int cell = caveVolumeAsyncContainer.index(localX, worldY, localZ);

                    if (caveVolumeAsyncContainer.states[cell] != WorldSetting.CAVE_VOLUME_STATE_OPEN)
                        fieldCaveDensityAsyncContainer.addPoint(
                                localX + EngineSetting.CELL_CENTER_OFFSET, worldY
                                + EngineSetting.CELL_CENTER_OFFSET, localZ
                                + EngineSetting.CELL_CENTER_OFFSET, localZ * chunkSize + localX, cell);
                }
    }

    private void carveBlocks(
            CaveDensityAsyncContainer fieldCaveDensityAsyncContainer,
            CaveFrameStruct caveFrameStruct,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer) {

        int cutCount = 0;

        for (int point = 0; point < fieldCaveDensityAsyncContainer.getPointCount(); point++) {

            int cell = fieldCaveDensityAsyncContainer.getTag(point);

            if (carveBlock(caveFrameStruct, terrainColumnAsyncContainer, caveVolumeAsyncContainer, cell,
                    fieldCaveDensityAsyncContainer.getDensity(point),
                    fieldCaveDensityAsyncContainer.isLakeWater(point)))
                caveVolumeAsyncContainer.cutCells[cutCount++] = cell;
        }

        cutBlocks(fieldCaveDensityAsyncContainer, caveVolumeAsyncContainer, cutCount);
    }

    private boolean carveBlock(
            CaveFrameStruct caveFrameStruct,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int cell,
            float density,
            boolean lakeWater) {

        int columnIndex = caveVolumeAsyncContainer.toColumnIndex(cell);
        int localX = columnIndex % chunkSize;
        int localZ = columnIndex / chunkSize;
        int worldY = caveVolumeAsyncContainer.toWorldY(cell);
        boolean seaFlood = terrainColumnAsyncContainer.columnSeaZone[columnIndex]
                == WorldSetting.TERRAIN_COLUMN_SEA_ZONE_FLOOD;

        caveVolumeAsyncContainer.densities[cell] = density;

        if (lakeWater) {
            caveVolumeAsyncContainer.states[cell] = WorldSetting.CAVE_VOLUME_STATE_LAKE;
            return false;
        }

        if (density <= 0f
                && isSeaFeature(caveFrameStruct, terrainColumnAsyncContainer, columnIndex,
                localX + EngineSetting.CELL_CENTER_OFFSET, worldY, localZ + EngineSetting.CELL_CENTER_OFFSET)) {
            caveVolumeAsyncContainer.states[cell] = WorldSetting.CAVE_VOLUME_STATE_SEA;
            return false;
        }

        boolean seaWet = seaFlood && worldY <= OceanSetting.OCEAN_TIDE_BAND_MAX_Y;
        boolean smooth = !(seaFlood && worldY <= OceanSetting.OCEAN_TIDE_BAND_MAX_Y + 1)
                && !isNearLakeWater(caveFrameStruct, localX + EngineSetting.CELL_CENTER_OFFSET, worldY,
                localZ + EngineSetting.CELL_CENTER_OFFSET);

        if (!smooth || Math.abs(density) >= WorldSetting.CAVE_SMOOTHING_MARGIN_BLOCKS) {
            caveVolumeAsyncContainer.states[cell] = density > 0f
                    ? (seaWet ? WorldSetting.CAVE_VOLUME_STATE_SEA : WorldSetting.CAVE_VOLUME_STATE_HOLLOW)
                    : WorldSetting.CAVE_VOLUME_STATE_SOLID;
            return false;
        }

        return true;
    }

    private void cutBlocks(
            CaveDensityAsyncContainer fieldCaveDensityAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int cutCount) {

        int blocksPerField = WorldSetting.CAVE_DENSITY_POINT_CAPACITY / GeometrySetting.SUB_BLOCK_OCTANT_COUNT;

        for (int first = 0; first < cutCount; first += blocksPerField) {

            int last = Math.min(cutCount, first + blocksPerField);

            fieldCaveDensityAsyncContainer.clearPoints();

            for (int i = first; i < last; i++)
                queueOctants(fieldCaveDensityAsyncContainer, caveVolumeAsyncContainer,
                        caveVolumeAsyncContainer.cutCells[i]);

            computeField(fieldCaveDensityAsyncContainer);

            for (int i = first; i < last; i++)
                cutBlock(fieldCaveDensityAsyncContainer, caveVolumeAsyncContainer, caveVolumeAsyncContainer.cutCells[i],
                        (i - first) * GeometrySetting.SUB_BLOCK_OCTANT_COUNT);
        }
    }

    private void queueOctants(
            CaveDensityAsyncContainer fieldCaveDensityAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int cell) {

        int columnIndex = caveVolumeAsyncContainer.toColumnIndex(cell);
        int localX = columnIndex % chunkSize;
        int localZ = columnIndex / chunkSize;
        int worldY = caveVolumeAsyncContainer.toWorldY(cell);
        float half = GeometrySetting.SUB_BLOCK_SIZE * EngineSetting.HALF;

        for (int octant = 0; octant < GeometrySetting.SUB_BLOCK_OCTANT_COUNT; octant++) {

            float pointX = localX + half + SubBlockUtility.getOctantX(octant) * GeometrySetting.SUB_BLOCK_SIZE;
            float pointY = worldY + half + SubBlockUtility.getOctantY(octant) * GeometrySetting.SUB_BLOCK_SIZE;
            float pointZ = localZ + half + SubBlockUtility.getOctantZ(octant) * GeometrySetting.SUB_BLOCK_SIZE;

            fieldCaveDensityAsyncContainer.addPoint(pointX, pointY, pointZ, columnIndex, cell);
        }
    }

    private void cutBlock(
            CaveDensityAsyncContainer fieldCaveDensityAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int cell,
            int firstPoint) {

        int solidMask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        for (int octant = 0; octant < GeometrySetting.SUB_BLOCK_OCTANT_COUNT; octant++)
            if (fieldCaveDensityAsyncContainer.getDensity(firstPoint + octant) <= 0f)
                solidMask |= SubBlockUtility.getOctantBit(octant);

        if (solidMask == GeometrySetting.SUB_BLOCK_MASK_FULL)
            caveVolumeAsyncContainer.states[cell] = WorldSetting.CAVE_VOLUME_STATE_SOLID;
        else if (solidMask == GeometrySetting.SUB_BLOCK_MASK_EMPTY)
            caveVolumeAsyncContainer.states[cell] = WorldSetting.CAVE_VOLUME_STATE_HOLLOW;
        else {
            caveVolumeAsyncContainer.states[cell] = WorldSetting.CAVE_VOLUME_STATE_PARTIAL;
            caveVolumeAsyncContainer.solidMasks[cell] = (byte) solidMask;
        }
    }

    private boolean isNearLakeWater(CaveFrameStruct caveFrameStruct, float frameX, int worldY, float frameZ) {

        for (int i = 0; i < caveFrameStruct.lakeSiteCount; i++) {

            CaveLakeSiteStruct caveLakeSiteStruct = caveFrameStruct.lakeSites[i];
            float reachX = caveLakeSiteStruct.radiusX + WorldSetting.CAVE_LAKE_GUARD_BLOCKS;
            float reachZ = caveLakeSiteStruct.radiusZ + WorldSetting.CAVE_LAKE_GUARD_BLOCKS;

            if (Math.abs(frameX - caveLakeSiteStruct.centerX) <= reachX
                    && Math.abs(frameZ - caveLakeSiteStruct.centerZ) <= reachZ
                    && worldY <= caveLakeSiteStruct.waterY + 1 && worldY >= caveLakeSiteStruct.getLowestY())
                return true;
        }

        return false;
    }

    private void clearCrumbs(CaveVolumeAsyncContainer caveVolumeAsyncContainer) {

        for (int worldY = caveVolumeAsyncContainer.originY + 1;
                worldY < caveVolumeAsyncContainer.originY + WorldSetting.CAVE_VOLUME_HEIGHT - 1; worldY++) {
            for (int localZ = 0; localZ < chunkSize; localZ++) {
                for (int localX = 0; localX < chunkSize; localX++) {

                    int cell = caveVolumeAsyncContainer.index(localX, worldY, localZ);
                    byte state = caveVolumeAsyncContainer.states[cell];

                    if (state == WorldSetting.CAVE_VOLUME_STATE_PARTIAL
                            && Integer.bitCount(
                                    caveVolumeAsyncContainer.solidMasks[cell] & GeometrySetting.SUB_BLOCK_MASK_FULL)
                                    < WorldSetting.CAVE_CRUMB_MIN_OCTANTS)
                        caveVolumeAsyncContainer.states[cell] = WorldSetting.CAVE_VOLUME_STATE_HOLLOW;
                    else if (state == WorldSetting.CAVE_VOLUME_STATE_SOLID
                            && caveVolumeAsyncContainer.densities[cell] > -WorldSetting.CAVE_CRUMB_REACH_BLOCKS
                            && isEnclosedByHollow(caveVolumeAsyncContainer, localX, worldY, localZ))
                        caveVolumeAsyncContainer.states[cell] = WorldSetting.CAVE_VOLUME_STATE_HOLLOW;
                }
            }
        }
    }

    private boolean isEnclosedByHollow(
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int localX,
            int worldY,
            int localZ) {

        if (localX == 0 || localX == chunkSize - 1 || localZ == 0 || localZ == chunkSize - 1)
            return false;

        return caveVolumeAsyncContainer.isHollow(localX - 1, worldY, localZ)
                && caveVolumeAsyncContainer.isHollow(localX + 1, worldY, localZ)
                && caveVolumeAsyncContainer.isHollow(localX, worldY - 1, localZ)
                && caveVolumeAsyncContainer.isHollow(localX, worldY + 1, localZ)
                && caveVolumeAsyncContainer.isHollow(localX, worldY, localZ - 1)
                && caveVolumeAsyncContainer.isHollow(localX, worldY, localZ + 1);
    }

    // Probe \\

    int probeCaveFloor(
            WorldHandle worldHandle,
            long worldX,
            long worldZ,
            int minY,
            int maxY,
            int clearanceBlocks) {

        long wrappedX = WorldWrapUtility.wrapBlockX(worldHandle, worldX);
        long wrappedZ = WorldWrapUtility.wrapBlockZ(worldHandle, worldZ);

        TerrainColumnAsyncContainer probeTerrainColumnAsyncContainer = worldGenerationManager.resolveProbeCaveColumn(
                worldHandle, wrappedX, wrappedZ);
        CaveProbeAsyncContainer caveProbeAsyncContainer = worldGenerationManager.getCaveProbeContainer().getInstance();
        CaveFrameStruct caveFrameStruct = caveProbeAsyncContainer.caveFrameStruct;

        int localX = (int) (wrappedX % chunkSize);
        int localZ = (int) (wrappedZ % chunkSize);
        int columnIndex = localZ * chunkSize + localX;
        int groundHeight = probeTerrainColumnAsyncContainer.groundHeightBlocks[columnIndex];
        long latticeOriginX = TerrainCarveUtility.alignDown(wrappedX);
        long latticeOriginZ = TerrainCarveUtility.alignDown(wrappedZ);
        int fromY = Math.max(minY, 0);
        int toY = Math.min(maxY + clearanceBlocks, groundHeight) + 1;

        if (fromY >= toY)
            return WorldSetting.CAVE_FLOOR_NONE;

        fillColumnFrame(
                worldHandle, probeTerrainColumnAsyncContainer.surfacePointStruct, latticeOriginX, latticeOriginZ, 0f,
                0f, probeTerrainColumnAsyncContainer.hasSeaFeatures,
                caveProbeAsyncContainer.lattice, caveFrameStruct, fromY, toY);
        caveLakeBranch.collectLakes(
                worldHandle, probeTerrainColumnAsyncContainer.surfacePointStruct, caveFrameStruct, latticeOriginX,
                latticeOriginZ, 1, fromY, toY);

        float frameX = wrappedX - latticeOriginX;
        float frameZ = wrappedZ - latticeOriginZ;
        boolean seaFlood = probeTerrainColumnAsyncContainer.columnSeaZone[columnIndex]
                == WorldSetting.TERRAIN_COLUMN_SEA_ZONE_FLOOD;
        CaveDensityAsyncContainer fieldCaveDensityAsyncContainer =
                bindField(caveFrameStruct, probeTerrainColumnAsyncContainer);
        int clear = 0;

        queueColumn(fieldCaveDensityAsyncContainer, columnIndex, frameX + 0.5f, frameZ + 0.5f, fromY, toY - 1);
        computeField(fieldCaveDensityAsyncContainer);

        for (int worldY = toY - 1; worldY >= fromY; worldY--) {

            int point = worldY - fromY;
            boolean carved = isCarved(
                    caveFrameStruct, probeTerrainColumnAsyncContainer, columnIndex, frameX, worldY, frameZ,
                    fieldCaveDensityAsyncContainer.getDensity(point));
            boolean dry = !fieldCaveDensityAsyncContainer.isLakeWater(point)
                    && !(seaFlood && worldY <= OceanSetting.OCEAN_TIDE_BAND_MAX_Y);

            if (carved && dry && worldY <= groundHeight) {
                clear++;
                continue;
            }

            if (!carved && clear >= clearanceBlocks && worldY <= maxY)
                return worldY;

            clear = 0;
        }

        return WorldSetting.CAVE_FLOOR_NONE;
    }
}

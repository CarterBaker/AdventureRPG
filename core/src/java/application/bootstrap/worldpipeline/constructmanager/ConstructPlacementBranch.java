package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.construct.ConstructBuildPlanStruct;
import application.bootstrap.worldpipeline.construct.ConstructFixedPlacementStruct;
import application.bootstrap.worldpipeline.construct.ConstructFrequencyStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructRulesStruct;
import application.bootstrap.worldpipeline.construct.ConstructSurfaceType;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.PlacementLatticeStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.Settings;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructPlacementBranch extends BranchPackage {

    /*
     * Async — stamps every construct that places itself or was placed by hand
     * and reaches one freshly generated chunk into it, on that chunk's own
     * worker thread. Each chunk independently re-derives every candidate that
     * could reach it and lays only its own share through
     * ConstructStampBranch, so a construct spanning several chunks lands
     * identically in each without any chunk touching another. Cheap
     * rejections run first: the chance roll, then reach, then biome, then the
     * ground probes, and a construct that places itself never lands on ground
     * a settlement or road claims. A construct that stands in caves is
     * anchored on the highest dry cave floor down its anchor column with room
     * above it for the whole construct, found exactly as caves are carved.
     * Everything is laid in the chunk's own coordinates: on a globe a
     * construct's cell is the face cell it truly is and its turn is carried
     * into the chunk's axes, a hand placement is laid out from the chunk's
     * face, and every probe reads the ground where it truly stands.
     */

    // Internal
    private ConstructManager constructManager;
    private ConstructBuildManager constructBuildManager;
    private BiomeManager biomeManager;
    private WorldGenerationManager worldGenerationManager;
    private SettlementManager settlementManager;
    private ArchitectureManager architectureManager;
    private ConstructStampBranch constructStampBranch;
    private ConstructPlacementAsyncContainer placementContainer;

    // Settings
    private int chunkSize;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.placementContainer = create(ConstructPlacementAsyncContainer.class);

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
    }

    @Override
    protected void get() {

        this.constructManager = get(ConstructManager.class);
        this.constructBuildManager = get(ConstructBuildManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.architectureManager = get(ArchitectureManager.class);
        this.constructStampBranch = get(ConstructStampBranch.class);
    }

    // Generation \\

    void generateConstructs(
            WorldHandle worldHandle,
            long chunkCoordinate,
            GlobeFrameStruct globeFrameStruct,
            SubChunkInstance[] subChunks,
            ConstructHandle[] constructHandles,
            WorldPlacementStruct[] placements,
            WorldPlacementStruct[] structurePlacements) {

        ConstructPlacementAsyncContainer scratch = placementContainer.getInstance();

        scratch.worldHandle = worldHandle;
        scratch.chunkCoordinate = chunkCoordinate;
        scratch.chunkOriginX = (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        scratch.chunkOriginZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;
        scratch.subChunks = subChunks;
        scratch.surfacePointStruct.setHome(worldHandle, chunkCoordinate, globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns());
        scratch.placementLatticeStruct.setHome(scratch.surfacePointStruct);

        for (int i = 0; i < constructHandles.length; i++) {

            ConstructHandle constructHandle = constructHandles[i];

            if (constructHandle.hasFrequency())
                generateFrequencyPlacements(scratch, constructHandle);

            generateFixedPlacements(scratch, constructHandle);
        }

        generateWorldPlacements(scratch, placements, true);
        generateWorldPlacements(scratch, structurePlacements, false);
    }

    // Frequency Placement \\

    private void generateFrequencyPlacements(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle) {

        int reach = constructHandle.getHorizontalReachBlocks();
        int spacingBlocks = constructHandle.getFrequency().getSpacingBlocks();

        scratch.placementLatticeStruct.configure(spacingBlocks);
        scratch.placementLatticeStruct.collectCells(
                scratch.chunkOriginX - reach,
                scratch.chunkOriginZ - reach,
                scratch.chunkOriginX + chunkSize - 1 + reach,
                scratch.chunkOriginZ + chunkSize - 1 + reach,
                scratch.cellsX,
                scratch.cellsZ);

        for (int indexZ = 0; indexZ < scratch.cellsZ.size(); indexZ++)
            for (int indexX = 0; indexX < scratch.cellsX.size(); indexX++)
                generateCellPlacement(
                        scratch, constructHandle,
                        scratch.cellsX.getInt(indexX), scratch.cellsZ.getInt(indexZ));
    }

    private void generateCellPlacement(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle,
            int latticeX,
            int latticeZ) {

        ConstructFrequencyStruct constructFrequencyStruct = constructHandle.getFrequency();
        PlacementLatticeStruct placementLatticeStruct = scratch.placementLatticeStruct;
        int nameSeed = constructHandle.getNameSeed();
        long seed = scratch.worldHandle.getSeed();

        placementLatticeStruct.resolveCell(latticeX, latticeZ);

        int cellX = placementLatticeStruct.getKeyX();
        int cellZ = placementLatticeStruct.getKeyZ();

        float chanceRoll = ConstructPlacementUtility.rollCell(
                seed, nameSeed, cellX, cellZ, WorldSetting.CONSTRUCT_CHANCE_SALT);

        if (chanceRoll >= constructFrequencyStruct.getChance())
            return;

        float offsetRollX = ConstructPlacementUtility.rollCell(
                seed, nameSeed, cellX, cellZ, WorldSetting.CONSTRUCT_OFFSET_X_SALT);
        float offsetRollZ = ConstructPlacementUtility.rollCell(
                seed, nameSeed, cellX, cellZ, WorldSetting.CONSTRUCT_OFFSET_Z_SALT);
        long anchorX = placementLatticeStruct.anchorX(offsetRollX, offsetRollZ,
                constructFrequencyStruct.getSeparationBlocks());
        long anchorZ = placementLatticeStruct.anchorZ(offsetRollX, offsetRollZ,
                constructFrequencyStruct.getSeparationBlocks());

        int quarterTurns = (constructFrequencyStruct.hasRandomRotation()
                ? ConstructPlacementUtility.rollQuarterTurns(ConstructPlacementUtility.rollCell(
                        seed, nameSeed, cellX, cellZ, WorldSetting.CONSTRUCT_ROTATION_SALT))
                : 0) + placementLatticeStruct.getChartTurns();

        if (!reachesChunk(scratch, constructHandle, anchorX, anchorZ))
            return;

        if (!passesRules(scratch, constructHandle, anchorX, anchorZ, quarterTurns))
            return;

        SurfacePointStruct surfacePointStruct = scratch.surfacePointStruct.resolveBlock(anchorX, anchorZ);

        if (!isUnderground(constructHandle) && settlementManager.isClaimed(
                scratch.worldHandle, surfacePointStruct.getCanonicalBlockX(), surfacePointStruct.getCanonicalBlockZ(),
                constructHandle.getHorizontalReachBlocks()))
            return;

        stampConstruct(
                scratch, constructHandle, null, anchorX, anchorZ,
                resolveAnchorY(scratch, constructHandle, anchorX, anchorZ), quarterTurns, null, 0, true);
    }

    // Fixed Placement \\

    private void generateFixedPlacements(ConstructPlacementAsyncContainer scratch, ConstructHandle constructHandle) {

        ObjectArrayList<ConstructFixedPlacementStruct> fixedPlacements = constructHandle.getFixedPlacements();

        for (int i = 0; i < fixedPlacements.size(); i++)
            generateFixedPlacement(scratch, constructHandle, fixedPlacements.get(i));
    }

    private void generateFixedPlacement(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle,
            ConstructFixedPlacementStruct constructFixedPlacementStruct) {

        long anchorX = scratch.surfacePointStruct.toChartBlockX(constructFixedPlacementStruct.getWorldX(),
                constructFixedPlacementStruct.getWorldZ());
        long anchorZ = scratch.surfacePointStruct.toChartBlockZ(constructFixedPlacementStruct.getWorldX(),
                constructFixedPlacementStruct.getWorldZ());

        if (!reachesChunk(scratch, constructHandle, anchorX, anchorZ))
            return;

        int quarterTurns = constructFixedPlacementStruct.getQuarterTurns()
                + scratch.surfacePointStruct.resolveBlock(anchorX, anchorZ).getTurns();

        if (constructFixedPlacementStruct.isEnforceRules()
                && !passesRules(scratch, constructHandle, anchorX, anchorZ, quarterTurns))
            return;

        int anchorY = constructFixedPlacementStruct.hasWorldY()
                ? constructFixedPlacementStruct.getWorldY()
                : resolveAnchorY(scratch, constructHandle, anchorX, anchorZ);

        stampConstruct(scratch, constructHandle, null, anchorX, anchorZ, anchorY, quarterTurns, null, 0, true);
    }

    // World Placement \\

    private void generateWorldPlacements(
            ConstructPlacementAsyncContainer scratch,
            WorldPlacementStruct[] placements,
            boolean authored) {
        for (int i = 0; i < placements.length; i++) {

            WorldPlacementStruct worldPlacementStruct = placements[i];

            if (worldPlacementStruct.getKind() != WorldPlacementKind.CONSTRUCT
                    || !authored && !constructManager.hasConstruct(worldPlacementStruct.getName()))
                continue;

            ConstructHandle constructHandle =
                    constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName());
            long anchorX = scratch.surfacePointStruct.toChartBlockX(worldPlacementStruct.getWorldX(),
                    worldPlacementStruct.getWorldZ());
            long anchorZ = scratch.surfacePointStruct.toChartBlockZ(worldPlacementStruct.getWorldX(),
                    worldPlacementStruct.getWorldZ());

            if (!reachesChunk(scratch, constructHandle, anchorX, anchorZ))
                continue;

            int quarterTurns = worldPlacementStruct.getQuarterTurns()
                    + scratch.surfacePointStruct.resolveBlock(anchorX, anchorZ).getTurns();

            stampConstruct(
                    scratch, constructHandle,
                    worldPlacementStruct.hasArchitecture()
                            ? architectureManager.getArchitectureHandleFromArchitectureName(
                                    worldPlacementStruct.getArchitectureName())
                            : null,
                    anchorX, anchorZ,
                    worldPlacementStruct.hasAnchorY()
                            ? worldPlacementStruct.getAnchorY()
                            : resolveAnchorY(scratch, constructHandle, anchorX, anchorZ),
                    quarterTurns,
                    worldPlacementStruct.isBuilding()
                            ? constructBuildManager.resolvePlan(scratch.worldHandle, worldPlacementStruct)
                            : null,
                    worldPlacementStruct.isBuilding() ? worldPlacementStruct.getBuildStore().getFittedCount() : 0,
                    authored);
        }
    }

    // Reach \\

    private boolean reachesChunk(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle,
            long anchorX,
            long anchorZ) {

        int reach = constructHandle.getHorizontalReachBlocks();

        long relativeX = WorldWrapUtility.wrappedBlockDeltaX(scratch.worldHandle, anchorX, scratch.chunkOriginX);
        long relativeZ = WorldWrapUtility.wrappedBlockDeltaZ(scratch.worldHandle, anchorZ, scratch.chunkOriginZ);

        return relativeX + reach >= 0 && relativeX - reach < chunkSize
                && relativeZ + reach >= 0 && relativeZ - reach < chunkSize;
    }

    // Rules \\

    private boolean passesRules(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle,
            long anchorX,
            long anchorZ,
            int quarterTurns) {

        ConstructRulesStruct constructRulesStruct = constructHandle.getRules();

        if (constructRulesStruct.getSurfaceType() == ConstructSurfaceType.CAVE)
            return passesBiomeRule(scratch, constructRulesStruct, anchorX, anchorZ)
                    && passesCaveRule(scratch, constructHandle, constructRulesStruct, anchorX, anchorZ, quarterTurns);

        return passesBiomeRule(scratch, constructRulesStruct, anchorX, anchorZ)
                && passesSurfaceRule(scratch, constructRulesStruct, anchorX, anchorZ)
                && passesHeightRule(scratch, constructRulesStruct, anchorX, anchorZ)
                && passesSlopeRule(scratch, constructHandle, constructRulesStruct, anchorX, anchorZ, quarterTurns);
    }

    private boolean passesBiomeRule(
            ConstructPlacementAsyncContainer scratch,
            ConstructRulesStruct constructRulesStruct,
            long anchorX,
            long anchorZ) {

        if (!constructRulesStruct.hasBiomeRule())
            return true;

        biomeManager.sampleBiomeField(scratch.surfacePointStruct.resolve(anchorX, anchorZ), scratch.biomeBlendStruct);

        return constructRulesStruct.getBiomeIDs().contains(scratch.biomeBlendStruct.getDominantBiome().getBiomeID());
    }

    private boolean passesSurfaceRule(
            ConstructPlacementAsyncContainer scratch,
            ConstructRulesStruct constructRulesStruct,
            long anchorX,
            long anchorZ) {
        return switch (constructRulesStruct.getSurfaceType()) {
            case LAND -> !probeFlooded(scratch, anchorX, anchorZ);
            case UNDERWATER -> probeFlooded(scratch, anchorX, anchorZ);
            case ANY, CAVE -> true;
        };
    }

    private boolean passesCaveRule(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle,
            ConstructRulesStruct constructRulesStruct,
            long anchorX,
            long anchorZ,
            int quarterTurns) {

        int floorY = probeConstructFloor(
                scratch, constructHandle, anchorX, anchorZ,
                constructRulesStruct.getMinGroundHeightBlocks(), constructRulesStruct.getMaxGroundHeightBlocks());

        if (floorY == WorldSetting.CAVE_FLOOR_NONE)
            return false;

        if (!constructRulesStruct.isSlopeLimited())
            return true;

        int lowestY = floorY - constructRulesStruct.getMaxSlopeBlocks();
        int highestY = floorY + constructRulesStruct.getMaxSlopeBlocks();
        int minX = constructHandle.getMinOffsetX();
        int maxX = constructHandle.getMaxOffsetX();
        int minZ = constructHandle.getMinOffsetZ();
        int maxZ = constructHandle.getMaxOffsetZ();

        return probeCornerFloor(scratch, anchorX, anchorZ, minX, minZ, quarterTurns, lowestY, highestY)
                && probeCornerFloor(scratch, anchorX, anchorZ, maxX, minZ, quarterTurns, lowestY, highestY)
                && probeCornerFloor(scratch, anchorX, anchorZ, minX, maxZ, quarterTurns, lowestY, highestY)
                && probeCornerFloor(scratch, anchorX, anchorZ, maxX, maxZ, quarterTurns, lowestY, highestY);
    }

    private boolean probeCornerFloor(
            ConstructPlacementAsyncContainer scratch,
            long anchorX,
            long anchorZ,
            int offsetX,
            int offsetZ,
            int quarterTurns,
            int lowestY,
            int highestY) {
        return probeCaveFloor(
                scratch,
                anchorX + ConstructPlacementUtility.rotateX(offsetX, offsetZ, quarterTurns),
                anchorZ + ConstructPlacementUtility.rotateZ(offsetX, offsetZ, quarterTurns),
                lowestY, highestY, 1) != WorldSetting.CAVE_FLOOR_NONE;
    }

    private int probeConstructFloor(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle,
            long anchorX,
            long anchorZ,
            int minY,
            int maxY) {

        int clearanceBlocks = Math.max(1, constructHandle.getYOffsetBlocks() + constructHandle.getMaxOffsetY() + 1);

        return probeCaveFloor(scratch, anchorX, anchorZ, minY, maxY, clearanceBlocks);
    }

    private boolean isUnderground(ConstructHandle constructHandle) {
        return constructHandle.getRules().getSurfaceType() == ConstructSurfaceType.CAVE;
    }

    private boolean passesHeightRule(
            ConstructPlacementAsyncContainer scratch,
            ConstructRulesStruct constructRulesStruct,
            long anchorX,
            long anchorZ) {

        int groundHeight = probeGroundHeight(scratch, anchorX, anchorZ);

        return groundHeight >= constructRulesStruct.getMinGroundHeightBlocks()
                && groundHeight <= constructRulesStruct.getMaxGroundHeightBlocks();
    }

    private boolean passesSlopeRule(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle,
            ConstructRulesStruct constructRulesStruct,
            long anchorX,
            long anchorZ,
            int quarterTurns) {

        if (!constructRulesStruct.isSlopeLimited())
            return true;

        int minX = constructHandle.getMinOffsetX();
        int maxX = constructHandle.getMaxOffsetX();
        int minZ = constructHandle.getMinOffsetZ();
        int maxZ = constructHandle.getMaxOffsetZ();

        int height00 = probeFootprintHeight(scratch, anchorX, anchorZ, minX, minZ, quarterTurns);
        int height10 = probeFootprintHeight(scratch, anchorX, anchorZ, maxX, minZ, quarterTurns);
        int height01 = probeFootprintHeight(scratch, anchorX, anchorZ, minX, maxZ, quarterTurns);
        int height11 = probeFootprintHeight(scratch, anchorX, anchorZ, maxX, maxZ, quarterTurns);
        int anchorHeight = probeGroundHeight(scratch, anchorX, anchorZ);

        int lowest = Math.min(Math.min(Math.min(height00, height10), Math.min(height01, height11)), anchorHeight);
        int highest = Math.max(Math.max(Math.max(height00, height10), Math.max(height01, height11)), anchorHeight);

        return highest - lowest <= constructRulesStruct.getMaxSlopeBlocks();
    }

    private int probeFootprintHeight(
            ConstructPlacementAsyncContainer scratch,
            long anchorX,
            long anchorZ,
            int offsetX,
            int offsetZ,
            int quarterTurns) {
        return probeGroundHeight(
                scratch,
                anchorX + ConstructPlacementUtility.rotateX(offsetX, offsetZ, quarterTurns),
                anchorZ + ConstructPlacementUtility.rotateZ(offsetX, offsetZ, quarterTurns));
    }

    // Anchor \\

    private int resolveAnchorY(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle,
            long anchorX,
            long anchorZ) {

        if (isUnderground(constructHandle)) {

            ConstructRulesStruct constructRulesStruct = constructHandle.getRules();
            int floorY = probeConstructFloor(
                    scratch, constructHandle, anchorX, anchorZ,
                    constructRulesStruct.getMinGroundHeightBlocks(), constructRulesStruct.getMaxGroundHeightBlocks());

            return floorY == WorldSetting.CAVE_FLOOR_NONE
                    ? WorldSetting.CAVE_FLOOR_NONE
                    : floorY + 1 + constructHandle.getYOffsetBlocks();
        }

        int groundHeight = probeGroundHeight(scratch, anchorX, anchorZ);

        return groundHeight + 1 + constructHandle.getYOffsetBlocks();
    }

    // Probe — every block of the chunk's coordinates read where it truly stands \\

    private int probeGroundHeight(ConstructPlacementAsyncContainer scratch, long chartX, long chartZ) {

        SurfacePointStruct surfacePointStruct = scratch.surfacePointStruct.resolveBlock(chartX, chartZ);

        return worldGenerationManager.probeGroundHeight(
                scratch.worldHandle, surfacePointStruct.getCanonicalBlockX(), surfacePointStruct.getCanonicalBlockZ());
    }

    private boolean probeFlooded(ConstructPlacementAsyncContainer scratch, long chartX, long chartZ) {

        SurfacePointStruct surfacePointStruct = scratch.surfacePointStruct.resolveBlock(chartX, chartZ);

        return worldGenerationManager.probeFlooded(
                scratch.worldHandle, surfacePointStruct.getCanonicalBlockX(), surfacePointStruct.getCanonicalBlockZ());
    }

    private int probeCaveFloor(
            ConstructPlacementAsyncContainer scratch,
            long chartX,
            long chartZ,
            int minY,
            int maxY,
            int clearanceBlocks) {

        SurfacePointStruct surfacePointStruct = scratch.surfacePointStruct.resolveBlock(chartX, chartZ);

        return worldGenerationManager.probeCaveFloor(
                scratch.worldHandle, surfacePointStruct.getCanonicalBlockX(), surfacePointStruct.getCanonicalBlockZ(),
                minY, maxY, clearanceBlocks);
    }

    // Stamp \\

    private void stampConstruct(
            ConstructPlacementAsyncContainer scratch,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long anchorX,
            long anchorZ,
            int anchorY,
            int quarterTurns,
            ConstructBuildPlanStruct constructBuildPlanStruct,
            int fittedCount,
            boolean filled) {

        if (anchorY == WorldSetting.CAVE_FLOOR_NONE)
            return;

        constructStampBranch.stamp(
                scratch.worldHandle, scratch.chunkCoordinate, scratch.subChunks,
                constructHandle, architectureHandle, anchorX, anchorZ, anchorY, quarterTurns,
                null, constructBuildPlanStruct, fittedCount, filled);
    }
}

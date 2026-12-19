package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class CaveDressingBranch extends BranchPackage {

    /*
     * Async — dresses a carved subchunk with the cave biome lining each
     * stretch of it. Rock within a cave biome's lining becomes its rock,
     * floors, ceilings and the beds under still water take their own
     * blocks, and floors, walls and ceilings take its coverings; the cave
     * biome lining each cell is reported back so its veins can set their
     * contents into whatever block the cell becomes. Dry ceilings
     * and floors grow small stalactites and stalagmites cut from octants,
     * thin spikes or a thick base tapering to a spike. Tall dry chambers
     * found down a few columns per chunk raise giant cones and columns
     * built of blocks, each read down its own column so every subchunk it
     * crosses lays the same formation. Water never meets a speleothem.
     */

    // Internal
    private CaveCarveBranch caveCarveBranch;
    private CaveRegionBranch caveRegionBranch;

    // Settings
    private int chunkSize;
    private int maxLengthBlocks;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.maxLengthBlocks = WorldSetting.SPELEOTHEM_MAX_LENGTH_BLOCKS;
    }

    @Override
    protected void get() {

        this.caveCarveBranch = get(CaveCarveBranch.class);
        this.caveRegionBranch = get(CaveRegionBranch.class);
    }

    // Formations \\

    void prepareFormations(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int offsetY) {

        int chunkX = Coordinate2Long.unpackX(chunkCoordinate);
        int chunkZ = Coordinate2Long.unpackY(chunkCoordinate);
        long seed = worldHandle.getSeed() ^ WorldSetting.SPELEOTHEM_GIANT_SITE_SALT;

        caveVolumeAsyncContainer.formationCount = 0;

        for (int site = 0; site < WorldSetting.SPELEOTHEM_GIANT_SITES_PER_CHUNK; site++) {

            long siteHash = TerrainCarveUtility.hashCell(seed, chunkX, site, chunkZ);
            int localX = Math.min((int) (roll(siteHash, 0) * chunkSize), chunkSize - 1);
            int localZ = Math.min((int) (roll(siteHash, 1) * chunkSize), chunkSize - 1);
            float roomBlocks = Math.min(
                    Math.min(localX, chunkSize - 1 - localX),
                    Math.min(localZ, chunkSize - 1 - localZ)) + EngineSetting.CELL_CENTER_OFFSET;

            if (roomBlocks < WorldSetting.SPELEOTHEM_GIANT_MIN_RADIUS_BLOCKS)
                continue;

            prepareSite(worldHandle, chunkCoordinate, terrainColumnAsyncContainer, caveVolumeAsyncContainer, offsetY,
                    localX, localZ, roomBlocks, siteHash);
        }
    }

    private void prepareSite(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int offsetY,
            int localX,
            int localZ,
            float roomBlocks,
            long siteHash) {

        int columnIndex = localZ * chunkSize + localX;

        if (terrainColumnAsyncContainer.columnSeaZone[columnIndex] == WorldSetting.TERRAIN_COLUMN_SEA_ZONE_FLOOD)
            return;

        int groundHeight = terrainColumnAsyncContainer.groundHeightBlocks[columnIndex];
        int scanFromY = Math.max(
                offsetY
                - WorldSetting.CAVE_VOLUME_SCAN_MARGIN, terrainColumnAsyncContainer.columnCaveFloorY[columnIndex] - 1);
        int scanToY = Math.min(
                offsetY + chunkSize - 1 + WorldSetting.CAVE_VOLUME_SCAN_MARGIN,
                Math.min(terrainColumnAsyncContainer.columnCaveCeilingY[columnIndex], groundHeight) + 1);

        if (scanToY - scanFromY
                < WorldSetting.SPELEOTHEM_GIANT_MIN_SPAN_BLOCKS + WorldSetting.SPELEOTHEM_GIANT_SPAN_MARGIN_BLOCKS)
            return;

        long chunkOriginX = (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        long chunkOriginZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;
        long latticeOriginX = TerrainCarveUtility.alignDown(chunkOriginX + localX);
        long latticeOriginZ = TerrainCarveUtility.alignDown(chunkOriginZ + localZ);
        CaveFrameStruct caveFrameStruct = caveVolumeAsyncContainer.columnCaveFrameStruct;

        caveCarveBranch.fillColumnFrame(
                worldHandle, terrainColumnAsyncContainer.surfacePointStruct, latticeOriginX, latticeOriginZ,
                latticeOriginX - chunkOriginX, latticeOriginZ - chunkOriginZ, false,
                caveVolumeAsyncContainer.columnLattice, caveFrameStruct, scanFromY, scanToY + 1);
        copyLakeSites(caveVolumeAsyncContainer.chunkCaveFrameStruct, caveFrameStruct);

        CaveDensityAsyncContainer fieldCaveDensityAsyncContainer =
                caveCarveBranch.bindField(caveFrameStruct, terrainColumnAsyncContainer);

        caveCarveBranch.queueColumn(fieldCaveDensityAsyncContainer, columnIndex,
                localX + EngineSetting.CELL_CENTER_OFFSET, localZ
                + EngineSetting.CELL_CENTER_OFFSET, scanFromY, scanToY);
        caveCarveBranch.computeField(fieldCaveDensityAsyncContainer);

        for (int worldY = scanFromY; worldY <= scanToY; worldY++) {

            int point = worldY - scanFromY;

            caveVolumeAsyncContainer.scanHollow[point] = fieldCaveDensityAsyncContainer.getDensity(point) > 0f
                    && !fieldCaveDensityAsyncContainer.isLakeWater(point);
        }

        int floorY = Integer.MIN_VALUE;

        for (int worldY = scanFromY + 1; worldY <= scanToY; worldY++) {

            boolean hollow = caveVolumeAsyncContainer.scanHollow[worldY - scanFromY];
            boolean belowHollow = caveVolumeAsyncContainer.scanHollow[worldY - 1 - scanFromY];

            if (hollow && !belowHollow)
                floorY = worldY - 1;
            else if (!hollow && belowHollow && floorY != Integer.MIN_VALUE) {
                prepareRun(
                        worldHandle, terrainColumnAsyncContainer, caveVolumeAsyncContainer, caveFrameStruct,
                        chunkOriginX, chunkOriginZ, offsetY,
                        localX, localZ, columnIndex, floorY, worldY, roomBlocks, siteHash);
                floorY = Integer.MIN_VALUE;
            }
        }
    }

    private void prepareRun(
            WorldHandle worldHandle,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            CaveFrameStruct caveFrameStruct,
            long chunkOriginX,
            long chunkOriginZ,
            int offsetY,
            int localX,
            int localZ,
            int columnIndex,
            int floorY,
            int ceilingY,
            float roomBlocks,
            long siteHash) {

        int span = ceilingY - floorY - 1;

        if (span < WorldSetting.SPELEOTHEM_GIANT_MIN_SPAN_BLOCKS
                || span > WorldSetting.SPELEOTHEM_GIANT_MAX_SPAN_BLOCKS)
            return;

        if (floorY + 1 - WorldSetting.SPELEOTHEM_GIANT_FLARE_BLOCKS > offsetY + chunkSize - 1
                || ceilingY - 1 + WorldSetting.SPELEOTHEM_GIANT_FLARE_BLOCKS < offsetY)
            return;

        TerrainCaveProfileStruct terrainCaveProfileStruct = caveRegionBranch.resolveProfile(
                worldHandle, terrainColumnAsyncContainer.surfacePointStruct, caveFrameStruct, chunkOriginX,
                chunkOriginZ,
                localX + 0.5f, floorY + 1 + span / 2, localZ + 0.5f,
                terrainColumnAsyncContainer.groundHeightBlocks[columnIndex]);

        if (terrainCaveProfileStruct == null || !terrainCaveProfileStruct.speleothems
                || terrainCaveProfileStruct.giants <= 0f)
            return;

        long formHash = TerrainCarveUtility.hashCell(
                siteHash ^ WorldSetting.SPELEOTHEM_GIANT_FORM_SALT, localX, floorY, localZ);

        if (roll(formHash, 0) >= terrainCaveProfileStruct.giants)
            return;

        float widest = Math.min(terrainCaveProfileStruct.maxGiantRadiusBlocks, roomBlocks);
        float radius = Math.max(WorldSetting.SPELEOTHEM_GIANT_MIN_RADIUS_BLOCKS,
                WorldSetting.SPELEOTHEM_GIANT_MIN_RADIUS_BLOCKS
                        + (widest - WorldSetting.SPELEOTHEM_GIANT_MIN_RADIUS_BLOCKS) * roll(formHash, 1));
        float stalagmiteReach = 0f;
        float stalactiteReach = 0f;
        float waist = 0f;

        if (roll(formHash, 2) < WorldSetting.SPELEOTHEM_GIANT_COLUMN_SHARE) {
            stalagmiteReach = span * lerp(WorldSetting.SPELEOTHEM_GIANT_COLUMN_MIN_REACH, 1f, roll(formHash, 3));
            stalactiteReach = span * lerp(WorldSetting.SPELEOTHEM_GIANT_COLUMN_MIN_REACH, 1f, roll(formHash, 4));
            waist = radius * WorldSetting.SPELEOTHEM_GIANT_WAIST_RATIO;
        } else {
            boolean stalactite = roll(formHash, 5) < WorldSetting.SPELEOTHEM_GIANT_STALACTITE_SHARE;
            boolean stalagmite = !stalactite || roll(formHash, 6) < WorldSetting.SPELEOTHEM_GIANT_STALAGMITE_SHARE;

            if (stalagmite)
                stalagmiteReach = span * lerp(
                        WorldSetting.SPELEOTHEM_GIANT_MIN_REACH, WorldSetting.SPELEOTHEM_GIANT_MAX_REACH,
                        roll(formHash, 3));

            if (stalactite)
                stalactiteReach = span * lerp(
                        WorldSetting.SPELEOTHEM_GIANT_MIN_REACH, WorldSetting.SPELEOTHEM_GIANT_MAX_REACH,
                        roll(formHash, 4));
        }

        CaveFormationStruct caveFormationStruct = caveVolumeAsyncContainer.addFormation();

        if (caveFormationStruct == null)
            return;

        caveFormationStruct.set(
                localX + 0.5f, localZ + 0.5f, floorY, ceilingY,
                stalagmiteReach, stalactiteReach, radius, waist, terrainCaveProfileStruct.speleothemBlockID);
    }

    private void copyLakeSites(CaveFrameStruct sourceCaveFrameStruct, CaveFrameStruct targetCaveFrameStruct) {

        targetCaveFrameStruct.clearLakeSites();

        for (int i = 0; i < sourceCaveFrameStruct.lakeSiteCount; i++) {

            CaveLakeSiteStruct fromCaveLakeSiteStruct = sourceCaveFrameStruct.lakeSites[i];

            targetCaveFrameStruct.addLakeSite().set(
                    fromCaveLakeSiteStruct.centerX, fromCaveLakeSiteStruct.centerZ, fromCaveLakeSiteStruct.waterY,
                    fromCaveLakeSiteStruct.radiusX, fromCaveLakeSiteStruct.radiusZ, fromCaveLakeSiteStruct.depth,
                    fromCaveLakeSiteStruct.headroom);
        }
    }

    // Speleothems \\

    int resolveSpeleothemMask(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int localX,
            int worldY,
            int localZ) {

        caveVolumeAsyncContainer.speleothemBlockID = EngineSetting.REGISTRY_RESERVED_ID;

        int mask = resolveFormationMask(caveVolumeAsyncContainer, localX, worldY, localZ);

        if (!caveVolumeAsyncContainer.isHollow(localX, worldY, localZ))
            return mask;

        mask |= resolveHangingMask(worldHandle, chunkCoordinate, terrainColumnAsyncContainer, caveVolumeAsyncContainer,
                localX, worldY, localZ);
        mask |= resolveRisingMask(worldHandle, chunkCoordinate, terrainColumnAsyncContainer, caveVolumeAsyncContainer,
                localX, worldY, localZ);

        return mask;
    }

    private int resolveFormationMask(
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int localX,
            int worldY,
            int localZ) {

        int mask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;
        float half = GeometrySetting.SUB_BLOCK_SIZE * 0.5f;

        for (int i = 0; i < caveVolumeAsyncContainer.formationCount; i++) {

            CaveFormationStruct caveFormationStruct = caveVolumeAsyncContainer.formations[i];

            if (worldY < caveFormationStruct.getLowestY() || worldY > caveFormationStruct.getHighestY())
                continue;

            int formationMask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;

            for (int octant = 0; octant < GeometrySetting.SUB_BLOCK_OCTANT_COUNT; octant++) {

                float pointX = localX + half + SubBlockUtility.getOctantX(octant) * GeometrySetting.SUB_BLOCK_SIZE;
                float pointY = worldY + half + SubBlockUtility.getOctantY(octant) * GeometrySetting.SUB_BLOCK_SIZE;
                float pointZ = localZ + half + SubBlockUtility.getOctantZ(octant) * GeometrySetting.SUB_BLOCK_SIZE;
                float dx = pointX - caveFormationStruct.centerX;
                float dz = pointZ - caveFormationStruct.centerZ;
                float spread = caveFormationStruct.computeRadius(pointY);

                if (spread > 0f && dx * dx + dz * dz <= spread * spread)
                    formationMask |= SubBlockUtility.getOctantBit(octant);
            }

            if (formationMask != GeometrySetting.SUB_BLOCK_MASK_EMPTY) {
                mask |= formationMask;
                caveVolumeAsyncContainer.speleothemBlockID = caveFormationStruct.blockID;
            }
        }

        return mask;
    }

    private int resolveHangingMask(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int localX,
            int worldY,
            int localZ) {

        for (int segment = 0; segment < maxLengthBlocks; segment++) {

            int anchorY = worldY + segment;

            if (!caveVolumeAsyncContainer.isHollow(localX, anchorY, localZ))
                return GeometrySetting.SUB_BLOCK_MASK_EMPTY;

            if (!caveVolumeAsyncContainer.isSolid(localX, anchorY + 1, localZ))
                continue;

            return resolveSpikeMask(
                    worldHandle, chunkCoordinate, terrainColumnAsyncContainer, caveVolumeAsyncContainer, localX,
                    anchorY, localZ, segment, true);
        }

        return GeometrySetting.SUB_BLOCK_MASK_EMPTY;
    }

    private int resolveRisingMask(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int localX,
            int worldY,
            int localZ) {

        for (int segment = 0; segment < maxLengthBlocks; segment++) {

            int anchorY = worldY - segment;

            if (!caveVolumeAsyncContainer.isHollow(localX, anchorY, localZ))
                return GeometrySetting.SUB_BLOCK_MASK_EMPTY;

            if (!caveVolumeAsyncContainer.isSolid(localX, anchorY - 1, localZ))
                continue;

            return resolveSpikeMask(
                    worldHandle, chunkCoordinate, terrainColumnAsyncContainer, caveVolumeAsyncContainer, localX,
                    anchorY, localZ, segment, false);
        }

        return GeometrySetting.SUB_BLOCK_MASK_EMPTY;
    }

    private int resolveSpikeMask(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int localX,
            int anchorY,
            int localZ,
            int segment,
            boolean hanging) {

        int columnIndex = localZ * chunkSize + localX;
        long chunkOriginX = (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        long chunkOriginZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;

        TerrainCaveProfileStruct terrainCaveProfileStruct = caveRegionBranch.resolveProfile(
                worldHandle, terrainColumnAsyncContainer.surfacePointStruct,
                caveVolumeAsyncContainer.chunkCaveFrameStruct, chunkOriginX, chunkOriginZ,
                localX + 0.5f, anchorY, localZ + 0.5f, terrainColumnAsyncContainer.groundHeightBlocks[columnIndex]);

        if (terrainCaveProfileStruct == null || !terrainCaveProfileStruct.speleothems)
            return GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        long spikeHash = TerrainCarveUtility.hashCell(
                worldHandle.getSeed() ^ (hanging
                        ? WorldSetting.SPELEOTHEM_STALACTITE_SEED_SALT
                        : WorldSetting.SPELEOTHEM_STALAGMITE_SEED_SALT),
                (int) (chunkOriginX + localX), anchorY, (int) (chunkOriginZ + localZ));

        if (roll(spikeHash, 0)
                >= (hanging ? terrainCaveProfileStruct.stalactites : terrainCaveProfileStruct.stalagmites))
            return GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        int lengthBlocks = Math.min(1 + (int) (roll(spikeHash, 1) * terrainCaveProfileStruct.maxLengthBlocks),
                terrainCaveProfileStruct.maxLengthBlocks);

        if (segment >= lengthBlocks)
            return GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        int lengthHalves = lengthBlocks * EngineSetting.SUB_BLOCK_DIVISIONS
                - (roll(spikeHash, 2) < WorldSetting.SPELEOTHEM_BLUNT_SHARE ? 0 : 1);
        boolean thick = roll(spikeHash, 3) < (hanging
                ? WorldSetting.SPELEOTHEM_STALACTITE_THICK_SHARE
                : WorldSetting.SPELEOTHEM_STALAGMITE_THICK_SHARE);
        int quadrants = EngineSetting.SUB_BLOCK_DIVISIONS * EngineSetting.SUB_BLOCK_DIVISIONS;
        int quadrant = Math.min((int) (roll(spikeHash, 4) * quadrants), quadrants - 1);
        int mask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        for (int layer = 0; layer < EngineSetting.SUB_BLOCK_DIVISIONS; layer++) {

            int half = segment * EngineSetting.SUB_BLOCK_DIVISIONS + layer;

            if (half >= lengthHalves)
                break;

            int octantY = hanging ? EngineSetting.SUB_BLOCK_DIVISIONS - 1 - layer : layer;

            mask |= thick && half * 2 < lengthHalves
                    ? SubBlockUtility.layerMask(octantY)
                    : SubBlockUtility.getOctantBit(SubBlockUtility.getOctant(
                            quadrant % EngineSetting.SUB_BLOCK_DIVISIONS, octantY,
                            quadrant / EngineSetting.SUB_BLOCK_DIVISIONS));
        }

        caveVolumeAsyncContainer.speleothemBlockID = terrainCaveProfileStruct.speleothemBlockID;

        return mask;
    }

    // Rock \\

    short resolveRock(
            WorldHandle worldHandle,
            long chunkCoordinate,
            TerrainColumnAsyncContainer terrainColumnAsyncContainer,
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int localX,
            int worldY,
            int localZ,
            short blockID,
            int mask,
            short stoneBlockID) {

        int columnIndex = localZ * chunkSize + localX;

        caveVolumeAsyncContainer.cellCoverage = WorldSetting.COVERAGE_NONE;
        caveVolumeAsyncContainer.cellTerrainCaveProfileStruct = null;

        if (blockID != stoneBlockID && blockID != terrainColumnAsyncContainer.columnRockBlockID[columnIndex])
            return blockID;

        float density = caveVolumeAsyncContainer.getDensity(localX, worldY, localZ);

        if (density <= -WorldSetting.CAVE_BIOME_MAX_SHELL_BLOCKS)
            return blockID;

        long chunkOriginX = (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        long chunkOriginZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;
        int groundHeight = terrainColumnAsyncContainer.groundHeightBlocks[columnIndex];

        TerrainCaveProfileStruct terrainCaveProfileStruct = caveRegionBranch.resolveProfile(
                worldHandle, terrainColumnAsyncContainer.surfacePointStruct,
                caveVolumeAsyncContainer.chunkCaveFrameStruct, chunkOriginX, chunkOriginZ,
                localX + 0.5f, worldY, localZ + 0.5f, groundHeight);

        if (terrainCaveProfileStruct == null || density <= -terrainCaveProfileStruct.shellBlocks)
            return blockID;

        caveVolumeAsyncContainer.cellTerrainCaveProfileStruct = terrainCaveProfileStruct;

        short resultBlockID = terrainCaveProfileStruct.rockBlockID;
        short coverage;
        int variance;

        if (caveVolumeAsyncContainer.isCavity(localX, worldY + 1, localZ)) {

            if (!caveVolumeAsyncContainer.isHollow(localX, worldY + 1, localZ))
                return terrainCaveProfileStruct.bedBlockID;

            resultBlockID = terrainCaveProfileStruct.floorBlockID;
            coverage = terrainCaveProfileStruct.floorCoverage;
            variance = terrainCaveProfileStruct.floorCoverageVariance;
        } else if (caveVolumeAsyncContainer.isHollow(localX, worldY - 1, localZ)) {
            resultBlockID = terrainCaveProfileStruct.ceilingBlockID;
            coverage = terrainCaveProfileStruct.ceilingCoverage;
            variance = terrainCaveProfileStruct.ceilingCoverageVariance;
        } else if (isBesideHollow(caveVolumeAsyncContainer, localX, worldY, localZ)) {
            coverage = terrainCaveProfileStruct.wallCoverage;
            variance = terrainCaveProfileStruct.wallCoverageVariance;
        } else
            return resultBlockID;

        if (mask == GeometrySetting.SUB_BLOCK_MASK_FULL && CoverageUtility.isCovered(coverage))
            caveVolumeAsyncContainer.cellCoverage = resolveCellCoverage(
                    worldHandle, coverage, variance, chunkOriginX + localX, worldY, chunkOriginZ + localZ);

        return resultBlockID;
    }

    private boolean isBesideHollow(
            CaveVolumeAsyncContainer caveVolumeAsyncContainer,
            int localX,
            int worldY,
            int localZ) {
        return (localX > 0 && caveVolumeAsyncContainer.isHollow(localX - 1, worldY, localZ))
                || (localX < chunkSize - 1 && caveVolumeAsyncContainer.isHollow(localX + 1, worldY, localZ))
                || (localZ > 0 && caveVolumeAsyncContainer.isHollow(localX, worldY, localZ - 1))
                || (localZ < chunkSize - 1 && caveVolumeAsyncContainer.isHollow(localX, worldY, localZ + 1));
    }

    private short resolveCellCoverage(
            WorldHandle worldHandle,
            short coverage,
            int variance,
            long worldX,
            int worldY,
            long worldZ) {

        if (variance == 0)
            return coverage;

        int patch = WorldSetting.BIOME_COVERING_VARIANCE_PATCH_BLOCKS;
        float shortfall = TerrainCarveUtility.rollCell(
                worldHandle.getSeed(), WorldSetting.BIOME_COVERING_VARIANCE_SALT,
                (int) Math.floorDiv(worldX, patch), Math.floorDiv(worldY, patch), (int) Math.floorDiv(worldZ, patch));

        return CoverageUtility.addLevels(coverage, -(int) (shortfall * (variance + 1)));
    }

    // Math \\

    private static float roll(long hash, int index) {
        return BiomeFieldUtility.hash01(hash + index * WorldSetting.CAVE_ROLL_STRIDE);
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }
}

package application.bootstrap.worldpipeline.passagemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructPassageStruct;
import application.bootstrap.worldpipeline.passage.PassageFeatureStruct;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.passage.PassageStreamStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.util.PassageProfileUtility;
import application.bootstrap.worldpipeline.util.PlacementNoiseUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class PassageColumnBranch extends BranchPackage {

    /*
     * Async — reads one column of a chunk against a planned passage, alike for the pass that cuts it and the pass
     * that builds along it: where it stands along and beside the line, how far beyond the floor's edge it lies once
     * the wall is roughened, and how near the stream runs. The roughness is read from the passage's own seed at the
     * column's place in the plan, so a wall carries on unbroken from chunk to chunk.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;

    // Internal \\

    @Override
    protected void get() {
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Chunk \\

    boolean reachesChunk(
            long chunkCoordinate,
            PassagePathStruct passagePathStruct,
            FrameTransformStruct frameTransformStruct) {

        double originX = (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE;
        double originZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE;
        double farX = originX + EngineSetting.CHUNK_SIZE;
        double farZ = originZ + EngineSetting.CHUNK_SIZE;
        double cornerAX = frameTransformStruct.mapX(originX, originZ);
        double cornerAZ = frameTransformStruct.mapZ(originX, originZ);
        double cornerBX = frameTransformStruct.mapX(farX, farZ);
        double cornerBZ = frameTransformStruct.mapZ(farX, farZ);

        return passagePathStruct.overlaps(Math.min(cornerAX, cornerBX), Math.min(cornerAZ, cornerBZ),
                Math.max(cornerAX, cornerBX), Math.max(cornerAZ, cornerBZ));
    }

    // Column \\

    void place(
            PassageStampAsyncContainer scratch,
            long chunkCoordinate,
            FrameTransformStruct frameTransformStruct,
            int localX,
            int localZ) {

        double columnX = (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + localX
                + WorldSetting.BLOCK_CENTER_OFFSET;
        double columnZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + localZ
                + WorldSetting.BLOCK_CENTER_OFFSET;

        scratch.localX = localX;
        scratch.localZ = localZ;
        scratch.x = frameTransformStruct.mapX(columnX, columnZ);
        scratch.z = frameTransformStruct.mapZ(columnX, columnZ);
    }

    boolean resolve(PassageStampAsyncContainer scratch, long chunkCoordinate, PassagePathStruct passagePathStruct) {

        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        ConstructPassageStruct constructPassageStruct = passagePathStruct.getPassage();

        scratch.distance = RoadPathUtility.locate(
                passagePathStruct.getCenterline(), scratch.x, scratch.z, roadQueryStruct);
        scratch.offset = PassageProfileUtility.resolveOffset(roadQueryStruct, scratch.x, scratch.z);
        scratch.side = PassageProfileUtility.resolveSide(scratch.offset);
        scratch.along = roadQueryStruct.getAlong();
        scratch.halfWidth = roadQueryStruct.sample(passagePathStruct.getHalfWidthBlocks());
        scratch.floorY = (int) Math.floor(roadQueryStruct.getSurfaceY());
        scratch.floorShare = roadQueryStruct.getSurfaceY() - scratch.floorY;
        scratch.beyond = scratch.distance - scratch.halfWidth;

        double furthest = PassageProfileUtility.resolveReach(passagePathStruct, roadQueryStruct, scratch.side)
                - scratch.halfWidth + constructPassageStruct.getRoughBlocks() * EngineSetting.HALVES_PER_WHOLE
                + WorldSetting.PASSAGE_WALL_SKIN_BLOCKS;

        if (passagePathStruct.getLedgeY() != WorldSetting.PASSAGE_LEDGE_NONE)
            furthest += constructPassageStruct.getLedge().getAlcoveDepthBlocks().getMax();

        if (scratch.beyond > furthest + scratch.halfWidth * WorldSetting.PASSAGE_ROOF_ROUGH_SHARE)
            return false;

        scratch.beyondRough = scratch.beyond + constructPassageStruct.getRoughBlocks() * (readNoise(
                scratch, passagePathStruct.getSeed(), WorldSetting.PASSAGE_WALL_COARSE_WAVELENGTH_BLOCKS)
                + WorldSetting.PASSAGE_WALL_FINE_SHARE * readNoise(
                        scratch, passagePathStruct.getSeed() ^ WorldSetting.PASSAGE_WALL_FINE_SALT,
                        WorldSetting.PASSAGE_WALL_FINE_WAVELENGTH_BLOCKS));
        scratch.groundY = worldGenerationManager.getColumnGroundHeight(
                chunkCoordinate, scratch.localX, scratch.localZ);
        scratch.groundTopY = worldGenerationManager.getColumnSurfaceTopY(
                chunkCoordinate, scratch.localX, scratch.localZ);

        if (constructPassageStruct.isOpenToSky()) {
            scratch.floorRun = PassageProfileUtility.resolveRun(passagePathStruct, scratch.side, scratch.floorY);
            resolveStream(scratch, passagePathStruct);
            findFeatures(scratch, passagePathStruct);
        }

        return true;
    }

    float readNoise(PassageStampAsyncContainer scratch, long seed, double wavelength) {
        return PlacementNoiseUtility.sample2(seed, scratch.x / wavelength, scratch.z / wavelength);
    }

    float resolveRun(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct, int y) {
        return PassageProfileUtility.resolveRun(passagePathStruct, scratch.side, y) - scratch.floorRun;
    }

    // Stream \\

    private void resolveStream(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct) {

        scratch.streamEdge = Float.MAX_VALUE;
        scratch.pooled = false;

        if (!passagePathStruct.hasStream())
            return;

        PassageStreamStruct passageStreamStruct = passagePathStruct.getPassage().getStream();
        float streamOffset = scratch.roadQueryStruct.sample(passagePathStruct.getStreamOffsetBlocks());
        float start = passagePathStruct.getStreamStartBlocks();
        float pool = passagePathStruct.getPoolBlocks();
        float ragged = readNoise(scratch, passagePathStruct.getSeed() ^ WorldSetting.PASSAGE_STREAM_SALT,
                WorldSetting.PASSAGE_WALL_FINE_WAVELENGTH_BLOCKS) * EngineSetting.HALF;

        if (scratch.along >= start && scratch.along <= pool)
            scratch.streamEdge = (float) Math.abs(scratch.offset - streamOffset)
                    - passageStreamStruct.getWidthBlocks() * EngineSetting.HALF + ragged;

        float poolRadius = Math.min(passageStreamStruct.getPoolRadiusBlocks(),
                scratch.halfWidth - WorldSetting.PASSAGE_POOL_BANK_BLOCKS);
        float poolEdge = (float) Math.hypot(scratch.along - pool, scratch.offset) - poolRadius + ragged;
        float plungeEdge = (float) Math.hypot(scratch.along - start, scratch.offset - streamOffset)
                - WorldSetting.PASSAGE_FALL_HALF_LENGTH_BLOCKS;

        scratch.pooled = Math.min(poolEdge, plungeEdge) < 0f;
        scratch.streamEdge = Math.min(scratch.streamEdge, Math.min(poolEdge, plungeEdge));
    }

    // Features \\

    private void findFeatures(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct) {

        PassageFeatureStruct[] features = passagePathStruct.getFeatures();

        scratch.fallPassageFeatureStruct = null;
        scratch.archPassageFeatureStruct = null;
        scratch.alcovePassageFeatureStruct = null;

        for (int i = 0; i < features.length; i++) {

            PassageFeatureStruct passageFeatureStruct = features[i];

            if (passageFeatureStruct.getSide() == -scratch.side)
                continue;

            switch (passageFeatureStruct.getKind()) {
                case FALL -> {
                    if (passageFeatureStruct.reaches(scratch.along, 0f))
                        scratch.fallPassageFeatureStruct = passageFeatureStruct;
                }
                case ARCH -> {
                    if (passageFeatureStruct.reaches(scratch.along, passageFeatureStruct.getHalfLengthBlocks()
                            * WorldSetting.PASSAGE_ARCH_FLARE + WorldSetting.PASSAGE_ARCH_ROUGH_BLOCKS))
                        scratch.archPassageFeatureStruct = passageFeatureStruct;
                }
                case ALCOVE -> {
                    if (passageFeatureStruct.reaches(scratch.along, 0f))
                        scratch.alcovePassageFeatureStruct = passageFeatureStruct;
                }
                default -> {
                }
            }
        }
    }

    // Land \\

    void readLand(PassageStampAsyncContainer scratch, long chunkCoordinate) {

        scratch.soilBlockID = worldGenerationManager.getColumnSoilBlockID(
                chunkCoordinate, scratch.localX, scratch.localZ);
        scratch.cliffBlockID = worldGenerationManager.getColumnCliffBlockID(
                chunkCoordinate, scratch.localX, scratch.localZ);
        scratch.bankBlockID = worldGenerationManager.getColumnBankBlockID(
                chunkCoordinate, scratch.localX, scratch.localZ);
        scratch.bedBlockID = worldGenerationManager.getColumnBedBlockID(
                chunkCoordinate, scratch.localX, scratch.localZ);
    }
}

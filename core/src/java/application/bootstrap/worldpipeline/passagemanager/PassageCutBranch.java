package application.bootstrap.worldpipeline.passagemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.passage.PassageFeatureStruct;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.passage.PassageRoofStruct;
import application.bootstrap.worldpipeline.passage.PassageStreamStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ChunkWriteUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.LiquidFlowUtility;
import application.bootstrap.worldpipeline.util.PassageProfileUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class PassageCutBranch extends BranchPackage {

    /*
     * Async — cuts one planned passage into one chunk, column by column, only ever from the ground there down. Sealing
     * comes first, for every passage of a place before any is cut: the walls, shelves and floor an open passage will
     * bare are laid in the rock the land's own cliffs are made of, shutting off any cave that ran through them, and a
     * roofed passage is faced in the same rock and floored where a cave ran under it. Cutting then takes out all that
     * lies nearer the line than the walls, leaves the arches standing, hollows the alcoves and lays the land's soil on
     * the floor and the broad shelves, so passages open into one another. A stream runs a block below the floor in
     * water that never runs dry, stepping down with it, and the channel feeding it is cut from the water it is led from
     * to the lip it falls from. A roofed passage is an arched way through the rock, lined where its construct lines it.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private PassageColumnBranch passageColumnBranch;
    private PassageStampAsyncContainer stampContainer;

    // Internal \\

    @Override
    protected void create() {
        this.stampContainer = create(PassageStampAsyncContainer.class);
    }

    @Override
    protected void get() {

        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.passageColumnBranch = get(PassageColumnBranch.class);
    }

    // Seal \\

    void seal(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            FrameTransformStruct frameTransformStruct) {

        if (!passageColumnBranch.reachesChunk(chunkCoordinate, passagePathStruct, frameTransformStruct))
            return;

        PassageStampAsyncContainer scratch = stampContainer.getInstance();
        boolean open = passagePathStruct.getPassage().isOpenToSky();

        for (int localZ = 0; localZ < EngineSetting.CHUNK_SIZE; localZ++)
            for (int localX = 0; localX < EngineSetting.CHUNK_SIZE; localX++) {

                passageColumnBranch.place(scratch, chunkCoordinate, frameTransformStruct, localX, localZ);

                if (!passageColumnBranch.resolve(scratch, chunkCoordinate, passagePathStruct))
                    continue;

                passageColumnBranch.readLand(scratch, chunkCoordinate);

                if (open)
                    sealOpen(scratch, subChunks, passagePathStruct);
                else
                    sealRoofed(scratch, subChunks, passagePathStruct);
            }
    }

    private void sealOpen(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct) {

        int floorTopY = scratch.floorY + resolveTalus(scratch, passagePathStruct);
        boolean floor = scratch.beyondRough <= 0.0;
        int backing = 0;
        int lowestY = floor ? floorTopY : scratch.floorY - WorldSetting.PASSAGE_FLOOR_SKIN_BLOCKS;

        for (int y = scratch.groundY - 1; y > lowestY; y--)
            if (y > scratch.floorY && isOpen(scratch, passagePathStruct, y))
                backing = WorldSetting.PASSAGE_FLOOR_SKIN_BLOCKS;
            else if (backing-- > 0 || isSkin(scratch, passagePathStruct, y))
                ChunkWriteUtility.writeSolid(subChunks, scratch.localX, y, scratch.localZ, scratch.cliffBlockID);

        if (floor)
            for (int y = Math.min(floorTopY, scratch.groundY - 1);
                    y > scratch.floorY - WorldSetting.PASSAGE_FLOOR_SKIN_BLOCKS; y--)
                ChunkWriteUtility.writeSolid(subChunks, scratch.localX, y, scratch.localZ, scratch.cliffBlockID);
    }

    private void sealRoofed(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct) {

        float share = resolveRoofShare(scratch, passagePathStruct);
        float innerShare = Math.max(0f, share - WorldSetting.PASSAGE_WALL_SKIN_BLOCKS / scratch.halfWidth);

        if (innerShare >= 1f)
            return;

        int footY = scratch.floorY + resolveRoofRise(share, passagePathStruct);
        int crownY = resolveCeilingY(scratch, passagePathStruct, innerShare) + WorldSetting.PASSAGE_FLOOR_SKIN_BLOCKS;

        for (int y = scratch.floorY; y <= Math.min(crownY, scratch.groundY - 1); y++)
            if (y == footY || ChunkWriteUtility.isFilled(subChunks, scratch.localX, y, scratch.localZ))
                ChunkWriteUtility.writeSolid(subChunks, scratch.localX, y, scratch.localZ, scratch.cliffBlockID);
    }

    // Cut \\

    void cut(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            FrameTransformStruct frameTransformStruct) {

        if (!passageColumnBranch.reachesChunk(chunkCoordinate, passagePathStruct, frameTransformStruct))
            return;

        PassageStampAsyncContainer scratch = stampContainer.getInstance();
        boolean open = passagePathStruct.getPassage().isOpenToSky();

        for (int localZ = 0; localZ < EngineSetting.CHUNK_SIZE; localZ++)
            for (int localX = 0; localX < EngineSetting.CHUNK_SIZE; localX++) {

                passageColumnBranch.place(scratch, chunkCoordinate, frameTransformStruct, localX, localZ);

                boolean reached = passageColumnBranch.resolve(scratch, chunkCoordinate, passagePathStruct);

                if (reached && !open)
                    cutRoofed(scratch, subChunks, passagePathStruct);

                if (reached && open) {
                    passageColumnBranch.readLand(scratch, chunkCoordinate);
                    cutOpen(scratch, subChunks, passagePathStruct);
                    runStream(scratch, chunkCoordinate, subChunks, passagePathStruct, frameTransformStruct);
                }

                if (passagePathStruct.getFeeder() != null)
                    cutFeeder(scratch, chunkCoordinate, subChunks, passagePathStruct, reached);
            }
    }

    // Open \\

    private void cutOpen(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct) {

        int floorTopY = scratch.floorY + resolveTalus(scratch, passagePathStruct);
        boolean floor = scratch.beyondRough <= 0.0 && scratch.groundY >= floorTopY;
        boolean opened = floor;

        if (floor)
            dressFloor(scratch, subChunks, passagePathStruct, floorTopY);

        for (int y = floorTopY + 1; y <= scratch.groundTopY; y++) {

            boolean wasOpen = opened;

            opened = isOpen(scratch, passagePathStruct, y);

            if (opened) {

                if (!wasOpen)
                    dressShelf(scratch, subChunks, passagePathStruct, y - 1);

                ChunkWriteUtility.clearBlock(subChunks, scratch.localX, y, scratch.localZ);
            }
        }

        if (floor && floorTopY == scratch.floorY && scratch.floorShare >= WorldSetting.ROAD_HALF_STEP_FRACTION
                && scratch.streamEdge > WorldSetting.PASSAGE_BANK_BLOCKS
                && scratch.groundTopY > floorTopY
                && ChunkWriteUtility.isFilled(subChunks, scratch.localX, floorTopY, scratch.localZ))
            ChunkWriteUtility.writeBlock(
                    subChunks, scratch.localX, floorTopY + 1, scratch.localZ, scratch.soilBlockID,
                    WorldSetting.DEFAULT_BLOCK_ORIENTATION, SubBlockUtility.layerMask(0), false);
    }

    private int resolveTalus(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct) {

        float fromEnd = passagePathStruct.getCenterline().getLength() - scratch.along;

        if (scratch.streamEdge < WorldSetting.PASSAGE_STREAM_BANK_BLOCKS || scratch.beyondRough > 0.0
                || fromEnd < scratch.halfWidth)
            return 0;

        double share = Math.max(0.0,
                1.0 + scratch.beyondRough / (scratch.halfWidth * WorldSetting.PASSAGE_TALUS_SHARE));

        return Math.max(0, (int) Math.round(share * share * WorldSetting.PASSAGE_TALUS_BLOCKS
                + share * passageColumnBranch.readNoise(scratch,
                        passagePathStruct.getSeed() ^ WorldSetting.PASSAGE_FLOOR_SALT,
                        WorldSetting.PASSAGE_WALL_FINE_WAVELENGTH_BLOCKS)));
    }

    private boolean isOpen(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct, int y) {

        if (scratch.archPassageFeatureStruct != null && isArch(scratch, passagePathStruct, y))
            return false;

        if (scratch.fallPassageFeatureStruct != null
                && y <= scratch.fallPassageFeatureStruct.getHighY() + resolveSpringHeight(scratch))
            return isFallOpen(scratch, passagePathStruct, y);

        float run = passageColumnBranch.resolveRun(scratch, passagePathStruct, y);

        return run >= scratch.beyondRough
                || scratch.alcovePassageFeatureStruct != null && isAlcove(scratch, passagePathStruct, y);
    }

    private boolean isSkin(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct, int y) {
        return passageColumnBranch.resolveRun(scratch, passagePathStruct, y) + WorldSetting.PASSAGE_WALL_SKIN_BLOCKS
                >= scratch.beyondRough
                || scratch.fallPassageFeatureStruct != null
                || scratch.alcovePassageFeatureStruct != null
                        && y >= scratch.alcovePassageFeatureStruct.getLowY()
                        && y <= scratch.alcovePassageFeatureStruct.getHighY()
                                + WorldSetting.PASSAGE_FLOOR_SKIN_BLOCKS;
    }

    private boolean isArch(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct, int y) {

        PassageFeatureStruct passageFeatureStruct = scratch.archPassageFeatureStruct;

        if (y > passageFeatureStruct.getHighY())
            return false;

        float share = PassageProfileUtility.resolveArchShare(scratch.offset, scratch.halfWidth
                + passageColumnBranch.resolveRun(scratch, passagePathStruct, passageFeatureStruct.getLowY()));
        double ragged = (scratch.beyondRough - scratch.beyond) * EngineSetting.HALF_DOUBLE;
        double half = passageFeatureStruct.getHalfLengthBlocks() * (1f + share * WorldSetting.PASSAGE_ARCH_FLARE);

        return Math.abs(scratch.along - passageFeatureStruct.getMiddleBlocks()) <= half + ragged
                && y > passageFeatureStruct.getLowY() - passageFeatureStruct.getDepthBlocks() * share + ragged;
    }

    private boolean isAlcove(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct, int y) {

        PassageFeatureStruct passageFeatureStruct = scratch.alcovePassageFeatureStruct;
        float dome = PassageProfileUtility.resolveDomeShare(
                Math.abs(scratch.along - passageFeatureStruct.getMiddleBlocks())
                        / passageFeatureStruct.getHalfLengthBlocks());
        float height = (passageFeatureStruct.getHighY() - passageFeatureStruct.getLowY()) * dome;
        float raised = y - passageFeatureStruct.getLowY();

        if (raised < 1f || raised > height)
            return false;

        float depth = passageFeatureStruct.getDepthBlocks() * dome
                * (1f - WorldSetting.PASSAGE_ALCOVE_CEILING_FALL * (raised - 1f) / height);

        return scratch.beyondRough <= depth
                + passageColumnBranch.resolveRun(scratch, passagePathStruct, passageFeatureStruct.getLowY() + 1);
    }

    // Fall \\

    private int resolveSpringHeight(PassageStampAsyncContainer scratch) {
        return scratch.fallPassageFeatureStruct.getDepthBlocks() > 0f
                ? WorldSetting.PASSAGE_SPRING_HEIGHT_BLOCKS : 0;
    }

    private boolean isFallOpen(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct, int y) {

        PassageFeatureStruct passageFeatureStruct = scratch.fallPassageFeatureStruct;

        if (scratch.beyond <= WorldSetting.PASSAGE_FALL_WALL_BLOCKS)
            return true;

        int ledgeY = passagePathStruct.getLedgeY();

        if (ledgeY != WorldSetting.PASSAGE_LEDGE_NONE && y > ledgeY
                && y <= ledgeY + WorldSetting.PASSAGE_FALL_WALK_HEIGHT_BLOCKS) {

            float run = passageColumnBranch.resolveRun(scratch, passagePathStruct, ledgeY + 1);

            return scratch.beyondRough <= run
                    && scratch.beyond > Math.max(run - WorldSetting.PASSAGE_FALL_WALK_BLOCKS,
                            WorldSetting.PASSAGE_FALL_WALL_BLOCKS + 1f);
        }

        return y >= passageFeatureStruct.getHighY() && isFalling(scratch)
                && scratch.beyond <= WorldSetting.PASSAGE_FALL_WALL_BLOCKS + passageFeatureStruct.getDepthBlocks();
    }

    private boolean isFalling(PassageStampAsyncContainer scratch) {
        return Math.abs(scratch.along - scratch.fallPassageFeatureStruct.getMiddleBlocks())
                <= WorldSetting.PASSAGE_FALL_HALF_WIDTH_BLOCKS;
    }

    // Dress \\

    private void dressFloor(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            int floorTopY) {

        boolean rock = passageColumnBranch.readNoise(
                scratch, passagePathStruct.getSeed() ^ WorldSetting.PASSAGE_FLOOR_SALT,
                WorldSetting.PASSAGE_FLOOR_WAVELENGTH_BLOCKS) > WorldSetting.PASSAGE_FLOOR_ROCK_LEVEL;

        if (!rock && ChunkWriteUtility.isFilled(subChunks, scratch.localX, floorTopY, scratch.localZ))
            ChunkWriteUtility.writeSolid(
                    subChunks, scratch.localX, floorTopY, scratch.localZ, scratch.soilBlockID);
    }

    private void dressShelf(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            int y) {

        float shelfRun = passageColumnBranch.resolveRun(scratch, passagePathStruct, y + 1)
                - passageColumnBranch.resolveRun(scratch, passagePathStruct, y);

        if (shelfRun >= WorldSetting.PASSAGE_SHELF_SOIL_RUN_BLOCKS && y < scratch.groundY
                && ChunkWriteUtility.isFilled(subChunks, scratch.localX, y, scratch.localZ)
                && passageColumnBranch.readNoise(scratch,
                        passagePathStruct.getSeed() ^ WorldSetting.PASSAGE_FLOOR_SALT,
                        WorldSetting.PASSAGE_FLOOR_WAVELENGTH_BLOCKS) > WorldSetting.PASSAGE_SHELF_SOIL_LEVEL)
            ChunkWriteUtility.writeSolid(subChunks, scratch.localX, y, scratch.localZ, scratch.soilBlockID);
    }

    // Stream \\

    private void runStream(
            PassageStampAsyncContainer scratch,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            FrameTransformStruct frameTransformStruct) {

        boolean fall = scratch.fallPassageFeatureStruct != null && isFalling(scratch)
                && scratch.beyond > WorldSetting.PASSAGE_FALL_WALL_BLOCKS - 1f;

        if (fall)
            pourFall(scratch, subChunks, passagePathStruct);

        if (scratch.streamEdge > WorldSetting.PASSAGE_BANK_BLOCKS || scratch.groundY <= scratch.floorY
                || scratch.beyond > WorldSetting.PASSAGE_FALL_WALL_BLOCKS)
            return;

        PassageStreamStruct passageStreamStruct = passagePathStruct.getPassage().getStream();
        int deepest = passageStreamStruct.getDepthBlocks()
                + (scratch.pooled ? WorldSetting.PASSAGE_POOL_EXTRA_DEPTH_BLOCKS : 0);
        boolean water = scratch.streamEdge < 0f;
        int depth = Math.min(deepest, 1 + (int) -scratch.streamEdge);
        int bedY = scratch.floorY - deepest - 1;

        for (int y = bedY; y <= scratch.floorY; y++) {

            if (water && y >= scratch.floorY - depth) {

                if (y < scratch.floorY)
                    ChunkWriteUtility.writeStillLiquid(subChunks, scratch.localX, y, scratch.localZ,
                            passageStreamStruct.getLiquidBlockID());
                else if (!fall)
                    ChunkWriteUtility.clearBlock(subChunks, scratch.localX, y, scratch.localZ);

                continue;
            }

            ChunkWriteUtility.writeSolid(subChunks, scratch.localX, y, scratch.localZ,
                    y == scratch.floorY ? scratch.bankBlockID : scratch.bedBlockID);
        }

        if (water && !scratch.pooled)
            worldGenerationManager.setColumnFlow(chunkCoordinate, scratch.localX, scratch.localZ,
                    resolveFlow(scratch, frameTransformStruct));
    }

    private void pourFall(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct) {

        PassageFeatureStruct passageFeatureStruct = scratch.fallPassageFeatureStruct;
        short liquidBlockID = passagePathStruct.getPassage().getStream().getLiquidBlockID();
        boolean lip = scratch.beyond > WorldSetting.PASSAGE_FALL_WALL_BLOCKS;

        if (lip && scratch.beyond > WorldSetting.PASSAGE_FALL_WALL_BLOCKS + passageFeatureStruct.getDepthBlocks())
            return;

        for (int y = lip ? passageFeatureStruct.getHighY() : scratch.floorY; y <= passageFeatureStruct.getHighY(); y++)
            ChunkWriteUtility.writeStillLiquid(subChunks, scratch.localX, y, scratch.localZ, liquidBlockID);
    }

    private byte resolveFlow(PassageStampAsyncContainer scratch, FrameTransformStruct frameTransformStruct) {

        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        double aheadX = scratch.x + roadQueryStruct.getHeadingX();
        double aheadZ = scratch.z + roadQueryStruct.getHeadingZ();

        return LiquidFlowUtility.toCode(
                (float) (frameTransformStruct.unmapX(aheadX, aheadZ)
                        - frameTransformStruct.unmapX(scratch.x, scratch.z)),
                (float) (frameTransformStruct.unmapZ(aheadX, aheadZ)
                        - frameTransformStruct.unmapZ(scratch.x, scratch.z)));
    }

    private void cutFeeder(
            PassageStampAsyncContainer scratch,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            boolean reached) {

        RoadPathStruct feederRoadPathStruct = passagePathStruct.getFeeder();
        double half = WorldSetting.PASSAGE_CHANNEL_HALF_WIDTH_BLOCKS;
        double reach = half + WorldSetting.PASSAGE_SOURCE_MAX_CUT_BLOCKS;

        if (!RoadPathUtility.reaches(feederRoadPathStruct, scratch.x, scratch.z, reach)
                || reached && scratch.beyond <= WorldSetting.PASSAGE_FALL_WALL_BLOCKS)
            return;

        double distance = RoadPathUtility.locate(
                feederRoadPathStruct, scratch.x, scratch.z, scratch.feederRoadQueryStruct);
        int levelY = (int) Math.floor(scratch.feederRoadQueryStruct.getSurfaceY());
        int groundY = worldGenerationManager.getColumnGroundHeight(chunkCoordinate, scratch.localX, scratch.localZ);
        int groundTopY = worldGenerationManager.getColumnSurfaceTopY(
                chunkCoordinate, scratch.localX, scratch.localZ);

        if (distance > reach || groundY < levelY)
            return;

        passageColumnBranch.readLand(scratch, chunkCoordinate);

        int bankY = levelY + (int) Math.max(0.0, distance - half);

        if (distance > half) {

            if (bankY < groundTopY) {
                ChunkWriteUtility.clearColumn(subChunks, scratch.localX, bankY + 1, groundTopY, scratch.localZ);
                ChunkWriteUtility.writeSolid(subChunks, scratch.localX, bankY, scratch.localZ,
                        distance < half + WorldSetting.PASSAGE_CHANNEL_BANK_BLOCKS
                                ? scratch.bankBlockID : scratch.cliffBlockID);
            }

            return;
        }

        ChunkWriteUtility.clearColumn(subChunks, scratch.localX, levelY + 1, groundTopY, scratch.localZ);

        for (int y = levelY - WorldSetting.PASSAGE_CHANNEL_DEPTH_BLOCKS; y <= levelY; y++)
            if (y == levelY - WorldSetting.PASSAGE_CHANNEL_DEPTH_BLOCKS)
                ChunkWriteUtility.writeSolid(subChunks, scratch.localX, y, scratch.localZ, scratch.bedBlockID);
            else
                ChunkWriteUtility.writeStillLiquid(subChunks, scratch.localX, y, scratch.localZ,
                        passagePathStruct.getPassage().getStream().getLiquidBlockID());
    }

    // Roofed \\

    private void cutRoofed(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct) {

        PassageRoofStruct passageRoofStruct = passagePathStruct.getPassage().getRoof();
        ArchitectureHandle architectureHandle = passagePathStruct.getCenterline().getArchitectureHandle();
        float share = resolveRoofShare(scratch, passagePathStruct);
        int rise = resolveRoofRise(share, passagePathStruct);
        int ceilingY = resolveCeilingY(scratch, passagePathStruct, share);

        if (isLined(passagePathStruct))
            lineRoofed(scratch, subChunks, ConstructPlacementUtility.resolveBlockID(architectureHandle,
                    passageRoofStruct.getLiningSlotID(), passageRoofStruct.getLiningBlockID()), ceilingY);

        if (share >= 1f)
            return;

        for (int y = scratch.floorY + rise + 1; y <= Math.min(ceilingY, scratch.groundTopY); y++)
            ChunkWriteUtility.clearBlock(subChunks, scratch.localX, y, scratch.localZ);
    }

    private float resolveRoofShare(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct) {

        double ragged = isLined(passagePathStruct) ? 0.0 : scratch.halfWidth * WorldSetting.PASSAGE_ROOF_ROUGH_SHARE
                * passageColumnBranch.readNoise(scratch, passagePathStruct.getSeed(),
                        WorldSetting.PASSAGE_WALL_FINE_WAVELENGTH_BLOCKS);

        return (float) ((scratch.distance + ragged) / scratch.halfWidth);
    }

    private int resolveRoofRise(float share, PassagePathStruct passagePathStruct) {
        return isLined(passagePathStruct)
                ? 0 : Math.round(share * share * share * WorldSetting.PASSAGE_ROOF_FLOOR_RISE_BLOCKS);
    }

    private int resolveCeilingY(PassageStampAsyncContainer scratch, PassagePathStruct passagePathStruct, float share) {
        return scratch.floorY + Math.round(scratch.roadQueryStruct.sample(passagePathStruct.getTopY())
                * PassageProfileUtility.resolveDomeShare(
                        share * (isLined(passagePathStruct) ? EngineSetting.HALF : 1f)));
    }

    private boolean isLined(PassagePathStruct passagePathStruct) {
        return passagePathStruct.getPassage().getRoof().getLiningBlockID() != EngineSetting.REGISTRY_RESERVED_ID;
    }

    private void lineRoofed(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            short liningBlockID,
            int ceilingY) {

        if (scratch.beyond >= 1.0)
            return;

        for (int y = scratch.floorY; y <= Math.min(ceilingY + 1, scratch.groundY - 1); y++)
            if (scratch.beyond >= 0.0 || y == scratch.floorY || y == ceilingY + 1)
                if (scratch.along > scratch.halfWidth
                        || ChunkWriteUtility.isFilled(subChunks, scratch.localX, y, scratch.localZ))
                    ChunkWriteUtility.writeSolid(subChunks, scratch.localX, y, scratch.localZ, liningBlockID);
    }
}

package application.bootstrap.worldpipeline.passagemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.passage.PassageFeatureKind;
import application.bootstrap.worldpipeline.passage.PassageFeatureStruct;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.passage.PassageTimberStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ChunkWriteUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.PassageProfileUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class PassageBuildBranch extends BranchPackage {

    /*
     * Async — builds the timber along one passage in one chunk, once every passage of its layout is cut. A bridge's
     * deck runs from ledge to ledge, sagging to its middle, and a boardwalk's climbs the wall it hangs from at an
     * even grade; both step by halves, take only open columns, so they end wherever they meet the rock, and carry a
     * low rail with posts every few blocks, a boardwalk's standing on the rock below.
     */

    // Internal
    private PassageColumnBranch passageColumnBranch;
    private PassageStampAsyncContainer stampContainer;

    // Internal \\

    @Override
    protected void create() {
        this.stampContainer = create(PassageStampAsyncContainer.class);
    }

    @Override
    protected void get() {
        this.passageColumnBranch = get(PassageColumnBranch.class);
    }

    // Build \\

    void build(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            FrameTransformStruct frameTransformStruct) {

        if (passagePathStruct.getPassage().getTimber() == null
                || !passageColumnBranch.reachesChunk(chunkCoordinate, passagePathStruct, frameTransformStruct))
            return;

        PassageStampAsyncContainer scratch = stampContainer.getInstance();
        PassageFeatureStruct[] features = passagePathStruct.getFeatures();

        for (int localZ = 0; localZ < EngineSetting.CHUNK_SIZE; localZ++)
            for (int localX = 0; localX < EngineSetting.CHUNK_SIZE; localX++) {

                passageColumnBranch.place(scratch, chunkCoordinate, frameTransformStruct, localX, localZ);

                if (!passageColumnBranch.resolve(scratch, chunkCoordinate, passagePathStruct))
                    continue;

                for (int i = 0; i < features.length; i++) {

                    if (!features[i].reaches(scratch.along, 0f) || features[i].getSide() == -scratch.side)
                        continue;

                    if (features[i].getKind() == PassageFeatureKind.BRIDGE)
                        buildBridge(scratch, subChunks, passagePathStruct, features[i]);

                    if (features[i].getKind() == PassageFeatureKind.BOARDWALK)
                        buildBoardwalk(scratch, subChunks, passagePathStruct, features[i]);
                }
            }
    }

    // Bridge \\

    private void buildBridge(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            PassageFeatureStruct passageFeatureStruct) {

        int ledgeY = passagePathStruct.getLedgeY();
        double halfSpan = scratch.halfWidth + passageColumnBranch.resolveRun(scratch, passagePathStruct, ledgeY);
        float deckTop = PassageProfileUtility.resolveDeckTop(passagePathStruct, scratch.offset, halfSpan);

        if (ChunkWriteUtility.isFilled(subChunks, scratch.localX, ledgeY, scratch.localZ))
            return;

        boolean rail = passageFeatureStruct.getHalfLengthBlocks()
                - Math.abs(scratch.along - passageFeatureStruct.getMiddleBlocks()) < 1f;

        layDeck(scratch, subChunks, passagePathStruct, deckTop, rail, isPost(scratch.offset));
    }

    // Boardwalk \\

    private void buildBoardwalk(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            PassageFeatureStruct passageFeatureStruct) {

        float share = (scratch.along - passageFeatureStruct.getStartBlocks())
                / (passageFeatureStruct.getEndBlocks() - passageFeatureStruct.getStartBlocks());
        float deckTop = passageFeatureStruct.getLowY() + 1f
                + (passageFeatureStruct.getHighY() - passageFeatureStruct.getLowY()) * share;
        int deckY = (int) Math.floor(deckTop) - 1;
        double fromWall = passageColumnBranch.resolveRun(scratch, passagePathStruct, deckY) - scratch.beyondRough;

        if (fromWall < 0.0 || fromWall > passageFeatureStruct.getDepthBlocks() || deckY <= scratch.floorY
                || ChunkWriteUtility.isFilled(subChunks, scratch.localX, deckY, scratch.localZ))
            return;

        boolean rail = fromWall > passageFeatureStruct.getDepthBlocks() - 1f;
        boolean post = rail && isPost(scratch.along);

        layDeck(scratch, subChunks, passagePathStruct, deckTop, rail, post);

        if (!post)
            return;

        PassageTimberStruct passageTimberStruct = passagePathStruct.getPassage().getTimber();
        short postBlockID = resolveBlockID(passagePathStruct, passageTimberStruct.getPostSlotID(),
                passageTimberStruct.getPostBlockID());

        for (int y = deckY - 1; y > scratch.floorY - WorldSetting.PASSAGE_FLOOR_SKIN_BLOCKS
                && !ChunkWriteUtility.isFilled(subChunks, scratch.localX, y, scratch.localZ); y--)
            ChunkWriteUtility.writeSolid(subChunks, scratch.localX, y, scratch.localZ, postBlockID);
    }

    // Deck \\

    private void layDeck(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            PassagePathStruct passagePathStruct,
            float deckTop,
            boolean rail,
            boolean post) {

        PassageTimberStruct passageTimberStruct = passagePathStruct.getPassage().getTimber();
        short deckBlockID = resolveBlockID(passagePathStruct, passageTimberStruct.getDeckSlotID(),
                passageTimberStruct.getDeckBlockID());
        short railBlockID = resolveBlockID(passagePathStruct, passageTimberStruct.getRailSlotID(),
                passageTimberStruct.getRailBlockID());
        int deckY = (int) Math.floor(deckTop) - 1;
        boolean halfStep = deckTop - Math.floor(deckTop) >= WorldSetting.ROAD_HALF_STEP_FRACTION;

        ChunkWriteUtility.writeSolid(subChunks, scratch.localX, deckY, scratch.localZ, deckBlockID);
        ChunkWriteUtility.clearColumn(subChunks, scratch.localX, deckY + 1,
                Math.min(scratch.groundTopY, deckY + WorldSetting.PASSAGE_DECK_HEADROOM_BLOCKS), scratch.localZ);

        if (!rail) {

            if (halfStep)
                layHalf(scratch, subChunks, deckY + 1, deckBlockID);

            return;
        }

        if (!post) {

            if (halfStep)
                ChunkWriteUtility.writeSolid(subChunks, scratch.localX, deckY + 1, scratch.localZ, railBlockID);
            else
                layHalf(scratch, subChunks, deckY + 1, railBlockID);

            return;
        }

        short postBlockID = resolveBlockID(passagePathStruct, passageTimberStruct.getPostSlotID(),
                passageTimberStruct.getPostBlockID());

        for (int y = deckY + 1; y <= deckY + WorldSetting.PASSAGE_POST_HEIGHT_BLOCKS; y++)
            ChunkWriteUtility.writeSolid(subChunks, scratch.localX, y, scratch.localZ, postBlockID);
    }

    private void layHalf(
            PassageStampAsyncContainer scratch,
            SubChunkInstance[] subChunks,
            int y,
            short blockID) {
        ChunkWriteUtility.writeBlock(subChunks, scratch.localX, y, scratch.localZ, blockID,
                WorldSetting.DEFAULT_BLOCK_ORIENTATION, SubBlockUtility.layerMask(0), false);
    }

    private boolean isPost(double position) {
        return Math.floorMod((int) Math.floor(position), (int) WorldSetting.PASSAGE_POST_SPACING_BLOCKS) == 0;
    }

    private short resolveBlockID(PassagePathStruct passagePathStruct, short blockSlotID, short authoredBlockID) {

        ArchitectureHandle architectureHandle = passagePathStruct.getCenterline().getArchitectureHandle();

        return ConstructPlacementUtility.resolveBlockID(architectureHandle, blockSlotID, authoredBlockID);
    }
}

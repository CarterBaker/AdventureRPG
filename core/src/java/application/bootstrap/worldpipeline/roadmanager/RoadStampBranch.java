package application.bootstrap.worldpipeline.roadmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructRoadStruct;
import application.bootstrap.worldpipeline.road.RoadBridgeStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.road.RoadTunnelStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ChunkWriteUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.WeightedTableUtility;

class RoadStampBranch extends BranchPackage {

    /*
     * Async — lays one planned road into one chunk, column by column, by how
     * far each column stands from the centreline, so every bend and junction
     * comes out round. On the ground the surface is laid at the road's
     * height, a half step above it where a smoothed slope climbs, the land is
     * filled up under it and cut away over it, and a shoulder edges it into
     * the land beside. A bridge lays its deck with a rail along each edge and
     * stands pillars down to the ground every so many blocks along it; an
     * arched bridge builds its pillars as piers the full width of its deck
     * and springs a round masonry arch between each pair, its spandrels
     * filled up to the deck. A
     * tunnel bores an arched passage, lowest at its walls, and lines its
     * floor, walls and ceiling. Surface blocks are drawn per column from the
     * road's weighted mix, salted by the world and the road, and every block
     * laid in a slot is the architecture building the road's where it fills
     * the slot.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private RoadStampAsyncContainer stampContainer;

    // Settings
    private int chunkSize;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.stampContainer = create(RoadStampAsyncContainer.class);

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
    }

    @Override
    protected void get() {
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Stamp \\

    void stamp(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            RoadPathStruct roadPathStruct,
            FrameTransformStruct frameTransformStruct) {

        ConstructRoadStruct constructRoadStruct = roadPathStruct.getRoad();
        RoadStampAsyncContainer scratch = stampContainer.getInstance();
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        long chunkOriginX = (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        long chunkOriginZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;
        double cornerAX = frameTransformStruct.mapX(chunkOriginX, chunkOriginZ);
        double cornerAZ = frameTransformStruct.mapZ(chunkOriginX, chunkOriginZ);
        double cornerBX = frameTransformStruct.mapX(chunkOriginX + chunkSize, chunkOriginZ + chunkSize);
        double cornerBZ = frameTransformStruct.mapZ(chunkOriginX + chunkSize, chunkOriginZ + chunkSize);

        if (Math.max(cornerAX, cornerBX) < roadPathStruct.getMinX()
                || Math.min(cornerAX, cornerBX) > roadPathStruct.getMaxX()
                || Math.max(cornerAZ, cornerBZ) < roadPathStruct.getMinZ()
                || Math.min(cornerAZ, cornerBZ) > roadPathStruct.getMaxZ())
            return;

        boolean globe = worldHandle.isGlobe();

        double halfWidth = constructRoadStruct.getHalfWidthBlocks();
        double reach = halfWidth + Math.max(constructRoadStruct.getShoulderWidthBlocks(), 1f);
        long surfaceSeed = worldHandle.getSeed() ^ WorldSetting.ROAD_SURFACE_SALT
                ^ (roadPathStruct.getConstructHandle().getNameSeed() * WorldSetting.CONSTRUCT_NAME_SEED_MULTIPLIER);

        for (int localZ = 0; localZ < chunkSize; localZ++) {
            for (int localX = 0; localX < chunkSize; localX++) {

                double columnX = chunkOriginX + localX + WorldSetting.BLOCK_CENTER_OFFSET;
                double columnZ = chunkOriginZ + localZ + WorldSetting.BLOCK_CENTER_OFFSET;
                double x = frameTransformStruct.mapX(columnX, columnZ);
                double z = frameTransformStruct.mapZ(columnX, columnZ);

                if (!RoadPathUtility.reaches(roadPathStruct, x, z, 0.0))
                    continue;

                double distance = RoadPathUtility.locate(roadPathStruct, x, z, roadQueryStruct);

                if (distance > reach)
                    continue;

                int groundHeight = worldGenerationManager.getColumnGroundHeight(chunkCoordinate, localX, localZ);
                int surface = WeightedTableUtility.pick(
                        constructRoadStruct.getSurfaceCumulativeWeights(),
                        BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                                surfaceSeed,
                                globe ? (int) Math.floor(x) : (int) (chunkOriginX + localX),
                                globe ? (int) Math.floor(z) : (int) (chunkOriginZ + localZ))));
                short surfaceBlockID = resolveBlockID(
                        roadPathStruct, constructRoadStruct.getSurfaceSlotIDs()[surface],
                        constructRoadStruct.getSurfaceBlockIDs()[surface]);

                switch (roadQueryStruct.getSpan()) {
                    case GROUND -> layGround(
                            subChunks, roadPathStruct, roadQueryStruct, distance, halfWidth, localX, localZ,
                            groundHeight,
                            worldGenerationManager.getColumnSurfaceTopY(chunkCoordinate, localX, localZ),
                            surfaceBlockID);
                    case BRIDGE -> layBridge(
                            subChunks, roadPathStruct, roadQueryStruct, distance, halfWidth, localX, localZ,
                            groundHeight);
                    case TUNNEL -> layTunnel(
                            subChunks, roadPathStruct, roadQueryStruct, distance, halfWidth, localX, localZ,
                            surfaceBlockID);
                }
            }
        }
    }

    // Ground \\

    private void layGround(
            SubChunkInstance[] subChunks,
            RoadPathStruct roadPathStruct,
            RoadQueryStruct roadQueryStruct,
            double distance,
            double halfWidth,
            int localX,
            int localZ,
            int groundHeight,
            int groundTopY,
            short surfaceBlockID) {

        ConstructRoadStruct constructRoadStruct = roadPathStruct.getRoad();
        float surfaceY = roadQueryStruct.getSurfaceY();
        int surfaceTop = (int) Math.floor(surfaceY);

        if (distance > halfWidth) {
            layShoulder(subChunks, roadPathStruct, distance, halfWidth, localX, localZ, groundHeight, groundTopY,
                    surfaceTop);
            return;
        }

        boolean halfStep = constructRoadStruct.hasSmoothSlopes()
                && surfaceY - surfaceTop >= WorldSetting.ROAD_HALF_STEP_FRACTION;
        int clearFrom = surfaceTop + (halfStep ? WorldSetting.ROAD_HALF_STEP_CLEAR_OFFSET_BLOCKS : 1);

        short baseBlockID = resolveBlockID(roadPathStruct, constructRoadStruct.getBaseSlotID(),
                constructRoadStruct.getBaseBlockID());

        for (int worldY = groundHeight + 1; worldY < surfaceTop; worldY++)
            ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ, baseBlockID);

        ChunkWriteUtility.writeSolid(subChunks, localX, surfaceTop, localZ, surfaceBlockID);

        if (halfStep)
            ChunkWriteUtility.writeBlock(
                    subChunks, localX, surfaceTop + 1, localZ, surfaceBlockID,
                    WorldSetting.DEFAULT_BLOCK_ORIENTATION, SubBlockUtility.layerMask(0), false);

        ChunkWriteUtility.clearColumn(
                subChunks, localX, clearFrom,
                Math.max(groundTopY, surfaceTop + constructRoadStruct.getClearanceBlocks() - 1),
                localZ);
    }

    private void layShoulder(
            SubChunkInstance[] subChunks,
            RoadPathStruct roadPathStruct,
            double distance,
            double halfWidth,
            int localX,
            int localZ,
            int groundHeight,
            int groundTopY,
            int surfaceTop) {

        ConstructRoadStruct constructRoadStruct = roadPathStruct.getRoad();

        if (distance > halfWidth + constructRoadStruct.getShoulderWidthBlocks())
            return;

        if (Math.abs(groundHeight - surfaceTop) > WorldSetting.ROAD_SHOULDER_MAX_STEP_BLOCKS)
            return;

        ChunkWriteUtility.writeSolid(
                subChunks, localX, surfaceTop, localZ,
                resolveBlockID(roadPathStruct, constructRoadStruct.getShoulderSlotID(),
                constructRoadStruct.getShoulderBlockID()));
        ChunkWriteUtility.clearColumn(subChunks, localX, surfaceTop + 1, groundTopY, localZ);
    }

    // Bridge \\

    private void layBridge(
            SubChunkInstance[] subChunks,
            RoadPathStruct roadPathStruct,
            RoadQueryStruct roadQueryStruct,
            double distance,
            double halfWidth,
            int localX,
            int localZ,
            int groundHeight) {

        if (distance > halfWidth)
            return;

        ConstructRoadStruct constructRoadStruct = roadPathStruct.getRoad();
        RoadBridgeStruct roadBridgeStruct = constructRoadStruct.getBridge();
        int deckY = (int) Math.floor(roadQueryStruct.getSurfaceY());

        ChunkWriteUtility.writeSolid(
                subChunks, localX, deckY, localZ,
                resolveBlockID(roadPathStruct, roadBridgeStruct.getDeckSlotID(), roadBridgeStruct.getDeckBlockID()));
        ChunkWriteUtility.clearColumn(
                subChunks, localX, deckY + 1, deckY + constructRoadStruct.getClearanceBlocks() - 1, localZ);

        if (distance > halfWidth - WorldSetting.ROAD_RAIL_WIDTH_BLOCKS)
            ChunkWriteUtility.writeSolid(
                    subChunks, localX, deckY + 1, localZ,
                    resolveBlockID(roadPathStruct, roadBridgeStruct.getRailSlotID(),
                    roadBridgeStruct.getRailBlockID()));

        float local = roadQueryStruct.getAlong() % roadBridgeStruct.getPillarSpacingBlocks();
        boolean pillarRow = local < WorldSetting.ROAD_PILLAR_DEPTH_BLOCKS;
        short pillarBlockID = resolveBlockID(roadPathStruct, roadBridgeStruct.getPillarSlotID(),
                roadBridgeStruct.getPillarBlockID());

        if (roadBridgeStruct.isArch()) {
            layArch(subChunks, roadBridgeStruct, local, pillarRow, deckY, localX, localZ, groundHeight,
                    pillarBlockID);
            return;
        }

        if (!pillarRow || distance > halfWidth - WorldSetting.ROAD_RAIL_WIDTH_BLOCKS)
            return;

        for (int worldY = deckY - 1; worldY > groundHeight; worldY--)
            ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ, pillarBlockID);
    }

    private void layArch(
            SubChunkInstance[] subChunks,
            RoadBridgeStruct roadBridgeStruct,
            float local,
            boolean pillarRow,
            int deckY,
            int localX,
            int localZ,
            int groundHeight,
            short pillarBlockID) {

        int bottomY = groundHeight + 1;

        if (!pillarRow) {

            float span = roadBridgeStruct.getPillarSpacingBlocks() - WorldSetting.ROAD_PILLAR_DEPTH_BLOCKS;
            float centred = (local - WorldSetting.ROAD_PILLAR_DEPTH_BLOCKS) / span
                    * EngineSetting.HALVES_PER_WHOLE_FLOAT - 1f;
            float rise = Math.max(0f, Math.min(span * EngineSetting.HALF,
                    deckY - groundHeight - WorldSetting.ROAD_ARCH_RING_BLOCKS - 1));
            float spring = deckY - WorldSetting.ROAD_ARCH_RING_BLOCKS - rise;

            bottomY = Math.max(bottomY,
                    (int) Math.ceil(spring + rise * Math.sqrt(Math.max(0f, 1f - centred * centred))));
        }

        for (int worldY = deckY - 1; worldY >= bottomY; worldY--)
            ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ, pillarBlockID);
    }

    // Tunnel \\

    private void layTunnel(
            SubChunkInstance[] subChunks,
            RoadPathStruct roadPathStruct,
            RoadQueryStruct roadQueryStruct,
            double distance,
            double halfWidth,
            int localX,
            int localZ,
            short surfaceBlockID) {

        RoadTunnelStruct roadTunnelStruct = roadPathStruct.getRoad().getTunnel();
        int floorY = (int) Math.floor(roadQueryStruct.getSurfaceY());
        short liningBlockID = resolveBlockID(roadPathStruct, roadTunnelStruct.getLiningSlotID(),
                roadTunnelStruct.getLiningBlockID());

        if (distance > halfWidth) {

            for (int worldY = floorY; worldY <= floorY + roadTunnelStruct.getHeightBlocks(); worldY++)
                ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ, liningBlockID);

            return;
        }

        double edge = distance / Math.max(halfWidth, EngineSetting.DIVISION_EPSILON);
        int ceilingY = floorY + roadTunnelStruct.getHeightBlocks()
                - (int) Math.round(edge * edge * WorldSetting.ROAD_TUNNEL_ARCH_DROP_BLOCKS);

        ChunkWriteUtility.writeSolid(subChunks, localX, floorY, localZ, surfaceBlockID);
        ChunkWriteUtility.clearColumn(subChunks, localX, floorY + 1, ceilingY - 1, localZ);
        ChunkWriteUtility.writeSolid(subChunks, localX, ceilingY, localZ, liningBlockID);
    }

    // Blocks \\

    private short resolveBlockID(RoadPathStruct roadPathStruct, short blockSlotID, short authoredBlockID) {
        return ConstructPlacementUtility.resolveBlockID(roadPathStruct.getArchitectureHandle(), blockSlotID,
                authoredBlockID);
    }
}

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
import application.bootstrap.worldpipeline.util.FrameTransformStruct;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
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
     * stands pillars down to the ground every so many blocks along it. A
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

    // Base \\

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

    // The road's share of a chunk, every column of the chunk carried into the frame the road was drawn in
    void stamp(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            RoadPathStruct path,
            FrameTransformStruct chunkToPath) {

        ConstructRoadStruct road = path.getRoad();
        RoadStampAsyncContainer scratch = stampContainer.getInstance();
        RoadQueryStruct query = scratch.query;

        long chunkOriginX = (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        long chunkOriginZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;
        double cornerAX = chunkToPath.mapX(chunkOriginX, chunkOriginZ);
        double cornerAZ = chunkToPath.mapZ(chunkOriginX, chunkOriginZ);
        double cornerBX = chunkToPath.mapX(chunkOriginX + chunkSize, chunkOriginZ + chunkSize);
        double cornerBZ = chunkToPath.mapZ(chunkOriginX + chunkSize, chunkOriginZ + chunkSize);

        if (Math.max(cornerAX, cornerBX) < path.getMinX() || Math.min(cornerAX, cornerBX) > path.getMaxX()
                || Math.max(cornerAZ, cornerBZ) < path.getMinZ() || Math.min(cornerAZ, cornerBZ) > path.getMaxZ())
            return;

        boolean globe = worldHandle.isGlobe();

        double halfWidth = road.getHalfWidthBlocks();
        double reach = halfWidth + Math.max(road.getShoulderWidthBlocks(), 1f);
        long surfaceSeed = worldHandle.getSeed() ^ WorldSetting.ROAD_SURFACE_SALT
                ^ (path.getConstructHandle().getNameSeed() * WorldSetting.CONSTRUCT_NAME_SEED_MULTIPLIER);

        for (int localZ = 0; localZ < chunkSize; localZ++) {
            for (int localX = 0; localX < chunkSize; localX++) {

                double columnX = chunkOriginX + localX + WorldSetting.BLOCK_CENTER_OFFSET;
                double columnZ = chunkOriginZ + localZ + WorldSetting.BLOCK_CENTER_OFFSET;
                double x = chunkToPath.mapX(columnX, columnZ);
                double z = chunkToPath.mapZ(columnX, columnZ);

                if (!RoadPathUtility.reaches(path, x, z, 0.0))
                    continue;

                double distance = RoadPathUtility.locate(path, x, z, query);

                if (distance > reach)
                    continue;

                int groundHeight = worldGenerationManager.getColumnGroundHeight(chunkCoordinate, localX, localZ);
                int surface = WeightedTableUtility.pick(
                        road.getSurfaceCumulativeWeights(),
                        BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                                surfaceSeed,
                                globe ? (int) Math.floor(x) : (int) (chunkOriginX + localX),
                                globe ? (int) Math.floor(z) : (int) (chunkOriginZ + localZ))));
                short surfaceBlockID = resolveBlockID(
                        path, road.getSurfaceSlotIDs()[surface], road.getSurfaceBlockIDs()[surface]);

                switch (query.getSpan()) {
                    case GROUND -> layGround(
                            subChunks, path, query, distance, halfWidth, localX, localZ, groundHeight,
                            surfaceBlockID);
                    case BRIDGE -> layBridge(
                            subChunks, path, query, distance, halfWidth, localX, localZ, groundHeight);
                    case TUNNEL -> layTunnel(
                            subChunks, path, query, distance, halfWidth, localX, localZ, surfaceBlockID);
                }
            }
        }
    }

    // Ground \\

    private void layGround(
            SubChunkInstance[] subChunks,
            RoadPathStruct path,
            RoadQueryStruct query,
            double distance,
            double halfWidth,
            int localX,
            int localZ,
            int groundHeight,
            short surfaceBlockID) {

        ConstructRoadStruct road = path.getRoad();
        float surfaceY = query.getSurfaceY();
        int surfaceTop = (int) Math.floor(surfaceY);

        if (distance > halfWidth) {
            layShoulder(subChunks, path, distance, halfWidth, localX, localZ, groundHeight, surfaceTop);
            return;
        }

        boolean halfStep = road.hasSmoothSlopes()
                && surfaceY - surfaceTop >= WorldSetting.ROAD_HALF_STEP_FRACTION;
        int clearFrom = surfaceTop + (halfStep ? 2 : 1);

        short baseBlockID = resolveBlockID(path, road.getBaseSlotID(), road.getBaseBlockID());

        for (int worldY = groundHeight + 1; worldY < surfaceTop; worldY++)
            ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ, baseBlockID);

        ChunkWriteUtility.writeSolid(subChunks, localX, surfaceTop, localZ, surfaceBlockID);

        if (halfStep)
            ChunkWriteUtility.writeBlock(
                    subChunks, localX, surfaceTop + 1, localZ, surfaceBlockID,
                    WorldSetting.DEFAULT_BLOCK_ORIENTATION, SubBlockUtility.layerMask(0), false);

        ChunkWriteUtility.clearColumn(
                subChunks, localX, clearFrom, Math.max(groundHeight, surfaceTop + road.getClearanceBlocks() - 1),
                localZ);
    }

    // The shoulder edges the road into the land, laid only where the land meets it within a step
    private void layShoulder(
            SubChunkInstance[] subChunks,
            RoadPathStruct path,
            double distance,
            double halfWidth,
            int localX,
            int localZ,
            int groundHeight,
            int surfaceTop) {

        ConstructRoadStruct road = path.getRoad();

        if (distance > halfWidth + road.getShoulderWidthBlocks())
            return;

        if (Math.abs(groundHeight - surfaceTop) > WorldSetting.ROAD_SHOULDER_MAX_STEP_BLOCKS)
            return;

        ChunkWriteUtility.writeSolid(
                subChunks, localX, surfaceTop, localZ,
                resolveBlockID(path, road.getShoulderSlotID(), road.getShoulderBlockID()));
        ChunkWriteUtility.clearColumn(subChunks, localX, surfaceTop + 1, groundHeight, localZ);
    }

    // Bridge \\

    private void layBridge(
            SubChunkInstance[] subChunks,
            RoadPathStruct path,
            RoadQueryStruct query,
            double distance,
            double halfWidth,
            int localX,
            int localZ,
            int groundHeight) {

        if (distance > halfWidth)
            return;

        ConstructRoadStruct road = path.getRoad();
        RoadBridgeStruct bridge = road.getBridge();
        int deckY = (int) Math.floor(query.getSurfaceY());

        ChunkWriteUtility.writeSolid(
                subChunks, localX, deckY, localZ,
                resolveBlockID(path, bridge.getDeckSlotID(), bridge.getDeckBlockID()));
        ChunkWriteUtility.clearColumn(
                subChunks, localX, deckY + 1, deckY + road.getClearanceBlocks() - 1, localZ);

        if (distance > halfWidth - WorldSetting.ROAD_RAIL_WIDTH_BLOCKS)
            ChunkWriteUtility.writeSolid(
                    subChunks, localX, deckY + 1, localZ,
                    resolveBlockID(path, bridge.getRailSlotID(), bridge.getRailBlockID()));

        boolean pillarRow = query.getAlong() % bridge.getPillarSpacingBlocks() < WorldSetting.ROAD_PILLAR_DEPTH_BLOCKS;

        if (!pillarRow || distance > halfWidth - WorldSetting.ROAD_RAIL_WIDTH_BLOCKS)
            return;

        short pillarBlockID = resolveBlockID(path, bridge.getPillarSlotID(), bridge.getPillarBlockID());

        for (int worldY = deckY - 1; worldY > groundHeight; worldY--)
            ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ, pillarBlockID);
    }

    // Tunnel \\

    private void layTunnel(
            SubChunkInstance[] subChunks,
            RoadPathStruct path,
            RoadQueryStruct query,
            double distance,
            double halfWidth,
            int localX,
            int localZ,
            short surfaceBlockID) {

        RoadTunnelStruct tunnel = path.getRoad().getTunnel();
        int floorY = (int) Math.floor(query.getSurfaceY());
        short liningBlockID = resolveBlockID(path, tunnel.getLiningSlotID(), tunnel.getLiningBlockID());

        if (distance > halfWidth) {

            for (int worldY = floorY; worldY <= floorY + tunnel.getHeightBlocks(); worldY++)
                ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ, liningBlockID);

            return;
        }

        double edge = distance / Math.max(halfWidth, EngineSetting.DIVISION_EPSILON);
        int ceilingY = floorY + tunnel.getHeightBlocks()
                - (int) Math.round(edge * edge * WorldSetting.ROAD_TUNNEL_ARCH_DROP_BLOCKS);

        ChunkWriteUtility.writeSolid(subChunks, localX, floorY, localZ, surfaceBlockID);
        ChunkWriteUtility.clearColumn(subChunks, localX, floorY + 1, ceilingY - 1, localZ);
        ChunkWriteUtility.writeSolid(subChunks, localX, ceilingY, localZ, liningBlockID);
    }

    // Blocks \\

    // The block the road lays at one of its places, in the architecture building it
    private short resolveBlockID(RoadPathStruct path, short blockSlotID, short authoredBlockID) {
        return ConstructPlacementUtility.resolveBlockID(path.getArchitectureHandle(), blockSlotID, authoredBlockID);
    }
}

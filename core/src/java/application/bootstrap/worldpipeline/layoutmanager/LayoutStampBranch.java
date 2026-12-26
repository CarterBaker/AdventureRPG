package application.bootstrap.worldpipeline.layoutmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureWallStruct;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutWallStruct;
import application.bootstrap.worldpipeline.passagemanager.PassageManager;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.roadmanager.RoadManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ChunkWriteUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class LayoutStampBranch extends BranchPackage {

    /*
     * Async — lays a planned layout's share of one chunk: its roads and the
     * passages it cuts first, so its walls and constructs stand over them,
     * then its walls, then every lot whose box reaches the chunk. A wall rises from the ground to
     * its height over its rolling foot, left open at its gates, its top
     * capped and both its faces crenellated every other few blocks along it.
     */

    // Internal
    private RoadManager roadManager;
    private PassageManager passageManager;
    private ConstructManager constructManager;
    private WorldGenerationManager worldGenerationManager;
    private LayoutQueryAsyncContainer queryContainer;

    // Settings
    private int chunkSize;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.queryContainer = create(LayoutQueryAsyncContainer.class);

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
    }

    @Override
    protected void get() {

        this.roadManager = get(RoadManager.class);
        this.passageManager = get(PassageManager.class);
        this.constructManager = get(ConstructManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Stamp \\

    void stamp(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            LayoutPlanStruct layoutPlanStruct,
            FrameTransformStruct frameTransformStruct) {

        double originX = (double) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        double originZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;
        double cornerAX = frameTransformStruct.mapX(originX, originZ);
        double cornerAZ = frameTransformStruct.mapZ(originX, originZ);
        double cornerBX = frameTransformStruct.mapX(originX + chunkSize, originZ + chunkSize);
        double cornerBZ = frameTransformStruct.mapZ(originX + chunkSize, originZ + chunkSize);
        double chunkMinX = Math.min(cornerAX, cornerBX);
        double chunkMinZ = Math.min(cornerAZ, cornerBZ);
        double chunkMaxX = Math.max(cornerAX, cornerBX);
        double chunkMaxZ = Math.max(cornerAZ, cornerBZ);

        if (!layoutPlanStruct.overlaps(chunkMinX, chunkMinZ, chunkMaxX, chunkMaxZ))
            return;

        RoadPathStruct[] paths = layoutPlanStruct.getPaths();

        for (int i = 0; i < paths.length; i++)
            roadManager.stampPath(worldHandle, chunkCoordinate, subChunks, paths[i], frameTransformStruct);

        passageManager.stampPassages(chunkCoordinate, subChunks, layoutPlanStruct.getPassages(), frameTransformStruct);

        LayoutWallStruct[] walls = layoutPlanStruct.getWalls();

        for (int i = 0; i < walls.length; i++)
            stampWall(chunkCoordinate, subChunks, walls[i], frameTransformStruct);

        LayoutLotStruct[] lots = layoutPlanStruct.getLots();

        for (int i = 0; i < lots.length; i++) {

            LayoutLotStruct layoutLotStruct = lots[i];

            if (layoutLotStruct.getMaxX() < chunkMinX || layoutLotStruct.getMinX() > chunkMaxX
                    || layoutLotStruct.getMaxZ() < chunkMinZ || layoutLotStruct.getMinZ() > chunkMaxZ)
                continue;

            double anchorX = layoutLotStruct.getAnchorX() + WorldSetting.BLOCK_CENTER_OFFSET;
            double anchorZ = layoutLotStruct.getAnchorZ() + WorldSetting.BLOCK_CENTER_OFFSET;

            constructManager.stampConstruct(
                    worldHandle, chunkCoordinate, subChunks, layoutLotStruct.getConstructHandle(),
                    layoutPlanStruct.getArchitectureHandle(),
                    (long) Math.floor(frameTransformStruct.unmapX(anchorX, anchorZ)),
                    (long) Math.floor(frameTransformStruct.unmapZ(anchorX, anchorZ)),
                    layoutLotStruct.getAnchorY(), layoutLotStruct.getQuarterTurns() + frameTransformStruct.getTurns(),
                    layoutLotStruct.getAnchorX(), layoutLotStruct.getAnchorZ());
        }
    }

    // Wall \\

    private void stampWall(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            LayoutWallStruct layoutWallStruct,
            FrameTransformStruct frameTransformStruct) {

        RoadPathStruct roadPathStruct = layoutWallStruct.getCenterline();
        ArchitectureWallStruct architectureWallStruct = layoutWallStruct.getWall();
        LayoutQueryAsyncContainer scratch = queryContainer.getInstance();
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        double halfThickness = architectureWallStruct.getHalfThicknessBlocks();
        double originX = (double) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        double originZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;

        for (int localZ = 0; localZ < chunkSize; localZ++) {
            for (int localX = 0; localX < chunkSize; localX++) {

                double columnX = originX + localX + WorldSetting.BLOCK_CENTER_OFFSET;
                double columnZ = originZ + localZ + WorldSetting.BLOCK_CENTER_OFFSET;
                double x = frameTransformStruct.mapX(columnX, columnZ);
                double z = frameTransformStruct.mapZ(columnX, columnZ);

                if (!RoadPathUtility.reaches(roadPathStruct, x, z, halfThickness))
                    continue;

                double distance = RoadPathUtility.locate(roadPathStruct, x, z, roadQueryStruct);

                if (distance > halfThickness || layoutWallStruct.isGate(roadQueryStruct.getAlong()))
                    continue;

                int groundHeight = worldGenerationManager.getColumnGroundHeight(chunkCoordinate, localX, localZ);
                int topY = Math.max((int) Math.floor(roadQueryStruct.getSurfaceY()), groundHeight)
                        + architectureWallStruct.getHeightBlocks();

                for (int worldY = groundHeight + 1; worldY < topY; worldY++)
                    ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ,
                            architectureWallStruct.getWallBlockID());

                ChunkWriteUtility.writeSolid(subChunks, localX, topY, localZ, architectureWallStruct.getCapBlockID());

                boolean face = distance > halfThickness - WorldSetting.LAYOUT_WALL_CRENEL_DEPTH_BLOCKS;
                boolean merlon =
                        ((int) Math.floor(roadQueryStruct.getAlong() / WorldSetting.LAYOUT_WALL_CRENEL_SPACING_BLOCKS)
                        & 1) == 0;

                if (face && merlon)
                    ChunkWriteUtility.writeSolid(subChunks, localX, topY + 1, localZ,
                            architectureWallStruct.getCapBlockID());
            }
        }
    }
}

package application.bootstrap.worldpipeline.roadmanager;

import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

public class RoadManager extends ManagerPackage {

    /*
     * The one way a road construct is planned against the land or laid into
     * a chunk; ConstructManager owns the road constructs themselves. Planning
     * samples the terrain along a centreline and settles the road's heights
     * and its bridges and tunnels once, so
     * every chunk it crosses lays the same road; laying writes only the
     * chunk's own columns, each block laid in a slot taking the block of the
     * architecture building the road.
     */

    // Internal
    private RoadPlanBranch roadPlanBranch;
    private RoadStampBranch roadStampBranch;

    // Base \\

    @Override
    protected void create() {
        this.roadPlanBranch = create(RoadPlanBranch.class);
        this.roadStampBranch = create(RoadStampBranch.class);
    }

    // Plan \\

    // Worker — a road construct's centreline settled against the land: its heights, bridges and tunnels, either end
    // pinned to a height unless given ROAD_HEIGHT_FREE, built in an architecture or as authored when it is null
    public RoadPathStruct planPath(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            DoubleArrayList pointX,
            DoubleArrayList pointZ,
            float startY,
            float endY) {
        return roadPlanBranch.plan(worldHandle, constructHandle, architectureHandle, pointX, pointZ, startY, endY);
    }

    // Stamp \\

    // Worker — the road's share of a chunk
    public void stampPath(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            RoadPathStruct path,
            FrameTransformStruct chunkToPath) {
        roadStampBranch.stamp(worldHandle, chunkCoordinate, subChunks, path, chunkToPath);
    }
}

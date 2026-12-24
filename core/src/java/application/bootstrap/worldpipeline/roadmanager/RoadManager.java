package application.bootstrap.worldpipeline.roadmanager;

import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

public class RoadManager extends ManagerPackage {

    /*
     * The one way a road construct is planned against the land or laid into
     * a chunk; ConstructManager owns the road constructs themselves. Planning
     * samples the terrain along a centreline and settles the road's heights
     * and its bridges and tunnels once, so
     * every chunk it crosses lays the same road, and routing first finds the
     * way a road winds between two points over the land; laying writes only the
     * chunk's own columns, each block laid in a slot taking the block of the
     * architecture building the road.
     */

    // Internal
    private RoadRouteBranch roadRouteBranch;
    private RoadPlanBranch roadPlanBranch;
    private RoadStampBranch roadStampBranch;

    // Internal \\

    @Override
    protected void create() {

        this.roadRouteBranch = create(RoadRouteBranch.class);
        this.roadPlanBranch = create(RoadPlanBranch.class);
        this.roadStampBranch = create(RoadStampBranch.class);
    }

    // Plan \\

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

    public RoadPathStruct routePath(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            double startX,
            double startZ,
            double endX,
            double endZ,
            DoubleArrayList pointX,
            DoubleArrayList pointZ,
            float startY,
            float endY) {

        roadRouteBranch.route(worldHandle, constructHandle.getRoad(), startX, startZ, endX, endZ, pointX, pointZ);

        return roadPlanBranch.plan(worldHandle, constructHandle, architectureHandle, pointX, pointZ, startY, endY);
    }

    // Stamp \\

    public void stampPath(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            RoadPathStruct roadPathStruct,
            FrameTransformStruct frameTransformStruct) {
        roadStampBranch.stamp(worldHandle, chunkCoordinate, subChunks, roadPathStruct, frameTransformStruct);
    }
}

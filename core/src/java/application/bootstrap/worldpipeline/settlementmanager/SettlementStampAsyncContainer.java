package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import engine.root.AsyncContainerPackage;

public class SettlementStampAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for laying every settlement and road reaching one
     * chunk: the chunk homed where its frame lays it, and the transform that
     * carries its columns into each layout's own frame.
     */

    // Chunk
    SurfacePointStruct surfacePointStruct;

    // Layout
    FrameTransformStruct frameTransformStruct;

    // Internal \\

    @Override
    protected void create() {

        this.surfacePointStruct = new SurfacePointStruct();
        this.frameTransformStruct = new FrameTransformStruct();
    }
}

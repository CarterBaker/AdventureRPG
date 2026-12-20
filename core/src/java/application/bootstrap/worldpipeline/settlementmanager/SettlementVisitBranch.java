package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;

class SettlementVisitBranch extends BranchPackage {

    /*
     * Main thread — which settlement or road lot a being stands in. The
     * being's position is carried from the chart its grid streams in to the
     * world's own coordinates through the frame of the chunk it stands in, so
     * a globe answers as a torus does, then the layouts reaching that column
     * are collected and the lot whose construct's box holds it is found.
     * Scratch is kept here, so a being looked up every few frames allocates
     * nothing.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private LayoutManager layoutManager;
    private SettlementCollectBranch settlementCollectBranch;

    // Scratch
    private GlobeFrameStruct globeFrameStruct;
    private SurfacePointStruct surfacePointStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.globeFrameStruct = new GlobeFrameStruct();
        this.surfacePointStruct = new SurfacePointStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.settlementCollectBranch = get(SettlementCollectBranch.class);
    }

    // Visit \\

    void findVisit(EntityInstance entityInstance, LayoutVisitStruct layoutVisitStruct) {

        layoutVisitStruct.clear();

        GridInstance gridInstance = worldStreamManager.getGridForFocal(entityInstance);

        if (gridInstance == null)
            return;

        WorldHandle worldHandle = entityInstance.getWorldHandle();
        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        Vector3 position = worldPositionStruct.getPosition();

        gridInstance.resolveFrame(chunkCoordinate, globeFrameStruct);
        surfacePointStruct.setHome(worldHandle, chunkCoordinate, globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns());
        surfacePointStruct.resolve(
                (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + position.x,
                (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + position.z);

        double worldX = surfacePointStruct.getCanonicalX();
        double worldZ = surfacePointStruct.getCanonicalZ();

        layoutManager.findVisit(
                worldHandle,
                settlementCollectBranch.collectAround(worldHandle, worldX, worldZ, 0.0),
                worldX, position.y, worldZ,
                layoutVisitStruct);
    }
}

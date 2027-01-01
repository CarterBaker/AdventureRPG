package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;

class NpcFrameBranch extends BranchPackage {

    /*
     * Carries points between the ground a world is planned on and the frame of a chunk in the world, for NpcManager's
     * branches. Places, roads and the ways people roam lie on the planned ground, a globe's in the coordinates of its
     * cube faces, while residents live in the chunks of a grid, whose chart runs on flat past a face's edge. toFrame()
     * lays a planned point into a chunk's frame, one of a plan that runs on past a face's edge from the plan's own
     * reference; settleChunk() finds the chunk such a point stands in, locate() the planned point somewhere in a chunk
     * stands on, and measureBlocks() how far apart two planned points are.
     */

    // Internal
    private WorldStreamManager worldStreamManager;

    // Scratch
    private GlobeFrameStruct globeFrameStruct;
    private SurfacePointStruct surfacePointStruct;
    private FrameTransformStruct frameTransformStruct;

    // Measure
    private double unfoldedX;
    private double unfoldedZ;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.globeFrameStruct = new GlobeFrameStruct();
        this.surfacePointStruct = new SurfacePointStruct();
        this.frameTransformStruct = new FrameTransformStruct();
    }

    @Override
    protected void get() {
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // Frame \\

    Vector3 toFrame(
            WorldHandle worldHandle,
            long chunkCoordinate,
            double referenceX,
            double referenceZ,
            double x,
            float y,
            double z,
            Vector3 out) {

        double centerX = (Coordinate2Long.unpackX(chunkCoordinate) + EngineSetting.HALF_DOUBLE)
                * EngineSetting.CHUNK_SIZE;
        double centerZ = (Coordinate2Long.unpackY(chunkCoordinate) + EngineSetting.HALF_DOUBLE)
                * EngineSetting.CHUNK_SIZE;

        setHome(worldHandle, chunkCoordinate);
        frameTransformStruct.setChartToFrame(surfacePointStruct, centerX, centerZ, referenceX, referenceZ);

        return out.set(
                (float) (frameTransformStruct.unmapX(x, z) - centerX) + EngineSetting.CHUNK_SIZE * EngineSetting.HALF,
                y,
                (float) (frameTransformStruct.unmapZ(x, z) - centerZ) + EngineSetting.CHUNK_SIZE * EngineSetting.HALF);
    }

    Vector3 toFrame(WorldHandle worldHandle, long chunkCoordinate, double x, float y, double z, Vector3 out) {
        return toFrame(worldHandle, chunkCoordinate, x, z, x, y, z, out);
    }

    long settleChunk(WorldHandle worldHandle, long chunkCoordinate, Vector3 point) {

        int chunkX = (int) Math.floor(point.x / EngineSetting.CHUNK_SIZE);
        int chunkZ = (int) Math.floor(point.z / EngineSetting.CHUNK_SIZE);

        point.x -= chunkX * EngineSetting.CHUNK_SIZE;
        point.z -= chunkZ * EngineSetting.CHUNK_SIZE;

        return WorldWrapUtility.wrapAroundWorld(worldHandle, Coordinate2Long.pack(
                Coordinate2Long.unpackX(chunkCoordinate) + chunkX, Coordinate2Long.unpackY(chunkCoordinate) + chunkZ));
    }

    // Locate \\

    void locate(EntityInstance entityInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();

        locate(entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x, position.z);
    }

    void locate(WorldHandle worldHandle, long chunkCoordinate, float x, float z) {

        setHome(worldHandle, chunkCoordinate);
        surfacePointStruct.resolveFace(
                (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + x,
                (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + z);
    }

    private void setHome(WorldHandle worldHandle, long chunkCoordinate) {

        GridInstance gridInstance = worldStreamManager.getGridForChunk(chunkCoordinate);

        if (gridInstance != null)
            gridInstance.resolveFrame(chunkCoordinate, globeFrameStruct);
        else
            globeFrameStruct.set(chunkCoordinate, 0);

        surfacePointStruct.setHome(
                worldHandle, chunkCoordinate, globeFrameStruct.getCanonicalCoordinate(), globeFrameStruct.getTurns());
    }

    // Measure \\

    double measureBlocks(WorldHandle worldHandle, double fromX, double fromZ, double toX, double toZ) {
        return measureBlocks(worldHandle, fromX, fromZ, fromX, fromZ, toX, toZ);
    }

    double measureBlocks(
            WorldHandle worldHandle,
            double referenceX,
            double referenceZ,
            double fromX,
            double fromZ,
            double toX,
            double toZ) {

        unfold(worldHandle, referenceX, referenceZ, toX, toZ);

        return Math.hypot(unfoldedX - fromX, unfoldedZ - fromZ);
    }

    void unfold(WorldHandle worldHandle, double referenceX, double referenceZ, double x, double z) {

        frameTransformStruct.measure(worldHandle, x, z, referenceX, referenceZ);

        this.unfoldedX = referenceX + frameTransformStruct.getDeltaX();
        this.unfoldedZ = referenceZ + frameTransformStruct.getDeltaZ();
    }

    // Accessible \\

    double getLocatedX() {
        return surfacePointStruct.getCanonicalX();
    }

    double getLocatedZ() {
        return surfacePointStruct.getCanonicalZ();
    }

    double getUnfoldedX() {
        return unfoldedX;
    }

    double getUnfoldedZ() {
        return unfoldedZ;
    }
}

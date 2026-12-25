package application.bootstrap.universepipeline.spacemanager;

import java.nio.ByteBuffer;
import java.util.concurrent.Future;

import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.universepipeline.util.SpaceFrameUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.memory.BufferUtility;

class SpaceGroundBranch extends BranchPackage {

    /*
     * Paints the ground below a ship that is near a planet but above its sky,
     * where the planet's small overview would be too coarse to look down on. A
     * square of the planet's own map, reaching a little past the horizon, is
     * read from it on the thread pipeline and laid over the globe; it is
     * painted again whenever the ship has moved far enough across it or its
     * horizon has grown or shrunk. The planet's map is asked for while the
     * ship is near, so it is in memory before the ship comes down.
     */

    // Internal
    private TextureManager textureManager;
    private WorldManager worldManager;
    private ThreadHandle threadHandle;

    // Ground
    private int textureHandle;
    private SpaceBodyStruct paintedSpaceBodyStruct;
    private Vector3Double center;
    private Vector3Double axisS;
    private Vector3Double axisT;
    private double extent;

    // Paint
    private Future<?> paintFuture;
    private SpaceBodyStruct pendingSpaceBodyStruct;
    private Vector3Double pendingCenter;
    private Vector3Double pendingAxisS;
    private Vector3Double pendingAxisT;
    private double pendingExtent;
    private ByteBuffer pixels;
    private GlobeTexelStruct globeTexelStruct;

    // Scratch
    private Vector3Double directionScratch;

    // Internal \\

    @Override
    protected void create() {

        // Ground
        this.center = new Vector3Double();
        this.axisS = new Vector3Double();
        this.axisT = new Vector3Double();

        // Paint
        this.pendingCenter = new Vector3Double();
        this.pendingAxisS = new Vector3Double();
        this.pendingAxisT = new Vector3Double();
        this.globeTexelStruct = new GlobeTexelStruct();

        // Scratch
        this.directionScratch = new Vector3Double();
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.worldManager = get(WorldManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);
    }

    // Follow \\

    void follow(SpaceBodyStruct spaceBodyStruct, SpaceFrameStruct spaceFrameStruct) {

        takePainted();

        directionScratch.set(spaceFrameStruct.getPlace()).subtract(spaceBodyStruct.getPlace());

        double distance = directionScratch.length() / spaceBodyStruct.getRadius();

        if (distance > UniverseSetting.SPACE_MAP_NEAR_RADII
                || !worldManager.requestMap(spaceBodyStruct.getWorldHandle())
                || distance > UniverseSetting.SPACE_GROUND_NEAR_RADII
                || (distance - 1.0) * spaceBodyStruct.getRadius()
                < spaceBodyStruct.getCeiling() * UniverseSetting.SPACE_GROUND_FIRST_SHARE)
            return;

        SpaceFrameUtility.turnIn(
                spaceBodyStruct.getGlobe(), directionScratch.x, directionScratch.y, directionScratch.z,
                directionScratch);
        directionScratch.normalize();

        double horizon = Math.min(
                1.0, Math.sqrt(1.0 - 1.0 / (distance * distance)) * UniverseSetting.SPACE_GROUND_HORIZON_MARGIN);

        if (paintFuture == null && !isPainted(spaceBodyStruct, horizon))
            paint(spaceBodyStruct, horizon);
    }

    private boolean isPainted(SpaceBodyStruct spaceBodyStruct, double horizon) {

        if (paintedSpaceBodyStruct != spaceBodyStruct)
            return false;

        double drift = directionScratch.subtract(center).length();

        directionScratch.add(center);

        return drift < extent * UniverseSetting.SPACE_GROUND_DRIFT_SHARE
                && horizon < extent * UniverseSetting.SPACE_GROUND_GROWTH
                && horizon * UniverseSetting.SPACE_GROUND_GROWTH * UniverseSetting.SPACE_GROUND_GROWTH > extent;
    }

    // Paint \\

    private void paint(SpaceBodyStruct spaceBodyStruct, double horizon) {

        if (pixels == null)
            this.pixels = BufferUtility.newByteBuffer(UniverseSetting.SPACE_GROUND_TEXELS
                    * UniverseSetting.SPACE_GROUND_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT);

        this.pendingSpaceBodyStruct = spaceBodyStruct;
        this.pendingExtent = Math.min(1.0, horizon * UniverseSetting.SPACE_GROUND_GROWTH);
        pendingCenter.set(directionScratch);

        if (Math.abs(pendingCenter.y) < UniverseSetting.SPACE_GROUND_POLE_LIMIT)
            pendingAxisS.set(pendingCenter.z, 0.0, -pendingCenter.x).normalize();
        else
            pendingAxisS.set(0.0, -pendingCenter.z, pendingCenter.y).normalize();

        pendingAxisT.set(
                pendingCenter.y * pendingAxisS.z - pendingCenter.z * pendingAxisS.y,
                pendingCenter.z * pendingAxisS.x - pendingCenter.x * pendingAxisS.z,
                pendingCenter.x * pendingAxisS.y - pendingCenter.y * pendingAxisS.x);

        Pixmap pixmap = spaceBodyStruct.getWorldHandle().getWorld();

        this.paintFuture = executeAsync(threadHandle, () -> readGround(pixmap));
    }

    private void readGround(Pixmap pixmap) {

        int side = UniverseSetting.SPACE_GROUND_TEXELS;
        int faceTexels = pixmap.getHeight();

        for (int row = 0; row < side; row++)
            for (int column = 0; column < side; column++) {

                double s = toReach(column, side);
                double t = toReach(row, side);
                double up = Math.sqrt(Math.max(0.0, 1.0 - s * s - t * t));

                GlobeUtility.locateTexel(
                        pendingCenter.x * up + pendingAxisS.x * s + pendingAxisT.x * t,
                        pendingCenter.y * up + pendingAxisS.y * s + pendingAxisT.y * t,
                        pendingCenter.z * up + pendingAxisS.z * s + pendingAxisT.z * t,
                        faceTexels,
                        globeTexelStruct);

                int x = Math.clamp((int) globeTexelStruct.getX(), 0, faceTexels - 1);
                int y = Math.clamp((int) globeTexelStruct.getY(), 0, faceTexels - 1);

                pixels.putInt(
                        (row * side + column) * EngineSetting.COLOR_CHANNEL_COUNT,
                        Integer.reverseBytes(pixmap.getPixel(globeTexelStruct.getFace() * faceTexels + x, y)));
            }
    }

    private double toReach(int texel, int side) {
        return ((texel + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) / side * EngineSetting.HALVES_PER_WHOLE_DOUBLE - 1.0)
                * pendingExtent;
    }

    private void takePainted() {

        if (paintFuture == null || !paintFuture.isDone())
            return;

        this.paintFuture = null;

        if (textureHandle == EngineSetting.GL_HANDLE_NONE)
            this.textureHandle = textureManager.createTexture2D(
                    UniverseSetting.SPACE_GROUND_TEXELS, UniverseSetting.SPACE_GROUND_TEXELS,
                    EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_LINEAR);

        textureManager.updateTexture2D(
                textureHandle, 0, 0, UniverseSetting.SPACE_GROUND_TEXELS, UniverseSetting.SPACE_GROUND_TEXELS, pixels);
        this.paintedSpaceBodyStruct = pendingSpaceBodyStruct;
        this.extent = pendingExtent;
        center.set(pendingCenter);
        axisS.set(pendingAxisS);
        axisT.set(pendingAxisT);
    }

    // Accessible \\

    int getTexture() {
        return textureHandle;
    }

    SpaceBodyStruct getPaintedBody() {
        return paintedSpaceBodyStruct;
    }

    Vector3Double getCenter() {
        return center;
    }

    Vector3Double getAxisS() {
        return axisS;
    }

    Vector3Double getAxisT() {
        return axisT;
    }

    double getExtent() {
        return extent;
    }
}

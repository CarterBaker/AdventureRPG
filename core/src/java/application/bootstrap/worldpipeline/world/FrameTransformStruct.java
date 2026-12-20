package application.bootstrap.worldpipeline.world;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class FrameTransformStruct extends StructPackage {

    /*
     * Carries positions and headings from one flat frame of a world into
     * another, worked out once at a reference place and exact for everything
     * laid around it: a quarter-turn and an offset. On a torus the target is
     * the copy of the source nearest the target's reference. On a globe a
     * frame is a cube face's coordinates run on past its edges, or a grid's
     * chart, and the source reference is folded onto the face it truly lies
     * on and unfolded from there into the target face's frame, the axes
     * turning with it; a place on the face opposite the target's lies beyond
     * every reach and is held a stride off.
     */

    // Map
    private double sourceX;
    private double sourceZ;
    private double targetX;
    private double targetZ;
    private int turns;

    // Measure
    private double deltaX;
    private double deltaZ;

    // Fold
    private final GlobeFrameStruct foldGlobeFrameStruct = new GlobeFrameStruct();

    // Frames \\

    public void setFrames(
            WorldHandle worldHandle,
            double sourceReferenceX,
            double sourceReferenceZ,
            double targetReferenceX,
            double targetReferenceZ) {

        this.sourceX = sourceReferenceX;
        this.sourceZ = sourceReferenceZ;

        if (!worldHandle.isGlobe()) {
            this.targetX = WorldWrapUtility.unwrapBlockX(worldHandle, sourceReferenceX, targetReferenceX);
            this.targetZ = WorldWrapUtility.unwrapBlockZ(worldHandle, sourceReferenceZ, targetReferenceZ);
            this.turns = 0;
            return;
        }

        GlobeUtility.foldBlock(worldHandle, sourceReferenceX, sourceReferenceZ, foldGlobeFrameStruct);

        int sourceToTrue = foldGlobeFrameStruct.getTurns();

        layIntoTarget(
                worldHandle,
                GlobeUtility.toFoldedX(worldHandle, foldGlobeFrameStruct),
                GlobeUtility.toFoldedZ(worldHandle, foldGlobeFrameStruct),
                sourceToTrue,
                targetReferenceX);
    }

    public void setChartToFrame(
            SurfacePointStruct homeSurfacePointStruct,
            double chartX,
            double chartZ,
            double targetReferenceX,
            double targetReferenceZ) {

        if (!homeSurfacePointStruct.isGlobe()) {
            setFrames(homeSurfacePointStruct.getWorldHandle(), chartX, chartZ, targetReferenceX, targetReferenceZ);
            return;
        }

        this.sourceX = chartX;
        this.sourceZ = chartZ;

        homeSurfacePointStruct.resolve(chartX, chartZ);
        layIntoTarget(
                homeSurfacePointStruct.getWorldHandle(), homeSurfacePointStruct.getCanonicalX(),
                homeSurfacePointStruct.getCanonicalZ(), homeSurfacePointStruct.getTurns(), targetReferenceX);
    }

    private void layIntoTarget(
            WorldHandle worldHandle,
            double canonicalX,
            double canonicalZ,
            int sourceToTrue,
            double targetReferenceX) {

        int faceBlocks = GlobeUtility.getFaceBlocks(worldHandle);
        int targetFace = GlobeUtility.faceOf(targetReferenceX, faceBlocks);

        GlobeUtility.unfoldBlock(worldHandle, targetFace, canonicalX, canonicalZ, foldGlobeFrameStruct);

        if (foldGlobeFrameStruct.getFace() != targetFace) {
            this.targetX = targetReferenceX + (double) faceBlocks * WorldSetting.GLOBE_FACE_STRIDE_SPANS;
            this.targetZ = canonicalZ;
            this.turns = 0;
            return;
        }

        this.targetX = GlobeUtility.faceOriginX(targetFace, faceBlocks)
                + (foldGlobeFrameStruct.getFoldA() + faceBlocks) * EngineSetting.HALF_DOUBLE;
        this.targetZ = (foldGlobeFrameStruct.getFoldB() + faceBlocks) * EngineSetting.HALF_DOUBLE;

        GlobeUtility.foldBlock(worldHandle, targetX, targetZ, foldGlobeFrameStruct);

        this.turns = sourceToTrue - foldGlobeFrameStruct.getTurns();
    }

    // Measure \\

    public void measure(WorldHandle worldHandle, double x, double z, double referenceX, double referenceZ) {

        if (!worldHandle.isGlobe()) {
            this.deltaX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, x, referenceX);
            this.deltaZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, z, referenceZ);
            return;
        }

        setFrames(worldHandle, x, z, referenceX, referenceZ);

        this.deltaX = targetX - referenceX;
        this.deltaZ = targetZ - referenceZ;
    }

    public double getDeltaX() {
        return deltaX;
    }

    public double getDeltaZ() {
        return deltaZ;
    }

    // Map \\

    public double mapX(double x, double z) {
        return targetX + GlobeUtility.turnX(x - sourceX, z - sourceZ, turns);
    }

    public double mapZ(double x, double z) {
        return targetZ + GlobeUtility.turnZ(x - sourceX, z - sourceZ, turns);
    }

    public double unmapX(double x, double z) {
        return sourceX + GlobeUtility.turnX(x - targetX, z - targetZ, -turns);
    }

    public double unmapZ(double x, double z) {
        return sourceZ + GlobeUtility.turnZ(x - targetX, z - targetZ, -turns);
    }

    public double turnX(double x, double z) {
        return GlobeUtility.turnX(x, z, turns);
    }

    public double turnZ(double x, double z) {
        return GlobeUtility.turnZ(x, z, turns);
    }

    // Accessible \\

    public int getTurns() {
        return turns;
    }
}

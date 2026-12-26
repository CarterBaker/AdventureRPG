package application.bootstrap.worldpipeline.passage;

import application.bootstrap.worldpipeline.construct.ConstructPassageStruct;
import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import engine.root.StructPackage;

public class PassagePathStruct extends StructPackage {

    /*
     * One planned passage, immutable once planned: its line, whose heights are its floor, with half its floor's
     * width at every point, and how high its hollow stands there or, open to the sky, how high the land does. An
     * open passage's walls are two tables, one a side, of how far back from the floor the wall stands at each
     * height over its base, so every chunk reads the same cliffs and shelves. A stream lies between two points
     * along it, at an offset from the line at every point, ends in a pool and may be fed along a channel of its
     * own. Its features stand along it in the order they were planned; its exits and stands are where a layout
     * goes on from it.
     */

    // Line
    private final RoadPathStruct centerlineRoadPathStruct;
    private final float[] halfWidthBlocks;
    private final float[] topY;
    private final long seed;

    // Walls
    private final int baseY;
    private final float[][] wallRunBlocks;
    private final int ledgeY;

    // Stream
    private final float streamStartBlocks;
    private final float poolBlocks;
    private final float[] streamOffsetBlocks;
    private final RoadPathStruct feederRoadPathStruct;

    // Features
    private final PassageFeatureStruct[] passageFeatureStructs;

    // Layout
    private final LayoutExitStruct[] layoutExitStructs;
    private final PassageStandStruct[] passageStandStructs;

    // Bounds
    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;

    // Constructor \\

    public PassagePathStruct(
            RoadPathStruct centerlineRoadPathStruct,
            float[] halfWidthBlocks,
            float[] topY,
            long seed,
            int baseY,
            float[][] wallRunBlocks,
            int ledgeY,
            float streamStartBlocks,
            float poolBlocks,
            float[] streamOffsetBlocks,
            RoadPathStruct feederRoadPathStruct,
            PassageFeatureStruct[] passageFeatureStructs,
            LayoutExitStruct[] layoutExitStructs,
            PassageStandStruct[] passageStandStructs,
            double minX,
            double maxX,
            double minZ,
            double maxZ) {

        // Line
        this.centerlineRoadPathStruct = centerlineRoadPathStruct;
        this.halfWidthBlocks = halfWidthBlocks;
        this.topY = topY;
        this.seed = seed;

        // Walls
        this.baseY = baseY;
        this.wallRunBlocks = wallRunBlocks;
        this.ledgeY = ledgeY;

        // Stream
        this.streamStartBlocks = streamStartBlocks;
        this.poolBlocks = poolBlocks;
        this.streamOffsetBlocks = streamOffsetBlocks;
        this.feederRoadPathStruct = feederRoadPathStruct;

        // Features
        this.passageFeatureStructs = passageFeatureStructs;

        // Layout
        this.layoutExitStructs = layoutExitStructs;
        this.passageStandStructs = passageStandStructs;

        // Bounds
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
    }

    // Accessible \\

    public RoadPathStruct getCenterline() {
        return centerlineRoadPathStruct;
    }

    public float[] getHalfWidthBlocks() {
        return halfWidthBlocks;
    }

    public float[] getTopY() {
        return topY;
    }

    public long getSeed() {
        return seed;
    }

    public int getBaseY() {
        return baseY;
    }

    public float[][] getWallRunBlocks() {
        return wallRunBlocks;
    }

    public int getLedgeY() {
        return ledgeY;
    }

    public float getStreamStartBlocks() {
        return streamStartBlocks;
    }

    public float getPoolBlocks() {
        return poolBlocks;
    }

    public float[] getStreamOffsetBlocks() {
        return streamOffsetBlocks;
    }

    public RoadPathStruct getFeeder() {
        return feederRoadPathStruct;
    }

    public PassageFeatureStruct[] getFeatures() {
        return passageFeatureStructs;
    }

    public LayoutExitStruct[] getExits() {
        return layoutExitStructs;
    }

    public PassageStandStruct[] getStands() {
        return passageStandStructs;
    }

    public double getMinX() {
        return minX;
    }

    public double getMaxX() {
        return maxX;
    }

    public double getMinZ() {
        return minZ;
    }

    public double getMaxZ() {
        return maxZ;
    }

    public ConstructPassageStruct getPassage() {
        return centerlineRoadPathStruct.getConstructHandle().getPassage();
    }

    public boolean hasStream() {
        return streamOffsetBlocks != null;
    }

    public boolean overlaps(double otherMinX, double otherMinZ, double otherMaxX, double otherMaxZ) {
        return otherMaxX >= minX && otherMinX <= maxX && otherMaxZ >= minZ && otherMinZ <= maxZ;
    }
}

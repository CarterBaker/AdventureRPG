package application.bootstrap.worldpipeline.road;

import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructRoadStruct;
import engine.root.StructPackage;

public class RoadPathStruct extends StructPackage {

    /*
     * One planned run of road, immutable once planned: the road construct it
     * lays, the architecture building it (null to lay it as authored), and its
     * centreline as points a few blocks apart, in the unwrapped blocks of the
     * plan that laid it, each with the height of the road's surface there,
     * how the road meets the land there and how far along the road it lies.
     * The surface height counts in blocks like the ground does, its whole part
     * the block the surface is laid in and its fraction the half step a
     * smoothed slope lays above it. The bounds take in the road's half width
     * and shoulder, so a chunk tells whether the road can reach it at a
     * glance. The colors are those of the blocks its architecture lays, which
     * distant terrain and the map draw it in.
     */

    // Road
    private final ConstructHandle constructHandle;
    private final ArchitectureHandle architectureHandle;

    // Points
    private final double[] pointX;
    private final double[] pointZ;
    private final float[] pointY;
    private final RoadSpanType[] pointSpans;
    private final float[] pointDistances;

    // Bounds — unwrapped blocks
    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;

    // Colors
    private final int surfaceColor;
    private final int sideColor;
    private final int deckColor;

    // Constructor \\

    public RoadPathStruct(
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            double[] pointX,
            double[] pointZ,
            float[] pointY,
            RoadSpanType[] pointSpans,
            float[] pointDistances,
            double minX,
            double maxX,
            double minZ,
            double maxZ,
            int surfaceColor,
            int sideColor,
            int deckColor) {

        // Road
        this.constructHandle = constructHandle;
        this.architectureHandle = architectureHandle;

        // Points
        this.pointX = pointX;
        this.pointZ = pointZ;
        this.pointY = pointY;
        this.pointSpans = pointSpans;
        this.pointDistances = pointDistances;

        // Bounds
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;

        // Colors
        this.surfaceColor = surfaceColor;
        this.sideColor = sideColor;
        this.deckColor = deckColor;
    }

    // Accessible \\

    public ConstructHandle getConstructHandle() {
        return constructHandle;
    }

    public ArchitectureHandle getArchitectureHandle() {
        return architectureHandle;
    }

    // The road its construct lays
    public ConstructRoadStruct getRoad() {
        return constructHandle.getRoad();
    }

    public int getPointCount() {
        return pointX.length;
    }

    public double getPointX(int index) {
        return pointX[index];
    }

    public double getPointZ(int index) {
        return pointZ[index];
    }

    public float getPointY(int index) {
        return pointY[index];
    }

    public RoadSpanType getPointSpan(int index) {
        return pointSpans[index];
    }

    public float getPointDistance(int index) {
        return pointDistances[index];
    }

    public float getLength() {
        return pointDistances[pointDistances.length - 1];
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

    public int getSurfaceColor() {
        return surfaceColor;
    }

    public int getSideColor() {
        return sideColor;
    }

    public int getDeckColor() {
        return deckColor;
    }
}

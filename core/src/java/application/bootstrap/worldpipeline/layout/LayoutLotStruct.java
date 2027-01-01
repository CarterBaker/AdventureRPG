package application.bootstrap.worldpipeline.layout;

import application.bootstrap.worldpipeline.construct.ConstructHandle;
import engine.root.StructPackage;

public class LayoutLotStruct extends StructPackage {

    /*
     * One construct a layout stands up: the construct and its clockwise quarter turns, its anchor as a wrapped world
     * block column and height for stamping, its anchor in the layout's own unwrapped blocks, and the box its turned
     * footprint covers there, minimum inclusive and maximum exclusive, for fitting, sampling and claims, and whether
     * it lies buried under the ground, as a dungeon's deeper pieces do, so distant terrain draws the ground over it
     * rather than its roof. Its ground is the block its floor is level with, and one that clears its terrain above
     * ground has a yard levelled to it.
     */

    // Construct
    private final ConstructHandle constructHandle;
    private final int quarterTurns;

    // Anchor
    private final long anchorX;
    private final long anchorZ;
    private final int anchorY;

    // Plan
    private final long planX;
    private final long planZ;
    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;

    // Ground
    private final boolean buried;

    // Constructor \\

    public LayoutLotStruct(
            ConstructHandle constructHandle,
            int quarterTurns,
            long anchorX,
            long anchorZ,
            int anchorY,
            long planX,
            long planZ,
            double minX,
            double maxX,
            double minZ,
            double maxZ,
            boolean buried) {

        // Construct
        this.constructHandle = constructHandle;
        this.quarterTurns = quarterTurns;

        // Anchor
        this.anchorX = anchorX;
        this.anchorZ = anchorZ;
        this.anchorY = anchorY;

        // Plan
        this.planX = planX;
        this.planZ = planZ;
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;

        // Ground
        this.buried = buried;
    }

    // Accessible \\

    public ConstructHandle getConstructHandle() {
        return constructHandle;
    }

    public int getQuarterTurns() {
        return quarterTurns;
    }

    public long getAnchorX() {
        return anchorX;
    }

    public long getAnchorZ() {
        return anchorZ;
    }

    public int getAnchorY() {
        return anchorY;
    }

    public long getPlanX() {
        return planX;
    }

    public long getPlanZ() {
        return planZ;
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

    public boolean isBuried() {
        return buried;
    }

    public int getGroundY() {
        return anchorY - 1 - constructHandle.getYOffsetBlocks();
    }

    public boolean hasYard() {
        return constructHandle.isClearTerrain() && !buried;
    }

    public double distanceSquared(double x, double z) {

        double deltaX = Math.max(Math.max(minX - x, x - maxX), 0.0);
        double deltaZ = Math.max(Math.max(minZ - z, z - maxZ), 0.0);

        return deltaX * deltaX + deltaZ * deltaZ;
    }

    public boolean covers(double x, double z, double margin) {
        return x >= minX - margin && x < maxX + margin && z >= minZ - margin && z < maxZ + margin;
    }

    public boolean holds(double x, double y, double z) {
        return covers(x, z, 0.0)
                && y >= anchorY + constructHandle.getMinOffsetY()
                && y < anchorY + constructHandle.getMaxOffsetY() + 1;
    }
}

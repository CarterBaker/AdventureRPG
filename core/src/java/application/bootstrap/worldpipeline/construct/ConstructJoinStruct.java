package application.bootstrap.worldpipeline.construct;

import engine.root.StructPackage;

public class ConstructJoinStruct extends StructPackage {

    /*
     * Where a piece stands once joined onto another through a pair of
     * connectors: its origin, in the same blocks the piece it joins is
     * measured in, and its clockwise quarter turns. Filled in place by
     * ConstructPlacementUtility.resolveJoin() and reused, so a planner or an
     * editor joining many pieces makes nothing per join.
     */

    // Placement
    private long x;
    private int y;
    private long z;
    private int quarterTurns;

    // Management \\

    public void set(long x, int y, long z, int quarterTurns) {

        this.x = x;
        this.y = y;
        this.z = z;
        this.quarterTurns = quarterTurns;
    }

    // Accessible \\

    public long getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public long getZ() {
        return z;
    }

    public int getQuarterTurns() {
        return quarterTurns;
    }
}

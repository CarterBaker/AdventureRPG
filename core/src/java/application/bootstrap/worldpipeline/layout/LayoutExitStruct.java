package application.bootstrap.worldpipeline.layout;

import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import engine.root.StructPackage;

public class LayoutExitStruct extends StructPackage {

    /*
     * One way on out of a dungeon as it is planned, whatever it leads out of: the point a passage may set out from
     * and the way it faces, the connector a piece is joined on through, null where only a passage may leave, with
     * the block and quarter turns that connector is measured from, whether it is a doorway standing open,
     * which has to be walled up where nothing joins it, as a passage's end, solid rock, need not be, and how many
     * joins lie between it and the start.
     */

    // Point
    private final double x;
    private final double z;
    private final int floorY;
    private final double headingX;
    private final double headingZ;

    // Join
    private final ConstructConnectorStruct constructConnectorStruct;
    private final long planX;
    private final int planY;
    private final long planZ;
    private final int quarterTurns;
    private final boolean doorway;

    // Depth
    private final int depth;

    // Constructor \\

    public LayoutExitStruct(
            double x,
            double z,
            int floorY,
            double headingX,
            double headingZ,
            ConstructConnectorStruct constructConnectorStruct,
            long planX,
            int planY,
            long planZ,
            int quarterTurns,
            boolean doorway,
            int depth) {

        // Point
        this.x = x;
        this.z = z;
        this.floorY = floorY;
        this.headingX = headingX;
        this.headingZ = headingZ;

        // Join
        this.constructConnectorStruct = constructConnectorStruct;
        this.planX = planX;
        this.planY = planY;
        this.planZ = planZ;
        this.quarterTurns = quarterTurns;
        this.doorway = doorway;

        // Depth
        this.depth = depth;
    }

    // Accessible \\

    public double getX() {
        return x;
    }

    public double getZ() {
        return z;
    }

    public int getFloorY() {
        return floorY;
    }

    public double getHeadingX() {
        return headingX;
    }

    public double getHeadingZ() {
        return headingZ;
    }

    public ConstructConnectorStruct getConnector() {
        return constructConnectorStruct;
    }

    public long getPlanX() {
        return planX;
    }

    public int getPlanY() {
        return planY;
    }

    public long getPlanZ() {
        return planZ;
    }

    public int getQuarterTurns() {
        return quarterTurns;
    }

    public boolean isDoorway() {
        return doorway;
    }

    public int getDepth() {
        return depth;
    }

    public boolean takesPieces() {
        return constructConnectorStruct != null;
    }
}

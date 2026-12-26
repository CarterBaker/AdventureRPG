package application.bootstrap.worldpipeline.passage;

import engine.root.StructPackage;

public class PassageStandStruct extends StructPackage {

    /*
     * One place along a passage a layout may stand a construct: what kind of place it is, the middle of the floor
     * there and the way it looks out.
     */

    // Kind
    private final PassageStandKind passageStandKind;

    // Place
    private final double x;
    private final double z;
    private final int floorY;
    private final double headingX;
    private final double headingZ;

    // Constructor \\

    public PassageStandStruct(
            PassageStandKind passageStandKind,
            double x,
            double z,
            int floorY,
            double headingX,
            double headingZ) {

        // Kind
        this.passageStandKind = passageStandKind;

        // Place
        this.x = x;
        this.z = z;
        this.floorY = floorY;
        this.headingX = headingX;
        this.headingZ = headingZ;
    }

    // Accessible \\

    public PassageStandKind getKind() {
        return passageStandKind;
    }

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
}

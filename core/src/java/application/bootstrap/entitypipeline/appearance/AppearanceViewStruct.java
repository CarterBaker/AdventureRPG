package application.bootstrap.entitypipeline.appearance;

import engine.root.StructPackage;

public class AppearanceViewStruct extends StructPackage {

    /*
     * How the character creator looks at the character for one of its tabs or sections: the bones the camera moves in
     * on, none to see the whole body, and the side it turns to, in degrees from the front. A section that names no side
     * leaves the character turned as it is.
     */

    // View
    private final int[] bones;
    private final boolean turned;
    private final float side;

    // Constructor \\

    public AppearanceViewStruct(int[] bones, boolean turned, float side) {

        // View
        this.bones = bones;
        this.turned = turned;
        this.side = side;
    }

    // Accessible \\

    public int[] getBones() {
        return bones;
    }

    public boolean isTurned() {
        return turned;
    }

    public float getSide() {
        return side;
    }
}

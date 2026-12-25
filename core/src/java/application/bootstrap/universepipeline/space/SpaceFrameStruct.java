package application.bootstrap.universepipeline.space;

import engine.root.StructPackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3Double;

public class SpaceFrameStruct extends StructPackage {

    /*
     * Where someone stands in a star system and which way round they stand:
     * their place in metres from the star, on the plane the planets circle in,
     * and the turn from their own axes, up +Y and ahead +Z, to the system's. A
     * grid keeps one for its camera and a ship on a voyage one for its deck,
     * so the ground and space are seen the same way.
     */

    // Internal
    private final Vector3Double place;
    private final Matrix3Double basis;

    // Constructor \\

    public SpaceFrameStruct() {

        // Internal
        this.place = new Vector3Double();
        this.basis = new Matrix3Double();
    }

    // Management \\

    public void set(SpaceFrameStruct spaceFrameStruct) {

        place.set(spaceFrameStruct.place);
        basis.set(spaceFrameStruct.basis);
    }

    // Accessible \\

    public Vector3Double getPlace() {
        return place;
    }

    public Matrix3Double getBasis() {
        return basis;
    }
}

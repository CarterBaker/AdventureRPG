package application.bootstrap.vehiclepipeline.vehicle;

import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3Double;

public class VoyageStruct extends StructPackage {

    /*
     * A ship's flight between planets, kept by every vehicle with a star
     * drive: whether it is out in space, the frame of its deck among the
     * planets, and the planet nearest it with where that stood and how far it
     * had spun at the last step, so the ship is carried along with it.
     */

    // Internal
    private final SpaceFrameStruct spaceFrameStruct;
    private final Vector3Double nearPlace;
    private SpaceBodyStruct nearSpaceBodyStruct;
    private double nearSpin;
    private boolean underway;

    // Constructor \\

    public VoyageStruct() {

        // Internal
        this.spaceFrameStruct = new SpaceFrameStruct();
        this.nearPlace = new Vector3Double();
    }

    // Management \\

    public void begin() {
        this.underway = true;
    }

    public void end() {

        this.underway = false;
        this.nearSpaceBodyStruct = null;
    }

    public void follow(SpaceBodyStruct spaceBodyStruct) {

        this.nearSpaceBodyStruct = spaceBodyStruct;
        this.nearSpin = spaceBodyStruct.getSpin();
        nearPlace.set(spaceBodyStruct.getPlace());
    }

    // Accessible \\

    public boolean isUnderway() {
        return underway;
    }

    public SpaceFrameStruct getSpaceFrame() {
        return spaceFrameStruct;
    }

    public SpaceBodyStruct getNearBody() {
        return nearSpaceBodyStruct;
    }

    public Vector3Double getNearPlace() {
        return nearPlace;
    }

    public double getNearSpin() {
        return nearSpin;
    }
}

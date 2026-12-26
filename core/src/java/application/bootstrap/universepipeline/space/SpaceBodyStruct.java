package application.bootstrap.universepipeline.space;

import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.StructPackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3Double;

public class SpaceBodyStruct extends StructPackage {

    /*
     * One planet, or one moon with a ground of its own, as it stands in its
     * star system this frame: its place in metres from the star, the path it
     * keeps round it, its radius, the turn of its equator and the turn of its
     * ground, how far it has spun, and how high above its ground its sky ends
     * and space begins. A moon has the planet it circles as its parent and no
     * path of its own round the star; a planet has no parent. SpaceManager
     * moves every body of the system each frame.
     */

    // Identity
    private final WorldHandle worldHandle;
    private final int bodyIndex;
    private final SpaceBodyStruct parentSpaceBodyStruct;

    // Size
    private final double radius;
    private final double ceiling;

    // Orbit
    private final Vector3Double place;
    private final Vector3Double path;
    private double starDistance;

    // Turn
    private final Matrix3Double equator;
    private final Matrix3Double globe;
    private double spin;

    // Constructor \\

    public SpaceBodyStruct(
            WorldHandle worldHandle,
            int bodyIndex,
            SpaceBodyStruct parentSpaceBodyStruct,
            double radius,
            double ceiling) {

        // Identity
        this.worldHandle = worldHandle;
        this.bodyIndex = bodyIndex;
        this.parentSpaceBodyStruct = parentSpaceBodyStruct;

        // Size
        this.radius = radius;
        this.ceiling = ceiling;

        // Orbit
        this.place = new Vector3Double();
        this.path = new Vector3Double();

        // Turn
        this.equator = new Matrix3Double();
        this.globe = new Matrix3Double();
    }

    // Management \\

    public void setStarDistance(double starDistance) {
        this.starDistance = starDistance;
    }

    public void setSpin(double spin) {
        this.spin = spin;
    }

    // Accessible \\

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public int getBodyIndex() {
        return bodyIndex;
    }

    public SpaceBodyStruct getParent() {
        return parentSpaceBodyStruct;
    }

    public double getRadius() {
        return radius;
    }

    public double getCeiling() {
        return ceiling;
    }

    public Vector3Double getPlace() {
        return place;
    }

    public Vector3Double getPath() {
        return path;
    }

    public double getStarDistance() {
        return starDistance;
    }

    public Matrix3Double getEquator() {
        return equator;
    }

    public Matrix3Double getGlobe() {
        return globe;
    }

    public double getSpin() {
        return spin;
    }
}

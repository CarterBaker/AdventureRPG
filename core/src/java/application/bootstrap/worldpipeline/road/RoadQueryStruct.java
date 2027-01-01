package application.bootstrap.worldpipeline.road;

import engine.root.StructPackage;

public class RoadQueryStruct extends StructPackage {

    /*
     * Output container for where a point stands against a planned road: its
     * distance from the centreline, the nearest point of the centreline and
     * how far along the road it lies, the road's surface height and span
     * there, the road's heading there, and the segment of the centreline that
     * point lies on with how far along it, so anything kept a value to a point
     * is read between two of them. While a road is searched it holds the
     * nearest segment found so far. Written in place — never allocated per
     * query.
     */

    // Internal
    private double distance;
    private double centerX;
    private double centerZ;
    private float along;
    private float surfaceY;
    private RoadSpanType span;
    private double headingX;
    private double headingZ;
    private int segment;
    private float fraction;

    // Search
    private double nearestSquared;
    private int nearestSegment;
    private double nearestFraction;

    // Management \\

    public void setNearest(double nearestSquared, int nearestSegment, double nearestFraction) {

        this.nearestSquared = nearestSquared;
        this.nearestSegment = nearestSegment;
        this.nearestFraction = nearestFraction;
    }

    public void set(
            double distance,
            double centerX,
            double centerZ,
            float along,
            float surfaceY,
            RoadSpanType span,
            double headingX,
            double headingZ,
            int segment,
            float fraction) {

        this.distance = distance;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.along = along;
        this.surfaceY = surfaceY;
        this.span = span;
        this.headingX = headingX;
        this.headingZ = headingZ;
        this.segment = segment;
        this.fraction = fraction;
    }

    // Accessible \\

    public double getDistance() {
        return distance;
    }

    public double getCenterX() {
        return centerX;
    }

    public double getCenterZ() {
        return centerZ;
    }

    public float getAlong() {
        return along;
    }

    public float getSurfaceY() {
        return surfaceY;
    }

    public RoadSpanType getSpan() {
        return span;
    }

    public double getHeadingX() {
        return headingX;
    }

    public double getHeadingZ() {
        return headingZ;
    }

    public double getNearestSquared() {
        return nearestSquared;
    }

    public int getNearestSegment() {
        return nearestSegment;
    }

    public double getNearestFraction() {
        return nearestFraction;
    }

    public float sample(float[] pointValues) {
        return segment + 1 < pointValues.length
                ? pointValues[segment] + (pointValues[segment + 1] - pointValues[segment]) * fraction
                : pointValues[segment];
    }
}

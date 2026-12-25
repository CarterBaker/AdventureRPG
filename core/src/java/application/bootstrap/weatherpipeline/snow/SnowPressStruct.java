package application.bootstrap.weatherpipeline.snow;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;

public class SnowPressStruct extends StructPackage {

    /*
     * One press into the snow, filled and handed on by whoever makes it: a
     * capsule on the ground, or a square where a blade cuts, the way it
     * points, and how much snow it leaves standing beneath it.
     */

    // Place
    private final Vector3 place;
    private float forwardX;
    private float forwardZ;

    // Shape
    private float halfLength;
    private float halfWidth;
    private boolean square;

    // Snow
    private float left;

    // Constructor \\

    public SnowPressStruct() {
        this.place = new Vector3();
    }

    // Management \\

    public void set(float x, float groundY, float z, float forwardX, float forwardZ) {

        place.set(x, groundY, z);
        this.forwardX = forwardX;
        this.forwardZ = forwardZ;
    }

    public void shape(float halfLength, float halfWidth, boolean square, float left) {

        this.halfLength = halfLength;
        this.halfWidth = halfWidth;
        this.square = square;
        this.left = left;
    }

    // Shape \\

    public float resolveLeft(float x, float z) {

        float offsetX = x - place.x;
        float offsetZ = z - place.z;
        float along = Math.abs(offsetX * forwardX + offsetZ * forwardZ);
        float across = Math.abs(offsetX * forwardZ - offsetZ * forwardX);

        if (square)
            return along <= halfLength && across <= halfWidth ? left : -1f;

        float beyond = Math.max(0f, along - halfLength + halfWidth);

        return beyond * beyond + across * across <= halfWidth * halfWidth ? left : -1f;
    }

    // Accessible \\

    public Vector3 getPlace() {
        return place;
    }

    public float getReach() {
        return halfLength + halfWidth;
    }
}

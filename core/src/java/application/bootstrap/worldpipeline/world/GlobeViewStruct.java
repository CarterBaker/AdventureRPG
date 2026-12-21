package application.bootstrap.worldpipeline.world;

import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class GlobeViewStruct extends StructPackage {

    /*
     * A globe of unit radius at the origin as one window sees it through its
     * camera: the camera's place, its forward axis and its side axes scaled
     * to the window's edges, read off the camera's own pick rays, so a window
     * position's ray is forward plus its offset from the window's middle, in
     * normalised device units, along each side axis. The rays a globe's
     * shader casts and the rays the pointer picks with are therefore one and
     * the same. A window position strikes the ball where its ray first meets
     * it; a point falls in the window where it projects, a point of the ball
     * shown only on the side facing the camera.
     */

    // Camera
    private final Vector3 position;
    private final Vector3 forward;
    private final Vector3 right;
    private final Vector3 up;

    // Projected
    private float projectedX;
    private float projectedY;

    // Scratch
    private final Vector3 rayOrigin;
    private final Vector3 rayDirection;

    // Constructor \\

    public GlobeViewStruct() {

        // Camera
        this.position = new Vector3();
        this.forward = new Vector3();
        this.right = new Vector3();
        this.up = new Vector3();

        // Scratch
        this.rayOrigin = new Vector3();
        this.rayDirection = new Vector3();
    }

    // Camera \\

    public void resolveCamera(CameraInstance cameraInstance) {

        cameraInstance.getPickRay(0f, 0f, rayOrigin, forward);
        cameraInstance.getPickRay(1f, 0f, rayOrigin, rayDirection);
        stretchToForward(rayDirection, right);
        cameraInstance.getPickRay(0f, 1f, rayOrigin, rayDirection);
        stretchToForward(rayDirection, up);
        position.set(rayOrigin);
    }

    public void copy(GlobeViewStruct otherGlobeViewStruct) {

        position.set(otherGlobeViewStruct.position);
        forward.set(otherGlobeViewStruct.forward);
        right.set(otherGlobeViewStruct.right);
        up.set(otherGlobeViewStruct.up);
    }

    private void stretchToForward(Vector3 ray, Vector3 out) {

        float along = ray.x * forward.x + ray.y * forward.y + ray.z * forward.z;

        out.set(ray.x / along - forward.x, ray.y / along - forward.y, ray.z / along - forward.z);
    }

    // Strike \\

    public boolean strike(float ndcX, float ndcY, Vector3Double out) {

        double rayX = forward.x + ndcX * right.x + ndcY * up.x;
        double rayY = forward.y + ndcX * right.y + ndcY * up.y;
        double rayZ = forward.z + ndcX * right.z + ndcY * up.z;
        double length = Math.sqrt(rayX * rayX + rayY * rayY + rayZ * rayZ);

        rayX /= length;
        rayY /= length;
        rayZ /= length;

        double along = position.x * rayX + position.y * rayY + position.z * rayZ;
        double beyond = position.x * position.x + position.y * position.y + position.z * position.z - 1.0;
        double reach = along * along - beyond;

        if (reach < 0.0)
            return false;

        double distance = -along - Math.sqrt(reach);

        if (distance < 0.0)
            return false;

        out.set(
                position.x + rayX * distance,
                position.y + rayY * distance,
                position.z + rayZ * distance).normalize();

        return true;
    }

    // Project \\

    public boolean project(double x, double y, double z, float width, float height) {

        double offsetX = x - position.x;
        double offsetY = y - position.y;
        double offsetZ = z - position.z;
        double depth = offsetX * forward.x + offsetY * forward.y + offsetZ * forward.z;

        if (depth <= 0.0)
            return false;

        double across = (offsetX * right.x + offsetY * right.y + offsetZ * right.z)
                / (depth * (right.x * right.x + right.y * right.y + right.z * right.z));
        double along = (offsetX * up.x + offsetY * up.y + offsetZ * up.z)
                / (depth * (up.x * up.x + up.y * up.y + up.z * up.z));

        this.projectedX = (float) ((across + 1.0) * EngineSetting.HALF_DOUBLE * width);
        this.projectedY = (float) ((along + 1.0) * EngineSetting.HALF_DOUBLE * height);

        return true;
    }

    public boolean projectSurface(double x, double y, double z, float width, float height) {

        double facing = x * (position.x - x) + y * (position.y - y) + z * (position.z - z);

        return facing > 0.0 && project(x, y, z, width, height);
    }

    // Measure \\

    public double distanceTo(double x, double y, double z) {
        return Math.sqrt(square(x - position.x) + square(y - position.y) + square(z - position.z));
    }

    public double resolveSpanPerPixel(double distance, float height) {
        return EngineSetting.HALVES_PER_WHOLE_DOUBLE * distance * Math.sqrt(up.x * up.x + up.y * up.y + up.z * up.z)
                / height;
    }

    public double getCameraDistance() {
        return Math.sqrt(position.x * position.x + position.y * position.y + position.z * position.z);
    }

    private static double square(double value) {
        return value * value;
    }

    // Accessible \\

    public Vector3 getPosition() {
        return position;
    }

    public Vector3 getForward() {
        return forward;
    }

    public Vector3 getRight() {
        return right;
    }

    public Vector3 getUp() {
        return up;
    }

    public float getProjectedX() {
        return projectedX;
    }

    public float getProjectedY() {
        return projectedY;
    }
}

package editor.bootstrap.toolpipeline.tool;

import editor.bootstrap.toolpipeline.ToolSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class ViewCameraStateStruct extends StructPackage {

    /*
     * The view a camera looks through: the way it faces, how far the point it
     * turns about is slid from the middle of what is shown, and how far it
     * stands off in bounding radii. Every view camera keeps its own, and a
     * view copied into another camera's frames the same part of what that
     * camera shows, so stacked tabs hand their view on by copying it. A flat
     * view (a torus world's map or image) keeps its middle and its zoom in
     * blocks on the plane beside it, so flat views stacked together frame
     * the same ground whatever units each draws in; a view that finds the
     * plane other than it last left it takes the view handed to it. Snapped
     * along an axis the view turns orthographic, as Blender's Auto
     * Perspective has it, and back to perspective once it is turned away; a
     * view made orthographic by hand stays so.
     */

    // Orbit
    private final Vector3 direction;
    private final Vector3 pan;
    private float distance;
    private boolean orthographic;
    private boolean snapped;

    // Plane
    private double planeX;
    private double planeZ;
    private double planeBlocksPerPixel;

    // Constructor \\

    public ViewCameraStateStruct() {

        // Orbit
        this.direction = new Vector3();
        this.pan = new Vector3();
        this.distance = ToolSetting.VIEW_CAMERA_DISTANCE_DEFAULT;
    }

    // Orbit \\

    public void aim(Vector3 facing) {
        direction.set(facing).normalize();
    }

    public void turn(float yawDegrees, float pitchDegrees) {

        double limit = Math.toRadians(EngineSetting.CAMERA_MAX_PITCH_DEGREES);

        face(
                Math.atan2(direction.x, direction.z) - Math.toRadians(yawDegrees),
                Math.clamp(Math.asin(-direction.y) + Math.toRadians(pitchDegrees), -limit, limit));
    }

    public void carry(Vector3Double from, Vector3Double to) {

        double axisX = from.y * to.z - from.z * to.y;
        double axisY = from.z * to.x - from.x * to.z;
        double axisZ = from.x * to.y - from.y * to.x;
        double cosine = from.x * to.x + from.y * to.y + from.z * to.z;
        double along = (axisX * direction.x + axisY * direction.y + axisZ * direction.z) / (1.0 + cosine);
        double x = direction.x * cosine + axisY * direction.z - axisZ * direction.y + axisX * along;
        double y = direction.y * cosine + axisZ * direction.x - axisX * direction.z + axisY * along;
        double z = direction.z * cosine + axisX * direction.y - axisY * direction.x + axisZ * along;
        double limit = Math.toRadians(EngineSetting.CAMERA_MAX_PITCH_DEGREES);

        face(Math.atan2(x, z), Math.clamp(Math.asin(Math.clamp(-y, -1.0, 1.0)), -limit, limit));
    }

    private void face(double yaw, double pitch) {

        double level = Math.cos(pitch);

        direction.set(
                (float) (Math.sin(yaw) * level), (float) -Math.sin(pitch), (float) (Math.cos(yaw) * level)).normalize();
        leaveSnap();
    }

    public void snap(float[] axis) {

        float lean = axis[EngineSetting.AXIS_Y] != 0f ? ToolSetting.VIEW_CAMERA_VERTICAL_LEAN : 0f;

        direction.set(
                -axis[EngineSetting.AXIS_X], -axis[EngineSetting.AXIS_Y],
                -axis[EngineSetting.AXIS_Z] - lean).normalize();
        this.snapped = snapped || !orthographic;
        this.orthographic = true;
    }

    private void leaveSnap() {

        if (!snapped)
            return;

        this.snapped = false;
        this.orthographic = false;
    }

    public void toggleOrthographic() {

        this.orthographic = !orthographic;
        this.snapped = false;
    }

    public void centre() {
        pan.set(0f, 0f, 0f);
    }

    public void frame(Vector3 middle, float radii) {

        pan.set(middle);
        this.distance = Math.clamp(
                radii * ToolSetting.VIEW_CAMERA_DISTANCE_DEFAULT,
                ToolSetting.VIEW_CAMERA_DISTANCE_MIN, ToolSetting.VIEW_CAMERA_DISTANCE_MAX);
    }

    public void setDistance(float distance) {
        this.distance = distance;
    }

    // Plane \\

    public void setPlane(double x, double z, double blocksPerPixel) {

        this.planeX = x;
        this.planeZ = z;
        this.planeBlocksPerPixel = blocksPerPixel;
    }

    public boolean isPlaneMovedFrom(double x, double z, double blocksPerPixel) {
        return hasPlane() && (planeX != x || planeZ != z || planeBlocksPerPixel != blocksPerPixel);
    }

    public void copy(ViewCameraStateStruct viewCameraStateStruct) {

        direction.set(viewCameraStateStruct.direction);
        pan.set(viewCameraStateStruct.pan);
        this.distance = viewCameraStateStruct.distance;
        this.orthographic = viewCameraStateStruct.orthographic;
        this.snapped = viewCameraStateStruct.snapped;
        this.planeX = viewCameraStateStruct.planeX;
        this.planeZ = viewCameraStateStruct.planeZ;
        this.planeBlocksPerPixel = viewCameraStateStruct.planeBlocksPerPixel;
    }

    // Accessible \\

    public Vector3 getDirection() {
        return direction;
    }

    public Vector3 getPan() {
        return pan;
    }

    public float getDistance() {
        return distance;
    }

    public boolean isOrthographic() {
        return orthographic;
    }

    public boolean hasPlane() {
        return planeBlocksPerPixel > 0.0;
    }

    public double getPlaneX() {
        return planeX;
    }

    public double getPlaneZ() {
        return planeZ;
    }

    public double getPlaneBlocksPerPixel() {
        return planeBlocksPerPixel;
    }
}

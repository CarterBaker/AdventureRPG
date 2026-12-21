package editor.bootstrap.toolpipeline.tool;

import editor.bootstrap.toolpipeline.ToolSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;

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
     * plane other than it last left it takes the view handed to it.
     */

    // Orbit
    private final Vector3 direction;
    private final Vector3 pan;
    private float distance;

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

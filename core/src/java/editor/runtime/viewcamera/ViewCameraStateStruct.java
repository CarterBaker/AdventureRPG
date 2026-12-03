package editor.runtime.viewcamera;

import editor.runtime.EditorSetting;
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

    // Plane — a flat view's middle in blocks, its blocks to a window pixel, none until a flat view sets it
    private double planeX;
    private double planeZ;
    private double planeBlocksPerPixel;

    // Constructor \\

    public ViewCameraStateStruct() {

        // Orbit
        this.direction = new Vector3();
        this.pan = new Vector3();
        this.distance = EditorSetting.VIEW_CAMERA_DISTANCE_DEFAULT;
    }

    // Orbit \\

    // The view faced along a direction, kept at unit length
    public void aim(Vector3 facing) {
        direction.set(facing).normalize();
    }

    public void setDistance(float distance) {
        this.distance = distance;
    }

    // Plane \\

    // A flat view's middle and zoom set, for every view sharing it to take
    public void setPlane(double x, double z, double blocksPerPixel) {
        this.planeX = x;
        this.planeZ = z;
        this.planeBlocksPerPixel = blocksPerPixel;
    }

    // True while the plane holds a view other than the one given, so it was handed over since
    public boolean isPlaneMovedFrom(double x, double z, double blocksPerPixel) {
        return hasPlane() && (planeX != x || planeZ != z || planeBlocksPerPixel != blocksPerPixel);
    }

    // This view made the same as another
    public void copy(ViewCameraStateStruct source) {
        direction.set(source.direction);
        pan.set(source.pan);
        this.distance = source.distance;
        this.planeX = source.planeX;
        this.planeZ = source.planeZ;
        this.planeBlocksPerPixel = source.planeBlocksPerPixel;
    }

    // Accessible \\

    // The way the view faces, in model space
    public Vector3 getDirection() {
        return direction;
    }

    // How far the point the view turns about is slid from the middle of what is shown, in model blocks
    public Vector3 getPan() {
        return pan;
    }

    // How far the camera stands off, in bounding radii of what is shown
    public float getDistance() {
        return distance;
    }

    // True once a flat view has set the plane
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

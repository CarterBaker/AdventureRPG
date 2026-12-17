package application.bootstrap.geometrypipeline.subvoxel;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class SubVoxelHitStruct extends StructPackage {

    /*
     * Result of one ray cast into a sub-voxel model: the cube or wall struck,
     * the empty cell a new cube would go in, and the wall a new wall would
     * become. A struck wall keeps its axis, and its position's coordinate on
     * that axis is its plane. Reused in place by its owner, it also carries
     * the cast's per-axis scratch so a cast allocates nothing.
     */

    // Target
    private boolean hasTarget;
    private boolean targetWall;
    private int targetAxis;
    private int targetX;
    private int targetY;
    private int targetZ;

    // Placement
    private boolean hasPlacement;
    private int placeX;
    private int placeY;
    private int placeZ;

    // Wall Placement
    private boolean hasWallPlacement;
    private int wallPlaceAxis;
    private int wallPlaceX;
    private int wallPlaceY;
    private int wallPlaceZ;

    // Scratch
    private final float[] rayOrigin;
    private final float[] rayDirection;
    private final float[] rayBounds;
    private final int[] size;
    private final int[] cell;
    private final int[] step;
    private final int[] previous;
    private final float[] tMax;
    private final float[] tDelta;

    // Constructor \\

    public SubVoxelHitStruct() {

        // Scratch
        this.rayOrigin = new float[EngineSetting.AXIS_COUNT];
        this.rayDirection = new float[EngineSetting.AXIS_COUNT];
        this.rayBounds = new float[EngineSetting.AXIS_COUNT];
        this.size = new int[EngineSetting.AXIS_COUNT];
        this.cell = new int[EngineSetting.AXIS_COUNT];
        this.step = new int[EngineSetting.AXIS_COUNT];
        this.previous = new int[EngineSetting.AXIS_COUNT];
        this.tMax = new float[EngineSetting.AXIS_COUNT];
        this.tDelta = new float[EngineSetting.AXIS_COUNT];
    }

    // Management \\

    public void clear() {

        this.hasTarget = false;
        this.targetWall = false;
        this.hasPlacement = false;
        this.hasWallPlacement = false;
    }

    public void setTarget(int x, int y, int z) {

        this.hasTarget = true;
        this.targetWall = false;
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
    }

    public void setWallTarget(int axis, int x, int y, int z) {

        this.hasTarget = true;
        this.targetWall = true;
        this.targetAxis = axis;
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
    }

    public void setPlacement(int x, int y, int z) {

        this.hasPlacement = true;
        this.placeX = x;
        this.placeY = y;
        this.placeZ = z;
    }

    public void setWallPlacement(int axis, int x, int y, int z) {

        this.hasWallPlacement = true;
        this.wallPlaceAxis = axis;
        this.wallPlaceX = x;
        this.wallPlaceY = y;
        this.wallPlaceZ = z;
    }

    // Accessible \\

    public boolean hasHit() {
        return hasTarget || hasPlacement;
    }

    public boolean hasTarget() {
        return hasTarget;
    }

    public boolean isTargetWall() {
        return targetWall;
    }

    public int getTargetAxis() {
        return targetAxis;
    }

    public int getTargetX() {
        return targetX;
    }

    public int getTargetY() {
        return targetY;
    }

    public int getTargetZ() {
        return targetZ;
    }

    public boolean hasPlacement() {
        return hasPlacement;
    }

    public int getPlaceX() {
        return placeX;
    }

    public int getPlaceY() {
        return placeY;
    }

    public int getPlaceZ() {
        return placeZ;
    }

    public boolean hasWallPlacement() {
        return hasWallPlacement;
    }

    public int getWallPlaceAxis() {
        return wallPlaceAxis;
    }

    public int getWallPlaceX() {
        return wallPlaceX;
    }

    public int getWallPlaceY() {
        return wallPlaceY;
    }

    public int getWallPlaceZ() {
        return wallPlaceZ;
    }

    public float[] getRayOrigin() {
        return rayOrigin;
    }

    public float[] getRayDirection() {
        return rayDirection;
    }

    public float[] getRayBounds() {
        return rayBounds;
    }

    public int[] getSize() {
        return size;
    }

    public int[] getCell() {
        return cell;
    }

    public int[] getStep() {
        return step;
    }

    public int[] getPrevious() {
        return previous;
    }

    public float[] getTMax() {
        return tMax;
    }

    public float[] getTDelta() {
        return tDelta;
    }
}

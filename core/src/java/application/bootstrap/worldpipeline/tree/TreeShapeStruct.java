package application.bootstrap.worldpipeline.tree;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class TreeShapeStruct extends StructPackage {

    /*
     * What of one tree stands at one moment, in blocks from the centre of its
     * root: every living segment grown to its age and cut where an axe severed
     * it, each with the stretch of its skeleton segment it covers, the block
     * nodes those segments lay out, every living leaf cluster,
     * whether it carries the accent and the seed its look is rolled from, every notch struck into it, and the
     * box around all of it. A cut end is flat, so a stump and the log felled
     * from it meet face to face. Immutable — a change makes a new shape — so
     * chunk builds on any thread read it without a lock.
     */

    // Species
    private final TreeHandle treeHandle;
    private final long seed;

    // Segments
    private final int segmentCount;
    private final float[] startX;
    private final float[] startY;
    private final float[] startZ;
    private final float[] endX;
    private final float[] endY;
    private final float[] endZ;
    private final float[] startRadius;
    private final float[] endRadius;
    private final int[] sourceSegment;
    private final float[] sourceStart;
    private final float[] sourceEnd;
    private final int[] depth;
    private final boolean[] cutStart;
    private final boolean[] cutEnd;

    // Nodes
    private final TreeNodeStruct treeNodeStruct;

    // Leaves
    private final int leafCount;
    private final float[] leafX;
    private final float[] leafY;
    private final float[] leafZ;
    private final float[] leafRadiusH;
    private final float[] leafRadiusV;
    private final boolean[] leafAccent;
    private final float[] leafSeed;
    private final int[] leafSource;

    // Notches
    private final TreeCarveStruct[] carves;

    // Bounds
    private final float minX;
    private final float minY;
    private final float minZ;
    private final float maxX;
    private final float maxY;
    private final float maxZ;

    // Constructor \\

    public TreeShapeStruct(
            TreeHandle treeHandle,
            long seed,
            int segmentCount,
            float[] startX,
            float[] startY,
            float[] startZ,
            float[] endX,
            float[] endY,
            float[] endZ,
            float[] startRadius,
            float[] endRadius,
            int[] sourceSegment,
            float[] sourceStart,
            float[] sourceEnd,
            int[] depth,
            boolean[] cutStart,
            boolean[] cutEnd,
            TreeNodeStruct treeNodeStruct,
            int leafCount,
            float[] leafX,
            float[] leafY,
            float[] leafZ,
            float[] leafRadiusH,
            float[] leafRadiusV,
            boolean[] leafAccent,
            float[] leafSeed,
            int[] leafSource,
            TreeCarveStruct[] carves) {

        // Species
        this.treeHandle = treeHandle;
        this.seed = seed;

        // Segments
        this.segmentCount = segmentCount;
        this.startX = startX;
        this.startY = startY;
        this.startZ = startZ;
        this.endX = endX;
        this.endY = endY;
        this.endZ = endZ;
        this.startRadius = startRadius;
        this.endRadius = endRadius;
        this.sourceSegment = sourceSegment;
        this.sourceStart = sourceStart;
        this.sourceEnd = sourceEnd;
        this.depth = depth;
        this.cutStart = cutStart;
        this.cutEnd = cutEnd;

        // Nodes
        this.treeNodeStruct = treeNodeStruct;

        // Leaves
        this.leafCount = leafCount;
        this.leafX = leafX;
        this.leafY = leafY;
        this.leafZ = leafZ;
        this.leafRadiusH = leafRadiusH;
        this.leafRadiusV = leafRadiusV;
        this.leafAccent = leafAccent;
        this.leafSeed = leafSeed;
        this.leafSource = leafSource;

        // Notches
        this.carves = carves;

        // Bounds
        float[] bounds = measureBounds();

        this.minX = bounds[EngineSetting.BOX_MIN_X];
        this.minY = bounds[EngineSetting.BOX_MIN_Y];
        this.minZ = bounds[EngineSetting.BOX_MIN_Z];
        this.maxX = bounds[EngineSetting.BOX_MAX_X];
        this.maxY = bounds[EngineSetting.BOX_MAX_Y];
        this.maxZ = bounds[EngineSetting.BOX_MAX_Z];
    }

    public TreeShapeStruct withCarves(TreeCarveStruct[] newCarves) {
        return new TreeShapeStruct(
                treeHandle, seed,
                segmentCount, startX, startY, startZ, endX, endY, endZ, startRadius, endRadius,
                sourceSegment, sourceStart, sourceEnd, depth, cutStart, cutEnd, treeNodeStruct,
                leafCount, leafX, leafY, leafZ, leafRadiusH, leafRadiusV, leafAccent, leafSeed, leafSource,
                newCarves);
    }

    // Bounds \\

    private float[] measureBounds() {

        float[] bounds = {
                Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE,
                -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE };

        for (int node = 0; node < treeNodeStruct.getCount(); node++) {

            float half = Math.max(treeNodeStruct.getRadius(node),
                    EngineSetting.SUB_VOXEL_RESOLUTION / EngineSetting.HALVES_PER_WHOLE)
                    / (float) EngineSetting.SUB_VOXEL_RESOLUTION;

            include(bounds, treeNodeStruct.getX(node), treeNodeStruct.getY(node) + EngineSetting.CELL_CENTER_OFFSET,
                    treeNodeStruct.getZ(node), half, half);
        }

        for (int i = 0; i < leafCount; i++)
            include(bounds, leafX[i], leafY[i], leafZ[i], leafRadiusH[i], leafRadiusV[i]);

        if (treeNodeStruct.isEmpty() && leafCount == 0)
            return new float[EngineSetting.BOX_INT_STRIDE];

        return bounds;
    }

    private void include(float[] bounds, float x, float y, float z, float radiusH, float radiusV) {

        bounds[EngineSetting.BOX_MIN_X] = Math.min(bounds[EngineSetting.BOX_MIN_X], x - radiusH);
        bounds[EngineSetting.BOX_MIN_Y] = Math.min(bounds[EngineSetting.BOX_MIN_Y], y - radiusV);
        bounds[EngineSetting.BOX_MIN_Z] = Math.min(bounds[EngineSetting.BOX_MIN_Z], z - radiusH);
        bounds[EngineSetting.BOX_MAX_X] = Math.max(bounds[EngineSetting.BOX_MAX_X], x + radiusH);
        bounds[EngineSetting.BOX_MAX_Y] = Math.max(bounds[EngineSetting.BOX_MAX_Y], y + radiusV);
        bounds[EngineSetting.BOX_MAX_Z] = Math.max(bounds[EngineSetting.BOX_MAX_Z], z + radiusH);
    }

    // Accessible \\

    public TreeHandle getTreeHandle() {
        return treeHandle;
    }

    public long getSeed() {
        return seed;
    }

    public boolean isEmpty() {
        return treeNodeStruct.isEmpty() && leafCount == 0;
    }

    public int getSegmentCount() {
        return segmentCount;
    }

    public float getStartX(int segment) {
        return startX[segment];
    }

    public float getStartY(int segment) {
        return startY[segment];
    }

    public float getStartZ(int segment) {
        return startZ[segment];
    }

    public float getEndX(int segment) {
        return endX[segment];
    }

    public float getEndY(int segment) {
        return endY[segment];
    }

    public float getEndZ(int segment) {
        return endZ[segment];
    }

    public float getStartRadius(int segment) {
        return startRadius[segment];
    }

    public float getEndRadius(int segment) {
        return endRadius[segment];
    }

    public int getSourceSegment(int segment) {
        return sourceSegment[segment];
    }

    public float getSourceStart(int segment) {
        return sourceStart[segment];
    }

    public float getSourceEnd(int segment) {
        return sourceEnd[segment];
    }

    public int getDepth(int segment) {
        return depth[segment];
    }

    public boolean isCutStart(int segment) {
        return cutStart[segment];
    }

    public boolean isCutEnd(int segment) {
        return cutEnd[segment];
    }

    public TreeNodeStruct getNodes() {
        return treeNodeStruct;
    }

    public int getLeafCount() {
        return leafCount;
    }

    public float getLeafX(int leaf) {
        return leafX[leaf];
    }

    public float getLeafY(int leaf) {
        return leafY[leaf];
    }

    public float getLeafZ(int leaf) {
        return leafZ[leaf];
    }

    public float getLeafRadiusH(int leaf) {
        return leafRadiusH[leaf];
    }

    public float getLeafRadiusV(int leaf) {
        return leafRadiusV[leaf];
    }

    public boolean isLeafAccent(int leaf) {
        return leafAccent[leaf];
    }

    public float getLeafSeed(int leaf) {
        return leafSeed[leaf];
    }

    public int getLeafSource(int leaf) {
        return leafSource[leaf];
    }

    public TreeCarveStruct[] getCarves() {
        return carves;
    }

    public float getMinX() {
        return minX;
    }

    public float getMinY() {
        return minY;
    }

    public float getMinZ() {
        return minZ;
    }

    public float getMaxX() {
        return maxX;
    }

    public float getMaxY() {
        return maxY;
    }

    public float getMaxZ() {
        return maxZ;
    }
}

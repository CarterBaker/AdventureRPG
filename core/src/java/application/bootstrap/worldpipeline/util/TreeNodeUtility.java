package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeNodeStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class TreeNodeUtility extends EngineUtility {

    /*
     * Lays the segments of a tree shape out as block nodes. Each segment walks
     * the blocks its axis passes through, one face at a time, so every step
     * joins two face-adjacent blocks and a branch at any angle becomes a
     * stair of straight runs. Each block takes the segment's radius at the
     * point nearest its centre, in whole sub-voxels; a block several segments
     * pass through keeps the thickest. A segment starts in the block its
     * parent passes through at the point it sets out from, so a fork always
     * joins its parent; should rounding set it beside the parent instead, it
     * joins the thickest node next to it. A cut end clips its block flat
     * across the segment's main axis at the exact cut.
     */

    // Layout \\

    public static TreeNodeStruct layOut(
            int segmentCount,
            float[] startX,
            float[] startY,
            float[] startZ,
            float[] endX,
            float[] endY,
            float[] endZ,
            float[] startRadius,
            float[] endRadius,
            boolean[] cutStart,
            boolean[] cutEnd) {

        TreeNodeStruct treeNodeStruct = new TreeNodeStruct();
        float[] from = new float[EngineSetting.AXIS_COUNT];
        float[] to = new float[EngineSetting.AXIS_COUNT];

        for (int segment = 0; segment < segmentCount; segment++) {

            toLattice(startX[segment], startY[segment], startZ[segment], from);
            toLattice(endX[segment], endY[segment], endZ[segment], to);

            int first = walk(treeNodeStruct, segment, from, to, startRadius[segment], endRadius[segment]);

            if (cutStart[segment])
                clipCut(treeNodeStruct, first, from, to, false);

            if (cutEnd[segment])
                clipCut(treeNodeStruct, findBlock(treeNodeStruct, to), from, to, true);
        }

        return treeNodeStruct;
    }

    // Walk \\

    private static int walk(
            TreeNodeStruct treeNodeStruct,
            int segment,
            float[] from,
            float[] to,
            float fromRadius,
            float toRadius) {

        int blockX = (int) Math.floor(from[0]);
        int blockY = (int) Math.floor(from[1]);
        int blockZ = (int) Math.floor(from[EngineSetting.AXIS_Z]);
        int endX = (int) Math.floor(to[0]);
        int endY = (int) Math.floor(to[1]);
        int endZ = (int) Math.floor(to[EngineSetting.AXIS_Z]);

        float dx = to[0] - from[0];
        float dy = to[1] - from[1];
        float dz = to[EngineSetting.AXIS_Z] - from[EngineSetting.AXIS_Z];
        float lengthSquared = dx * dx + dy * dy + dz * dz;

        int stepX = Integer.signum(endX - blockX);
        int stepY = Integer.signum(endY - blockY);
        int stepZ = Integer.signum(endZ - blockZ);
        float maxX = firstCrossing(from[0], dx, blockX, stepX);
        float maxY = firstCrossing(from[1], dy, blockY, stepY);
        float maxZ = firstCrossing(from[EngineSetting.AXIS_Z], dz, blockZ, stepZ);
        float deltaX = stepX == 0 ? Float.MAX_VALUE : Math.abs(1f / dx);
        float deltaY = stepY == 0 ? Float.MAX_VALUE : Math.abs(1f / dy);
        float deltaZ = stepZ == 0 ? Float.MAX_VALUE : Math.abs(1f / dz);

        boolean existed = treeNodeStruct.findNode(blockX, blockY, blockZ) != EngineSetting.INDEX_NOT_FOUND;
        int first = treeNodeStruct.addNode(blockX, blockY, blockZ,
                resolveRadius(from, dx, dy, dz, lengthSquared, blockX, blockY, blockZ, fromRadius, toRadius),
                segment);

        if (!existed)
            joinBeside(treeNodeStruct, first);

        int previous = first;
        int steps = Math.abs(endX - blockX) + Math.abs(endY - blockY) + Math.abs(endZ - blockZ);

        for (int step = 0; step < steps; step++) {

            boolean canX = blockX != endX;
            boolean canY = blockY != endY;
            boolean canZ = blockZ != endZ;

            if (canX && (!canY || maxX <= maxY) && (!canZ || maxX <= maxZ)) {
                blockX += stepX;
                maxX += deltaX;
            } else if (canY && (!canZ || maxY <= maxZ)) {
                blockY += stepY;
                maxY += deltaY;
            } else {
                blockZ += stepZ;
                maxZ += deltaZ;
            }

            int node = treeNodeStruct.addNode(blockX, blockY, blockZ,
                    resolveRadius(from, dx, dy, dz, lengthSquared, blockX, blockY, blockZ, fromRadius, toRadius),
                    segment);

            treeNodeStruct.connect(previous, node);
            previous = node;
        }

        return first;
    }

    private static float firstCrossing(float from, float delta, int block, int step) {

        if (step == 0)
            return Float.MAX_VALUE;

        return step > 0 ? (block + 1 - from) / delta : (from - block) / -delta;
    }

    private static int resolveRadius(
            float[] from,
            float dx,
            float dy,
            float dz,
            float lengthSquared,
            int blockX,
            int blockY,
            int blockZ,
            float fromRadius,
            float toRadius) {

        float share = lengthSquared > 0f
                ? ((blockX + EngineSetting.HALF - from[EngineSetting.AXIS_X]) * dx
                + (blockY + EngineSetting.HALF - from[EngineSetting.AXIS_Y]) * dy
                + (blockZ + EngineSetting.HALF - from[EngineSetting.AXIS_Z]) * dz)
                        / lengthSquared
                : 0f;

        share = Math.max(0f, Math.min(1f, share));

        int radius = Math.round((fromRadius + (toRadius - fromRadius) * share) * EngineSetting.SUB_VOXEL_RESOLUTION);

        return Math.max(WorldSetting.TREE_MIN_NODE_RADIUS, Math.min(WorldSetting.TREE_MAX_NODE_RADIUS, radius));
    }

    private static void joinBeside(TreeNodeStruct treeNodeStruct, int node) {

        int best = EngineSetting.INDEX_NOT_FOUND;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            for (int side = -1; side <= 1; side += EngineSetting.SIGN_STEP) {

                int neighbor = treeNodeStruct.findNode(
                        treeNodeStruct.getX(node) + (axis == EngineSetting.AXIS_X ? side : 0),
                        treeNodeStruct.getY(node) + (axis == EngineSetting.AXIS_Y ? side : 0),
                        treeNodeStruct.getZ(node) + (axis == EngineSetting.AXIS_Z ? side : 0));

                if (neighbor != EngineSetting.INDEX_NOT_FOUND
                        && (best == EngineSetting.INDEX_NOT_FOUND
                        || treeNodeStruct.getRadius(neighbor) > treeNodeStruct.getRadius(best)))
                    best = neighbor;
            }

        if (best != EngineSetting.INDEX_NOT_FOUND)
            treeNodeStruct.connect(best, node);
    }

    // Cuts \\

    private static void clipCut(TreeNodeStruct treeNodeStruct, int node, float[] from, float[] to, boolean atEnd) {

        if (node == EngineSetting.INDEX_NOT_FOUND)
            return;

        int axis = resolveMainAxis(from, to);
        float[] cut = atEnd ? to : from;
        int plane =
                Math.round((cut[axis] - treeNodeStruct.getCoordinate(node, axis)) * EngineSetting.SUB_VOXEL_RESOLUTION);
        boolean rising = to[axis] > from[axis];

        if (rising == atEnd)
            treeNodeStruct.clip(node, axis, Short.MIN_VALUE, plane);
        else
            treeNodeStruct.clip(node, axis, plane, Short.MAX_VALUE);
    }

    private static int resolveMainAxis(float[] from, float[] to) {

        float dx = Math.abs(to[0] - from[0]);
        float dy = Math.abs(to[1] - from[1]);
        float dz = Math.abs(to[EngineSetting.AXIS_Z] - from[EngineSetting.AXIS_Z]);

        if (dx >= dy && dx >= dz)
            return EngineSetting.AXIS_X;

        return dy >= dz ? EngineSetting.AXIS_Y : EngineSetting.AXIS_Z;
    }

    // Utility \\

    private static void toLattice(float x, float y, float z, float[] lattice) {

        lattice[0] = x + EngineSetting.HALF;
        lattice[1] = y;
        lattice[EngineSetting.AXIS_Z] = z + EngineSetting.HALF;
    }

    private static int findBlock(TreeNodeStruct treeNodeStruct, float[] lattice) {
        return treeNodeStruct.findNode(
                (int) Math.floor(lattice[0]),
                (int) Math.floor(lattice[1]),
                (int) Math.floor(lattice[EngineSetting.AXIS_Z]));
    }
}

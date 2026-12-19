package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeNodeStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class TreeNodeBoxUtility extends EngineUtility {

    /*
     * The boxes one node of wood is made of, the one definition both drawing
     * and collision read, in sub-voxels from the node block's corner. A node
     * no thicker than a block is a cube about the block's centre with an arm
     * out to each joined face, as thick as the thinner of the two, the way
     * Dynamic Trees shapes a branch block; a thicker node is one box its
     * radius wide that stops flush at every face it shares with another thick
     * node. An inset shrinks every outer side and an arm's sides by that many
     * sub-voxels, leaving only the faces that run on into wood at least as
     * thick, so the heartwood inside the bark stays one piece and never shows
     * where a limb narrows. A node a cut runs through is
     * clipped on its cut axis.
     */

    // Boxes \\

    public static int resolveBoxes(TreeNodeStruct treeNodeStruct, int node, int inset, int[] out) {

        int radius = treeNodeStruct.getRadius(node);

        if (radius > WorldSetting.TREE_NODE_BOX_CENTER) {

            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {
                out[axis] = isJoinedThick(treeNodeStruct, node, axis, false)
                        ? resolveInset(treeNodeStruct, node, axis, false, inset)
                        : WorldSetting.TREE_NODE_BOX_CENTER - radius + inset;
                out[axis + EngineSetting.AXIS_COUNT] = isJoinedThick(treeNodeStruct, node, axis, true)
                        ? EngineSetting.SUB_VOXEL_RESOLUTION - resolveInset(treeNodeStruct, node, axis, true, inset)
                        : WorldSetting.TREE_NODE_BOX_CENTER + radius - inset;
            }

            return keep(treeNodeStruct, node, out, 0);
        }

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {
            out[axis] = WorldSetting.TREE_NODE_BOX_CENTER - radius
                    + resolveInset(treeNodeStruct, node, axis, false, inset);
            out[axis + EngineSetting.AXIS_COUNT] = WorldSetting.TREE_NODE_BOX_CENTER + radius
                    - resolveInset(treeNodeStruct, node, axis, true, inset);
        }

        int count = keep(treeNodeStruct, node, out, 0);

        if (radius == WorldSetting.TREE_NODE_BOX_CENTER)
            return count;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            for (int side = 0; side < EngineSetting.SIGNS_PER_AXIS; side++) {

                boolean positive = side == 1;
                int neighbor = treeNodeStruct.getNeighbor(node, axis, positive);

                if (neighbor == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                int arm = Math.min(radius, treeNodeStruct.getRadius(neighbor)) - inset;
                int base = count * EngineSetting.BOX_INT_STRIDE;

                for (int other = 0; other < EngineSetting.AXIS_COUNT; other++) {
                    out[base + other] = WorldSetting.TREE_NODE_BOX_CENTER - arm;
                    out[base + other + EngineSetting.AXIS_COUNT] = WorldSetting.TREE_NODE_BOX_CENTER + arm;
                }

                out[base + axis] = positive ? WorldSetting.TREE_NODE_BOX_CENTER + radius : 0;
                out[base + axis + EngineSetting.AXIS_COUNT] = positive ? EngineSetting.SUB_VOXEL_RESOLUTION
                        : WorldSetting.TREE_NODE_BOX_CENTER - radius;

                count = keep(treeNodeStruct, node, out, count);
            }

        return count;
    }

    private static int resolveInset(TreeNodeStruct treeNodeStruct, int node, int axis, boolean positive, int inset) {

        int neighbor = treeNodeStruct.getNeighbor(node, axis, positive);

        if (neighbor != EngineSetting.INDEX_NOT_FOUND
                && treeNodeStruct.getRadius(neighbor) >= treeNodeStruct.getRadius(node))
            return 0;

        return inset;
    }

    private static boolean isJoinedThick(TreeNodeStruct treeNodeStruct, int node, int axis, boolean positive) {

        int neighbor = treeNodeStruct.getNeighbor(node, axis, positive);

        return neighbor != EngineSetting.INDEX_NOT_FOUND
                && treeNodeStruct.getRadius(neighbor) > WorldSetting.TREE_NODE_BOX_CENTER;
    }

    private static int keep(TreeNodeStruct treeNodeStruct, int node, int[] out, int count) {

        int base = count * EngineSetting.BOX_INT_STRIDE;
        int clipAxis = treeNodeStruct.getClipAxis(node);

        if (clipAxis != EngineSetting.INDEX_NOT_FOUND) {
            out[base + clipAxis] = Math.max(out[base + clipAxis], treeNodeStruct.getClipLow(node));
            out[base + clipAxis + EngineSetting.AXIS_COUNT] =
                    Math.min(out[base + clipAxis + EngineSetting.AXIS_COUNT], treeNodeStruct.getClipHigh(node));
        }

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            if (out[base + axis] >= out[base + axis + EngineSetting.AXIS_COUNT])
                return count;

        return count + 1;
    }
}

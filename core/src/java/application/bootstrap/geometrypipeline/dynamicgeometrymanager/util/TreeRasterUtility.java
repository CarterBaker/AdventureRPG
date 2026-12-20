package application.bootstrap.geometrypipeline.dynamicgeometrymanager.util;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeCarveStruct;
import application.bootstrap.worldpipeline.tree.TreeNodeStruct;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.util.TreeNodeBoxUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class TreeRasterUtility extends EngineUtility {

    /*
     * Lays the wood of one tree shape onto a sub-voxel grid inside a
     * block-aligned region, so only the stretch of tree that region needs is
     * ever filled. Every node is a handful of axis-aligned boxes, the way
     * Dynamic Trees builds a branch block, so a straight run merges into four
     * long faces; TreeNodeBoxUtility is the one definition of those boxes.
     * They are filled with bark, then again inset by the bark's depth with
     * heartwood, so only a notch or a cut ever shows the heartwood. Notches
     * are cut last, sub-voxel by sub-voxel. Leaves are never laid on the
     * grid; they are drawn as rounded clusters of their own. The grid must lie
     * block-aligned with the world, so every chunk lays down the very same
     * wood.
     */

    // Rasterize \\

    public static void rasterize(
            TreeShapeStruct treeShapeStruct,
            int rootBlockX,
            int rootBlockY,
            int rootBlockZ,
            int regionMinX,
            int regionMinY,
            int regionMinZ,
            int regionMaxX,
            int regionMaxY,
            int regionMaxZ,
            int partBase,
            SubVoxelGridStruct subVoxelGridStruct) {

        int[] region = { regionMinX, regionMinY, regionMinZ, regionMaxX, regionMaxY, regionMaxZ };
        int[] root = { rootBlockX, rootBlockY, rootBlockZ };
        int[] boxes = new int[WorldSetting.TREE_NODE_MAX_BOXES * EngineSetting.BOX_INT_STRIDE];
        int[] box = new int[EngineSetting.BOX_INT_STRIDE];
        TreeNodeStruct treeNodeStruct = treeShapeStruct.getNodes();
        int bark = partBase + WorldSetting.TREE_PART_BARK;
        int wood = partBase + WorldSetting.TREE_PART_WOOD;
        int barkDepth = treeShapeStruct.getTreeHandle().getWood().getBarkSubVoxels();

        for (int node = 0; node < treeNodeStruct.getCount(); node++)
            fillNode(treeNodeStruct, node, root, region, 0, bark, boxes, subVoxelGridStruct);

        for (int node = 0; node < treeNodeStruct.getCount(); node++)
            fillNode(treeNodeStruct, node, root, region, barkDepth, wood, boxes, subVoxelGridStruct);

        TreeCarveStruct[] carves = treeShapeStruct.getCarves();

        for (int i = 0; i < carves.length; i++)
            cutCarve(carves[i], root, region, box, subVoxelGridStruct);
    }

    // Wood \\

    private static void fillNode(
            TreeNodeStruct treeNodeStruct,
            int node,
            int[] root,
            int[] region,
            int inset,
            int part,
            int[] boxes,
            SubVoxelGridStruct subVoxelGridStruct) {

        int reach = Math.max(treeNodeStruct.getRadius(node), EngineSetting.SUB_VOXEL_CENTER);
        int originX = (root[EngineSetting.AXIS_X] + treeNodeStruct.getX(node)) * EngineSetting.SUB_VOXEL_RESOLUTION;
        int originY = (root[EngineSetting.AXIS_Y] + treeNodeStruct.getY(node)) * EngineSetting.SUB_VOXEL_RESOLUTION;
        int originZ = (root[EngineSetting.AXIS_Z] + treeNodeStruct.getZ(node)) * EngineSetting.SUB_VOXEL_RESOLUTION;

        if (originX + EngineSetting.SUB_VOXEL_CENTER + reach <= region[EngineSetting.BOX_MIN_X]
                || originX + EngineSetting.SUB_VOXEL_CENTER - reach >= region[EngineSetting.BOX_MAX_X]
                || originY + EngineSetting.SUB_VOXEL_CENTER + reach <= region[EngineSetting.BOX_MIN_Y]
                || originY + EngineSetting.SUB_VOXEL_CENTER - reach >= region[EngineSetting.BOX_MAX_Y]
                || originZ + EngineSetting.SUB_VOXEL_CENTER + reach <= region[EngineSetting.BOX_MIN_Z]
                || originZ + EngineSetting.SUB_VOXEL_CENTER - reach >= region[EngineSetting.BOX_MAX_Z])
            return;

        int count = TreeNodeBoxUtility.resolveBoxes(treeNodeStruct, node, inset, boxes);

        for (int box = 0; box < count; box++) {

            int base = box * EngineSetting.BOX_INT_STRIDE;

            subVoxelGridStruct.fillBox(
                    Math.max(region[EngineSetting.BOX_MIN_X], originX + boxes[base + EngineSetting.BOX_MIN_X]),
                    Math.max(region[EngineSetting.BOX_MIN_Y], originY + boxes[base + EngineSetting.BOX_MIN_Y]),
                    Math.max(region[EngineSetting.BOX_MIN_Z], originZ + boxes[base + EngineSetting.BOX_MIN_Z]),
                    Math.min(region[EngineSetting.BOX_MAX_X], originX + boxes[base + EngineSetting.BOX_MAX_X]),
                    Math.min(region[EngineSetting.BOX_MAX_Y], originY + boxes[base + EngineSetting.BOX_MAX_Y]),
                    Math.min(region[EngineSetting.BOX_MAX_Z], originZ + boxes[base + EngineSetting.BOX_MAX_Z]),
                    part,
                    false);
        }
    }

    // Notches \\

    private static void cutCarve(
            TreeCarveStruct treeCarveStruct,
            int[] root,
            int[] region,
            int[] box,
            SubVoxelGridStruct subVoxelGridStruct) {

        float rootX = root[EngineSetting.AXIS_X] * EngineSetting.SUB_VOXEL_RESOLUTION + EngineSetting.SUB_VOXEL_CENTER;
        float rootY = root[EngineSetting.AXIS_Y] * EngineSetting.SUB_VOXEL_RESOLUTION;
        float rootZ = root[EngineSetting.AXIS_Z] * EngineSetting.SUB_VOXEL_RESOLUTION + EngineSetting.SUB_VOXEL_CENTER;
        float reach = treeCarveStruct.getReach();

        box[EngineSetting.BOX_MIN_X] = Math.max(region[EngineSetting.BOX_MIN_X],
                (int) Math.floor(rootX + treeCarveStruct.getCenterX() - reach));
        box[EngineSetting.BOX_MIN_Y] = Math.max(region[EngineSetting.BOX_MIN_Y],
                (int) Math.floor(rootY + treeCarveStruct.getCenterY() - treeCarveStruct.getHalfHeight()));
        box[EngineSetting.BOX_MIN_Z] = Math.max(region[EngineSetting.BOX_MIN_Z],
                (int) Math.floor(rootZ + treeCarveStruct.getCenterZ() - reach));
        box[EngineSetting.BOX_MAX_X] = Math.min(region[EngineSetting.BOX_MAX_X],
                (int) Math.ceil(rootX + treeCarveStruct.getCenterX() + reach));
        box[EngineSetting.BOX_MAX_Y] = Math.min(region[EngineSetting.BOX_MAX_Y],
                (int) Math.ceil(rootY + treeCarveStruct.getCenterY() + treeCarveStruct.getHalfHeight()));
        box[EngineSetting.BOX_MAX_Z] = Math.min(region[EngineSetting.BOX_MAX_Z],
                (int) Math.ceil(rootZ + treeCarveStruct.getCenterZ() + reach));

        for (int z = box[EngineSetting.BOX_MIN_Z]; z < box[EngineSetting.BOX_MAX_Z]; z++)
            for (int y = box[EngineSetting.BOX_MIN_Y]; y < box[EngineSetting.BOX_MAX_Y]; y++)
                for (int x = box[EngineSetting.BOX_MIN_X]; x < box[EngineSetting.BOX_MAX_X]; x++)
                    if (treeCarveStruct.contains(
                            x + EngineSetting.HALF - rootX,
                            y + EngineSetting.HALF - rootY,
                            z + EngineSetting.HALF - rootZ))
                        subVoxelGridStruct.clearCell(x, y, z);
    }
}

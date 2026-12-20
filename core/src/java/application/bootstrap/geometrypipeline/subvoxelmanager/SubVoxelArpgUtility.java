package application.bootstrap.geometrypipeline.subvoxelmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelPartStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class SubVoxelArpgUtility extends EngineUtility {

    /*
     * The single definition of the sub-voxel mesh format: a mesh ARPG file whose subvoxels block holds a resolution,
     * its size in blocks when it spans more than one, and named, textured parts, each listing its cubes as inclusive
     * from and to boxes of cells and, optionally, its double-sided walls as boxes lying on one plane, grouped by the
     * axis they face along. Every model is written with its cubes and walls merged greedily into as few boxes as cover
     * them exactly, so a file holds its shape rather than every cell of it. MeshBuilder parses through here and editor
     * tools read and write through here.
     */

    // Detection \\

    static boolean hasSubVoxels(ArpgObjectStruct meshArpg) {
        return ArpgUtility.hasObject(meshArpg, GeometrySetting.MESH_KEY_SUB_VOXELS);
    }

    // Parse \\

    static SubVoxelModelStruct parse(ArpgObjectStruct meshArpg) {

        ArpgObjectStruct subVoxelArpg = ArpgUtility.validateObject(meshArpg, GeometrySetting.MESH_KEY_SUB_VOXELS);
        int resolution = ArpgUtility.validateInt(subVoxelArpg, GeometrySetting.SUB_VOXEL_KEY_RESOLUTION);

        if (resolution != EngineSetting.SUB_VOXEL_RESOLUTION)
            throwException("Sub-voxel resolution " + resolution + " does not match the engine resolution "
                    + EngineSetting.SUB_VOXEL_RESOLUTION + ".");

        ArpgArrayStruct partsArpg = ArpgUtility.validateArray(subVoxelArpg, GeometrySetting.SUB_VOXEL_KEY_PARTS);
        SubVoxelModelStruct subVoxelModelStruct = parseSize(subVoxelArpg);

        for (int i = 0; i < partsArpg.size(); i++)
            parsePart(subVoxelModelStruct, partsArpg.get(i).getAsObject());

        return subVoxelModelStruct;
    }

    private static SubVoxelModelStruct parseSize(ArpgObjectStruct subVoxelArpg) {

        if (!ArpgUtility.hasArray(subVoxelArpg, GeometrySetting.SUB_VOXEL_KEY_SIZE))
            return new SubVoxelModelStruct();

        ArpgArrayStruct sizeArpg = ArpgUtility.validateArray(subVoxelArpg, GeometrySetting.SUB_VOXEL_KEY_SIZE,
                EngineSetting.AXIS_COUNT);

        return new SubVoxelModelStruct(
                sizeArpg.get(EngineSetting.AXIS_X).getAsInt(),
                sizeArpg.get(EngineSetting.AXIS_Y).getAsInt(),
                sizeArpg.get(EngineSetting.AXIS_Z).getAsInt());
    }

    private static void parsePart(SubVoxelModelStruct subVoxelModelStruct, ArpgObjectStruct partArpg) {

        String partName = ArpgUtility.validateString(partArpg, GeometrySetting.SUB_VOXEL_KEY_NAME);
        String textureName = ArpgUtility.validateString(partArpg, GeometrySetting.SUB_VOXEL_KEY_TEXTURE);
        ArpgArrayStruct boxesArpg = ArpgUtility.validateArray(partArpg, GeometrySetting.SUB_VOXEL_KEY_BOXES);
        int partIndex = subVoxelModelStruct.addPart(new SubVoxelPartStruct(partName, textureName));
        int[] min = new int[EngineSetting.AXIS_COUNT];
        int[] max = new int[EngineSetting.AXIS_COUNT];

        for (int i = 0; i < boxesArpg.size(); i++) {

            parseBox(boxesArpg.get(i).getAsObject(), min, max);

            for (int z = min[EngineSetting.AXIS_Z]; z <= max[EngineSetting.AXIS_Z]; z++)
                for (int y = min[EngineSetting.AXIS_Y]; y <= max[EngineSetting.AXIS_Y]; y++)
                    for (int x = min[EngineSetting.AXIS_X]; x <= max[EngineSetting.AXIS_X]; x++) {

                        if (!subVoxelModelStruct.isInside(x, y, z))
                            throwException("Sub-voxel cell (" + x + ", " + y + ", " + z + ") in part '" + partName
                                    + "' lies outside the model grid.");

                        if (subVoxelModelStruct.isFilled(x, y, z))
                            throwException("Sub-voxel cell (" + x + ", " + y + ", " + z + ") in part '"
                                    + partName + "' is already owned by another cube.");

                        subVoxelModelStruct.setCell(x, y, z, partIndex);
                    }
        }

        if (ArpgUtility.hasObject(partArpg, GeometrySetting.SUB_VOXEL_KEY_WALLS))
            parseWalls(subVoxelModelStruct, partArpg.getAsObject(GeometrySetting.SUB_VOXEL_KEY_WALLS), partName,
                    partIndex);
    }

    private static void parseWalls(
            SubVoxelModelStruct subVoxelModelStruct,
            ArpgObjectStruct wallsArpg,
            String partName,
            int partIndex) {

        int[] min = new int[EngineSetting.AXIS_COUNT];
        int[] max = new int[EngineSetting.AXIS_COUNT];

        for (int axis = 0; axis < GeometrySetting.SUB_VOXEL_AXIS_COUNT; axis++) {

            String axisKey = GeometrySetting.SUB_VOXEL_WALL_AXIS_KEYS[axis];

            if (!wallsArpg.has(axisKey))
                continue;

            ArpgArrayStruct axisArpg = ArpgUtility.validateArray(wallsArpg, axisKey);

            for (int i = 0; i < axisArpg.size(); i++) {

                parseBox(axisArpg.get(i).getAsObject(), min, max);

                if (min[axis] != max[axis])
                    throwException("Sub-voxel walls facing " + axisKey + " in part '" + partName
                            + "' must lie on one plane, but span " + min[axis] + " to " + max[axis] + ".");

                for (int z = min[EngineSetting.AXIS_Z]; z <= max[EngineSetting.AXIS_Z]; z++)
                    for (int y = min[EngineSetting.AXIS_Y]; y <= max[EngineSetting.AXIS_Y]; y++)
                        for (int x = min[EngineSetting.AXIS_X]; x <= max[EngineSetting.AXIS_X]; x++)
                            addWall(subVoxelModelStruct, axis, x, y, z, partName, partIndex);
            }
        }
    }

    private static void addWall(
            SubVoxelModelStruct subVoxelModelStruct,
            int axis,
            int x,
            int y,
            int z,
            String partName,
            int partIndex) {

        String axisKey = GeometrySetting.SUB_VOXEL_WALL_AXIS_KEYS[axis];

        if (!subVoxelModelStruct.isWallInside(axis, x, y, z))
            throwException("Sub-voxel wall (" + x + ", " + y + ", " + z + ") facing " + axisKey
                    + " in part '" + partName + "' lies outside the model grid.");

        if (subVoxelModelStruct.hasWall(axis, x, y, z))
            throwException("Sub-voxel wall (" + x + ", " + y + ", " + z + ") facing " + axisKey
                    + " in part '" + partName + "' is already owned by another wall.");

        subVoxelModelStruct.setWall(axis, x, y, z, partIndex);
    }

    private static void parseBox(ArpgObjectStruct boxArpg, int[] min, int[] max) {

        ArpgArrayStruct from = ArpgUtility.validateArray(boxArpg, GeometrySetting.SUB_VOXEL_KEY_FROM,
                EngineSetting.AXIS_COUNT);
        ArpgArrayStruct to = ArpgUtility.validateArray(boxArpg, GeometrySetting.SUB_VOXEL_KEY_TO,
                EngineSetting.AXIS_COUNT);

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int first = from.get(axis).getAsInt();
            int second = to.get(axis).getAsInt();

            min[axis] = Math.min(first, second);
            max[axis] = Math.max(first, second);
        }
    }

    // Serialize \\

    static ArpgObjectStruct toMeshArpg(SubVoxelModelStruct subVoxelModelStruct) {

        ArpgObjectStruct meshArpg = new ArpgObjectStruct();

        meshArpg.addProperty(GeometrySetting.MESH_KEY_VAO, GeometrySetting.SUB_VOXEL_VAO);
        meshArpg.add(GeometrySetting.MESH_KEY_SUB_VOXELS, toSubVoxelArpg(subVoxelModelStruct));

        return meshArpg;
    }

    private static ArpgObjectStruct toSubVoxelArpg(SubVoxelModelStruct subVoxelModelStruct) {

        ArpgArrayStruct partsArpg = new ArpgArrayStruct();

        for (int partIndex = 0; partIndex < subVoxelModelStruct.getPartCount(); partIndex++)
            partsArpg.add(toPartArpg(subVoxelModelStruct, partIndex));

        ArpgObjectStruct subVoxelArpg = new ArpgObjectStruct();

        subVoxelArpg.addProperty(GeometrySetting.SUB_VOXEL_KEY_RESOLUTION, EngineSetting.SUB_VOXEL_RESOLUTION);

        if (!subVoxelModelStruct.isSingleBlock()) {

            ArpgArrayStruct sizeArpg = new ArpgArrayStruct();

            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
                sizeArpg.add(subVoxelModelStruct.getBlocks(axis));

            subVoxelArpg.add(GeometrySetting.SUB_VOXEL_KEY_SIZE, sizeArpg);
        }

        subVoxelArpg.add(GeometrySetting.SUB_VOXEL_KEY_PARTS, partsArpg);

        return subVoxelArpg;
    }

    private static ArpgObjectStruct toPartArpg(SubVoxelModelStruct subVoxelModelStruct, int partIndex) {

        int[] size = { subVoxelModelStruct.getSizeX(), subVoxelModelStruct.getSizeY(), subVoxelModelStruct.getSizeZ() };
        boolean[] members = new boolean[size[EngineSetting.AXIS_X] * size[EngineSetting.AXIS_Y]
                * size[EngineSetting.AXIS_Z]];

        for (int z = 0; z < size[EngineSetting.AXIS_Z]; z++)
            for (int y = 0; y < size[EngineSetting.AXIS_Y]; y++)
                for (int x = 0; x < size[EngineSetting.AXIS_X]; x++)
                    members[toIndex(size, x, y, z)] = subVoxelModelStruct.getCellPart(x, y, z) == partIndex;

        SubVoxelPartStruct subVoxelPartStruct = subVoxelModelStruct.getPart(partIndex);
        ArpgObjectStruct partArpg = new ArpgObjectStruct();

        partArpg.addProperty(GeometrySetting.SUB_VOXEL_KEY_NAME, subVoxelPartStruct.getPartName());
        partArpg.addProperty(GeometrySetting.SUB_VOXEL_KEY_TEXTURE, subVoxelPartStruct.getTextureName());
        partArpg.add(GeometrySetting.SUB_VOXEL_KEY_BOXES,
                toBoxesArpg(mergeBoxes(members, size, EngineSetting.INDEX_NOT_FOUND)));

        ArpgObjectStruct wallsArpg = toWallsArpg(subVoxelModelStruct, partIndex);

        if (!wallsArpg.isEmpty())
            partArpg.add(GeometrySetting.SUB_VOXEL_KEY_WALLS, wallsArpg);

        return partArpg;
    }

    private static ArpgObjectStruct toWallsArpg(SubVoxelModelStruct subVoxelModelStruct, int partIndex) {

        ArpgObjectStruct wallsArpg = new ArpgObjectStruct();

        for (int axis = 0; axis < GeometrySetting.SUB_VOXEL_AXIS_COUNT; axis++) {

            int[] size = { subVoxelModelStruct.getSizeX(), subVoxelModelStruct.getSizeY(),
                    subVoxelModelStruct.getSizeZ() };

            size[axis]++;

            boolean[] members = new boolean[size[EngineSetting.AXIS_X] * size[EngineSetting.AXIS_Y]
                    * size[EngineSetting.AXIS_Z]];
            boolean any = false;

            for (int z = 0; z < size[EngineSetting.AXIS_Z]; z++)
                for (int y = 0; y < size[EngineSetting.AXIS_Y]; y++)
                    for (int x = 0; x < size[EngineSetting.AXIS_X]; x++) {

                        boolean member = subVoxelModelStruct.getWallPart(axis, x, y, z) == partIndex;

                        members[toIndex(size, x, y, z)] = member;
                        any |= member;
                    }

            if (any)
                wallsArpg.add(GeometrySetting.SUB_VOXEL_WALL_AXIS_KEYS[axis],
                        toBoxesArpg(mergeBoxes(members, size, axis)));
        }

        return wallsArpg;
    }

    private static ArpgArrayStruct toBoxesArpg(IntArrayList boxes) {

        ArpgArrayStruct boxesArpg = new ArpgArrayStruct();

        for (int box = 0; box < boxes.size(); box += EngineSetting.BOX_INT_STRIDE) {

            ArpgArrayStruct from = new ArpgArrayStruct();
            ArpgArrayStruct to = new ArpgArrayStruct();

            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {
                from.add(boxes.getInt(box + EngineSetting.BOX_MIN_X + axis));
                to.add(boxes.getInt(box + EngineSetting.BOX_MAX_X + axis));
            }

            ArpgObjectStruct boxArpg = new ArpgObjectStruct();

            boxArpg.add(GeometrySetting.SUB_VOXEL_KEY_FROM, from);
            boxArpg.add(GeometrySetting.SUB_VOXEL_KEY_TO, to);
            boxesArpg.add(boxArpg);
        }

        return boxesArpg;
    }

    // Merge \\

    private static IntArrayList mergeBoxes(boolean[] members, int[] size, int lockedAxis) {

        IntArrayList boxes = new IntArrayList();
        boolean[] covered = new boolean[members.length];
        int[] min = new int[EngineSetting.AXIS_COUNT];
        int[] max = new int[EngineSetting.AXIS_COUNT];

        for (int z = 0; z < size[EngineSetting.AXIS_Z]; z++)
            for (int y = 0; y < size[EngineSetting.AXIS_Y]; y++)
                for (int x = 0; x < size[EngineSetting.AXIS_X]; x++) {

                    int index = toIndex(size, x, y, z);

                    if (!members[index] || covered[index])
                        continue;

                    min[EngineSetting.AXIS_X] = x;
                    min[EngineSetting.AXIS_Y] = y;
                    min[EngineSetting.AXIS_Z] = z;
                    max[EngineSetting.AXIS_X] = x;
                    max[EngineSetting.AXIS_Y] = y;
                    max[EngineSetting.AXIS_Z] = z;

                    for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
                        while (axis != lockedAxis && canGrow(members, covered, size, min, max, axis))
                            max[axis]++;

                    cover(covered, size, min, max);

                    for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
                        boxes.add(min[axis]);

                    for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
                        boxes.add(max[axis]);
                }

        return boxes;
    }

    private static boolean canGrow(
            boolean[] members,
            boolean[] covered,
            int[] size,
            int[] min,
            int[] max,
            int axis) {

        int layer = max[axis] + 1;

        if (layer >= size[axis])
            return false;

        int[] cell = new int[EngineSetting.AXIS_COUNT];

        for (int z = min[EngineSetting.AXIS_Z]; z <= max[EngineSetting.AXIS_Z]; z++)
            for (int y = min[EngineSetting.AXIS_Y]; y <= max[EngineSetting.AXIS_Y]; y++)
                for (int x = min[EngineSetting.AXIS_X]; x <= max[EngineSetting.AXIS_X]; x++) {

                    cell[EngineSetting.AXIS_X] = x;
                    cell[EngineSetting.AXIS_Y] = y;
                    cell[EngineSetting.AXIS_Z] = z;
                    cell[axis] = layer;

                    int index = toIndex(size, cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                            cell[EngineSetting.AXIS_Z]);

                    if (!members[index] || covered[index])
                        return false;
                }

        return true;
    }

    private static void cover(boolean[] covered, int[] size, int[] min, int[] max) {
        for (int z = min[EngineSetting.AXIS_Z]; z <= max[EngineSetting.AXIS_Z]; z++)
            for (int y = min[EngineSetting.AXIS_Y]; y <= max[EngineSetting.AXIS_Y]; y++)
                for (int x = min[EngineSetting.AXIS_X]; x <= max[EngineSetting.AXIS_X]; x++)
                    covered[toIndex(size, x, y, z)] = true;
    }

    // Utility \\

    private static int toIndex(int[] size, int x, int y, int z) {
        return x + size[EngineSetting.AXIS_X] * (y + size[EngineSetting.AXIS_Y] * z);
    }
}

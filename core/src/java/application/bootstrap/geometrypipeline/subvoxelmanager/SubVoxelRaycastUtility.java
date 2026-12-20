package application.bootstrap.geometrypipeline.subvoxelmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelHitStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.vectors.Vector3;

class SubVoxelRaycastUtility extends EngineUtility {

    /*
     * Walks a block-space ray through a model's sub-voxel grid, cell by cell, checking each plane it crosses for a
     * wall. The first filled cell or wall is the target and the cell before it the placement; a ray leaving through
     * the floor places onto the floor cell it left from. A new wall covers the placement cell's struck face, or stands
     * on that face's nearest edge when the ray lands within SUB_VOXEL_WALL_EDGE_SNAP of it. Every per-axis value lives
     * in the hit struct's scratch, so a cast allocates nothing.
     */

    // Raycast \\

    static boolean raycast(
            SubVoxelModelStruct subVoxelModelStruct,
            Vector3 origin,
            Vector3 direction,
            SubVoxelHitStruct subVoxelHitStruct) {

        subVoxelHitStruct.clear();

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        float[] rayOrigin = subVoxelHitStruct.getRayOrigin();
        float[] rayDirection = subVoxelHitStruct.getRayDirection();
        float[] rayBounds = subVoxelHitStruct.getRayBounds();

        rayOrigin[EngineSetting.AXIS_X] = origin.x * resolution;
        rayOrigin[EngineSetting.AXIS_Y] = origin.y * resolution;
        rayOrigin[EngineSetting.AXIS_Z] = origin.z * resolution;
        rayDirection[EngineSetting.AXIS_X] = direction.x;
        rayDirection[EngineSetting.AXIS_Y] = direction.y;
        rayDirection[EngineSetting.AXIS_Z] = direction.z;
        rayBounds[EngineSetting.AXIS_X] = subVoxelModelStruct.getSizeX();
        rayBounds[EngineSetting.AXIS_Y] = subVoxelModelStruct.getSizeY();
        rayBounds[EngineSetting.AXIS_Z] = subVoxelModelStruct.getSizeZ();

        float tEnter = 0f;
        float tExit = Float.MAX_VALUE;
        int entryAxis = EngineSetting.INDEX_NOT_FOUND;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            if (rayDirection[axis] == 0f) {

                if (rayOrigin[axis] < 0f || rayOrigin[axis] > rayBounds[axis])
                    return false;

                continue;
            }

            float t0 = -rayOrigin[axis] / rayDirection[axis];
            float t1 = (rayBounds[axis] - rayOrigin[axis]) / rayDirection[axis];

            if (Math.min(t0, t1) > tEnter) {
                tEnter = Math.min(t0, t1);
                entryAxis = axis;
            }

            tExit = Math.min(tExit, Math.max(t0, t1));
        }

        if (tExit < tEnter)
            return false;

        return traverse(subVoxelModelStruct, tEnter, entryAxis, subVoxelHitStruct);
    }

    // Traversal \\

    private static boolean traverse(
            SubVoxelModelStruct subVoxelModelStruct,
            float tStart,
            int entryAxis,
            SubVoxelHitStruct subVoxelHitStruct) {

        float[] rayOrigin = subVoxelHitStruct.getRayOrigin();
        float[] rayDirection = subVoxelHitStruct.getRayDirection();
        int[] size = subVoxelHitStruct.getSize();
        int[] cell = subVoxelHitStruct.getCell();
        int[] step = subVoxelHitStruct.getStep();
        int[] previous = subVoxelHitStruct.getPrevious();
        float[] tMax = subVoxelHitStruct.getTMax();
        float[] tDelta = subVoxelHitStruct.getTDelta();

        size[EngineSetting.AXIS_X] = subVoxelModelStruct.getSizeX();
        size[EngineSetting.AXIS_Y] = subVoxelModelStruct.getSizeY();
        size[EngineSetting.AXIS_Z] = subVoxelModelStruct.getSizeZ();

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            float entry = rayOrigin[axis] + rayDirection[axis] * tStart;

            cell[axis] = Math.max(0, Math.min(size[axis] - 1, (int) Math.floor(entry)));
            previous[axis] = EngineSetting.INDEX_NOT_FOUND;

            if (rayDirection[axis] > 0f) {
                step[axis] = 1;
                tMax[axis] = (cell[axis] + 1 - rayOrigin[axis]) / rayDirection[axis];
                tDelta[axis] = 1f / rayDirection[axis];
            } else if (rayDirection[axis] < 0f) {
                step[axis] = -1;
                tMax[axis] = (cell[axis] - rayOrigin[axis]) / rayDirection[axis];
                tDelta[axis] = -1f / rayDirection[axis];
            } else {
                step[axis] = 0;
                tMax[axis] = Float.MAX_VALUE;
                tDelta[axis] = Float.MAX_VALUE;
            }
        }

        if (entryAxis != EngineSetting.INDEX_NOT_FOUND && hasWallOnPlane(
                subVoxelModelStruct, cell, entryAxis, step[entryAxis] > 0 ? 0 : size[entryAxis], subVoxelHitStruct))
            return true;

        int struckAxis = entryAxis;
        float tEntered = tStart;

        while (true) {

            if (subVoxelModelStruct.isFilled(
                    cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y], cell[EngineSetting.AXIS_Z])) {

                subVoxelHitStruct.setTarget(
                        cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y], cell[EngineSetting.AXIS_Z]);

                if (subVoxelModelStruct.isInside(
                        previous[EngineSetting.AXIS_X], previous[EngineSetting.AXIS_Y], previous[EngineSetting.AXIS_Z]))
                    place(subVoxelHitStruct, previous, struckAxis, tEntered);

                return true;
            }

            int axis = resolveNextAxis(tMax);
            float tCross = tMax[axis];
            int plane = step[axis] > 0 ? cell[axis] + 1 : cell[axis];

            if (hasWallOnPlane(subVoxelModelStruct, cell, axis, plane, subVoxelHitStruct)) {
                place(subVoxelHitStruct, cell, axis, tCross);
                return true;
            }

            System.arraycopy(cell, 0, previous, 0, EngineSetting.AXIS_COUNT);

            cell[axis] += step[axis];
            tMax[axis] += tDelta[axis];
            struckAxis = axis;
            tEntered = tCross;

            if (cell[axis] >= 0 && cell[axis] < size[axis])
                continue;

            if (axis == EngineSetting.AXIS_Y && step[axis] < 0) {
                place(subVoxelHitStruct, previous, axis, tCross);
                return true;
            }

            return false;
        }
    }

    private static boolean hasWallOnPlane(
            SubVoxelModelStruct subVoxelModelStruct,
            int[] cell,
            int axis,
            int plane,
            SubVoxelHitStruct subVoxelHitStruct) {

        int x = axis == EngineSetting.AXIS_X ? plane : cell[EngineSetting.AXIS_X];
        int y = axis == EngineSetting.AXIS_Y ? plane : cell[EngineSetting.AXIS_Y];
        int z = axis == EngineSetting.AXIS_Z ? plane : cell[EngineSetting.AXIS_Z];

        if (!subVoxelModelStruct.hasWall(axis, x, y, z))
            return false;

        subVoxelHitStruct.setWallTarget(axis, x, y, z);

        return true;
    }

    // Placement \\

    private static void place(SubVoxelHitStruct subVoxelHitStruct, int[] cell, int struckAxis, float t) {

        subVoxelHitStruct.setPlacement(
                cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y], cell[EngineSetting.AXIS_Z]);

        if (struckAxis == EngineSetting.INDEX_NOT_FOUND)
            return;

        float[] rayOrigin = subVoxelHitStruct.getRayOrigin();
        float[] rayDirection = subVoxelHitStruct.getRayDirection();
        int[] step = subVoxelHitStruct.getStep();
        int uAxis = (struckAxis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int vAxis = (struckAxis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;
        float u = clampUnit(rayOrigin[uAxis] + rayDirection[uAxis] * t - cell[uAxis]);
        float v = clampUnit(rayOrigin[vAxis] + rayDirection[vAxis] * t - cell[vAxis]);
        float nearest = Math.min(Math.min(u, 1f - u), Math.min(v, 1f - v));
        int wallAxis = struckAxis;
        int plane = step[struckAxis] > 0 ? cell[struckAxis] + 1 : cell[struckAxis];

        if (nearest < GeometrySetting.SUB_VOXEL_WALL_EDGE_SNAP) {

            boolean alongU = Math.min(u, 1f - u) <= Math.min(v, 1f - v);
            float edge = alongU ? u : v;

            wallAxis = alongU ? uAxis : vAxis;
            plane = cell[wallAxis] + (edge < EngineSetting.HALF ? 0 : 1);
        }

        subVoxelHitStruct.setWallPlacement(
                wallAxis,
                wallAxis == EngineSetting.AXIS_X ? plane : cell[EngineSetting.AXIS_X],
                wallAxis == EngineSetting.AXIS_Y ? plane : cell[EngineSetting.AXIS_Y],
                wallAxis == EngineSetting.AXIS_Z ? plane : cell[EngineSetting.AXIS_Z]);
    }

    // Utility \\

    private static float clampUnit(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private static int resolveNextAxis(float[] tMax) {

        if (tMax[EngineSetting.AXIS_X] < tMax[EngineSetting.AXIS_Y])
            return tMax[EngineSetting.AXIS_X] < tMax[EngineSetting.AXIS_Z] ? EngineSetting.AXIS_X
                    : EngineSetting.AXIS_Z;

        return tMax[EngineSetting.AXIS_Y] < tMax[EngineSetting.AXIS_Z] ? EngineSetting.AXIS_Y : EngineSetting.AXIS_Z;
    }
}

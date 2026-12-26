package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCastStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartControl;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class VehicleCastSystem extends SystemPackage {

    /*
     * Casts a ray against every vehicle it passes near, each in its own model grid. The ray walks the solid sub-voxels
     * cell by cell from the one it starts in, which is never a hit, and stops at the first filled one, keeping the face
     * it entered and the cell just outside it; it walks the cells inside the rough box of every cargo item the same
     * way, stopping at the first its turned shape claims, and it is tested against the bounds of every yard, every sail
     * and every door not shut where they stand now, so canvas and an open door can be reached without being solid,
     * unless the caller asks only for what is solid. A raised
     * shield stops a ray that comes at it from outside, for a caller that looks for what strikes a vehicle, and lets
     * one out from within. A door's cells stop the walk only while it is shut. The nearest
     * hit within reach wins.
     */

    // Internal
    private VehicleManager vehicleManager;
    private VehicleCargoSystem vehicleCargoSystem;

    // Settings
    private float resolution;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 originScratch;
    private Vector3 directionScratch;
    private Vector3 partOriginScratch;
    private Vector3 partDirectionScratch;

    // Transforms
    private Matrix4 partMatrix;
    private Matrix4 turnMatrix;
    private Quaternion turnScratch;

    // Ray
    private float[] rayOrigin;
    private float[] rayDirection;
    private float[] boundsMin;
    private float[] boundsMax;
    private int[] cell;
    private int[] step;
    private float[] tMax;
    private float[] tDelta;

    // Distance
    private float boxDistance;
    private float boxExitDistance;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        // Scratch
        this.offsetScratch = new Vector3();
        this.originScratch = new Vector3();
        this.directionScratch = new Vector3();
        this.partOriginScratch = new Vector3();
        this.partDirectionScratch = new Vector3();
        this.partMatrix = new Matrix4();
        this.turnMatrix = new Matrix4();
        this.turnScratch = new Quaternion();
        this.rayOrigin = new float[EngineSetting.AXIS_COUNT];
        this.rayDirection = new float[EngineSetting.AXIS_COUNT];
        this.boundsMin = new float[EngineSetting.AXIS_COUNT];
        this.boundsMax = new float[EngineSetting.AXIS_COUNT];
        this.cell = new int[EngineSetting.AXIS_COUNT];
        this.step = new int[EngineSetting.AXIS_COUNT];
        this.tMax = new float[EngineSetting.AXIS_COUNT];
        this.tDelta = new float[EngineSetting.AXIS_COUNT];
    }

    @Override
    protected void get() {

        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
    }

    // Cast \\

    void cast(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            VehicleCastStruct outVehicleCastStruct) {
        cast(null, worldHandle, chunkCoordinate, origin, direction, maxDistance, false, outVehicleCastStruct);
    }

    void castStrike(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            VehicleCastStruct outVehicleCastStruct) {
        cast(null, worldHandle, chunkCoordinate, origin, direction, maxDistance, true, outVehicleCastStruct);
    }

    void castBeyond(
            VehicleInstance ownVehicleInstance,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            VehicleCastStruct outVehicleCastStruct) {
        cast(ownVehicleInstance, ownVehicleInstance.getWorldHandle(), chunkCoordinate, origin, direction, maxDistance,
                true, outVehicleCastStruct);
    }

    private void cast(
            VehicleInstance ownVehicleInstance,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            boolean strike,
            VehicleCastStruct outVehicleCastStruct) {

        outVehicleCastStruct.clear(maxDistance);

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();

        for (int i = 0; i < vehicles.size(); i++) {

            VehicleInstance vehicleInstance = vehicles.get(i);

            if (vehicleInstance == ownVehicleInstance || vehicleInstance.getWorldHandle() != worldHandle)
                continue;

            VehicleSpaceUtility.toOffset(vehicleInstance, chunkCoordinate, origin.x, origin.y, origin.z, offsetScratch);

            boolean shielded = strike && vehicleInstance.getFlight().isShielded();

            if (!shielded && !passesNear(offsetScratch, direction, maxDistance,
                    vehicleInstance.getVehicleHandle().getBoundingRadius()))
                continue;

            VehicleSpaceUtility.offsetToModel(vehicleInstance, offsetScratch, originScratch);
            VehicleSpaceUtility.toModelDirection(vehicleInstance, direction.x, direction.y, direction.z,
                    directionScratch);

            if (shielded && castShield(vehicleInstance, outVehicleCastStruct))
                continue;

            castGrid(vehicleInstance, outVehicleCastStruct);
            castCargo(vehicleInstance, outVehicleCastStruct);

            if (!strike)
                castCanvas(vehicleInstance, outVehicleCastStruct);
        }
    }

    private boolean passesNear(Vector3 offset, Vector3 direction, float maxDistance, float radius) {

        float along = Math.max(0f, Math.min(maxDistance,
                -(offset.x * direction.x + offset.y * direction.y + offset.z * direction.z)));
        float closestX = offset.x + direction.x * along;
        float closestY = offset.y + direction.y * along;
        float closestZ = offset.z + direction.z * along;

        return closestX * closestX + closestY * closestY + closestZ * closestZ <= radius * radius;
    }

    // Shield \\

    private boolean castShield(VehicleInstance vehicleInstance, VehicleCastStruct outVehicleCastStruct) {

        VehicleFlightStruct vehicleFlightStruct = vehicleInstance.getVehicleHandle().getFlight();
        Vector3 middle = vehicleFlightStruct.getShieldMiddle();
        Vector3 reach = vehicleFlightStruct.getShieldReach();
        float originX = (originScratch.x - middle.x) / reach.x;
        float originY = (originScratch.y - middle.y) / reach.y;
        float originZ = (originScratch.z - middle.z) / reach.z;
        float directionX = directionScratch.x / reach.x;
        float directionY = directionScratch.y / reach.y;
        float directionZ = directionScratch.z / reach.z;
        float outside = originX * originX + originY * originY + originZ * originZ - 1f;
        float toward = originX * directionX + originY * directionY + originZ * directionZ;

        if (outside <= 0f || toward >= 0f)
            return false;

        float along = directionX * directionX + directionY * directionY + directionZ * directionZ;
        float root = toward * toward - along * outside;

        if (root < 0f)
            return false;

        float distance = (-toward - (float) Math.sqrt(root)) / along;

        if (distance >= outVehicleCastStruct.getDistance())
            return false;

        outVehicleCastStruct.setShield(vehicleInstance, distance);

        return true;
    }

    // Grid \\

    private void castGrid(VehicleInstance vehicleInstance, VehicleCastStruct outVehicleCastStruct) {

        SubVoxelGridStruct subVoxelGridStruct = vehicleInstance.getVehicleHandle().getSolidGrid();

        beginWalk(originScratch, directionScratch);

        while (true) {

            int axis = tMax[EngineSetting.AXIS_X] < tMax[EngineSetting.AXIS_Y]
                    ? (tMax[EngineSetting.AXIS_X] < tMax[EngineSetting.AXIS_Z] ? EngineSetting.AXIS_X
                            : EngineSetting.AXIS_Z)
                    : (tMax[EngineSetting.AXIS_Y] < tMax[EngineSetting.AXIS_Z] ? EngineSetting.AXIS_Y
                            : EngineSetting.AXIS_Z);
            float t = tMax[axis];

            if (t >= outVehicleCastStruct.getDistance())
                return;

            cell[axis] += step[axis];
            tMax[axis] += tDelta[axis];

            int part = subVoxelGridStruct.getPart(cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                    cell[EngineSetting.AXIS_Z]);

            if (part == EngineSetting.INDEX_NOT_FOUND
                    || VehicleSpaceUtility.isPartOpen(vehicleInstance,
                            vehicleInstance.getVehicleHandle().getPart(part)))
                continue;

            outVehicleCastStruct.setPart(vehicleInstance, t, part);
            writeFace(axis, outVehicleCastStruct);
            return;
        }
    }

    private void beginWalk(Vector3 origin, Vector3 direction) {

        rayOrigin[EngineSetting.AXIS_X] = origin.x * resolution;
        rayOrigin[EngineSetting.AXIS_Y] = origin.y * resolution;
        rayOrigin[EngineSetting.AXIS_Z] = origin.z * resolution;
        rayDirection[EngineSetting.AXIS_X] = direction.x * resolution;
        rayDirection[EngineSetting.AXIS_Y] = direction.y * resolution;
        rayDirection[EngineSetting.AXIS_Z] = direction.z * resolution;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            cell[axis] = (int) Math.floor(rayOrigin[axis]);
            step[axis] = rayDirection[axis] > 0f ? 1 : (rayDirection[axis] < 0f ? -1 : 0);
            tDelta[axis] = step[axis] != 0 ? Math.abs(1f / rayDirection[axis]) : Float.MAX_VALUE;

            if (step[axis] > 0)
                tMax[axis] = (cell[axis] + 1 - rayOrigin[axis]) / rayDirection[axis];
            else if (step[axis] < 0)
                tMax[axis] = (cell[axis] - rayOrigin[axis]) / rayDirection[axis];
            else
                tMax[axis] = Float.MAX_VALUE;
        }
    }

    private void writeFace(int axis, VehicleCastStruct outVehicleCastStruct) {

        int normal = -step[axis];
        Direction3Vector face = axis == EngineSetting.AXIS_X
                ? Direction3Vector.getDirectionX(normal)
                : axis == EngineSetting.AXIS_Y
                        ? Direction3Vector.getDirectionY(normal)
                        : Direction3Vector.getDirectionZ(normal);

        outVehicleCastStruct.setFace(face, cell[EngineSetting.AXIS_X] + face.x, cell[EngineSetting.AXIS_Y] + face.y,
                cell[EngineSetting.AXIS_Z] + face.z);
    }

    // Cargo \\

    private void castCargo(VehicleInstance vehicleInstance, VehicleCastStruct outVehicleCastStruct) {

        ObjectArrayList<VehicleCargoInstance> cargo = vehicleInstance.getCargo();

        for (int i = 0; i < cargo.size(); i++) {

            VehicleCargoInstance itemVehicleCargoInstance = cargo.get(i);

            boundsMin[EngineSetting.AXIS_X] = itemVehicleCargoInstance.getMinX() / resolution;
            boundsMin[EngineSetting.AXIS_Y] = itemVehicleCargoInstance.getMinY() / resolution;
            boundsMin[EngineSetting.AXIS_Z] = itemVehicleCargoInstance.getMinZ() / resolution;
            boundsMax[EngineSetting.AXIS_X] = itemVehicleCargoInstance.getMaxX() / resolution;
            boundsMax[EngineSetting.AXIS_Y] = itemVehicleCargoInstance.getMaxY() / resolution;
            boundsMax[EngineSetting.AXIS_Z] = itemVehicleCargoInstance.getMaxZ() / resolution;

            int faceAxis = castBox(originScratch, directionScratch, outVehicleCastStruct.getDistance());

            if (faceAxis != EngineSetting.INDEX_NOT_FOUND)
                walkCargo(vehicleInstance, itemVehicleCargoInstance, faceAxis, outVehicleCastStruct);
        }
    }

    private void walkCargo(
            VehicleInstance vehicleInstance,
            VehicleCargoInstance itemVehicleCargoInstance,
            int faceAxis,
            VehicleCastStruct outVehicleCastStruct) {

        rayOrigin[EngineSetting.AXIS_X] = originScratch.x * resolution;
        rayOrigin[EngineSetting.AXIS_Y] = originScratch.y * resolution;
        rayOrigin[EngineSetting.AXIS_Z] = originScratch.z * resolution;
        rayDirection[EngineSetting.AXIS_X] = directionScratch.x * resolution;
        rayDirection[EngineSetting.AXIS_Y] = directionScratch.y * resolution;
        rayDirection[EngineSetting.AXIS_Z] = directionScratch.z * resolution;

        float t = boxDistance;
        float exit = Math.min(boxExitDistance, outVehicleCastStruct.getDistance());

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int min = (int) (boundsMin[axis] * resolution);
            int max = (int) (boundsMax[axis] * resolution);
            int entered = (int) Math.floor(rayOrigin[axis] + rayDirection[axis] * (t + ItemSetting.ITEM_RAY_EPSILON));

            cell[axis] = Math.max(min, Math.min(max - 1, entered));
            step[axis] = rayDirection[axis] > 0f ? 1 : (rayDirection[axis] < 0f ? -1 : 0);
            tDelta[axis] = step[axis] != 0 ? Math.abs(1f / rayDirection[axis]) : Float.MAX_VALUE;

            if (step[axis] > 0)
                tMax[axis] = (cell[axis] + 1 - rayOrigin[axis]) / rayDirection[axis];
            else if (step[axis] < 0)
                tMax[axis] = (cell[axis] - rayOrigin[axis]) / rayDirection[axis];
            else
                tMax[axis] = Float.MAX_VALUE;
        }

        while (t < exit) {

            if (vehicleCargoSystem.claimsCell(
                    itemVehicleCargoInstance, cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                    cell[EngineSetting.AXIS_Z])) {
                outVehicleCastStruct.setCargo(vehicleInstance, t, itemVehicleCargoInstance);
                writeFace(faceAxis, outVehicleCastStruct);
                return;
            }

            int axis = tMax[EngineSetting.AXIS_X] < tMax[EngineSetting.AXIS_Y]
                    ? (tMax[EngineSetting.AXIS_X] < tMax[EngineSetting.AXIS_Z] ? EngineSetting.AXIS_X
                            : EngineSetting.AXIS_Z)
                    : (tMax[EngineSetting.AXIS_Y] < tMax[EngineSetting.AXIS_Z] ? EngineSetting.AXIS_Y
                            : EngineSetting.AXIS_Z);

            t = tMax[axis];
            cell[axis] += step[axis];
            tMax[axis] += tDelta[axis];
            faceAxis = axis;
        }
    }

    // Canvas \\

    private void castCanvas(VehicleInstance vehicleInstance, VehicleCastStruct outVehicleCastStruct) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

        for (int partIndex = 0; partIndex < vehicleHandle.getPartCount(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = vehicleHandle.getPart(partIndex);

            if (vehiclePartStruct.getRole().getControl() != VehiclePartControl.HOIST
                    && !VehicleSpaceUtility.isPartOpen(vehicleInstance, vehiclePartStruct))
                continue;

            VehicleSpaceUtility.composePartMatrix(vehicleInstance, vehiclePartStruct, turnScratch, turnMatrix,
                    partMatrix).inverse();

            Matrix4 matrix4 = partMatrix;

            partOriginScratch.set(
                    matrix4.getM00() * originScratch.x + matrix4.getM01() * originScratch.y
                    + matrix4.getM02() * originScratch.z + matrix4.getM03(),
                    matrix4.getM10() * originScratch.x + matrix4.getM11() * originScratch.y
                    + matrix4.getM12() * originScratch.z + matrix4.getM13(),
                    matrix4.getM20() * originScratch.x + matrix4.getM21() * originScratch.y
                    + matrix4.getM22() * originScratch.z + matrix4.getM23());
            partDirectionScratch.set(
                    matrix4.getM00() * directionScratch.x + matrix4.getM01() * directionScratch.y
                    + matrix4.getM02() * directionScratch.z,
                    matrix4.getM10() * directionScratch.x + matrix4.getM11() * directionScratch.y
                    + matrix4.getM12() * directionScratch.z,
                    matrix4.getM20() * directionScratch.x + matrix4.getM21() * directionScratch.y
                    + matrix4.getM22() * directionScratch.z);

            boundsMin[EngineSetting.AXIS_X] = vehiclePartStruct.getMinX() / resolution;
            boundsMin[EngineSetting.AXIS_Y] = vehiclePartStruct.getMinY() / resolution;
            boundsMin[EngineSetting.AXIS_Z] = vehiclePartStruct.getMinZ() / resolution;
            boundsMax[EngineSetting.AXIS_X] = vehiclePartStruct.getMaxX() / resolution;
            boundsMax[EngineSetting.AXIS_Y] = vehiclePartStruct.getMaxY() / resolution;
            boundsMax[EngineSetting.AXIS_Z] = vehiclePartStruct.getMaxZ() / resolution;

            if (castBox(partOriginScratch, partDirectionScratch,
                    outVehicleCastStruct.getDistance()) != EngineSetting.INDEX_NOT_FOUND)
                outVehicleCastStruct.setPart(vehicleInstance, boxDistance, partIndex);
        }
    }

    // Box \\

    private int castBox(Vector3 origin, Vector3 direction, float reach) {

        float near = 0f;
        float far = reach;
        int faceAxis = EngineSetting.INDEX_NOT_FOUND;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            float start = axis == EngineSetting.AXIS_X ? origin.x : axis == EngineSetting.AXIS_Y ? origin.y : origin.z;
            float along = axis == EngineSetting.AXIS_X ? direction.x
                    : axis == EngineSetting.AXIS_Y ? direction.y : direction.z;

            if (along == 0f) {

                if (start < boundsMin[axis] || start >= boundsMax[axis])
                    return EngineSetting.INDEX_NOT_FOUND;

                continue;
            }

            float first = (boundsMin[axis] - start) / along;
            float second = (boundsMax[axis] - start) / along;
            float enter = Math.min(first, second);

            if (enter > near) {
                near = enter;
                faceAxis = axis;
            }

            far = Math.min(far, Math.max(first, second));
        }

        if (near > far || near >= reach || faceAxis == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        boxDistance = near;
        boxExitDistance = far;

        return faceAxis;
    }
}

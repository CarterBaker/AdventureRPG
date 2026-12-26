package application.bootstrap.vehiclepipeline.util;

import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleSailStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

public class VehicleSpaceUtility extends EngineUtility {

    /*
     * The one place a vehicle's frame meets the world's. A world point is a chunk and a position local to it, and its
     * offset from a vehicle is measured across the world's wrap from the vehicle's chunk to its centre of mass, in
     * world axes. Model space is the vehicle's model grid in blocks: an offset turns into it through the inverse of the
     * vehicle's rotation and shifts by its centre of mass, and comes back the other way. The rotation matrix stores its
     * columns first, so a column is a model axis seen in world axes. Moving parts are posed in model blocks here too,
     * so a part is drawn and struck exactly where it stands, and here a door that is not shut stops being solid to
     * whatever moves through it.
     */

    // Offset \\

    public static Vector3 toOffset(
            VehicleInstance vehicleInstance,
            long chunkCoordinate,
            float x,
            float y,
            float z,
            Vector3 out) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                vehicleInstance.getWorldHandle(),
                vehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                chunkCoordinate);
        Vector3 position = vehicleInstance.getWorldPositionStruct().getPosition();

        return out.set(
                Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + x - position.x,
                y - position.y,
                Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + z - position.z);
    }

    // Chunk \\

    public static long toChunkCoordinate(VehicleInstance vehicleInstance, float x, float z) {

        long chunkCoordinate = Coordinate2Long.add(
                vehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                Math.floorDiv((int) Math.floor(x), EngineSetting.CHUNK_SIZE),
                Math.floorDiv((int) Math.floor(z), EngineSetting.CHUNK_SIZE));

        return WorldWrapUtility.wrapAroundWorld(vehicleInstance.getWorldHandle(), chunkCoordinate);
    }

    public static float toChunkLocal(float coordinate) {
        return coordinate - Math.floorDiv((int) Math.floor(coordinate), EngineSetting.CHUNK_SIZE)
                * EngineSetting.CHUNK_SIZE;
    }

    // Model \\

    public static Vector3 toModel(
            VehicleInstance vehicleInstance,
            long chunkCoordinate,
            float x,
            float y,
            float z,
            Vector3 out) {

        toOffset(vehicleInstance, chunkCoordinate, x, y, z, out);

        return offsetToModel(vehicleInstance, out, out);
    }

    public static Vector3 offsetToModel(VehicleInstance vehicleInstance, Vector3 offset, Vector3 out) {

        Vector3 centerOfMass = vehicleInstance.getVehicleHandle().getHull().getCenterOfMass();
        Matrix4 matrix4 = vehicleInstance.getRotation();
        float x = offset.x;
        float y = offset.y;
        float z = offset.z;

        return out.set(
                matrix4.getM00() * x + matrix4.getM10() * y + matrix4.getM20() * z + centerOfMass.x,
                matrix4.getM01() * x + matrix4.getM11() * y + matrix4.getM21() * z + centerOfMass.y,
                matrix4.getM02() * x + matrix4.getM12() * y + matrix4.getM22() * z + centerOfMass.z);
    }

    public static Vector3 toModelDirection(VehicleInstance vehicleInstance, float x, float y, float z, Vector3 out) {

        Matrix4 matrix4 = vehicleInstance.getRotation();

        return out.set(
                matrix4.getM00() * x + matrix4.getM10() * y + matrix4.getM20() * z,
                matrix4.getM01() * x + matrix4.getM11() * y + matrix4.getM21() * z,
                matrix4.getM02() * x + matrix4.getM12() * y + matrix4.getM22() * z);
    }

    // World \\

    public static Vector3 modelToOffset(VehicleInstance vehicleInstance, float x, float y, float z, Vector3 out) {

        Vector3 centerOfMass = vehicleInstance.getVehicleHandle().getHull().getCenterOfMass();

        return toWorldDirection(vehicleInstance, x - centerOfMass.x, y - centerOfMass.y, z - centerOfMass.z, out);
    }

    public static Vector3 toWorldDirection(VehicleInstance vehicleInstance, float x, float y, float z, Vector3 out) {

        Matrix4 matrix4 = vehicleInstance.getRotation();

        return out.set(
                matrix4.getM00() * x + matrix4.getM01() * y + matrix4.getM02() * z,
                matrix4.getM10() * x + matrix4.getM11() * y + matrix4.getM12() * z,
                matrix4.getM20() * x + matrix4.getM21() * y + matrix4.getM22() * z);
    }

    // Heading \\

    public static float resolveHeading(VehicleInstance vehicleInstance) {

        Matrix4 matrix4 = vehicleInstance.getRotation();

        return (float) Math.atan2(matrix4.getM00(), matrix4.getM20());
    }

    public static float resolveUprightness(VehicleInstance vehicleInstance) {
        return vehicleInstance.getRotation().getM11();
    }

    // Parts \\

    public static Matrix4 composePartMatrix(
            VehicleInstance vehicleInstance,
            VehiclePartStruct vehiclePartStruct,
            Quaternion turnScratch,
            Matrix4 turnMatrix,
            Matrix4 out) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

        switch (vehiclePartStruct.getRole().getMotion()) {

            case BRACE -> composeBrace(vehicleInstance, vehiclePartStruct.getMastIndex(), turnScratch, turnMatrix, out);

            case FURL -> {

                VehicleSailStruct vehicleSailStruct = vehicleHandle.getSail(vehiclePartStruct.getSailIndex());
                float hoist = vehicleInstance.getSailHoist(vehiclePartStruct.getSailIndex());
                float gather = VehicleSetting.VEHICLE_SAIL_FURLED_SCALE
                        + (1f - VehicleSetting.VEHICLE_SAIL_FURLED_SCALE) * hoist;
                float head = vehicleSailStruct.getHeadY();

                composeBrace(vehicleInstance, vehiclePartStruct.getMastIndex(), turnScratch, turnMatrix, out).multiply(
                        1, 0, 0, 0,
                        0, gather, 0, head - head * gather,
                        0, 0, 1, 0,
                        0, 0, 0, 1);
            }

            case WHEEL -> composeTurn(
                    vehiclePartStruct.getPivot(),
                    vehiclePartStruct.getAxis(),
                    vehicleInstance.getRudderAngle() * VehicleSetting.VEHICLE_WHEEL_TURNS_PER_RUDDER,
                    turnScratch,
                    turnMatrix,
                    out);

            case RUDDER -> composeTurn(
                    vehiclePartStruct.getPivot(),
                    EngineSetting.AXIS_Y,
                    vehicleInstance.getRudderAngle(),
                    turnScratch,
                    turnMatrix,
                    out);

            case SWING -> composeTurn(
                    vehiclePartStruct.getPivot(),
                    vehiclePartStruct.getAxis(),
                    vehiclePartStruct.getOpenAngle() * vehicleInstance.getDoorOpening(vehiclePartStruct.getDoorIndex()),
                    turnScratch,
                    turnMatrix,
                    out);

            case LIFT -> out.set(
                    1, 0, 0, 0,
                    0, 1, 0,
                    (vehiclePartStruct.getMaxY() - vehiclePartStruct.getMinY())
                    / (float) EngineSetting.SUB_VOXEL_RESOLUTION
                            * vehicleInstance.getDoorOpening(vehiclePartStruct.getDoorIndex()),
                    0, 0, 1, 0,
                    0, 0, 0, 1);

            case HANG -> {

                int anchorIndex = vehiclePartStruct.getAnchorIndex();
                int last = (anchorIndex * VehicleSetting.VEHICLE_CABLE_POINTS + VehicleSetting.VEHICLE_CABLE_POINTS - 1)
                        * EngineSetting.AXIS_COUNT;
                float[] points = vehicleInstance.getCablePoints();
                float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

                out.set(
                        1, 0, 0,
                        points[last]
                        - (vehiclePartStruct.getMinX() + vehiclePartStruct.getMaxX()) * EngineSetting.HALF * scale,
                        0, 1, 0, points[last + 1] - vehiclePartStruct.getMaxY() * scale,
                        0, 0, 1,
                        points[last + EngineSetting.AXIS_Z]
                        - (vehiclePartStruct.getMinZ() + vehiclePartStruct.getMaxZ()) * EngineSetting.HALF * scale,
                        0, 0, 0, 1);
            }

            case WINCH -> composeTurn(
                    vehiclePartStruct.getPivot(),
                    EngineSetting.AXIS_Y,
                    vehicleInstance.getCapstanTurn(),
                    turnScratch,
                    turnMatrix,
                    out);

            case SPIN -> composeTurn(
                    vehiclePartStruct.getPivot(),
                    vehiclePartStruct.getAxis(),
                    vehicleInstance.getMotorTurn(),
                    turnScratch,
                    turnMatrix,
                    out);

            case LEG -> composeTurn(
                    vehiclePartStruct.getPivot(),
                    vehiclePartStruct.getAxis(),
                    vehiclePartStruct.getOpenAngle() * vehicleInstance.getFlight().getGearOpening(),
                    turnScratch,
                    turnMatrix,
                    out);

            case AIM -> composeAim(vehicleInstance.getFlight(), vehiclePartStruct.getPivot(), turnScratch, turnMatrix,
                    out);

            case BUBBLE -> {

                Vector3 pivot = vehiclePartStruct.getPivot();
                float raise = vehicleInstance.getFlight().getShieldRaise();

                out.set(
                        raise, 0, 0, pivot.x * (1f - raise),
                        0, raise, 0, pivot.y * (1f - raise),
                        0, 0, raise, pivot.z * (1f - raise),
                        0, 0, 0, 1);
            }

            default -> out.set(1f);
        }

        return out;
    }

    public static Matrix4 composeBrace(
            VehicleInstance vehicleInstance,
            int mastIndex,
            Quaternion turnScratch,
            Matrix4 turnMatrix,
            Matrix4 out) {
        return composeTurn(
                vehicleInstance.getVehicleHandle().getMast(mastIndex).getPivot(),
                EngineSetting.AXIS_Y,
                vehicleInstance.getBraceAngle(mastIndex),
                turnScratch,
                turnMatrix,
                out);
    }

    private static Matrix4 composeAim(
            VehicleFlightInstance vehicleFlightInstance,
            Vector3 pivot,
            Quaternion turnScratch,
            Matrix4 turnMatrix,
            Matrix4 out) {

        float halfYaw = vehicleFlightInstance.getLaserYaw() * EngineSetting.HALF;
        float halfPitch = vehicleFlightInstance.getLaserPitch() * EngineSetting.HALF;
        float cosYaw = (float) Math.cos(halfYaw);
        float sinYaw = (float) Math.sin(halfYaw);
        float cosPitch = (float) Math.cos(halfPitch);
        float sinPitch = (float) Math.sin(halfPitch);

        turnScratch.set(cosYaw * cosPitch, sinYaw * sinPitch, sinYaw * cosPitch, cosYaw * sinPitch);

        return composeTurn(pivot, turnScratch, turnMatrix, out);
    }

    private static Matrix4 composeTurn(
            Vector3 pivot,
            int axis,
            float angle,
            Quaternion turnScratch,
            Matrix4 turnMatrix,
            Matrix4 out) {

        turnScratch.setFromAxisAngle(
                axis == EngineSetting.AXIS_X ? 1f : 0f,
                axis == EngineSetting.AXIS_Y ? 1f : 0f,
                axis == EngineSetting.AXIS_Z ? 1f : 0f,
                angle);

        return composeTurn(pivot, turnScratch, turnMatrix, out);
    }

    private static Matrix4 composeTurn(Vector3 pivot, Quaternion turnScratch, Matrix4 turnMatrix, Matrix4 out) {
        return out.set(
                1, 0, 0, pivot.x,
                0, 1, 0, pivot.y,
                0, 0, 1, pivot.z,
                0, 0, 0, 1)
                .multiply(turnScratch.toMatrix(turnMatrix))
                .multiply(
                        1, 0, 0, -pivot.x,
                        0, 1, 0, -pivot.y,
                        0, 0, 1, -pivot.z,
                        0, 0, 0, 1);
    }

    // Solid \\

    public static boolean isSolid(VehicleInstance vehicleInstance, int x, int y, int z) {

        int partIndex = vehicleInstance.getVehicleHandle().getSolidGrid().getPart(x, y, z);

        return partIndex != EngineSetting.INDEX_NOT_FOUND
                && !isPartOpen(vehicleInstance, vehicleInstance.getVehicleHandle().getPart(partIndex));
    }

    public static boolean isPartOpen(VehicleInstance vehicleInstance, VehiclePartStruct vehiclePartStruct) {
        return vehiclePartStruct.isDoor() && vehicleInstance.getDoorOpening(vehiclePartStruct.getDoorIndex()) > 0f;
    }

    // Matrix \\

    public static boolean composeModelMatrix(
            VehicleInstance vehicleInstance,
            long viewerChunkCoordinate,
            int chunkRadius,
            Matrix4 out) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                vehicleInstance.getWorldHandle(),
                viewerChunkCoordinate,
                vehicleInstance.getWorldPositionStruct().getChunkCoordinate());
        int deltaX = Coordinate2Long.unpackX(delta);
        int deltaZ = Coordinate2Long.unpackY(delta);

        if (Math.abs(deltaX) > chunkRadius || Math.abs(deltaZ) > chunkRadius)
            return false;

        Vector3 position = vehicleInstance.getWorldPositionStruct().getPosition();
        Vector3 centerOfMass = vehicleInstance.getVehicleHandle().getHull().getCenterOfMass();

        out.set(
                1, 0, 0, deltaX * EngineSetting.CHUNK_SIZE + position.x,
                0, 1, 0, position.y,
                0, 0, 1, deltaZ * EngineSetting.CHUNK_SIZE + position.z,
                0, 0, 0, 1)
                .multiply(vehicleInstance.getRotation())
                .multiply(
                        1, 0, 0, -centerOfMass.x,
                        0, 1, 0, -centerOfMass.y,
                        0, 0, 1, -centerOfMass.z,
                        0, 0, 0, 1);

        return true;
    }
}

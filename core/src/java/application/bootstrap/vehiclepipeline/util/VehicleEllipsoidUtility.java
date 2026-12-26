package application.bootstrap.vehiclepipeline.util;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class VehicleEllipsoidUtility extends EngineUtility {

    /*
     * Lays a smooth ellipsoid of flat quads into a vehicle part, long along the vehicle, in rings from stern to bow:
     * the skin of an envelope full of gas and the bubble a shield raises. Every quad faces the axis it leans to most,
     * the way its texture is laid across it.
     */

    // Build \\

    public static void addEllipsoid(
            VehiclePartStruct vehiclePartStruct,
            int minX,
            int maxX,
            int middleY,
            int middleZ,
            int radiusY,
            int radiusZ) {

        int rings = VehicleSetting.VEHICLE_ELLIPSOID_RINGS;
        int segments = VehicleSetting.VEHICLE_ELLIPSOID_SEGMENTS;
        float middleX = (minX + maxX) * EngineSetting.HALF;
        float halfLength = (maxX - minX) * EngineSetting.HALF;
        float radius = Math.max(radiusY, radiusZ);

        for (int ring = 0; ring < rings; ring++) {

            double fore = Math.PI * ring / rings;
            double aft = Math.PI * (ring + 1) / rings;
            int foreX = Math.round(middleX - halfLength * (float) Math.cos(fore));
            int aftX = Math.round(middleX - halfLength * (float) Math.cos(aft));
            float foreReach = (float) Math.sin(fore);
            float aftReach = (float) Math.sin(aft);
            float along = (float) -Math.cos((fore + aft) * EngineSetting.HALF_DOUBLE) * radius
                    / Math.max(1f, halfLength);

            for (int segment = 0; segment < segments; segment++) {

                double from = EngineSetting.FULL_TURN_RADIANS_DOUBLE * segment / segments;
                double to = EngineSetting.FULL_TURN_RADIANS_DOUBLE * (segment + 1) / segments;
                float fromY = radiusY * (float) Math.cos(from);
                float fromZ = radiusZ * (float) Math.sin(from);
                float toY = radiusY * (float) Math.cos(to);
                float toZ = radiusZ * (float) Math.sin(to);
                float acrossY = (float) Math.cos((from + to) * EngineSetting.HALF_DOUBLE);
                float acrossZ = (float) Math.sin((from + to) * EngineSetting.HALF_DOUBLE);

                vehiclePartStruct.addQuad(resolveFacing(along, acrossY, acrossZ),
                        foreX, middleY + Math.round(foreReach * fromY), middleZ + Math.round(foreReach * fromZ),
                        aftX, middleY + Math.round(aftReach * fromY), middleZ + Math.round(aftReach * fromZ),
                        aftX, middleY + Math.round(aftReach * toY), middleZ + Math.round(aftReach * toZ),
                        foreX, middleY + Math.round(foreReach * toY), middleZ + Math.round(foreReach * toZ));
            }
        }
    }

    private static int resolveFacing(float x, float y, float z) {

        float absX = Math.abs(x);
        float absY = Math.abs(y);
        float absZ = Math.abs(z);

        if (absX >= absY && absX >= absZ)
            return x >= 0f ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_X : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_X;

        if (absY >= absZ)
            return y >= 0f ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_Y : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_Y;

        return z >= 0f ? GeometrySetting.SUB_VOXEL_FACE_POSITIVE_Z : GeometrySetting.SUB_VOXEL_FACE_NEGATIVE_Z;
    }
}

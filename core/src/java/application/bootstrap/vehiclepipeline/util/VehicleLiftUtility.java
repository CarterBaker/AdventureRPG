package application.bootstrap.vehiclepipeline.util;

import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VehicleLiftUtility extends EngineUtility {

    /*
     * What holds a vehicle up in the air, worked out from its parts alone, so the drafting table promises exactly what
     * the built vehicle does: the volume of gas its envelopes hold, an ellipsoid filling the box each is drawn in, the
     * push of its thrusters, by the area each nozzle opens astern, and the area its fans sweep.
     */

    // Gas \\

    public static float resolveGasVolume(ObjectArrayList<VehiclePartStruct> parts) {

        float volume = 0f;

        for (int i = 0; i < parts.size(); i++)
            if (parts.get(i).getRole() == VehiclePartRole.ENVELOPE)
                volume += resolveGasVolume(parts.get(i));

        return volume;
    }

    private static float resolveGasVolume(VehiclePartStruct envelopeVehiclePartStruct) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float length = (envelopeVehiclePartStruct.getMaxX() - envelopeVehiclePartStruct.getMinX()) * scale;
        float height = (envelopeVehiclePartStruct.getMaxY() - envelopeVehiclePartStruct.getMinY()) * scale;
        float breadth = (envelopeVehiclePartStruct.getMaxZ() - envelopeVehiclePartStruct.getMinZ()) * scale;

        return EngineSetting.ELLIPSOID_VOLUME_PER_DIAMETERS * length * height * breadth;
    }

    // Thrust \\

    public static float resolveThrust(ObjectArrayList<VehiclePartStruct> parts) {

        float thrust = 0f;

        for (int i = 0; i < parts.size(); i++)
            if (parts.get(i).getRole() == VehiclePartRole.THRUSTER)
                thrust += resolveMouth(parts.get(i)) * VehicleSetting.FLIGHT_NOZZLE_PRESSURE;

        return thrust;
    }

    public static float resolveFanArea(ObjectArrayList<VehiclePartStruct> parts) {

        float area = 0f;

        for (int i = 0; i < parts.size(); i++)
            if (parts.get(i).getRole() == VehiclePartRole.MOTOR)
                area += resolveFanArea(parts.get(i));

        return area;
    }

    public static float resolveFanArea(VehiclePartStruct motorVehiclePartStruct) {
        return resolveMouth(motorVehiclePartStruct) * EngineSetting.ELLIPSE_AREA_PER_DIAMETERS;
    }

    private static float resolveMouth(VehiclePartStruct vehiclePartStruct) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return (vehiclePartStruct.getMaxY() - vehiclePartStruct.getMinY()) * scale
                * (vehiclePartStruct.getMaxZ() - vehiclePartStruct.getMinZ()) * scale;
    }
}

package application.bootstrap.shipwrightpipeline.util;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class ShipWeightUtility extends EngineUtility {

    /*
     * What one part of a ship weighs in tonnes, for the table that floats her and the yard that builds her: every
     * box's volume at the density of what it is clad in, or the skin alone where the part is an envelope full of gas.
     */

    // Weight \\

    public static float resolveWeight(VehiclePartStruct vehiclePartStruct, float density) {

        if (vehiclePartStruct.getRole() == VehiclePartRole.ENVELOPE)
            return resolveSkinWeight(vehiclePartStruct);

        float weight = 0f;

        for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
            weight += resolveBoxVolume(vehiclePartStruct, box) * density;

        return weight;
    }

    public static float resolveMoment(VehiclePartStruct vehiclePartStruct, float density) {

        float scale = EngineSetting.HALF / EngineSetting.SUB_VOXEL_RESOLUTION;

        if (vehiclePartStruct.getRole() == VehiclePartRole.ENVELOPE)
            return resolveSkinWeight(vehiclePartStruct)
                    * (vehiclePartStruct.getMinY() + vehiclePartStruct.getMaxY()) * scale;

        float moment = 0f;

        for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
            moment += resolveBoxVolume(vehiclePartStruct, box) * density
                    * (vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y)
                    + vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y)) * scale;

        return moment;
    }

    private static float resolveBoxVolume(VehiclePartStruct vehiclePartStruct, int box) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        return (vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X)
                - vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X)) * scale
                * (vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y)
                - vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y)) * scale
                * (vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z)
                - vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z)) * scale;
    }

    private static float resolveSkinWeight(VehiclePartStruct envelopeVehiclePartStruct) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        float length = (envelopeVehiclePartStruct.getMaxX() - envelopeVehiclePartStruct.getMinX()) * scale;
        float diameter = (envelopeVehiclePartStruct.getMaxY() - envelopeVehiclePartStruct.getMinY()) * scale;

        return (float) Math.PI * length * diameter * ShipwrightSetting.SHIP_ENVELOPE_SKIN_MASS;
    }
}

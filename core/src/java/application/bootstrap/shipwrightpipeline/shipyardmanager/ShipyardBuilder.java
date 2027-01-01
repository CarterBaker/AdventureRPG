package application.bootstrap.shipwrightpipeline.shipyardmanager;

import java.io.File;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipyard.ShipyardData;
import application.bootstrap.shipwrightpipeline.shipyard.ShipyardFrame;
import application.bootstrap.shipwrightpipeline.shipyard.ShipyardHandle;
import application.bootstrap.shipwrightpipeline.shipyard.ShipyardStageStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ShipyardBuilder extends BuilderPackage {

    /*
     * Parses the order one category of vehicle is built in from its ARPG file. Every kind of part must go on in one
     * stage and no more, and the hull must have a stage for its spine and one for its ribs, so nothing a ship can be
     * drawn with is ever left over.
     */

    // Build \\

    ShipyardHandle build(File file) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        ArpgArrayStruct stagesArpg = ArpgUtility.validateArray(arpg, ShipwrightSetting.SHIPYARD_KEY_STAGES);
        ShipyardStageStruct[] stages = new ShipyardStageStruct[stagesArpg.size()];

        for (int i = 0; i < stages.length; i++)
            stages[i] = parseStage(stagesArpg.get(i).getAsObject());

        VehicleCategory category = ArpgUtility.getEnum(
                arpg, ShipwrightSetting.SHIPYARD_KEY_CATEGORY, VehicleCategory.class, VehicleCategory.SHIP);

        verifyRoles(category, stages);
        verifyFrame(category, stages, ShipyardFrame.SPINE);
        verifyFrame(category, stages, ShipyardFrame.RIBS);

        ShipyardHandle shipyardHandle = create(ShipyardHandle.class);

        shipyardHandle.constructor(new ShipyardData(category, stages));

        return shipyardHandle;
    }

    private ShipyardStageStruct parseStage(ArpgObjectStruct stageArpg) {
        return new ShipyardStageStruct(
                ArpgUtility.validateString(stageArpg, ShipwrightSetting.SHIPYARD_KEY_TITLE),
                parseRoles(stageArpg),
                ArpgUtility.getEnum(
                        stageArpg, ShipwrightSetting.SHIPYARD_KEY_FRAME, ShipyardFrame.class, ShipyardFrame.NONE),
                toSubVoxels(stageArpg, ShipwrightSetting.SHIPYARD_KEY_WIDTH, ShipwrightSetting.SHIPYARD_BONE_WIDTH),
                toSubVoxels(stageArpg, ShipwrightSetting.SHIPYARD_KEY_SPACING,
                        ShipwrightSetting.SHIPYARD_BONE_SPACING),
                ArpgUtility.getString(
                        stageArpg, ShipwrightSetting.SHIPYARD_KEY_TEXTURE,
                        CraftingSetting.BUILD_MATERIAL_TEXTURE_ANY));
    }

    private static int toSubVoxels(ArpgObjectStruct stageArpg, String key, float defaultMeters) {
        return Math.max(1, Math.round(
                ArpgUtility.getFloat(stageArpg, key, defaultMeters) * EngineSetting.SUB_VOXEL_RESOLUTION));
    }

    private static boolean[] parseRoles(ArpgObjectStruct stageArpg) {

        boolean[] roles = new boolean[VehiclePartRole.VALUES.length];

        if (!ArpgUtility.hasArray(stageArpg, ShipwrightSetting.SHIPYARD_KEY_PARTS))
            return roles;

        ArpgArrayStruct partsArpg = stageArpg.getAsArray(ShipwrightSetting.SHIPYARD_KEY_PARTS);

        for (int i = 0; i < partsArpg.size(); i++)
            roles[ArpgUtility.toEnum(partsArpg.get(i).getAsString(), VehiclePartRole.class).ordinal()] = true;

        return roles;
    }

    // Verify \\

    private void verifyRoles(VehicleCategory category, ShipyardStageStruct[] stages) {
        for (VehiclePartRole role : VehiclePartRole.VALUES) {

            int count = 0;

            for (ShipyardStageStruct shipyardStageStruct : stages)
                if (shipyardStageStruct.takes(role))
                    count++;

            if (count != 1)
                throwException("The shipyard of a " + ArpgUtility.toEnumName(category) + " fits a "
                        + ArpgUtility.toEnumName(role) + " in " + count + " of its stages.");
        }
    }

    private void verifyFrame(VehicleCategory category, ShipyardStageStruct[] stages, ShipyardFrame frame) {

        int count = 0;

        for (ShipyardStageStruct shipyardStageStruct : stages)
            if (shipyardStageStruct.getFrame() == frame)
                count++;

        if (count != 1)
            throwException("The shipyard of a " + ArpgUtility.toEnumName(category) + " puts up the "
                    + ArpgUtility.toEnumName(frame) + " in " + count + " of its stages.");
    }
}

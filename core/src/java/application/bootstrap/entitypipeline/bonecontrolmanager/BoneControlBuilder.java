package application.bootstrap.entitypipeline.bonecontrolmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.bonecontrol.BoneControlData;
import application.bootstrap.entitypipeline.bonecontrol.BoneControlDriveStruct;
import application.bootstrap.entitypipeline.bonecontrol.BoneControlHandle;
import application.bootstrap.entitypipeline.bonecontrol.BoneControlStruct;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class BoneControlBuilder extends BuilderPackage {

    /*
     * Parses a rig's controls file into a BoneControlData and wraps it in a
     * BoneControlHandle. "controls" lists each control by its "name", unique
     * in the rig, with the "group" a creator lists it under and the "drives"
     * it moves: each a bone slider by name ("slider"), driven once per
     * control, whether it rises with the control ("increase", true when left
     * out), and at most two "keys", each a place along the control and the
     * share of the slider reached there, both from 0 to 1, in ascending
     * order. Whether each slider exists is checked by the race that wears
     * the rig, once its sliders are known.
     */

    // Internal
    private BoneControlManager boneControlManager;

    // Internal \\

    @Override
    protected void get() {
        this.boneControlManager = get(BoneControlManager.class);
    }

    // Build \\

    BoneControlHandle build(ArpgObjectStruct arpg, String rigName) {

        BoneControlHandle boneControlHandle = create(BoneControlHandle.class);

        boneControlHandle.constructor(parse(arpg, rigName, boneControlManager.registerRigName(rigName)));

        return boneControlHandle;
    }

    BoneControlData parse(ArpgObjectStruct arpg, String rigName, short boneControlID) {

        ArpgArrayStruct controlsArpg = ArpgUtility.validateArray(arpg, EntitySetting.BONE_CONTROL_KEY_CONTROLS);
        BoneControlStruct[] controls = new BoneControlStruct[controlsArpg.size()];

        for (int i = 0; i < controls.length; i++) {

            controls[i] = parseControl(controlsArpg.get(i).getAsObject(), rigName);

            for (int j = 0; j < i; j++)
                if (controls[j].getControlName().equals(controls[i].getControlName()))
                    throwException("Bone control \"" + controls[i].getControlName() + "\" is listed twice for rig \""
                            + rigName + "\"");
        }

        return new BoneControlData(rigName, boneControlID, controls);
    }

    // Parse \\

    private BoneControlStruct parseControl(ArpgObjectStruct controlArpg, String rigName) {

        String controlName = ArpgUtility.validateString(controlArpg, EntitySetting.BONE_CONTROL_KEY_NAME);
        ArpgArrayStruct drivesArpg = ArpgUtility.validateArray(controlArpg, EntitySetting.BONE_CONTROL_KEY_DRIVES);
        BoneControlDriveStruct[] drives = new BoneControlDriveStruct[drivesArpg.size()];

        if (drives.length == 0)
            throwException("Bone control \"" + controlName + "\" of rig \"" + rigName + "\" drives nothing");

        for (int i = 0; i < drives.length; i++) {

            drives[i] = parseDrive(drivesArpg.get(i).getAsObject(), controlName, rigName);

            for (int j = 0; j < i; j++)
                if (drives[j].getSliderName().equals(drives[i].getSliderName()))
                    throwException("Bone control \"" + controlName + "\" of rig \"" + rigName + "\" drives slider \""
                            + drives[i].getSliderName() + "\" twice");
        }

        return new BoneControlStruct(
                controlName,
                ArpgUtility.getString(controlArpg, EntitySetting.BONE_CONTROL_KEY_GROUP,
                EntitySetting.APPEARANCE_SHAPE_GROUP_DEFAULT),
                drives);
    }

    private BoneControlDriveStruct parseDrive(ArpgObjectStruct driveArpg, String controlName, String rigName) {

        String sliderName = ArpgUtility.validateString(driveArpg, EntitySetting.BONE_CONTROL_KEY_SLIDER);
        float[] keys = parseKeys(driveArpg, controlName, sliderName, rigName);

        return new BoneControlDriveStruct(sliderName,
                ArpgUtility.getBoolean(driveArpg, EntitySetting.BONE_CONTROL_KEY_INCREASE, true), keys);
    }

    private float[] parseKeys(ArpgObjectStruct driveArpg, String controlName, String sliderName, String rigName) {

        if (!ArpgUtility.hasArray(driveArpg, EntitySetting.BONE_CONTROL_KEY_KEYS))
            return new float[0];

        ArpgArrayStruct keysArpg = driveArpg.getAsArray(EntitySetting.BONE_CONTROL_KEY_KEYS);

        if (keysArpg.size() % EntitySetting.BONE_CONTROL_KEY_FLOATS != 0
                || keysArpg.size() > EntitySetting.BONE_CONTROL_MAX_KEYS * EntitySetting.BONE_CONTROL_KEY_FLOATS)
            throwException("Bone control \"" + controlName + "\" of rig \"" + rigName + "\" gives slider \""
                    + sliderName + "\" keys that are not up to " + EntitySetting.BONE_CONTROL_MAX_KEYS
                    + " place and share pairs");

        float[] keys = new float[keysArpg.size()];

        for (int i = 0; i < keys.length; i++) {

            keys[i] = keysArpg.get(i).getAsFloat();

            boolean outside = keys[i] < 0f || keys[i] > 1f;
            boolean place = i % EntitySetting.BONE_CONTROL_KEY_FLOATS == EntitySetting.BONE_CONTROL_KEY_PLACE;
            boolean falling = place && i >= EntitySetting.BONE_CONTROL_KEY_FLOATS
                    && keys[i] <= keys[i - EntitySetting.BONE_CONTROL_KEY_FLOATS];

            if (outside || falling)
                throwException("Bone control \"" + controlName + "\" of rig \"" + rigName + "\" gives slider \""
                        + sliderName + "\" a key outside 0 to 1, or keys whose places do not rise");
        }

        return keys;
    }
}

package editor.bootstrap.stamppipeline.util;

import editor.bootstrap.stamppipeline.StampSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StampRigUtility extends EngineUtility {

    /*
     * Stateless rig work every stamp shares: a stamp's bones laid out as a rig
     * of their own, the host placeholder first at the origin and every bone
     * naming no parent under it, each bone checked to be listed once and
     * after its parent, so a stamp read from its file and one cut from a
     * character are built on the same rig.
     */

    // Accessible \\

    public static ArpgObjectStruct toRigArpg(ArpgArrayStruct bonesArpg, String sourceName) {

        ArpgObjectStruct rigArpg = new ArpgObjectStruct();
        ArpgArrayStruct rigBones = new ArpgArrayStruct();
        ArpgObjectStruct hostArpg = new ArpgObjectStruct();
        ObjectArrayList<String> names = new ObjectArrayList<>();

        ArpgObjectStruct origin = new ArpgObjectStruct();

        origin.addProperty(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_X], 0f);
        origin.addProperty(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Y], 0f);
        origin.addProperty(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Z], 0f);

        hostArpg.addProperty(StampSetting.STAMP_RIG_KEY_NAME, StampSetting.STAMP_HOST_BONE);
        hostArpg.add(StampSetting.STAMP_RIG_KEY_POSITION, origin);
        rigBones.add(hostArpg);
        names.add(StampSetting.STAMP_HOST_BONE);

        for (int i = 0; i < bonesArpg.size(); i++) {

            ArpgObjectStruct boneArpg = bonesArpg.get(i).getAsObject().deepCopy();
            String boneName = ArpgUtility.validateString(boneArpg, StampSetting.STAMP_RIG_KEY_NAME);
            String parentName = ArpgUtility.getString(boneArpg, StampSetting.STAMP_RIG_KEY_PARENT, "");

            if (names.contains(boneName))
                throwException("Stamp bone \"" + boneName + "\" is listed twice or takes the host's name. Source: "
                        + sourceName);

            if (!parentName.isEmpty() && !names.contains(parentName))
                throwException("Stamp bone \"" + boneName + "\" hangs from \"" + parentName
                        + "\", which is not listed before it. Source: " + sourceName);

            boneArpg
                    .addProperty(StampSetting.STAMP_RIG_KEY_PARENT,
                    parentName.isEmpty() ? StampSetting.STAMP_HOST_BONE : parentName);
            rigBones.add(boneArpg);
            names.add(boneName);
        }

        rigArpg.add(StampSetting.STAMP_RIG_KEY_BONES, rigBones);

        return rigArpg;
    }
}

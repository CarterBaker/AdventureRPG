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
     * naming no parent under it, first the neighbours, the body's own bones
     * the part leans on where it was cut, then the bones it brings, with its
     * IK handles, springs and colliders. Each bone is checked to be listed
     * once and after its parent, so a stamp read from its file and one cut
     * from a character are built on the same rig.
     */

    // Utility \\

    private static void appendBones(
            ArpgArrayStruct bonesArpg,
            ArpgArrayStruct rigBones,
            ObjectArrayList<String> names,
            String sourceName) {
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

            boneArpg.addProperty(
                    StampSetting.STAMP_RIG_KEY_PARENT,
                    parentName.isEmpty() ? StampSetting.STAMP_HOST_BONE : parentName);
            rigBones.add(boneArpg);
            names.add(boneName);
        }
    }

    // Accessible \\

    public static ArpgObjectStruct toRigArpg(ArpgObjectStruct stampArpg, String sourceName) {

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

        if (ArpgUtility.hasArray(stampArpg, StampSetting.STAMP_FIELD_NEIGHBOURS))
            appendBones(
                    stampArpg.getAsArray(StampSetting.STAMP_FIELD_NEIGHBOURS), rigBones, names, sourceName);

        appendBones(
                ArpgUtility.validateArray(stampArpg, StampSetting.STAMP_FIELD_BONES), rigBones, names, sourceName);
        rigArpg.add(StampSetting.STAMP_RIG_KEY_BONES, rigBones);

        for (int i = 0; i < StampSetting.STAMP_RIG_FIELDS.length; i++)
            if (ArpgUtility.hasArray(stampArpg, StampSetting.STAMP_RIG_FIELDS[i]))
                rigArpg.add(
                        StampSetting.STAMP_RIG_FIELDS[i],
                        stampArpg.getAsArray(StampSetting.STAMP_RIG_FIELDS[i]).deepCopy());

        return rigArpg;
    }

    public static String getBoneName(ArpgArrayStruct bonesArpg, int index) {
        return ArpgUtility.getString(bonesArpg.get(index).getAsObject(), StampSetting.STAMP_RIG_KEY_NAME, "");
    }

    public static boolean holdsBone(ArpgArrayStruct bonesArpg, String boneName) {

        for (int i = 0; i < bonesArpg.size(); i++)
            if (boneName.equals(getBoneName(bonesArpg, i)))
                return true;

        return false;
    }

    public static boolean isTopBone(ArpgArrayStruct bonesArpg, int index) {
        return !holdsBone(
                bonesArpg,
                ArpgUtility.getString(bonesArpg.get(index).getAsObject(), StampSetting.STAMP_RIG_KEY_PARENT, ""));
    }
}

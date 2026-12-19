package application.bootstrap.animationpipeline.util;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.animationpipeline.animation.AnimationChannel;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.curves.CurveEnds;
import engine.util.mathematics.curves.CurveKeyMode;
import engine.util.mathematics.curves.CurveStruct;

public class AnimationCurveArpgUtility extends EngineUtility {

    /*
     * The one reading and writing of a bone track in a clip's ARPG, shared by
     * the builder and every editor that keys a clip. A track is an object of
     * channels (rotation, position, scale), each an object of the axes it
     * keys (x, y, z), each a list of keys in strictly increasing time: a
     * "time" and a "value", a "mode" when it is not auto, and for an aligned
     * or free key its "in" and "out" handles, each a moment and a value from
     * the key. A track's curves are held one slot per axis of each channel,
     * null for an axis it does not key. A malformed track is refused with a
     * clear reason, catchably, so an editor can show why.
     */

    // Read \\

    public static CurveStruct[] readTrack(
            ArpgObjectStruct trackArpg,
            CurveEnds ends,
            String boneName,
            String sourceName) {

        CurveStruct[] curves = new CurveStruct[AnimationChannel.SLOT_COUNT];
        boolean keyed = false;

        for (String field : trackArpg.keySet()) {

            AnimationChannel channel = AnimationChannel.fromField(field);

            if (channel == null || !ArpgUtility.hasObject(trackArpg, field))
                throwException("Bone track \"" + boneName + "\" holds \"" + field
                        + "\", which is no channel, in " + sourceName);

            keyed |= readChannel(trackArpg.getAsObject(field), channel, ends, curves, boneName, sourceName);
        }

        if (!keyed)
            throwException("Bone track \"" + boneName + "\" keys no axis in " + sourceName);

        return curves;
    }

    private static boolean readChannel(
            ArpgObjectStruct channelArpg,
            AnimationChannel channel,
            CurveEnds ends,
            CurveStruct[] curves,
            String boneName,
            String sourceName) {

        boolean keyed = false;

        for (String axisName : channelArpg.keySet()) {

            int axis = findAxis(axisName);

            if (axis == EngineSetting.INDEX_NOT_FOUND || !ArpgUtility.hasArray(channelArpg, axisName))
                throwException("Bone track \"" + boneName + "\" keys \"" + axisName + "\" of its "
                        + channel.getField() + ", which is no axis, in " + sourceName);

            String curveName = boneName + " " + channel.getField() + " " + axisName;
            CurveStruct curveStruct = new CurveStruct(ends);

            readCurve(channelArpg.getAsArray(axisName), curveStruct, curveName, sourceName);
            curves[channel.toSlot(axis)] = curveStruct;
            keyed = true;
        }

        return keyed;
    }

    public static void readCurve(
            ArpgArrayStruct keysArpg,
            CurveStruct curveStruct,
            String curveName,
            String sourceName) {

        if (keysArpg.isEmpty())
            throwException("Curve \"" + curveName + "\" has no keys in " + sourceName);

        for (int i = 0; i < keysArpg.size(); i++)
            readKey(keysArpg.get(i).getAsObject(), curveStruct);

        if (!curveStruct.isOrdered())
            throwException("Curve \"" + curveName
                    + "\" is out of order — keys must be strictly increasing in time. Source: " + sourceName);

        curveStruct.resolveHandles();
    }

    private static void readKey(ArpgObjectStruct keyArpg, CurveStruct curveStruct) {

        float time = ArpgUtility.validateFloat(keyArpg, AnimationSetting.ANIMATION_FIELD_TIME);

        ArpgUtility.validateFloat(keyArpg, AnimationSetting.ANIMATION_FIELD_VALUE);

        double value = keyArpg.getAsValue(AnimationSetting.ANIMATION_FIELD_VALUE).getAsDouble();
        CurveKeyMode mode = ArpgUtility.getEnum(
                keyArpg, AnimationSetting.ANIMATION_FIELD_MODE, CurveKeyMode.class, CurveKeyMode.AUTO);

        if (!mode.holdsHandles()) {
            curveStruct.appendKey(time, value, mode, 0f, 0.0, 0f, 0.0);
            return;
        }

        ArpgArrayStruct in = ArpgUtility.validateArray(
                keyArpg, AnimationSetting.ANIMATION_FIELD_IN, AnimationSetting.ANIMATION_HANDLE_LENGTH);
        ArpgArrayStruct out = ArpgUtility.validateArray(
                keyArpg, AnimationSetting.ANIMATION_FIELD_OUT, AnimationSetting.ANIMATION_HANDLE_LENGTH);

        curveStruct.appendKey(
                time,
                value,
                mode,
                in.get(0).getAsFloat(),
                in.get(1).getAsDouble(),
                out.get(0).getAsFloat(),
                out.get(1).getAsDouble());
    }

    private static int findAxis(String axisName) {

        for (int i = 0; i < AnimationSetting.ANIMATION_AXIS_NAMES.length; i++)
            if (AnimationSetting.ANIMATION_AXIS_NAMES[i].equals(axisName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Write \\

    public static ArpgObjectStruct writeTrack(CurveStruct[] curves) {

        ArpgObjectStruct trackArpg = new ArpgObjectStruct();

        for (AnimationChannel channel : AnimationChannel.VALUES) {

            ArpgObjectStruct channelArpg = new ArpgObjectStruct();

            for (int axis = 0; axis < AnimationChannel.AXIS_COUNT; axis++) {

                CurveStruct curveStruct = curves[channel.toSlot(axis)];

                if (curveStruct != null && !curveStruct.isEmpty())
                    channelArpg.add(AnimationSetting.ANIMATION_AXIS_NAMES[axis], writeCurve(curveStruct));
            }

            if (!channelArpg.isEmpty())
                trackArpg.add(channel.getField(), channelArpg);
        }

        return trackArpg;
    }

    public static ArpgArrayStruct writeCurve(CurveStruct curveStruct) {

        ArpgArrayStruct keysArpg = new ArpgArrayStruct();

        for (int i = 0; i < curveStruct.size(); i++)
            keysArpg.add(writeKey(curveStruct, i));

        return keysArpg;
    }

    private static ArpgObjectStruct writeKey(CurveStruct curveStruct, int index) {

        ArpgObjectStruct keyArpg = new ArpgObjectStruct();
        CurveKeyMode mode = curveStruct.getMode(index);

        keyArpg.addProperty(AnimationSetting.ANIMATION_FIELD_TIME, curveStruct.getTime(index));
        keyArpg.addProperty(AnimationSetting.ANIMATION_FIELD_VALUE, curveStruct.getValue(index));

        if (mode != CurveKeyMode.AUTO)
            keyArpg.addProperty(AnimationSetting.ANIMATION_FIELD_MODE, ArpgUtility.toEnumName(mode));

        if (!mode.holdsHandles())
            return keyArpg;

        keyArpg.add(AnimationSetting.ANIMATION_FIELD_IN,
                writeHandle(curveStruct.getInTime(index), curveStruct.getInValue(index)));
        keyArpg.add(AnimationSetting.ANIMATION_FIELD_OUT,
                writeHandle(curveStruct.getOutTime(index), curveStruct.getOutValue(index)));

        return keyArpg;
    }

    private static ArpgArrayStruct writeHandle(float time, double value) {

        ArpgArrayStruct handleArpg = new ArpgArrayStruct();

        handleArpg.add(time);
        handleArpg.add(value);

        return handleArpg;
    }

    // Utility \\

    public static float resolveEndTime(CurveStruct[] curves) {

        float endTime = 0f;

        for (int i = 0; i < curves.length; i++)
            if (curves[i] != null && !curves[i].isEmpty())
                endTime = Math.max(endTime, curves[i].getEndTime());

        return endTime;
    }

    public static CurveEnds resolveEnds(boolean looping) {
        return looping ? CurveEnds.CYCLIC : CurveEnds.CLAMPED;
    }
}

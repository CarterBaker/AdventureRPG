package editor.bootstrap.animationeditorpipeline.animationeditormanager;

import java.util.function.Consumer;

import application.bootstrap.animationpipeline.animation.AnimationChannel;
import application.bootstrap.animationpipeline.util.AnimationCurveArpgUtility;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.animationeditorpipeline.animationdocument.AnimationDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.curves.CurveEnds;
import engine.util.mathematics.curves.CurveKeyMode;
import engine.util.mathematics.curves.CurveStruct;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AnimationEditBranch extends BranchPackage {

    /*
     * Performs every change the animation editor makes to a clip, each
     * through InfoManager so the Info Panel, the recorder's timeline and
     * keys, the preview and every tab see it at once; the recorder holds the
     * clip's one undo history, and takes each change as a step of it. A
     * bone's track keys each axis of each channel on a curve of its own
     * (AnimationCurveArpgUtility). Keying a bone at a moment keys the pose it
     * is given on every axis it already keys or that leaves its default, as
     * a DCC tool keys a bone's channels, and at least its first rotation axis
     * so the bone stays keyed; a bone's keys are the moments any of its
     * curves holds a key, so deleting or moving one acts on every curve
     * keyed there. A curve left with no key is dropped, and a track left with
     * none is removed. A bone a joined part keys is edited in that part's
     * tracks, so each part's motion stays its own within the one clip.
     * Changes that touch several bones go through as one edit, made whole on
     * a copy of the clip and then put in its place, so a clip that cannot be
     * read is refused, saying why, and never left half changed.
     */

    // Internal
    private InfoManager infoManager;
    private AnimationEditorManager animationEditorManager;

    // Scratch
    private FloatArrayList keyTimes;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.keyTimes = new FloatArrayList();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.animationEditorManager = get(AnimationEditorManager.class);
    }

    // Clip \\

    private void edit(AnimationDocumentInstance animationDocumentInstance, Consumer<ArpgObjectStruct> editor) {

        ArpgObjectStruct clip = findClip(animationDocumentInstance);

        if (clip == null)
            return;

        ArpgObjectStruct edited = clip.deepCopy().getAsObject();

        try {
            editor.accept(edited);
        } catch (InternalException e) {
            animationEditorManager.setStatusMessage(
                    AnimationEditorSetting.ANIMATION_EDITOR_MESSAGE_REFUSED + e.getMessage());
            return;
        }

        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_ANIMATIONS,
                animationDocumentInstance.getClipName(),
                animationDocumentInstance.getClipName(),
                target -> CharacterViewUtility.replaceObject(target, edited));
    }

    ArpgObjectStruct findClip(AnimationDocumentInstance animationDocumentInstance) {

        InfoEntryStruct infoEntryStruct = infoManager.findEntry(
                InfoSetting.INFO_SCHEMA_ANIMATIONS,
                animationDocumentInstance.getClipName(),
                animationDocumentInstance.getClipName());

        return infoEntryStruct != null ? infoEntryStruct.getArpg() : null;
    }

    void setLoop(AnimationDocumentInstance animationDocumentInstance, boolean loop) {
        edit(
                animationDocumentInstance,
                clip -> clip.addProperty(AnimationEditorSetting.ANIMATION_EDITOR_FIELD_LOOP, loop));
    }

    // Keys \\

    void setKeyComponent(
            AnimationDocumentInstance animationDocumentInstance,
            String boneName,
            float time,
            float[] pose,
            AnimationChannel channel,
            int axis,
            float value) {
        edit(animationDocumentInstance, clip -> editTrack(clip, boneName, curves -> {

            if (!hasKeyAt(curves, time))
                keyPose(clip, curves, time, pose);

            keyValue(clip, curves, channel.toSlot(axis), time, value);
        }));
    }

    void writeKeys(
            AnimationDocumentInstance animationDocumentInstance,
            ObjectArrayList<String> boneNames,
            float time,
            ObjectArrayList<float[]> poses) {
        edit(animationDocumentInstance, clip -> {
            for (int i = 0; i < boneNames.size(); i++) {

                float[] pose = poses.get(i);

                editTrack(clip, boneNames.get(i), curves -> keyPose(clip, curves, time, pose));
            }
        });
    }

    void deleteKey(AnimationDocumentInstance animationDocumentInstance, String boneName, float time) {
        edit(animationDocumentInstance, clip -> editTrack(clip, boneName, curves -> {
            for (int slot = 0; slot < curves.length; slot++) {

                int key = findCurveKey(curves[slot], time);

                if (key != EngineSetting.INDEX_NOT_FOUND)
                    curves[slot].removeKey(key);
            }
        }));
    }

    void setKeyTime(
            AnimationDocumentInstance animationDocumentInstance,
            String boneName,
            float fromTime,
            float toTime) {
        edit(animationDocumentInstance, clip -> editTrack(clip, boneName, curves -> {
            for (int slot = 0; slot < curves.length; slot++) {

                int key = findCurveKey(curves[slot], fromTime);

                if (key != EngineSetting.INDEX_NOT_FOUND)
                    curves[slot].moveKey(key, CharacterViewUtility.round(toTime), curves[slot].getValue(key));
            }
        }));
    }

    private void keyPose(ArpgObjectStruct clip, CurveStruct[] curves, float time, float[] pose) {

        boolean keyed = false;

        for (int slot = 0; slot < curves.length; slot++)
            if (curves[slot] != null
                    || CharacterViewUtility.round(pose[slot]) != AnimationChannel.fromSlot(slot).getDefaultValue()) {
                keyValue(clip, curves, slot, time, pose[slot]);
                keyed = true;
            }

        if (!keyed)
            keyValue(clip, curves, AnimationChannel.ROTATION.toSlot(0), time, pose[0]);
    }

    private void keyValue(ArpgObjectStruct clip, CurveStruct[] curves, int slot, float time, float value) {

        if (curves[slot] == null)
            curves[slot] = new CurveStruct(resolveEnds(clip));

        curves[slot].addKey(CharacterViewUtility.round(time), CharacterViewUtility.round(value), CurveKeyMode.AUTO);
    }

    // Tracks \\

    private void editTrack(ArpgObjectStruct clip, String boneName, Consumer<CurveStruct[]> editor) {

        ArpgObjectStruct tracks = resolveBoneTracks(clip, boneName);
        CurveStruct[] curves = readCurves(clip, tracks, boneName);

        editor.accept(curves);

        for (int slot = 0; slot < curves.length; slot++)
            if (curves[slot] != null && curves[slot].isEmpty())
                curves[slot] = null;

        ArpgObjectStruct trackArpg = AnimationCurveArpgUtility.writeTrack(curves);

        if (trackArpg.isEmpty())
            tracks.remove(boneName);
        else
            tracks.add(boneName, trackArpg);
    }

    private CurveStruct[] readCurves(ArpgObjectStruct clip, ArpgObjectStruct tracks, String boneName) {
        return tracks != null && ArpgUtility.hasObject(tracks, boneName)
                ? AnimationCurveArpgUtility.readTrack(
                        tracks.getAsObject(boneName), resolveEnds(clip), boneName, InfoSetting.INFO_SCHEMA_ANIMATIONS)
                : new CurveStruct[AnimationChannel.SLOT_COUNT];
    }

    private ArpgObjectStruct resolveBoneTracks(ArpgObjectStruct clip, String boneName) {

        ArpgObjectStruct partTracks = findPartTracks(clip, boneName);

        return partTracks != null
                ? partTracks
                : CharacterViewUtility.requireObject(clip, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_TRACKS);
    }

    private ArpgObjectStruct findBoneTracks(ArpgObjectStruct clip, String boneName) {

        ArpgObjectStruct partTracks = findPartTracks(clip, boneName);

        return partTracks != null
                ? partTracks
                : CharacterViewUtility.findObject(clip, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_TRACKS);
    }

    private ArpgObjectStruct findPartTracks(ArpgObjectStruct clip, String boneName) {

        ArpgObjectStruct parts =
                CharacterViewUtility.findObject(clip, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_PARTS);

        if (parts == null)
            return null;

        for (String partName : parts.keySet()) {

            ArpgObjectStruct tracks = CharacterViewUtility.findObject(
                    parts.getAsObject(partName),
                    AnimationEditorSetting.ANIMATION_EDITOR_FIELD_TRACKS);

            if (tracks != null && ArpgUtility.hasObject(tracks, boneName))
                return tracks;
        }

        return null;
    }

    private static CurveEnds resolveEnds(ArpgObjectStruct clip) {
        return AnimationCurveArpgUtility.resolveEnds(
                ArpgUtility.getBoolean(clip, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_LOOP, false));
    }

    // Reads \\

    CurveStruct[] findCurves(ArpgObjectStruct clip, String boneName) {

        ArpgObjectStruct tracks = clip != null ? findBoneTracks(clip, boneName) : null;

        if (tracks == null || !ArpgUtility.hasObject(tracks, boneName))
            return null;

        try {
            return readCurves(clip, tracks, boneName);
        } catch (InternalException e) {
            return null;
        }
    }

    boolean isKeyed(ArpgObjectStruct clip, String boneName) {

        ArpgObjectStruct tracks = clip != null ? findBoneTracks(clip, boneName) : null;

        return tracks != null && ArpgUtility.hasObject(tracks, boneName);
    }

    FloatArrayList collectKeyTimes(ArpgObjectStruct clip, String boneName) {

        keyTimes.clear();

        CurveStruct[] curves = findCurves(clip, boneName);

        if (curves == null)
            return keyTimes;

        for (int slot = 0; slot < curves.length; slot++)
            for (int key = 0; curves[slot] != null && key < curves[slot].size(); key++)
                addKeyTime(curves[slot].getTime(key));

        keyTimes.sort(null);

        return keyTimes;
    }

    private void addKeyTime(float time) {
        if (findKeyIndex(keyTimes, time) == EngineSetting.INDEX_NOT_FOUND)
            keyTimes.add(time);
    }

    private boolean hasKeyAt(CurveStruct[] curves, float time) {

        for (int slot = 0; slot < curves.length; slot++)
            if (findCurveKey(curves[slot], time) != EngineSetting.INDEX_NOT_FOUND)
                return true;

        return false;
    }

    private int findCurveKey(CurveStruct curveStruct, float time) {
        return curveStruct != null
                ? curveStruct.findKey(time, AnimationEditorSetting.ANIMATION_EDITOR_KEY_EPSILON)
                : EngineSetting.INDEX_NOT_FOUND;
    }

    int findKeyIndex(FloatArrayList times, float time) {

        for (int i = 0; i < times.size(); i++)
            if (Math.abs(times.getFloat(i) - time) <= AnimationEditorSetting.ANIMATION_EDITOR_KEY_EPSILON)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }
}

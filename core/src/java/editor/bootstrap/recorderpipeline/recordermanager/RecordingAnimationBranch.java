package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.animationpipeline.animation.AnimationChannel;
import application.bootstrap.animationpipeline.util.AnimationCurveArpgUtility;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rigmanager.RigManager;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.song.NoteScale;
import application.bootstrap.musicpipeline.util.SongArpgUtility;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecordingBoneTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingExportStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingMorphTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.util.CharacterViewUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.curves.CurveEnds;
import engine.util.mathematics.curves.CurveStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingAnimationBranch extends BranchPackage {

    /*
     * Opens an animation clip on the timeline and writes it back, the clip's
     * ARPG as InfoManager holds it being what both read. Opened, a clip is a
     * recording of one take for each of its layers, each laid once from its
     * start on a lane of its own named after it, as a sequencer stacks the
     * layers of one character's motion: the clip's own tracks on the first,
     * its morph curves with them, then the clip's own tracks of each body
     * part a stamp joined, one lane to each part the rig records, as long as
     * lanes remain, then every part a stamp joined with motion of its own on
     * the next, in the order the clip lists them. A layer holds a bone track
     * for every bone of the rig it keys — the clip's own layer every bone no
     * other layer holds — each axis of each channel a curve with the clip's own keys, modes and
     * handles, nested under the nearest bone above it the layer holds; every
     * layer runs as long as the clip's latest key, so they read as the one
     * clip they play as, and never shorter than the floor that leaves room
     * to key an empty clip. Written, every bone track that holds a key is
     * laid back in its layer and every other removed, the morph curves with
     * it, and every other field of the clip, and every track of a bone the
     * timeline does not show, is kept as it was read. A clip that cannot be
     * read, or holds more layers than the timeline has lanes, is refused,
     * and why is kept for the status line.
     */

    // Internal
    private InfoManager infoManager;
    private RigManager rigManager;
    private WorldManager worldManager;
    private RecordingTimelineBranch recordingTimelineBranch;

    // Write
    private CurveStruct[] curveScratch;
    private boolean writing;

    // Status
    private String refusal;

    // Internal \\

    @Override
    protected void create() {

        // Write
        this.curveScratch = new CurveStruct[AnimationChannel.SLOT_COUNT];
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.rigManager = get(RigManager.class);
        this.worldManager = get(WorldManager.class);
        this.recordingTimelineBranch = get(RecordingTimelineBranch.class);
    }

    // Read \\

    RecordingInstance parse(ArpgObjectStruct clipArpg, String clipName) {
        try {
            return parseClip(clipArpg, clipName);
        } catch (InternalException e) {
            this.refusal = e.getMessage();
            return null;
        }
    }

    private RecordingInstance parseClip(ArpgObjectStruct clipArpg, String clipName) {

        RigHandle rigHandle = rigManager.getRigHandleFromRigName(
                ArpgUtility.validateString(clipArpg, AnimationSetting.ANIMATION_FIELD_RIG));
        CurveEnds ends = AnimationCurveArpgUtility.resolveEnds(
                ArpgUtility.getBoolean(clipArpg, AnimationSetting.ANIMATION_FIELD_LOOP, false));
        ObjectArrayList<String> partNames = readPartNames(clipArpg);

        if (partNames.size() + 1 > MusicSetting.SONG_LANE_COUNT)
            throwException("Clip \"" + clipName + "\" has more layers than the timeline has lanes");

        ArpgArrayStruct stamps = readStamps(rigHandle, MusicSetting.SONG_LANE_COUNT - 1 - partNames.size());
        ObjectArrayList<RecordingTakeStruct> layers = new ObjectArrayList<>(partNames.size() + stamps.size() + 1);

        layers.add(
                new RecordingTakeStruct(
                        RecorderSetting.RECORDER_ANIMATION_BASE_LAYER, RecorderSetting.RECORDER_CHANNEL_MASK_NONE));

        for (int i = 0; i < stamps.size(); i++)
            layers.add(new RecordingTakeStruct(readStampName(stamps, i), RecorderSetting.RECORDER_CHANNEL_MASK_NONE));

        for (int i = 0; i < partNames.size(); i++)
            layers.add(new RecordingTakeStruct(partNames.get(i), RecorderSetting.RECORDER_CHANNEL_MASK_NONE));

        readBones(clipArpg, rigHandle, partNames, stamps, ends, layers, clipName);
        layers.get(0).setMorphTrack(readMorphs(clipArpg, ends, clipName));

        RecordingInstance recordingInstance = create(RecordingInstance.class);

        recordingInstance.constructor(
                clipName,
                worldManager.getActiveWorld().getWorldName(),
                SongArpgUtility.createTempo(RecorderSetting.RECORDER_DEFAULT_BPM),
                MusicSetting.DEFAULT_SONG_BEATS_PER_BAR,
                MusicSetting.DEFAULT_SONG_BEAT_UNIT,
                MusicSetting.DEFAULT_SONG_KEY_ROOT,
                NoteScale.MAJOR,
                new RecordingExportStruct());

        for (int lane = 0; lane < layers.size(); lane++) {
            recordingInstance.addTake(layers.get(lane));
            recordingInstance.addClip(
                    recordingTimelineBranch.createTakeClip(
                            layers.get(lane), 0f, 0f, lane, 0f, RecorderSetting.RECORDER_CHANNEL_MASK_NONE));
            recordingInstance.getLane(lane).setName(layers.get(lane).getName());
        }

        recordingInstance.setAnimation(clipName, clipArpg.deepCopy().getAsObject());
        fitSpan(recordingInstance);

        return recordingInstance;
    }

    private static ObjectArrayList<String> readPartNames(ArpgObjectStruct clipArpg) {

        ObjectArrayList<String> partNames = new ObjectArrayList<>();
        ArpgObjectStruct parts = CharacterViewUtility.findObject(clipArpg, AnimationSetting.ANIMATION_FIELD_PARTS);

        if (parts != null)
            partNames.addAll(parts.keySet());

        return partNames;
    }

    private ArpgArrayStruct readStamps(RigHandle rigHandle, int laneCount) {

        ArpgArrayStruct stamps = new ArpgArrayStruct();
        InfoEntryStruct infoEntryStruct = infoManager.findEntry(
                InfoSetting.INFO_SCHEMA_RIGS,
                rigHandle.getRigName(),
                rigHandle.getRigName());
        ArpgArrayStruct recorded = infoEntryStruct != null
                && ArpgUtility.hasArray(infoEntryStruct.getArpg(), EditorSetting.CHARACTER_RIG_FIELD_STAMPS)
                        ? infoEntryStruct.getArpg().getAsArray(EditorSetting.CHARACTER_RIG_FIELD_STAMPS)
                        : null;

        for (int i = 0; recorded != null && i < recorded.size() && stamps.size() < laneCount; i++)
            stamps.add(recorded.get(i));

        return stamps;
    }

    private static String readStampName(ArpgArrayStruct stamps, int stampIndex) {
        return ArpgUtility.validateString(stamps.get(stampIndex).getAsObject(), EditorSetting.CHARACTER_RIG_FIELD_NAME);
    }

    private static int findStamp(ArpgArrayStruct stamps, String boneName) {

        for (int s = 0; s < stamps.size(); s++) {

            ArpgArrayStruct stampBones = ArpgUtility.validateArray(
                    stamps.get(s).getAsObject(), EditorSetting.CHARACTER_RIG_FIELD_BONES);

            for (int b = 0; b < stampBones.size(); b++)
                if (boneName.equals(stampBones.get(b).getAsString()))
                    return s;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void readBones(
            ArpgObjectStruct clipArpg,
            RigHandle rigHandle,
            ObjectArrayList<String> partNames,
            ArpgArrayStruct stamps,
            CurveEnds ends,
            ObjectArrayList<RecordingTakeStruct> layers,
            String clipName) {

        int boneCount = rigHandle.getBoneCount();
        int[] boneLayers = new int[boneCount];
        String[] boneParts = new String[boneCount];

        for (int i = 0; i < boneCount; i++) {

            String boneName = rigHandle.getBone(i).getName();
            String partName = findPart(clipArpg, boneName);
            int stamp = findStamp(stamps, boneName);

            boneParts[i] = partName;
            boneLayers[i] = rigHandle.isSpringBone(i)
                    ? EngineSetting.INDEX_NOT_FOUND
                    : partName != null ? stamps.size() + partNames.indexOf(partName) + 1 : stamp + 1;
        }

        for (int i = 0; i < boneCount; i++) {

            if (boneLayers[i] == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int parent = rigHandle.getBone(i).getParentIndex();

            while (parent >= 0 && boneLayers[parent] != boneLayers[i])
                parent = rigHandle.getBone(parent).getParentIndex();

            String parentName = parent >= 0 ? rigHandle.getBone(parent).getName() : null;
            int layer = boneLayers[i];

            layers.get(layer).getBoneTracks().add(readBone(
                    clipArpg,
                    rigHandle.getBone(i).getName(),
                    boneParts[i],
                    parentName,
                    ends,
                    clipName));
        }
    }

    private RecordingBoneTrackStruct readBone(
            ArpgObjectStruct clipArpg,
            String boneName,
            String partName,
            String parentName,
            CurveEnds ends,
            String clipName) {

        RecordingBoneTrackStruct recordingBoneTrackStruct =
                new RecordingBoneTrackStruct(boneName, partName, parentName, ends);
        ArpgObjectStruct tracks = findTracks(clipArpg, partName);

        if (tracks == null || !ArpgUtility.hasObject(tracks, boneName))
            return recordingBoneTrackStruct;

        CurveStruct[] curves = AnimationCurveArpgUtility.readTrack(
                tracks.getAsObject(boneName), ends, boneName, clipName);

        for (int slot = 0; slot < curves.length; slot++)
            if (curves[slot] != null)
                recordingBoneTrackStruct.getCurve(slot).copyKeys(curves[slot]);

        return recordingBoneTrackStruct;
    }

    private static RecordingMorphTrackStruct readMorphs(ArpgObjectStruct clipArpg, CurveEnds ends, String clipName) {

        ArpgObjectStruct morphs = CharacterViewUtility.findObject(clipArpg, AnimationSetting.ANIMATION_FIELD_MORPHS);

        if (morphs == null || morphs.isEmpty())
            return null;

        ObjectArrayList<String> morphNames = new ObjectArrayList<>(morphs.keySet());
        RecordingMorphTrackStruct recordingMorphTrackStruct = new RecordingMorphTrackStruct(morphNames, ends);

        for (int slot = 0; slot < morphNames.size(); slot++)
            AnimationCurveArpgUtility.readCurve(
                    ArpgUtility.validateArray(morphs, morphNames.get(slot)),
                    recordingMorphTrackStruct.getCurve(slot),
                    morphNames.get(slot),
                    clipName);

        return recordingMorphTrackStruct;
    }

    private static String findPart(ArpgObjectStruct clipArpg, String boneName) {

        ArpgObjectStruct parts = CharacterViewUtility.findObject(clipArpg, AnimationSetting.ANIMATION_FIELD_PARTS);

        if (parts == null)
            return null;

        for (String partName : parts.keySet()) {

            ArpgObjectStruct tracks = findTracks(clipArpg, partName);

            if (tracks != null && ArpgUtility.hasObject(tracks, boneName))
                return partName;
        }

        return null;
    }

    private static ArpgObjectStruct findTracks(ArpgObjectStruct clipArpg, String partName) {

        if (partName == null)
            return CharacterViewUtility.findObject(clipArpg, AnimationSetting.ANIMATION_FIELD_TRACKS);

        ArpgObjectStruct parts = CharacterViewUtility.findObject(clipArpg, AnimationSetting.ANIMATION_FIELD_PARTS);
        ArpgObjectStruct part = parts != null ? CharacterViewUtility.findObject(parts, partName) : null;

        return part != null ? CharacterViewUtility.findObject(part, AnimationSetting.ANIMATION_FIELD_TRACKS) : null;
    }

    // Length \\

    void fitSpan(RecordingInstance recordingInstance) {

        float duration = resolveDuration(recordingInstance);

        for (int i = 0; i < recordingInstance.getTakes().size(); i++)
            recordingInstance.getTakes().get(i).setDuration(duration);

        for (int i = 0; i < recordingInstance.getClips().size(); i++)
            recordingInstance.getClips().get(i).setSpan(0f, duration);
    }

    private static float resolveDuration(RecordingInstance recordingInstance) {

        float duration = AnimationEditorSetting.ANIMATION_EDITOR_TIMELINE_MIN_SPAN;

        for (int i = 0; i < recordingInstance.getTakes().size(); i++) {

            RecordingTakeStruct layerRecordingTakeStruct = recordingInstance.getTakes().get(i);

            for (int b = 0; b < layerRecordingTakeStruct.getBoneTracks().size(); b++)
                duration = Math.max(duration, resolveEndTime(layerRecordingTakeStruct.getBoneTracks().get(b)));

            if (layerRecordingTakeStruct.getMorphTrack() != null)
                duration = Math.max(duration, resolveEndTime(layerRecordingTakeStruct.getMorphTrack()));
        }

        return duration;
    }

    private static float resolveEndTime(RecordingCurveTrackStruct recordingCurveTrackStruct) {

        float endTime = 0f;

        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++)
            if (!recordingCurveTrackStruct.getCurve(slot).isEmpty())
                endTime = Math.max(endTime, recordingCurveTrackStruct.getCurve(slot).getEndTime());

        return endTime;
    }

    // Write \\

    ArpgObjectStruct build(RecordingInstance recordingInstance) {

        ArpgObjectStruct clipArpg = recordingInstance.getAnimationArpg().deepCopy().getAsObject();

        for (int i = 0; i < recordingInstance.getTakes().size(); i++) {

            RecordingTakeStruct layerRecordingTakeStruct = recordingInstance.getTakes().get(i);

            for (int b = 0; b < layerRecordingTakeStruct.getBoneTracks().size(); b++)
                writeBone(clipArpg, layerRecordingTakeStruct.getBoneTracks().get(b));

            if (layerRecordingTakeStruct.getMorphTrack() != null)
                writeMorphs(clipArpg, layerRecordingTakeStruct.getMorphTrack());
        }

        return clipArpg;
    }

    private static void writeMorphs(ArpgObjectStruct clipArpg, RecordingMorphTrackStruct recordingMorphTrackStruct) {

        ArpgObjectStruct morphs = CharacterViewUtility.requireObject(clipArpg, AnimationSetting.ANIMATION_FIELD_MORPHS);

        for (int slot = 0; slot < recordingMorphTrackStruct.getCurveCount(); slot++)
            if (!recordingMorphTrackStruct.getCurve(slot).isEmpty())
                morphs.add(
                        recordingMorphTrackStruct.getMorphName(slot),
                        AnimationCurveArpgUtility.writeCurve(recordingMorphTrackStruct.getCurve(slot)));
    }

    private void writeBone(ArpgObjectStruct clipArpg, RecordingBoneTrackStruct recordingBoneTrackStruct) {

        ArpgObjectStruct tracks = recordingBoneTrackStruct.getPartName() != null
                ? findTracks(clipArpg, recordingBoneTrackStruct.getPartName())
                : CharacterViewUtility.requireObject(clipArpg, AnimationSetting.ANIMATION_FIELD_TRACKS);

        if (tracks == null)
            return;

        if (!recordingBoneTrackStruct.isKeyed()) {
            tracks.remove(recordingBoneTrackStruct.getBoneName());
            return;
        }

        for (int slot = 0; slot < curveScratch.length; slot++)
            curveScratch[slot] = recordingBoneTrackStruct.getCurve(slot);

        tracks.add(recordingBoneTrackStruct.getBoneName(), AnimationCurveArpgUtility.writeTrack(curveScratch));
    }

    void write(RecordingInstance recordingInstance) {

        ArpgObjectStruct built = build(recordingInstance);

        this.writing = true;

        try {
            infoManager.editEntry(
                    InfoSetting.INFO_SCHEMA_ANIMATIONS,
                    recordingInstance.getAnimationName(),
                    recordingInstance.getAnimationName(),
                    clip -> CharacterViewUtility.replaceObject(clip, built));
        } finally {
            this.writing = false;
        }

        recordingInstance.setAnimation(recordingInstance.getAnimationName(), built);
    }

    // Accessible \\

    boolean isWriting() {
        return writing;
    }

    String getRefusal() {
        return refusal;
    }
}

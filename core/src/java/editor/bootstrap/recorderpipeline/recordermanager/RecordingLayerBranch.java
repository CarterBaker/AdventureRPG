package editor.bootstrap.recorderpipeline.recordermanager;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecordingBoneTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingLayerBranch extends BranchPackage {

    /*
     * The Layers tab's stack for the recorder: the selected clip's take as
     * layers, in the order the take recorded them: the camera and the player,
     * the characters, items and vehicles each in a group of their own, the
     * weather, the clock and the Sounds layer, the one picked being what the
     * Keys tab shows; an animation clip layer's bones in a group of their
     * own, nested as its rig nests them, then its morphs. The media files
     * and takes are the Palette tab's rows: every media file, most recently
     * changed first and the open one marked, opened when pressed and nested
     * when dragged onto the Timeline's lanes, then every take in the bin with
     * its channels and its length, the one picked being the one the take
     * actions lay, rename and delete, each dragged onto the Timeline's lanes
     * to lay it there. Every channel is also a layer whose
     * eye says whether it is in a mask, one stack for the Recorder's channels
     * armed for the next take and one for the Preview's, what it plays from
     * the timeline. Every key is a stable name: a track by its place in the
     * take, a take by its place in the bin, a group by what it holds, a
     * channel by its own key.
     */

    // Internal
    private RecorderManager recorderManager;

    // Scratch
    private StringBuilder labelScratchStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.labelScratchStringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {
        this.recorderManager = get(RecorderManager.class);
    }

    // Build \\

    void buildChannels(ObjectArrayList<LayerNodeStruct> roots, int channelMask, int hideableMask) {

        RecorderChannel[] channels = RecorderChannel.VALUES;

        for (int i = 0; i < channels.length; i++)
            roots.add(new LayerNodeStruct(channels[i].getKey(), channels[i].getLabel(),
                    false, channels[i].isIn(hideableMask), channels[i].isIn(channelMask)));
    }

    String resolveTitle() {

        RecordingClipInstance recordingClipInstance = recorderManager.getKeyClip();

        return recordingClipInstance != null && recordingClipInstance.getTake() != null
                ? String.format(
                        RecorderSetting.RECORDER_LAYERS_TITLE_TAKE_FORMAT, recordingClipInstance.getTake().getName())
                : RecorderSetting.RECORDER_LAYERS_TITLE_NO_CLIP;
    }

    void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        RecordingClipInstance recordingClipInstance = recorderManager.getKeyClip();
        RecordingTakeStruct recordingTakeStruct =
                recordingClipInstance != null ? recordingClipInstance.getTake() : null;

        if (recordingTakeStruct == null)
            return;

        addTrack(roots, recordingTakeStruct.getCameraTrack());
        addTrack(roots, recordingTakeStruct.getPlayerTrack());
        addGroup(roots, RecorderSetting.RECORDER_LAYER_KEY_CHARACTERS, RecorderSetting.RECORDER_LAYER_LABEL_CHARACTERS,
                recordingTakeStruct.getResidentTracks());
        addGroup(roots, RecorderSetting.RECORDER_LAYER_KEY_ITEMS, RecorderSetting.RECORDER_LAYER_LABEL_ITEMS,
                recordingTakeStruct.getProjectileTracks());
        addGroup(roots, RecorderSetting.RECORDER_LAYER_KEY_VEHICLES, RecorderSetting.RECORDER_LAYER_LABEL_VEHICLES,
                recordingTakeStruct.getVehicleTracks());
        addTrack(roots, recordingTakeStruct.getWeatherTrack());
        addTrack(roots, recordingTakeStruct.getClockTrack());
        addBones(roots, recordingTakeStruct.getBoneTracks());
        addTrack(roots, recordingTakeStruct.getMorphTrack());

        if (recordingTakeStruct.getSoundTrack() != null)
            roots.add(
                    new LayerNodeStruct(
                            RecorderSetting.RECORDER_LAYER_KEY_SOUNDS,
                            String.format(
                                    RecorderSetting.RECORDER_LAYER_SOUNDS_FORMAT,
                                    recordingTakeStruct.getSoundTrack().size()),
                            recorderManager.getKeyLayer() == RecorderSetting.RECORDER_KEY_TRACK_SOUNDS));
    }

    private void addGroup(
            ObjectArrayList<LayerNodeStruct> roots,
            String groupKey,
            String label,
            ObjectArrayList<? extends RecordingCurveTrackStruct> tracks) {

        ObjectArrayList<LayerNodeStruct> children = new ObjectArrayList<>();

        for (int i = 0; i < tracks.size(); i++)
            addTrack(children, tracks.get(i));

        if (children.isEmpty())
            return;

        boolean holding = false;

        for (int i = 0; i < children.size(); i++)
            holding |= children.get(i).isActive();

        LayerNodeStruct groupLayerNodeStruct = new LayerNodeStruct(groupKey, label, holding);

        for (int i = 0; i < children.size(); i++)
            groupLayerNodeStruct.addChild(children.get(i));

        roots.add(groupLayerNodeStruct);
    }

    private void addBones(ObjectArrayList<LayerNodeStruct> roots, ObjectArrayList<RecordingBoneTrackStruct> bones) {

        if (bones.isEmpty())
            return;

        Object2ObjectOpenHashMap<String, ObjectArrayList<RecordingBoneTrackStruct>> parent2Children =
                new Object2ObjectOpenHashMap<>();
        ObjectArrayList<RecordingBoneTrackStruct> tops = new ObjectArrayList<>();

        for (int i = 0; i < bones.size(); i++) {

            RecordingBoneTrackStruct recordingBoneTrackStruct = bones.get(i);

            if (recordingBoneTrackStruct.getParentName() == null) {
                tops.add(recordingBoneTrackStruct);
                continue;
            }

            ObjectArrayList<RecordingBoneTrackStruct> siblings =
                    parent2Children.get(recordingBoneTrackStruct.getParentName());

            if (siblings == null) {
                siblings = new ObjectArrayList<>();
                parent2Children.put(recordingBoneTrackStruct.getParentName(), siblings);
            }

            siblings.add(recordingBoneTrackStruct);
        }

        ObjectArrayList<LayerNodeStruct> children = new ObjectArrayList<>();

        for (int i = 0; i < tops.size(); i++)
            children.add(buildBone(tops.get(i), parent2Children));

        boolean holding = false;

        for (int i = 0; i < children.size(); i++)
            holding |= children.get(i).isActive();

        LayerNodeStruct groupLayerNodeStruct = new LayerNodeStruct(
                RecorderSetting.RECORDER_LAYER_KEY_BONES, RecorderSetting.RECORDER_LAYER_LABEL_BONES, holding);

        for (int i = 0; i < children.size(); i++)
            groupLayerNodeStruct.addChild(children.get(i));

        roots.add(groupLayerNodeStruct);
    }

    private LayerNodeStruct buildBone(
            RecordingBoneTrackStruct recordingBoneTrackStruct,
            Object2ObjectOpenHashMap<String, ObjectArrayList<RecordingBoneTrackStruct>> parent2Children) {

        ObjectArrayList<RecordingBoneTrackStruct> below = parent2Children.get(recordingBoneTrackStruct.getBoneName());
        ObjectArrayList<LayerNodeStruct> children = new ObjectArrayList<>();
        int trackIndex = recorderManager.getKeyTracks().indexOf(recordingBoneTrackStruct);
        boolean chosen = trackIndex != EngineSetting.INDEX_NOT_FOUND && recorderManager.getKeyLayer() == trackIndex;
        boolean holding = chosen;

        for (int i = 0; below != null && i < below.size(); i++) {

            LayerNodeStruct childLayerNodeStruct = buildBone(below.get(i), parent2Children);

            children.add(childLayerNodeStruct);
            holding |= childLayerNodeStruct.isActive();
        }

        LayerNodeStruct layerNodeStruct = new LayerNodeStruct(
                RecorderSetting.RECORDER_LAYER_KEY_TRACK_PREFIX + trackIndex,
                recordingBoneTrackStruct.getTrackLabel(), holding);

        for (int i = 0; i < children.size(); i++)
            layerNodeStruct.addChild(children.get(i));

        if (chosen && !children.isEmpty())
            layerNodeStruct.markChosen();

        return layerNodeStruct;
    }

    private void addTrack(
            ObjectArrayList<LayerNodeStruct> layers,
            RecordingCurveTrackStruct recordingCurveTrackStruct) {

        int trackIndex = recordingCurveTrackStruct != null
                ? recorderManager.getKeyTracks().indexOf(recordingCurveTrackStruct)
                : EngineSetting.INDEX_NOT_FOUND;

        if (trackIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        layers.add(new LayerNodeStruct(
                RecorderSetting.RECORDER_LAYER_KEY_TRACK_PREFIX + trackIndex,
                recordingCurveTrackStruct.getTrackLabel(),
                recorderManager.getKeyLayer() == trackIndex));
    }

    void buildTakeRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        RecordingInstance recordingInstance = recorderManager.getRecording();

        buildMediaRows(recordingInstance, rows);

        if (recordingInstance == null) {
            rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_LAYERS_TITLE_NO_RECORDING));
            return;
        }

        ObjectArrayList<RecordingTakeStruct> takes = recordingInstance.getTakes();

        rows.add(CharacterViewRowStruct.header(
                String.format(RecorderSetting.RECORDER_PALETTE_TAKES_FORMAT, recordingInstance.getRecordingName())));

        for (int i = 0; i < takes.size(); i++)
            rows.add(CharacterViewRowStruct.item(
                    RecorderSetting.RECORDER_LAYER_KEY_TAKE_PREFIX + i,
                    describeTake(takes.get(i)),
                    i == recorderManager.getSelectedTake()));
    }

    private void buildMediaRows(RecordingInstance recordingInstance, ObjectArrayList<CharacterViewRowStruct> rows) {

        ObjectArrayList<String> recordingNames = recorderManager.getRecordingNames();
        String openName =
                recordingInstance != null && !recordingInstance.isAnimation()
                        ? recordingInstance.getRecordingName()
                        : null;

        rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_PALETTE_MEDIA_HEADER));

        if (recordingNames.isEmpty())
            rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_PALETTE_NO_MEDIA));

        for (int i = 0; i < recordingNames.size(); i++)
            rows.add(CharacterViewRowStruct.item(
                    RecorderSetting.RECORDER_PALETTE_KEY_MEDIA_PREFIX + recordingNames.get(i),
                    recordingNames.get(i),
                    recordingNames.get(i).equals(openName)));
    }

    private String describeTake(RecordingTakeStruct recordingTakeStruct) {

        labelScratchStringBuilder.setLength(0);

        for (RecorderChannel channel : RecorderChannel.VALUES) {

            if (!channel.isIn(recordingTakeStruct.getChannelMask()))
                continue;

            if (!labelScratchStringBuilder.isEmpty())
                labelScratchStringBuilder.append(RecorderSetting.RECORDER_LAYER_CHANNEL_SEPARATOR);

            labelScratchStringBuilder.append(channel.getLabel());
        }

        return String.format(RecorderSetting.RECORDER_LAYER_TAKE_FORMAT,
                recordingTakeStruct.getName(), labelScratchStringBuilder, recordingTakeStruct.getDuration());
    }

    // Select \\

    void selectLayer(String layerKey) {
        if (layerKey.equals(RecorderSetting.RECORDER_LAYER_KEY_SOUNDS))
            recorderManager.selectKeyLayer(RecorderSetting.RECORDER_KEY_TRACK_SOUNDS);
        else if (layerKey.startsWith(RecorderSetting.RECORDER_LAYER_KEY_TRACK_PREFIX))
            recorderManager.selectKeyLayer(Integer.parseInt(
                    layerKey.substring(RecorderSetting.RECORDER_LAYER_KEY_TRACK_PREFIX.length())));
    }

    int findTake(String layerKey) {
        return layerKey.startsWith(RecorderSetting.RECORDER_LAYER_KEY_TAKE_PREFIX)
                ? Integer.parseInt(layerKey.substring(RecorderSetting.RECORDER_LAYER_KEY_TAKE_PREFIX.length()))
                : EngineSetting.INDEX_NOT_FOUND;
    }

    String findMedia(String rowKey) {
        return rowKey.startsWith(RecorderSetting.RECORDER_PALETTE_KEY_MEDIA_PREFIX)
                ? rowKey.substring(RecorderSetting.RECORDER_PALETTE_KEY_MEDIA_PREFIX.length())
                : null;
    }
}

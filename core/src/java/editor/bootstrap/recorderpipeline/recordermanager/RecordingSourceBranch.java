package editor.bootstrap.recorderpipeline.recordermanager;

import java.io.File;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.song.SongClipStruct;
import application.bootstrap.musicpipeline.song.SongData;
import application.bootstrap.musicpipeline.song.SongLaneStruct;
import application.bootstrap.musicpipeline.songmanager.SongManager;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingSourceBranch extends BranchPackage {

    /*
     * Binds every clip of a recording to what it names, at every depth: a
     * nested recording to the recording read from its file, a song to the
     * project's song, a notes clip to its notes laid out as a song of one
     * lane on its instrument, timed by its recording's tempo map. Nested
     * recordings are read once and kept by name, each bound in turn, and one
     * is read again whenever it is saved, along with every kept recording
     * that reaches it. While binding, the recordings being bound are kept as
     * a chain, so a clip naming one of them is left unbound with the loop
     * logged rather than walked forever. Laying a recording and saving one
     * are refused when its nested recordings reach it again at any depth —
     * directly, or through others — and the loop is named from the recording
     * itself round to it; a nested recording showing a picture must have
     * been made in its parent's world. A song or an instrument the game
     * cannot load leaves its clip unbound and silent, logged.
     */

    // Internal
    private RecordingFileBranch recordingFileBranch;
    private SongManager songManager;
    private InstrumentManager instrumentManager;

    // Directory
    private File recordingDirectory;

    // Children
    private Object2ObjectOpenHashMap<String, RecordingInstance> recordingName2Child;

    // Chain
    private ObjectArrayList<String> bindingNames;

    // Internal \\

    @Override
    protected void create() {

        // Children
        this.recordingName2Child = new Object2ObjectOpenHashMap<>();

        // Chain
        this.bindingNames = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.recordingFileBranch = get(RecordingFileBranch.class);
        this.songManager = get(SongManager.class);
        this.instrumentManager = get(InstrumentManager.class);
    }

    void setRecordingDirectory(File recordingDirectory) {
        this.recordingDirectory = recordingDirectory;
    }

    // Bind \\

    void bind(RecordingInstance recordingInstance) {

        bindingNames.clear();
        bindingNames.add(recordingInstance.getRecordingName());
        bindClips(recordingInstance);
        bindingNames.clear();
    }

    private void bindClips(RecordingInstance recordingInstance) {
        for (int i = 0; i < recordingInstance.getClips().size(); i++)
            bindClip(recordingInstance, recordingInstance.getClips().get(i));
    }

    void bindClip(RecordingInstance recordingInstance, RecordingClipInstance recordingClipInstance) {
        switch (recordingClipInstance.getSourceKind()) {
            case RECORDING -> recordingClipInstance.bindChild(resolveChild(recordingClipInstance.getSourceName()));
            case SONG -> recordingClipInstance.bindSong(resolveSong(recordingClipInstance.getSourceName()));
            case NOTES -> recordingClipInstance.bindSong(layNotes(recordingInstance, recordingClipInstance.getSongClip()));
            case TAKE -> {
            }
        }
    }

    private RecordingInstance resolveChild(String recordingName) {

        if (bindingNames.contains(recordingName)) {
            errorLog(RecorderSetting.RECORDER_MESSAGE_NESTED_LOOP + describeChain(recordingName));
            return null;
        }

        RecordingInstance childRecordingInstance = recordingName2Child.get(recordingName);

        if (childRecordingInstance != null)
            return childRecordingInstance;

        File file = ArpgUtility.resolveFile(recordingDirectory, recordingName);

        childRecordingInstance = file.isFile() ? recordingFileBranch.read(file, recordingName) : null;

        if (childRecordingInstance == null) {
            errorLog(RecorderSetting.RECORDER_MESSAGE_NESTED_MISSING + recordingName);
            return null;
        }

        bindingNames.add(recordingName);
        bindClips(childRecordingInstance);
        bindingNames.pop();
        recordingName2Child.put(recordingName, childRecordingInstance);

        return childRecordingInstance;
    }

    private String describeChain(String recordingName) {

        StringBuilder chainStringBuilder = new StringBuilder();

        for (int i = bindingNames.indexOf(recordingName); i < bindingNames.size(); i++)
            chainStringBuilder.append(bindingNames.get(i)).append(MusicSetting.SONG_LOOP_SEPARATOR);

        return chainStringBuilder.append(recordingName).toString();
    }

    private SongData resolveSong(String songName) {
        try {
            return songManager.getSongHandleFromSongName(songName).getSongData();
        } catch (InternalException e) {
            errorLog(RecorderSetting.RECORDER_MESSAGE_SONG_MISSING + songName, e);
            return null;
        }
    }

    private SongData layNotes(RecordingInstance recordingInstance, SongClipStruct notesSongClipStruct) {

        try {
            notesSongClipStruct.resolveInstrument(
                    instrumentManager.getInstrumentIDFromInstrumentName(notesSongClipStruct.getInstrumentName()));
        } catch (InternalException e) {
            errorLog(RecorderSetting.RECORDER_MESSAGE_INSTRUMENT_MISSING + notesSongClipStruct.getInstrumentName(), e);
            return null;
        }

        return layAlone(recordingInstance, notesSongClipStruct);
    }

    private SongData layAlone(RecordingInstance recordingInstance, SongClipStruct songClipStruct) {
        return new SongData(
                recordingInstance.getRecordingName(),
                MusicSetting.SONG_NONE,
                recordingInstance.getRecordingName(),
                recordingInstance.getTempo(),
                recordingInstance.getBeatsPerBar(),
                recordingInstance.getBeatUnit(),
                recordingInstance.getKeyRoot(),
                recordingInstance.getKeyScale(),
                new SongLaneStruct[] { new SongLaneStruct(
                        MusicSetting.SONG_LANE_NAME_NONE,
                        MusicSetting.DEFAULT_SONG_LANE_VOLUME,
                        MusicSetting.DEFAULT_SONG_LANE_PAN,
                        MusicSetting.DEFAULT_SONG_LANE_MUTED,
                        MusicSetting.DEFAULT_SONG_LANE_SOLO) },
                new SongClipStruct[] { songClipStruct });
    }

    // Refresh \\

    void forget(String recordingName) {

        ObjectArrayList<String> stale = new ObjectArrayList<>();

        for (String keptName : recordingName2Child.keySet())
            if (keptName.equals(recordingName) || reaches(recordingName2Child.get(keptName), recordingName))
                stale.add(keptName);

        for (int i = 0; i < stale.size(); i++)
            recordingName2Child.remove(stale.get(i));
    }

    private boolean reaches(RecordingInstance recordingInstance, String recordingName) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);
            String nestedName = recordingClipInstance.getNestedName();

            if (nestedName == null)
                continue;

            if (nestedName.equals(recordingName)
                    || recordingClipInstance.getChild() != null && reaches(recordingClipInstance.getChild(), recordingName))
                return true;
        }

        return false;
    }

    // Checks \\

    RecordingInstance requireChild(String recordingName) {

        bindingNames.clear();

        RecordingInstance childRecordingInstance = resolveChild(recordingName);

        bindingNames.clear();

        return childRecordingInstance;
    }

    String findLoopLaying(RecordingInstance recordingInstance, RecordingInstance childRecordingInstance) {

        String recordingName = recordingInstance.getRecordingName();

        if (childRecordingInstance.getRecordingName().equals(recordingName))
            return recordingName + MusicSetting.SONG_LOOP_SEPARATOR + recordingName;

        ObjectArrayList<String> path = new ObjectArrayList<>();

        path.add(recordingName);
        path.add(childRecordingInstance.getRecordingName());

        return findLoop(childRecordingInstance, recordingName, path);
    }

    String findLoopIn(RecordingInstance recordingInstance) {

        ObjectArrayList<String> path = new ObjectArrayList<>();

        path.add(recordingInstance.getRecordingName());

        return findLoop(recordingInstance, recordingInstance.getRecordingName(), path);
    }

    private String findLoop(RecordingInstance recordingInstance, String rootName, ObjectArrayList<String> path) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);
            String childName = recordingClipInstance.getNestedName();

            if (childName == null)
                continue;

            if (childName.equals(rootName))
                return describePath(path, childName);

            RecordingInstance childRecordingInstance =
                    recordingClipInstance.getChild() != null
                            ? recordingClipInstance.getChild()
                            : recordingName2Child.get(childName);

            if (childRecordingInstance == null || path.contains(childName))
                continue;

            path.add(childName);

            String loop = findLoop(childRecordingInstance, rootName, path);

            path.pop();

            if (loop != null)
                return loop;
        }

        return null;
    }

    private String describePath(ObjectArrayList<String> path, String last) {

        StringBuilder loopStringBuilder = new StringBuilder();

        for (int i = 0; i < path.size(); i++)
            loopStringBuilder.append(path.get(i)).append(MusicSetting.SONG_LOOP_SEPARATOR);

        return loopStringBuilder.append(last).toString();
    }

    boolean isWorldShared(RecordingInstance recordingInstance, RecordingInstance childRecordingInstance) {
        return childRecordingInstance.getWorldName().equals(recordingInstance.getWorldName())
                || (childRecordingInstance.resolveChannelMask() & RecorderSetting.RECORDER_CHANNEL_MASK_PICTURE) == 0;
    }
}

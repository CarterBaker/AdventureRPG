package application.bootstrap.musicpipeline.songmanager;

import java.io.File;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.song.SongClipKind;
import application.bootstrap.musicpipeline.song.SongClipStruct;
import application.bootstrap.musicpipeline.song.SongData;
import application.bootstrap.musicpipeline.song.SongHandle;
import application.bootstrap.musicpipeline.song.SongLaneStruct;
import application.bootstrap.musicpipeline.song.SongTempoStruct;
import application.bootstrap.musicpipeline.song.NoteScale;
import application.bootstrap.musicpipeline.util.SongArpgUtility;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SongBuilder extends BuilderPackage {

    /*
     * Parses one song ARPG file into a SongData and wraps it in a SongHandle, under the short song ID SongManager
     * assigns its name. "tempos" is the tempo map and "beats_per_bar" and "beat_unit" the bar, both read and held to
     * their rules by SongArpgUtility; "key_root" and "key_scale" the key; "lanes" at most SONG_LANE_COUNT lanes, each
     * read through SongArpgUtility; "clips" the clips laid on them, read through SongArpgUtility. A song the editor
     * saves again is read into the handle it already has. A notes clip's instrument and a song clip's song load on
     * demand, and a sound clip's sound must stand under the sound directory. The songs being built are kept as a chain,
     * so a song clip naming one of them — the song itself or one that lays it, at any depth — is refused naming the
     * loop before anything loads twice.
     */

    // Internal
    private SongManager songManager;
    private InstrumentManager instrumentManager;
    private SoundManager soundManager;

    // Chain
    private ObjectArrayList<String> buildingSongNames;

    // Internal \\

    @Override
    protected void create() {

        // Chain
        this.buildingSongNames = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.songManager = get(SongManager.class);
        this.instrumentManager = get(InstrumentManager.class);
        this.soundManager = get(SoundManager.class);
    }

    // Build \\

    SongHandle build(File file, String songName) {

        SongHandle songHandle = create(SongHandle.class);

        songHandle.constructor(read(file, songName, songManager.registerSongName(songName)));

        return songHandle;
    }

    private SongData read(File file, String songName, short songID) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        String owner = describe(songName);

        String fileOwner = describe(owner, file);
        SongTempoStruct songTempoStruct =
                SongArpgUtility.readTempo(ArpgUtility.validateArray(arpg, MusicSetting.SONG_KEY_TEMPOS), fileOwner);
        int beatsPerBar =
                ArpgUtility.getInt(arpg, MusicSetting.SONG_KEY_BEATS_PER_BAR, MusicSetting.DEFAULT_SONG_BEATS_PER_BAR);
        int beatUnit = ArpgUtility.getInt(arpg, MusicSetting.SONG_KEY_BEAT_UNIT, MusicSetting.DEFAULT_SONG_BEAT_UNIT);
        int keyRoot = ArpgUtility.getInt(arpg, MusicSetting.SONG_KEY_KEY_ROOT, MusicSetting.DEFAULT_SONG_KEY_ROOT);

        SongArpgUtility.validateMeter(beatsPerBar, beatUnit, fileOwner);
        SongArpgUtility.validateKeyRoot(keyRoot, fileOwner);

        String displayName =
                ArpgUtility.getString(arpg, MusicSetting.SONG_KEY_DISPLAY_NAME, MusicSetting.SONG_DISPLAY_NAME_NONE);

        if (displayName.isEmpty())
            displayName = songName.substring(songName.lastIndexOf(EngineSetting.PATH_SEPARATOR) + 1);

        SongLaneStruct[] lanes = parseLanes(ArpgUtility.validateArray(arpg, MusicSetting.SONG_KEY_LANES), owner, file);

        buildingSongNames.add(songName);

        try {
            return new SongData(
                    songName,
                    songID,
                    displayName,
                    songTempoStruct,
                    beatsPerBar,
                    beatUnit,
                    keyRoot,
                    ArpgUtility.getEnum(arpg, MusicSetting.SONG_KEY_KEY_SCALE, NoteScale.class, NoteScale.MAJOR),
                    lanes,
                    parseClips(ArpgUtility.validateArray(arpg, MusicSetting.SONG_KEY_CLIPS), lanes.length, owner,
                    file));
        } finally {
            buildingSongNames.pop();
        }
    }

    // Lane Parsing \\

    private SongLaneStruct[] parseLanes(ArpgArrayStruct lanesArpg, String owner, File file) {

        if (lanesArpg.size() > MusicSetting.SONG_LANE_COUNT)
            throwException(owner + " has " + lanesArpg.size() + " lanes, more than " + MusicSetting.SONG_LANE_COUNT
                    + ". File: " + file.getName());

        SongLaneStruct[] lanes = new SongLaneStruct[lanesArpg.size()];

        for (int i = 0; i < lanes.length; i++)
            lanes[i] = SongArpgUtility.readLane(lanesArpg.get(i).getAsObject(),
                    describe(owner + " lane " + i, file));

        return lanes;
    }

    // Clip Parsing \\

    private SongClipStruct[] parseClips(ArpgArrayStruct clipsArpg, int laneCount, String owner, File file) {

        SongClipStruct[] clips = new SongClipStruct[clipsArpg.size()];

        for (int i = 0; i < clips.length; i++) {

            String clipOwner = owner + " clip " + i;
            SongClipStruct songClipStruct =
                    SongArpgUtility.readClip(clipsArpg.get(i).getAsObject(), laneCount, clipOwner);

            resolveClip(songClipStruct, clipOwner, file);
            clips[i] = songClipStruct;
        }

        return clips;
    }

    private void resolveClip(SongClipStruct songClipStruct, String owner, File file) {

        if (songClipStruct.getKind() == SongClipKind.NOTES)
            songClipStruct
                    .resolveInstrument(instrumentManager
                    .getInstrumentIDFromInstrumentName(songClipStruct.getInstrumentName()));

        if (songClipStruct.getKind() == SongClipKind.SONG)
            songClipStruct.resolveSong(resolveSong(songClipStruct.getSongName(), owner, file));

        if (songClipStruct.getKind() == SongClipKind.SOUND && !soundManager.hasSoundFile(songClipStruct.getSoundName()))
            throwException(owner + " plays sound \"" + songClipStruct.getSoundName() + "\", which is not under '"
                    + EngineSetting.SOUND_PATH + "'. File: " + file.getName());
    }

    private SongHandle resolveSong(String songName, String owner, File file) {

        int loopStart = buildingSongNames.indexOf(songName);

        if (loopStart != EngineSetting.INDEX_NOT_FOUND)
            throwException(owner + " lays song \"" + songName + "\", which reaches itself through its song clips: "
                    + describeLoop(loopStart, songName) + ". File: " + file.getName());

        if (!songManager.hasSongFile(songName))
            throwException(owner + " lays song \"" + songName + "\", which is not under '" + MusicSetting.SONG_PATH
                    + "'. File: " + file.getName());

        return songManager.getSongHandleFromSongName(songName);
    }

    private String describeLoop(int loopStart, String songName) {

        StringBuilder loopStringBuilder = new StringBuilder();

        for (int i = loopStart; i < buildingSongNames.size(); i++)
            loopStringBuilder.append(buildingSongNames.get(i)).append(MusicSetting.SONG_LOOP_SEPARATOR);

        return loopStringBuilder.append(songName).toString();
    }

    // Utility \\

    private String describe(String songName) {
        return "Song \"" + songName + "\"";
    }

    private String describe(String owner, File file) {
        return owner + " (" + file.getName() + ")";
    }
}

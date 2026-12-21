package editor.bootstrap.recorderpipeline.recordermanager;

import java.io.File;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.song.SongClipKind;
import application.bootstrap.musicpipeline.song.SongClipStruct;
import application.bootstrap.musicpipeline.song.SongData;
import application.bootstrap.musicpipeline.song.SongLaneStruct;
import application.bootstrap.musicpipeline.song.SongTempoStruct;
import application.bootstrap.musicpipeline.songmanager.SongManager;
import application.bootstrap.musicpipeline.util.SongArpgUtility;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingMusicBranch extends BranchPackage {

    /*
     * A media file as the game's own song, written by the song codec alone
     * so the game reads exactly what the editor exports. Every clip's span is
     * turned into ticks of the file's tempo map — a notes clip from its start
     * with no offset, holding only the notes heard within it, each cut to it,
     * a song clip as its song, a take of one sound alone as a sound clip —
     * and every lane is written. A take of the world and a nested media file
     * have no place in a song and are left out. The same song, laid out from
     * the clips that can play, is what MIDI export and the render read.
     */

    // Internal
    private SoundManager soundManager;
    private SongManager songManager;
    private RecordingSoundBranch recordingSoundBranch;

    // Scratch
    private IntArrayList noteScratch;
    private ObjectArrayList<SongClipStruct> clipScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.noteScratch = new IntArrayList();
        this.clipScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.soundManager = get(SoundManager.class);
        this.songManager = get(SongManager.class);
        this.recordingSoundBranch = get(RecordingSoundBranch.class);
    }

    // Write \\

    boolean writeSong(File file, RecordingInstance recordingInstance) {
        return ArpgUtility.tryWriteObject(file, SongArpgUtility.writeSong(toSong(recordingInstance, false)));
    }

    // Song \\

    SongData toSong(RecordingInstance recordingInstance, boolean playable) {

        SongLaneStruct[] lanes = new SongLaneStruct[recordingInstance.getLaneCount()];

        for (int i = 0; i < lanes.length; i++)
            lanes[i] = recordingInstance.getLane(i).toSongLane();

        clipScratch.clear();

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = 0; i < clips.size(); i++) {

            SongClipStruct songClipStruct = toSongClip(recordingInstance, clips.get(i));

            if (songClipStruct != null && (!playable || isPlayable(songClipStruct)))
                clipScratch.add(songClipStruct);
        }

        return new SongData(
                recordingInstance.getRecordingName(),
                MusicSetting.SONG_NONE,
                recordingInstance.getDisplayName(),
                recordingInstance.getTempo(),
                recordingInstance.getBeatsPerBar(),
                recordingInstance.getBeatUnit(),
                recordingInstance.getKeyRoot(),
                recordingInstance.getKeyScale(),
                lanes,
                clipScratch.toArray(new SongClipStruct[clipScratch.size()]));
    }

    private boolean isPlayable(SongClipStruct songClipStruct) {
        return switch (songClipStruct.getKind()) {
            case NOTES -> songClipStruct.getInstrumentID() != MusicSetting.INSTRUMENT_NONE;
            case SONG -> songClipStruct.getSongHandle() != null;
            case SOUND -> soundManager.hasSoundFile(songClipStruct.getSoundName());
        };
    }

    private SongClipStruct toSongClip(
            RecordingInstance recordingInstance,
            RecordingClipInstance recordingClipInstance) {

        SongTempoStruct songTempoStruct = recordingInstance.getTempo();
        int startTick = toTick(songTempoStruct, recordingClipInstance.getStart());
        int length = Math.max(1, toTick(songTempoStruct, recordingClipInstance.getEnd()) - startTick);
        int offset = Math.max(0, startTick - toTick(songTempoStruct, recordingClipInstance.getOrigin()));
        SongClipStruct codecSongClipStruct = recordingClipInstance.getSongClip();

        return switch (recordingClipInstance.getSourceKind()) {
            case NOTES -> toNotesClip(recordingClipInstance, codecSongClipStruct, startTick, length, offset);
            case SONG -> toSongOfClip(recordingClipInstance, codecSongClipStruct, startTick, length, offset);
            case TAKE -> toSoundOfClip(recordingClipInstance, startTick, length, offset);
            case RECORDING -> null;
        };
    }

    private SongClipStruct toNotesClip(
            RecordingClipInstance recordingClipInstance,
            SongClipStruct codecSongClipStruct,
            int startTick,
            int length,
            int offset) {

        noteScratch.clear();

        for (int note = 0; note < codecSongClipStruct.getNoteCount(); note++) {

            int noteStart = codecSongClipStruct.getNoteStart(note) - offset;
            int noteEnd = Math.min(noteStart + codecSongClipStruct.getNoteLength(note), length);

            noteStart = Math.max(0, noteStart);

            if (noteEnd <= noteStart)
                continue;

            noteScratch.add(noteStart);
            noteScratch.add(noteEnd - noteStart);
            noteScratch.add(codecSongClipStruct.getNotePitch(note));
            noteScratch.add(codecSongClipStruct.getNoteVelocity(note));
        }

        int[] notes = noteScratch.toIntArray();

        SongArpgUtility.sortNotes(notes);

        SongClipStruct writtenSongClipStruct = new SongClipStruct(
                SongClipKind.NOTES,
                recordingClipInstance.getLane(),
                startTick,
                length,
                MusicSetting.DEFAULT_SONG_CLIP_OFFSET,
                recordingClipInstance.isMuted(),
                codecSongClipStruct.getVolume(),
                codecSongClipStruct.getTranspose(),
                codecSongClipStruct.getInstrumentName(),
                notes,
                MusicSetting.SONG_REFERENCE_NONE,
                MusicSetting.SONG_REFERENCE_NONE);

        writtenSongClipStruct.resolveInstrument(codecSongClipStruct.getInstrumentID());

        return writtenSongClipStruct;
    }

    private SongClipStruct toSongOfClip(
            RecordingClipInstance recordingClipInstance,
            SongClipStruct codecSongClipStruct,
            int startTick,
            int length,
            int offset) {

        SongClipStruct writtenSongClipStruct = new SongClipStruct(
                SongClipKind.SONG, recordingClipInstance.getLane(), startTick, length, offset,
                recordingClipInstance.isMuted(),
                codecSongClipStruct != null
                        ? codecSongClipStruct.getVolume()
                        : MusicSetting.DEFAULT_SONG_CLIP_VOLUME,
                codecSongClipStruct != null
                        ? codecSongClipStruct.getTranspose()
                        : MusicSetting.DEFAULT_SONG_CLIP_TRANSPOSE,
                MusicSetting.SONG_REFERENCE_NONE, SongArpgUtility.NO_NOTES, recordingClipInstance.getSourceName(),
                MusicSetting.SONG_REFERENCE_NONE);

        if (recordingClipInstance.getSong() != null)
            writtenSongClipStruct.resolveSong(
                    songManager.getSongHandleFromSongName(recordingClipInstance.getSourceName()));

        return writtenSongClipStruct;
    }

    private SongClipStruct toSoundOfClip(
            RecordingClipInstance recordingClipInstance,
            int startTick,
            int length,
            int offset) {

        String soundName = recordingSoundBranch.findSoleSound(recordingClipInstance.getTake());

        if (soundName == null)
            return null;

        return new SongClipStruct(
                SongClipKind.SOUND,
                recordingClipInstance.getLane(),
                startTick,
                length,
                offset,
                recordingClipInstance.isMuted(),
                MusicSetting.DEFAULT_SONG_CLIP_VOLUME,
                MusicSetting.DEFAULT_SONG_CLIP_TRANSPOSE,
                MusicSetting.SONG_REFERENCE_NONE,
                SongArpgUtility.NO_NOTES,
                MusicSetting.SONG_REFERENCE_NONE,
                soundName);
    }

    // Utility \\

    private int toTick(SongTempoStruct songTempoStruct, float seconds) {
        return (int) Math.round(songTempoStruct.toTicks(seconds));
    }
}

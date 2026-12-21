package application.bootstrap.musicpipeline.util;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.song.SongClipKind;
import application.bootstrap.musicpipeline.song.SongClipStruct;
import application.bootstrap.musicpipeline.song.SongData;
import application.bootstrap.musicpipeline.song.SongLaneStruct;
import application.bootstrap.musicpipeline.song.SongTempoStruct;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

public class SongArpgUtility extends EngineUtility {

    /*
     * The one codec between a song's tempo map, meter, key, lanes and clips and ARPG, used by SongBuilder and by the
     * editor alike, for songs and for the recorder's recordings, which keep a tempo map, a meter and notes clips of
     * their own; the editor writes a whole song through writeSong, which gives back what SongBuilder reads. A tempo map
     * lists at least one change, the first at tick 0 and each later one at a later tick, each inside SONG_BPM_MIN to
     * SONG_BPM_MAX; a bar holds 1 to SONG_BEATS_PER_BAR_MAX beats of a whole, half, quarter, eighth, sixteenth or
     * thirty-second note. A key's root is a step from C, 0 to SONG_KEY_ROOT_MAX. A lane plays at a volume of 0 to 1 and
     * a pan of -1 to 1. A clip is read with every rule the game holds it to — its kind, a lane the song has, a start, a
     * length of at least one tick, an offset into its source, a volume of 0 to 1 and a transpose of up to
     * SONG_CLIP_MAX_TRANSPOSE semitones either way — and what its kind names: a notes clip's instrument and notes, a
     * song clip's song, a sound clip's sound. Notes are a flat array of four ints to a note, each note's pitch and
     * velocity in range and the note inside its clip's length, put in order of their start. Writing gives back the same
     * tree, so a clip read and written again is unchanged. Never held — all methods static.
     */

    // Defaults
    public static final int[] NO_NOTES = new int[0];

    // Time \\

    public static SongTempoStruct readTempo(ArpgArrayStruct temposArpg, String owner) {

        if (temposArpg.size() == 0)
            throwException(owner + " has no tempo; its first plays from tick 0.");

        int[] ticks = new int[temposArpg.size()];
        float[] bpms = new float[temposArpg.size()];

        for (int i = 0; i < ticks.length; i++) {

            ArpgObjectStruct tempoArpg = temposArpg.get(i).getAsObject();

            ticks[i] = ArpgUtility.validateInt(tempoArpg, MusicSetting.SONG_KEY_TICK);
            bpms[i] = ArpgUtility.validateFloat(tempoArpg, MusicSetting.SONG_KEY_BPM);

            if (i == 0 && ticks[i] != 0)
                throwException(owner + " starts its tempos at tick " + ticks[i] + "; the first plays from tick 0.");

            if (i > 0 && ticks[i] <= ticks[i - 1])
                throwException(owner + " tempo " + i + " at tick " + ticks[i] + " is not after the one before it, at "
                        + ticks[i - 1] + "; tempos run in order of their tick.");

            if (bpms[i] < MusicSetting.SONG_BPM_MIN || bpms[i] > MusicSetting.SONG_BPM_MAX)
                throwException(owner + " tempo " + i + " plays at " + bpms[i] + " beats a minute, outside "
                        + MusicSetting.SONG_BPM_MIN + " to " + MusicSetting.SONG_BPM_MAX + ".");
        }

        return new SongTempoStruct(ticks, bpms);
    }

    public static ArpgArrayStruct writeTempo(SongTempoStruct songTempoStruct) {

        ArpgArrayStruct temposArpg = new ArpgArrayStruct();

        for (int i = 0; i < songTempoStruct.getChangeCount(); i++) {

            ArpgObjectStruct tempoArpg = new ArpgObjectStruct();

            tempoArpg.addProperty(MusicSetting.SONG_KEY_TICK, songTempoStruct.getTick(i));
            tempoArpg.addProperty(MusicSetting.SONG_KEY_BPM, songTempoStruct.getBpm(i));
            temposArpg.add(tempoArpg);
        }

        return temposArpg;
    }

    public static SongTempoStruct createTempo(float bpm) {
        return new SongTempoStruct(new int[] { 0 }, new float[] { bpm });
    }

    public static void validateMeter(int beatsPerBar, int beatUnit, String owner) {

        if (beatsPerBar < 1 || beatsPerBar > MusicSetting.SONG_BEATS_PER_BAR_MAX)
            throwException(owner + " holds " + beatsPerBar + " \"beats_per_bar\", outside 1 to "
                    + MusicSetting.SONG_BEATS_PER_BAR_MAX + ".");

        if (beatUnit < 1 || beatUnit > MusicSetting.SONG_BEAT_UNIT_MAX || Integer.bitCount(beatUnit) != 1)
            throwException(owner + " counts its beats in a \"beat_unit\" of " + beatUnit
                    + "; a beat is a whole, half, quarter, eighth, sixteenth or thirty-second note (1 to "
                    + MusicSetting.SONG_BEAT_UNIT_MAX + ").");
    }

    public static void validateKeyRoot(int keyRoot, String owner) {
        if (keyRoot < 0 || keyRoot > MusicSetting.SONG_KEY_ROOT_MAX)
            throwException(owner + " names a \"key_root\" of " + keyRoot + "; a key's root is a step from C, 0 to "
                    + MusicSetting.SONG_KEY_ROOT_MAX + ".");
    }

    // Lanes \\

    public static SongLaneStruct readLane(ArpgObjectStruct laneArpg, String owner) {

        float volume =
                ArpgUtility.getFloat(laneArpg, MusicSetting.SONG_KEY_VOLUME, MusicSetting.DEFAULT_SONG_LANE_VOLUME);
        float pan = ArpgUtility.getFloat(laneArpg, MusicSetting.SONG_KEY_PAN, MusicSetting.DEFAULT_SONG_LANE_PAN);

        if (volume < 0f || volume > 1f || pan < -1f || pan > 1f)
            throwException(owner + " plays at a \"volume\" outside 0 to 1 or a \"pan\" outside -1 to 1.");

        return new SongLaneStruct(
                ArpgUtility.getString(laneArpg, MusicSetting.SONG_KEY_NAME, MusicSetting.SONG_LANE_NAME_NONE),
                volume,
                pan,
                ArpgUtility.getBoolean(laneArpg, MusicSetting.SONG_KEY_MUTED, MusicSetting.DEFAULT_SONG_LANE_MUTED),
                ArpgUtility.getBoolean(laneArpg, MusicSetting.SONG_KEY_SOLO, MusicSetting.DEFAULT_SONG_LANE_SOLO));
    }

    public static ArpgObjectStruct writeLane(SongLaneStruct songLaneStruct) {

        ArpgObjectStruct laneArpg = new ArpgObjectStruct();

        laneArpg.addProperty(MusicSetting.SONG_KEY_NAME, songLaneStruct.getName());
        laneArpg.addProperty(MusicSetting.SONG_KEY_VOLUME, songLaneStruct.getVolume());
        laneArpg.addProperty(MusicSetting.SONG_KEY_PAN, songLaneStruct.getPan());
        laneArpg.addProperty(MusicSetting.SONG_KEY_MUTED, songLaneStruct.isMuted());
        laneArpg.addProperty(MusicSetting.SONG_KEY_SOLO, songLaneStruct.isSolo());

        return laneArpg;
    }

    // Song \\

    public static ArpgObjectStruct writeSong(SongData songData) {

        ArpgObjectStruct songArpg = new ArpgObjectStruct();
        ArpgArrayStruct lanesArpg = new ArpgArrayStruct();
        ArpgArrayStruct clipsArpg = new ArpgArrayStruct();

        for (int i = 0; i < songData.getLaneCount(); i++)
            lanesArpg.add(writeLane(songData.getLane(i)));

        for (int i = 0; i < songData.getClipCount(); i++)
            clipsArpg.add(writeClip(songData.getClip(i)));

        songArpg.addProperty(MusicSetting.SONG_KEY_DISPLAY_NAME, songData.getDisplayName());
        songArpg.add(MusicSetting.SONG_KEY_TEMPOS, writeTempo(songData.getTempo()));
        songArpg.addProperty(MusicSetting.SONG_KEY_BEATS_PER_BAR, songData.getBeatsPerBar());
        songArpg.addProperty(MusicSetting.SONG_KEY_BEAT_UNIT, songData.getBeatUnit());
        songArpg.addProperty(MusicSetting.SONG_KEY_KEY_ROOT, songData.getKeyRoot());
        songArpg.addProperty(MusicSetting.SONG_KEY_KEY_SCALE, ArpgUtility.toEnumName(songData.getKeyScale()));
        songArpg.add(MusicSetting.SONG_KEY_LANES, lanesArpg);
        songArpg.add(MusicSetting.SONG_KEY_CLIPS, clipsArpg);

        return songArpg;
    }

    // Clips \\

    public static SongClipStruct readClip(ArpgObjectStruct clipArpg, int laneCount, String owner) {

        SongClipKind kind =
                ArpgUtility
                .toEnum(ArpgUtility.validateString(clipArpg, MusicSetting.SONG_KEY_KIND), SongClipKind.class);
        int lane = ArpgUtility.validateInt(clipArpg, MusicSetting.SONG_KEY_LANE);
        int start = ArpgUtility.validateInt(clipArpg, MusicSetting.SONG_KEY_START);
        int length = ArpgUtility.validateInt(clipArpg, MusicSetting.SONG_KEY_LENGTH);
        int offset = ArpgUtility.getInt(clipArpg, MusicSetting.SONG_KEY_OFFSET, MusicSetting.DEFAULT_SONG_CLIP_OFFSET);
        float volume =
                ArpgUtility.getFloat(clipArpg, MusicSetting.SONG_KEY_VOLUME, MusicSetting.DEFAULT_SONG_CLIP_VOLUME);
        int transpose =
                ArpgUtility.getInt(clipArpg, MusicSetting.SONG_KEY_TRANSPOSE, MusicSetting.DEFAULT_SONG_CLIP_TRANSPOSE);

        if (lane < 0 || lane >= laneCount)
            throwException(owner + " lies on lane " + lane + ", but the song has lanes 0 to " + (laneCount - 1)
                    + ".");

        if (start < 0 || offset < 0)
            throwException(owner + " starts at tick " + start + " from an offset of " + offset
                    + " ticks; neither can be negative.");

        if (length < 1)
            throwException(owner + " lasts " + length + " ticks; a clip lasts at least one.");

        if (volume < 0f || volume > 1f)
            throwException(owner + " plays at a \"volume\" outside 0 to 1.");

        if (Math.abs(transpose) > MusicSetting.SONG_CLIP_MAX_TRANSPOSE)
            throwException(owner + " transposes by " + transpose + " semitones, more than "
                    + MusicSetting.SONG_CLIP_MAX_TRANSPOSE + " either way.");

        return new SongClipStruct(
                kind,
                lane,
                start,
                length,
                offset,
                ArpgUtility.getBoolean(clipArpg, MusicSetting.SONG_KEY_MUTED, MusicSetting.DEFAULT_SONG_CLIP_MUTED),
                volume,
                transpose,
                kind == SongClipKind.NOTES
                        ? validateName(clipArpg, MusicSetting.SONG_KEY_INSTRUMENT, owner)
                        : MusicSetting.SONG_REFERENCE_NONE,
                kind == SongClipKind.NOTES
                        ? readNotes(ArpgUtility.validateArray(clipArpg, MusicSetting.SONG_KEY_NOTES), length, owner)
                        : NO_NOTES,
                kind == SongClipKind.SONG ? validateName(clipArpg, MusicSetting.SONG_KEY_SONG, owner)
                : MusicSetting.SONG_REFERENCE_NONE,
                kind == SongClipKind.SOUND
                        ? validateName(clipArpg, MusicSetting.SONG_KEY_SOUND, owner)
                        : MusicSetting.SONG_REFERENCE_NONE);
    }

    public static ArpgObjectStruct writeClip(SongClipStruct songClipStruct) {

        ArpgObjectStruct clipArpg = new ArpgObjectStruct();

        clipArpg.addProperty(MusicSetting.SONG_KEY_KIND, ArpgUtility.toEnumName(songClipStruct.getKind()));
        clipArpg.addProperty(MusicSetting.SONG_KEY_LANE, songClipStruct.getLane());
        clipArpg.addProperty(MusicSetting.SONG_KEY_START, songClipStruct.getStart());
        clipArpg.addProperty(MusicSetting.SONG_KEY_LENGTH, songClipStruct.getLength());
        clipArpg.addProperty(MusicSetting.SONG_KEY_OFFSET, songClipStruct.getOffset());
        clipArpg.addProperty(MusicSetting.SONG_KEY_MUTED, songClipStruct.isMuted());
        clipArpg.addProperty(MusicSetting.SONG_KEY_VOLUME, songClipStruct.getVolume());
        clipArpg.addProperty(MusicSetting.SONG_KEY_TRANSPOSE, songClipStruct.getTranspose());

        switch (songClipStruct.getKind()) {
            case NOTES -> {
                clipArpg.addProperty(MusicSetting.SONG_KEY_INSTRUMENT, songClipStruct.getInstrumentName());
                clipArpg.add(MusicSetting.SONG_KEY_NOTES, writeNotes(songClipStruct.getNotes()));
            }
            case SONG -> clipArpg.addProperty(MusicSetting.SONG_KEY_SONG, songClipStruct.getSongName());
            case SOUND -> clipArpg.addProperty(MusicSetting.SONG_KEY_SOUND, songClipStruct.getSoundName());
        }

        return clipArpg;
    }

    private static String validateName(ArpgObjectStruct clipArpg, String key, String owner) {

        String name = ArpgUtility.validateString(clipArpg, key);

        if (name.isEmpty())
            throwException(owner + " names no \"" + key + "\".");

        return name;
    }

    // Notes \\

    public static int[] readNotes(ArpgArrayStruct notesArpg, int clipLength, String owner) {

        if (notesArpg.size() % MusicSetting.SONG_NOTE_STRIDE != 0)
            throwException(owner + " holds " + notesArpg.size() + " note values; each note is "
                    + MusicSetting.SONG_NOTE_STRIDE + " (start, length, pitch, velocity).");

        int[] notes = new int[notesArpg.size()];

        for (int i = 0; i < notes.length; i++)
            notes[i] = notesArpg.get(i).getAsInt();

        for (int at = 0; at < notes.length; at += MusicSetting.SONG_NOTE_STRIDE)
            validateNote(notes, at, clipLength, owner + " note " + at / MusicSetting.SONG_NOTE_STRIDE);

        sortNotes(notes);

        return notes;
    }

    public static ArpgArrayStruct writeNotes(int[] notes) {

        ArpgArrayStruct notesArpg = new ArpgArrayStruct();

        for (int i = 0; i < notes.length; i++)
            notesArpg.add(notes[i]);

        return notesArpg;
    }

    private static void validateNote(int[] notes, int at, int clipLength, String owner) {

        int start = notes[at + MusicSetting.SONG_NOTE_START];
        int length = notes[at + MusicSetting.SONG_NOTE_LENGTH];
        int pitch = notes[at + MusicSetting.SONG_NOTE_PITCH];
        int velocity = notes[at + MusicSetting.SONG_NOTE_VELOCITY];

        if (start < 0 || length < 1 || start + length > clipLength)
            throwException(owner + " runs from tick " + start + " for " + length + " ticks, outside its clip's "
                    + clipLength + " ticks.");

        if (pitch < MusicSetting.NOTE_PITCH_MIN || pitch > MusicSetting.NOTE_PITCH_MAX)
            throwException(owner + " plays pitch " + pitch + ", outside " + MusicSetting.NOTE_PITCH_MIN + " to "
                    + MusicSetting.NOTE_PITCH_MAX + ".");

        if (velocity < MusicSetting.NOTE_VELOCITY_MIN || velocity > MusicSetting.NOTE_VELOCITY_MAX)
            throwException(owner + " plays at velocity " + velocity + ", outside " + MusicSetting.NOTE_VELOCITY_MIN
                    + " to " + MusicSetting.NOTE_VELOCITY_MAX + ".");
    }

    public static void sortNotes(int[] notes) {

        int stride = MusicSetting.SONG_NOTE_STRIDE;

        for (int at = stride; at < notes.length; at += stride) {

            int start = notes[at + MusicSetting.SONG_NOTE_START];
            int length = notes[at + MusicSetting.SONG_NOTE_LENGTH];
            int pitch = notes[at + MusicSetting.SONG_NOTE_PITCH];
            int velocity = notes[at + MusicSetting.SONG_NOTE_VELOCITY];
            int to = at;

            while (to > 0 && isAfter(notes, to - stride, start, pitch)) {
                System.arraycopy(notes, to - stride, notes, to, stride);
                to -= stride;
            }

            notes[to + MusicSetting.SONG_NOTE_START] = start;
            notes[to + MusicSetting.SONG_NOTE_LENGTH] = length;
            notes[to + MusicSetting.SONG_NOTE_PITCH] = pitch;
            notes[to + MusicSetting.SONG_NOTE_VELOCITY] = velocity;
        }
    }

    private static boolean isAfter(int[] notes, int at, int start, int pitch) {

        int otherStart = notes[at + MusicSetting.SONG_NOTE_START];

        return otherStart > start || (otherStart == start && notes[at + MusicSetting.SONG_NOTE_PITCH] > pitch);
    }
}

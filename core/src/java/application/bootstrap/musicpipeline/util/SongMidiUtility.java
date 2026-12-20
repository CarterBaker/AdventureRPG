package application.bootstrap.musicpipeline.util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequence;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Track;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.song.NoteScale;
import application.bootstrap.musicpipeline.song.SongClipKind;
import application.bootstrap.musicpipeline.song.SongClipStruct;
import application.bootstrap.musicpipeline.song.SongCursorStruct;
import application.bootstrap.musicpipeline.song.SongData;
import application.bootstrap.musicpipeline.song.SongLaneStruct;
import application.bootstrap.musicpipeline.song.SongTempoStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.UtilityPackage.InternalException;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.ints.Int2FloatRBTreeMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntRBTreeMap;
import it.unimi.dsi.fastutil.ints.Int2IntSortedMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectRBTreeMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SongMidiUtility extends EngineUtility {

    /*
     * Reads and writes Standard MIDI Files as songs, through javax.sound.midi. Reading takes a type 0 or 1 file at any
     * resolution, rescaled to SONG_TICKS_PER_BEAT: its tempo changes, its first time and key signatures, and a lane
     * holding one notes clip from tick 0 for every track and channel that plays notes, named after its track and set by
     * its first volume and pan controls. A part plays on the instrument whose midi_program matches the program its
     * channel holds at its first note, channel 10 on the instrument marked percussion, and anything else on
     * SONG_DEFAULT_INSTRUMENT. Writing gives a type 1 file: a first track holding the tempo map and signatures, then a
     * track for every lane with a channel for each instrument it plays, exactly the notes the song plays — nested song
     * clips laid out flat through SongFlattenUtility, muted clips and lanes left silent — and no sound clips, which
     * MIDI cannot hold; it hands back how many it left out. A file that cannot be read or written fails with a
     * catchable InternalException naming the reason. Never held — all methods static.
     */

    // Read \\

    public static SongData read(File file, InstrumentManager instrumentManager) {

        Sequence sequence = openSequence(file);
        int resolution = sequence.getResolution();
        Track[] tracks = sequence.getTracks();

        Int2FloatRBTreeMap tick2Bpm = new Int2FloatRBTreeMap();
        Int2ObjectRBTreeMap<byte[]> tick2Meter = new Int2ObjectRBTreeMap<>();
        Int2ObjectRBTreeMap<byte[]> tick2Key = new Int2ObjectRBTreeMap<>();
        ObjectArrayList<Int2IntRBTreeMap> channel2Programs = new ObjectArrayList<>();

        for (int channel = 0; channel < MusicSetting.SONG_MIDI_CHANNEL_COUNT; channel++)
            channel2Programs.add(new Int2IntRBTreeMap());

        for (int i = 0; i < tracks.length; i++)
            readSettings(tracks[i], resolution, tick2Bpm, tick2Meter, tick2Key, channel2Programs);

        if (!tick2Bpm.containsKey(0))
            tick2Bpm.put(0, MusicSetting.SONG_MIDI_DEFAULT_BPM);

        ObjectArrayList<SongLaneStruct> lanes = new ObjectArrayList<>();
        ObjectArrayList<SongClipStruct> clips = new ObjectArrayList<>();
        String displayName = FileUtility.getFileName(file);

        for (int i = 0; i < tracks.length; i++) {

            String trackName = findTrackName(tracks[i]);

            if (i == 0 && tracks.length > 1 && trackName != null && !playsNotes(tracks[i]))
                displayName = trackName;

            readParts(tracks[i], i, trackName, resolution, channel2Programs, instrumentManager, lanes, clips, file);
        }

        byte[] meter = tick2Meter.isEmpty() ? null : tick2Meter.get(tick2Meter.firstIntKey());
        byte[] key = tick2Key.isEmpty() ? null : tick2Key.get(tick2Key.firstIntKey());

        return new SongData(
                FileUtility.getFileName(file),
                MusicSetting.SONG_NONE,
                displayName,
                toTempo(tick2Bpm),
                meter != null
                        ? Math.clamp(meter[0], 1, MusicSetting.SONG_BEATS_PER_BAR_MAX)
                        : MusicSetting.DEFAULT_SONG_BEATS_PER_BAR,
                meter != null
                        ? 1 << Math.clamp(meter[1], 0, Integer.numberOfTrailingZeros(MusicSetting.SONG_BEAT_UNIT_MAX))
                        : MusicSetting.DEFAULT_SONG_BEAT_UNIT,
                key != null ? toKeyRoot(key[0], key[1]) : MusicSetting.DEFAULT_SONG_KEY_ROOT,
                key != null && key[1] == MusicSetting.SONG_MIDI_KEY_MINOR ? NoteScale.MINOR : NoteScale.MAJOR,
                lanes.toArray(new SongLaneStruct[0]),
                clips.toArray(new SongClipStruct[0]));
    }

    private static Sequence openSequence(File file) {

        Sequence sequence;

        try {
            sequence = MidiSystem.getSequence(file);
        } catch (InvalidMidiDataException | IOException e) {
            throw new InternalException("Failed to read MIDI file: " + file.getAbsolutePath() + " (" + e.getMessage()
                    + ")", e);
        }

        if (sequence.getDivisionType() != Sequence.PPQ)
            throw new InternalException("MIDI file counts its time in SMPTE frames rather than beats: "
                    + file.getAbsolutePath());

        return sequence;
    }

    private static void readSettings(
            Track track,
            int resolution,
            Int2FloatRBTreeMap tick2Bpm,
            Int2ObjectRBTreeMap<byte[]> tick2Meter,
            Int2ObjectRBTreeMap<byte[]> tick2Key,
            ObjectArrayList<Int2IntRBTreeMap> channel2Programs) {
        for (int i = 0; i < track.size(); i++) {

            MidiEvent event = track.get(i);
            MidiMessage message = event.getMessage();
            int tick = rescale(event.getTick(), resolution);

            if (message instanceof ShortMessage shortMessage
                    && shortMessage.getCommand() == ShortMessage.PROGRAM_CHANGE)
                channel2Programs.get(shortMessage.getChannel()).put(tick, shortMessage.getData1());

            if (!(message instanceof MetaMessage metaMessage))
                continue;

            byte[] data = metaMessage.getData();

            if (metaMessage.getType() == MusicSetting.SONG_MIDI_META_TEMPO
                    && data.length >= MusicSetting.SONG_MIDI_TEMPO_BYTES)
                tick2Bpm.put(tick, toBpm(data));

            if (metaMessage.getType() == MusicSetting.SONG_MIDI_META_TIME_SIGNATURE
                    && data.length >= MusicSetting.SONG_MIDI_SIGNATURE_BYTES)
                tick2Meter.putIfAbsent(tick, data);

            if (metaMessage.getType() == MusicSetting.SONG_MIDI_META_KEY_SIGNATURE
                    && data.length >= MusicSetting.SONG_MIDI_SIGNATURE_BYTES)
                tick2Key.putIfAbsent(tick, data);
        }
    }

    private static void readParts(
            Track track,
            int trackIndex,
            String trackName,
            int resolution,
            ObjectArrayList<Int2IntRBTreeMap> channel2Programs,
            InstrumentManager instrumentManager,
            ObjectArrayList<SongLaneStruct> lanes,
            ObjectArrayList<SongClipStruct> clips,
            File file) {

        ObjectArrayList<IntArrayList> channel2Notes = new ObjectArrayList<>();
        int[] channel2Volume = new int[MusicSetting.SONG_MIDI_CHANNEL_COUNT];
        int[] channel2Pan = new int[MusicSetting.SONG_MIDI_CHANNEL_COUNT];

        for (int channel = 0; channel < MusicSetting.SONG_MIDI_CHANNEL_COUNT; channel++) {
            channel2Notes.add(new IntArrayList());
            channel2Volume[channel] = EngineSetting.INDEX_NOT_FOUND;
            channel2Pan[channel] = EngineSetting.INDEX_NOT_FOUND;
        }

        readNotes(track, resolution, channel2Notes, channel2Volume, channel2Pan);

        int parts = 0;

        for (int channel = 0; channel < MusicSetting.SONG_MIDI_CHANNEL_COUNT; channel++)
            if (!channel2Notes.get(channel).isEmpty())
                parts++;

        for (int channel = 0; channel < MusicSetting.SONG_MIDI_CHANNEL_COUNT; channel++) {

            IntArrayList notes = channel2Notes.get(channel);

            if (notes.isEmpty())
                continue;

            if (lanes.size() == MusicSetting.SONG_LANE_COUNT)
                throw new InternalException("MIDI file plays more than " + MusicSetting.SONG_LANE_COUNT
                        + " parts (a part is a track and channel that plays notes): " + file.getAbsolutePath());

            String laneName = trackName != null
                    ? trackName
                    : String.format(MusicSetting.SONG_MIDI_LANE_NAME_FORMAT, trackIndex + 1);

            if (parts > 1)
                laneName = String.format(MusicSetting.SONG_MIDI_CHANNEL_NAME_FORMAT, laneName, channel + 1);

            int[] packed = notes.toIntArray();

            SongArpgUtility.sortNotes(packed);

            InstrumentHandle instrumentHandle = instrumentManager.getInstrumentHandleFromInstrumentID(
                    resolveInstrument(channel, packed[MusicSetting.SONG_NOTE_START], channel2Programs,
                            instrumentManager));
            SongClipStruct songClipStruct = new SongClipStruct(
                    SongClipKind.NOTES,
                    lanes.size(),
                    0,
                    findEnd(packed),
                    MusicSetting.DEFAULT_SONG_CLIP_OFFSET,
                    MusicSetting.DEFAULT_SONG_CLIP_MUTED,
                    MusicSetting.DEFAULT_SONG_CLIP_VOLUME,
                    MusicSetting.DEFAULT_SONG_CLIP_TRANSPOSE,
                    instrumentHandle.getInstrumentName(),
                    packed,
                    MusicSetting.SONG_REFERENCE_NONE,
                    MusicSetting.SONG_REFERENCE_NONE);

            songClipStruct.resolveInstrument(instrumentHandle.getInstrumentID());
            clips.add(songClipStruct);
            lanes.add(new SongLaneStruct(
                    laneName,
                    channel2Volume[channel] != EngineSetting.INDEX_NOT_FOUND
                            ? (float) channel2Volume[channel] / MusicSetting.SONG_MIDI_CONTROL_MAX
                            : MusicSetting.DEFAULT_SONG_LANE_VOLUME,
                    channel2Pan[channel] != EngineSetting.INDEX_NOT_FOUND
                            ? toPan(channel2Pan[channel])
                            : MusicSetting.DEFAULT_SONG_LANE_PAN,
                    MusicSetting.DEFAULT_SONG_LANE_MUTED,
                    MusicSetting.DEFAULT_SONG_LANE_SOLO));
        }
    }

    private static void readNotes(
            Track track,
            int resolution,
            ObjectArrayList<IntArrayList> channel2Notes,
            int[] channel2Volume,
            int[] channel2Pan) {

        int[][] channel2OpenTicks = new int[MusicSetting.SONG_MIDI_CHANNEL_COUNT][MusicSetting.NOTE_PITCH_COUNT];
        int[][] channel2OpenVelocities = new int[MusicSetting.SONG_MIDI_CHANNEL_COUNT][MusicSetting.NOTE_PITCH_COUNT];

        for (int channel = 0; channel < MusicSetting.SONG_MIDI_CHANNEL_COUNT; channel++)
            Arrays.fill(channel2OpenTicks[channel], EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < track.size(); i++) {

            MidiEvent event = track.get(i);

            if (!(event.getMessage() instanceof ShortMessage message))
                continue;

            int channel = message.getChannel();
            int tick = rescale(event.getTick(), resolution);
            int command = message.getCommand();
            boolean noteOn = command == ShortMessage.NOTE_ON && message.getData2() > 0;
            boolean noteOff = command == ShortMessage.NOTE_OFF
                    || (command == ShortMessage.NOTE_ON && message.getData2() == 0);

            if (command == ShortMessage.CONTROL_CHANGE)
                readControl(message, channel2Volume, channel2Pan);

            if (!noteOn && !noteOff)
                continue;

            int pitch = message.getData1();

            closeNote(channel2Notes.get(channel), channel2OpenTicks[channel], channel2OpenVelocities[channel], pitch,
                    tick);

            if (noteOn) {
                channel2OpenTicks[channel][pitch] = tick;
                channel2OpenVelocities[channel][pitch] = message.getData2();
            }
        }

        int end = rescale(track.ticks(), resolution);

        for (int channel = 0; channel < MusicSetting.SONG_MIDI_CHANNEL_COUNT; channel++)
            for (int pitch = 0; pitch < MusicSetting.NOTE_PITCH_COUNT; pitch++)
                closeNote(channel2Notes.get(channel), channel2OpenTicks[channel], channel2OpenVelocities[channel],
                        pitch, end);
    }

    private static void readControl(ShortMessage message, int[] channel2Volume, int[] channel2Pan) {

        int channel = message.getChannel();

        if (message.getData1() == MusicSetting.SONG_MIDI_CONTROL_VOLUME
                && channel2Volume[channel] == EngineSetting.INDEX_NOT_FOUND)
            channel2Volume[channel] = message.getData2();

        if (message.getData1() == MusicSetting.SONG_MIDI_CONTROL_PAN
                && channel2Pan[channel] == EngineSetting.INDEX_NOT_FOUND)
            channel2Pan[channel] = message.getData2();
    }

    private static void closeNote(IntArrayList notes, int[] openTicks, int[] openVelocities, int pitch, int tick) {

        int start = openTicks[pitch];

        if (start == EngineSetting.INDEX_NOT_FOUND)
            return;

        notes.add(start);
        notes.add(Math.max(1, tick - start));
        notes.add(pitch);
        notes.add(openVelocities[pitch]);
        openTicks[pitch] = EngineSetting.INDEX_NOT_FOUND;
    }

    private static short resolveInstrument(
            int channel,
            int firstTick,
            ObjectArrayList<Int2IntRBTreeMap> channel2Programs,
            InstrumentManager instrumentManager) {

        Int2IntSortedMap programs = channel2Programs.get(channel).headMap(firstTick + 1);
        int program = programs.isEmpty()
                ? MusicSetting.SONG_MIDI_PROGRAM_DEFAULT
                : programs.get(programs.lastIntKey());
        short instrumentID = channel == MusicSetting.SONG_MIDI_PERCUSSION_CHANNEL
                ? instrumentManager.getPercussionInstrumentID()
                : instrumentManager.getInstrumentIDFromMidiProgram(program);

        return instrumentID != MusicSetting.INSTRUMENT_NONE
                ? instrumentID
                : instrumentManager.getInstrumentIDFromInstrumentName(MusicSetting.SONG_DEFAULT_INSTRUMENT);
    }

    // Write \\

    public static int write(SongData songData, File file, InstrumentManager instrumentManager) {

        ObjectArrayList<SongCursorStruct> cursors = new ObjectArrayList<>();
        int count = SongFlattenUtility.flatten(songData, MusicSetting.SONG_LANE_ALL, cursors);
        Sequence sequence = createSequence();

        writeSettings(sequence.createTrack(), songData);

        Track[] laneTracks = new Track[songData.getLaneCount()];
        Int2IntOpenHashMap part2Channel = new Int2IntOpenHashMap();
        int soundClips = 0;

        for (int i = 0; i < laneTracks.length; i++) {
            laneTracks[i] = sequence.createTrack();
            addMeta(laneTracks[i], MusicSetting.SONG_MIDI_META_TRACK_NAME,
                    toLaneName(songData, i).getBytes(StandardCharsets.UTF_8), 0);
        }

        for (int i = 0; i < count; i++) {

            SongCursorStruct songCursorStruct = cursors.get(i);

            if (songCursorStruct.getKind() == SongClipKind.SOUND) {
                soundClips++;
                continue;
            }

            InstrumentHandle instrumentHandle = instrumentManager.getInstrumentHandleFromInstrumentID(
                    songCursorStruct.getInstrumentID());
            int channel =
                    resolveChannel(songData, songCursorStruct.getLane(), instrumentHandle,
                    laneTracks[songCursorStruct.getLane()],
                    part2Channel, file);

            writeNotes(laneTracks[songCursorStruct.getLane()], songCursorStruct, channel);
        }

        try {
            MidiSystem.write(sequence, MusicSetting.SONG_MIDI_FILE_TYPE, file);
        } catch (IOException e) {
            throw new InternalException("Failed to write MIDI file: " + file.getAbsolutePath() + " ("
                    + e.getMessage() + ")", e);
        }

        return soundClips;
    }

    private static Sequence createSequence() {
        try {
            return new Sequence(Sequence.PPQ, MusicSetting.SONG_TICKS_PER_BEAT);
        } catch (InvalidMidiDataException e) {
            throw new InternalException("Failed to start a MIDI sequence (" + e.getMessage() + ")", e);
        }
    }

    private static void writeSettings(Track track, SongData songData) {

        addMeta(track, MusicSetting.SONG_MIDI_META_TRACK_NAME,
                songData.getDisplayName().getBytes(StandardCharsets.UTF_8), 0);
        addMeta(track, MusicSetting.SONG_MIDI_META_TIME_SIGNATURE, new byte[] {
                (byte) songData.getBeatsPerBar(),
                (byte) Integer.numberOfTrailingZeros(songData.getBeatUnit()),
                (byte) MusicSetting.SONG_MIDI_TIME_SIGNATURE_CLOCKS,
                (byte) MusicSetting.SONG_MIDI_TIME_SIGNATURE_32NDS }, 0);

        if (songData.getKeyScale() == NoteScale.MAJOR || songData.getKeyScale() == NoteScale.MINOR)
            addMeta(track, MusicSetting.SONG_MIDI_META_KEY_SIGNATURE, toKeySignature(songData), 0);

        SongTempoStruct songTempoStruct = songData.getTempo();

        for (int i = 0; i < songTempoStruct.getChangeCount(); i++)
            addMeta(track, MusicSetting.SONG_MIDI_META_TEMPO, toTempoBytes(songTempoStruct.getBpm(i)),
                    songTempoStruct.getTick(i));
    }

    private static int resolveChannel(
            SongData songData,
            int lane,
            InstrumentHandle instrumentHandle,
            Track track,
            Int2IntOpenHashMap part2Channel,
            File file) {

        int part = instrumentHandle.isPercussion()
                ? EngineSetting.INDEX_NOT_FOUND
                : lane * EngineSetting.REGISTRY_SHORT_ID_COUNT + instrumentHandle.getInstrumentID();

        if (part2Channel.containsKey(part))
            return part2Channel.get(part);

        int melodicParts = part2Channel.size() - (part2Channel.containsKey(EngineSetting.INDEX_NOT_FOUND) ? 1 : 0);
        int channel = instrumentHandle.isPercussion()
                ? MusicSetting.SONG_MIDI_PERCUSSION_CHANNEL
                : melodicParts < MusicSetting.SONG_MIDI_PERCUSSION_CHANNEL ? melodicParts : melodicParts + 1;

        if (channel >= MusicSetting.SONG_MIDI_CHANNEL_COUNT)
            throw new InternalException("Song \"" + songData.getSongName() + "\" plays more lane and instrument parts "
                    + "than MIDI has channels for (" + (MusicSetting.SONG_MIDI_CHANNEL_COUNT - 1)
                    + ", with channel 10 kept for percussion): " + file.getAbsolutePath());

        SongLaneStruct songLaneStruct = songData.getLane(lane);
        int program = instrumentHandle.getMidiProgram() != MusicSetting.INSTRUMENT_MIDI_PROGRAM_NONE
                ? instrumentHandle.getMidiProgram()
                : MusicSetting.SONG_MIDI_PROGRAM_DEFAULT;

        part2Channel.put(part, channel);
        addShort(track, ShortMessage.PROGRAM_CHANGE, channel, program, 0, 0);
        addShort(track, ShortMessage.CONTROL_CHANGE, channel, MusicSetting.SONG_MIDI_CONTROL_VOLUME,
                Math.round(songLaneStruct.getVolume() * MusicSetting.SONG_MIDI_CONTROL_MAX), 0);
        addShort(track, ShortMessage.CONTROL_CHANGE, channel, MusicSetting.SONG_MIDI_CONTROL_PAN,
                Math.clamp(MusicSetting.SONG_MIDI_PAN_CENTRE
                        + Math.round(songLaneStruct.getPan() * MusicSetting.SONG_MIDI_PAN_RANGE), 0,
                        MusicSetting.SONG_MIDI_CONTROL_MAX), 0);

        return channel;
    }

    private static void writeNotes(Track track, SongCursorStruct songCursorStruct, int channel) {

        SongClipStruct songClipStruct = songCursorStruct.getClip();

        for (int note = 0; note < songClipStruct.getNoteCount(); note++) {

            int pitch = songCursorStruct.getNotePitch(note);

            if (!songCursorStruct.playsNote(note) || pitch < MusicSetting.NOTE_PITCH_MIN
                    || pitch > MusicSetting.NOTE_PITCH_MAX)
                continue;

            addShort(track, ShortMessage.NOTE_ON, channel, pitch, songClipStruct.getNoteVelocity(note),
                    songCursorStruct.getNoteTick(note));
            addShort(track, ShortMessage.NOTE_OFF, channel, pitch, 0, songCursorStruct.getNoteEndTick(note));
        }
    }

    private static void addShort(Track track, int command, int channel, int data1, int data2, long tick) {
        try {
            track.add(new MidiEvent(new ShortMessage(command, channel, data1, data2), tick));
        } catch (InvalidMidiDataException e) {
            throw new InternalException("Failed to write a MIDI event (" + e.getMessage() + ")", e);
        }
    }

    private static void addMeta(Track track, int type, byte[] data, long tick) {
        try {
            track.add(new MidiEvent(new MetaMessage(type, data, data.length), tick));
        } catch (InvalidMidiDataException e) {
            throw new InternalException("Failed to write a MIDI event (" + e.getMessage() + ")", e);
        }
    }

    // Utility \\

    private static int rescale(long tick, int resolution) {
        return (int) ((tick * MusicSetting.SONG_TICKS_PER_BEAT + resolution / EngineSetting.HALVES_PER_WHOLE)
                / resolution);
    }

    private static float toBpm(byte[] data) {

        int microseconds = 0;

        for (int i = 0; i < MusicSetting.SONG_MIDI_TEMPO_BYTES; i++)
            microseconds = (microseconds << MusicSetting.SONG_MIDI_BYTE_BITS)
                    | (data[i] & MusicSetting.SONG_MIDI_BYTE_MASK);

        double bpm = MusicSetting.SONG_MIDI_MICROSECONDS_PER_MINUTE / Math.max(1, microseconds);

        return (float) Math.clamp(Math.round(bpm * MusicSetting.SONG_MIDI_BPM_SCALE)
                / MusicSetting.SONG_MIDI_BPM_SCALE, MusicSetting.SONG_BPM_MIN, MusicSetting.SONG_BPM_MAX);
    }

    private static byte[] toTempoBytes(float bpm) {

        int microseconds = (int) Math.round(MusicSetting.SONG_MIDI_MICROSECONDS_PER_MINUTE / bpm);
        byte[] data = new byte[MusicSetting.SONG_MIDI_TEMPO_BYTES];

        for (int i = data.length - 1; i >= 0; i--) {
            data[i] = (byte) (microseconds & MusicSetting.SONG_MIDI_BYTE_MASK);
            microseconds >>= MusicSetting.SONG_MIDI_BYTE_BITS;
        }

        return data;
    }

    private static int toKeyRoot(byte sharps, byte mode) {

        int majorRoot = Math.floorMod(sharps * MusicSetting.SONG_MIDI_KEY_FIFTH_STEPS,
                MusicSetting.NOTE_SEMITONES_PER_OCTAVE);

        return mode == MusicSetting.SONG_MIDI_KEY_MINOR
                ? Math.floorMod(majorRoot + MusicSetting.SONG_MIDI_KEY_MINOR_STEPS,
                        MusicSetting.NOTE_SEMITONES_PER_OCTAVE)
                : majorRoot;
    }

    private static byte[] toKeySignature(SongData songData) {

        boolean minor = songData.getKeyScale() == NoteScale.MINOR;
        int majorRoot = minor
                ? Math.floorMod(songData.getKeyRoot() - MusicSetting.SONG_MIDI_KEY_MINOR_STEPS,
                        MusicSetting.NOTE_SEMITONES_PER_OCTAVE)
                : songData.getKeyRoot();
        int sharps = 0;

        for (int count = 0; count <= MusicSetting.SONG_MIDI_KEY_SHARPS_MAX; count++) {

            if (Math.floorMod(count * MusicSetting.SONG_MIDI_KEY_FIFTH_STEPS,
                    MusicSetting.NOTE_SEMITONES_PER_OCTAVE) == majorRoot) {
                sharps = count;
                break;
            }

            if (Math.floorMod(-count * MusicSetting.SONG_MIDI_KEY_FIFTH_STEPS,
                    MusicSetting.NOTE_SEMITONES_PER_OCTAVE) == majorRoot) {
                sharps = -count;
                break;
            }
        }

        return new byte[] { (byte) sharps,
                (byte) (minor ? MusicSetting.SONG_MIDI_KEY_MINOR : MusicSetting.SONG_MIDI_KEY_MAJOR) };
    }

    private static float toPan(int control) {
        return Math.clamp((float) (control - MusicSetting.SONG_MIDI_PAN_CENTRE) / MusicSetting.SONG_MIDI_PAN_RANGE,
                -1f, 1f);
    }

    private static SongTempoStruct toTempo(Int2FloatRBTreeMap tick2Bpm) {

        int[] ticks = tick2Bpm.keySet().toIntArray();
        float[] bpms = tick2Bpm.values().toFloatArray();

        return new SongTempoStruct(ticks, bpms);
    }

    private static String findTrackName(Track track) {

        for (int i = 0; i < track.size(); i++)
            if (track.get(i).getMessage() instanceof MetaMessage metaMessage
                    && metaMessage.getType() == MusicSetting.SONG_MIDI_META_TRACK_NAME)
                return new String(metaMessage.getData(), StandardCharsets.UTF_8).trim();

        return null;
    }

    private static boolean playsNotes(Track track) {

        for (int i = 0; i < track.size(); i++)
            if (track.get(i).getMessage() instanceof ShortMessage message
                    && message.getCommand() == ShortMessage.NOTE_ON && message.getData2() > 0)
                return true;

        return false;
    }

    private static String toLaneName(SongData songData, int lane) {

        String name = songData.getLane(lane).getName();

        return name.isEmpty() ? String.format(MusicSetting.SONG_MIDI_LANE_NAME_FORMAT, lane + 1) : name;
    }

    private static int findEnd(int[] notes) {

        int end = 1;

        for (int at = 0; at < notes.length; at += MusicSetting.SONG_NOTE_STRIDE)
            end = Math.max(end, notes[at + MusicSetting.SONG_NOTE_START] + notes[at + MusicSetting.SONG_NOTE_LENGTH]);

        return end;
    }
}

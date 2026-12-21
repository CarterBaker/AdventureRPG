package application.bootstrap.musicpipeline;

public class MusicSetting {

    /*
     * Every constant the music pipeline owns: notes, scales, note sets, instruments, the sampler, songs, MIDI,
     * performance, the songbook menus, playing and the music played in the world.
     */

    // Note Set Manager
    public static final byte NOTE_SET_SAMPLES_UNLOADED = 0;
    public static final byte NOTE_SET_SAMPLES_LOADING = 1;
    public static final byte NOTE_SET_SAMPLES_READY = 2;

    // Note Set Loader
    public static final String NOTE_SET_PATH = "notesets";

    // Note Set Builder
    public static final float DEFAULT_NOTE_VELOCITY_TRACKING = 1f;
    public static final int NOTE_PITCH_COUNT = 128;
    public static final int NOTE_VELOCITY_MIN = 1;
    public static final int NOTE_VELOCITY_MAX = 127;
    public static final int DEFAULT_NOTE_ROUND_ROBIN = 0;
    public static final int DEFAULT_NOTE_ROUND_ROBIN_COUNT = 1;
    public static final float DEFAULT_NOTE_TUNE = 0f;
    public static final float NOTE_SET_MAX_TUNE = 100f;
    public static final float DEFAULT_NOTE_VOLUME = 0f;
    public static final float NOTE_SET_MIN_VOLUME = -96f;
    public static final float NOTE_SET_MAX_VOLUME = 0f;
    public static final int NOTE_SET_MAX_TRANSPOSE = 12;
    public static final int NOTE_PITCH_MIN = 0;
    public static final int NOTE_PITCH_MAX = 127;
    public static final float DEFAULT_NOTE_ATTACK = 0f;
    public static final float DEFAULT_NOTE_HOLD = 0f;
    public static final float DEFAULT_NOTE_DECAY = 0f;
    public static final float DEFAULT_NOTE_SUSTAIN = 1f;
    public static final float DEFAULT_NOTE_RELEASE = 0.001f;
    public static final float NOTE_ENVELOPE_MAX_SECONDS = 100f;
    public static final String NOTE_SET_KEY_REGIONS = "regions";
    public static final String NOTE_SET_KEY_VELOCITY_TRACKING = "velocity_tracking";
    public static final String NOTE_SET_KEY_SOUND = "sound";
    public static final String NOTE_SET_KEY_ROOT = "root";
    public static final String NOTE_SET_KEY_LOW = "low";
    public static final String NOTE_SET_KEY_HIGH = "high";
    public static final String NOTE_SET_KEY_VELOCITY_LOW = "velocity_low";
    public static final String NOTE_SET_KEY_VELOCITY_HIGH = "velocity_high";
    public static final String NOTE_SET_KEY_ROUND_ROBIN = "round_robin";
    public static final String NOTE_SET_KEY_ROUND_ROBIN_COUNT = "round_robin_count";
    public static final String NOTE_SET_KEY_TUNE = "tune";
    public static final String NOTE_SET_KEY_VOLUME = "volume";
    public static final String NOTE_SET_KEY_LOOP_MODE = "loop_mode";
    public static final String NOTE_SET_KEY_ENVELOPE = "envelope";
    public static final String NOTE_SET_KEY_ATTACK = "attack";
    public static final String NOTE_SET_KEY_HOLD = "hold";
    public static final String NOTE_SET_KEY_DECAY = "decay";
    public static final String NOTE_SET_KEY_SUSTAIN = "sustain";
    public static final String NOTE_SET_KEY_RELEASE = "release";

    // Note Utility
    public static final String[] NOTE_NAMES = { "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B" };
    public static final int NOTE_SEMITONES_PER_OCTAVE = 12;
    public static final int NOTE_OCTAVE_OFFSET = 1;
    public static final int NOTE_NAME_MIN_LENGTH = 2;
    public static final String NOTE_LETTERS = "CDEFGAB";
    public static final int[] NOTE_LETTER_STEPS = { 0, 2, 4, 5, 7, 9, 11 };
    public static final String NOTE_ACCIDENTALS = "#b";
    public static final char NOTE_SHARP = '#';
    public static final float NOTE_CENTS_PER_OCTAVE = 1200f;
    public static final float NOTE_DECIBELS_PER_GAIN_DECADE = 20f;
    public static final double NOTE_OCTAVE_FREQUENCY_RATIO = 2.0;
    public static final double NOTE_DECIBEL_GAIN_BASE = 10.0;

    // Instrument Manager
    public static final int INSTRUMENT_MIDI_PROGRAM_MAX = 127;
    public static final short INSTRUMENT_NONE = 0;
    public static final int INSTRUMENT_MIDI_PROGRAM_NONE = -1;

    // Instrument Loader
    public static final String INSTRUMENT_PATH = "instruments";

    // Instrument Builder
    public static final int DEFAULT_INSTRUMENT_POLYPHONY = 16;
    public static final int SAMPLER_NOTE_COUNT = 32;
    public static final float DEFAULT_INSTRUMENT_VOLUME = 1f;
    public static final String INSTRUMENT_DISPLAY_NAME_NONE = "";
    public static final boolean DEFAULT_INSTRUMENT_PERCUSSION = false;
    public static final String INSTRUMENT_KEY_NOTE_SET = "note_set";
    public static final String INSTRUMENT_KEY_LOW = "low";
    public static final String INSTRUMENT_KEY_HIGH = "high";
    public static final String INSTRUMENT_KEY_POLYPHONY = "polyphony";
    public static final String INSTRUMENT_KEY_VOLUME = "volume";
    public static final String INSTRUMENT_KEY_MIDI_PROGRAM = "midi_program";
    public static final String INSTRUMENT_KEY_DISPLAY_NAME = "display_name";
    public static final String INSTRUMENT_KEY_PERCUSSION = "percussion";
    public static final String INSTRUMENT_KEY_RIGS = "rigs";
    public static final String INSTRUMENT_KEY_HOLD = "hold";
    public static final String INSTRUMENT_KEY_PLAY = "play";

    // Sampler Manager
    public static final float SAMPLER_NOTE_FULL_VOLUME = 1f;
    public static final int SAMPLER_ROUND_ROBIN_MASK = 0x7FFFFFFF;
    public static final int SAMPLER_NOTE_SLOT_BITS = 8;
    public static final int SAMPLER_NOTE_SLOT_MASK = (1 << SAMPLER_NOTE_SLOT_BITS) - 1;

    // Note Envelope Utility
    public static final double NOTE_ENVELOPE_CURVE = 2.0;

    // Sampler Note Struct
    public static final int SAMPLER_NOTE_GENERATION_MASK = 0x7FFFFF;

    // Song Manager
    public static final String SONG_USER_FILE_EXTENSION = "mid";

    // Song Midi Utility
    public static final int SONG_MIDI_CHANNEL_COUNT = 16;
    public static final float SONG_MIDI_DEFAULT_BPM = 120f;
    public static final short SONG_NONE = 0;
    public static final int SONG_BEATS_PER_BAR_MAX = 32;
    public static final int DEFAULT_SONG_BEATS_PER_BAR = 4;
    public static final int SONG_BEAT_UNIT_MAX = 32;
    public static final int DEFAULT_SONG_BEAT_UNIT = 4;
    public static final int DEFAULT_SONG_KEY_ROOT = 0;
    public static final int SONG_MIDI_KEY_MINOR = 1;
    public static final int SONG_MIDI_META_TEMPO = 0x51;
    public static final int SONG_MIDI_TEMPO_BYTES = 3;
    public static final int SONG_MIDI_META_TIME_SIGNATURE = 0x58;
    public static final int SONG_MIDI_SIGNATURE_BYTES = 2;
    public static final int SONG_MIDI_META_KEY_SIGNATURE = 0x59;
    public static final int SONG_LANE_COUNT = 16;
    public static final String SONG_MIDI_LANE_NAME_FORMAT = "Track %d";
    public static final String SONG_MIDI_CHANNEL_NAME_FORMAT = "%s Ch %d";
    public static final int SONG_NOTE_START = 0;
    public static final int DEFAULT_SONG_CLIP_OFFSET = 0;
    public static final boolean DEFAULT_SONG_CLIP_MUTED = false;
    public static final float DEFAULT_SONG_CLIP_VOLUME = 1f;
    public static final int DEFAULT_SONG_CLIP_TRANSPOSE = 0;
    public static final String SONG_REFERENCE_NONE = "";
    public static final int SONG_MIDI_CONTROL_MAX = 127;
    public static final float DEFAULT_SONG_LANE_VOLUME = 1f;
    public static final float DEFAULT_SONG_LANE_PAN = 0f;
    public static final boolean DEFAULT_SONG_LANE_MUTED = false;
    public static final boolean DEFAULT_SONG_LANE_SOLO = false;
    public static final int SONG_MIDI_CONTROL_VOLUME = 7;
    public static final int SONG_MIDI_CONTROL_PAN = 10;
    public static final int SONG_MIDI_PROGRAM_DEFAULT = 0;
    public static final int SONG_MIDI_PERCUSSION_CHANNEL = 9;
    public static final String SONG_DEFAULT_INSTRUMENT = "FolkHarp";
    public static final int SONG_LANE_ALL = -1;
    public static final int SONG_MIDI_META_TRACK_NAME = 0x03;
    public static final int SONG_MIDI_FILE_TYPE = 1;
    public static final int SONG_TICKS_PER_BEAT = 480;
    public static final int SONG_MIDI_TIME_SIGNATURE_CLOCKS = 24;
    public static final int SONG_MIDI_TIME_SIGNATURE_32NDS = 8;
    public static final int SONG_MIDI_PAN_CENTRE = 64;
    public static final int SONG_MIDI_PAN_RANGE = 63;
    public static final int SONG_MIDI_BYTE_BITS = 8;
    public static final int SONG_MIDI_BYTE_MASK = 0xFF;
    public static final double SONG_MIDI_MICROSECONDS_PER_MINUTE = 60_000_000.0;
    public static final double SONG_MIDI_BPM_SCALE = 1000.0;
    public static final float SONG_BPM_MIN = 20f;
    public static final float SONG_BPM_MAX = 999f;
    public static final int SONG_MIDI_KEY_FIFTH_STEPS = 7;
    public static final int SONG_MIDI_KEY_MINOR_STEPS = 9;
    public static final int SONG_MIDI_KEY_SHARPS_MAX = 7;
    public static final int SONG_MIDI_KEY_MAJOR = 0;
    public static final int SONG_NOTE_STRIDE = 4;
    public static final int SONG_NOTE_LENGTH = 1;

    // Song Loader
    public static final String SONG_PATH = "songs";

    // Song Builder
    public static final String SONG_DISPLAY_NAME_NONE = "";
    public static final String SONG_LOOP_SEPARATOR = " > ";

    // Note Scale
    public static final int[] NOTE_SCALE_MAJOR = { 0, 2, 4, 5, 7, 9, 11 };
    public static final int[] NOTE_SCALE_MINOR = { 0, 2, 3, 5, 7, 8, 10 };
    public static final int[] NOTE_SCALE_HARMONIC_MINOR = { 0, 2, 3, 5, 7, 8, 11 };
    public static final int[] NOTE_SCALE_MELODIC_MINOR = { 0, 2, 3, 5, 7, 9, 11 };
    public static final int[] NOTE_SCALE_MAJOR_PENTATONIC = { 0, 2, 4, 7, 9 };
    public static final int[] NOTE_SCALE_MINOR_PENTATONIC = { 0, 3, 5, 7, 10 };
    public static final int[] NOTE_SCALE_BLUES = { 0, 3, 5, 6, 7, 10 };
    public static final int[] NOTE_SCALE_DORIAN = { 0, 2, 3, 5, 7, 9, 10 };
    public static final int[] NOTE_SCALE_PHRYGIAN = { 0, 1, 3, 5, 7, 8, 10 };
    public static final int[] NOTE_SCALE_LYDIAN = { 0, 2, 4, 6, 7, 9, 11 };
    public static final int[] NOTE_SCALE_MIXOLYDIAN = { 0, 2, 4, 5, 7, 9, 10 };
    public static final int[] NOTE_SCALE_LOCRIAN = { 0, 1, 3, 5, 6, 8, 10 };
    public static final int[] NOTE_SCALE_CHROMATIC = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 };

    // Song Arpg Utility
    public static final int SONG_KEY_ROOT_MAX = 11;
    public static final String SONG_LANE_NAME_NONE = "";
    public static final int SONG_CLIP_MAX_TRANSPOSE = 48;
    public static final String SONG_KEY_TICK = "tick";
    public static final String SONG_KEY_BPM = "bpm";
    public static final String SONG_KEY_VOLUME = "volume";
    public static final String SONG_KEY_PAN = "pan";
    public static final String SONG_KEY_NAME = "name";
    public static final String SONG_KEY_MUTED = "muted";
    public static final String SONG_KEY_SOLO = "solo";
    public static final String SONG_KEY_DISPLAY_NAME = "display_name";
    public static final String SONG_KEY_TEMPOS = "tempos";
    public static final String SONG_KEY_BEATS_PER_BAR = "beats_per_bar";
    public static final String SONG_KEY_BEAT_UNIT = "beat_unit";
    public static final String SONG_KEY_KEY_ROOT = "key_root";
    public static final String SONG_KEY_KEY_SCALE = "key_scale";
    public static final String SONG_KEY_LANES = "lanes";
    public static final String SONG_KEY_CLIPS = "clips";
    public static final String SONG_KEY_KIND = "kind";
    public static final String SONG_KEY_LANE = "lane";
    public static final String SONG_KEY_START = "start";
    public static final String SONG_KEY_LENGTH = "length";
    public static final String SONG_KEY_OFFSET = "offset";
    public static final String SONG_KEY_TRANSPOSE = "transpose";
    public static final String SONG_KEY_INSTRUMENT = "instrument";
    public static final String SONG_KEY_NOTES = "notes";
    public static final String SONG_KEY_SONG = "song";
    public static final String SONG_KEY_SOUND = "sound";

    // Song Clip Struct
    public static final int SONG_NOTE_PITCH = 2;
    public static final int SONG_NOTE_VELOCITY = 3;

    // Song Data
    public static final int SONG_QUARTER_NOTE_UNIT = 4;

    // Song Tempo Struct
    public static final double SONG_SECONDS_PER_MINUTE = 60.0;

    // Performance Instance
    public static final int PERFORMANCE_KEY_COUNT = 13;
    public static final float PERFORMANCE_PLAY_LINGER_SECONDS = 0.4f;
    public static final int PERFORMANCE_VELOCITY_DEFAULT = 100;
    public static final int PERFORMANCE_VELOCITY_STEP = 10;
    public static final int PERFORMANCE_KEY_CENTRE = 6;

    // Sampler Mix Utility
    public static final int SAMPLER_MIX_CHANNELS = 2;

    // Song Playback Instance
    public static final int SONG_PLAYBACK_HELD_NOTE_COUNT = SAMPLER_NOTE_COUNT;
    public static final int SONG_PLAYBACK_START_TICK = -1;

    // Songbook Menus
    public static final String MENU_SONGBOOK = "SongbookMenu/Songbook";
    public static final String MENU_SONGBOOK_SONG_ROW = "SongbookMenu/song_row";
    public static final String MENU_SONGBOOK_PART_ROW = "SongbookMenu/part_row";
    public static final String MENU_SONGBOOK_SECTION = "SongbookMenu/song_section";
    public static final String MENU_SONGBOOK_EMPTY_NOTICE = "SongbookMenu/song_list_empty";
    public static final String MENU_PLAYING = "SongbookMenu/Playing";
    public static final String MENU_PLAYING_NOTICE = "SongbookMenu/Notice";
    public static final String ELEMENT_SONGBOOK_SONG_ROW_LABEL = "song_row_label";
    public static final String ELEMENT_SONGBOOK_PART_ROW_LABEL = "part_row_label";
    public static final int ENTRY_SONGBOOK_LIST = 0;
    public static final int ENTRY_SONGBOOK_TITLE = 1;
    public static final int ENTRY_PLAYING_TITLE = 0;
    public static final int ENTRY_PLAYING_DETAIL = 1;
    public static final int ENTRY_PLAYING_HINT = 2;
    public static final int ENTRY_PLAYING_NOTICE = 0;

    // Songbook Text
    public static final String SONGBOOK_TITLE = "Songbook";
    public static final String SONGBOOK_SECTION_SONGS = "Songs";
    public static final String SONGBOOK_SECTION_USER_SONGS = "My Songs";
    public static final String SONGBOOK_SECTION_PARTS = "Parts";
    public static final String SONGBOOK_EMPTY_SONGS = "No songs";
    public static final String SONGBOOK_EMPTY_USER_SONGS = "Put .mid files in My Games/AdventureRPG/Songs";
    public static final String SONGBOOK_EMPTY_PARTS = "This song has no parts to play";
    public static final String SONGBOOK_PART_FORMAT = "Part %d";

    // Instrument System
    public static final String PLAYING_DETAIL_FORMAT = "%s to %s, loudness %d";
    public static final String PLAYING_HINT_FORMAT = "%s Songbook   %s Leave";
    public static final String PLAYING_SONG_FORMAT = "%s Songbook   %s Leave   (playing a song)";
    public static final String PLAYING_NOTICE_RACE = "Your race can't play this.";
    public static final float PLAYING_NOTICE_SECONDS = 2.5f;

    // Music Sound System
    public static final long SOUND_MUSIC_RANDOM_SEED = 0x4D555349L;
    public static final float SOUND_MUSIC_GAP_SECONDS_MIN = 45f;
    public static final float SOUND_MUSIC_GAP_SECONDS_MAX = 150f;
    public static final float SOUND_MUSIC_FIRST_GAP_SECONDS = 8f;
    public static final String SOUND_CUE_MUSIC_MENU = "music/MainMenu";
    public static final String SOUND_CUE_MUSIC_DAY = "music/Day";
    public static final String SOUND_CUE_MUSIC_NIGHT = "music/Night";
}

package editor.bootstrap.recorderpipeline;

import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecorderCurveProperty;

public class RecorderSetting {

    /*
     * Every constant the recorder pipeline owns, labelled by class in the order the pipeline creates and runs them:
     * recordings, their branches and channels, then the systems the Recorder, Timeline, Keys, Key Graph and Filters
     * windows create.
     */

    // Recorder Manager
    public static final String RECORDER_EXPORT_DIRECTORY = "Export";
    public static final int RECORDER_KEY_LAYER_NONE = -2;
    public static final String RECORDER_STATUS_READY = "Ready";
    public static final int RECORDER_RESUME_FRAMES = 2;
    public static final String RECORDER_STATUS_SUSPENDED = "Export paused with the game: close the pause menu";
    public static final String RECORDER_STATUS_RECORDING = "Recording ";
    public static final String RECORDER_STATUS_PLAYING = "Playing";
    public static final String RECORDER_STATUS_PAUSED = "Paused";
    public static final String RECORDER_STATUS_EXPORTING = "Exporting ";
    public static final String RECORDER_STATUS_WRONG_WORLD = "This recording was made in another world: ";
    public static final String RECORDER_STATUS_NO_DEV_WINDOW = "Open a Preview tab to record or play";
    public static final String RECORDER_STATUS_AUTO_KEY_ON =
            "Recording keys: every bone you pose is keyed at the playhead; press Record again to stop";
    public static final String RECORDER_STATUS_AUTO_KEY_OFF = "Stopped recording keys";
    public static final String RECORDER_STATUS_NOTHING_ARMED = "Arm at least one channel to record";
    public static final String RECORDER_STATUS_LOOP_ON = "Loop on: playing runs round the range or the whole file";
    public static final String RECORDER_STATUS_LOOP_OFF = "Loop off";
    public static final String RECORDER_STATUS_STOPPED_HELD =
            "Stopped: the Preview holds at the playhead; Play picks up here, Stop again hands it back";
    public static final String RECORDER_STATUS_EXPORT_CANCELLED = "Export cancelled";
    public static final float RECORDER_MIN_TAKE_SECONDS = 0.1f;
    public static final String RECORDER_STATUS_TAKE_TOO_SHORT = "Take too short to keep";
    public static final String RECORDER_STATUS_TAKE_SAVED = "Saved take ";
    public static final float RECORDER_MIN_TIMELINE_SECONDS = 1f;
    public static final float RECORDER_TIMELINE_TAIL_SECONDS = 2f;
    public static final float RECORDER_TIMELINE_TAIL_SHARE = 0.1f;
    public static final float RECORDER_ZOOM_BUTTON_STEP = 2f;
    public static final String RECORDER_STATUS_NAME_TAKEN = "That name is taken or not a valid file name: ";
    public static final float RECORDER_DEFAULT_BPM = 120f;
    public static final String RECORDER_STATUS_MISSING = "Recording no longer exists: ";
    public static final String RECORDER_STATUS_UNREADABLE = "Recording could not be read: ";
    public static final String RECORDER_STATUS_OPENED = "Opened ";
    public static final String RECORDER_STATUS_LOOP_REFUSED = "Refused: it would nest a recording in itself: ";
    public static final String RECORDER_STATUS_SAVE_FAILED = "Could not save ";
    public static final String RECORDER_STATUS_DUPLICATED = "Copied and opened as ";
    public static final String RECORDER_STATUS_DELETE_FAILED = "Could not delete ";
    public static final String RECORDER_STATUS_DELETED = "Deleted ";
    public static final String RECORDER_STATUS_ANIMATION_UNREADABLE = "Cannot open animation: ";
    public static final String RECORDER_STATUS_ANIMATION_OPENED = "Opened animation ";
    public static final String RECORDER_STATUS_ANIMATION_CLOSED = "Animation deleted: ";
    public static final String RECORDER_STATUS_ANIMATION_SAVED = "Saved animation ";
    public static final String RECORDER_STATUS_ANIMATION_CONTENT =
            "An animation is content, not media: rename, copy or delete it in the Hierarchy; it never exports";
    public static final String RECORDER_GESTURE_ROW_PREFIX = "gesture/";
    public static final String RECORDER_STATUS_NO_TAKE = "Pick a take in the Palette tab first";
    public static final String RECORDER_STATUS_TAKE_DELETED = "Deleted take ";
    public static final String RECORDER_STATUS_PLACED = "Placed ";
    public static final String RECORDER_STATUS_NO_RECORDING_FOR_SOUND = "Open or make a recording to lay sounds on";
    public static final long RECORDER_DOUBLE_CLICK_MILLIS = 400L;
    public static final String RECORDER_STATUS_TRIMMED = "Trimmed ";
    public static final String RECORDER_STATUS_MOVED = "Moved ";
    public static final float[] RECORDER_TIME_RAMP_SECONDS = { 0f, 2f, 5f, 10f };
    public static final String RECORDER_STATUS_OUTSIDE_CLIP = "Move the playhead inside the clip first";
    public static final String RECORDER_STATUS_CUT = "Cut ";
    public static final float RECORDER_SNAP_PIXELS = 8f;
    public static final String RECORDER_STATUS_STAMPED = "Stamped ";
    public static final String RECORDER_STATUS_CLIP_REMOVED = "Removed a clip of ";
    public static final String RECORDER_STATUS_NESTED = "Nested the selection as ";
    public static final String RECORDER_STATUS_OTHER_WORLD =
            "Refused: a nested recording with a picture must be of this world, not ";
    public static final String RECORDER_STATUS_NO_CLIP = "Select a clip on the timeline first";
    public static final float RECORDER_EDGE_GRAB_PIXELS = 6f;
    public static final float RECORDER_NOTCH_GRAB_PIXELS = 5f;
    public static final float RECORDER_DRAG_THRESHOLD_PIXELS = 4f;
    public static final String RECORDER_STATUS_CUT_TOO_NEAR = "Too near the clip's end to cut there";
    public static final String RECORDER_STATUS_KEY_MOVED = "Moved a key of ";
    public static final String RECORDER_STATUS_KEYS_MOVED = "Moved keys of ";
    public static final String RECORDER_STATUS_NODE_CHANGED = "Now ";
    public static final String RECORDER_STATUS_ONLY_MOVEMENT = "The take moves only one way: change it instead";
    public static final String RECORDER_STATUS_NODE_REMOVED = "Removed ";
    public static final String RECORDER_STATUS_RETIMED = "Retimed ";
    public static final String RECORDER_STATUS_NO_NODE = "Click a node on a clip first";
    public static final int RECORDER_NOTE_VELOCITY = 100;
    public static final String RECORDER_STATUS_NOTE_PLACED = "Note laid: ";
    public static final float RECORDER_BPM_PRECISION = 1000f;
    public static final String RECORDER_STATUS_NO_RECORDING = "Open a media file from the Palette tab first";
    public static final String RECORDER_EXTENSION_SEPARATOR = ".";
    public static final String RECORDER_STATUS_MIDI_EXPORTED = "MIDI exported: ";
    public static final String RECORDER_STATUS_MIDI_EXPORTED_FORMAT =
            "MIDI exported: %s (%d sound clips left out: MIDI holds no sounds)";
    public static final String RECORDER_STATUS_MIDI_FAILED = "MIDI export failed: ";
    public static final String RECORDER_STATUS_RENDER_RUNNING = "A render is already running";
    public static final String RECORDER_EXPORT_SONG_DIRECTORY = "songs";
    public static final String RECORDER_EXPORT_SOUND_DIRECTORY = "sounds/music";
    public static final String RECORDER_STATUS_RENDERING_FORMAT = "Rendering: %d%%";
    public static final String RECORDER_KEYS_PROPERTIES_TITLE = "Keys";
    public static final String RECORDER_ANIMATION_PROPERTIES_TITLE = "Layer";
    public static final String RECORDER_TIMELINE_PROPERTIES_TITLE = "Mixer";
    public static final String RECORDER_STATUS_NOTHING_TO_UNDO = "Nothing to undo";
    public static final String RECORDER_STATUS_UNDONE = "Undone";
    public static final String RECORDER_STATUS_NOTHING_TO_REDO = "Nothing to redo";
    public static final String RECORDER_STATUS_REDONE = "Redone";
    public static final String RECORDER_HISTORY_ORIGIN_PREFIX = "the undo history of ";
    public static final int RECORDER_KEY_TRACK_SOUNDS = -1;
    public static final int RECORDER_KEY_ROW_SUMMARY = -4;
    public static final float RECORDER_KEY_GRAB_PIXELS = 6f;
    public static final int RECORDER_KEY_ROW_MOVEMENT = -2;
    public static final int RECORDER_KEY_ROW_GESTURES = -3;
    public static final float RECORDER_GRAPH_GRAB_PIXELS = 9f;
    public static final String RECORDER_STATUS_HANDLES_FREED = "Handles freed on ";
    public static final String RECORDER_STATUS_HANDLES_JOINED = "Handles joined on ";
    public static final String RECORDER_ROW_VALUE_NONE = "";
    public static final String RECORDER_STATUS_KEY_ADDED = "Keyed ";
    public static final String RECORDER_STATUS_KEYS_COPIED_FORMAT =
            "Copied %d keys: Paste Keys lays them at the playhead";
    public static final String RECORDER_STATUS_NOTHING_COPIED = "Copy some keys first";
    public static final String RECORDER_STATUS_PASTE_NO_VALUE =
            "This take holds none of the values the keys were copied from";
    public static final String RECORDER_STATUS_KEYS_PASTED = "Pasted keys on ";
    public static final String RECORDER_STATUS_LAST_KEY = "A value keeps at least one key: change its value instead";
    public static final String RECORDER_STATUS_KEY_DELETED = "Deleted a key of ";
    public static final String RECORDER_STATUS_KEYS_DELETED = "Deleted keys of ";
    public static final String RECORDER_STATUS_KEY_CHANGED = "Changed a key of ";
    public static final double RECORDER_ROW_KEYS_VALUE_STEP_SHARE = 0.01;
    public static final String RECORDER_STATUS_CURVE_REFIT = "Laid again from the recording: ";
    public static final double RECORDER_GRAPH_MARGIN_SHARE = 0.1;
    public static final String RECORDER_STATUS_TAKE_REFIT = "Laying every value again from the recording: ";
    public static final String RECORDER_KEY_STATUS_SEPARATOR = ": ";
    public static final String RECORDER_STATUS_NO_CURVE = "Click a value on the Keys pane first";
    public static final String RECORDER_STATUS_NO_KEY = "Click a key first";
    public static final float RECORDER_SOUND_GRAB_PIXELS = 4f;
    public static final String RECORDER_STATUS_SOUND_MOVED = "Moved sound ";
    public static final String RECORDER_STATUS_NO_LIBRARY_SOUND = "Select a sound in the Sound Library first";
    public static final String RECORDER_STATUS_NO_SOUND_LAYER = "This take holds no sound channel to add to";
    public static final String RECORDER_STATUS_SOUND_ADDED = "Added sound ";
    public static final String RECORDER_STATUS_SOUND_REPLACED = "Now plays ";
    public static final String RECORDER_STATUS_SOUND_REMOVED = "Removed sound ";
    public static final String RECORDER_STATUS_SOUNDS_REMOVED = "Removed every ";
    public static final float RECORDER_SOUND_VOLUME_MIN_PERCENT = 1f;
    public static final float RECORDER_SOUND_VOLUME_MAX_PERCENT = 100f;
    public static final float RECORDER_SOUND_PERCENT = 100f;
    public static final String RECORDER_STATUS_SOUND_CHANGED = "Changed sound ";
    public static final String RECORDER_SOUND_PERCENT_FORMAT = "%.0f";
    public static final float RECORDER_SOUND_PITCH_MIN_PERCENT = 25f;
    public static final float RECORDER_SOUND_PITCH_MAX_PERCENT = 400f;
    public static final float RECORDER_SOUND_MIN_LENGTH_SECONDS = 0.01f;
    public static final String RECORDER_SOUND_LENGTH_FORMAT = "%.2f";
    public static final String RECORDER_STATUS_NO_SOUND = "Click a sound on the Sounds layer first";
    public static final String RECORDER_STATUS_TRANSITION_PLACED = "Laid transition ";
    public static final String RECORDER_STATUS_TRANSITION_CHANGED = "Changed transition ";
    public static final String RECORDER_STATUS_TRANSITION_REMOVED = "Removed transition ";
    public static final String RECORDER_TRANSITION_SECONDS_FORMAT = "%.2f";
    public static final String RECORDER_STATUS_NO_TRANSITION = "Click a transition on a clip first";
    public static final String RECORDER_STATUS_FILTER_PLACED = "Laid filter ";
    public static final String RECORDER_STATUS_FILTER_REMOVED = "Removed filter ";
    public static final int[] RECORDER_EXPORT_HEIGHTS = { 720, 1080, 1440, 2160 };
    public static final int[] RECORDER_EXPORT_WIDTHS = { 1280, 1920, 2560, 3840 };
    public static final int[] RECORDER_EXPORT_FRAME_RATES = { 24, 30, 60 };
    public static final int[] RECORDER_EXPORT_MOTION_BLUR_SAMPLES = { 1, 2, 4, 8 };
    public static final float RECORDER_TIME_UNSET = -1f;
    public static final String RECORDER_STATUS_EXPORT_WHILE_RECORDING = "Stop the take before exporting";
    public static final String RECORDER_STATUS_EXPORT_WHILE_PAUSED =
            "Close the pause menu in the Preview tab before exporting";
    public static final String RECORDER_STATUS_EXPORTED = "Exported ";
    public static final String RECORDER_STATUS_EXPORT_FAILED = "Export failed: ";
    public static final int RECORDER_FIRST_NAME_NUMBER = 1;
    public static final String RECORDER_VIDEO_NAME_SEPARATOR = "_";
    public static final String RECORDER_DEFAULT_NAME_PREFIX = "Recording";
    public static final String RECORDER_TAKE_NAME_PREFIX = "Take ";
    public static final int RECORDER_NAME_MAX_LENGTH = 32;
    public static final int RECORDER_LABEL_MAX_LENGTH = 48;
    public static final String RECORDER_STATUS_NOTHING_RECORDED = "Nothing recorded yet";
    public static final int RECORDER_SHOWN_LANES = 5;
    public static final int RECORDER_SHOWN_LANES_PAST_HIGHEST = 2;

    // Recording File Branch
    public static final String RECORDER_FILE_KEY_VERSION = "version";
    public static final int RECORDER_FILE_VERSION = 4;
    public static final String RECORDER_FILE_KEY_WORLD = "world";
    public static final String RECORDER_FILE_KEY_TEMPOS = "tempos";
    public static final String RECORDER_FILE_KEY_BEATS_PER_BAR = "beats_per_bar";
    public static final String RECORDER_FILE_KEY_BEAT_UNIT = "beat_unit";
    public static final String RECORDER_FILE_KEY_KEY_ROOT = "key_root";
    public static final String RECORDER_FILE_KEY_KEY_SCALE = "key_scale";
    public static final String RECORDER_FILE_KEY_LANES = "lanes";
    public static final String RECORDER_FILE_KEY_STATES = "states";
    public static final String RECORDER_FILE_KEY_ACTIONS = "actions";
    public static final String RECORDER_FILE_KEY_KEY_MODES = "key_modes";
    public static final String RECORDER_FILE_KEY_EXPORT = "export";
    public static final String RECORDER_FILE_KEY_TAKES = "takes";
    public static final String RECORDER_FILE_KEY_CLIPS = "clips";
    public static final String RECORDER_FILE_KEY_WIDTH = "width";
    public static final String RECORDER_FILE_KEY_HEIGHT = "height";
    public static final String RECORDER_FILE_KEY_FRAME_RATE = "frame_rate";
    public static final String RECORDER_FILE_KEY_FORMAT = "format";
    public static final String RECORDER_FILE_KEY_MOTION_BLUR = "motion_blur";
    public static final String RECORDER_FILE_KEY_SUPERSAMPLE = "supersample";
    public static final String RECORDER_FILE_KEY_RANGE_START = "range_start";
    public static final String RECORDER_FILE_KEY_RANGE_END = "range_end";
    public static final String RECORDER_FILE_KEY_NAME = "name";
    public static final String RECORDER_FILE_KEY_CHANNELS = "channels";
    public static final String RECORDER_FILE_KEY_DURATION = "duration";
    public static final String RECORDER_FILE_KEY_CAMERA = "camera";
    public static final String RECORDER_FILE_KEY_CAMERA_CURVES = "camera_curves";
    public static final String RECORDER_FILE_KEY_PLAYER = "player";
    public static final String RECORDER_FILE_KEY_RESIDENTS = "residents";
    public static final String RECORDER_FILE_KEY_PROJECTILES = "projectiles";
    public static final String RECORDER_FILE_KEY_VEHICLES = "vehicles";
    public static final String RECORDER_FILE_KEY_WEATHER = "weather";
    public static final String RECORDER_FILE_KEY_WEATHER_CURVES = "weather_curves";
    public static final String RECORDER_FILE_KEY_CLOCK = "clock";
    public static final String RECORDER_FILE_KEY_INTERFACE = "interface";
    public static final String RECORDER_FILE_KEY_SOUNDS = "sounds";
    public static final String RECORDER_FILE_KEY_TEMPLATE = "template";
    public static final String RECORDER_FILE_KEY_GENDER = "gender";
    public static final String RECORDER_FILE_KEY_TIME = "time";
    public static final String RECORDER_FILE_KEY_LOOK = "look";
    public static final String RECORDER_FILE_KEY_LOOKS = "looks";
    public static final String RECORDER_FILE_KEY_SAMPLES = "samples";
    public static final String RECORDER_FILE_KEY_CURVES = "curves";
    public static final String RECORDER_FILE_KEY_ITEM = "item";
    public static final String RECORDER_FILE_KEY_VEHICLE = "vehicle";
    public static final String RECORDER_FILE_KEY_MASTS = "masts";
    public static final String RECORDER_FILE_KEY_SAILS = "sails";
    public static final String RECORDER_FILE_KEY_DOORS = "doors";
    public static final String RECORDER_FILE_KEY_DRIVE = "drive";
    public static final String RECORDER_FILE_KEY_JUMPS = "jumps";
    public static final String RECORDER_FILE_KEY_PROPERTY = "property";
    public static final String RECORDER_FILE_KEY_PART = "part";
    public static final String RECORDER_FILE_KEY_KEYS = "keys";
    public static final int RECORDER_PACK_RECORDED_REVISION = 0;
    public static final String RECORDER_FILE_KEY_OVERLAY = "overlay";
    public static final String RECORDER_FILE_KEY_FRAMES = "frames";
    public static final String RECORDER_FILE_KEY_DATA = "data";
    public static final String RECORDER_FILE_KEY_NAMES = "names";
    public static final String RECORDER_FILE_KEY_EVENTS = "events";
    public static final String RECORDER_FILE_KEY_LANE = "lane";
    public static final String RECORDER_FILE_KEY_START = "start";
    public static final String RECORDER_FILE_KEY_IN = "in";
    public static final String RECORDER_FILE_KEY_OUT = "out";
    public static final String RECORDER_FILE_KEY_MUTED = "muted";
    public static final String RECORDER_FILE_KEY_TIME_RAMP = "time_ramp";
    public static final String RECORDER_FILE_KEY_FILTER = "filter";
    public static final String RECORDER_FILE_KEY_SOURCE = "source";
    public static final String RECORDER_FILE_KEY_TAKE = "take";
    public static final String RECORDER_FILE_KEY_RECORDING = "recording";
    public static final String RECORDER_FILE_KEY_SONG = "song";
    public static final String RECORDER_FILE_KEY_NOTES = "notes";
    public static final String RECORDER_FILE_KEY_SECONDS = "seconds";
    public static final String RECORDER_FILE_TRANSITION_PREFIX = "transition_";
    public static final int RECORDER_PLACE_SAMPLE_BYTES = Float.BYTES + Long.BYTES + Float.BYTES * 3;
    public static final int RECORDER_CAMERA_SAMPLE_BYTES = RECORDER_PLACE_SAMPLE_BYTES + Float.BYTES * 7;
    public static final int RECORDER_CURVE_KEY_BYTES = Float.BYTES * 3 + Double.BYTES * 3 + Integer.BYTES;
    public static final int RECORDER_BODY_SAMPLE_BYTES = RECORDER_PLACE_SAMPLE_BYTES + Float.BYTES * 8
            + Integer.BYTES * 4;
    public static final int RECORDER_PROJECTILE_SAMPLE_BYTES = RECORDER_PLACE_SAMPLE_BYTES + Float.BYTES * 4;
    public static final int RECORDER_VEHICLE_DRIVE_SAMPLE_BYTES = Float.BYTES * 2;
    public static final int RECORDER_WEATHER_SAMPLE_BYTES = Float.BYTES * 2 + Double.BYTES * 2;
    public static final int RECORDER_CLOCK_SAMPLE_BYTES = Float.BYTES + Long.BYTES;
    public static final int RECORDER_SOUND_EVENT_BYTES = Float.BYTES * 9 + Integer.BYTES * 2 + Long.BYTES;
    public static final int RECORDER_OVERLAY_FRAME_BYTES = Float.BYTES + Integer.BYTES * 4;
    public static final int RECORDER_VEHICLE_SAMPLE_BYTES = RECORDER_PLACE_SAMPLE_BYTES + Float.BYTES * 5
            + Integer.BYTES;
    public static final int RECORDER_VEHICLE_PART_BYTES = Float.BYTES;
    public static final String RECORDER_MESSAGE_UNREADABLE = "Recording is unreadable and was skipped: ";
    public static final String RECORDER_FILE_OWNER_PREFIX = "Recording ";
    public static final String RECORDER_FILE_LANE_OWNER = " lane ";
    public static final String RECORDER_MESSAGE_MALFORMED = "Recording is malformed or no longer fits the game: ";
    public static final String RECORDER_FILE_CLIP_OWNER = " clip ";
    public static final String RECORDER_FILE_CHANNEL_WORLD = "world";
    public static final int RECORDER_NO_CLIP = -1;
    public static final int RECORDER_BLOCK_HEADER_BYTES = Integer.BYTES;

    // Recording Instance
    public static final float RECORDER_ADJOIN_SECONDS = 0.001f;
    public static final int RECORDER_QUARTERS_PER_WHOLE = 4;

    // Recording Timeline Branch
    public static final float RECORDER_EDGE_GRAB_SHARE = 1f / 3f;

    // Recording Node Branch
    public static final char RECORDER_NODE_NAME_SEPARATOR = '_';
    public static final char RECORDER_NODE_WORD_SEPARATOR = ' ';

    // Recording Curve Branch
    public static final int RECORDER_CURVE_MAX_KEYS = 512;
    public static final float RECORDER_CURVE_MAX_KEYS_PER_SECOND = 4f;
    public static final int RECORDER_CURVE_FIT_MIN_KEYS = 2;
    public static final double RECORDER_CURVE_FIT_STEADINESS = 1e-3;
    public static final float RECORDER_CURVE_FIT_INTERVAL = 1f / 20f;
    public static final int RECORDER_GRAPH_FRAME_SAMPLES = 64;

    // Recording Mix Branch
    public static final int RECORDER_AUDIO_CHANNELS = 2;
    public static final float RECORDER_AUDIO_PAN_EIGHTH_TURN = (float) (Math.PI / 4.0);

    // Recording Sound Branch
    public static final int RECORDER_SOUND_TAKE_FIRST_NUMBER = 2;
    public static final String RECORDER_SOUND_TAKE_NAME_SEPARATOR = " ";

    // Recording Transition Branch
    public static final float RECORDER_TRANSITION_EDGE_SHARE = 0.5f;

    // Recording Source Branch
    public static final String RECORDER_MESSAGE_NESTED_LOOP = "A nested recording reaches itself and is left silent: ";
    public static final String RECORDER_MESSAGE_NESTED_MISSING = "A nested recording could not be read: ";
    public static final String RECORDER_MESSAGE_SONG_MISSING = "A song laid in a recording could not be loaded: ";
    public static final String RECORDER_MESSAGE_INSTRUMENT_MISSING =
            "A notes clip's instrument could not be loaded: ";

    // Recording Row Branch
    public static final String RECORDER_ROWS_NO_MUSIC = "Open a media file to set its time, key and mix";
    public static final String RECORDER_ROWS_HEADER_TIME = "Time";
    public static final String RECORDER_ROW_TEMPO = "tempo";
    public static final String RECORDER_ROW_LABEL_TEMPO = "Tempo";
    public static final String RECORDER_ROW_BEATS_PER_BAR = "beats_per_bar";
    public static final String RECORDER_ROW_LABEL_BEATS_PER_BAR = "Beats a bar";
    public static final String RECORDER_ROW_BEAT_UNIT = "beat_unit";
    public static final String RECORDER_ROW_LABEL_BEAT_UNIT = "Beat unit";
    public static final String RECORDER_ROWS_HEADER_KEY = "Key";
    public static final String RECORDER_ROW_KEY_ROOT = "key_root";
    public static final String RECORDER_ROW_LABEL_KEY_ROOT = "Root";
    public static final String RECORDER_ROW_KEY_SCALE = "key_scale";
    public static final String RECORDER_ROW_LABEL_KEY_SCALE = "Scale";
    public static final String RECORDER_ROWS_HEADER_ANIMATION_LAYER_FORMAT = "Layer: %s";
    public static final String RECORDER_ROWS_HEADER_LANE_FORMAT = "Lane %d";
    public static final String RECORDER_ROW_LANE_NAME = "lane_name";
    public static final String RECORDER_ROW_LABEL_LANE_NAME = "Name";
    public static final String RECORDER_ROW_LANE_VOLUME = "lane_volume";
    public static final String RECORDER_ROW_LABEL_VOLUME = "Volume";
    public static final float RECORDER_ROW_MIX_STEP = 0.01f;
    public static final String RECORDER_ROW_LANE_PAN = "lane_pan";
    public static final String RECORDER_ROW_LABEL_PAN = "Pan";
    public static final String RECORDER_ROW_LANE_MUTED = "lane_muted";
    public static final String RECORDER_ROW_LABEL_MUTED = "Mute";
    public static final String RECORDER_ROW_LANE_SOLO = "lane_solo";
    public static final String RECORDER_ROW_LABEL_SOLO = "Solo";
    public static final String RECORDER_ROWS_HEADER_CLIP_FORMAT = "Clip: %s";
    public static final String RECORDER_KEY_CLIP_CHANNEL_PREFIX = "clip_channel_";
    public static final String RECORDER_KEY_CLIP_MUTE = "clip_mute";
    public static final String RECORDER_KEY_CLIP_RAMP = "clip_ramp";
    public static final String RECORDER_ROW_LABEL_TIME_RAMP = "Time ramp";
    public static final String RECORDER_KEY_CLIP_FILTER = "clip_filter";
    public static final String RECORDER_ROW_LABEL_FILTER = "Filter";
    public static final String RECORDER_ROW_CLIP_INSTRUMENT = "clip_instrument";
    public static final String RECORDER_ROW_LABEL_INSTRUMENT = "Instrument";
    public static final String RECORDER_ROW_CLIP_VOLUME = "clip_volume";
    public static final String RECORDER_ROW_CLIP_TRANSPOSE = "clip_transpose";
    public static final String RECORDER_ROW_LABEL_TRANSPOSE = "Transpose";
    public static final String RECORDER_ROWS_NO_EXPORT = "Open a media file to set its export";
    public static final String RECORDER_ROWS_HEADER_EXPORT = "Export";
    public static final String RECORDER_KEY_RESOLUTION = "resolution";
    public static final String RECORDER_ROW_LABEL_RESOLUTION = "Resolution";
    public static final String RECORDER_KEY_FRAME_RATE = "frame_rate";
    public static final String RECORDER_ROW_LABEL_FRAME_RATE = "Frame rate";
    public static final String RECORDER_KEY_FORMAT = "format";
    public static final String RECORDER_ROW_LABEL_FORMAT = "Format";
    public static final String RECORDER_KEY_MOTION_BLUR = "motion_blur";
    public static final String RECORDER_ROW_LABEL_MOTION_BLUR = "Motion blur";
    public static final String RECORDER_KEY_SUPERSAMPLE = "supersample";
    public static final String RECORDER_ROW_LABEL_SUPERSAMPLE = "Supersample";
    public static final String RECORDER_KEY_RANGE_START = "range_start";
    public static final String RECORDER_ROW_LABEL_RANGE_START = "Range in";
    public static final String RECORDER_KEY_RANGE_END = "range_end";
    public static final String RECORDER_ROW_LABEL_RANGE_END = "Range out";
    public static final String RECORDER_ROWS_NO_BONE = "Pick a bone on the Keys tab";
    public static final String RECORDER_ROWS_NO_CURVE = "Pick a value on the Keys tab";
    public static final String RECORDER_ROWS_HEADER_CURVE_FORMAT = "%s: %s";
    public static final String RECORDER_ROWS_NO_KEY = "Select keys on the Keys tab or the graph";
    public static final String RECORDER_ROWS_HEADER_KEY_ONE = "1 key selected";
    public static final String RECORDER_ROWS_HEADER_KEYS_FORMAT = "%d keys selected";
    public static final String RECORDER_ROW_KEYS_TIME = "keys_time";
    public static final String RECORDER_ROW_LABEL_KEYS_TIME = "Time";
    public static final String RECORDER_ROW_KEYS_VALUE = "keys_value";
    public static final String RECORDER_ROW_LABEL_KEYS_VALUE = "Value";
    public static final String RECORDER_ROW_KEYS_MODE = "keys_mode";
    public static final String RECORDER_ROW_LABEL_KEYS_MODE = "Mode";
    public static final String RECORDER_ROWS_HEADER_VALUES = "Values at the playhead";
    public static final String RECORDER_KEY_CURVE_PREFIX = "curve_";
    public static final String RECORDER_ROW_KEYS_GRAPH = "keys_graph";
    public static final String RECORDER_ROW_LABEL_KEYS_GRAPH = "Graph";
    public static final String RECORDER_ROW_FORMAT_RESOLUTION = "%d x %d";
    public static final String RECORDER_ROW_FORMAT_FRAME_RATE = "%d fps";
    public static final String RECORDER_ROW_FORMAT_MOTION_BLUR = "%d samples";
    public static final String RECORDER_ROW_VALUE_OFF = "Off";
    public static final String RECORDER_ROW_FORMAT_SECONDS = "%.2f";
    public static final String RECORDER_ROW_VALUE_RANGE_START = "Media start";
    public static final String RECORDER_ROW_VALUE_RANGE_END = "Media end";
    public static final String RECORDER_KEY_MODE_LABEL_ALIGNED = "Aligned";
    public static final String RECORDER_KEY_MODE_LABEL_AUTO = "Auto";
    public static final String RECORDER_KEY_MODE_LABEL_CONSTANT = "Hold";
    public static final String RECORDER_KEY_MODE_LABEL_FREE = "Free";
    public static final String RECORDER_KEY_MODE_LABEL_LINEAR = "Linear";
    public static final String[] RECORDER_KEY_MODE_LABELS = {
            RECORDER_KEY_MODE_LABEL_AUTO,
            RECORDER_KEY_MODE_LABEL_ALIGNED,
            RECORDER_KEY_MODE_LABEL_FREE,
            RECORDER_KEY_MODE_LABEL_LINEAR,
            RECORDER_KEY_MODE_LABEL_CONSTANT };
    public static final String RECORDER_ROW_FORMAT_RAMP = "%.0fs";
    public static final String RECORDER_ROW_VALUE_RAMP_CUT = "Cut";
    public static final String RECORDER_ROW_ENUM_SEPARATOR = "_";
    public static final String RECORDER_ROW_VALUE_ON = "On";
    public static final float RECORDER_ROW_KEYS_TIME_STEP = 0.01f;
    public static final String RECORDER_ROW_KEY_OCTAVE = "4";
    public static final String RECORDER_ROW_WORD_SEPARATOR = " ";

    // Recording Render Branch
    public static final String RECORDER_STATUS_FFMPEG_MISSING =
            "Render needs ffmpeg: run .claude/Delivery.bat once to fetch it";
    public static final String RECORDER_STATUS_RENDER_EMPTY =
            "Nothing to render: the media file holds no notes, songs or sounds that play";
    public static final float RECORDER_RENDER_TAIL_SECONDS = 3f;
    public static final int RECORDER_AUDIO_SAMPLE_RATE = 48_000;
    public static final String RECORDER_RENDER_RAW_SUFFIX = ".pcm";
    public static final int RECORDER_RENDER_PERCENT_MAX = 100;
    public static final int RECORDER_RENDER_STRETCH_FRAMES = 4096;
    public static final int RECORDER_RENDER_MIXED_PERCENT = 90;
    public static final String RECORDER_STATUS_RENDER_FAILED = "Render failed: ";
    public static final String RECORDER_RENDER_CATEGORY = "music";
    public static final String RECORDER_STATUS_RENDERED = "Rendered: ";

    // Recording Layer Branch
    public static final String RECORDER_LAYERS_TITLE_TAKE_FORMAT = "Layers of %s";
    public static final String RECORDER_LAYERS_TITLE_NO_CLIP = "Recorder: select a clip of a take";
    public static final String RECORDER_LAYER_KEY_CHARACTERS = "characters";
    public static final String RECORDER_LAYER_LABEL_CHARACTERS = "Characters";
    public static final String RECORDER_LAYER_KEY_ITEMS = "items";
    public static final String RECORDER_LAYER_LABEL_ITEMS = "Items";
    public static final String RECORDER_LAYER_KEY_VEHICLES = "vehicles";
    public static final String RECORDER_LAYER_LABEL_VEHICLES = "Vehicles";
    public static final String RECORDER_LAYER_KEY_SOUNDS = "sounds";
    public static final String RECORDER_LAYER_SOUNDS_FORMAT = "Sounds (%d)";
    public static final String RECORDER_LAYER_KEY_BONES = "bones";
    public static final String RECORDER_LAYER_LABEL_BONES = "Bones";
    public static final String RECORDER_LAYER_KEY_TRACK_PREFIX = "track_";
    public static final String RECORDER_LAYERS_TITLE_NO_RECORDING = "Recorder: no media file open";
    public static final String RECORDER_PALETTE_TAKES_FORMAT = "Takes of %s";
    public static final String RECORDER_LAYER_KEY_TAKE_PREFIX = "take_";
    public static final String RECORDER_PALETTE_MEDIA_HEADER = "Media";
    public static final String RECORDER_PALETTE_NO_MEDIA = "No media yet: File, New, or Record in the Recorder";
    public static final String RECORDER_PALETTE_KEY_MEDIA_PREFIX = "media_";
    public static final String RECORDER_LAYER_CHANNEL_SEPARATOR = ", ";
    public static final String RECORDER_LAYER_TAKE_FORMAT = "%s  (%s, %.1fs)";

    // Recording History Branch
    public static final int RECORDER_HISTORY_MAX_STEPS = 64;

    // Recording Animation Branch
    public static final String RECORDER_ANIMATION_BASE_LAYER = "Base";

    // Recording Filter Branch
    public static final String RECORDER_FILTER_NONE = "None";

    // Recorder Channel
    public static final String RECORDER_CHANNEL_LABEL_CAMERA = "Camera";
    public static final String RECORDER_CHANNEL_LABEL_PLAYER = "Player";
    public static final String RECORDER_CHANNEL_LABEL_CHARACTERS = "Characters";
    public static final String RECORDER_CHANNEL_LABEL_ITEMS = "Items";
    public static final String RECORDER_CHANNEL_LABEL_VEHICLES = "Vehicles";
    public static final String RECORDER_CHANNEL_LABEL_WEATHER = "Weather";
    public static final String RECORDER_CHANNEL_LABEL_TIME = "Time and light";
    public static final String RECORDER_CHANNEL_LABEL_INTERFACE = "Interface";
    public static final String RECORDER_CHANNEL_LABEL_SOUND = "Sound";
    public static final int RECORDER_CHANNEL_MASK_ALL = (1 << RecorderChannel.VALUES.length) - 1;
    public static final int RECORDER_CHANNEL_MASK_NONE = 0;
    public static final int RECORDER_CHANNEL_MASK_PICTURE = RECORDER_CHANNEL_MASK_ALL & ~RecorderChannel.SOUND.getBit();
    public static final int RECORDER_CHANNEL_MASK_HIDEABLE = RecorderChannel.PLAYER.getBit()
            | RecorderChannel.CHARACTERS.getBit() | RecorderChannel.ITEMS.getBit() | RecorderChannel.VEHICLES.getBit()
            | RecorderChannel.INTERFACE.getBit() | RecorderChannel.SOUND.getBit();

    // Recorder Clip Edge
    public static final String RECORDER_EDGE_LABEL_START = "Start";
    public static final String RECORDER_EDGE_LABEL_END = "End";

    // Recorder Curve Kind
    public static final double RECORDER_CURVE_DISTANCE_TOLERANCE = 0.05;
    public static final double RECORDER_CURVE_DISTANCE_SPAN = 0.5;
    public static final double RECORDER_CURVE_ANGLE_TOLERANCE = 1.0;
    public static final double RECORDER_CURVE_ANGLE_SPAN = 5.0;
    public static final double RECORDER_CURVE_SCALAR_TOLERANCE = 0.03;
    public static final double RECORDER_CURVE_SCALAR_SPAN = 0.1;
    public static final double RECORDER_CURVE_CLOCK_TOLERANCE = 250.0;
    public static final double RECORDER_CURVE_CLOCK_SPAN = 60_000.0;

    // Recorder Curve Property
    public static final String RECORDER_CURVE_LABEL_POSITION_X = "Position X";
    public static final String RECORDER_CURVE_LABEL_POSITION_Y = "Height";
    public static final String RECORDER_CURVE_LABEL_POSITION_Z = "Position Z";
    public static final String RECORDER_CURVE_LABEL_YAW = "Yaw";
    public static final String RECORDER_CURVE_LABEL_PITCH = "Pitch";
    public static final String RECORDER_CURVE_LABEL_ROLL = "Roll";
    public static final String RECORDER_CURVE_LABEL_SHAKE_YAW = "Shake yaw";
    public static final String RECORDER_CURVE_LABEL_SHAKE_PITCH = "Shake pitch";
    public static final String RECORDER_CURVE_LABEL_SHAKE_ROLL = "Shake roll";
    public static final String RECORDER_CURVE_LABEL_FIELD_OF_VIEW = "Field of view";
    public static final String RECORDER_CURVE_LABEL_FACING = "Facing";
    public static final String RECORDER_CURVE_LABEL_TURN_RATE = "Turn rate";
    public static final String RECORDER_CURVE_LABEL_LOOK_YAW = "Look yaw";
    public static final String RECORDER_CURVE_LABEL_LOOK_PITCH = "Look pitch";
    public static final String RECORDER_CURVE_LABEL_GROUND_SPEED = "Ground speed";
    public static final String RECORDER_CURVE_LABEL_RISE_SPEED = "Rise speed";
    public static final String RECORDER_CURVE_LABEL_GROUND_OFFSET = "Ground offset";
    public static final String RECORDER_CURVE_LABEL_RUDDER = "Rudder";
    public static final String RECORDER_CURVE_LABEL_THROTTLE = "Throttle";
    public static final String RECORDER_CURVE_LABEL_INFLATION = "Inflation";
    public static final String RECORDER_CURVE_LABEL_BRACE = "Mast brace";
    public static final String RECORDER_CURVE_LABEL_HOIST = "Sail hoist";
    public static final String RECORDER_CURVE_LABEL_DOOR = "Door opening";
    public static final String RECORDER_CURVE_LABEL_DRIFT_X = "Drift X";
    public static final String RECORDER_CURVE_LABEL_DRIFT_Z = "Drift Z";
    public static final String RECORDER_CURVE_LABEL_GUST = "Gusts";
    public static final String RECORDER_CURVE_LABEL_TIME = "Time and date";
    public static final String RECORDER_CURVE_LABEL_BONE_ROTATION_X = "Rotation X";
    public static final String RECORDER_CURVE_LABEL_BONE_ROTATION_Y = "Rotation Y";
    public static final String RECORDER_CURVE_LABEL_BONE_ROTATION_Z = "Rotation Z";
    public static final String RECORDER_CURVE_LABEL_BONE_POSITION_X = "Position X";
    public static final String RECORDER_CURVE_LABEL_BONE_POSITION_Y = "Position Y";
    public static final String RECORDER_CURVE_LABEL_BONE_POSITION_Z = "Position Z";
    public static final String RECORDER_CURVE_LABEL_BONE_SCALE_X = "Scale X";
    public static final String RECORDER_CURVE_LABEL_BONE_SCALE_Y = "Scale Y";
    public static final String RECORDER_CURVE_LABEL_BONE_SCALE_Z = "Scale Z";
    public static final String RECORDER_CURVE_LABEL_MORPH_WEIGHT = "Weight";
    public static final RecorderCurveProperty[] RECORDER_CURVE_PROPERTIES_CAMERA = {
            RecorderCurveProperty.POSITION_X, RecorderCurveProperty.POSITION_Y, RecorderCurveProperty.POSITION_Z,
            RecorderCurveProperty.YAW, RecorderCurveProperty.PITCH, RecorderCurveProperty.FIELD_OF_VIEW,
            RecorderCurveProperty.SHAKE_YAW, RecorderCurveProperty.SHAKE_PITCH, RecorderCurveProperty.SHAKE_ROLL };
    public static final RecorderCurveProperty[] RECORDER_CURVE_PROPERTIES_BODY = {
            RecorderCurveProperty.POSITION_X, RecorderCurveProperty.POSITION_Y, RecorderCurveProperty.POSITION_Z,
            RecorderCurveProperty.FACING, RecorderCurveProperty.LOOK_YAW, RecorderCurveProperty.LOOK_PITCH,
            RecorderCurveProperty.GROUND_SPEED, RecorderCurveProperty.RISE_SPEED, RecorderCurveProperty.TURN_RATE,
            RecorderCurveProperty.GROUND_OFFSET };
    public static final RecorderCurveProperty[] RECORDER_CURVE_PROPERTIES_PROJECTILE = {
            RecorderCurveProperty.POSITION_X, RecorderCurveProperty.POSITION_Y, RecorderCurveProperty.POSITION_Z,
            RecorderCurveProperty.YAW, RecorderCurveProperty.PITCH, RecorderCurveProperty.ROLL };
    public static final RecorderCurveProperty[] RECORDER_CURVE_PROPERTIES_VEHICLE = {
            RecorderCurveProperty.POSITION_X, RecorderCurveProperty.POSITION_Y, RecorderCurveProperty.POSITION_Z,
            RecorderCurveProperty.YAW, RecorderCurveProperty.PITCH, RecorderCurveProperty.ROLL,
            RecorderCurveProperty.RUDDER, RecorderCurveProperty.THROTTLE, RecorderCurveProperty.INFLATION };
    public static final RecorderCurveProperty[] RECORDER_CURVE_PROPERTIES_WEATHER =
            { RecorderCurveProperty.DRIFT_X, RecorderCurveProperty.DRIFT_Z, RecorderCurveProperty.GUST };
    public static final RecorderCurveProperty[] RECORDER_CURVE_PROPERTIES_CLOCK = { RecorderCurveProperty.TIME };
    public static final RecorderCurveProperty[] RECORDER_CURVE_PROPERTIES_BONE = {
            RecorderCurveProperty.BONE_ROTATION_X, RecorderCurveProperty.BONE_ROTATION_Y,
            RecorderCurveProperty.BONE_ROTATION_Z, RecorderCurveProperty.BONE_POSITION_X,
            RecorderCurveProperty.BONE_POSITION_Y, RecorderCurveProperty.BONE_POSITION_Z,
            RecorderCurveProperty.BONE_SCALE_X, RecorderCurveProperty.BONE_SCALE_Y,
            RecorderCurveProperty.BONE_SCALE_Z };

    // Recording Camera Track Struct
    public static final String RECORDER_TRACK_LABEL_CAMERA = "Camera";

    // Recording Clip Instance
    public static final String RECORDER_NOTE_LABEL_SEPARATOR = " ";
    public static final float RECORDER_NOTES_SOURCE_SECONDS = Float.MAX_VALUE;

    // Recording Clock Track Struct
    public static final long RECORDER_CLOCK_JUMP_MILLIS = 1000L;
    public static final String RECORDER_TRACK_LABEL_CLOCK = "World time";

    // Recording Export Struct
    public static final int RECORDER_EXPORT_DEFAULT_WIDTH = 1920;
    public static final int RECORDER_EXPORT_DEFAULT_HEIGHT = 1080;
    public static final int RECORDER_EXPORT_DEFAULT_FRAME_RATE = 60;
    public static final int RECORDER_EXPORT_DEFAULT_MOTION_BLUR_SAMPLES = 1;

    // Recording Morph Track Struct
    public static final String RECORDER_TRACK_LABEL_MORPHS = "Morphs";

    // Recording Source Kind
    public static final String RECORDER_SOURCE_LABEL_TAKE = "Take";
    public static final String RECORDER_SOURCE_LABEL_RECORDING = "Nested recording";
    public static final String RECORDER_SOURCE_LABEL_SONG = "Song";
    public static final String RECORDER_SOURCE_LABEL_NOTES = "Notes";

    // Recording Vehicle Track Struct
    public static final String RECORDER_CURVE_PART_FORMAT = "%s %d";

    // Recording View Struct
    public static final float RECORDER_MIN_VIEW_SECONDS = 0.25f;
    public static final float RECORDER_REVEAL_SHARE = 0.1f;

    // Recording Weather Track Struct
    public static final String RECORDER_TRACK_LABEL_WEATHER = "World weather";

    // Video Format
    public static final String RECORDER_VIDEO_EXTENSION_MP4 = "mp4";
    public static final String RECORDER_VIDEO_LABEL_MP4 = "MP4  H.264";
    public static final String RECORDER_VIDEO_EXTENSION_MOV = "mov";
    public static final String RECORDER_VIDEO_LABEL_MOV = "MOV  ProRes 422 HQ";
    public static final String RECORDER_VIDEO_EXTENSION_AVI = "avi";
    public static final String RECORDER_VIDEO_LABEL_AVI = "AVI  Motion JPEG";

    // Ffmpeg Utility
    public static final String FFMPEG_PATH_VARIABLE = "PATH";
    public static final String FFMPEG_LOCAL_APP_DATA_VARIABLE = "LOCALAPPDATA";
    public static final String FFMPEG_PORTABLE_DIRECTORY = "AdventureRPG";
    public static final String[] FFMPEG_FILE_NAMES = { "ffmpeg", "ffmpeg.exe" };
    public static final String FFMPEG_ARG_NO_STDIN = "-nostdin";
    public static final String FFMPEG_ARG_LOG_LEVEL = "-v";
    public static final String FFMPEG_LOG_ERRORS = "error";
    public static final String FFMPEG_ARG_OVERWRITE = "-y";
    public static final String FFMPEG_ARG_FORMAT = "-f";
    public static final String FFMPEG_FORMAT_PCM = "s16le";
    public static final String FFMPEG_ARG_RATE = "-ar";
    public static final String FFMPEG_ARG_CHANNELS = "-ac";
    public static final String FFMPEG_ARG_INPUT = "-i";
    public static final String FFMPEG_ARG_MAP = "-map";
    public static final String FFMPEG_MAP_FIRST_AUDIO = "0:a:0";
    public static final String FFMPEG_ARG_MAP_METADATA = "-map_metadata";
    public static final String FFMPEG_MAP_METADATA_NONE = "-1";
    public static final String FFMPEG_ARG_AUDIO_CODEC = "-c:a";
    public static final String FFMPEG_CODEC_VORBIS = "libvorbis";
    public static final String FFMPEG_ARG_AUDIO_QUALITY = "-q:a";
    public static final String FFMPEG_VORBIS_QUALITY = "5";
    public static final int FFMPEG_SOUND_RATE = 48_000;

    // Recording Curve Utility
    public static final float RECORDER_FULL_TURN_DEGREES = 360f;
    public static final String RECORDER_VALUE_FORMAT_DISTANCE = "%.2f";
    public static final String RECORDER_VALUE_FORMAT_DEGREES = "%.1f";
    public static final String RECORDER_VALUE_FORMAT_SCALAR = "%.3f";
    public static final String RECORDER_VALUE_FORMAT_CLOCK = "Day %d  %02d:%02d";
    public static final String RECORDER_VALUE_FORMAT_CLOCK_INPUT = "%d %02d:%02d";
    public static final String RECORDER_VALUE_WORD_PATTERN = "\\s+";
    public static final String RECORDER_VALUE_CLOCK_SEPARATOR = ":";
    public static final int RECORDER_VALUE_CLOCK_WORDS = 2;
    public static final int RECORDER_VALUE_CLOCK_PARTS = 2;

    // Recording Overlay Utility
    public static final int RECORDER_OVERLAY_PACK_GROWTH_DIVISOR = 16;
    public static final int RECORDER_OVERLAY_PACK_HEADROOM_BYTES = 64;

    // Recording Sample Utility
    public static final float RECORDER_GAP_SECONDS = 0.25f;

    // Video Frame Utility
    public static final int RECORDER_FRAME_BYTES_PER_PIXEL = 3;
    public static final int RECORDER_BYTE_MASK = 0xFF;
    public static final int RECORDER_FRAME_GREEN_OFFSET = 1;
    public static final int RECORDER_FRAME_RED_OFFSET = 2;
    public static final int RECORDER_FRAME_ROUNDING_DIVISOR = 2;
    public static final int RECORDER_YUV_PLANE_LUMA = 0;
    public static final int RECORDER_YUV_PLANE_BLUE = 1;
    public static final int RECORDER_YUV_PLANE_RED = 2;
    public static final int RECORDER_YUV_CHROMA_SPAN = 2;
    public static final int RECORDER_YUV_BLUE_RED = -6596;
    public static final int RECORDER_YUV_BLUE_GREEN = -22188;
    public static final int RECORDER_YUV_BLUE_BLUE = 28784;
    public static final int RECORDER_YUV420_AVERAGE_SHIFT = 2;
    public static final int RECORDER_YUV_RED_RED = 28784;
    public static final int RECORDER_YUV_RED_GREEN = -26145;
    public static final int RECORDER_YUV_RED_BLUE = -2639;
    public static final int RECORDER_YUV422_AVERAGE_SHIFT = 1;
    public static final int RECORDER_YUV_LUMA_BLUE = 4064;
    public static final int RECORDER_YUV_LUMA_GREEN = 40254;
    public static final int RECORDER_YUV_LUMA_RED = 11966;
    public static final int RECORDER_YUV_SHIFT = 16;
    public static final int RECORDER_YUV_ROUNDING = 1 << (RECORDER_YUV_SHIFT - 1);
    public static final int RECORDER_YUV_LUMA_BLACK = 16;
    public static final int RECORDER_YUV_PLANE_OFFSET = 128;

    // Avi Video Encoder Instance
    public static final String RECORDER_JPEG_FORMAT = "jpeg";
    public static final String RECORDER_MESSAGE_NO_JPEG = "This Java has no JPEG writer for AVI exports";
    public static final float RECORDER_JPEG_QUALITY = 0.95f;
    public static final int RECORDER_AVI_CHUNK_HEADER_BYTES = 8;
    public static final int RECORDER_AVI_MAIN_HEADER_BYTES = 56;
    public static final int RECORDER_AVI_EXTENDED_HEADER_BYTES = 248;
    public static final int RECORDER_AVI_EXTENDED_LIST_BYTES = 4
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_EXTENDED_HEADER_BYTES;
    public static final int RECORDER_AVI_STREAM_HEADER_BYTES = 56;
    public static final int RECORDER_AVI_BITMAP_HEADER_BYTES = 40;
    public static final int RECORDER_AVI_SUPER_INDEX_ENTRIES = 256;
    public static final int RECORDER_AVI_SUPER_INDEX_BYTES = 24 + RECORDER_AVI_SUPER_INDEX_ENTRIES * 16;
    public static final int RECORDER_AVI_STREAM_LIST_BYTES = 4
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_STREAM_HEADER_BYTES
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_BITMAP_HEADER_BYTES
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_SUPER_INDEX_BYTES;
    public static final int RECORDER_AVI_LIST_HEADER_BYTES = 12;
    public static final int RECORDER_AVI_HEADER_LIST_BYTES = RECORDER_AVI_LIST_HEADER_BYTES
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_MAIN_HEADER_BYTES
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_STREAM_LIST_BYTES
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_EXTENDED_LIST_BYTES;
    public static final int RECORDER_AVI_WAVE_FORMAT_BYTES = 18;
    public static final int RECORDER_AVI_AUDIO_STREAM_LIST_BYTES = 4
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_STREAM_HEADER_BYTES
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_WAVE_FORMAT_BYTES
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_SUPER_INDEX_BYTES;
    public static final int RECORDER_AVI_AUDIO_HEADER_LIST_BYTES = RECORDER_AVI_HEADER_LIST_BYTES
            + RECORDER_AVI_CHUNK_HEADER_BYTES + RECORDER_AVI_AUDIO_STREAM_LIST_BYTES;
    public static final String RECORDER_MESSAGE_WRITE_FAILED = "The video could not be written: ";
    public static final String RECORDER_AVI_AUDIO_CHUNK = "01wb";
    public static final String RECORDER_MESSAGE_AVI_TOO_LONG = "The video is too long for one AVI file";
    public static final int RECORDER_AVI_RIFF_HEADER_BYTES = 12;
    public static final String RECORDER_AVI_FRAME_CHUNK = "00dc";
    public static final long RECORDER_AVI_SEGMENT_LIMIT_BYTES = 1L << 30;
    public static final String RECORDER_AVI_RIFF = "RIFF";
    public static final String RECORDER_AVI_FORM_FIRST = "AVI ";
    public static final String RECORDER_AVI_FORM_EXTENDED = "AVIX";
    public static final String RECORDER_AVI_LIST = "LIST";
    public static final String RECORDER_AVI_FRAME_LIST = "movi";
    public static final String RECORDER_AVI_STANDARD_INDEX = "ix00";
    public static final String RECORDER_AVI_AUDIO_STANDARD_INDEX = "ix01";
    public static final int RECORDER_AVI_STANDARD_INDEX_HEADER_BYTES = 24;
    public static final int RECORDER_AVI_STANDARD_INDEX_ENTRY_BYTES = 8;
    public static final short RECORDER_AVI_STANDARD_INDEX_LONGS_PER_ENTRY = 2;
    public static final byte RECORDER_AVI_INDEX_OF_CHUNKS = 1;
    public static final int RECORDER_AVI_OLD_INDEX_ENTRY_BYTES = 16;
    public static final String RECORDER_AVI_OLD_INDEX = "idx1";
    public static final int RECORDER_AVI_KEYFRAME_FLAG = 0x10;
    public static final int RECORDER_AVI_MICROS_PER_SECOND = 1_000_000;
    public static final String RECORDER_AVI_HEADER_LIST = "hdrl";
    public static final String RECORDER_AVI_MAIN_HEADER = "avih";
    public static final int RECORDER_AVI_HAS_INDEX_FLAG = 0x10;
    public static final int RECORDER_AVI_AUDIO_STREAM_COUNT = 2;
    public static final int RECORDER_AVI_STREAM_COUNT = 1;
    public static final int RECORDER_AVI_MAIN_HEADER_RESERVED_BYTES = 16;
    public static final String RECORDER_AVI_EXTENDED_LIST = "odml";
    public static final String RECORDER_AVI_EXTENDED_HEADER = "dmlh";
    public static final String RECORDER_AVI_STREAM_LIST = "strl";
    public static final String RECORDER_AVI_STREAM_HEADER = "strh";
    public static final String RECORDER_AVI_VIDEO_STREAM = "vids";
    public static final String RECORDER_AVI_CODEC = "MJPG";
    public static final int RECORDER_AVI_DEFAULT_QUALITY = -1;
    public static final String RECORDER_AVI_STREAM_FORMAT = "strf";
    public static final short RECORDER_AVI_PLANES = 1;
    public static final short RECORDER_AVI_BITS_PER_PIXEL = 24;
    public static final int RECORDER_AVI_BITMAP_TAIL_BYTES = 16;
    public static final String RECORDER_AVI_AUDIO_STREAM = "auds";
    public static final int RECORDER_AVI_FRAME_RECT_BYTES = 8;
    public static final short RECORDER_AVI_WAVE_FORMAT_PCM = 1;
    public static final int RECORDER_AUDIO_SAMPLE_BYTES = Short.BYTES;
    public static final String RECORDER_AVI_SUPER_INDEX = "indx";
    public static final short RECORDER_AVI_SUPER_INDEX_LONGS_PER_ENTRY = 4;
    public static final byte RECORDER_AVI_INDEX_OF_INDEXES = 0;
    public static final int RECORDER_AVI_SUPER_INDEX_RESERVED_BYTES = 12;

    // H264 Video Encoder Instance
    public static final int RECORDER_H264_KEYFRAME_SECONDS = 1;
    public static final int RECORDER_H264_MOTION_SEARCH_RANGE = 32;
    public static final int RECORDER_H264_VIDEO_FORMAT_UNSPECIFIED = 5;
    public static final int RECORDER_COLOR_BT709 = 1;
    public static final int RECORDER_H264_TICKS_PER_FRAME = 2;
    public static final int[] RECORDER_H264_LEVELS = { 31, 32, 40, 42, 50, 51, 52 };
    public static final int[] RECORDER_H264_LEVEL_FRAME_MACROBLOCKS = { 3600, 5120, 8192, 8704, 22080, 36864, 36864 };
    public static final int[] RECORDER_H264_LEVEL_MACROBLOCK_RATES = {
            108000, 216000, 245760, 522240, 589824, 983040, 2073600 };
    public static final int RECORDER_MACROBLOCK_PIXELS = 16;
    public static final int RECORDER_H264_INTRA_QP = 15;
    public static final int RECORDER_H264_INTER_QP = 15;
    public static final int RECORDER_H264_MAX_QP = 29;
    public static final int RECORDER_H264_EASE_SHIFT = 3;

    // Prores Video Encoder Instance
    public static final int RECORDER_PRORES_PRIMARIES_BYTE = 22;
    public static final int RECORDER_PRORES_TRANSFER_BYTE = 23;
    public static final int RECORDER_PRORES_MATRIX_BYTE = 24;

    // Quick Time Video Encoder Instance
    public static final int RECORDER_PACKET_BYTES_PER_PIXEL = 2;
    public static final int RECORDER_FRAMES_PER_CHUNK = 1;

    // Recorder Row System
    public static final int TIMELINE_STEPS = 1000;
    public static final float HIDDEN_PANEL_PIXELS = -100000f;
    public static final String TEMPLATE_HEADER_ROW = "editor/Recorder/recorder_header_row";
    public static final String ELEMENT_ROW_LABEL = "recorder_row_label";
    public static final String TEMPLATE_TEXT_ROW = "editor/Recorder/recorder_text_row";
    public static final float TIMELINE_PERCENT = 100f;
    public static final float GRAPH_BOX_LINE_PIXELS = 1f;
    public static final float KEY_DIAMOND_DEGREES = 45f;
    public static final int SECONDS_PER_MINUTE = 60;
    public static final String FORMAT_TIME = "%d:%05.2f";
    public static final String TEXT_NO_RECORDING = "No recording open";
    public static final String TEXT_BREADCRUMB_SEPARATOR = " > ";
    public static final String TEXT_UNSAVED_SUFFIX = " *";

    // Recorder Transport System
    public static final int ENTRY_TRANSPORT_STATUS = 0;
    public static final int ENTRY_TRANSPORT_CLOCK = 1;
    public static final int ENTRY_TRANSPORT_LOOP_ICON = 2;
    public static final int ENTRY_TRANSPORT_RECORD_ICON = 3;
    public static final float REFRESH_SECONDS = 0.1f;
    public static final String TEXT_EMPTY = "";
    public static final String FORMAT_PROGRESS = "Frame %d of %d";
    public static final String FORMAT_CLOCK = "%s / %s";

    // Recorder Timeline System
    public static final int GHOST_OVERHANG_STEPS = TIMELINE_STEPS;
    public static final float RANGE_MARKER_WIDTH_PIXELS = 2f;
    public static final float RANGE_MARKER_HEIGHT_PIXELS = 30f;
    public static final float PLAYHEAD_WIDTH_PIXELS = 2f;
    public static final float PLAYHEAD_HEIGHT_PIXELS = 30f;
    public static final float EDGE_GHOST_WIDTH_PIXELS = 2f;
    public static final float CLIP_BAR_PIXELS = 30f;
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_TIMELINE_TITLE = 1;
    public static final int ENTRY_PLAYHEAD = 4;
    public static final int ENTRY_LANE_PLAYHEAD = 8;
    public static final int ENTRY_RANGE_START = 5;
    public static final int ENTRY_RANGE_END = 6;
    public static final int ENTRY_DRAG_GHOST = 7;
    public static final int ENTRY_VIEW = 9;
    public static final int ENTRY_TIMELINE_TRACK = 12;
    public static final int ENTRY_MIXER_ROWS = 11;
    public static final int ENTRY_LANE_AREA = 13;
    public static final int ENTRY_LANE_SCROLL = 14;
    public static final int ENTRY_LANE_BODY = 15;
    public static final int ENTRY_LANE_STRIPES = 10;
    public static final float MIXER_PIXELS = 110f;
    public static final float TIMELINE_INSET_PIXELS = 12f;
    public static final float TRACK_TOP_PIXELS = -30f;
    public static final float TRACK_HEIGHT_PIXELS = 20f;
    public static final float MIXER_GAP_PIXELS = 6f;
    public static final String FORMAT_TIMELINE_TITLE = "Timeline: %s";
    public static final String TEXT_TIMELINE_TITLE = "Timeline";
    public static final String TEXT_VIEW_FIT = "Whole timeline";
    public static final String FORMAT_VIEW = "%s to %s";
    public static final String TEMPLATE_LANE_STRIPE = "editor/Timeline/timeline_lane_stripe";
    public static final String TEMPLATE_LANE_STRIPE_ALTERNATE = "editor/Timeline/timeline_lane_stripe_alternate";
    public static final int LANE_STRIPE_PERIOD = 2;
    public static final String TEMPLATE_MIXER_ROW_SELECTED = "editor/Timeline/timeline_mixer_row_selected";
    public static final String TEMPLATE_MIXER_ROW = "editor/Timeline/timeline_mixer_row";
    public static final String ELEMENT_MIXER_RENAME = "timeline_mixer_rename";
    public static final String ELEMENT_MIXER_NAME = "timeline_mixer_name";
    public static final String TEXT_MIXER_SEPARATOR = "  ";
    public static final String TEMPLATE_RULER_TICK = "editor/Recorder/recorder_ruler_tick";
    public static final String ELEMENT_RULER_LABEL = "recorder_ruler_label";
    public static final String FORMAT_BAR_BEAT = "%d.%d";
    public static final float RULER_MIN_TICK_PIXELS = 72f;
    public static final int RULER_FALLBACK_TICKS = 8;
    public static final int RULER_INTERVAL_GROWTH = 2;
    public static final float[] RULER_INTERVAL_SECONDS = {
            0.1f, 0.25f, 0.5f, 1f, 2f, 5f, 10f, 15f, 30f, 60f, 120f, 300f, 600f, 1200f, 3600f };
    public static final String TEMPLATE_CLIP_BAR_SELECTED = "editor/Recorder/recorder_clip_bar_selected";
    public static final String TEMPLATE_CLIP_BAR_MUTED = "editor/Recorder/recorder_clip_bar_muted";
    public static final String TEMPLATE_CLIP_BAR_SOUND = "editor/Recorder/recorder_clip_bar_sound";
    public static final String TEMPLATE_CLIP_BAR = "editor/Recorder/recorder_clip_bar";
    public static final String[] FORMAT_CLIP_LABELS = { "%s", "[%s]", "%s", "%s" };
    public static final String ELEMENT_CLIP_LABEL = "recorder_clip_label";
    public static final String FORMAT_CLIP_FILTERED = "%s  (%s)";
    public static final String TEMPLATE_TRANSITION_MARK_SELECTED = "editor/Recorder/recorder_transition_mark_selected";
    public static final String TEMPLATE_TRANSITION_MARK = "editor/Recorder/recorder_transition_mark";
    public static final String ELEMENT_TRANSITION_LABEL = "recorder_transition_label";
    public static final float NODE_MIN_PIXELS = 2f;
    public static final String TEMPLATE_NODE_MOVEMENT_SELECTED = "editor/Recorder/recorder_node_movement_selected";
    public static final String TEMPLATE_NODE_MOVEMENT = "editor/Recorder/recorder_node_movement";
    public static final String TEMPLATE_NODE_GESTURE_SELECTED = "editor/Recorder/recorder_node_gesture_selected";
    public static final String TEMPLATE_NODE_GESTURE = "editor/Recorder/recorder_node_gesture";
    public static final String ELEMENT_NODE_LABEL = "recorder_node_label";

    // Recorder Keys System
    public static final int ENTRY_KEYS_TITLE = 0;
    public static final int ENTRY_KEYS_PLAYHEAD = 3;
    public static final String TEMPLATE_GRAPH_BOX = "editor/Recorder/recorder_graph_box";
    public static final String FORMAT_KEYS_TITLE = "Keys: %s";
    public static final String TEXT_KEYS_TITLE = "Keys";
    public static final String TEXT_LAYER_SOUNDS = "Sounds";
    public static final String TEXT_LAYER_NONE = "no layer picked";
    public static final String TEXT_KEYS_NO_CLIP = "Click a clip on the timeline to see its keys";
    public static final String TEXT_KEYS_NO_TRACKS = "This take recorded nothing a curve can carry";
    public static final String TEXT_KEYS_PICK_LAYER = "Pick a layer in the Layers tab to see its keys";
    public static final String TEMPLATE_KEY_NODE_ROW = "editor/Recorder/recorder_key_node_row";
    public static final String TEXT_ROW_MOVEMENT = "Movement";
    public static final String TEXT_ROW_GESTURES = "Gestures";
    public static final String FORMAT_CURVE_ROW = "%s";
    public static final String TEMPLATE_KEY_CURVE_ROW_SELECTED = "editor/Recorder/recorder_key_curve_row_selected";
    public static final String TEMPLATE_KEY_CURVE_ROW = "editor/Recorder/recorder_key_curve_row";
    public static final String FORMAT_CHANNEL_ROW = "    %s";
    public static final String TEMPLATE_KEY_DIAMOND_SELECTED = "editor/Recorder/recorder_key_diamond_selected";
    public static final String TEMPLATE_KEY_DIAMOND = "editor/Recorder/recorder_key_diamond";
    public static final String ELEMENT_KEY_NAME = "recorder_key_name";
    public static final String TEMPLATE_KEY_MOVEMENT_SELECTED = "editor/Recorder/recorder_key_movement_selected";
    public static final String TEMPLATE_KEY_MOVEMENT = "editor/Recorder/recorder_key_movement";
    public static final String TEMPLATE_KEY_GESTURE_SELECTED = "editor/Recorder/recorder_key_gesture_selected";
    public static final String TEMPLATE_KEY_GESTURE = "editor/Recorder/recorder_key_gesture";
    public static final float KEY_NODE_PIXELS = 16f;
    public static final String FORMAT_SOUND_ROW = "%s (%d)";

    // Recorder Key Graph System
    public static final int ENTRY_GRAPH_TITLE = 0;
    public static final int ENTRY_GRAPH_DETAIL = 6;
    public static final int ENTRY_GRAPH_TOP = 4;
    public static final int ENTRY_GRAPH_BOTTOM = 5;
    public static final int ENTRY_GRAPH_PLAYHEAD = 3;
    public static final int ENTRY_GRAPH_MARKS = 2;
    public static final String ELEMENT_GRAPH_LINES = "recorder_key_graph_lines";
    public static final String ELEMENT_GRAPH_POINTS = "recorder_key_graph_points";
    public static final String TEMPLATE_GRAPH_SEGMENT = "editor/Recorder/recorder_graph_segment";
    public static final String TEMPLATE_GRAPH_HANDLE_LINE = "editor/Recorder/recorder_graph_handle_line";
    public static final String TEMPLATE_GRAPH_KEY = "editor/Recorder/recorder_graph_key";
    public static final String TEMPLATE_GRAPH_KEY_SELECTED = "editor/Recorder/recorder_graph_key_selected";
    public static final String TEMPLATE_GRAPH_HANDLE = "editor/Recorder/recorder_graph_handle";
    public static final String FORMAT_CURVE_HEADER = "%s: %s";
    public static final String TEXT_GRAPH_TITLE = "Keys Graph";
    public static final String TEXT_GRAPH_EMPTY = "Click a value on the Keys tab to see its curve";
    public static final String TEXT_CURVE_UNLAID = "Its keys are laid once nothing records or exports";
    public static final String FORMAT_GRAPH_NOW = "Now %s  |  %d keys";
    public static final String FORMAT_GRAPH_KEY = "Now %s  |  %d keys  |  key at %s: %s, %s";
    public static final float GRAPH_KEY_SPACING_PIXELS = 3f;
    public static final float GRAPH_SEGMENT_PIXELS = 4f;
    public static final float GRAPH_LINE_PIXELS = 2f;
    public static final float GRAPH_HANDLE_LINE_PIXELS = 1f;

    // Recorder Branch
    public static final String RECORDER_KEY_TRANSITION_PREFIX = "transition_on_";
    public static final String RECORDER_KEY_TAKE_PLACE = "take_place";
    public static final String RECORDER_KEY_TAKE_RENAME = "take_rename";
    public static final String RECORDER_KEY_TAKE_DELETE = "take_delete";
    public static final String RECORDER_KEY_CLIP_TRIM_START = "clip_trim_start";
    public static final String RECORDER_KEY_CLIP_TRIM_END = "clip_trim_end";
    public static final String RECORDER_KEY_CLIP_SPLIT = "clip_split";
    public static final String RECORDER_KEY_CLIP_STAMP = "clip_stamp";
    public static final String RECORDER_KEY_CLIP_REMOVE = "clip_remove";
    public static final String RECORDER_KEY_CLIP_NEST = "clip_nest";
    public static final String RECORDER_KEY_CLIP_OPEN = "clip_open";
    public static final String RECORDER_KEY_NODE_NEXT = "node_next";
    public static final String RECORDER_KEY_NODE_PREVIOUS = "node_previous";
    public static final String RECORDER_KEY_NODE_REMOVE = "node_remove";
    public static final String RECORDER_KEY_KEY_ADD = "key_add";
    public static final String RECORDER_KEY_KEY_DELETE = "key_delete";
    public static final String RECORDER_KEY_KEY_COPY = "key_copy";
    public static final String RECORDER_KEY_KEY_PASTE = "key_paste";
    public static final String RECORDER_KEY_KEY_MODE = "key_mode";
    public static final String RECORDER_KEY_KEY_VALUE = "key_value";
    public static final String RECORDER_KEY_FRAME_KEYS = "frame_keys";
    public static final String RECORDER_KEY_CURVE_REFIT = "curve_refit";
    public static final String RECORDER_KEY_TAKE_REFIT = "take_refit";
    public static final String RECORDER_KEY_SOUND_VOLUME = "sound_volume";
    public static final String RECORDER_KEY_SOUND_PITCH = "sound_pitch";
    public static final String RECORDER_KEY_SOUND_LENGTH = "sound_length";
    public static final String RECORDER_KEY_SOUND_REPLACE = "sound_replace";
    public static final String RECORDER_KEY_SOUND_COPY = "sound_copy";
    public static final String RECORDER_KEY_SOUND_ADD = "sound_add";
    public static final String RECORDER_KEY_SOUND_SEEK = "sound_seek";
    public static final String RECORDER_KEY_SOUND_REMOVE = "sound_remove";
    public static final String RECORDER_KEY_SOUND_REMOVE_ALL = "sound_remove_all";
    public static final String RECORDER_KEY_TRANSITION_LENGTH = "transition_length";
    public static final String RECORDER_KEY_TRANSITION_REPLACE = "transition_replace";
    public static final String RECORDER_KEY_TRANSITION_REMOVE = "transition_remove";
    public static final String RECORDER_KEY_FILTER_APPLY = "filter_apply";
    public static final String RECORDER_KEY_FILTER_REMOVE = "filter_remove";
    public static final String RECORDER_KEY_EXPORT_MIDI = "export_midi";
    public static final String RECORDER_TIMELINE_MENU = "editor/Timeline/Timeline";
    public static final String RECORDER_KEYS_MENU = "editor/Recorder/RecorderKeys";
    public static final String RECORDER_KEY_GRAPH_MENU = "editor/Recorder/RecorderKeyGraph";
    public static final int RECORDER_ENTRY_CLIP_LANES = 2;
    public static final int RECORDER_ENTRY_RULER = 3;
    public static final int RECORDER_ENTRY_KEY_ROWS = 1;
    public static final int RECORDER_ENTRY_KEY_STRIPS = 2;
    public static final int RECORDER_ENTRY_KEY_GRAPH = 1;
    public static final String RECORDER_ELEMENT_KEY_STRIP = "recorder_key_strip";
    public static final float RECORDER_LANE_PIXELS = 32f;
    public static final float RECORDER_CLIP_BAR_INSET_PIXELS = 1f;
    public static final String RECORDER_KEY_ROW_SEPARATOR = ":";

    // Recorder Context
    public static final FileMenuTableStruct FILE_MENU_RECORDER = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.RecorderBranch")
            .with(FileMenuAction.NEW, "newRecording")
            .with(FileMenuAction.DUPLICATE, "duplicateRecording")
            .with(FileMenuAction.SAVE, "saveRecording")
            .with(FileMenuAction.DELETE, "deleteRecording")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo")
            .with(FileMenuAction.EXPORT, "exportMedia");
    public static final String RECORDER_TRANSPORT_PROPERTIES_TITLE = "Music";
    public static final CharacterViewTemplateStruct RECORDER_MUSIC_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/Recorder/music_header_row",
            "editor/Recorder/music_item_row",
            "editor/Recorder/music_item_row_selected",
            "editor/Recorder/music_number_row",
            "editor/Recorder/music_text_row",
            "editor/Recorder/music_choice_row",
            "editor/Recorder/music_action_row",
            null,
            "music_row_label",
            "music_row_value",
            "music_row_value_button",
            "music_row_decrease",
            "music_row_increase",
            "music_row_track",
            "music_row_knob",
            null,
            null,
            null);
    public static final CharacterViewTemplateStruct RECORDER_TAKE_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/Recorder/music_header_row",
            "editor/Recorder/recorder_take_row",
            "editor/Recorder/recorder_take_row_selected",
            null,
            null,
            null,
            null,
            null,
            "music_row_label",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    public static final String RECORDER_MENU = "editor/Recorder/Recorder";
    public static final String RECORDER_LAYERS_TITLE_ARMED = "Recorded by the next take";

    // Dev Recorder System
    public static final String RECORDER_PLAYER_DISPLAY_NAME = "Player";
    public static final int RECORDER_TRANSITION_SIDES = 2;
    public static final int RECORDER_TRANSITION_SIDE_WITH = 0;
    public static final int RECORDER_TRANSITION_SIDE_WITHOUT = 1;
    public static final float RECORDER_SAMPLE_INTERVAL = 1f / 60f;
    public static final float RECORDER_WORLD_SAMPLE_INTERVAL = 1f / 30f;
    public static final float RECORDER_WEATHER_SAMPLE_INTERVAL = 1f / 10f;
    public static final int RECORDER_LOOK_HASH_PRIME = 31;
    public static final String RECORDER_MESSAGE_NO_TEMPLATE = "A recorded character's template no longer exists: ";
    public static final String RECORDER_MESSAGE_NO_ITEM = "A recorded item no longer exists: ";
    public static final String RECORDER_MESSAGE_LOOK_REFUSED = "A recorded look no longer fits its character: ";
    public static final String RECORDER_MESSAGE_NO_VEHICLE = "A recorded vehicle type no longer exists: ";

    // Dev Recorder Sound System
    public static final float RECORDER_SOUND_JUMP_SECONDS = 0.25f;
    public static final long RECORDER_PATH_ROOT = 0L;
    public static final long RECORDER_PATH_RADIX = 1_000_003L;
    public static final int RECORDER_MUSIC_PLAYBACK_COUNT = 8;

    // Dev Recorder Transition System
    public static final String RECORDER_TRANSITION_MATERIAL = "editor/RecorderTransitionMaterial";
    public static final String RECORDER_TRANSITION_UNIFORM_FROM = "u_from";
    public static final String RECORDER_TRANSITION_UNIFORM_TO = "u_to";
    public static final String RECORDER_TRANSITION_UNIFORM_MIX_PARAMS = "u_mixParams";
    public static final String RECORDER_TRANSITION_UNIFORM_SIDE_PARAMS = "u_sideParams";
    public static final String RECORDER_TRANSITION_UNIFORM_COLOR = "u_color";

    // Filters Panel System
    public static final String FILTERS_MENU = "editor/Filters/Filters";
    public static final String FILTERS_TEMPLATE_HEADER_ROW = "editor/Filters/filters_header_row";
    public static final String FILTERS_TEMPLATE_TEXT_ROW = "editor/Filters/filters_text_row";
    public static final String FILTERS_TEMPLATE_DETAIL_ROW = "editor/Filters/filters_detail_row";
    public static final String FILTERS_TEMPLATE_FILTER_ROW = "editor/Filters/filters_filter_row";
    public static final String FILTERS_TEMPLATE_FILTER_ROW_SELECTED = "editor/Filters/filters_filter_row_selected";
    public static final String FILTERS_ELEMENT_ROW_LABEL = "filters_row_label";
    public static final String FILTERS_ELEMENT_ROW_VALUE = "filters_row_value";
    public static final int FILTERS_ENTRY_STATUS = 0;
    public static final int FILTERS_ENTRY_FILTERS = 1;
    public static final int FILTERS_ENTRY_DETAILS = 2;
    public static final int FILTERS_ENTRY_LIST_TITLE = 3;
    public static final String FILTERS_TEXT_NO_FILTERS = "No photo filters yet: make one in the Hierarchy";
    public static final String FILTERS_TEXT_NAME = "Name";
    public static final String FILTERS_TEXT_CONTRAST = "Contrast";
    public static final String FILTERS_TEXT_VIGNETTE = "Vignette";
    public static final String FILTERS_TEXT_GRAIN = "Grain";
    public static final String FILTERS_TEXT_DRAG_HINT =
            "Drag a filter onto a clip in a Recorder tab to lay it over the clip";
    public static final String FILTERS_TEXT_FADE_HINT = "A filter fades in and out with its clip's transitions";
    public static final String FILTERS_TEXT_APPLY_HINT =
            "Apply Filter in the Tools tab lays the one picked here on the clip";
    public static final String FILTERS_TEXT_CHANGE_HINT = "Change or remove a clip's filter in the Properties tab";
    public static final String FILTERS_TEXT_EDIT_HINT =
            "Edit filters in the Hierarchy and Info Panel, as photo mode uses them";
    public static final String FILTERS_FORMAT_LIST_TITLE = "Filters (%d)";
    public static final String FILTERS_FORMAT_DECIMAL = "%.2f";

    // Dev Recorder Overlay System
    public static final float RECORDER_OVERLAY_SAMPLE_INTERVAL = 1f / 30f;
    public static final int RECORDER_OVERLAY_KEYFRAME_INTERVAL = 30;
    public static final float RECORDER_SAMPLE_TOLERANCE = 0.001f;
    public static final int RECORDER_INTERFACE_LIVE_LAYER = RenderSetting.LAYER_VITALITY;
    public static final String RECORDER_MESSAGE_OVERLAY_UNREADABLE = "A recorded interface frame could not be read: ";
    public static final String RECORDER_MESSAGE_FLUSH_FAILED = "An interface frame was lost finishing a take: ";

    // Dev Recorder Export System
    public static final int RECORDER_EXPORT_SUPERSAMPLE_SCALE = 2;
    public static final float RECORDER_EXPORT_SHUTTER = 0.5f;
    public static final int RECORDER_EXPORT_WARMUP_IDLE_FRAMES = 8;
    public static final int RECORDER_EXPORT_WARMUP_LIMIT = 1800;
    public static final int RECORDER_EXPORT_SETTLE_LIMIT = 120;
    public static final int RECORDER_EXPORT_FRAME_SLOTS = 2;
    public static final String RECORDER_CAPTURE_FBO = "RecorderCaptureScene";
    public static final String RECORDER_ENCODING_THREAD_NAME = "VideoEncoding";
    public static final String RECORDER_MESSAGE_INTERRUPTED = "The export was interrupted";
}

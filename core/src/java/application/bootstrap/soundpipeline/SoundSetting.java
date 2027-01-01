package application.bootstrap.soundpipeline;

public class SoundSetting {

    /*
     * Every constant the sound pipeline owns: voices, sound defaults, cues, surfaces, decoding and the ambience a
     * window hears.
     */

    // Sound Manager
    public static final int SOUND_MONO_CHANNELS = 1;
    public static final float DEFAULT_SOUND_VOLUME = 1f;
    public static final float DEFAULT_SOUND_PITCH = 1f;

    // Sound Decode Utility
    public static final int SOUND_STEREO_CHANNELS = 2;
    public static final float SOUND_SAMPLE_SCALE = 32767f;

    // Sound Voice Struct
    public static final int SOUND_VOICE_GENERATION_MASK = 0x7FFFFF;
    public static final int SOUND_VOICE_SLOT_BITS = 8;

    // Sound Voice Branch
    public static final float SOUND_LISTENER_FALLBACK_FORWARD_Z = -1f;
    public static final float SOUND_LISTENER_FALLBACK_UP_Y = 1f;
    public static final int SOUND_LISTENER_ORIENTATION_FLOATS = 6;
    public static final int SOUND_VOICE_COUNT = 64;
    public static final int SOUND_VOICE_SLOT_MASK = (1 << SOUND_VOICE_SLOT_BITS) - 1;
    public static final int SOUND_LISTENER_UP_OFFSET = 3;

    // Sound Builder
    public static final String DEFAULT_SOUND_CATEGORY = "effect";
    public static final boolean DEFAULT_SOUND_LOOP = false;
    public static final boolean DEFAULT_SOUND_SPATIAL = false;
    public static final float DEFAULT_SOUND_REFERENCE_DISTANCE = 4f;
    public static final float DEFAULT_SOUND_MAX_DISTANCE = 48f;
    public static final float DEFAULT_SOUND_ROLLOFF = 1f;
    public static final boolean DEFAULT_SOUND_MONO = false;
    public static final float DEFAULT_SOUND_LENGTH = 0f;
    public static final float DEFAULT_SOUND_LOOP_CROSSFADE = 0.5f;
    public static final float DEFAULT_SOUND_LOOP_START = 0f;
    public static final float DEFAULT_SOUND_LOOP_END = 0f;
    public static final int SOUND_MAX_SAMPLE_RATE = 48_000;
    public static final String SOUND_KEY_CATEGORY = "category";
    public static final String SOUND_KEY_VOLUME = "volume";
    public static final String SOUND_KEY_PITCH = "pitch";
    public static final String SOUND_KEY_LOOP = "loop";
    public static final String SOUND_KEY_SPATIAL = "spatial";
    public static final String SOUND_KEY_ROLLOFF = "rolloff";
    public static final String SOUND_KEY_MONO = "mono";
    public static final String SOUND_KEY_LENGTH = "length";
    public static final String SOUND_KEY_REFERENCE_DISTANCE = "referenceDistance";
    public static final String SOUND_KEY_MAX_DISTANCE = "maxDistance";
    public static final String SOUND_KEY_LOOP_CROSSFADE = "loopCrossfade";
    public static final String SOUND_KEY_LOOP_START = "loopStart";
    public static final String SOUND_KEY_LOOP_END = "loopEnd";

    // Sound Cue Manager
    public static final long SOUND_CUE_RANDOM_SEED = 0x50554E44L;
    public static final String SOUND_SURFACE_NONE = "";
    public static final String SOUND_SURFACE_CUE_PATH = "surfaces/";
    public static final String SOUND_SURFACE_STEP_CUE = "/Step";
    public static final String SOUND_SURFACE_DIG_CUE = "/Dig";
    public static final String SOUND_SURFACE_BREAK_CUE = "/Break";
    public static final String SOUND_SURFACE_PLACE_CUE = "/Place";
    public static final String SOUND_CUE_PATH = "soundcues";

    // Sound Cue Builder
    public static final float DEFAULT_SOUND_CUE_VOLUME = 1f;
    public static final float DEFAULT_SOUND_CUE_VOLUME_VARIANCE = 0f;
    public static final float DEFAULT_SOUND_CUE_PITCH = 1f;
    public static final float DEFAULT_SOUND_CUE_PITCH_VARIANCE = 0f;
    public static final float DEFAULT_SOUND_CUE_FADE_SECONDS = 0.5f;
    public static final String SOUND_CUE_KEY_SOUNDS = "sounds";
    public static final String SOUND_CUE_KEY_VOLUME = "volume";
    public static final String SOUND_CUE_KEY_PITCH = "pitch";
    public static final String SOUND_CUE_KEY_VOLUME_VARIANCE = "volumeVariance";
    public static final String SOUND_CUE_KEY_PITCH_VARIANCE = "pitchVariance";
    public static final String SOUND_CUE_KEY_FADE_SECONDS = "fadeSeconds";

    // Block Branch
    public static final String SOUND_CUE_TURNED = "combat/Turned";

    // Serving Branch
    public static final String SOUND_CUE_SCOOPED = "items/Scooped";

    // Dev Recorder Sound System
    public static final float SOUND_SECONDS_PER_MILLI = 0.001f;

    // Item Branch
    public static final String SOUND_CUE_PICK_UP = "items/PickUp";
    public static final String SOUND_CUE_SET_DOWN = "items/SetDown";

    // Ambience Layer
    public static final String SOUND_CUE_WIND = "ambience/Wind";
    public static final String SOUND_CUE_WIND_STRONG = "ambience/WindStrong";
    public static final String SOUND_CUE_TREES_CALM = "ambience/TreesCalm";
    public static final String SOUND_CUE_TREES_WINDY = "ambience/TreesWindy";
    public static final String SOUND_CUE_TREES_STORMY = "ambience/TreesStormy";
    public static final String SOUND_CUE_RAIN = "ambience/Rain";
    public static final String SOUND_CUE_RAIN_HEAVY = "ambience/RainHeavy";
    public static final String SOUND_CUE_OCEAN = "ambience/Ocean";
    public static final String SOUND_CUE_SHORE = "ambience/Shore";
    public static final String SOUND_CUE_BIRDS = "ambience/Birds";
    public static final String SOUND_CUE_CRICKETS = "ambience/Crickets";
    public static final String SOUND_CUE_UNDERWATER = "ambience/Underwater";
    public static final String SOUND_CUE_THUNDER = "ambience/Thunder";
    public static final String SOUND_CUE_GUST = "ambience/Gust";

    // Ambience Sound System
    public static final long SOUND_AMBIENCE_RANDOM_SEED = 0x414D4249L;
    public static final float SOUND_WIND_SPEED_FULL = 12f;
    public static final float SOUND_WIND_STRONG_START = 0.55f;
    public static final float SOUND_RAIN_HEAVY_START = 0.6f;
    public static final float SOUND_OCEAN_HEARD_HEIGHT = 24f;
    public static final float SOUND_DAY_TWILIGHT = 0.15f;
    public static final float SOUND_TREES_WIND_BANDS = 2f;
    public static final float SOUND_BIRDS_OPEN_SHARE = 0.35f;
    public static final float SOUND_THUNDER_START = 0.7f;
    public static final float SOUND_THUNDER_SECONDS_MIN = 9f;
    public static final float SOUND_THUNDER_SECONDS_MAX = 40f;
    public static final float SOUND_GUST_START = 0.6f;
    public static final float SOUND_GUST_SECONDS_MIN = 6f;
    public static final float SOUND_GUST_SECONDS_MAX = 22f;
}

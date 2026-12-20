package application.bootstrap.soundpipeline;

public class SoundSetting {

    /*
     * Every constant the sound pipeline owns: voices, sound defaults, cues, surfaces and decoding.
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

    // Dev Recorder Sound System
    public static final float SOUND_SECONDS_PER_MILLI = 0.001f;

    // Item Branch
    public static final String SOUND_CUE_PICK_UP = "items/PickUp";
    public static final String SOUND_CUE_SET_DOWN = "items/SetDown";
}

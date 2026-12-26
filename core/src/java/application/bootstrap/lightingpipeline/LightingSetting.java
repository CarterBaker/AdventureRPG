package application.bootstrap.lightingpipeline;

public class LightingSetting {

    /*
     * Every constant the lighting pipeline owns: sun, moon and star light,
     * comets and meteors, and the uniforms that carry them.
     */

    // Natural Light Uniforms
    public static final String UNIFORM_SUN_DIRECTION = "u_sunDirection";
    public static final String UNIFORM_SUN_INTENSITY = "u_sunIntensity";
    public static final String UNIFORM_SUN_COLOR = "u_sunColor";
    public static final String UNIFORM_MOON_DIRECTION = "u_moonDirection";
    public static final String UNIFORM_MOON_INTENSITY = "u_moonIntensity";
    public static final String UNIFORM_MOON_COLOR = "u_moonColor";
    public static final String UNIFORM_STAR_ROTATION = "u_starRotation";
    public static final String UNIFORM_SKY_POLE = "u_skyPole";
    public static final String UNIFORM_SUN_PLACE = "u_sunPlace";
    public static final String UNIFORM_MOON_PLACES = "u_moonPlaces";
    public static final String UNIFORM_MOON_LOOKS = "u_moonLooks";
    public static final String UNIFORM_MOON_COUNT = "u_moonCount";
    public static final String UNIFORM_SUN_SQUASH = "u_sunSquash";
    public static final String UNIFORM_COMET_HEADS = "u_cometHeads";
    public static final String UNIFORM_COMET_TAILS = "u_cometTails";
    public static final String UNIFORM_COMET_COLORS = "u_cometColors";
    public static final String UNIFORM_COMET_COUNT = "u_cometCount";
    public static final String UNIFORM_METEOR_HEADS = "u_meteorHeads";
    public static final String UNIFORM_METEOR_TAILS = "u_meteorTails";
    public static final String UNIFORM_METEOR_COUNT = "u_meteorCount";

    // Sun Warmth System
    public static final float SUN_WARMTH_CLOUD_SHARE = 0.85f;
    public static final float SUN_WARMTH_DEGREES = 15f;
    public static final float SUN_WARMTH_CAST_BLOCKS = 48f;
    public static final float SUN_WARMTH_DAY_SHARE = 0.25f;

    // Sun Light
    public static final float SUN_SPACE_LEAST_ELEVATION = 0.35f;

    // Moon Light
    public static final float MOON_BRIGHTNESS_BASE = 0.7f;
    public static final float MOON_BRIGHTNESS_LUNAR_SCALE = 0.3f;
    public static final float MOON_COLOR_R = 0.75f;
    public static final float MOON_COLOR_G = 0.85f;
    public static final float MOON_COLOR_B = 1.0f;
    public static final float MOON_PHASE_MIN = 0.05f;
    public static final float MOON_PHASE_MAX = 0.95f;
    public static final float MOON_MAX_INTENSITY = 0.25f;
    public static final float MOON_INTENSITY_CEILING = 0.18f;
    public static final float MOON_MAX_SIZE_SHARE = 4f;

    // Comets
    public static final double COMET_FAINTEST_LIGHT = 0.02;
    public static final double COMET_BRIGHTEST_LIGHT = 12.0;

    // Meteors
    public static final int SKY_MAX_METEORS = 12;
    public static final double METEOR_LONGEST_STEP_HOURS = 1.0;
    public static final double METEOR_NEAREST_RADIANS = 0.1;
    public static final double METEOR_FARTHEST_RADIANS = 1.5;
    public static final double METEOR_SHORTEST_RADIANS = 0.1;
    public static final double METEOR_LONGEST_RADIANS = 0.45;
    public static final double METEOR_TRAIL_RADIANS = 0.16;
    public static final float METEOR_SHORTEST_SECONDS = 0.35f;
    public static final float METEOR_LONGEST_SECONDS = 1.1f;
    public static final float METEOR_FAINTEST_LIGHT = 0.15f;
    public static final float METEOR_WIDTH_RADIANS = 0.0016f;
}

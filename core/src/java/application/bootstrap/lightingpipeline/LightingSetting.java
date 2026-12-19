package application.bootstrap.lightingpipeline;

public class LightingSetting {

    /*
     * Every constant the lighting pipeline owns: sun, moon and star light and the uniforms that carry them.
     */

    // Natural Light Uniforms
    public static final String UNIFORM_SUN_DIRECTION = "u_sunDirection";
    public static final String UNIFORM_SUN_INTENSITY = "u_sunIntensity";
    public static final String UNIFORM_SUN_COLOR = "u_sunColor";
    public static final String UNIFORM_MOON_DIRECTION = "u_moonDirection";
    public static final String UNIFORM_MOON_INTENSITY = "u_moonIntensity";
    public static final String UNIFORM_MOON_COLOR = "u_moonColor";
    public static final String UNIFORM_STAR_ROTATION = "u_starRotation";
    public static final String UNIFORM_SUN_SCALE = "u_sunScale";
    public static final String UNIFORM_MOON_SCALE = "u_moonScale";
    public static final String UNIFORM_SUN_SQUASH = "u_sunSquash";
    public static final String UNIFORM_MOON_SQUASH = "u_moonSquash";

    // Moon Light
    public static final float MOON_BRIGHTNESS_BASE = 0.7f;
    public static final float MOON_BRIGHTNESS_LUNAR_SCALE = 0.3f;
    public static final float MOON_COLOR_R = 0.75f;
    public static final float MOON_COLOR_G = 0.85f;
    public static final float MOON_COLOR_B = 1.0f;
    public static final float MOON_PHASE_MIN = 0.05f;
    public static final float MOON_PHASE_MAX = 0.95f;
    public static final float MOON_MAX_INTENSITY = 0.25f;
}

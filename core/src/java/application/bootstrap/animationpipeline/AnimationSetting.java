package application.bootstrap.animationpipeline;

public class AnimationSetting {

    /*
     * Every constant the animation pipeline owns: rig springs and their wind, blending, colliders, parts, face
     * animation, curves and animation clip files.
     */

    // Rig Springs
    public static final int RIG_SPRING_MIN_BONES = 2;
    public static final float RIG_SPRING_STIFFNESS_MAX = 2000f;
    public static final float RIG_SPRING_DAMPING_MAX = 100f;
    public static final float RIG_SPRING_GRAVITY_MAX = 50f;
    public static final float RIG_SPRING_DRAG_MAX = 50f;
    public static final float RIG_SPRING_RADIUS_MAX = 0.5f;
    public static final float RIG_SPRING_RADIUS_DEFAULT = 0.01f;

    // Rig Colliders
    public static final int RIG_COLLIDER_MAX = 32;
    public static final float RIG_COLLIDER_RADIUS_MAX = 2f;

    // Rig Parts
    public static final String RIG_PART_RESERVED_WHOLE = "whole";
    public static final String RIG_PART_RESERVED_HAIR = "hair";

    // Animation Fields
    public static final String ANIMATION_FIELD_TRACKS = "tracks";
    public static final String ANIMATION_FIELD_PARTS = "parts";
    public static final String ANIMATION_FIELD_MORPHS = "morphs";
    public static final String ANIMATION_FIELD_TIME = "time";
    public static final String ANIMATION_FIELD_VALUE = "value";
    public static final String ANIMATION_FIELD_RIG = "rig";
    public static final String ANIMATION_FIELD_LOOP = "loop";
    public static final String ANIMATION_FIELD_ROTATION = "rotation";
    public static final String ANIMATION_FIELD_POSITION = "position";
    public static final String ANIMATION_FIELD_SCALE = "scale";
    public static final String ANIMATION_FIELD_MODE = "mode";
    public static final String ANIMATION_FIELD_IN = "in";
    public static final String ANIMATION_FIELD_OUT = "out";
    public static final String[] ANIMATION_AXIS_NAMES = { "x", "y", "z" };
    public static final int ANIMATION_HANDLE_LENGTH = 2;

    // Animation
    public static final float ANIMATION_BLEND_SECONDS = 0.22f;
    public static final float DEFAULT_ANIMATION_LAYER_WEIGHT = 1f;
    public static final float DEFAULT_ANIMATION_NODE_DELAY = 0f;
    public static final float DEFAULT_ANIMATION_NODE_RATE = 1f;

    // Animation Poses
    public static final String ANIMATION_POSE_FOLDER = "poses";
}

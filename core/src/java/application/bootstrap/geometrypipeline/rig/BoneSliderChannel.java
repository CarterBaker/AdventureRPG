package application.bootstrap.geometrypipeline.rig;

import application.bootstrap.geometrypipeline.GeometrySetting;
import engine.root.EngineSetting;

public enum BoneSliderChannel {

    /*
     * One of the nine ways a bone can be a character slider: its joint moved
     * along an axis in blocks under its parent, turned about an axis in
     * degrees on its bind rotation, or its skin sized along an axis as a
     * fraction. A rig names the channels each bone offers as sliders; a left
     * and right pair offers one slider, the right side taking the mirror of
     * the move across x and of the turns about y and z, as a mirrored pose
     * does. Each kind carries the range a new slider of it starts with.
     */

    MOVE_X(GeometrySetting.BONE_SLIDER_KIND_MOVE, EngineSetting.AXIS_X, -1f),
    MOVE_Y(GeometrySetting.BONE_SLIDER_KIND_MOVE, EngineSetting.AXIS_Y, 1f),
    MOVE_Z(GeometrySetting.BONE_SLIDER_KIND_MOVE, EngineSetting.AXIS_Z, 1f),
    TURN_X(GeometrySetting.BONE_SLIDER_KIND_TURN, EngineSetting.AXIS_X, 1f),
    TURN_Y(GeometrySetting.BONE_SLIDER_KIND_TURN, EngineSetting.AXIS_Y, -1f),
    TURN_Z(GeometrySetting.BONE_SLIDER_KIND_TURN, EngineSetting.AXIS_Z, -1f),
    SIZE_X(GeometrySetting.BONE_SLIDER_KIND_SIZE, EngineSetting.AXIS_X, 1f),
    SIZE_Y(GeometrySetting.BONE_SLIDER_KIND_SIZE, EngineSetting.AXIS_Y, 1f),
    SIZE_Z(GeometrySetting.BONE_SLIDER_KIND_SIZE, EngineSetting.AXIS_Z, 1f);

    // Values
    public static final BoneSliderChannel[] VALUES = values();

    // Internal
    private final int kind;
    private final int axis;
    private final float mirrorSign;

    // Constructor \\

    BoneSliderChannel(int kind, int axis, float mirrorSign) {

        this.kind = kind;
        this.axis = axis;
        this.mirrorSign = mirrorSign;
    }

    // Accessible \\

    public int getKind() {
        return kind;
    }

    public int getAxis() {
        return axis;
    }

    public float getMirrorSign() {
        return mirrorSign;
    }

    public int getBit() {
        return 1 << ordinal();
    }

    public float getDefaultRange() {
        return GeometrySetting.BONE_SLIDER_DEFAULT_RANGES[kind];
    }
}

package editor.bootstrap.recorderpipeline.recording;

import editor.bootstrap.recorderpipeline.RecorderSetting;

public enum RecorderCurveProperty {

    /*
     * Every value a take holds that a curve can carry, each with the words the
     * Keys tab shows for it and the kind of value it is. Positions are read
     * across chunks from where a track began, so a curve of one runs on
     * unbroken. The camera's look and the turn of items and vehicles are kept
     * as yaw, pitch and roll, so each bends on its own. A vehicle has one
     * brace, hoist or opening for each of its masts, sails and doors.
     * RecorderSetting's RECORDER_CURVE_PROPERTIES_ lists say which a camera, a
     * character, an item, a vehicle, the weather, the clock and an animation
     * clip's bone hold, in the order the Keys tab lists them; a bone's are its
     * clip's channel slots, in their order, and a clip's morphs are each a
     * weight.
     */

    POSITION_X(RecorderSetting.RECORDER_CURVE_LABEL_POSITION_X, RecorderCurveKind.DISTANCE),
    POSITION_Y(RecorderSetting.RECORDER_CURVE_LABEL_POSITION_Y, RecorderCurveKind.DISTANCE),
    POSITION_Z(RecorderSetting.RECORDER_CURVE_LABEL_POSITION_Z, RecorderCurveKind.DISTANCE),
    YAW(RecorderSetting.RECORDER_CURVE_LABEL_YAW, RecorderCurveKind.ANGLE),
    PITCH(RecorderSetting.RECORDER_CURVE_LABEL_PITCH, RecorderCurveKind.DEGREES),
    ROLL(RecorderSetting.RECORDER_CURVE_LABEL_ROLL, RecorderCurveKind.ANGLE),
    SHAKE_YAW(RecorderSetting.RECORDER_CURVE_LABEL_SHAKE_YAW, RecorderCurveKind.DEGREES),
    SHAKE_PITCH(RecorderSetting.RECORDER_CURVE_LABEL_SHAKE_PITCH, RecorderCurveKind.DEGREES),
    SHAKE_ROLL(RecorderSetting.RECORDER_CURVE_LABEL_SHAKE_ROLL, RecorderCurveKind.DEGREES),
    FIELD_OF_VIEW(RecorderSetting.RECORDER_CURVE_LABEL_FIELD_OF_VIEW, RecorderCurveKind.DEGREES),
    FACING(RecorderSetting.RECORDER_CURVE_LABEL_FACING, RecorderCurveKind.ANGLE),
    TURN_RATE(RecorderSetting.RECORDER_CURVE_LABEL_TURN_RATE, RecorderCurveKind.SCALAR),
    LOOK_YAW(RecorderSetting.RECORDER_CURVE_LABEL_LOOK_YAW, RecorderCurveKind.ANGLE),
    LOOK_PITCH(RecorderSetting.RECORDER_CURVE_LABEL_LOOK_PITCH, RecorderCurveKind.DEGREES),
    GROUND_SPEED(RecorderSetting.RECORDER_CURVE_LABEL_GROUND_SPEED, RecorderCurveKind.SCALAR),
    RISE_SPEED(RecorderSetting.RECORDER_CURVE_LABEL_RISE_SPEED, RecorderCurveKind.SCALAR),
    GROUND_OFFSET(RecorderSetting.RECORDER_CURVE_LABEL_GROUND_OFFSET, RecorderCurveKind.DISTANCE),
    RUDDER(RecorderSetting.RECORDER_CURVE_LABEL_RUDDER, RecorderCurveKind.DEGREES),
    THROTTLE(RecorderSetting.RECORDER_CURVE_LABEL_THROTTLE, RecorderCurveKind.SCALAR),
    INFLATION(RecorderSetting.RECORDER_CURVE_LABEL_INFLATION, RecorderCurveKind.SCALAR),
    BRACE(RecorderSetting.RECORDER_CURVE_LABEL_BRACE, RecorderCurveKind.DEGREES),
    HOIST(RecorderSetting.RECORDER_CURVE_LABEL_HOIST, RecorderCurveKind.SCALAR),
    DOOR(RecorderSetting.RECORDER_CURVE_LABEL_DOOR, RecorderCurveKind.SCALAR),
    DRIFT_X(RecorderSetting.RECORDER_CURVE_LABEL_DRIFT_X, RecorderCurveKind.DISTANCE),
    DRIFT_Z(RecorderSetting.RECORDER_CURVE_LABEL_DRIFT_Z, RecorderCurveKind.DISTANCE),
    GUST(RecorderSetting.RECORDER_CURVE_LABEL_GUST, RecorderCurveKind.SCALAR),
    TIME(RecorderSetting.RECORDER_CURVE_LABEL_TIME, RecorderCurveKind.CLOCK),
    BONE_ROTATION_X(RecorderSetting.RECORDER_CURVE_LABEL_BONE_ROTATION_X, RecorderCurveKind.DEGREES),
    BONE_ROTATION_Y(RecorderSetting.RECORDER_CURVE_LABEL_BONE_ROTATION_Y, RecorderCurveKind.DEGREES),
    BONE_ROTATION_Z(RecorderSetting.RECORDER_CURVE_LABEL_BONE_ROTATION_Z, RecorderCurveKind.DEGREES),
    BONE_POSITION_X(RecorderSetting.RECORDER_CURVE_LABEL_BONE_POSITION_X, RecorderCurveKind.DISTANCE),
    BONE_POSITION_Y(RecorderSetting.RECORDER_CURVE_LABEL_BONE_POSITION_Y, RecorderCurveKind.DISTANCE),
    BONE_POSITION_Z(RecorderSetting.RECORDER_CURVE_LABEL_BONE_POSITION_Z, RecorderCurveKind.DISTANCE),
    BONE_SCALE_X(RecorderSetting.RECORDER_CURVE_LABEL_BONE_SCALE_X, RecorderCurveKind.SCALAR),
    BONE_SCALE_Y(RecorderSetting.RECORDER_CURVE_LABEL_BONE_SCALE_Y, RecorderCurveKind.SCALAR),
    BONE_SCALE_Z(RecorderSetting.RECORDER_CURVE_LABEL_BONE_SCALE_Z, RecorderCurveKind.SCALAR),
    MORPH_WEIGHT(RecorderSetting.RECORDER_CURVE_LABEL_MORPH_WEIGHT, RecorderCurveKind.SCALAR);

    // Internal
    private final String label;
    private final RecorderCurveKind kind;

    // Constructor \\

    RecorderCurveProperty(String label, RecorderCurveKind kind) {

        this.label = label;
        this.kind = kind;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public RecorderCurveKind getKind() {
        return kind;
    }

    public boolean isPosition() {
        return this == POSITION_X || this == POSITION_Y || this == POSITION_Z;
    }
}

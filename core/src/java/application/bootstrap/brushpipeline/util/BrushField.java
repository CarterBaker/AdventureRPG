package application.bootstrap.brushpipeline.util;

import engine.root.EngineSetting;

public enum BrushField {

    /*
     * The numbers a brush tip carries, each with its key in the preset file,
     * the range it is held to and the value it takes when the file leaves it
     * out. Hardness is the share of the radius stamped at full strength
     * before the edge fades, Density the share of covered pixels each stamp
     * touches, Spacing the gap between stamps as a share of the tip's width,
     * Ratio how far the tip is squashed across its length, one keeping its
     * whole shape and less flattening it toward a chisel, and Angle how far
     * in degrees that length is turned counterclockwise. How strongly and
     * how widely a tip strokes is the tool's.
     */

    HARDNESS(EngineSetting.BRUSH_KEY_HARDNESS, 0f, 1f, EngineSetting.BRUSH_HARDNESS_DEFAULT),
    DENSITY(EngineSetting.BRUSH_KEY_DENSITY, EngineSetting.BRUSH_FIELD_MIN, 1f, EngineSetting.BRUSH_DENSITY_DEFAULT),
    SPACING(EngineSetting.BRUSH_KEY_SPACING, EngineSetting.BRUSH_FIELD_MIN, 1f, EngineSetting.BRUSH_SPACING_DEFAULT),
    RATIO(EngineSetting.BRUSH_KEY_RATIO, EngineSetting.BRUSH_FIELD_MIN, 1f, EngineSetting.BRUSH_RATIO_DEFAULT),
    ANGLE(EngineSetting.BRUSH_KEY_ANGLE, 0f, EngineSetting.BRUSH_ANGLE_MAX, EngineSetting.BRUSH_ANGLE_DEFAULT);

    // Values
    public static final BrushField[] VALUES = values();

    // Internal
    private final String key;
    private final float min;
    private final float max;
    private final float defaultValue;

    // Constructor \\

    BrushField(String key, float min, float max, float defaultValue) {
        this.key = key;
        this.min = min;
        this.max = max;
        this.defaultValue = defaultValue;
    }

    // Range \\

    public float clamp(float value) {
        return Math.max(min, Math.min(max, value));
    }

    // Accessible \\

    public String getKey() {
        return key;
    }

    public float getDefaultValue() {
        return defaultValue;
    }
}

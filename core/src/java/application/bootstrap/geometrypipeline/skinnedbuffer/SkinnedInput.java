package application.bootstrap.geometrypipeline.skinnedbuffer;

import application.bootstrap.geometrypipeline.GeometrySetting;

public enum SkinnedInput {

    /*
     * The inputs each shading model of a skinned character reads, the only
     * appearance values the shaders know by role: each is the "model" it
     * belongs to (the zone a face is made of), the name a race's "shading"
     * block binds it by, whether it is a color or an amount, its index among
     * those of its kind in the palette row (CharacterAppearance.glsl), and
     * the value it reads as while a race binds it to nothing. Which of a
     * race's colors and amounts feeds each input is the race's own.
     */

    SKIN_COLOR("skin", "color", true, GeometrySetting.SKINNED_INPUT_COLOR_SKIN, 1f),
    EYE_COLOR("eye", "color", true, GeometrySetting.SKINNED_INPUT_COLOR_EYE, 1f),
    HAIR_COLOR("hair", "color", true, GeometrySetting.SKINNED_INPUT_COLOR_HAIR, 1f),
    BROW_COLOR("brow", "color", true, GeometrySetting.SKINNED_INPUT_COLOR_BROW, 1f),
    TEETH_COLOR("teeth", "color", true, GeometrySetting.SKINNED_INPUT_COLOR_TEETH, 1f),
    MOUTH_COLOR("mouth", "color", true, GeometrySetting.SKINNED_INPUT_COLOR_MOUTH, 1f),
    CLOTH_COLOR("cloth", "color", true, GeometrySetting.SKINNED_INPUT_COLOR_CLOTH, 1f),
    EYE_IRIS_SIZE("eye", "iris_size", false, GeometrySetting.SKINNED_INPUT_AMOUNT_IRIS_SIZE, 1f),
    EYE_PUPIL_SIZE("eye", "pupil_size", false, GeometrySetting.SKINNED_INPUT_AMOUNT_PUPIL_SIZE, 1f),
    HAIR_SHINE("hair", "shine", false, GeometrySetting.SKINNED_INPUT_AMOUNT_HAIR_SHINE, 0f);

    // Values
    public static final SkinnedInput[] VALUES = values();

    // Internal
    private final String modelName;
    private final String inputName;
    private final boolean color;
    private final int index;
    private final float neutral;

    // Constructor \\

    SkinnedInput(String modelName, String inputName, boolean color, int index, float neutral) {

        this.modelName = modelName;
        this.inputName = inputName;
        this.color = color;
        this.index = index;
        this.neutral = neutral;
    }

    // Accessible \\

    public String getModelName() {
        return modelName;
    }

    public String getInputName() {
        return inputName;
    }

    public boolean isColor() {
        return color;
    }

    public int getIndex() {
        return index;
    }

    public float getNeutral() {
        return neutral;
    }
}

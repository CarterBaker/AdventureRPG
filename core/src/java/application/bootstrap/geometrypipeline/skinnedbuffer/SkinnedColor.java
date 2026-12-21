package application.bootstrap.geometrypipeline.skinnedbuffer;

import application.bootstrap.geometrypipeline.GeometrySetting;

public enum SkinnedColor {

    /*
     * The colors a skinned character is shaded with, one palette texel each at
     * its GeometrySetting index (CharacterAppearance.glsl): skin, iris, hair, brows and
     * lashes, lips, blush, freckles, clothing, nipples, body hair, teeth,
     * eyeshadow and eyeliner.
     */

    SKIN(GeometrySetting.SKINNED_COLOR_SKIN),
    EYES(GeometrySetting.SKINNED_COLOR_EYES),
    HAIR(GeometrySetting.SKINNED_COLOR_HAIR),
    BROWS(GeometrySetting.SKINNED_COLOR_BROWS),
    LIPS(GeometrySetting.SKINNED_COLOR_LIPS),
    BLUSH(GeometrySetting.SKINNED_COLOR_BLUSH),
    FRECKLES(GeometrySetting.SKINNED_COLOR_FRECKLES),
    CLOTH(GeometrySetting.SKINNED_COLOR_CLOTH),
    NIPPLES(GeometrySetting.SKINNED_COLOR_NIPPLES),
    BODY_HAIR(GeometrySetting.SKINNED_COLOR_BODY_HAIR),
    TEETH(GeometrySetting.SKINNED_COLOR_TEETH),
    EYESHADOW(GeometrySetting.SKINNED_COLOR_EYESHADOW),
    LINER(GeometrySetting.SKINNED_COLOR_LINER);

    // Values
    public static final SkinnedColor[] VALUES = values();

    // Internal
    private final int index;

    // Constructor \\

    SkinnedColor(int index) {
        this.index = index;
    }

    // Accessible \\

    public int getIndex() {
        return index;
    }
}

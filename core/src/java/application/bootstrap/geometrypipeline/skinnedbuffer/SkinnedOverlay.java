package application.bootstrap.geometrypipeline.skinnedbuffer;

import application.bootstrap.geometrypipeline.GeometrySetting;

public enum SkinnedOverlay {

    /*
     * The marks painted over a skinned character's skin rather than modelled
     * into it, each tinted by its color and shown as far as its detail
     * amount, in this order (CharacterAppearance.glsl), each laid over the
     * ones before: the makeup (blush, eyeshadow, lips and eyeliner), the
     * brows, the nipples, and the body hair of the chest, stomach, groin,
     * underarms, arms and legs. Where each lies on a body is its model's,
     * written beside the colors and details of every draw.
     */

    BLUSH(GeometrySetting.SKINNED_OVERLAY_BLUSH, SkinnedColor.BLUSH, SkinnedDetail.BLUSH),
    EYESHADOW(GeometrySetting.SKINNED_OVERLAY_EYESHADOW, SkinnedColor.EYESHADOW, SkinnedDetail.EYESHADOW),
    LIPS(GeometrySetting.SKINNED_OVERLAY_LIPS, SkinnedColor.LIPS, SkinnedDetail.LIPS),
    EYELINER(GeometrySetting.SKINNED_OVERLAY_EYELINER, SkinnedColor.LINER, SkinnedDetail.LINER),
    BROWS(GeometrySetting.SKINNED_OVERLAY_BROWS, SkinnedColor.BROWS, SkinnedDetail.BROWS),
    NIPPLES(GeometrySetting.SKINNED_OVERLAY_NIPPLES, SkinnedColor.NIPPLES, SkinnedDetail.NIPPLES),
    CHEST_HAIR(GeometrySetting.SKINNED_OVERLAY_CHEST_HAIR, SkinnedColor.BODY_HAIR, SkinnedDetail.CHEST_HAIR),
    STOMACH_HAIR(GeometrySetting.SKINNED_OVERLAY_STOMACH_HAIR, SkinnedColor.BODY_HAIR, SkinnedDetail.STOMACH_HAIR),
    PUBIC_HAIR(GeometrySetting.SKINNED_OVERLAY_PUBIC_HAIR, SkinnedColor.BODY_HAIR, SkinnedDetail.PUBIC_HAIR),
    UNDERARM_HAIR(GeometrySetting.SKINNED_OVERLAY_UNDERARM_HAIR, SkinnedColor.BODY_HAIR, SkinnedDetail.UNDERARM_HAIR),
    ARM_HAIR(GeometrySetting.SKINNED_OVERLAY_ARM_HAIR, SkinnedColor.BODY_HAIR, SkinnedDetail.ARM_HAIR),
    LEG_HAIR(GeometrySetting.SKINNED_OVERLAY_LEG_HAIR, SkinnedColor.BODY_HAIR, SkinnedDetail.LEG_HAIR);

    // Values
    public static final SkinnedOverlay[] VALUES = values();

    // Internal
    private final int index;
    private final SkinnedColor color;
    private final SkinnedDetail detail;

    // Constructor \\

    SkinnedOverlay(int index, SkinnedColor color, SkinnedDetail detail) {

        this.index = index;
        this.color = color;
        this.detail = detail;
    }

    // Utility \\

    public static SkinnedOverlay findByDetail(SkinnedDetail detail) {

        for (SkinnedOverlay overlay : VALUES)
            if (overlay.detail == detail)
                return overlay;

        return null;
    }

    // Accessible \\

    public int getIndex() {
        return index;
    }

    public SkinnedColor getColor() {
        return color;
    }

    public SkinnedDetail getDetail() {
        return detail;
    }
}

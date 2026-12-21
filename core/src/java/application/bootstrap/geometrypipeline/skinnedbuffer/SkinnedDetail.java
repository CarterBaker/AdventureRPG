package application.bootstrap.geometrypipeline.skinnedbuffer;

import application.bootstrap.geometrypipeline.GeometrySetting;

public enum SkinnedDetail {

    /*
     * The amounts a skinned character's procedural shading reads, four to a
     * palette texel at their GeometrySetting index (CharacterAppearance.glsl): iris and pupil
     * size, hair shine, freckles and skin blemishes, and how far each
     * overlay shows (SkinnedOverlay): the lips, blush and eyeliner, the
     * brows' thickness, the nipples, the body hair of the chest, stomach,
     * groin, underarms, arms and legs, and the eyeshadow.
     */

    IRIS_SIZE(GeometrySetting.SKINNED_DETAIL_IRIS_SIZE),
    PUPIL_SIZE(GeometrySetting.SKINNED_DETAIL_PUPIL_SIZE),
    HAIR_SHINE(GeometrySetting.SKINNED_DETAIL_HAIR_SHINE),
    LIPS(GeometrySetting.SKINNED_DETAIL_LIPS),
    BLUSH(GeometrySetting.SKINNED_DETAIL_BLUSH),
    FRECKLES(GeometrySetting.SKINNED_DETAIL_FRECKLES),
    LINER(GeometrySetting.SKINNED_DETAIL_LINER),
    BLEMISHES(GeometrySetting.SKINNED_DETAIL_BLEMISHES),
    BROWS(GeometrySetting.SKINNED_DETAIL_BROWS),
    NIPPLES(GeometrySetting.SKINNED_DETAIL_NIPPLES),
    CHEST_HAIR(GeometrySetting.SKINNED_DETAIL_CHEST_HAIR),
    STOMACH_HAIR(GeometrySetting.SKINNED_DETAIL_STOMACH_HAIR),
    PUBIC_HAIR(GeometrySetting.SKINNED_DETAIL_PUBIC_HAIR),
    UNDERARM_HAIR(GeometrySetting.SKINNED_DETAIL_UNDERARM_HAIR),
    ARM_HAIR(GeometrySetting.SKINNED_DETAIL_ARM_HAIR),
    LEG_HAIR(GeometrySetting.SKINNED_DETAIL_LEG_HAIR),
    EYESHADOW(GeometrySetting.SKINNED_DETAIL_EYESHADOW);

    // Values
    public static final SkinnedDetail[] VALUES = values();

    // Internal
    private final int index;

    // Constructor \\

    SkinnedDetail(int index) {
        this.index = index;
    }

    // Accessible \\

    public int getIndex() {
        return index;
    }
}

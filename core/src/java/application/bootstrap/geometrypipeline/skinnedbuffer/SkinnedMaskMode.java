package application.bootstrap.geometrypipeline.skinnedbuffer;

import application.bootstrap.geometrypipeline.GeometrySetting;

public enum SkinnedMaskMode {

    /*
     * What a skinned draw does with the bones in its mask, written as its index
     * into the palette row's header (CharacterAppearance.glsl): None draws
     * everything, Hide cuts away every fragment those bones move at all, as a
     * character seen from its own eyes loses its head, and Show keeps only the
     * fragments those bones carry at least half of, as a part editor shows the
     * part alone. Severed keeps them the same way and paints what is seen
     * through the cuts the draw carries as open flesh.
     */

    NONE(GeometrySetting.SKINNED_MASK_NONE),
    HIDE(GeometrySetting.SKINNED_MASK_HIDE),
    SHOW(GeometrySetting.SKINNED_MASK_SHOW),
    SEVERED(GeometrySetting.SKINNED_MASK_SEVERED);

    // Values
    public static final SkinnedMaskMode[] VALUES = values();

    // Internal
    private final int index;

    // Constructor \\

    SkinnedMaskMode(int index) {
        this.index = index;
    }

    // Accessible \\

    public int getIndex() {
        return index;
    }
}

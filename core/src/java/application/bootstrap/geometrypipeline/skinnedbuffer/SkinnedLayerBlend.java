package application.bootstrap.geometrypipeline.skinnedbuffer;

import application.bootstrap.geometrypipeline.GeometrySetting;

public enum SkinnedLayerBlend {

    /*
     * How a painted layer meets the skin under it where it covers: painted
     * over in its own color, or the skin tinted by its color, as a blemish
     * darkens whatever skin it sits on.
     */

    PAINT(GeometrySetting.SKINNED_LAYER_BLEND_PAINT),
    TINT(GeometrySetting.SKINNED_LAYER_BLEND_TINT);

    // Values
    public static final SkinnedLayerBlend[] VALUES = values();

    // Internal
    private final int index;

    // Constructor \\

    SkinnedLayerBlend(int index) {
        this.index = index;
    }

    // Accessible \\

    public int getIndex() {
        return index;
    }
}

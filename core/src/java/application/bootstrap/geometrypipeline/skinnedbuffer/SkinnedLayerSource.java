package application.bootstrap.geometrypipeline.skinnedbuffer;

import application.bootstrap.geometrypipeline.GeometrySetting;

public enum SkinnedLayerSource {

    /*
     * Where a painted layer's pattern comes from, each drawn its own way
     * (characters/shading/LayerShading.glsl): an image painted over one
     * region of the body's UV layout, in the style worn, or spots scattered
     * over the bind-pose surface, so they stay put as the face moves, as
     * freckles and blemishes are.
     */

    IMAGE(GeometrySetting.SKINNED_LAYER_SOURCE_IMAGE),
    SPOTS(GeometrySetting.SKINNED_LAYER_SOURCE_SPOTS);

    // Values
    public static final SkinnedLayerSource[] VALUES = values();

    // Internal
    private final int index;

    // Constructor \\

    SkinnedLayerSource(int index) {
        this.index = index;
    }

    // Accessible \\

    public int getIndex() {
        return index;
    }
}

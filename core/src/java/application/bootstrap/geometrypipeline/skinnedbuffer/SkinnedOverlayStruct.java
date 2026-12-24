package application.bootstrap.geometrypipeline.skinnedbuffer;

import application.bootstrap.geometrypipeline.GeometrySetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class SkinnedOverlayStruct extends StructPackage {

    /*
     * Where one image layer lies on a model and the styles it may paint there: the region of the model's UV layout its
     * images cover and its set of material variants (SkinnedVariantStruct). Written into each draw's layer texels as
     * the region and the tile and relief of the style worn (CharacterAppearance.glsl). Immutable once built.
     */

    // Styles
    private final SkinnedVariantStruct skinnedVariantStruct;

    // Placement
    private final float[] region;

    // Constructor \\

    public SkinnedOverlayStruct(SkinnedVariantStruct skinnedVariantStruct, float[] region) {

        // Styles
        this.skinnedVariantStruct = skinnedVariantStruct;

        // Placement
        this.region = region;
    }

    // Write \\

    public void write(float[] out, int offset, int styleIndex) {

        int texel = EngineSetting.COLOR_CHANNEL_COUNT;
        int imageBase = offset + GeometrySetting.SKINNED_LAYER_IMAGE_TEXEL * texel;

        System.arraycopy(region, 0, out, offset + GeometrySetting.SKINNED_LAYER_REGION_TEXEL * texel, texel);
        out[imageBase + GeometrySetting.SKINNED_LAYER_TILE_CHANNEL] = skinnedVariantStruct.getTile(styleIndex);
        out[imageBase + GeometrySetting.SKINNED_LAYER_RELIEF_CHANNEL] = skinnedVariantStruct.getRelief(styleIndex);
    }

    // Accessible \\

    public int getTile(int styleIndex) {
        return skinnedVariantStruct.getTile(styleIndex);
    }

    public int getStyleCount() {
        return skinnedVariantStruct.getCount();
    }

    public String getStyleName(int styleIndex) {
        return skinnedVariantStruct.getName(styleIndex);
    }

    public int findStyle(String styleName) {
        return skinnedVariantStruct.find(styleName);
    }

    public int getDefaultStyle() {
        return skinnedVariantStruct.getDefault();
    }
}

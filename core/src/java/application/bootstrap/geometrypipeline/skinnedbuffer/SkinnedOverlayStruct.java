package application.bootstrap.geometrypipeline.skinnedbuffer;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class SkinnedOverlayStruct extends StructPackage {

    /*
     * Where one overlay lies on a model and the styles it may paint there: the region of the model's UV layout its
     * images cover and its set of material variants (SkinnedVariantStruct). Written into each draw as three texels, the
     * tile of the style worn, the region and its relief (CharacterAppearance.glsl). Immutable once built.
     */

    // Styles
    private final SkinnedVariantStruct skinnedVariantStruct;

    // Region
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
        int reliefBase = offset + GeometrySetting.SKINNED_OVERLAY_RELIEF_TEXEL * texel;

        skinnedVariantStruct.writeTile(out, offset, styleIndex);
        System.arraycopy(region, 0, out, offset + GeometrySetting.SKINNED_OVERLAY_REGION_TEXEL * texel, texel);
        Arrays.fill(out, reliefBase, reliefBase + texel, 0f);
        out[reliefBase] = skinnedVariantStruct.getRelief(styleIndex);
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

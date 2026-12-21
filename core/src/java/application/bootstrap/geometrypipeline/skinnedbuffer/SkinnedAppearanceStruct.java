package application.bootstrap.geometrypipeline.skinnedbuffer;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class SkinnedAppearanceStruct extends StructPackage {

    /*
     * The appearance one skinned draw writes into its instance's palette row
     * after the bones: a header texel (x = SkinnedMaskMode), one texel per
     * SkinnedColor, the SkinnedDetail amounts four to a texel, the bone mask
     * three texels per SkinnedOverlay placing it and the style worn on the
     * model drawn, the tile of the material variant the part drawn shows
     * (zero for a part showing its own texture) and the bone mask of every
     * bone a spring chain simulates, whose cloth the wind flutters,
     * followed by the morph weights of the mesh they were resolved for — a
     * mesh worn over it plays them through the body morph each of its own
     * morphs follows, and any other mesh drawn with this appearance, hair
     * worn on the body, gets zero weights.
     * Reused as a mutable scratch by whoever submits skinned draws, holding
     * the weights array it is lent, never a copy.
     */

    // Texels
    private final float[] texels;

    // Morphs
    private MeshHandle morphMeshHandle;
    private float[] morphWeights;
    private int[] morphSources;

    // Constructor \\

    public SkinnedAppearanceStruct() {

        // Texels
        this.texels = new float[getTexelCount() * EngineSetting.COLOR_CHANNEL_COUNT];

        reset();
    }

    // Management \\

    public void reset() {

        Arrays.fill(texels, 0f);

        for (SkinnedColor skinnedColor : SkinnedColor.VALUES)
            setColor(skinnedColor, EngineSetting.COLOR_WHITE);

        morphMeshHandle = null;
        morphWeights = null;
        morphSources = null;
    }

    public void setBoneMask(SkinnedBoneMaskStruct skinnedBoneMaskStruct) {

        texels[0] = skinnedBoneMaskStruct.getMode().getIndex();
        skinnedBoneMaskStruct.write(texels, getMaskTexel() * EngineSetting.COLOR_CHANNEL_COUNT);
    }

    public void setOverlay(SkinnedOverlay skinnedOverlay, SkinnedOverlayStruct skinnedOverlayStruct, int styleIndex) {

        int base = (getMaskTexel() + GeometrySetting.SKINNED_BONE_MASK_TEXELS
                + skinnedOverlay.getIndex() * GeometrySetting.SKINNED_OVERLAY_TEXELS)
                * EngineSetting.COLOR_CHANNEL_COUNT;

        if (skinnedOverlayStruct != null) {
            skinnedOverlayStruct.write(texels, base, styleIndex);
            return;
        }

        Arrays.fill(
                texels,
                base,
                base + GeometrySetting.SKINNED_OVERLAY_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT,
                0f);
    }

    public void setVariant(SkinnedVariantStruct skinnedVariantStruct, int variantIndex) {

        int base = getVariantTexel() * EngineSetting.COLOR_CHANNEL_COUNT;

        if (skinnedVariantStruct != null) {
            skinnedVariantStruct.writeTile(texels, base, variantIndex);
            return;
        }

        Arrays.fill(texels, base, base + GeometrySetting.SKINNED_VARIANT_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT,
                0f);
    }

    public void setColor(SkinnedColor skinnedColor, Color color) {

        int base = (GeometrySetting.SKINNED_APPEARANCE_HEADER_TEXELS + skinnedColor.getIndex())
                * EngineSetting.COLOR_CHANNEL_COUNT;

        texels[base + EngineSetting.RGBA_RED_OFFSET] = color.r;
        texels[base + EngineSetting.RGBA_GREEN_OFFSET] = color.g;
        texels[base + EngineSetting.RGBA_BLUE_OFFSET] = color.b;
        texels[base + EngineSetting.RGBA_ALPHA_OFFSET] = color.a;
    }

    public void setDetail(SkinnedDetail skinnedDetail, float amount) {
        texels[(GeometrySetting.SKINNED_APPEARANCE_HEADER_TEXELS + GeometrySetting.SKINNED_COLOR_COUNT)
                * EngineSetting.COLOR_CHANNEL_COUNT + skinnedDetail.getIndex()] = amount;
    }

    public void setSpringBones(SkinnedBoneMaskStruct springSkinnedBoneMaskStruct) {
        springSkinnedBoneMaskStruct.write(texels, getSpringTexel() * EngineSetting.COLOR_CHANNEL_COUNT);
    }

    public void setMorphWeights(MeshHandle meshHandle, float[] weights) {

        this.morphMeshHandle = meshHandle;
        this.morphWeights = weights;
        this.morphSources = null;
    }

    public void setMorphSources(MeshHandle meshHandle, int[] sources) {

        this.morphMeshHandle = meshHandle;
        this.morphSources = sources;
    }

    // Write \\

    public void write(float[] out, int offset) {
        System.arraycopy(texels, 0, out, offset, texels.length);
    }

    public void writeMorphWeights(MeshHandle meshHandle, float[] out, int offset) {

        int morphCount = meshHandle.getMorphCount();
        boolean resolved = meshHandle == morphMeshHandle && morphWeights != null;

        for (int m = 0; m < morphCount; m++) {

            int source = morphSources != null ? morphSources[m] : m;

            out[offset + m] = resolved && source >= 0 && source < morphWeights.length ? morphWeights[source] : 0f;
        }
    }

    // Accessible \\

    public static int getTexelCount() {
        return getSpringTexel() + GeometrySetting.SKINNED_BONE_MASK_TEXELS;
    }

    private static int getSpringTexel() {
        return getVariantTexel() + GeometrySetting.SKINNED_VARIANT_TEXELS;
    }

    private static int getVariantTexel() {
        return getMaskTexel() + GeometrySetting.SKINNED_BONE_MASK_TEXELS
                + GeometrySetting.SKINNED_OVERLAY_COUNT * GeometrySetting.SKINNED_OVERLAY_TEXELS;
    }

    private static int getMaskTexel() {
        return GeometrySetting.SKINNED_APPEARANCE_HEADER_TEXELS + GeometrySetting.SKINNED_COLOR_COUNT
                + GeometrySetting.SKINNED_APPEARANCE_DETAIL_TEXELS;
    }
}

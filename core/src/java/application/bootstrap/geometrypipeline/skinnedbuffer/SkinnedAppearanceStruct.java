package application.bootstrap.geometrypipeline.skinnedbuffer;

import java.util.Arrays;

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
    private MeshHandle morphMesh;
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

        morphMesh = null;
        morphWeights = null;
        morphSources = null;
    }

    // The bones this draw hides or alone shows, copied in whole
    public void setBoneMask(SkinnedBoneMaskStruct boneMask) {
        texels[0] = boneMask.getMode().ordinal();
        boneMask.write(texels, getMaskTexel() * EngineSetting.COLOR_CHANNEL_COUNT);
    }

    // Where an overlay lies on the model drawn and the style it paints; null where the model places none, so it
    // paints nothing
    public void setOverlay(SkinnedOverlay skinnedOverlay, SkinnedOverlayStruct overlay, int styleIndex) {

        int base = (getMaskTexel() + EngineSetting.SKINNED_BONE_MASK_TEXELS
                + skinnedOverlay.ordinal() * EngineSetting.SKINNED_OVERLAY_TEXELS) * EngineSetting.COLOR_CHANNEL_COUNT;

        if (overlay != null) {
            overlay.write(texels, base, styleIndex);
            return;
        }

        Arrays.fill(
                texels,
                base,
                base + EngineSetting.SKINNED_OVERLAY_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT,
                0f);
    }

    // The variant a part is drawn in, by its place among the variants given; none shows the part's own texture
    public void setVariant(SkinnedVariantStruct variants, int variantIndex) {

        int base = getVariantTexel() * EngineSetting.COLOR_CHANNEL_COUNT;

        if (variants != null) {
            variants.writeTile(texels, base, variantIndex);
            return;
        }

        Arrays.fill(texels, base, base + EngineSetting.SKINNED_VARIANT_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT, 0f);
    }

    public void setColor(SkinnedColor skinnedColor, Color color) {

        int base = (EngineSetting.SKINNED_APPEARANCE_HEADER_TEXELS + skinnedColor.ordinal())
                * EngineSetting.COLOR_CHANNEL_COUNT;

        texels[base] = color.r;
        texels[base + 1] = color.g;
        texels[base + 2] = color.b;
        texels[base + 3] = color.a;
    }

    public void setDetail(SkinnedDetail skinnedDetail, float amount) {
        texels[(EngineSetting.SKINNED_APPEARANCE_HEADER_TEXELS + SkinnedColor.VALUES.length)
                * EngineSetting.COLOR_CHANNEL_COUNT + skinnedDetail.ordinal()] = amount;
    }

    // The bones a spring chain simulates, copied in whole: the cloth they carry flutters in the wind
    public void setSpringBones(SkinnedBoneMaskStruct springBones) {
        springBones.write(texels, getSpringTexel() * EngineSetting.COLOR_CHANNEL_COUNT);
    }

    // Lends the morph weights resolved for one mesh, by that mesh's morph index
    public void setMorphWeights(MeshHandle meshHandle, float[] weights) {
        this.morphMesh = meshHandle;
        this.morphWeights = weights;
        this.morphSources = null;
    }

    // Plays the weights lent through another mesh's morphs, each the weight of the morph its source names
    // (INDEX_NOT_FOUND for none), as a garment's morphs follow the body's of the same names
    public void setMorphSources(MeshHandle meshHandle, int[] sources) {
        this.morphMesh = meshHandle;
        this.morphSources = sources;
    }

    // Write \\

    public void write(float[] out, int offset) {
        System.arraycopy(texels, 0, out, offset, texels.length);
    }

    // The weights of a mesh's morphs, in order; zero for a mesh the weights were not resolved for
    public void writeMorphWeights(MeshHandle meshHandle, float[] out, int offset) {

        int morphCount = meshHandle.getMorphCount();
        boolean resolved = meshHandle == morphMesh && morphWeights != null;

        for (int m = 0; m < morphCount; m++) {

            int source = morphSources != null ? morphSources[m] : m;

            out[offset + m] = resolved && source >= 0 && source < morphWeights.length ? morphWeights[source] : 0f;
        }
    }

    // Accessible \\

    public static int getTexelCount() {
        return getSpringTexel() + EngineSetting.SKINNED_BONE_MASK_TEXELS;
    }

    private static int getSpringTexel() {
        return getVariantTexel() + EngineSetting.SKINNED_VARIANT_TEXELS;
    }

    private static int getVariantTexel() {
        return getMaskTexel() + EngineSetting.SKINNED_BONE_MASK_TEXELS
                + SkinnedOverlay.VALUES.length * EngineSetting.SKINNED_OVERLAY_TEXELS;
    }

    private static int getMaskTexel() {
        return EngineSetting.SKINNED_APPEARANCE_HEADER_TEXELS + SkinnedColor.VALUES.length
                + EngineSetting.SKINNED_APPEARANCE_DETAIL_TEXELS;
    }
}

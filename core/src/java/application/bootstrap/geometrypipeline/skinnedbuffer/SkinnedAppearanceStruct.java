package application.bootstrap.geometrypipeline.skinnedbuffer;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;

public class SkinnedAppearanceStruct extends StructPackage {

    /*
     * The appearance one skinned draw writes into its instance's palette row after the bones: a header texel (x =
     * SkinnedMaskMode, y = the number of painted layers), one texel per color input of the shading models
     * (SkinnedInput), their amount inputs four to a texel, the bone mask, four texels per painted layer up to
     * SKINNED_LAYER_MAX (how it is drawn, its region or spot pattern, its color and amount, and the tile and relief of
     * the style worn), the tile of the material variant the part drawn shows or the tiles it swaps (zero for a part
     * showing its own texture) and the bone mask of every bone a spring chain simulates, whose cloth the wind flutters,
     * two texels per place a severed body is cut (its middle and radius, and the way it faces, where the body is
     * drawn), counted in the header's z, followed by the morph weights of the mesh they were resolved for — a mesh worn
     * over it plays them through the body morph each of its own morphs follows, and any other mesh drawn with this
     * appearance, hair worn on the body, gets zero weights. Reused as a mutable scratch by whoever submits skinned
     * draws, holding the weights array it is lent, never a copy.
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

        for (SkinnedInput skinnedInput : SkinnedInput.VALUES)
            if (skinnedInput.isColor())
                setInputColor(skinnedInput, EngineSetting.COLOR_WHITE);
            else
                setInputAmount(skinnedInput, skinnedInput.getNeutral());

        morphMeshHandle = null;
        morphWeights = null;
        morphSources = null;
    }

    public void setBoneMask(SkinnedBoneMaskStruct skinnedBoneMaskStruct) {

        texels[0] = skinnedBoneMaskStruct.getMode().getIndex();
        skinnedBoneMaskStruct.write(texels, getMaskTexel() * EngineSetting.COLOR_CHANNEL_COUNT);
    }

    public void addCut(Vector3 position, Vector3 facing, float radius) {

        int cutCount = (int) texels[GeometrySetting.SKINNED_CUT_COUNT_CHANNEL];

        if (cutCount == GeometrySetting.SKINNED_CUT_MAX)
            return;

        int base = (getCutTexel() + cutCount * GeometrySetting.SKINNED_CUT_TEXELS) * EngineSetting.COLOR_CHANNEL_COUNT;
        int facingBase = base + EngineSetting.COLOR_CHANNEL_COUNT;

        texels[base + EngineSetting.AXIS_X] = position.x;
        texels[base + EngineSetting.AXIS_Y] = position.y;
        texels[base + EngineSetting.AXIS_Z] = position.z;
        texels[base + GeometrySetting.SKINNED_CUT_RADIUS_CHANNEL] = radius;
        texels[facingBase + EngineSetting.AXIS_X] = facing.x;
        texels[facingBase + EngineSetting.AXIS_Y] = facing.y;
        texels[facingBase + EngineSetting.AXIS_Z] = facing.z;
        texels[GeometrySetting.SKINNED_CUT_COUNT_CHANNEL] = cutCount + 1;
    }

    public void setLayerCount(int layerCount) {
        texels[GeometrySetting.SKINNED_LAYER_COUNT_CHANNEL] = layerCount;
    }

    public void setLayer(
            int layerIndex,
            SkinnedLayerStruct skinnedLayerStruct,
            SkinnedOverlayStruct skinnedOverlayStruct,
            int styleIndex,
            Color color,
            float amount) {

        int texel = EngineSetting.COLOR_CHANNEL_COUNT;
        int base = (getLayerTexel() + layerIndex * GeometrySetting.SKINNED_LAYER_TEXELS) * texel;
        int kindBase = base + GeometrySetting.SKINNED_LAYER_KIND_TEXEL * texel;
        int regionBase = base + GeometrySetting.SKINNED_LAYER_REGION_TEXEL * texel;
        int colorBase = base + GeometrySetting.SKINNED_LAYER_COLOR_TEXEL * texel;

        Arrays.fill(texels, base, base + GeometrySetting.SKINNED_LAYER_TEXELS * texel, 0f);

        texels[kindBase + GeometrySetting.SKINNED_LAYER_SOURCE_CHANNEL] =
                skinnedLayerStruct.getSkinnedLayerSource().getIndex();
        texels[kindBase + GeometrySetting.SKINNED_LAYER_BLEND_CHANNEL] =
                skinnedLayerStruct.getSkinnedLayerBlend().getIndex();
        texels[kindBase + GeometrySetting.SKINNED_LAYER_MASK_CHANNEL] = skinnedLayerStruct.getMaskChannel();
        texels[colorBase + EngineSetting.RGBA_RED_OFFSET] = color.r;
        texels[colorBase + EngineSetting.RGBA_GREEN_OFFSET] = color.g;
        texels[colorBase + EngineSetting.RGBA_BLUE_OFFSET] = color.b;
        texels[colorBase + GeometrySetting.SKINNED_LAYER_AMOUNT_CHANNEL] = amount;

        if (skinnedLayerStruct.getSkinnedLayerSource() == SkinnedLayerSource.SPOTS) {
            texels[regionBase + GeometrySetting.SKINNED_LAYER_CELLS_CHANNEL] = skinnedLayerStruct.getCells();
            texels[regionBase + GeometrySetting.SKINNED_LAYER_DENSITY_CHANNEL] = skinnedLayerStruct.getDensity();
            texels[regionBase + GeometrySetting.SKINNED_LAYER_STRENGTH_CHANNEL] = skinnedLayerStruct.getStrength();
            return;
        }

        if (skinnedOverlayStruct != null)
            skinnedOverlayStruct.write(texels, base, styleIndex);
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

    public void setTileSwaps(SkinnedTileSwapStruct skinnedTileSwapStruct) {
        skinnedTileSwapStruct.write(texels, getVariantTexel() * EngineSetting.COLOR_CHANNEL_COUNT);
    }

    public void setInputColor(SkinnedInput skinnedInput, Color color) {

        int base = (GeometrySetting.SKINNED_APPEARANCE_HEADER_TEXELS + skinnedInput.getIndex())
                * EngineSetting.COLOR_CHANNEL_COUNT;

        texels[base + EngineSetting.RGBA_RED_OFFSET] = color.r;
        texels[base + EngineSetting.RGBA_GREEN_OFFSET] = color.g;
        texels[base + EngineSetting.RGBA_BLUE_OFFSET] = color.b;
        texels[base + EngineSetting.RGBA_ALPHA_OFFSET] = color.a;
    }

    public void setInputAmount(SkinnedInput skinnedInput, float amount) {
        texels[(GeometrySetting.SKINNED_APPEARANCE_HEADER_TEXELS + GeometrySetting.SKINNED_INPUT_COLOR_COUNT)
                * EngineSetting.COLOR_CHANNEL_COUNT + skinnedInput.getIndex()] = amount;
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
        return getCutTexel() + GeometrySetting.SKINNED_CUT_MAX * GeometrySetting.SKINNED_CUT_TEXELS;
    }

    private static int getCutTexel() {
        return getSpringTexel() + GeometrySetting.SKINNED_BONE_MASK_TEXELS;
    }

    private static int getSpringTexel() {
        return getVariantTexel() + GeometrySetting.SKINNED_VARIANT_TEXELS;
    }

    private static int getVariantTexel() {
        return getLayerTexel() + GeometrySetting.SKINNED_LAYER_MAX * GeometrySetting.SKINNED_LAYER_TEXELS;
    }

    private static int getLayerTexel() {
        return getMaskTexel() + GeometrySetting.SKINNED_BONE_MASK_TEXELS;
    }

    private static int getMaskTexel() {
        return GeometrySetting.SKINNED_APPEARANCE_HEADER_TEXELS + GeometrySetting.SKINNED_INPUT_COLOR_COUNT
                + GeometrySetting.SKINNED_INPUT_AMOUNT_TEXELS;
    }
}

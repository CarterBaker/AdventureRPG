package application.bootstrap.geometrypipeline.skinnedbuffer;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.matrices.Matrix4;

public class SkinnedBufferInstance extends InstancePackage {

    /*
     * One instanced skinned draw per rigged mesh. Cleared at the start of each
     * frame's gather, then addInstance() adds each visible entity's model
     * matrix and its palette row — skinning matrices, appearance and morph
     * weights. Nothing persists across frames.
     */

    // Internal
    private SkinnedBufferData skinnedBufferData;

    // Constructor \\

    public void constructor(SkinnedBufferData skinnedBufferData) {

        // Internal
        this.skinnedBufferData = skinnedBufferData;
    }

    // Frame Lifecycle \\

    public void clear() {

        skinnedBufferData.setInstanceCount(0);

        if (!skinnedBufferData.matchesMesh())
            skinnedBufferData.relayout();
    }

    public int addInstance(
            Matrix4 modelMatrix,
            SkinnedAppearanceStruct skinnedAppearanceStruct,
            Matrix4[] skinningMatrices) {

        int index = skinnedBufferData.getInstanceCount();

        if (index >= skinnedBufferData.getMaxInstances())
            grow();

        System.arraycopy(
                modelMatrix.val, 0,
                skinnedBufferData.getInstanceData(), index * GeometrySetting.SKINNED_INSTANCE_FLOATS,
                GeometrySetting.SKINNED_INSTANCE_MODEL_FLOATS);
        writePaletteRow(index, skinnedAppearanceStruct, skinningMatrices);

        skinnedBufferData.setInstanceCount(index + 1);

        return index;
    }

    // Write \\

    private void writePaletteRow(
            int index,
            SkinnedAppearanceStruct skinnedAppearanceStruct,
            Matrix4[] skinningMatrices) {

        float[] paletteData = skinnedBufferData.getPaletteData();
        int base = index * skinnedBufferData.getRowFloats();
        int boneCount = Math.min(skinningMatrices.length, skinnedBufferData.getBoneCapacity());

        skinnedAppearanceStruct.write(paletteData, base
                + skinnedBufferData.getAppearanceBase() * EngineSetting.COLOR_CHANNEL_COUNT);
        skinnedAppearanceStruct.writeMorphWeights(getMeshHandle(), paletteData, base
                + skinnedBufferData.getMorphBase() * EngineSetting.COLOR_CHANNEL_COUNT);

        for (int bone = 0; bone < boneCount; bone++)
            skinningMatrices[bone].writeAffineRows(
                    paletteData,
                    base + bone * GeometrySetting.SKINNED_BONE_TEXELS_PER_BONE * EngineSetting.COLOR_CHANNEL_COUNT);
    }

    // Growth \\

    private void grow() {

        int newMax = skinnedBufferData.getMaxInstances() * EngineSetting.SCRATCH_BUFFER_GROWTH_FACTOR;

        float[] grownInstances = new float[newMax * GeometrySetting.SKINNED_INSTANCE_FLOATS];

        System.arraycopy(
                skinnedBufferData.getInstanceData(), 0,
                grownInstances, 0,
                skinnedBufferData.getInstanceData().length);

        float[] grownPalette = new float[newMax * skinnedBufferData.getRowFloats()];

        System.arraycopy(
                skinnedBufferData.getPaletteData(), 0,
                grownPalette, 0,
                skinnedBufferData.getPaletteData().length);

        skinnedBufferData.setMaxInstances(newMax);
        skinnedBufferData.setInstanceData(grownInstances);
        skinnedBufferData.setPaletteData(grownPalette);
        skinnedBufferData.setNeedsGpuRealloc(true);
    }

    public void clearNeedsGpuRealloc() {
        skinnedBufferData.setNeedsGpuRealloc(false);
    }

    // Accessible \\

    public SkinnedBufferData getSkinnedBufferData() {
        return skinnedBufferData;
    }

    public MeshHandle getMeshHandle() {
        return skinnedBufferData.getMeshHandle();
    }

    public RigHandle getRigHandle() {
        return skinnedBufferData.getRigHandle();
    }

    public int getInstanceVBO() {
        return skinnedBufferData.getInstanceVBO();
    }

    public int getPaletteTexture() {
        return skinnedBufferData.getPaletteTexture();
    }

    public int getAppearanceBase() {
        return skinnedBufferData.getAppearanceBase();
    }

    public int getMorphBase() {
        return skinnedBufferData.getMorphBase();
    }

    public int getInstanceCount() {
        return skinnedBufferData.getInstanceCount();
    }

    public int getMaxInstances() {
        return skinnedBufferData.getMaxInstances();
    }

    public int getBoneCapacity() {
        return skinnedBufferData.getBoneCapacity();
    }

    public boolean needsGpuRealloc() {
        return skinnedBufferData.isNeedsGpuRealloc();
    }

    public boolean isEmpty() {
        return skinnedBufferData.getInstanceCount() == 0;
    }
}
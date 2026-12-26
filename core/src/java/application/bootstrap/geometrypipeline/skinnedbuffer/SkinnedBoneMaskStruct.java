package application.bootstrap.geometrypipeline.skinnedbuffer;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class SkinnedBoneMaskStruct extends StructPackage {

    /*
     * A set of a rig's bones a skinned draw hides or alone shows, and which
     * of the two. The set is packed SKINNED_BONE_MASK_BITS bones to a float,
     * exact as a whole number, four floats to a palette texel, so the vertex
     * shader tests a bone with one shift. Built once when what it masks
     * changes and copied into each draw's appearance, never per frame.
     */

    // Mode
    private SkinnedMaskMode mode;

    // Bits
    private final float[] bits;

    // Constructor \\

    public SkinnedBoneMaskStruct() {

        // Bits
        this.bits = new float[GeometrySetting.SKINNED_BONE_MASK_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT];

        clear();
    }

    // Management \\

    public void clear() {

        this.mode = SkinnedMaskMode.NONE;
        Arrays.fill(bits, 0f);
    }

    public void setMode(SkinnedMaskMode mode) {
        this.mode = mode;
    }

    public void addBone(int boneIndex) {

        int channel = boneIndex / GeometrySetting.SKINNED_BONE_MASK_BITS;
        int bit = 1 << (boneIndex % GeometrySetting.SKINNED_BONE_MASK_BITS);

        bits[channel] = (int) bits[channel] | bit;
    }

    public void removeBone(int boneIndex) {

        int channel = boneIndex / GeometrySetting.SKINNED_BONE_MASK_BITS;
        int bit = 1 << (boneIndex % GeometrySetting.SKINNED_BONE_MASK_BITS);

        bits[channel] = (int) bits[channel] & ~bit;
    }

    public void follow(SkinnedBoneMaskStruct leaderSkinnedBoneMaskStruct, RigHandle followerRigHandle) {

        set(leaderSkinnedBoneMaskStruct);

        for (int i = followerRigHandle.getSharedBoneCount(); i < followerRigHandle.getBoneCount(); i++) {

            removeBone(i);

            if (hasBone(followerRigHandle.getBone(i).getParentIndex()))
                addBone(i);
        }
    }

    public void addBranch(RigHandle rigHandle, int boneIndex) {

        addBone(boneIndex);

        for (int i = boneIndex + 1; i < rigHandle.getBoneCount(); i++)
            if (!rigHandle.getBone(i).isRoot() && hasBone(rigHandle.getBone(i).getParentIndex()))
                addBone(i);
    }

    public void addBones(SkinnedBoneMaskStruct sourceSkinnedBoneMaskStruct) {
        for (int i = 0; i < bits.length; i++)
            bits[i] = (int) bits[i] | (int) sourceSkinnedBoneMaskStruct.bits[i];
    }

    public void removeBones(SkinnedBoneMaskStruct sourceSkinnedBoneMaskStruct) {
        for (int i = 0; i < bits.length; i++)
            bits[i] = (int) bits[i] & ~(int) sourceSkinnedBoneMaskStruct.bits[i];
    }

    public void set(SkinnedBoneMaskStruct sourceSkinnedBoneMaskStruct) {

        this.mode = sourceSkinnedBoneMaskStruct.mode;
        System.arraycopy(sourceSkinnedBoneMaskStruct.bits, 0, bits, 0, bits.length);
    }

    // Write \\

    public void write(float[] out, int offset) {
        System.arraycopy(bits, 0, out, offset, bits.length);
    }

    // Accessible \\

    public SkinnedMaskMode getMode() {
        return mode;
    }

    public boolean isHidden(int boneIndex) {
        return mode != SkinnedMaskMode.NONE && (mode == SkinnedMaskMode.HIDE) == hasBone(boneIndex);
    }

    public boolean hasBone(int boneIndex) {

        int channel = boneIndex / GeometrySetting.SKINNED_BONE_MASK_BITS;
        int bit = 1 << (boneIndex % GeometrySetting.SKINNED_BONE_MASK_BITS);

        return ((int) bits[channel] & bit) != 0;
    }
}

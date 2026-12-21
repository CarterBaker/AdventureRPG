package application.bootstrap.geometrypipeline.rig;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBoneMaskStruct;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

public class RigData extends DataPackage {

    /*
     * Immutable bone hierarchy for one rig under its registered name, stored
     * parent before child so poses evaluate in one pass, with the IK handles
     * its tools pose limbs and digits through and the spring chains the
     * runtime simulates in place of any key — every bone a chain turns, and
     * the chain each bone belongs to and a bone mask of every chain bone a
     * skinned draw hands its shader, found once here, and the colliders
     * its bones carry for those chains to rest against. It names the parts
     * of the body its editors work on closely, any the rig chooses, each by
     * the bones it holds, and the clips its editors strike as poses.
     * Bind-pose world matrices and their inverses are baked once per rig
     * whenever it is built. A rig may follow another, as a worn piece's own
     * skeleton follows the body wearing it: its first bones are the leader's
     * first bones by name and parent, posed by the leader, and every bone
     * after them is its own.
     */

    // Identity
    private final String rigName;

    // Shared Rig
    private final RigHandle leaderRigHandle;
    private final int sharedBoneCount;

    // Bones
    private final RigBoneStruct[] bones;
    private final Object2IntOpenHashMap<String> boneName2Index;

    // IK
    private final RigIkChainStruct[] ikChains;

    // Spring
    private final RigSpringChainStruct[] springChains;
    private final int[] bone2SpringChain;
    private final int[] springCarriedBones;
    private final SkinnedBoneMaskStruct springSkinnedBoneMaskStruct;

    // Colliders
    private final RigColliderStruct[] colliders;

    // Parts
    private final RigPartStruct[] parts;
    private final String[] poseNames;

    // Bind Pose
    private final Matrix4[] bindWorldMatrices;
    private final Matrix4[] bindWorldInverseMatrices;

    // Constructor \\

    public RigData(
            String rigName,
            RigBoneStruct[] bones,
            Object2IntOpenHashMap<String> boneName2Index,
            RigIkChainStruct[] ikChains,
            RigSpringChainStruct[] springChains,
            RigColliderStruct[] colliders,
            RigPartStruct[] parts,
            String[] poseNames,
            RigHandle leaderRigHandle,
            int sharedBoneCount) {

        // Identity
        this.rigName = rigName;

        // Leader
        this.leaderRigHandle = leaderRigHandle;
        this.sharedBoneCount = sharedBoneCount;

        // Bones
        this.bones = bones;
        this.boneName2Index = boneName2Index;

        // IK
        this.ikChains = ikChains;

        // Springs
        this.springChains = springChains;
        this.bone2SpringChain = resolveSpringChains(bones.length, springChains);
        this.springCarriedBones = resolveSpringCarried(bones.length, springChains);
        this.springSkinnedBoneMaskStruct = new SkinnedBoneMaskStruct();

        for (int i = 0; i < bones.length; i++)
            if (bone2SpringChain[i] != EngineSetting.INDEX_NOT_FOUND)
                springSkinnedBoneMaskStruct.addBone(i);

        // Colliders
        this.colliders = colliders;

        // Parts
        this.parts = parts;
        this.poseNames = poseNames;

        this.bindWorldMatrices = new Matrix4[bones.length];
        this.bindWorldInverseMatrices = new Matrix4[bones.length];
        bakeBindPose();
    }

    // Bind Pose \\

    private void bakeBindPose() {

        Vector3 unitScale = new Vector3(1f, 1f, 1f);
        Matrix4 local = new Matrix4();
        Matrix4 scratchA = new Matrix4();
        Matrix4 scratchB = new Matrix4();

        for (int i = 0; i < bones.length; i++) {

            RigBoneStruct rigBoneStruct = bones[i];

            TransformUtility.composeLocal(rigBoneStruct.getPosition(), rigBoneStruct.getRotation(), unitScale, local,
                    scratchA, scratchB);

            Matrix4 world = rigBoneStruct.isRoot()
                    ? new Matrix4(local)
                    : new Matrix4(bindWorldMatrices[rigBoneStruct.getParentIndex()]).multiply(local);

            bindWorldMatrices[i] = world;
            bindWorldInverseMatrices[i] = new Matrix4(world).inverse();
        }
    }

    // Springs \\

    private static int[] resolveSpringChains(int boneCount, RigSpringChainStruct[] springChains) {

        int[] chains = new int[boneCount];

        Arrays.fill(chains, EngineSetting.INDEX_NOT_FOUND);

        for (int c = 0; c < springChains.length; c++)
            for (int j = 0; j < springChains[c].getBoneCount(); j++)
                chains[springChains[c].getBone(j)] = c;

        return chains;
    }

    private static int[] resolveSpringCarried(int boneCount, RigSpringChainStruct[] springChains) {

        boolean[] carried = new boolean[boneCount];
        int count = 0;

        for (RigSpringChainStruct rigSpringChainStruct : springChains)
            for (int j = 0; j < rigSpringChainStruct.getBoneCount(); j++)
                for (int bone : rigSpringChainStruct.getCarried(j))
                    if (!carried[bone]) {
                        carried[bone] = true;
                        count++;
                    }

        int[] bones = new int[count];
        int next = 0;

        for (int i = 0; i < boneCount; i++)
            if (carried[i])
                bones[next++] = i;

        return bones;
    }

    // Structure \\

    public boolean hasSameStructure(RigData otherRigData) {

        if (otherRigData.bones.length != bones.length || otherRigData.springChains.length != springChains.length
                || otherRigData.leaderRigHandle != leaderRigHandle || otherRigData.sharedBoneCount != sharedBoneCount)
            return false;

        for (int i = 0; i < bones.length; i++)
            if (!bones[i].getName().equals(otherRigData.bones[i].getName())
                    || bones[i].getParentIndex() != otherRigData.bones[i].getParentIndex())
                return false;

        for (int c = 0; c < springChains.length; c++)
            if (!hasSameBones(springChains[c], otherRigData.springChains[c]))
                return false;

        return true;
    }

    public boolean keepsBones(RigData otherRigData, int keptCount) {

        if (otherRigData.bones.length < keptCount || bones.length < keptCount)
            return false;

        for (int i = 0; i < keptCount; i++)
            if (!bones[i].getName().equals(otherRigData.bones[i].getName())
                    || bones[i].getParentIndex() != otherRigData.bones[i].getParentIndex())
                return false;

        return true;
    }

    private static boolean hasSameBones(
            RigSpringChainStruct firstRigSpringChainStruct,
            RigSpringChainStruct secondRigSpringChainStruct) {

        if (firstRigSpringChainStruct.getBoneCount() != secondRigSpringChainStruct.getBoneCount())
            return false;

        for (int j = 0; j < firstRigSpringChainStruct.getBoneCount(); j++)
            if (firstRigSpringChainStruct.getBone(j) != secondRigSpringChainStruct.getBone(j))
                return false;

        return true;
    }

    // Accessible \\

    public String getRigName() {
        return rigName;
    }

    public RigHandle getLeaderRig() {
        return leaderRigHandle;
    }

    public int getSharedBoneCount() {
        return sharedBoneCount;
    }

    public RigBoneStruct[] getBones() {
        return bones;
    }

    public int getBoneCount() {
        return bones.length;
    }

    public RigBoneStruct getBone(int boneIndex) {
        return bones[boneIndex];
    }

    public boolean hasBone(String boneName) {
        return boneName2Index.containsKey(boneName);
    }

    public int getBoneIndex(String boneName) {

        if (!boneName2Index.containsKey(boneName))
            throwException("Bone not found in rig: \"" + boneName + "\"");

        return boneName2Index.getInt(boneName);
    }

    public Matrix4 getBindWorldMatrix(int boneIndex) {
        return bindWorldMatrices[boneIndex];
    }

    public Matrix4 getBindWorldInverseMatrix(int boneIndex) {
        return bindWorldInverseMatrices[boneIndex];
    }

    public int getIkChainCount() {
        return ikChains.length;
    }

    public RigIkChainStruct getIkChain(int chainIndex) {
        return ikChains[chainIndex];
    }

    public int getSpringChainCount() {
        return springChains.length;
    }

    public RigSpringChainStruct getSpringChain(int chainIndex) {
        return springChains[chainIndex];
    }

    public int getSpringChainIndex(int boneIndex) {
        return bone2SpringChain[boneIndex];
    }

    public boolean isSpringBone(int boneIndex) {
        return bone2SpringChain[boneIndex] != EngineSetting.INDEX_NOT_FOUND;
    }

    public int[] getSpringCarriedBones() {
        return springCarriedBones;
    }

    public SkinnedBoneMaskStruct getSpringBoneMask() {
        return springSkinnedBoneMaskStruct;
    }

    public int getColliderCount() {
        return colliders.length;
    }

    public RigColliderStruct getCollider(int colliderIndex) {
        return colliders[colliderIndex];
    }

    public RigIkChainStruct findIkChainByEnd(int boneIndex) {

        for (RigIkChainStruct rigIkChainStruct : ikChains)
            if (rigIkChainStruct.getEndBone() == boneIndex)
                return rigIkChainStruct;

        return null;
    }

    public int getPartCount() {
        return parts.length;
    }

    public RigPartStruct getPart(int partIndex) {
        return parts[partIndex];
    }

    public int getPoseCount() {
        return poseNames.length;
    }

    public String getPoseName(int poseIndex) {
        return poseNames[poseIndex];
    }
}

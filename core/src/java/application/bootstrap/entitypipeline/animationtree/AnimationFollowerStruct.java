package application.bootstrap.entitypipeline.animationtree;

import application.bootstrap.geometrypipeline.rig.RigBoneStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.StructPackage;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

public class AnimationFollowerStruct extends StructPackage {

    /*
     * The pose of a rig that follows another, as a worn piece's or a hair
     * style's own skeleton follows the body wearing it (the leader pose
     * approach): every bone it shares with its leader stands where the
     * leader's posed bone stands, sized as the leader sizes it, and skins the
     * piece by the follower's own bind; every bone of its own hangs from its
     * parent at its bind place, carried by the leader's sizing of a shared
     * parent, and its spring chains are simulated over the pose in the body's
     * frame, as the leader's are, each running only while the piece weighs
     * onto it. It is laid out for its rig's structure as it stood when made,
     * so a rig whose bones change is followed by a new one. Every array is
     * allocated once, so following never allocates.
     */

    // Rig
    private final RigHandle rigHandle;
    private final int structureRevision;

    // Pose
    private final Matrix4[] worldMatrices;
    private final Matrix4[] skinningMatrices;

    // Springs
    private final AnimationSpringStruct animationSpringStruct;

    // Scratch
    private final Vector3 positionScratch;
    private final Vector3 unitScale;
    private final Matrix4 localScratch;
    private final Matrix4 scaleScratch;
    private final Matrix4 matrixScratchA;
    private final Matrix4 matrixScratchB;

    // Constructor \\

    public AnimationFollowerStruct(RigHandle rigHandle) {

        int boneCount = rigHandle.getBoneCount();

        // Rig
        this.rigHandle = rigHandle;
        this.structureRevision = rigHandle.getStructureRevision();

        // Pose
        this.worldMatrices = new Matrix4[boneCount];
        this.skinningMatrices = new Matrix4[boneCount];

        for (int i = 0; i < boneCount; i++) {
            worldMatrices[i] = new Matrix4(rigHandle.getBindWorldMatrix(i));
            skinningMatrices[i] = new Matrix4(1f);
        }

        // Springs
        this.animationSpringStruct = new AnimationSpringStruct(rigHandle);

        // Scratch
        this.positionScratch = new Vector3();
        this.unitScale = new Vector3(1f, 1f, 1f);
        this.localScratch = new Matrix4();
        this.scaleScratch = new Matrix4();
        this.matrixScratchA = new Matrix4();
        this.matrixScratchB = new Matrix4();
    }

    // Springs \\

    public void setFrame(Matrix4 bodyFrame, float travelX, float travelY, float travelZ) {
        animationSpringStruct.setFrame(bodyFrame, travelX, travelY, travelZ);
    }

    public void setWind(float x, float y, float z) {
        animationSpringStruct.setWind(x, y, z);
    }

    public void setActive(int chainIndex, boolean active) {
        animationSpringStruct.setActive(chainIndex, active);
    }

    public void reset() {
        animationSpringStruct.reset();
    }

    // Follow \\

    public void follow(AnimationStateHandle animationStateHandle, float deltaTime) {

        int sharedCount = rigHandle.getSharedBoneCount();

        for (int i = 0; i < sharedCount; i++) {

            worldMatrices[i].set(animationStateHandle.getWorldMatrix(i));
            TransformUtility.setScale(scaleScratch, animationStateHandle.getBoneProportion(i));
            skinningMatrices[i]
                    .set(worldMatrices[i])
                    .multiply(scaleScratch)
                    .multiply(rigHandle.getBindWorldInverseMatrix(i));
        }

        for (int i = sharedCount; i < rigHandle.getBoneCount(); i++)
            composeOwnBone(animationStateHandle, i);

        if (!animationSpringStruct.hasChains())
            return;

        animationSpringStruct.capture(worldMatrices);
        animationSpringStruct.step(deltaTime);
        animationSpringStruct.apply(worldMatrices);

        for (int bone : rigHandle.getSpringCarriedBones())
            skinningMatrices[bone].set(worldMatrices[bone]).multiply(rigHandle.getBindWorldInverseMatrix(bone));
    }

    private void composeOwnBone(AnimationStateHandle animationStateHandle, int boneIndex) {

        RigBoneStruct rigBoneStruct = rigHandle.getBone(boneIndex);
        int parentIndex = rigBoneStruct.getParentIndex();

        positionScratch.set(rigBoneStruct.getPosition());

        if (parentIndex < rigHandle.getSharedBoneCount())
            positionScratch.multiply(animationStateHandle.getBoneProportion(parentIndex));

        TransformUtility.composeLocal(
                positionScratch, rigBoneStruct.getRotation(), unitScale, localScratch, matrixScratchA, matrixScratchB);
        worldMatrices[boneIndex].set(worldMatrices[parentIndex]).multiply(localScratch);
        skinningMatrices[boneIndex]
                .set(worldMatrices[boneIndex])
                .multiply(rigHandle.getBindWorldInverseMatrix(boneIndex));
    }

    // Accessible \\

    public RigHandle getRigHandle() {
        return rigHandle;
    }

    public boolean isCurrent() {
        return structureRevision == rigHandle.getStructureRevision();
    }

    public Matrix4[] getSkinningMatrices() {
        return skinningMatrices;
    }

    public Matrix4 getWorldMatrix(int boneIndex) {
        return worldMatrices[boneIndex];
    }
}

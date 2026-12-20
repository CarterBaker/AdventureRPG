package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.animationtree.AnimationStateHandle;
import application.bootstrap.entitypipeline.entity.EntityData;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.geometrypipeline.rig.RigBoneStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

class FirstPersonBranch extends BranchPackage {

    /*
     * Seats a player's camera at its eyes and poses its body around the view.
     * As the camera closes in on the eye, the chest — the bone the head hangs
     * from — bends forward with the look downward and twists after the look
     * sideways, over the tree's own look layers, so looking down shows the
     * player's own chest, legs and feet, and looking around turns the
     * shoulders before the feet. The camera then sits where the eyes are on
     * the posed head: forward of the head's middle at eye level, carried by
     * the head bone through every bend, twist and stride, so the hidden head's
     * neck always stays behind the view. With head bob off the gait's lift
     * and drop of the hips is taken back out, and the camera stays level while
     * the body still sways beneath it. Farther out the camera's origin eases
     * back to the eye gameplay aims from.
     */

    // Scratch
    private Vector3 headEye;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.headEye = new Vector3();
    }

    // Blend \\

    float resolveEyeBlend(float zoomDistance) {
        return 1f - Math.min(1f, Math.max(0f, zoomDistance / EntitySetting.CAMERA_EYE_BLEND_DISTANCE));
    }

    // Pose \\

    void pose(EntityInstance entityInstance, float eyeBlend) {

        int chestBone = resolveChestBone(entityInstance);

        if (chestBone == EngineSetting.INDEX_NOT_FOUND)
            return;

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        float lookDown = Math.max(0f, -entityStateHandle.getLookPitch());

        entityInstance.getAnimationStateHandle().setBonePosture(
                chestBone,
                lookDown * EntitySetting.CAMERA_FIRST_PERSON_BEND_SHARE * eyeBlend,
                entityStateHandle.getLookYaw() * EntitySetting.CAMERA_FIRST_PERSON_TWIST_SHARE * eyeBlend,
                0f);
    }

    // Camera \\

    Vector3 resolveCameraOrigin(EntityInstance entityInstance, float eyeBlend, Vector3 aimEye, Vector3 out) {

        out.set(aimEye);

        if (eyeBlend <= 0f || resolveHeadBone(entityInstance) == EngineSetting.INDEX_NOT_FOUND)
            return out;

        resolveHeadEye(entityInstance, headEye);

        return out.add(
                (headEye.x - aimEye.x) * eyeBlend,
                (headEye.y - aimEye.y) * eyeBlend,
                (headEye.z - aimEye.z) * eyeBlend);
    }

    private void resolveHeadEye(EntityInstance entityInstance, Vector3 out) {

        EntityData entityData = entityInstance.getEntityData();
        AnimationStateHandle animationStateHandle = entityInstance.getAnimationStateHandle();
        Matrix4 head = animationStateHandle.getSkinningMatrix(resolveHeadBone(entityInstance));

        float y = entityInstance.getRaceData().getModelHeight() * entityData.getEyeLevel();
        float z = EntitySetting.CAMERA_EYE_FORWARD;

        float modelX = head.getM01() * y + head.getM02() * z + head.getM03();
        float modelY = head.getM11() * y + head.getM12() * z + head.getM13();
        float modelZ = head.getM21() * y + head.getM22() * z + head.getM23();

        if (!settings.headBob) {

            int rootBone = resolveRootBone(animationStateHandle.getRigHandle(), resolveHeadBone(entityInstance));
            Matrix4 root = animationStateHandle.getWorldMatrix(rootBone);
            Vector3 rest = animationStateHandle.getRigHandle().getBone(rootBone).getPosition();

            modelX -= root.getM03() - rest.x;
            modelY -= root.getM13() - rest.y;
            modelZ -= root.getM23() - rest.z;
        }

        entityInstance.getModelPoint(modelX, modelY, modelZ, out);
    }

    // Bones \\

    private int resolveHeadBone(EntityInstance entityInstance) {

        if (!entityInstance.hasAppearance())
            return EngineSetting.INDEX_NOT_FOUND;

        return entityInstance.getRaceData().getAppearanceData().getHeadBoneIndex();
    }

    private int resolveChestBone(EntityInstance entityInstance) {

        int headBone = resolveHeadBone(entityInstance);

        if (headBone == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        RigBoneStruct rigBoneStruct = entityInstance.getAnimationStateHandle().getRigHandle().getBone(headBone);

        return rigBoneStruct.isRoot() ? EngineSetting.INDEX_NOT_FOUND : rigBoneStruct.getParentIndex();
    }

    private static int resolveRootBone(RigHandle rigHandle, int boneIndex) {

        int bone = boneIndex;

        while (!rigHandle.getBone(bone).isRoot())
            bone = rigHandle.getBone(bone).getParentIndex();

        return bone;
    }
}

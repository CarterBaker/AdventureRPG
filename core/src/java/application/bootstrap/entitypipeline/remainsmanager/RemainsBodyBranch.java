package application.bootstrap.entitypipeline.remainsmanager;

import application.bootstrap.entitypipeline.animationtree.AnimationStateHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.race.BodyPartStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBoneMaskStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedMaskMode;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.physicspipeline.ragdoll.RagdollStruct;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

class RemainsBodyBranch extends BranchPackage {

    /*
     * Makes bodies of the dead and keeps them lying where their ragdolls lie. lay() takes over the very figure that
     * died, each part of it starting just as it stood, moving as it moved; divide() makes a second body of the parts
     * named and leaves the first without them; restore() makes one a save kept. pose() sets a figure to its ragdoll,
     * its place in the world following the part everything else hangs on, chunk by chunk as it is dragged. A part keeps
     * the shape it has at rest and only the joints between parts bend, so all a body needs kept is how each part lies.
     */

    // Internal
    private EntityManager entityManager;
    private ItemManager itemManager;

    // Scratch
    private Matrix4 modelScratch;
    private Matrix4 matrixScratchA;
    private Matrix4 matrixScratchB;
    private Matrix4 deathScratch;
    private Vector3 positionScratch;
    private Vector3 rotationScratch;
    private Vector3 scaleScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.modelScratch = new Matrix4();
        this.matrixScratchA = new Matrix4();
        this.matrixScratchB = new Matrix4();
        this.deathScratch = new Matrix4();
        this.positionScratch = new Vector3();
        this.rotationScratch = new Vector3();
        this.scaleScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.entityManager = get(EntityManager.class);
        this.itemManager = get(ItemManager.class);
    }

    // Lay \\

    RemainsInstance lay(EntityInstance entityInstance) {

        BodyPartStruct[] bodyParts = entityInstance.getRaceData().getBodyParts();
        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        Matrix4[] deathMatrices = new Matrix4[bodyParts.length];

        for (int i = 0; i < bodyParts.length; i++)
            deathMatrices[i] = new Matrix4(
                    entityInstance.getAnimationStateHandle().getWorldMatrix(bodyParts[i].getBoneIndex()));

        RemainsInstance remainsInstance = build(entityInstance);
        RagdollStruct ragdollStruct = remainsInstance.getRagdoll();

        composeModel(entityInstance);

        for (int i = 0; i < bodyParts.length; i++) {
            matrixScratchA.set(remainsInstance.getRestMatrices()[bodyParts[i].getBoneIndex()]).inverse();
            deathScratch.set(modelScratch).multiply(deathMatrices[i]).multiply(matrixScratchA);
            ragdollStruct.placePart(i, deathScratch);
            ragdollStruct.push(
                    i,
                    entityStateHandle.getHorizontalVelocity().x,
                    entityStateHandle.getVerticalSpeed(),
                    entityStateHandle.getHorizontalVelocity().y);
        }

        shape(remainsInstance);
        pose(remainsInstance);

        return remainsInstance;
    }

    private RemainsInstance build(EntityInstance entityInstance) {

        AnimationStateHandle animationStateHandle = entityInstance.getAnimationStateHandle();
        BodyPartStruct[] bodyParts = entityInstance.getRaceData().getBodyParts();

        relax(entityInstance);

        Matrix4[] restMatrices = new Matrix4[animationStateHandle.getRigHandle().getBoneCount()];
        Matrix4[] jointRests = new Matrix4[bodyParts.length];

        for (int i = 0; i < restMatrices.length; i++)
            restMatrices[i] = new Matrix4(animationStateHandle.getWorldMatrix(i));

        for (int i = 0; i < jointRests.length; i++)
            jointRests[i] = restMatrices[bodyParts[i].getBoneIndex()];

        RemainsInstance remainsInstance = create(RemainsInstance.class);

        remainsInstance.constructor(
                entityInstance,
                new RagdollStruct(bodyParts, jointRests, resolveScale(entityInstance), entityInstance.getWeight()),
                restMatrices,
                itemManager.createItem(bodyParts[0].getContainerItemName()));

        return remainsInstance;
    }

    private static void relax(EntityInstance entityInstance) {

        if (entityInstance.hasAppearance()) {
            entityInstance.getAppearanceHandle().setFaceAnimated(false);
            entityInstance.getAppearanceHandle().setBlink(1f);
        }

        AnimationStateHandle animationStateHandle = entityInstance.getAnimationStateHandle();

        for (int i = 0; i < animationStateHandle.getRigHandle().getBoneCount(); i++)
            animationStateHandle.setBonePosture(i, 0f, 0f, 0f);

        animationStateHandle.poseRest();
    }

    private void composeModel(EntityInstance entityInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();
        float scale = resolveScale(entityInstance);

        positionScratch.set(position.x + size.x * EngineSetting.HALF, position.y, position.z + size.z
                * EngineSetting.HALF);
        rotationScratch.set(0f, entityInstance.getEntityStateHandle().getBodyYaw(), 0f);
        scaleScratch.set(scale, scale, scale);
        TransformUtility.composeLocal(
                positionScratch, rotationScratch, scaleScratch, modelScratch, matrixScratchA, matrixScratchB);
    }

    private static float resolveScale(EntityInstance entityInstance) {
        return entityInstance.getSize().y / entityInstance.getRaceData().getModelHeight();
    }

    // Restore \\

    RemainsInstance restore(EntityInstance entityInstance, boolean[] present, float[] positions, float[] turns) {

        RemainsInstance remainsInstance = build(entityInstance);
        RagdollStruct ragdollStruct = remainsInstance.getRagdoll();

        System.arraycopy(positions, 0, ragdollStruct.getPositions(), 0, positions.length);
        System.arraycopy(turns, 0, ragdollStruct.getTurns(), 0, turns.length);
        ragdollStruct.keepOnly(present);
        remainsInstance.setVessel(itemManager.createItem(remainsInstance.getRootPart().getContainerItemName()));
        ragdollStruct.settle();
        shape(remainsInstance);
        pose(remainsInstance);

        return remainsInstance;
    }

    // Divide \\

    RemainsInstance divide(RemainsInstance remainsInstance, int part) {

        BodyPartStruct[] bodyParts = remainsInstance.getBodyParts();
        boolean[] taken = new boolean[bodyParts.length];
        boolean[] left = new boolean[bodyParts.length];

        for (int i = 0; i < bodyParts.length; i++) {
            taken[i] = i == part || !bodyParts[i].isRoot() && taken[bodyParts[i].getParentIndex()];
            left[i] = !taken[i];
            taken[i] &= remainsInstance.hasPart(i);
        }

        EntityInstance entityInstance = entityManager.createLikeness(remainsInstance.getFigure());
        RemainsInstance pieceRemainsInstance = build(entityInstance);

        pieceRemainsInstance.setVessel(itemManager.createItem(bodyParts[part].getContainerItemName()));
        pieceRemainsInstance.copyRecord(remainsInstance);
        pieceRemainsInstance.getRagdoll().copyMotion(remainsInstance.getRagdoll());
        pieceRemainsInstance.getRagdoll().keepOnly(taken);
        remainsInstance.getRagdoll().keepOnly(left);
        shape(remainsInstance);
        shape(pieceRemainsInstance);
        pose(remainsInstance);
        pose(pieceRemainsInstance);

        return pieceRemainsInstance;
    }

    private void shape(RemainsInstance remainsInstance) {

        RigHandle rigHandle = remainsInstance.getFigure().getAnimationStateHandle().getRigHandle();
        SkinnedBoneMaskStruct skinnedBoneMaskStruct = remainsInstance.getBoneMask();
        int[] bone2Part = remainsInstance.getBoneParts();
        boolean whole = true;

        for (int i = 0; i < remainsInstance.getBodyParts().length; i++)
            whole &= remainsInstance.hasPart(i);

        skinnedBoneMaskStruct.clear();
        skinnedBoneMaskStruct.setMode(whole ? SkinnedMaskMode.NONE : SkinnedMaskMode.SEVERED);

        for (int bone = 0; bone < bone2Part.length; bone++) {

            int part = findPart(remainsInstance.getBodyParts(), rigHandle, bone);

            if (remainsInstance.hasPart(part))
                skinnedBoneMaskStruct.addBone(bone);

            bone2Part[bone] = resolveCarrier(remainsInstance, part);
        }

        remainsInstance.setWhole(whole);
    }

    private static int findPart(BodyPartStruct[] bodyParts, RigHandle rigHandle, int boneIndex) {

        int bone = boneIndex;

        while (true) {

            for (int i = 0; i < bodyParts.length; i++)
                if (bodyParts[i].getBoneIndex() == bone)
                    return i;

            if (rigHandle.getBone(bone).isRoot())
                return 0;

            bone = rigHandle.getBone(bone).getParentIndex();
        }
    }

    private static int resolveCarrier(RemainsInstance remainsInstance, int part) {

        int carrier = part;

        while (carrier != EngineSetting.INDEX_NOT_FOUND) {

            if (remainsInstance.hasPart(carrier))
                return carrier;

            carrier = remainsInstance.getBodyParts()[carrier].getParentIndex();
        }

        return remainsInstance.getRagdoll().getRootPart();
    }

    // Pose \\

    void pose(RemainsInstance remainsInstance) {

        EntityInstance entityInstance = remainsInstance.getFigure();
        RagdollStruct ragdollStruct = remainsInstance.getRagdoll();
        Vector3 size = entityInstance.getSize();

        follow(remainsInstance);

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        float anchorX = position.x + size.x * EngineSetting.HALF;
        float anchorZ = position.z + size.z * EngineSetting.HALF;

        for (int i = 0; i < remainsInstance.getPartMatrices().length; i++)
            if (remainsInstance.hasPart(i))
                ragdollStruct.writePartMatrix(i, anchorX, position.y, anchorZ, remainsInstance.getPartMatrices()[i]);

        entityInstance.getAnimationStateHandle().poseParts(
                remainsInstance.getRestMatrices(), remainsInstance.getPartMatrices(), remainsInstance.getBoneParts());

        if (entityInstance.hasAppearance())
            entityInstance.getAppearanceHandle().followPose(0f);
    }

    private void follow(RemainsInstance remainsInstance) {

        EntityInstance entityInstance = remainsInstance.getFigure();
        RagdollStruct ragdollStruct = remainsInstance.getRagdoll();
        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector3 size = entityInstance.getSize();
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();

        ragdollStruct.getPosition(ragdollStruct.getRootPart(), positionScratch);

        float moveX = Math.floorDiv((int) Math.floor(positionScratch.x), EngineSetting.CHUNK_SIZE)
                * (float) EngineSetting.CHUNK_SIZE;
        float moveZ = Math.floorDiv((int) Math.floor(positionScratch.z), EngineSetting.CHUNK_SIZE)
                * (float) EngineSetting.CHUNK_SIZE;

        if (moveX != 0f || moveZ != 0f) {
            worldPositionStruct.setPosition(positionScratch);
            WorldPositionUtility.settleChunk(entityInstance.getWorldHandle(), worldPositionStruct);
            ragdollStruct.shift(-moveX, -moveZ);
            positionScratch.x -= moveX;
            positionScratch.z -= moveZ;
            chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        }

        positionScratch.x -= size.x * EngineSetting.HALF;
        positionScratch.z -= size.z * EngineSetting.HALF;
        entityInstance.setLocation(positionScratch, chunkCoordinate);
        entityInstance.getEntityStateHandle().setBodyYaw(0f, 0f);
        entityInstance.getEntityStateHandle().setGroundOffset(0f);
    }
}

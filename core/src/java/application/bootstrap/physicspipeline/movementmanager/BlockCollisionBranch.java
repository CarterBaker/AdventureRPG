package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.physicsnoisemanager.PhysicsNoiseManager;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class BlockCollisionBranch extends BranchPackage {

    /*
     * Sweeps an entity's box through the sub-block grid one axis at a time and
     * clamps each axis at the first solid face, keeping a thin skin. The rough
     * boxes of solid world items near the move are gathered once and clamp
     * the same sweep, so a pile stops an entity and items stack into walls and
     * floors, and so do the boxes of any tree wood near the move, so a trunk
     * stops an entity and a limb holds it up, while leaves let it through.
     * Sub-blocks and item boxes already overlapped never block. A grounded
     * entity cut short tries a stair step and eases the lift into the
     * cosmetic ground offset, so sub-block terrain and low items walk like
     * stairs. resolveLedge() lifts the same way to find a ledge a climb can
     * reach, for LedgeBranch. A natural wall stops the box where its edge warp draws it: a
     * face bent toward the entity stops it early, so it never sinks into a
     * bulge it can see, while a face bent away still stops it at the block,
     * so it never enters solid ground.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private PhysicsNoiseManager physicsNoiseManager;
    private TreeManager treeManager;

    // Settings
    private float skin;
    private float stepHeight;
    private float subBlockSize;
    private int axisX;
    private int axisY;
    private int axisZ;

    // Box
    private float[] boxMin;
    private float[] boxMax;

    // Scratch
    private int[] subScratch;

    // Layer
    private boolean layerNatural;
    private Vector3 detailScratch;
    private Vector3 warpScratch;

    // Ledge
    private Vector3 ledgeReach;

    // Item Boxes
    private FloatArrayList itemBoxes;
    private int boxStride;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.skin = PhysicsSetting.COLLISION_SKIN_BLOCKS;
        this.stepHeight = PhysicsSetting.STEP_UP_HEIGHT_BLOCKS;
        this.subBlockSize = GeometrySetting.SUB_BLOCK_SIZE;
        this.axisX = EngineSetting.AXIS_X;
        this.axisY = EngineSetting.AXIS_Y;
        this.axisZ = EngineSetting.AXIS_Z;

        // Box
        this.boxMin = new float[EngineSetting.AXIS_COUNT];
        this.boxMax = new float[EngineSetting.AXIS_COUNT];

        // Scratch
        this.subScratch = new int[EngineSetting.AXIS_COUNT];

        // Layer
        this.detailScratch = new Vector3();
        this.warpScratch = new Vector3();

        // Ledge
        this.ledgeReach = new Vector3();

        // Item Boxes
        this.itemBoxes = new FloatArrayList();
        this.boxStride = EngineSetting.AXIS_COUNT * EngineSetting.RANGE_ENDS;
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.physicsNoiseManager = get(PhysicsNoiseManager.class);
        this.treeManager = get(TreeManager.class);
    }

    // Collision \\

    void calculate(Vector3 position, Vector3 movement, EntityInstance entityInstance) {

        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        Vector3 size = entityInstance.getSize();

        setBox(position, size);
        gatherItemBoxes(entityInstance, chunkCoordinate, movement);

        float moveY = sweep(chunkCoordinate, axisY, movement.y);

        translate(axisY, moveY);

        float moveX = sweep(chunkCoordinate, axisX, movement.x);

        translate(axisX, moveX);

        float moveZ = sweep(chunkCoordinate, axisZ, movement.z);

        translate(axisZ, moveZ);

        boolean horizontallyBlocked = moveX != movement.x || moveZ != movement.z;

        if (horizontallyBlocked && entityInstance.getEntityStateHandle().isGrounded()) {
            stepUp(chunkCoordinate, movement, moveX, moveY, moveZ, entityInstance);
            return;
        }

        movement.set(moveX, moveY, moveZ);
    }

    // Step \\

    private void stepUp(
            long chunkCoordinate,
            Vector3 movement,
            float moveX, float moveY, float moveZ,
            EntityInstance entityInstance) {

        float intendedX = movement.x;
        float intendedZ = movement.z;

        translate(axisX, -moveX);
        translate(axisZ, -moveZ);

        float rise = sweep(chunkCoordinate, axisY, stepHeight);

        translate(axisY, rise);

        float stepX = sweep(chunkCoordinate, axisX, intendedX);

        translate(axisX, stepX);

        float stepZ = sweep(chunkCoordinate, axisZ, intendedZ);

        translate(axisZ, stepZ);

        float settle = sweep(chunkCoordinate, axisY, -rise);
        float lift = rise + settle;

        boolean climbed = lift > skin
                && horizontalDistance(stepX, stepZ) > horizontalDistance(moveX, moveZ) + skin;

        if (!climbed) {
            movement.set(moveX, moveY, moveZ);
            return;
        }

        movement.set(stepX, moveY + lift, stepZ);

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        entityStateHandle.setGroundOffset(entityStateHandle.getGroundOffset() - lift);
    }

    // Ledge \\

    float resolveLedge(
            Vector3 position,
            EntityInstance entityInstance,
            float forwardX, float forwardZ,
            float maxRise) {

        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();

        setBox(position, entityInstance.getSize());
        gatherItemBoxes(entityInstance, chunkCoordinate, ledgeReach.set(forwardX, maxRise, forwardZ));

        float rise = sweep(chunkCoordinate, axisY, maxRise);

        translate(axisY, rise);

        float stepX = sweep(chunkCoordinate, axisX, forwardX);

        translate(axisX, stepX);

        float stepZ = sweep(chunkCoordinate, axisZ, forwardZ);

        translate(axisZ, stepZ);

        if (horizontalDistance(stepX, stepZ) < horizontalDistance(forwardX, forwardZ) - skin)
            return 0f;

        return Math.max(rise + sweep(chunkCoordinate, axisY, -rise), 0f);
    }

    private float horizontalDistance(float x, float z) {
        return (float) Math.sqrt(x * x + z * z);
    }

    // Item Boxes \\

    private void gatherItemBoxes(EntityInstance entityInstance, long chunkCoordinate, Vector3 movement) {

        float minX = boxMin[axisX] + Math.min(movement.x, 0f) - skin;
        float minY = boxMin[axisY] + Math.min(movement.y, 0f) - skin;
        float minZ = boxMin[axisZ] + Math.min(movement.z, 0f) - skin;
        float maxX = boxMax[axisX] + Math.max(movement.x, 0f) + skin;
        float maxY = boxMax[axisY] + Math.max(movement.y, 0f) + stepHeight + skin;
        float maxZ = boxMax[axisZ] + Math.max(movement.z, 0f) + skin;

        worldItemSpaceSystem.collectSolidBoxes(
                entityInstance.getWorldHandle(), chunkCoordinate, minX, minY, minZ, maxX, maxY, maxZ, itemBoxes);
        treeManager.collectWoodBoxes(
                entityInstance.getWorldHandle(), chunkCoordinate, minX, minY, minZ, maxX, maxY, maxZ, itemBoxes);
    }

    private float sweepItems(int axis, float distance) {

        if (distance == 0f || itemBoxes.isEmpty())
            return distance;

        int tangentA = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int tangentB = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;
        float[] boxes = itemBoxes.elements();

        for (int box = 0; box < itemBoxes.size(); box += boxStride) {

            int min = box;
            int max = box + EngineSetting.AXIS_COUNT;

            if (boxes[max + tangentA] <= boxMin[tangentA] + skin || boxes[min + tangentA] >= boxMax[tangentA] - skin)
                continue;

            if (boxes[max + tangentB] <= boxMin[tangentB] + skin || boxes[min + tangentB] >= boxMax[tangentB] - skin)
                continue;

            if (distance > 0f) {

                float face = boxes[min + axis];
                float lead = boxMax[axis];

                if (face >= lead - skin)
                    distance = Math.min(distance, Math.max(face - lead - skin, 0f));

                continue;
            }

            float face = boxes[max + axis];
            float lead = boxMin[axis];

            if (face <= lead + skin)
                distance = Math.max(distance, -Math.max(lead - face - skin, 0f));
        }

        return distance;
    }

    // Sweep \\

    private float sweep(long chunkCoordinate, int axis, float distance) {
        return sweepItems(axis, sweepBlocks(chunkCoordinate, axis, distance));
    }

    private float sweepBlocks(long chunkCoordinate, int axis, float distance) {

        if (distance == 0f)
            return 0f;

        int tangentA = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int tangentB = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;

        int firstA = SubBlockSampleUtility.toSub(boxMin[tangentA] + skin);
        int lastA = SubBlockSampleUtility.toSub(boxMax[tangentA] - skin);
        int firstB = SubBlockSampleUtility.toSub(boxMin[tangentB] + skin);
        int lastB = SubBlockSampleUtility.toSub(boxMax[tangentB] - skin);

        if (distance > 0f) {

            float lead = boxMax[axis];
            int lastLayer = SubBlockSampleUtility.toSub(lead + distance);

            for (int layer = SubBlockSampleUtility.toSub(lead - skin); layer <= lastLayer; layer++) {

                float face = layer * subBlockSize;

                if (face < lead - skin)
                    continue;

                if (isLayerSolid(chunkCoordinate, axis, layer, tangentA, firstA, lastA, tangentB, firstB, lastB))
                    return Math.min(distance, Math.max(
                            face + Math.min(resolveFaceWarp(chunkCoordinate, axis, face), 0f) - lead - skin, 0f));
            }

            return distance;
        }

        float lead = boxMin[axis];
        int lastLayer = SubBlockSampleUtility.toSub(lead + distance);

        for (int layer = SubBlockSampleUtility.toSub(lead + skin); layer >= lastLayer; layer--) {

            float face = (layer + 1) * subBlockSize;

            if (face > lead + skin)
                continue;

            if (isLayerSolid(chunkCoordinate, axis, layer, tangentA, firstA, lastA, tangentB, firstB, lastB))
                return Math.max(distance, -Math.max(
                        lead - face - Math.max(resolveFaceWarp(chunkCoordinate, axis, face), 0f) - skin, 0f));
        }

        return distance;
    }

    private boolean isLayerSolid(
            long chunkCoordinate,
            int axis, int layer,
            int tangentA, int firstA, int lastA,
            int tangentB, int firstB, int lastB) {

        subScratch[axis] = layer;

        for (int a = firstA; a <= lastA; a++) {
            for (int b = firstB; b <= lastB; b++) {

                subScratch[tangentA] = a;
                subScratch[tangentB] = b;

                if (SubBlockSampleUtility.isSolid(
                        worldStreamManager,
                        blockManager,
                        chunkCoordinate,
                        subScratch[axisX], subScratch[axisY], subScratch[axisZ])) {
                    layerNatural = isNatural(chunkCoordinate);
                    return true;
                }
            }
        }

        return false;
    }

    private boolean isNatural(long chunkCoordinate) {

        BlockHandle blockHandle = SubBlockSampleUtility.getSubBlockAt(
                worldStreamManager,
                blockManager,
                chunkCoordinate,
                subScratch[axisX], subScratch[axisY], subScratch[axisZ]);

        return blockHandle != null && blockHandle.isNatural();
    }

    // Edge Warp \\

    private float resolveFaceWarp(long chunkCoordinate, int axis, float face) {

        if (axis == axisY || !layerNatural)
            return 0f;

        float contactX = axis == axisX ? face : (boxMin[axisX] + boxMax[axisX]) * EngineSetting.HALF;
        float contactZ = axis == axisZ ? face : (boxMin[axisZ] + boxMax[axisZ]) * EngineSetting.HALF;
        float contactY = (boxMin[axisY] + boxMax[axisY]) * EngineSetting.HALF;

        physicsNoiseManager.sampleFields(chunkCoordinate, contactX, contactY, contactZ, detailScratch, warpScratch);

        return axis == axisX ? warpScratch.x : warpScratch.z;
    }

    // Box \\

    private void setBox(Vector3 position, Vector3 size) {

        boxMin[axisX] = position.x;
        boxMin[axisY] = position.y;
        boxMin[axisZ] = position.z;

        boxMax[axisX] = position.x + size.x;
        boxMax[axisY] = position.y + size.y;
        boxMax[axisZ] = position.z + size.z;
    }

    private void translate(int axis, float distance) {

        boxMin[axis] += distance;
        boxMax[axis] += distance;
    }
}

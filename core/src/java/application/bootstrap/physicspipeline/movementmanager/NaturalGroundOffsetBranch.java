package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.physicspipeline.physicsnoisemanager.PhysicsNoiseManager;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

public class NaturalGroundOffsetBranch extends BranchPackage {

    /*
     * Tracks a smoothed vertical offset for where a natural block's top is
     * drawn under an entity's feet: the near-ring detail riding the face
     * normal plus the edge warp's rise, read from the same lattice the
     * tessellation stages displace natural terrain with. It is never written
     * into WorldPositionStruct, so collision and gravity stay on the flat
     * position; the body and the eye are both drawn on it, so the entity
     * stands, and looks out from, the ground it is seen on. Stair-step lifts
     * ease out through the same smoothing, and so does the rise onto the snow
     * trodden under its feet.
     */

    // Internal
    private BlockManager blockManager;
    private WorldStreamManager worldStreamManager;
    private PhysicsNoiseManager physicsNoiseManager;

    // Scratch
    private Vector3 detailScratch;
    private Vector3 warpScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.detailScratch = new Vector3();
        this.warpScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.blockManager = get(BlockManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.physicsNoiseManager = get(PhysicsNoiseManager.class);
    }

    // Update \\

    void update(EntityInstance entityInstance, float snowRise) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        float target = entityStateHandle.isGrounded()
                ? Math.max(snowRise, resolveTargetOffset(entityInstance))
                : 0f;

        float current = entityStateHandle.getGroundOffset();
        float smoothing = Math.min(1f, internal.getDeltaTime() * EngineSetting.NATURAL_GROUND_OFFSET_SMOOTHING);

        entityStateHandle.setGroundOffset(current + (target - current) * smoothing);
    }

    private float resolveTargetOffset(EntityInstance entityInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();

        Vector3 size = entityInstance.getSize();
        float centerX = position.x + size.x * EngineSetting.HALF;
        float centerZ = position.z + size.z * EngineSetting.HALF;

        BlockHandle blockHandle = SubBlockSampleUtility.getSubBlockAt(
                worldStreamManager,
                blockManager,
                chunkCoordinate,
                SubBlockSampleUtility.toSub(centerX),
                SubBlockSampleUtility.toSub(position.y - GeometrySetting.SUB_BLOCK_SIZE * EngineSetting.HALF),
                SubBlockSampleUtility.toSub(centerZ));

        if (blockHandle == null || !blockHandle.isNatural() || blockHandle.getGeometry() != DynamicGeometryType.FULL)
            return 0f;

        physicsNoiseManager.sampleFields(chunkCoordinate, centerX, position.y, centerZ, detailScratch, warpScratch);

        return detailScratch.y * EngineSetting.NATURAL_DETAIL_NORMAL_AMPLITUDE_BLOCKS + warpScratch.y;
    }
}
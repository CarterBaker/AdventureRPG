package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snow.SnowPressStruct;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.worldpipeline.particlemanager.PuffManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

class SnowTreadBranch extends BranchPackage {

    /*
     * What an entity does to the snow it moves through, and what the snow does
     * to it. Every stride presses the foot that lands, left and right in turn,
     * into a print; snow deeper than a leg clears without dragging is ploughed
     * into a trench instead, the whole way the body goes; and coming down from
     * a jump presses both feet. Wading through it slows the entity by how far
     * up its body the snow reaches, and what a foot leaves standing under it is
     * what the body is seen to stand on. Prints, trench and drag all scale with
     * the body's own size, so a hare barely marks what a giant strides through.
     */

    // Internal
    private SnowManager snowManager;
    private PuffManager puffManager;

    // Underfoot
    private float depth;
    private float standing;
    private float trodden;
    private SnowHandle snowHandle;

    // Scratch
    private SnowPressStruct snowPressStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.snowPressStruct = new SnowPressStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.snowManager = get(SnowManager.class);
        this.puffManager = get(PuffManager.class);
    }

    // Sense \\

    float sense(EntityInstance entityInstance) {

        WorldHandle worldHandle = entityInstance.getWorldHandle();
        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        float x = resolveCenterX(entityInstance);
        float y = entityInstance.getWorldPositionStruct().getPosition().y;
        float z = resolveCenterZ(entityInstance);

        this.depth = entityInstance.getEntityStateHandle().isGrounded()
                ? snowManager.getDepthAt(worldHandle, chunkCoordinate, x, y, z) : 0f;
        this.standing = 0f;
        this.trodden = 0f;

        if (depth <= 0f)
            return 1f;

        this.snowHandle = snowManager.getSnowHandle(worldHandle);

        this.standing = Math.min(depth, snowManager.getStandingAt(worldHandle, chunkCoordinate, x, y, z));
        this.trodden = Math.min(standing, Math.max(
                EngineSetting.SUB_VOXEL_SIZE, depth * snowHandle.getTroddenShare()));

        float wading = Math.min(1f, (standing - trodden)
                / (entityInstance.getSize().y * PhysicsSetting.SNOW_WADE_HEIGHT_SHARE));

        return 1f - wading * (1f - PhysicsSetting.SNOW_WADE_SPEED_MULTIPLIER);
    }

    // Tread \\

    void update(EntityInstance entityInstance, boolean stepped, boolean landed) {

        if (depth <= 0f)
            return;

        if (depth - trodden > entityInstance.getSize().y * PhysicsSetting.SNOW_TRENCH_HEIGHT_SHARE) {
            if (standing > trodden)
                plough(entityInstance);
        } else if (landed) {
            tread(entityInstance, 1f);
            tread(entityInstance, -1f);
        } else if (stepped)
            tread(entityInstance, entityInstance.getEntityStateHandle().isRightStep() ? 1f : -1f);
    }

    private void plough(EntityInstance entityInstance) {

        float halfWidth = entityInstance.getSize().x * PhysicsSetting.SNOW_TRENCH_WIDTH_SHARE;

        press(entityInstance, 0f, halfWidth, halfWidth);
    }

    private void tread(EntityInstance entityInstance, float side) {

        Vector3 size = entityInstance.getSize();
        float halfLength = size.y * PhysicsSetting.SNOW_FOOT_LENGTH_SHARE;

        press(
                entityInstance, side * size.x * PhysicsSetting.SNOW_FOOT_SPREAD_SHARE,
                halfLength, halfLength * PhysicsSetting.SNOW_FOOT_WIDTH_SHARE);
    }

    private void press(EntityInstance entityInstance, float aside, float halfLength, float halfWidth) {

        double yaw = Math.toRadians(entityInstance.getEntityStateHandle().getBodyYaw());
        float forwardX = (float) Math.sin(yaw);
        float forwardZ = (float) Math.cos(yaw);

        snowPressStruct.set(
                resolveCenterX(entityInstance) + forwardZ * aside,
                entityInstance.getWorldPositionStruct().getPosition().y,
                resolveCenterZ(entityInstance) - forwardX * aside,
                forwardX, forwardZ);
        snowPressStruct.shape(halfLength, halfWidth, false, trodden);
        snowManager.press(
                entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct().getChunkCoordinate(), snowPressStruct);
        puffManager.puff(
                entityInstance.getWorldHandle(),
                snowHandle.getPuffStyle(),
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                snowPressStruct.getPlace().x,
                snowPressStruct.getPlace().y + standing,
                snowPressStruct.getPlace().z,
                PhysicsSetting.SNOW_STEP_FLAKES,
                PhysicsSetting.SNOW_STEP_FLAKE_SPEED
                        + entityInstance.getEntityStateHandle().getHorizontalSpeed()
                        * PhysicsSetting.SNOW_STEP_FLAKE_SPEED_SHARE);
    }

    // Utility \\

    private float resolveCenterX(EntityInstance entityInstance) {
        return entityInstance.getWorldPositionStruct().getPosition().x
                + entityInstance.getSize().x * EngineSetting.HALF;
    }

    private float resolveCenterZ(EntityInstance entityInstance) {
        return entityInstance.getWorldPositionStruct().getPosition().z
                + entityInstance.getSize().z * EngineSetting.HALF;
    }

    // Accessible \\

    SoundSurfaceStruct getSoundSurface() {
        return standing > EngineSetting.SUB_VOXEL_SIZE ? snowHandle.getSoundSurface() : null;
    }

    float getRise() {
        return trodden > EngineSetting.SUB_VOXEL_SIZE ? trodden : 0f;
    }
}

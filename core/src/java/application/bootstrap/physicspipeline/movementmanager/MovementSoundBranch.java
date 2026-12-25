package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.covering.CoveringHandle;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

class MovementSoundBranch extends BranchPackage {

    /*
     * Sounds an entity's movement once it has moved, from what it did against
     * what was last heard of it: a step each time it walks a stride — longer
     * the faster it goes, louder too — on the covering under its feet, or the
     * block when bare, the deck of a ship, the shallows it wades or the water
     * it swims; a jump as it leaves the ground, a landing by how fast it fell,
     * and a splash by how fast it met the water. Every entity moves through
     * here, players and NPCs alike, so all of them are heard the same way. A
     * stride told of here is the one SnowTreadBranch presses into the snow.
     */

    // Internal
    private SoundCueManager soundCueManager;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private CoveringManager coveringManager;
    private SnowTreadBranch snowTreadBranch;

    // Cues
    private int jumpCueID;
    private int landCueID;
    private int landHardCueID;
    private int wadeCueID;
    private int swimCueID;
    private int splashCueID;
    private int splashBigCueID;
    private int climbCueID;
    private SoundSurfaceStruct deckSoundSurfaceStruct;

    // Internal \\

    @Override
    protected void get() {

        this.soundCueManager = get(SoundCueManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.snowTreadBranch = get(SnowTreadBranch.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.jumpCueID = soundCueManager.getCueIDFromCueName(PhysicsSetting.SOUND_CUE_JUMP);
        this.landCueID = soundCueManager.getCueIDFromCueName(PhysicsSetting.SOUND_CUE_LAND);
        this.landHardCueID = soundCueManager.getCueIDFromCueName(PhysicsSetting.SOUND_CUE_LAND_HARD);
        this.wadeCueID = soundCueManager.getCueIDFromCueName(PhysicsSetting.SOUND_CUE_WADE);
        this.swimCueID = soundCueManager.getCueIDFromCueName(PhysicsSetting.SOUND_CUE_SWIM);
        this.splashCueID = soundCueManager.getCueIDFromCueName(PhysicsSetting.SOUND_CUE_SPLASH);
        this.splashBigCueID = soundCueManager.getCueIDFromCueName(PhysicsSetting.SOUND_CUE_SPLASH_BIG);
        this.climbCueID = soundCueManager.getCueIDFromCueName(PhysicsSetting.SOUND_CUE_CLIMB);
        this.deckSoundSurfaceStruct = soundCueManager.getSurfaceStruct(PhysicsSetting.SOUND_SURFACE_DECK);
    }

    // Update \\

    boolean update(EntityInstance entityInstance, boolean inWater, boolean swimming, boolean climbing, boolean onDeck) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        boolean airborne = !entityStateHandle.isGrounded() && !swimming && !climbing;

        hearWater(entityInstance, entityStateHandle, inWater);
        hearGround(entityInstance, entityStateHandle, airborne, inWater, onDeck);

        boolean stepped = hearStride(
                entityInstance, entityStateHandle, airborne, inWater, swimming, climbing, onDeck);

        entityStateHandle.setHeard(
                airborne,
                airborne ? Math.max(entityStateHandle.getHeardFallSpeed(), -entityStateHandle.getVerticalSpeed()) : 0f,
                inWater);

        return stepped;
    }

    private void hearWater(EntityInstance entityInstance, EntityStateHandle entityStateHandle, boolean inWater) {

        if (!inWater || entityStateHandle.isHeardInLiquid())
            return;

        float speed = Math.max(entityStateHandle.getHeardFallSpeed(), entityStateHandle.getHorizontalSpeed());

        play(speed >= PhysicsSetting.SOUND_SPLASH_SPEED_BIG ? splashBigCueID : splashCueID,
                resolveLoudness(speed), entityInstance);
    }

    private void hearGround(
            EntityInstance entityInstance,
            EntityStateHandle entityStateHandle,
            boolean airborne,
            boolean inWater,
            boolean onDeck) {

        if (airborne && !entityStateHandle.isHeardAirborne() && entityStateHandle.isJumping()) {
            play(jumpCueID, 1f, entityInstance);
            return;
        }

        float speed = entityStateHandle.getHeardFallSpeed();

        if (airborne || !entityStateHandle.isHeardAirborne() || inWater || speed < PhysicsSetting.SOUND_LAND_SPEED_MIN)
            return;

        play(speed >= PhysicsSetting.SOUND_LAND_SPEED_HARD ? landHardCueID : landCueID, resolveLoudness(speed),
                entityInstance);
        playSurface(resolveSurface(entityInstance, onDeck), resolveLoudness(speed), entityInstance);
    }

    private boolean hearStride(
            EntityInstance entityInstance,
            EntityStateHandle entityStateHandle,
            boolean airborne,
            boolean inWater,
            boolean swimming,
            boolean climbing,
            boolean onDeck) {

        float speed = climbing ? Math.abs(entityStateHandle.getVerticalSpeed())
                : entityStateHandle.getHorizontalSpeed();
        float stride = swimming
                ? PhysicsSetting.SOUND_SWIM_STRIDE
                : PhysicsSetting.SOUND_STEP_STRIDE + speed * PhysicsSetting.SOUND_STEP_STRIDE_PER_SPEED;

        if (airborne || speed < PhysicsSetting.SOUND_STEP_SPEED_MIN) {
            entityStateHandle.setStepStride(stride * PhysicsSetting.SOUND_STEP_FIRST_SHARE);
            return false;
        }

        float walked = entityStateHandle.getStepStride() + speed * internal.getDeltaTime();

        if (walked < stride) {
            entityStateHandle.setStepStride(walked);
            return false;
        }

        entityStateHandle.setStepStride(walked - stride);
        entityStateHandle.setRightStep(!entityStateHandle.isRightStep());

        float loudness = resolveLoudness(speed);

        if (swimming)
            play(swimCueID, loudness, entityInstance);
        else if (climbing)
            play(climbCueID, loudness, entityInstance);
        else if (inWater)
            play(wadeCueID, loudness, entityInstance);
        else
            playSurface(resolveSurface(entityInstance, onDeck), loudness, entityInstance);

        return true;
    }

    // Surface \\

    private SoundSurfaceStruct resolveSurface(EntityInstance entityInstance, boolean onDeck) {

        if (onDeck)
            return deckSoundSurfaceStruct;

        SoundSurfaceStruct snowSoundSurfaceStruct = snowTreadBranch.getSoundSurface();

        if (snowSoundSurfaceStruct != null)
            return snowSoundSurfaceStruct;

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 size = entityInstance.getSize();
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        int subX = SubBlockSampleUtility.toSub(position.x + size.x * EngineSetting.HALF);
        int subY = SubBlockSampleUtility.toSub(position.y - GeometrySetting.SUB_BLOCK_SIZE * EngineSetting.HALF);
        int subZ = SubBlockSampleUtility.toSub(position.z + size.z * EngineSetting.HALF);

        CoveringHandle coveringHandle = coveringManager.getCoveringHandleFromCoverage(
                SubBlockSampleUtility.getCoverageAt(worldStreamManager, chunkCoordinate, subX, subY, subZ));

        if (coveringHandle != null && coveringHandle.hasSoundSurface())
            return coveringHandle.getSoundSurface();

        BlockHandle blockHandle = SubBlockSampleUtility.getSubBlockAt(
                worldStreamManager, blockManager, chunkCoordinate, subX, subY, subZ);

        return blockHandle != null ? blockHandle.getSoundSurface() : null;
    }

    // Utility \\

    private void playSurface(SoundSurfaceStruct soundSurfaceStruct, float loudness, EntityInstance entityInstance) {
        if (soundSurfaceStruct != null)
            play(soundSurfaceStruct.getStepCueID(), loudness, entityInstance);
    }

    private void play(int cueID, float loudness, EntityInstance entityInstance) {
        soundCueManager.playCueAt(cueID, loudness, entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct());
    }

    private float resolveLoudness(float speed) {

        float share = Math.min(1f, speed / PhysicsSetting.SOUND_STEP_SPEED_LOUD);

        return PhysicsSetting.SOUND_STEP_VOLUME_MIN + (1f - PhysicsSetting.SOUND_STEP_VOLUME_MIN) * share;
    }
}

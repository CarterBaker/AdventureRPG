package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityActionHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.player.PlayerCameraInstance;
import engine.assets.camera.CameraInstance;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.NoiseUtility;

class CameraShakeBranch extends BranchPackage {

    /*
     * Shakes a window's view with the jolts its player takes. Each frame the
     * player is compared with how it was the frame before: a hard landing
     * builds trauma with the speed it fell at, a hit with the health it cost,
     * and a stagger or a guard knocked aside with a fixed jolt. Trauma drains
     * steadily, and the view turns by smooth noise on each of its axes, scaled
     * by the square of the trauma, so small knocks barely stir it and heavy
     * ones throw it hard before settling. The shake turns the view alone and
     * never the aim. Settings switch it off or scale it, and calm() stills it
     * while the player is not in play.
     */

    // Update \\

    void update(
            EntityInstance entityInstance,
            CameraInstance cameraInstance,
            PlayerCameraInstance playerCameraInstance) {

        float deltaTime = internal.getDeltaTime();

        watchImpacts(entityInstance, playerCameraInstance);
        playerCameraInstance.advance(
                deltaTime, EntitySetting.CAMERA_SHAKE_DECAY, EntitySetting.CAMERA_SHAKE_TIME_PERIOD);

        if (!settings.cameraShake) {
            cameraInstance.setShake(0f, 0f, 0f);
            return;
        }

        float trauma = playerCameraInstance.getTrauma();
        float shake = trauma * trauma * settings.cameraShakeIntensity;
        double time = playerCameraInstance.getShakeTime() * EntitySetting.CAMERA_SHAKE_FREQUENCY;

        cameraInstance.setShake(
                EntitySetting.CAMERA_SHAKE_MAX_YAW_DEGREES * shake
                        * NoiseUtility.noise2(EntitySetting.CAMERA_SHAKE_SEED_YAW, time, 0.0),
                EntitySetting.CAMERA_SHAKE_MAX_PITCH_DEGREES * shake
                        * NoiseUtility.noise2(EntitySetting.CAMERA_SHAKE_SEED_PITCH, time, 0.0),
                EntitySetting.CAMERA_SHAKE_MAX_ROLL_DEGREES * shake
                        * NoiseUtility.noise2(EntitySetting.CAMERA_SHAKE_SEED_ROLL, time, 0.0));
    }

    void calm(CameraInstance cameraInstance, PlayerCameraInstance playerCameraInstance) {

        playerCameraInstance.reset();
        cameraInstance.setShake(0f, 0f, 0f);
    }

    // Impacts \\

    private void watchImpacts(EntityInstance entityInstance, PlayerCameraInstance playerCameraInstance) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();
        boolean airborne = !entityStateHandle.isGrounded();
        float health = entityInstance.getStatisticsHandle().getHealth();

        if (playerCameraInstance.isWatched()) {
            watchLanding(playerCameraInstance, airborne);
            watchHit(playerCameraInstance, health);
            watchAction(playerCameraInstance, entityActionHandle);
        }

        playerCameraInstance.watch(
                airborne,
                airborne ? Math.max(0f, -entityStateHandle.getVerticalSpeed()) : 0f,
                health,
                entityActionHandle.getSequence());
    }

    private void watchLanding(PlayerCameraInstance playerCameraInstance, boolean airborne) {

        if (!playerCameraInstance.isAirborne() || airborne)
            return;

        float speed = playerCameraInstance.getFallSpeed();
        float minimum = EntitySetting.CAMERA_SHAKE_LAND_SPEED_MIN;

        if (speed <= minimum)
            return;

        float share = Math.min(1f, (speed - minimum) / (EntitySetting.CAMERA_SHAKE_LAND_SPEED_MAX - minimum));

        playerCameraInstance.addTrauma(share * EntitySetting.CAMERA_SHAKE_LAND_TRAUMA);
    }

    private void watchHit(PlayerCameraInstance playerCameraInstance, float health) {

        float lost = playerCameraInstance.getHealth() - health;

        if (lost < EntitySetting.CAMERA_SHAKE_HIT_HEALTH_MIN)
            return;

        playerCameraInstance.addTrauma(Math.max(
                EntitySetting.CAMERA_SHAKE_HIT_TRAUMA_MIN,
                lost * EntitySetting.CAMERA_SHAKE_HIT_TRAUMA_PER_HEALTH));
    }

    private void watchAction(PlayerCameraInstance playerCameraInstance, EntityActionHandle entityActionHandle) {

        if (entityActionHandle.getSequence() == playerCameraInstance.getActionSequence())
            return;

        switch (entityActionHandle.getAction()) {
            case STAGGER -> playerCameraInstance.addTrauma(EntitySetting.CAMERA_SHAKE_STAGGER_TRAUMA);
            case RECOIL -> playerCameraInstance.addTrauma(EntitySetting.CAMERA_SHAKE_RECOIL_TRAUMA);
            default -> {
            }
        }
    }
}

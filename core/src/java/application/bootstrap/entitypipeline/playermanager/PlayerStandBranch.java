package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.assets.camera.CameraInstance;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;

class PlayerStandBranch extends BranchPackage {

    /*
     * Stands the player in front of somebody, at a distance to talk, both facing and the view tipped down a little so
     * that the face stands clear above the talk board. The side they look towards is taken when nothing stands in the
     * way there; otherwise the sides are tried round them in even turns and the first clear one is taken, or the one
     * with the most room when none is.
     */

    // Internal
    private RaycastManager raycastManager;

    // Scratch
    private Vector3 originScratch;
    private Vector3 directionScratch;
    private Vector3 viewDirection;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.originScratch = new Vector3();
        this.directionScratch = new Vector3();
        this.viewDirection = new Vector3();
    }

    @Override
    protected void get() {
        this.raycastManager = get(RaycastManager.class);
    }

    // Stand \\

    void standBefore(
            EntityInstance playerEntityInstance,
            EntityInstance entityInstance,
            CameraInstance cameraInstance) {

        WorldPositionStruct standingWorldPositionStruct = entityInstance.getWorldPositionStruct();
        WorldPositionStruct worldPositionStruct = playerEntityInstance.getWorldPositionStruct();
        Vector3 facingDirection = entityInstance.getEntityInputHandle().getFacingDirection();
        float facingAngle = (float) Math.atan2(facingDirection.z, facingDirection.x);
        float chosenAngle = facingAngle;
        float room = EntitySetting.PLAYER_TALK_ROOM_NONE;

        originScratch.set(standingWorldPositionStruct.getPosition());
        originScratch.y += EntitySetting.PLAYER_TALK_PROBE_HEIGHT_BLOCKS;

        for (int i = 0; i < EntitySetting.PLAYER_TALK_SIDES
                && room < EntitySetting.PLAYER_TALK_DISTANCE_BLOCKS; i++) {

            float angle = facingAngle + i * EntitySetting.PLAYER_TALK_SIDE_RADIANS;

            directionScratch.set((float) Math.cos(angle), 0f, (float) Math.sin(angle));

            float clear = raycastManager.probeSolid(
                    entityInstance.getWorldHandle(),
                    standingWorldPositionStruct.getChunkCoordinate(),
                    originScratch,
                    directionScratch,
                    EntitySetting.PLAYER_TALK_PROBE_RADIUS_BLOCKS,
                    EntitySetting.PLAYER_TALK_DISTANCE_BLOCKS);

            if (clear <= room)
                continue;

            room = clear;
            chosenAngle = angle;
        }

        directionScratch.set((float) Math.cos(chosenAngle), 0f, (float) Math.sin(chosenAngle));
        worldPositionStruct.getPosition().set(standingWorldPositionStruct.getPosition());
        worldPositionStruct.getPosition().add(directionScratch.x * room, 0f, directionScratch.z * room);
        worldPositionStruct.setChunkCoordinate(standingWorldPositionStruct.getChunkCoordinate());
        WorldPositionUtility.settleChunk(entityInstance.getWorldHandle(), worldPositionStruct);
        cameraInstance.setDirection(
                viewDirection.set(-directionScratch.x, EntitySetting.PLAYER_TALK_LOOK_SLOPE, -directionScratch.z)
                        .normalize());
    }
}

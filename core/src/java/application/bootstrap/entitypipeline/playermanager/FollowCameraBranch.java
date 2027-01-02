package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.player.PlayerCameraInstance;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import engine.assets.camera.CameraInstance;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;

class FollowCameraBranch extends BranchPackage {

    /*
     * Trails a player's camera behind its eye along the view, and holds it in where ground or a wall is in the way, as
     * a spring arm does. A probe wide enough for the whole near plane is sent back from the eye, so no corner of the
     * view ever looks into what stopped it. The camera comes in at once and eases back out once the way is clear again,
     * and what holds it is kept apart from the zoom, so scrolling feels the same in the open and the distance asked for
     * is never lost.
     */

    // Internal
    private RaycastManager raycastManager;

    // Scratch
    private Vector3 backward;
    private Vector3 cornerOrigin;
    private Vector3 cornerDirection;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.backward = new Vector3();
        this.cornerOrigin = new Vector3();
        this.cornerDirection = new Vector3();
    }

    @Override
    protected void get() {
        this.raycastManager = get(RaycastManager.class);
    }

    // Distance \\

    float resolveShownDistance(PlayerCameraInstance playerCameraInstance, float zoomDistance) {
        return Math.max(0f, zoomDistance - playerCameraInstance.getHeldDistance());
    }

    boolean isInsideHead(PlayerCameraInstance playerCameraInstance, float zoomDistance) {
        return resolveShownDistance(playerCameraInstance, zoomDistance) <= EntitySetting.CAMERA_FOLLOW_HEAD_DISTANCE;
    }

    // Trail \\

    void trail(
            EntityInstance entityInstance,
            CameraInstance cameraInstance,
            PlayerCameraInstance playerCameraInstance,
            Vector3 cameraPosition,
            float zoomDistance) {

        Vector3 direction = cameraInstance.getDirection();

        backward.set(-direction.x, -direction.y, -direction.z);

        float clear = raycastManager.probeSolid(
                entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                cameraPosition,
                backward,
                resolveNearRadius(cameraInstance, direction),
                zoomDistance);

        playerCameraInstance.setHeldDistance(
                easeHeld(playerCameraInstance.getHeldDistance(), zoomDistance - clear, zoomDistance));

        float distance = resolveShownDistance(playerCameraInstance, zoomDistance);

        cameraPosition.add(backward.x * distance, backward.y * distance, backward.z * distance);
        cameraInstance.setPosition(cameraPosition);
    }

    boolean keepClear(
            EntityInstance entityInstance,
            CameraInstance cameraInstance,
            Vector3 cameraPosition,
            Vector3 cameraOffset) {

        float distance = cameraOffset.length();

        backward.set(-cameraOffset.x / distance, -cameraOffset.y / distance, -cameraOffset.z / distance);
        cameraPosition.add(cameraOffset);

        float clear = Math.max(
                distance * EntitySetting.CHARACTER_PREVIEW_CLEAR_SHARE_MIN,
                raycastManager.probeSolid(
                        entityInstance.getWorldHandle(),
                        entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                        cameraPosition,
                        backward,
                        resolveNearRadius(cameraInstance, cameraInstance.getDirection()),
                        distance));

        cameraPosition.add(backward.x * clear, backward.y * clear, backward.z * clear);
        cameraInstance.setPosition(cameraPosition);

        return clear >= distance * EntitySetting.CHARACTER_PREVIEW_CLEAR_SHARE_OPEN;
    }

    private float resolveNearRadius(CameraInstance cameraInstance, Vector3 direction) {

        cameraInstance.getPickRay(1f, 1f, cornerOrigin, cornerDirection);

        return cameraInstance.getNearPlane() / cornerDirection.dot(direction) + EntitySetting.CAMERA_FOLLOW_MARGIN;
    }

    private float easeHeld(float heldDistance, float blockedDistance, float zoomDistance) {

        float ease = 1f - (float) Math.exp(-EntitySetting.CAMERA_FOLLOW_RELEASE_RATE * internal.getDeltaTime());
        float easedDistance = heldDistance + (blockedDistance - heldDistance) * ease;

        return Math.min(zoomDistance, Math.max(blockedDistance, easedDistance));
    }
}

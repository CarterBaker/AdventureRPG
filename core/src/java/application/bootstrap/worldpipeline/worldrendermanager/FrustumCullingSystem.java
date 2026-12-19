package application.bootstrap.worldpipeline.worldrendermanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridslot.GridSlotHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

class FrustumCullingSystem extends SystemPackage {

    /*
     * Per-frame frustum culling for world chunks, mega chunks and macro chunks,
     * macros by angle alone since they lie beyond every distance cap. refresh()
     * takes a GridInstance and reads the camera from its window — each grid
     * culls against its own view independently. This enables the editor to run
     * multiple grids with different windows simultaneously without interference.
     */

    // Cached per awake
    private float megaAngularBleedBase;
    private float halfMega;

    // Cached per frame
    private float fullCenterRadiusSq;
    private float cameraAngle;
    private float effectiveAngle;
    private float maxDistanceSq;

    // Internal \\

    @Override
    protected void awake() {

        float megaSize = EngineSetting.MEGA_CHUNK_SIZE;

        this.megaAngularBleedBase = (float) (megaSize * EngineSetting.SQUARE_DIAGONAL_RATIO * EngineSetting.HALF);

        this.halfMega = megaSize * EngineSetting.HALF;
    }

    // Refresh \\

    void refresh(GridInstance gridInstance) {

        WindowInstance windowInstance = gridInstance.getWindowInstance();

        if (windowInstance == null)
            return;

        CameraInstance cameraInstance = windowInstance.getActiveCamera();

        if (cameraInstance == null)
            return;

        float centerRadius = gridInstance.getRenderRadius() + halfMega;

        this.fullCenterRadiusSq = centerRadius * centerRadius;
        this.cameraAngle = getCameraAngle(cameraInstance);

        float halfFov = getDiagonalHalfFov(cameraInstance);
        float absPitch = getAbsPitch(cameraInstance);
        float tAngle = getPitchT(absPitch, WorldSetting.FRUSTUM_PITCH_POWER_ANGLE);
        float tDistance = getPitchT(absPitch, WorldSetting.FRUSTUM_PITCH_POWER_DISTANCE);

        this.effectiveAngle = getEffectiveHalfAngle(halfFov, tAngle);
        this.maxDistanceSq = getPitchMaxDistanceSq(tDistance);
    }

    // Culling \\

    boolean isChunkVisible(GridSlotHandle gridSlotHandle) {

        float distanceSq = gridSlotHandle.getChunkDistanceFromCenter();

        if (distanceSq <= WorldSetting.FRUSTUM_ALWAYS_VISIBLE_DIST_SQ)
            return true;

        if (distanceSq > maxDistanceSq)
            return false;

        float distance = (float) Math.sqrt(distanceSq);
        float bleed = Math.max(
                WorldSetting.FRUSTUM_MIN_BLEED,
                WorldSetting.FRUSTUM_CHUNK_BLEED_SCALE / Math.max(distance, EngineSetting.DIVISION_EPSILON));

        return isWithinAngle(gridSlotHandle.getChunkAngleFromCenter(), effectiveAngle + bleed);
    }

    boolean isMegaVisible(GridSlotHandle gridSlotHandle) {

        float distanceSq = gridSlotHandle.getMegaDistanceFromCenter();

        if (distanceSq > maxDistanceSq)
            return false;

        float distance = (float) Math.sqrt(distanceSq);
        float megaBleed = Math.max(
                WorldSetting.FRUSTUM_MIN_BLEED,
                (float) Math.atan(megaAngularBleedBase / Math.max(distance, EngineSetting.DIVISION_EPSILON)));

        return isWithinAngle(gridSlotHandle.getMegaAngleFromCenter(), effectiveAngle + megaBleed);
    }

    boolean isMacroVisible(float angleFromCenter, float angularRadius) {

        float bleed = Math.max(WorldSetting.FRUSTUM_MIN_BLEED, angularRadius);

        return isWithinAngle(angleFromCenter, effectiveAngle + bleed);
    }

    private boolean isWithinAngle(float slotAngle, float tolerance) {

        float diff = slotAngle - cameraAngle;

        if (diff > WorldSetting.FRUSTUM_PI)
            diff -= EngineSetting.FULL_TURN_RADIANS;

        if (diff < -WorldSetting.FRUSTUM_PI)
            diff += EngineSetting.FULL_TURN_RADIANS;

        return Math.abs(diff) <= tolerance;
    }

    // Camera Math \\

    private float getCameraAngle(CameraInstance cameraInstance) {
        return (float) Math.atan2(cameraInstance.getDirection().z, cameraInstance.getDirection().x);
    }

    private float getDiagonalHalfFov(CameraInstance cameraInstance) {

        float verticalHalfFov = (float) Math.toRadians(cameraInstance.getFOV() * EngineSetting.HALF);
        float aspectRatio = cameraInstance.getViewport().x / cameraInstance.getViewport().y;
        float horizontalHalfFov = (float) Math.atan(Math.tan(verticalHalfFov) * aspectRatio);

        double verticalTangent = Math.tan(verticalHalfFov);
        double horizontalTangent = Math.tan(horizontalHalfFov);

        return (float) Math.atan(Math.sqrt(verticalTangent * verticalTangent + horizontalTangent * horizontalTangent));
    }

    private float getAbsPitch(CameraInstance cameraInstance) {

        float sinPitch = Math.max(-1f, Math.min(1f, -cameraInstance.getDirection().y));

        return Math.abs((float) Math.asin(sinPitch));
    }

    private float getPitchT(float absPitch, float power) {
        return (float) Math.pow(absPitch / WorldSetting.FRUSTUM_HALF_PI, power);
    }

    private float getEffectiveHalfAngle(float halfFov, float t) {
        return halfFov + t * (WorldSetting.FRUSTUM_PI - halfFov);
    }

    private float getPitchMaxDistanceSq(float t) {
        return fullCenterRadiusSq + t * (WorldSetting.FRUSTUM_PITCH_MIN_DIST_SQ - fullCenterRadiusSq);
    }
}
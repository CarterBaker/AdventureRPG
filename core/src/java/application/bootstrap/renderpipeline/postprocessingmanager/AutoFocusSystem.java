package application.bootstrap.renderpipeline.postprocessingmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.assets.camera.CameraInstance;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class AutoFocusSystem extends SystemPackage {

    /*
     * Finds where this window's camera is looking for the depth of field, and
     * how hard each side of the focus blurs. Each frame a ray is cast from the
     * camera along its view to the first solid block — past the player's own
     * body, which never takes the focus behind it — and the focus lands
     * there, so whatever the view rests on stays sharp and, up close,
     * everything else fades away. From the eye the background blurs through
     * the full aperture and the foreground through half. Behind the player
     * the view runs its own depth of field, switched and scaled by its own
     * settings, and the player is its subject: the subject's depth is handed
     * to the shader, which keeps the character's skin within it sharp
     * wherever the focus lies. Posed for a preview the player alone is in
     * focus, through the full aperture, as a portrait. The focus eases toward
     * its target in inverse distance, the way a lens's focus ring turns, so a
     * pull from a far ridge to a nearby wall reads as one smooth rack of
     * focus, and the apertures ease with it. Nothing within reach focuses at
     * infinity. No ray is cast while depth of field is off.
     */

    // Internal
    private RaycastManager raycastManager;
    private PlayerManager playerManager;
    private WorldSystem worldSystem;

    // Focus
    private Vector3 lookDirection;
    private BlockCastStruct blockCastStruct;
    private float focusInverse;
    private float nearAperture;
    private float farAperture;

    // Subject
    private float subjectNearInverse;
    private float subjectFarInverse;

    // Internal \\

    @Override
    protected void create() {

        // Focus
        this.lookDirection = new Vector3();
        this.blockCastStruct = new BlockCastStruct();
    }

    @Override
    protected void get() {

        this.raycastManager = get(RaycastManager.class);
        this.playerManager = get(PlayerManager.class);
        this.worldSystem = get(WorldSystem.class);
    }

    @Override
    protected void update() {

        if (!settings.depthOfField)
            return;

        int windowID = context.getWindow().getWindowID();
        CameraInstance cameraInstance = context.getWindow().getActiveCamera();
        EntityInstance subjectEntityInstance = resolveSubject(windowID);
        boolean portrait = subjectEntityInstance != null && playerManager.isCharacterPreview(windowID);
        float ease = 1f - (float) Math.exp(-RenderSetting.FOCUS_RATE * internal.getDeltaTime());

        resolveSubjectRange(subjectEntityInstance, cameraInstance);

        focusInverse += (resolveTargetInverse(subjectEntityInstance, portrait, cameraInstance) - focusInverse) * ease;
        nearAperture += (resolveNearAperture(subjectEntityInstance, portrait) - nearAperture) * ease;
        farAperture += (resolveFarAperture(subjectEntityInstance, portrait) - farAperture) * ease;
    }

    // Focus \\

    private float resolveTargetInverse(
            EntityInstance subjectEntityInstance,
            boolean portrait,
            CameraInstance cameraInstance) {

        GridInstance gridInstance = worldSystem.getGridInstance();

        if (gridInstance == null || cameraInstance == null)
            return RenderSetting.FOCUS_INFINITY_INVERSE;

        float distance = portrait
                ? resolveSubjectDistance(subjectEntityInstance, cameraInstance)
                : resolveSightDistance(gridInstance, cameraInstance);

        if (distance >= RenderSetting.FOCUS_REACH)
            return RenderSetting.FOCUS_INFINITY_INVERSE;

        return 1f / Math.max(distance, RenderSetting.FOCUS_MIN_DISTANCE);
    }

    private float resolveSightDistance(GridInstance gridInstance, CameraInstance cameraInstance) {

        lookDirection.set(cameraInstance.getDirection()).normalize();

        raycastManager.castSolidBlock(
                gridInstance.getActiveChunkCoordinate(),
                cameraInstance.getPosition(),
                lookDirection,
                RenderSetting.FOCUS_REACH,
                blockCastStruct);

        return blockCastStruct.isHit() ? blockCastStruct.getDistance() : RenderSetting.FOCUS_REACH;
    }

    // Apertures \\

    private float resolveNearAperture(EntityInstance subjectEntityInstance, boolean portrait) {

        if (portrait)
            return RenderSetting.FOCUS_PORTRAIT_NEAR_APERTURE;

        if (subjectEntityInstance != null)
            return resolveThirdPersonAperture() * RenderSetting.FOCUS_THIRD_PERSON_NEAR_SHARE;

        return RenderSetting.FOCUS_FIRST_PERSON_NEAR_APERTURE;
    }

    private float resolveFarAperture(EntityInstance subjectEntityInstance, boolean portrait) {

        if (portrait)
            return RenderSetting.FOCUS_PORTRAIT_FAR_APERTURE;

        if (subjectEntityInstance != null)
            return resolveThirdPersonAperture();

        return RenderSetting.FOCUS_FIRST_PERSON_FAR_APERTURE;
    }

    private float resolveThirdPersonAperture() {
        return settings.depthOfFieldThirdPerson ? settings.depthOfFieldThirdPersonStrength : 0f;
    }

    // Subject \\

    private EntityInstance resolveSubject(int windowID) {

        if (!playerManager.hasPlayerForWindow(windowID)
                || playerManager.isFreeCameraForWindow(windowID)
                || playerManager.isFirstPerson(windowID))
            return null;

        return playerManager.getPlayerForWindow(windowID);
    }

    private void resolveSubjectRange(EntityInstance subjectEntityInstance, CameraInstance cameraInstance) {

        if (subjectEntityInstance == null || cameraInstance == null) {
            subjectNearInverse = RenderSetting.FOCUS_SUBJECT_NONE_INVERSE;
            subjectFarInverse = RenderSetting.FOCUS_SUBJECT_NONE_INVERSE;
            return;
        }

        float distance = resolveSubjectDistance(subjectEntityInstance, cameraInstance);
        float radius = subjectEntityInstance.getSize().length() * RenderSetting.FOCUS_SUBJECT_RADIUS_SHARE
                + RenderSetting.FOCUS_SUBJECT_MARGIN;

        subjectNearInverse = 1f / Math.max(distance - radius, RenderSetting.FOCUS_MIN_DISTANCE);
        subjectFarInverse = 1f / (distance + radius);
    }

    private float resolveSubjectDistance(EntityInstance subjectEntityInstance, CameraInstance cameraInstance) {

        Vector3 position = subjectEntityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = subjectEntityInstance.getSize();
        Vector3 eye = cameraInstance.getPosition();

        float x = position.x + size.x * RenderSetting.FOCUS_SUBJECT_CENTER - eye.x;
        float y = position.y + size.y * RenderSetting.FOCUS_SUBJECT_CENTER - eye.y;
        float z = position.z + size.z * RenderSetting.FOCUS_SUBJECT_CENTER - eye.z;

        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    // Accessible \\

    public float getFocusInverse() {
        return focusInverse;
    }

    public float getNearAperture() {
        return nearAperture;
    }

    public float getFarAperture() {
        return farAperture;
    }

    public float getSubjectNearInverse() {
        return subjectNearInverse;
    }

    public float getSubjectFarInverse() {
        return subjectFarInverse;
    }
}

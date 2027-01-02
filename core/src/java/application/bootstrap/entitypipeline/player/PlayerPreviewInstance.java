package application.bootstrap.entitypipeline.player;

import application.bootstrap.entitypipeline.EntitySetting;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector3;

public class PlayerPreviewInstance extends InstancePackage {

    /*
     * Per-window state of the camera while the player stands as a preview: how far it is turned around the player and
     * tilted over it, the side a menu asked it to show, which it eases back to until the person turns it by hand, how
     * often the player was turned to find open ground for the camera, and the part of the body it moves in on, whose
     * middle and reach it follows smoothly from one part to the next. Owned by PlayerManager for as long as its
     * window's player lives.
     */

    // Turn
    private float orbit;
    private float pitch;
    private float side;
    private boolean steered;
    private int openTries;

    // Focus
    private int[] bones;
    private boolean focused;
    private float zoom;
    private float reach;
    private Vector3 center;

    // Internal \\

    @Override
    protected void create() {

        // Focus
        this.center = new Vector3();
    }

    // Constructor \\

    public void constructor() {
        reset();
    }

    // Management \\

    public void reset() {

        orbit = 0f;
        pitch = 0f;
        side = 0f;
        steered = false;
        openTries = 0;
        focused = false;
        zoom = 0f;
    }

    public void steer(float orbitStep, float pitchStep) {

        orbit += orbitStep;
        pitch = Math.max(
                EntitySetting.CHARACTER_PREVIEW_PITCH_MIN,
                Math.min(EntitySetting.CHARACTER_PREVIEW_PITCH_MAX, pitch + pitchStep));
        steered = true;
    }

    public boolean seekOpen() {

        if (steered || focused || openTries == EntitySetting.CHARACTER_PREVIEW_OPEN_TRIES)
            return false;

        openTries++;

        return true;
    }

    public void face(float side) {

        this.side = side;
        this.steered = false;
    }

    public void focus(int[] bones) {

        focused = bones != null && bones.length > 0;

        if (focused)
            this.bones = bones;
    }

    // Update \\

    public void advance(float deltaTime) {

        zoom += ((focused ? 1f : 0f) - zoom) * resolveEase(deltaTime);

        if (steered)
            return;

        float kept = (float) Math.exp(-EntitySetting.CHARACTER_PREVIEW_RETURN_RATE * deltaTime);

        orbit = side + (float) Math.IEEEremainder(orbit - side, EngineSetting.FULL_TURN_RADIANS_DOUBLE) * kept;
        pitch *= kept;
    }

    public void follow(Vector3 targetCenter, float targetReach, float deltaTime) {

        float ease = zoom < EntitySetting.CHARACTER_PREVIEW_SETTLE_ZOOM ? 1f : resolveEase(deltaTime);

        center.add(
                (targetCenter.x - center.x) * ease,
                (targetCenter.y - center.y) * ease,
                (targetCenter.z - center.z) * ease);
        reach += (targetReach - reach) * ease;
    }

    private float resolveEase(float deltaTime) {
        return 1f - (float) Math.exp(-EntitySetting.CHARACTER_PREVIEW_ZOOM_RATE * deltaTime);
    }

    // Accessible \\

    public float getOrbit() {
        return orbit;
    }

    public float getPitch() {
        return pitch;
    }

    public int[] getBones() {
        return bones;
    }

    public float getZoom() {
        return zoom;
    }

    public float getReach() {
        return reach;
    }

    public Vector3 getCenter() {
        return center;
    }
}

package application.bootstrap.entitypipeline.player;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector3;

public class PlayerPhotoInstance extends InstancePackage {

    /*
     * Per-window state of photo mode's camera and subject: where the camera
     * floats, free of the player and held within reach of them, the pose clip
     * the player holds, none to keep the stance they were caught in, and
     * whether the player is left out of the picture. Owned by PlayerManager
     * while the window is in photo mode.
     */

    // Camera
    private Vector3 cameraPosition;

    // Subject
    private AnimationClipHandle poseAnimationClipHandle;
    private boolean playerHidden;

    // Constructor \\

    public void constructor(Vector3 cameraPosition) {

        // Camera
        this.cameraPosition = new Vector3(cameraPosition);
    }

    // Accessible \\

    public Vector3 getCameraPosition() {
        return cameraPosition;
    }

    public AnimationClipHandle getPose() {
        return poseAnimationClipHandle;
    }

    public void setPose(AnimationClipHandle poseAnimationClipHandle) {
        this.poseAnimationClipHandle = poseAnimationClipHandle;
    }

    public boolean isPlayerHidden() {
        return playerHidden;
    }

    public void setPlayerHidden(boolean playerHidden) {
        this.playerHidden = playerHidden;
    }
}

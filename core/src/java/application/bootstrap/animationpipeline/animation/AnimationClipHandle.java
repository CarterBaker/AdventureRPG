package application.bootstrap.animationpipeline.animation;

import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.HandlePackage;

public class AnimationClipHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded animation clip. Registered and owned
     * by AnimationManager for the engine lifetime. Delegates all track
     * lookups through AnimationClipData — the single source every
     * AnimationStateHandle samples from while it walks its animation tree.
     */

    // Internal
    private AnimationClipData animationClipData;

    // Constructor \\

    public void constructor(AnimationClipData animationClipData) {

        // Internal
        this.animationClipData = animationClipData;
    }

    // Accessible \\

    public AnimationClipData getClipData() {
        return animationClipData;
    }

    public String getClipName() {
        return animationClipData.getClipName();
    }

    public RigHandle getRigHandle() {
        return animationClipData.getRigHandle();
    }

    public float getDuration() {
        return animationClipData.getDuration();
    }

    public boolean isLooping() {
        return animationClipData.isLooping();
    }

    public BoneTrackStruct getBoneTrack(int boneIndex) {
        return animationClipData.getBoneTrack(boneIndex);
    }

    public boolean hasBoneTrack(int boneIndex) {
        return animationClipData.hasBoneTrack(boneIndex);
    }

    public int getMorphTrackCount() {
        return animationClipData.getMorphTrackCount();
    }

    public MorphTrackStruct getMorphTrack(int trackIndex) {
        return animationClipData.getMorphTrack(trackIndex);
    }
}

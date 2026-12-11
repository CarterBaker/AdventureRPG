package application.bootstrap.entitypipeline.activity;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import engine.root.DataPackage;

public class ActivityData extends DataPackage {

    /*
     * Immutable activity built from ARPG by ActivityBuilder: one thing a being
     * keeps to for a while of its day — the place it is kept at, the clip it
     * is kept with once there (none to stand idle), and whether the being
     * walks between points about the place instead of keeping still.
     */

    // Identity
    private final String activityName;
    private final short activityID;

    // Keeping
    private final ActivityPlace place;
    private final AnimationClipHandle clip;
    private final boolean wandering;

    // Constructor \\

    public ActivityData(
            String activityName,
            short activityID,
            ActivityPlace place,
            AnimationClipHandle clip,
            boolean wandering) {

        // Identity
        this.activityName = activityName;
        this.activityID = activityID;

        // Keeping
        this.place = place;
        this.clip = clip;
        this.wandering = wandering;
    }

    // Accessible \\

    public String getActivityName() {
        return activityName;
    }

    public short getActivityID() {
        return activityID;
    }

    public ActivityPlace getPlace() {
        return place;
    }

    // The clip kept with, none to stand idle
    public AnimationClipHandle getClip() {
        return clip;
    }

    public boolean isWandering() {
        return wandering;
    }
}

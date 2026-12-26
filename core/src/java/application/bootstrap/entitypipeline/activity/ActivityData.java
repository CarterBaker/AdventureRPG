package application.bootstrap.entitypipeline.activity;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import engine.root.DataPackage;

public class ActivityData extends DataPackage {

    /*
     * Immutable activity built from ARPG by ActivityBuilder: one thing a being
     * keeps to for a while of its day — the place it is kept at, the clip it
     * is kept with once there (none to stand idle), whether the being walks
     * between points about the place instead of keeping still, the tag of the
     * possession it asks for (the reserved ID for none) and how it uses one:
     * the thing of the tag that serves the being, or that its place names
     * (one of the two who bore it for PARENTS_BED), else any its household
     * keeps that serves no one in particular — and without one the being
     * keeps it bare where a place stands for it, or not at all.
     */

    // Identity
    private final String activityName;
    private final short activityID;

    // Keeping
    private final ActivityPlace place;
    private final AnimationClipHandle animationClipHandle;
    private final boolean wandering;
    private final short usesTagID;
    private final ActivityUse use;
    private final boolean asleep;

    // Constructor \\

    public ActivityData(
            String activityName,
            short activityID,
            ActivityPlace place,
            AnimationClipHandle animationClipHandle,
            boolean wandering,
            short usesTagID,
            ActivityUse use,
            boolean asleep) {

        // Identity
        this.activityName = activityName;
        this.activityID = activityID;

        // Keeping
        this.place = place;
        this.animationClipHandle = animationClipHandle;
        this.wandering = wandering;
        this.usesTagID = usesTagID;
        this.use = use;
        this.asleep = asleep;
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

    public AnimationClipHandle getClip() {
        return animationClipHandle;
    }

    public boolean isWandering() {
        return wandering;
    }

    public short getUsesTagID() {
        return usesTagID;
    }

    public ActivityUse getUse() {
        return use;
    }

    public boolean isAsleep() {
        return asleep;
    }
}

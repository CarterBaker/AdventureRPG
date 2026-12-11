package application.bootstrap.entitypipeline.activity;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import engine.root.HandlePackage;

public class ActivityHandle extends HandlePackage {

    /*
     * Persistent activity. Wraps ActivityData and delegates all access
     * through it.
     */

    // Internal
    private ActivityData activityData;

    // Constructor \\

    public void constructor(ActivityData activityData) {
        this.activityData = activityData;
    }

    // Accessible \\

    public ActivityData getActivityData() {
        return activityData;
    }

    public String getActivityName() {
        return activityData.getActivityName();
    }

    public short getActivityID() {
        return activityData.getActivityID();
    }

    public ActivityPlace getPlace() {
        return activityData.getPlace();
    }

    public AnimationClipHandle getClip() {
        return activityData.getClip();
    }

    public boolean hasClip() {
        return activityData.getClip() != null;
    }

    public boolean isWandering() {
        return activityData.isWandering();
    }
}

package application.bootstrap.entitypipeline.activity;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import engine.root.EngineSetting;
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

    public String getActivityName() {
        return activityData.getActivityName();
    }

    public short getActivityID() {
        return activityData.getActivityID();
    }

    public String getSaying() {
        return activityData.getSaying();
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

    public short getUsesTagID() {
        return activityData.getUsesTagID();
    }

    public ActivityUse getUse() {
        return activityData.getUse();
    }

    public boolean usesPossession() {
        return activityData.getUsesTagID() != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public boolean isAsleep() {
        return activityData.isAsleep();
    }

    public ActivityRepair getRepair() {
        return activityData.getRepair();
    }

    public short[] getMaterialIDs() {
        return activityData.getMaterialIDs();
    }
}

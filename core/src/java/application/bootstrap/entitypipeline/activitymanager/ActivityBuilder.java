package application.bootstrap.entitypipeline.activitymanager;

import java.io.File;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.animationpipeline.animationmanager.AnimationManager;
import application.bootstrap.entitypipeline.activity.ActivityData;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activity.ActivityPlace;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ActivityBuilder extends BuilderPackage {

    /*
     * Parses one activity ARPG file into an ActivityData and wraps it in an
     * ActivityHandle. "place" names where it is kept, "clip" the animation
     * it is kept with (none to stand idle) and "wander" whether the being
     * walks between points about the place instead of keeping still. Every
     * clip is resolved here, so an activity naming an unknown one fails at
     * boot.
     */

    // Internal
    private ActivityManager activityManager;
    private AnimationManager animationManager;

    // Base \\

    @Override
    protected void get() {
        this.activityManager = get(ActivityManager.class);
        this.animationManager = get(AnimationManager.class);
    }

    // Build \\

    ActivityHandle build(File file, String activityName) {

        short activityID = activityManager.registerActivityName(activityName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        String clipName = ArpgUtility.getString(arpg, "clip", EngineSetting.ACTIVITY_CLIP_NONE);
        AnimationClipHandle clip = clipName.equals(EngineSetting.ACTIVITY_CLIP_NONE)
                ? null
                : animationManager.getClipHandleFromClipName(clipName);

        ActivityData activityData = new ActivityData(
                activityName,
                activityID,
                ArpgUtility.toEnum(ArpgUtility.validateString(arpg, "place"), ActivityPlace.class),
                clip,
                ArpgUtility.getBoolean(arpg, "wander", false));

        ActivityHandle activityHandle = create(ActivityHandle.class);
        activityHandle.constructor(activityData);

        return activityHandle;
    }
}

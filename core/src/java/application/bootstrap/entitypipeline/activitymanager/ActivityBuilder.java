package application.bootstrap.entitypipeline.activitymanager;

import java.io.File;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.animationpipeline.animationmanager.AnimationManager;
import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityData;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activity.ActivityPlace;
import application.bootstrap.entitypipeline.activity.ActivityRepair;
import application.bootstrap.entitypipeline.activity.ActivityUse;
import application.bootstrap.entitypipeline.possessionmanager.PossessionManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ActivityBuilder extends BuilderPackage {

    /*
     * Parses one activity ARPG file into an ActivityData and wraps it in an ActivityHandle. "saying" is what a being
     * busy with it says it is doing, "place" names where it is kept, "clip" the animation it is kept with (none to
     * stand idle), "wander" whether the being walks between points about the place instead of keeping still, "uses" the
     * tag of the possession it asks for (none for none) and "use" how it uses one (on it, beside it or in the hand).
     * One kept only while mending a building names the stage of it in "repair" and, where it is only for some, the
     * build "materials" it is for. Every clip and material is resolved here, so an activity naming an unknown one fails
     * at boot.
     */

    // Internal
    private ActivityManager activityManager;
    private AnimationManager animationManager;
    private PossessionManager possessionManager;
    private BuildMaterialManager buildMaterialManager;

    // Internal \\

    @Override
    protected void get() {

        this.activityManager = get(ActivityManager.class);
        this.animationManager = get(AnimationManager.class);
        this.possessionManager = get(PossessionManager.class);
        this.buildMaterialManager = get(BuildMaterialManager.class);
    }

    // Build \\

    ActivityHandle build(File file, String activityName) {

        short activityID = activityManager.registerActivityName(activityName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        String clipName = ArpgUtility.getString(arpg, EntitySetting.ACTIVITY_KEY_CLIP,
                EntitySetting.ACTIVITY_CLIP_NONE);
        AnimationClipHandle animationClipHandle = clipName.equals(EntitySetting.ACTIVITY_CLIP_NONE)
                ? null
                : animationManager.getClipHandleFromClipName(clipName);
        String usesName = ArpgUtility.getString(arpg, EntitySetting.ACTIVITY_KEY_USES,
                EntitySetting.POSSESSION_TAG_NONE);

        ActivityData activityData = new ActivityData(
                activityName,
                activityID,
                ArpgUtility.validateString(arpg, EntitySetting.ACTIVITY_KEY_SAYING),
                ArpgUtility.toEnum(ArpgUtility.validateString(arpg, EntitySetting.ACTIVITY_KEY_PLACE),
                ActivityPlace.class),
                animationClipHandle,
                ArpgUtility.getBoolean(arpg, EntitySetting.ACTIVITY_KEY_WANDER, false),
                usesName.equals(EntitySetting.POSSESSION_TAG_NONE)
                        ? EngineSetting.REGISTRY_RESERVED_ID
                        : possessionManager.registerTagName(usesName),
                ArpgUtility.getEnum(arpg, EntitySetting.ACTIVITY_KEY_USE, ActivityUse.class, ActivityUse.BESIDE),
                ArpgUtility.getBoolean(arpg, EntitySetting.ACTIVITY_KEY_ASLEEP, false),
                ArpgUtility.getEnum(
                        arpg, EntitySetting.ACTIVITY_KEY_REPAIR, ActivityRepair.class, ActivityRepair.NONE),
                ProgressionArpgUtility.parseNames(arpg, EntitySetting.ACTIVITY_KEY_MATERIALS,
                        buildMaterialManager::getMaterialIDFromMaterialName));

        ActivityHandle activityHandle = create(ActivityHandle.class);

        activityHandle.constructor(activityData);

        return activityHandle;
    }
}

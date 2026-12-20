package application.bootstrap.entitypipeline.behaviormanager;

import java.io.File;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.behavior.BehaviorData;
import application.bootstrap.entitypipeline.behavior.BehaviorHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class BehaviorBuilder extends BuilderPackage {

    /*
     * Parses behavior ARPG into a BehaviorData and wraps it in a BehaviorHandle,
     * under the short behavior ID BehaviorManager assigns its name.
     * Bootstrap-only.
     */

    // Internal
    private BehaviorManager behaviorManager;

    // Internal \\

    @Override
    protected void get() {
        this.behaviorManager = get(BehaviorManager.class);
    }

    // Build \\

    BehaviorHandle build(File file, String behaviorName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        short behaviorID = behaviorManager.registerBehaviorName(behaviorName);
        float jumpDuration = arpg.has(EntitySetting.BEHAVIOR_KEY_JUMP_DURATION)
                ? arpg.get(EntitySetting.BEHAVIOR_KEY_JUMP_DURATION).getAsFloat()
                : EntitySetting.DEFAULT_JUMP_DURATION;
        float turnResponsiveness = ArpgUtility.getFloat(
                arpg,
                EntitySetting.BEHAVIOR_KEY_TURN_RESPONSIVENESS,
                EntitySetting.DEFAULT_TURN_RESPONSIVENESS);

        if (turnResponsiveness <= 0f)
            throwException("Behavior \"" + behaviorName + "\" must have a positive \"turn_responsiveness\". File: "
                    + file.getName());

        BehaviorData behaviorData = new BehaviorData(behaviorName, behaviorID, jumpDuration, turnResponsiveness);

        BehaviorHandle behaviorHandle = create(BehaviorHandle.class);

        behaviorHandle.constructor(behaviorData);

        return behaviorHandle;
    }
}
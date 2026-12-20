package editor.bootstrap.transitionpipeline.transitionmanager;

import editor.bootstrap.transitionpipeline.TransitionSetting;
import editor.bootstrap.transitionpipeline.transition.TransitionData;
import editor.bootstrap.transitionpipeline.util.TransitionDirection;
import editor.bootstrap.transitionpipeline.util.TransitionEasing;
import editor.bootstrap.transitionpipeline.util.TransitionKind;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3;

class TransitionBuilder extends BuilderPackage {

    /*
     * Parses one transition's ARPG object into TransitionData, from its file
     * at boot or from the Info Panel's live copy while it is edited. Every
     * field is optional: an empty or missing display name falls back to the
     * transition's name, the kind to a dissolve, the direction to the left,
     * the colour to black, the easing to even, and each number to its default,
     * held to its range.
     */

    // Internal
    private TransitionManager transitionManager;

    // Internal \\

    @Override
    protected void get() {
        this.transitionManager = get(TransitionManager.class);
    }

    // Build \\

    TransitionData build(String transitionName, ArpgObjectStruct transitionArpg) {

        String displayName = ArpgUtility.getString(transitionArpg, TransitionSetting.TRANSITION_KEY_DISPLAY_NAME, "");

        return new TransitionData(
                transitionName,
                transitionManager.registerTransitionName(transitionName),
                displayName.isEmpty() ? transitionName : displayName,
                ArpgUtility
                .getEnum(transitionArpg, TransitionSetting.TRANSITION_KEY_KIND, TransitionKind.class,
                TransitionKind.DISSOLVE),
                ArpgUtility
                .getEnum(transitionArpg, TransitionSetting.TRANSITION_KEY_DIRECTION, TransitionDirection.class,
                TransitionDirection.LEFT),
                parseColor(transitionArpg),
                Math
                .clamp(ArpgUtility
                .getFloat(transitionArpg, TransitionSetting.TRANSITION_KEY_SOFTNESS,
                TransitionSetting.TRANSITION_DEFAULT_SOFTNESS),
                        0f, 1f),
                ArpgUtility
                .getEnum(transitionArpg, TransitionSetting.TRANSITION_KEY_EASING, TransitionEasing.class,
                TransitionEasing.LINEAR),
                Math
                .clamp(ArpgUtility
                .getFloat(transitionArpg, TransitionSetting.TRANSITION_KEY_SECONDS,
                TransitionSetting.TRANSITION_DEFAULT_SECONDS),
                        TransitionSetting.TRANSITION_MIN_SECONDS, TransitionSetting.TRANSITION_MAX_SECONDS));
    }

    private Vector3 parseColor(ArpgObjectStruct transitionArpg) {

        if (!ArpgUtility.hasArray(transitionArpg, TransitionSetting.TRANSITION_KEY_COLOR))
            return new Vector3(0f, 0f, 0f);

        ArpgArrayStruct colorArpg =
                ArpgUtility
                .validateArray(transitionArpg, TransitionSetting.TRANSITION_KEY_COLOR,
                EngineSetting.COLOR_RGB_CHANNEL_COUNT);

        return new Vector3(
                Math.clamp(colorArpg.get(EngineSetting.RGBA_RED_OFFSET).getAsFloat(), 0f, 1f),
                Math.clamp(colorArpg.get(EngineSetting.RGBA_GREEN_OFFSET).getAsFloat(), 0f, 1f),
                Math.clamp(colorArpg.get(EngineSetting.RGBA_BLUE_OFFSET).getAsFloat(), 0f, 1f));
    }
}

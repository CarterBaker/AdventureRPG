package editor.bootstrap.propertiespipeline.util;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class SliderUtility extends EngineUtility {

    /*
     * Stateless arithmetic every editor slider shares: the share of its track
     * a window position lies at, the step of the track nearest a share, the
     * share a step stands for, and the knob moved onto a step. Knob positions
     * are laid out once for every step, so a drag allocates nothing.
     */

    // Knob
    private static final DimensionVector2Struct[] KNOB_POSITIONS = createKnobPositions();

    private static DimensionVector2Struct[] createKnobPositions() {

        DimensionVector2Struct[] positions = new DimensionVector2Struct[PropertiesSetting.SLIDER_STEPS + 1];

        for (int i = 0; i < positions.length; i++)
            positions[i] = new DimensionVector2Struct(
                    DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX * i / PropertiesSetting.SLIDER_STEPS),
                    DimensionValueStruct.ofAbsolute(0f));

        return positions;
    }

    // Track \\

    public static float resolveFraction(float pointerX, ElementInstance elementInstance) {
        return Math.clamp((pointerX - elementInstance.getComputedLeft()) / elementInstance.getComputedW(), 0f, 1f);
    }

    public static int resolveStep(float fraction) {
        return Math.round(Math.clamp(fraction, 0f, 1f) * PropertiesSetting.SLIDER_STEPS);
    }

    public static float toFraction(int step) {
        return step / (float) PropertiesSetting.SLIDER_STEPS;
    }

    // Knob \\

    public static void placeKnob(ElementInstance elementInstance, String knobID, int step) {

        ElementInstance knobElementInstance = elementInstance.findChildById(knobID);

        if (knobElementInstance != null)
            knobElementInstance.setPositionOverride(
                    KNOB_POSITIONS[Math.clamp(step, 0, PropertiesSetting.SLIDER_STEPS)]);
    }
}

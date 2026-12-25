package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.MenuSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class PositionStepsStruct extends StructPackage {

    /*
     * Every place an element that follows something through a window can take,
     * made once so moving it allocates nothing: the window cut into
     * POSITION_STEPS across and as many up. Two elements, one inside the
     * other, each filling the window, take the step across and the step up.
     */

    // Steps
    private final DimensionVector2Struct[] acrossSteps;
    private final DimensionVector2Struct[] upSteps;

    // Constructor \\

    public PositionStepsStruct() {

        int steps = MenuSetting.POSITION_STEPS;
        DimensionValueStruct noneDimensionValueStruct = DimensionValueStruct.ofAbsolute(0f);

        // Steps
        this.acrossSteps = new DimensionVector2Struct[steps + 1];
        this.upSteps = new DimensionVector2Struct[steps + 1];

        for (int step = 0; step <= steps; step++) {

            DimensionValueStruct shareDimensionValueStruct =
                    DimensionValueStruct.ofPercent(step * EngineSetting.PERCENT_MAX / steps);

            acrossSteps[step] = new DimensionVector2Struct(shareDimensionValueStruct, noneDimensionValueStruct);
            upSteps[step] = new DimensionVector2Struct(noneDimensionValueStruct, shareDimensionValueStruct);
        }
    }

    // Place \\

    public void place(
            ElementInstance acrossElementInstance,
            ElementInstance upElementInstance,
            float acrossShare,
            float upShare) {

        acrossElementInstance.setPositionOverride(acrossSteps[resolveStep(acrossShare)]);
        upElementInstance.setPositionOverride(upSteps[resolveStep(upShare)]);
    }

    private int resolveStep(float share) {
        return Math.clamp(Math.round(share * MenuSetting.POSITION_STEPS), 0, MenuSetting.POSITION_STEPS);
    }
}

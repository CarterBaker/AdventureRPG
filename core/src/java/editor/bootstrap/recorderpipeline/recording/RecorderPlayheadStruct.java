package editor.bootstrap.recorderpipeline.recording;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class RecorderPlayheadStruct extends StructPackage {

    /*
     * The playhead line across one Recorder tab's strips or graph: hidden
     * while the playhead lies out of view, and moved only when it reaches
     * another of the view's steps, so a playhead standing still touches
     * nothing.
     */

    // Internal
    private final ElementInstance elementInstance;
    private final DimensionVector2Struct dimensionVector2Struct;
    private final DimensionVector2Struct hiddenSizeDimensionVector2Struct;

    // State
    private boolean shown;
    private int shownStep;

    // Constructor \\

    public RecorderPlayheadStruct(ElementInstance elementInstance) {

        // Internal
        this.elementInstance = elementInstance;
        this.dimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(RecorderSetting.PLAYHEAD_WIDTH_PIXELS),
                DimensionValueStruct.ofPercent(RecorderSetting.TIMELINE_PERCENT));
        this.hiddenSizeDimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(0f),
                DimensionValueStruct.ofAbsolute(0f));

        // State
        this.shown = true;
        this.shownStep = EngineSetting.INDEX_NOT_FOUND;
    }

    // Update \\

    public void place(boolean inView, int step, DimensionVector2Struct positionDimensionVector2Struct) {

        if (inView != shown) {
            this.shown = inView;
            this.shownStep = EngineSetting.INDEX_NOT_FOUND;
            elementInstance.setSizeOverride(inView ? dimensionVector2Struct : hiddenSizeDimensionVector2Struct);
        }

        if (!inView || step == shownStep)
            return;

        this.shownStep = step;
        elementInstance.setPositionOverride(positionDimensionVector2Struct);
    }

    public void forget() {
        this.shownStep = EngineSetting.INDEX_NOT_FOUND;
    }
}

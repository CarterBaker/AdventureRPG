package application.bootstrap.shaderpipeline.sprite;

import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import engine.root.DataPackage;

public class SpriteData extends DataPackage {

    /*
     * Complete sprite record. Identity and GPU texture handle are shared
     * references — never cloned. ModelInstance and sliceData are per-instance
     * state — populated on clone. sliceData is null on a SpriteHandle.
     * stretch selects how a sliced center fills the element: scaled when true,
     * tiled when false.
     */

    // Identity
    private final String name;
    private final int gpuHandle;
    private final int width;
    private final int height;
    private final float borderLeft;
    private final float borderBottom;
    private final float borderRight;
    private final float borderTop;
    private final boolean stretch;

    // Per Instance State
    private final ModelInstance modelInstance;
    private final UBOInstance uboInstance;

    // Constructor — handle \\

    public SpriteData(
            String name,
            int gpuHandle,
            int width,
            int height,
            float borderLeft,
            float borderBottom,
            float borderRight,
            float borderTop,
            boolean stretch,
            ModelInstance modelInstance) {

        this.name = name;
        this.gpuHandle = gpuHandle;
        this.width = width;
        this.height = height;
        this.borderLeft = borderLeft;
        this.borderBottom = borderBottom;
        this.borderRight = borderRight;
        this.borderTop = borderTop;
        this.stretch = stretch;
        this.modelInstance = modelInstance;
        this.uboInstance = null;
    }

    // Constructor — instance \\

    public SpriteData(SpriteData spriteData, ModelInstance modelInstance, UBOInstance uboInstance) {

        this.name = spriteData.name;
        this.gpuHandle = spriteData.gpuHandle;
        this.width = spriteData.width;
        this.height = spriteData.height;
        this.borderLeft = spriteData.borderLeft;
        this.borderBottom = spriteData.borderBottom;
        this.borderRight = spriteData.borderRight;
        this.borderTop = spriteData.borderTop;
        this.stretch = spriteData.stretch;
        this.modelInstance = modelInstance;
        this.uboInstance = uboInstance;
    }

    // Accessible \\

    public String getName() {
        return name;
    }

    public int getGpuHandle() {
        return gpuHandle;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public float getBorderLeft() {
        return borderLeft;
    }

    public float getBorderBottom() {
        return borderBottom;
    }

    public float getBorderRight() {
        return borderRight;
    }

    public float getBorderTop() {
        return borderTop;
    }

    public boolean isStretch() {
        return stretch;
    }

    public ModelInstance getModelInstance() {
        return modelInstance;
    }

    public UBOInstance getSliceData() {
        return uboInstance;
    }

    public boolean hasSlice() {
        return borderLeft != 0 || borderBottom != 0
                || borderRight != 0 || borderTop != 0;
    }
}
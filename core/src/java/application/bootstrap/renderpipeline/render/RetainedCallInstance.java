package application.bootstrap.renderpipeline.render;

import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import engine.root.InstancePackage;

public class RetainedCallInstance extends InstancePackage {

    /*
     * One static draw handed out by RenderManager and held by its owner for as long as the model stands. It binds
     * on its first push to a batch kept in sorted order in its window's queue, and takes its own render call with
     * the material's uniforms and UBOs snapshotted then, so a frame that shows it only appends that call to its
     * batch. It binds again when pushed to another window, target or depth, or when its model carries another
     * material, and snapshots again when its material's UBO revision has moved. Uniform values are read at draw
     * time, so setting them needs no refresh.
     */

    // Internal
    private ModelInstance modelInstance;
    private RenderCallStruct renderCallStruct;

    // Binding
    private RenderQueueHandle boundRenderQueueHandle;
    private FBOInstance boundFBOInstance;
    private int boundDepth;
    private RetainedTargetStruct retainedTargetStruct;
    private RenderBatchStruct renderBatchStruct;
    private int snapshotUBORevision;

    // Constructor \\

    public void constructor(ModelInstance modelInstance) {

        // Internal
        this.modelInstance = modelInstance;
        this.renderCallStruct = new RenderCallStruct();
    }

    // Binding \\

    public boolean isBoundTo(RenderQueueHandle renderQueueHandle, FBOInstance fboInstance, int depth) {
        return boundRenderQueueHandle == renderQueueHandle
                && boundFBOInstance == fboInstance
                && boundDepth == depth
                && renderCallStruct.getMaterialInstance() == modelInstance.getMaterial();
    }

    public void bind(
            RenderQueueHandle renderQueueHandle,
            FBOInstance fboInstance,
            int depth,
            RetainedTargetStruct retainedTargetStruct,
            RenderBatchStruct renderBatchStruct) {

        this.boundRenderQueueHandle = renderQueueHandle;
        this.boundFBOInstance = fboInstance;
        this.boundDepth = depth;
        this.retainedTargetStruct = retainedTargetStruct;
        this.renderBatchStruct = renderBatchStruct;
        snapshot();
    }

    public void unbind() {

        if (boundRenderQueueHandle == null)
            return;

        boundRenderQueueHandle.releaseRetainedTarget(boundFBOInstance, retainedTargetStruct);
        this.boundRenderQueueHandle = null;
        this.boundFBOInstance = null;
        this.retainedTargetStruct = null;
        this.renderBatchStruct = null;
    }

    public void refreshSnapshot() {
        if (snapshotUBORevision != modelInstance.getMaterial().getUBORevision())
            snapshot();
    }

    private void snapshot() {

        renderCallStruct.init(modelInstance, null);
        this.snapshotUBORevision = modelInstance.getMaterial().getUBORevision();
    }

    // Accessible \\

    public ModelInstance getModelInstance() {
        return modelInstance;
    }

    public RenderCallStruct getRenderCallStruct() {
        return renderCallStruct;
    }

    public RetainedTargetStruct getRetainedTarget() {
        return retainedTargetStruct;
    }

    public RenderBatchStruct getRenderBatch() {
        return renderBatchStruct;
    }
}

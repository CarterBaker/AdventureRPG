package application.bootstrap.renderpipeline.render;

import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBufferInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.StructPackage;

public class SkinnedBatchStruct extends StructPackage {

    /*
     * Pairs one SkinnedBufferInstance with the MaterialInstance every
     * instance inside it draws with this frame. Pooled by RenderQueueHandle
     * and reset the first time a given (mesh, material) combination is pushed
     * in a frame, then returned to the pool at rewindFrame(). Source UBOs are
     * cached against the MaterialHandle's shared map they come from, same as
     * RenderBatchStruct.
     */

    // Internal
    private SkinnedBufferInstance skinnedBufferInstance;
    private MaterialInstance materialInstance;

    // Cache

    // Constructor \\

    public void reset(SkinnedBufferInstance skinnedBufferInstance, MaterialInstance materialInstance) {

        this.skinnedBufferInstance = skinnedBufferInstance;
        this.materialInstance = materialInstance;
    }

    // Accessible \\

    public SkinnedBufferInstance getSkinnedBuffer() {
        return skinnedBufferInstance;
    }

    public MaterialInstance getMaterial() {
        return materialInstance;
    }

}
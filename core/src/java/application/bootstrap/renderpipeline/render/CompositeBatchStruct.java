package application.bootstrap.renderpipeline.render;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CompositeBatchStruct extends StructPackage {

    /*
     * Groups all CompositeBufferInstances sharing the same material for one
     * draw pass. The MaterialInstance drives shader and UBO binding; each
     * buffer keeps the material instance it was submitted with, whose own
     * uniforms (a label's color, for one) are pushed before that buffer
     * draws, and the mask it is clipped to, if any. Pooled per material by
     * RenderQueueHandle and reset with the first material submitted each
     * frame. Source UBOs are cached against the MaterialHandle's shared map
     * they come from. Cleared after every draw flush.
     */

    // Internal
    private MaterialInstance materialInstance;
    private final ObjectArrayList<CompositeBufferInstance> buffers;
    private final ObjectArrayList<MaterialInstance> bufferMaterials;
    private final ObjectArrayList<MaskStruct> bufferMasks;

    // Cache

    // Constructor \\

    public CompositeBatchStruct() {

        this.buffers = new ObjectArrayList<>();
        this.bufferMaterials = new ObjectArrayList<>();
        this.bufferMasks = new ObjectArrayList<>();
    }

    public void reset(MaterialInstance materialInstance) {

        this.materialInstance = materialInstance;
        clear();
    }

    // Management \\

    public void add(
            CompositeBufferInstance compositeBufferInstance,
            MaterialInstance bufferMaterialInstance,
            MaskStruct bufferMaskStruct) {

        buffers.add(compositeBufferInstance);
        bufferMaterials.add(bufferMaterialInstance);
        bufferMasks.add(bufferMaskStruct);
    }

    public void clear() {

        buffers.clear();
        bufferMaterials.clear();
        bufferMasks.clear();
    }

    public boolean isEmpty() {
        return buffers.isEmpty();
    }

    // Accessible \\

    public MaterialInstance getMaterial() {
        return materialInstance;
    }

    public ObjectArrayList<CompositeBufferInstance> getBuffers() {
        return buffers;
    }

    public ObjectArrayList<MaterialInstance> getBufferMaterials() {
        return bufferMaterials;
    }

    public ObjectArrayList<MaskStruct> getBufferMasks() {
        return bufferMasks;
    }

}
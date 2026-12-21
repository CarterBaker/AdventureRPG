package application.bootstrap.worldpipeline.worlditem;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.InstancePackage;

public class WorldItemCompositeInstance extends InstancePackage {

    /*
     * Pairs a cloned MaterialInstance with a CompositeBufferInstance for a single
     * item definition. One instance per distinct item type, owned by
     * WorldItemRenderSystem. Render concern only — lives in worlditemrendersystem,
     * not worlditem.
     */

    // Material
    private MaterialInstance materialInstance;
    private CompositeBufferInstance compositeBufferInstance;

    // Constructor \\

    public void constructor(MaterialInstance materialInstance, CompositeBufferInstance compositeBufferInstance) {

        this.materialInstance = materialInstance;
        this.compositeBufferInstance = compositeBufferInstance;
    }

    // Accessible \\

    public MaterialInstance getMaterial() {
        return materialInstance;
    }

    public CompositeBufferInstance getCompositeBuffer() {
        return compositeBufferInstance;
    }
}
package application.bootstrap.renderpipeline.render;

import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RenderBatchStruct extends StructPackage {

    /*
     * Groups render calls sharing the same material within one depth layer.
     * Pooled per material by RenderQueueHandle and reset with the first
     * material pushed into it each frame. Source UBOs are cached against the
     * MaterialHandle's shared map they come from, so a batch reused for the
     * same material never rebuilds them. The render call list is cleared after
     * every draw flush.
     */

    // Internal
    private MaterialInstance materialInstance;
    private final ObjectArrayList<RenderCallStruct> renderCalls;

    // Cache

    // Constructor \\

    public RenderBatchStruct() {
        this.renderCalls = new ObjectArrayList<>();
    }

    public void reset(MaterialInstance materialInstance) {

        this.materialInstance = materialInstance;
        this.renderCalls.clear();
    }

    // Management \\

    public void addRenderCall(RenderCallStruct renderCallStruct) {
        renderCalls.add(renderCallStruct);
    }

    public void clear() {
        renderCalls.clear();
    }

    public boolean isEmpty() {
        return renderCalls.isEmpty();
    }

    // Accessible \\

    public MaterialInstance getRepresentativeMaterial() {
        return materialInstance;
    }

    public ObjectArrayList<RenderCallStruct> getRenderCalls() {
        return renderCalls;
    }
}

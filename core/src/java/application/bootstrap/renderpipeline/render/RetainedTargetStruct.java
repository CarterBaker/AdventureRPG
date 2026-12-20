package application.bootstrap.renderpipeline.render;

import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RetainedTargetStruct extends StructPackage {

    /*
     * The retained draws of one window's queue into one target FBO, kept sorted by depth band and, inside each band,
     * by material ID. A batch is made the first time a call registers into its band and material and stays for the
     * queue's lifetime, so a frame only appends the calls it shows to batches already in order. The target counts
     * the calls bound to it and is dropped from its queue when the last one leaves. The queued flag marks the frame
     * its FBO was put on the queue's target list, so each push costs no search.
     */

    // Batches
    private final Int2ObjectOpenHashMap<Int2ObjectOpenHashMap<RenderBatchStruct>> depth2MaterialBatches;
    private final IntArrayList depthOrder;
    private final ObjectArrayList<ObjectArrayList<RenderBatchStruct>> depthBatchLists;

    // State
    private int boundCallCount;
    private boolean queued;

    // Constructor \\

    public RetainedTargetStruct() {

        // Batches
        this.depth2MaterialBatches = new Int2ObjectOpenHashMap<>();
        this.depthOrder = new IntArrayList();
        this.depthBatchLists = new ObjectArrayList<>();
    }

    // Batches \\

    public RenderBatchStruct resolveBatch(int depth, MaterialInstance materialInstance) {

        Int2ObjectOpenHashMap<RenderBatchStruct> materialBatches = depth2MaterialBatches.get(depth);

        if (materialBatches == null) {
            materialBatches = new Int2ObjectOpenHashMap<>();
            depth2MaterialBatches.put(depth, materialBatches);
            insertDepth(depth);
        }

        int materialID = materialInstance.getMaterialID();
        RenderBatchStruct renderBatchStruct = materialBatches.get(materialID);

        if (renderBatchStruct != null)
            return renderBatchStruct;

        renderBatchStruct = new RenderBatchStruct();
        renderBatchStruct.reset(materialInstance);
        materialBatches.put(materialID, renderBatchStruct);
        insertBatch(depthBatchLists.get(depthOrder.indexOf(depth)), renderBatchStruct, materialID);

        return renderBatchStruct;
    }

    private void insertDepth(int depth) {

        int index = 0;

        while (index < depthOrder.size() && depthOrder.getInt(index) < depth)
            index++;

        depthOrder.add(index, depth);
        depthBatchLists.add(index, new ObjectArrayList<>());
    }

    private void insertBatch(
            ObjectArrayList<RenderBatchStruct> renderBatches,
            RenderBatchStruct renderBatchStruct,
            int materialID) {

        int index = 0;

        while (index < renderBatches.size()
                && renderBatches.get(index).getRepresentativeMaterial().getMaterialID() < materialID)
            index++;

        renderBatches.add(index, renderBatchStruct);
    }

    // State \\

    public void addBoundCall() {
        boundCallCount++;
    }

    public boolean removeBoundCall() {
        return --boundCallCount == 0;
    }

    // Accessible \\

    public IntArrayList getDepthOrder() {
        return depthOrder;
    }

    public ObjectArrayList<RenderBatchStruct> getDepthBatchList(int depthIndex) {
        return depthBatchLists.get(depthIndex);
    }

    public boolean isQueued() {
        return queued;
    }

    public void setQueued(boolean queued) {
        this.queued = queued;
    }
}

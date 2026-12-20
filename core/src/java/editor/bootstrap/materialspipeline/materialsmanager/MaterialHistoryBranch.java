package editor.bootstrap.materialspipeline.materialsmanager;

import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.materialspipeline.materials.MaterialDocumentInstance;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class MaterialHistoryBranch extends BranchPackage {

    /*
     * The undo history of the open material: each edit keeps a copy of the
     * material as it stood before it, oldest first, so Undo puts the last one
     * back and Redo takes it again. Steps of one row in a row, a slider
     * dragged or a step button held, are one edit, as a painting tool's
     * slider undoes at once; any other edit starts a new one. Opening,
     * reverting or deleting a material clears it.
     */

    // History
    private ObjectArrayList<MaterialDocumentInstance> undoSteps;
    private ObjectArrayList<MaterialDocumentInstance> redoSteps;

    // Merge
    private String mergeKey;

    // Internal \\

    @Override
    protected void create() {

        // History
        this.undoSteps = new ObjectArrayList<>();
        this.redoSteps = new ObjectArrayList<>();
    }

    // Record \\

    void record(MaterialDocumentInstance materialDocumentInstance, String rowKey) {

        if (rowKey != null && rowKey.equals(mergeKey))
            return;

        undoSteps.add(materialDocumentInstance.copy());
        redoSteps.clear();
        this.mergeKey = rowKey;

        while (undoSteps.size() > MaterialsSetting.MATERIALS_HISTORY_MAX_STEPS)
            undoSteps.remove(0);
    }

    // History \\

    boolean undo(MaterialDocumentInstance materialDocumentInstance) {
        return step(materialDocumentInstance, undoSteps, redoSteps);
    }

    boolean redo(MaterialDocumentInstance materialDocumentInstance) {
        return step(materialDocumentInstance, redoSteps, undoSteps);
    }

    private boolean step(
            MaterialDocumentInstance materialDocumentInstance,
            ObjectArrayList<MaterialDocumentInstance> from,
            ObjectArrayList<MaterialDocumentInstance> to) {

        if (from.isEmpty())
            return false;

        to.add(materialDocumentInstance.copy());
        materialDocumentInstance.copyFrom(from.pop());
        this.mergeKey = null;

        return true;
    }

    void clear() {

        undoSteps.clear();
        redoSteps.clear();
        this.mergeKey = null;
    }
}

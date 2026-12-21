package editor.bootstrap.itemeditorpipeline.itemdocument;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import editor.bootstrap.itemeditorpipeline.itementry.ItemEntryStruct;
import engine.root.InstancePackage;

public class ItemDocumentInstance extends InstancePackage {

    /*
     * One item open in the editor: a game item's mesh, with the item that
     * last opened it, or a workspace item by its name in the workspace's
     * Items folder; the model being edited; and the selected part. The
     * revision moves on every model change so viewports know when to
     * rebuild; dirty marks changes not yet saved.
     */

    // Identity
    private ItemEntryStruct itemEntryStruct;
    private String workspaceName;

    // Model
    private SubVoxelModelStruct subVoxelModelStruct;

    // Selection
    private int selectedPartIndex;

    // State
    private boolean dirty;
    private int revision;

    // Constructor \\

    public void constructor(ItemEntryStruct itemEntryStruct, SubVoxelModelStruct subVoxelModelStruct, boolean dirty) {

        // Identity
        this.itemEntryStruct = itemEntryStruct;

        // Model
        this.subVoxelModelStruct = subVoxelModelStruct;

        // State
        this.dirty = dirty;
    }

    public void constructWorkspace(String workspaceName, SubVoxelModelStruct subVoxelModelStruct) {

        // Identity
        this.workspaceName = workspaceName;

        // Model
        this.subVoxelModelStruct = subVoxelModelStruct;
    }

    // Management \\

    public void setEntry(ItemEntryStruct itemEntryStruct) {
        this.itemEntryStruct = itemEntryStruct;
    }

    public void markEdited() {

        this.dirty = true;
        this.revision++;
    }

    public void markClean() {
        this.dirty = false;
    }

    public void replaceModel(SubVoxelModelStruct subVoxelModelStruct) {

        this.subVoxelModelStruct = subVoxelModelStruct;
        this.selectedPartIndex = Math.max(0, Math.min(selectedPartIndex, subVoxelModelStruct.getPartCount() - 1));
        this.revision++;
    }

    public void selectPart(int partIndex) {

        if (!subVoxelModelStruct.hasPart(partIndex))
            throwException("Item '" + getItemName() + "' has no part at index " + partIndex + ".");

        this.selectedPartIndex = partIndex;
    }

    // Accessible \\

    public ItemEntryStruct getEntry() {
        return itemEntryStruct;
    }

    public String getItemName() {
        return itemEntryStruct != null ? itemEntryStruct.getItemName() : workspaceName;
    }

    public String getLocalName() {
        return itemEntryStruct != null ? itemEntryStruct.getLocalName() : workspaceName;
    }

    public boolean isWorkspace() {
        return workspaceName != null;
    }

    public String getWorkspaceName() {
        return workspaceName;
    }

    public SubVoxelModelStruct getModel() {
        return subVoxelModelStruct;
    }

    public int getSelectedPartIndex() {
        return selectedPartIndex;
    }

    public boolean isDirty() {
        return dirty;
    }

    public int getRevision() {
        return revision;
    }
}

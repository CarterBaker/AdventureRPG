package editor.bootstrap.itemeditorpipeline.itemeditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelHitStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelPartStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import editor.bootstrap.itemeditorpipeline.itemdocument.ItemDocumentInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class ItemEditBranch extends BranchPackage {

    /*
     * Performs every change to an item's model, its cubes, its walls and its
     * parts. An edit that would push the item past the mesh vertex limit is
     * undone whole and refused, so a saved item can always be loaded by the
     * game. Cubes change as the list of cells a stamp or a fill reached,
     * each moved into one part or emptied; a wall is placed or taken away on
     * its own. Every part is drawn in its one material, the material dropped
     * on it; a new part takes the material chosen in the Materials tab and a
     * name no part holds yet. Pick selects the part the struck cube or wall
     * belongs to.
     */

    // Internal
    private ItemEditorManager itemEditorManager;
    private SubVoxelManager subVoxelManager;

    // Scratch
    private IntArrayList previousParts;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.previousParts = new IntArrayList();
    }

    @Override
    protected void get() {

        this.itemEditorManager = get(ItemEditorManager.class);
        this.subVoxelManager = get(SubVoxelManager.class);
    }

    // Cells \\

    boolean editCells(ItemDocumentInstance itemDocumentInstance, IntArrayList cells, int partIndex) {

        if (cells.isEmpty())
            return false;

        SubVoxelModelStruct subVoxelModelStruct = itemDocumentInstance.getModel();

        previousParts.clear();

        for (int i = 0; i < cells.size(); i++) {
            previousParts.add(subVoxelModelStruct.getCellPartAt(cells.getInt(i)));
            subVoxelModelStruct.setCellPartAt(cells.getInt(i), partIndex);
        }

        if (!subVoxelManager.fitsMeshLimit(subVoxelModelStruct)) {

            for (int i = 0; i < cells.size(); i++)
                subVoxelModelStruct.setCellPartAt(cells.getInt(i), previousParts.getInt(i));

            return refuseEdit();
        }

        return acceptEdit(itemDocumentInstance);
    }

    // Walls \\

    void placeWall(ItemDocumentInstance itemDocumentInstance, SubVoxelHitStruct subVoxelHitStruct) {

        if (!subVoxelHitStruct.hasWallPlacement())
            return;

        editWall(
                itemDocumentInstance, subVoxelHitStruct.getWallPlaceAxis(), subVoxelHitStruct.getWallPlaceX(),
                subVoxelHitStruct.getWallPlaceY(), subVoxelHitStruct.getWallPlaceZ(),
                itemDocumentInstance.getSelectedPartIndex());
    }

    void eraseWall(ItemDocumentInstance itemDocumentInstance, SubVoxelHitStruct subVoxelHitStruct) {

        if (!subVoxelHitStruct.hasTarget() || !subVoxelHitStruct.isTargetWall())
            return;

        editWall(
                itemDocumentInstance, subVoxelHitStruct.getTargetAxis(), subVoxelHitStruct.getTargetX(),
                subVoxelHitStruct.getTargetY(), subVoxelHitStruct.getTargetZ(), EngineSetting.INDEX_NOT_FOUND);
    }

    boolean editWall(ItemDocumentInstance itemDocumentInstance, int axis, int x, int y, int z, int partIndex) {

        SubVoxelModelStruct subVoxelModelStruct = itemDocumentInstance.getModel();
        int previousPart = subVoxelModelStruct.getWallPart(axis, x, y, z);

        if (previousPart == partIndex)
            return false;

        writeWall(subVoxelModelStruct, axis, x, y, z, partIndex);

        if (!subVoxelManager.fitsMeshLimit(subVoxelModelStruct)) {
            writeWall(subVoxelModelStruct, axis, x, y, z, previousPart);
            return refuseEdit();
        }

        return acceptEdit(itemDocumentInstance);
    }

    private void writeWall(SubVoxelModelStruct subVoxelModelStruct, int axis, int x, int y, int z, int partIndex) {
        if (partIndex == EngineSetting.INDEX_NOT_FOUND)
            subVoxelModelStruct.clearWall(axis, x, y, z);
        else
            subVoxelModelStruct.setWall(axis, x, y, z, partIndex);
    }

    // Pick \\

    void pick(ItemDocumentInstance itemDocumentInstance, SubVoxelHitStruct subVoxelHitStruct) {

        if (!subVoxelHitStruct.hasTarget())
            return;

        SubVoxelModelStruct subVoxelModelStruct = itemDocumentInstance.getModel();

        itemEditorManager.selectPart(
                subVoxelHitStruct.isTargetWall()
                        ? subVoxelModelStruct.getWallPart(
                                subVoxelHitStruct.getTargetAxis(), subVoxelHitStruct.getTargetX(),
                                subVoxelHitStruct.getTargetY(), subVoxelHitStruct.getTargetZ())
                        : subVoxelModelStruct.getCellPart(
                                subVoxelHitStruct.getTargetX(), subVoxelHitStruct.getTargetY(),
                                subVoxelHitStruct.getTargetZ()));
    }

    // Edits \\

    private boolean acceptEdit(ItemDocumentInstance itemDocumentInstance) {

        itemDocumentInstance.markEdited();
        itemEditorManager.notifyChanged();

        return true;
    }

    private boolean refuseEdit() {

        itemEditorManager.setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_MESH_LIMIT);

        return false;
    }

    // Parts \\

    void addPart(ItemDocumentInstance itemDocumentInstance, String materialName) {

        SubVoxelModelStruct subVoxelModelStruct = itemDocumentInstance.getModel();

        if (subVoxelModelStruct.getPartCount() >= GeometrySetting.SUB_VOXEL_MAX_PARTS) {
            itemEditorManager.setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_PART_LIMIT);
            return;
        }

        int number = subVoxelModelStruct.getPartCount() + 1;

        while (hasPartNamed(subVoxelModelStruct, ItemEditorSetting.ITEM_EDITOR_PART_NAME_PREFIX + number))
            number++;

        int partIndex = subVoxelModelStruct.addPart(
                new SubVoxelPartStruct(ItemEditorSetting.ITEM_EDITOR_PART_NAME_PREFIX + number, materialName));

        itemDocumentInstance.selectPart(partIndex);
        itemDocumentInstance.markEdited();
        itemEditorManager.notifyChanged();
    }

    void removeSelectedPart(ItemDocumentInstance itemDocumentInstance) {

        if (itemDocumentInstance.getModel().getPartCount() <= 1) {
            itemEditorManager.setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_LAST_PART);
            return;
        }

        SubVoxelModelStruct subVoxelModelStruct = new SubVoxelModelStruct(itemDocumentInstance.getModel());

        subVoxelModelStruct.removePart(itemDocumentInstance.getSelectedPartIndex());

        if (!subVoxelManager.fitsMeshLimit(subVoxelModelStruct)) {
            itemEditorManager.setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_MESH_LIMIT);
            return;
        }

        itemDocumentInstance.replaceModel(subVoxelModelStruct);
        itemDocumentInstance.markEdited();
        itemEditorManager.notifyChanged();
    }

    void renameSelectedPart(ItemDocumentInstance itemDocumentInstance, String partName) {

        itemDocumentInstance.getModel().getPart(itemDocumentInstance.getSelectedPartIndex()).setPartName(partName);
        itemDocumentInstance.markEdited();
        itemEditorManager.setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_RENAMED + partName);
    }

    void setPartMaterial(ItemDocumentInstance itemDocumentInstance, int partIndex, String materialName) {

        SubVoxelPartStruct subVoxelPartStruct = itemDocumentInstance.getModel().getPart(partIndex);

        if (subVoxelPartStruct.getTextureName().equals(materialName))
            return;

        subVoxelPartStruct.setTextureName(materialName);
        itemDocumentInstance.markEdited();
        itemEditorManager.setStatusMessage(
                ItemEditorSetting.ITEM_EDITOR_MESSAGE_MATERIAL + subVoxelPartStruct.getPartName()
                        + ItemEditorSetting.ITEM_EDITOR_MATERIAL_TO + materialName);
    }

    // Utility \\

    static boolean hasPartNamed(SubVoxelModelStruct subVoxelModelStruct, String partName) {

        for (int i = 0; i < subVoxelModelStruct.getPartCount(); i++)
            if (subVoxelModelStruct.getPart(i).getPartName().equals(partName))
                return true;

        return false;
    }
}

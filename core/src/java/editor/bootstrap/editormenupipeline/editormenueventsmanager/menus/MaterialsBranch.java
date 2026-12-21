package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import java.io.File;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.imageeditorpipeline.imageeditormanager.ImageEditorManager;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialsManager;
import engine.root.BranchPackage;

public class MaterialsBranch extends BranchPackage {

    /*
     * Menu event handlers for the Materials and Material Viewer tabs.
     * Pressing a texture's row chooses it for every window that lays one and
     * picks it up, to be dropped on whichever window takes materials it is
     * let go over; pressing the open material's row chooses it. The File
     * menu makes, opens, saves, reverts, deletes, exports and imports the
     * material of the workspace, the Edit menu undoes and redoes its edits,
     * and the Properties tab's rows step, cycle, take typed values and choose a
     * map's image in the system's file dialog. Rows hand back the name or key
     * they show.
     */

    // Internal
    private MaterialsManager materialsManager;
    private ImageEditorManager imageEditorManager;
    private NameDialogBranch nameDialogBranch;

    // Internal \\

    @Override
    protected void get() {

        this.materialsManager = get(MaterialsManager.class);
        this.imageEditorManager = get(ImageEditorManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
    }

    // Materials \\

    public void dragMaterial(String materialName) {
        materialsManager.dragMaterial(materialName);
    }

    public void chooseDocument() {
        materialsManager.chooseDocument();
    }

    // Files \\

    public void newMaterial(WindowInstance windowInstance) {
        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_NEW_MATERIAL,
                materialsManager::isMaterialNameAvailable,
                materialsManager::newMaterial);
    }

    public void openMaterial() {

        File file = WorkspaceUtility.chooseFile(
                EditorMenuSetting.WORKSPACE_DIALOG_OPEN_MATERIAL,
                materialsManager.getMaterialFolder(),
                EditorMenuSetting.WORKSPACE_FILE_PATTERNS,
                EditorMenuSetting.WORKSPACE_FILE_DESCRIPTION);

        if (file != null)
            materialsManager.openMaterialFile(file);
    }

    public void saveMaterial() {
        materialsManager.saveMaterial();
    }

    public void revertMaterial() {
        materialsManager.revertMaterial();
    }

    public void deleteMaterial(WindowInstance windowInstance) {

        if (materialsManager.getDocument() == null)
            return;

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_DELETE_PREFIX + materialsManager.getDocument().getMaterialName()
                        + EditorMenuSetting.DIALOG_TITLE_DELETE_SUFFIX,
                materialsManager::isOpenMaterialName,
                confirmedName -> materialsManager.deleteMaterial());
    }

    // History \\

    public void undoMaterial() {
        materialsManager.undoMaterial();
    }

    public void redoMaterial() {
        materialsManager.redoMaterial();
    }

    // Exchange \\

    public void exportMaterial() {
        materialsManager.exportMaterial();
    }

    public void importMaterial(WindowInstance windowInstance) {

        if (!materialsManager.canImport())
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.IMAGE_IMPORT_DIALOG_PACK,
                imageEditorManager.getImportPack(),
                imageEditorManager::isImportPack,
                packName -> nameDialogBranch.openText(
                        windowInstance,
                        EditorMenuSetting.IMAGE_IMPORT_DIALOG_TILE,
                        materialsManager.getDocument().getMaterialName(),
                        imageEditorManager::isImportTileName,
                        tileName -> materialsManager.importMaterial(packName, tileName)));
    }

    // Rows \\

    public void decreaseRow(String key) {
        materialsManager.stepRow(key, -1);
    }

    public void increaseRow(String key) {
        materialsManager.stepRow(key, 1);
    }

    public void previousRow(String key) {
        materialsManager.cycleRow(key, -1);
    }

    public void nextRow(String key) {
        materialsManager.cycleRow(key, 1);
    }

    public void actRow(String key) {

        File file = WorkspaceUtility.chooseFile(
                EditorMenuSetting.MATERIALS_DIALOG_CHOOSE_IMAGE,
                materialsManager.getImageFolder(),
                EditorMenuSetting.MATERIALS_IMAGE_PATTERNS,
                EditorMenuSetting.MATERIALS_IMAGE_DESCRIPTION);

        if (file != null)
            materialsManager.setRowImage(key, file);
    }

    public void editRow(String key, WindowInstance windowInstance) {
        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_EDIT_VALUE,
                materialsManager.getRowValueText(key),
                text -> materialsManager.isRowValueValid(key, text),
                text -> materialsManager.setRowValue(key, text));
    }
}

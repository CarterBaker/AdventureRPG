package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import java.io.File;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.itemeditorpipeline.itemeditormanager.ItemEditorManager;
import engine.root.BranchPackage;

public class ItemEditorBranch extends BranchPackage {

    /*
     * Menu event handlers for the Item Editor's keys and its File menu
     * actions. Every action works on the shared active item; new workspace
     * items and part renames are named through the name dialog, Open picks a
     * workspace item in the system's open dialog, Import asks the definition
     * file the item joins, Export bakes it for the mesh tools, and deleting an
     * item asks for its name to be typed
     * back as confirmation. Parts are added, picked and deleted through the
     * Layers tab, and the tools are chosen through ToolBranch, as every
     * editor's are.
     */

    // Internal
    private ItemEditorManager itemEditorManager;
    private NameDialogBranch nameDialogBranch;

    // Internal \\

    @Override
    protected void get() {

        this.itemEditorManager = get(ItemEditorManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
    }

    // Items \\

    public void newItem(WindowInstance windowInstance) {
        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_NEW_ITEM,
                itemEditorManager::isItemNameAvailable,
                itemEditorManager::createItem);
    }

    public void openItem() {

        File file = WorkspaceUtility.chooseFile(
                EditorMenuSetting.WORKSPACE_DIALOG_OPEN_ITEM,
                itemEditorManager.getItemFolder(),
                EditorMenuSetting.WORKSPACE_FILE_PATTERNS,
                EditorMenuSetting.WORKSPACE_FILE_DESCRIPTION);

        if (file != null)
            itemEditorManager.openItemFile(file);
    }

    public void saveItem() {
        itemEditorManager.saveActiveItem();
    }

    public void reloadItem() {
        itemEditorManager.reloadActiveItem();
    }

    public void importItem(WindowInstance windowInstance) {

        if (!itemEditorManager.canImport())
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.ITEM_IMPORT_DIALOG_DEFINITION,
                EditorMenuSetting.ITEM_EDITOR_DEFINITION_FILE,
                itemEditorManager::isImportDefinition,
                itemEditorManager::importActiveItem);
    }

    public void exportItem() {
        itemEditorManager.exportActiveItem();
    }

    public void deleteItem(WindowInstance windowInstance) {

        if (!itemEditorManager.hasActiveDocument())
            return;

        String localName = itemEditorManager.getActiveDocument().getLocalName();

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_DELETE_PREFIX + localName + EditorMenuSetting.DIALOG_TITLE_DELETE_SUFFIX,
                itemEditorManager::isActiveItemName,
                confirmedName -> itemEditorManager.deleteActiveItem());
    }

    // Parts \\

    public void removePart() {
        itemEditorManager.removeSelectedPart();
    }

    public void renamePart(WindowInstance windowInstance) {

        if (!itemEditorManager.hasActiveDocument())
            return;

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_RENAME_PART,
                itemEditorManager::isPartNameAvailable,
                itemEditorManager::renameSelectedPart);
    }
}

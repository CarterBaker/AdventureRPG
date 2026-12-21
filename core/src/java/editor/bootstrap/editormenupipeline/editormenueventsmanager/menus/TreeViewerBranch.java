package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.treeviewerpipeline.TreeViewerSetting;
import editor.bootstrap.treeviewerpipeline.treeviewermanager.TreeViewerManager;
import engine.root.BranchPackage;

public class TreeViewerBranch extends BranchPackage {

    /*
     * Menu event handlers for the Tree Planner and Tree Viewer. Palette rows
     * carry the species' name and Properties rows the field's (a graph
     * card is the planner's NodeGraphSystem's own); a value is typed through the name dialog into the same setter
     * the slider and step buttons use. New and Duplicate first open the
     * selected tree in the Hierarchy, so the Info Panel's own New and
     * Duplicate make the tree, named through the same dialogs; Save and
     * Revert act on the selected species' file.
     */

    // Internal
    private TreeViewerManager treeViewerManager;
    private InfoPanelBranch infoPanelBranch;
    private NameDialogBranch nameDialogBranch;

    // Internal \\

    @Override
    protected void get() {

        this.treeViewerManager = get(TreeViewerManager.class);
        this.infoPanelBranch = get(InfoPanelBranch.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
    }

    // Selection \\

    public void selectRow(String key) {
        treeViewerManager.selectTree(key);
    }

    // Fields \\

    public void decreaseRow(String key) {
        treeViewerManager.stepField(key, TreeViewerSetting.TREE_VIEWER_STEP_DOWN);
    }

    public void increaseRow(String key) {
        treeViewerManager.stepField(key, TreeViewerSetting.TREE_VIEWER_STEP_UP);
    }

    public void editRow(String key, WindowInstance windowInstance) {
        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_EDIT_VALUE,
                treeViewerManager.getFieldText(key),
                text -> treeViewerManager.isFieldValid(key, text),
                text -> treeViewerManager.setField(key, text));
    }

    public void previousRow(String key) {
        treeViewerManager.stepField(key, TreeViewerSetting.TREE_VIEWER_STEP_DOWN);
    }

    public void nextRow(String key) {
        treeViewerManager.stepField(key, TreeViewerSetting.TREE_VIEWER_STEP_UP);
    }

    // File \\

    public void save() {
        treeViewerManager.save();
    }

    public void revert() {
        treeViewerManager.revert();
    }

    // Trees \\

    public void newTree(WindowInstance windowInstance) {
        if (treeViewerManager.focusTree())
            infoPanelBranch.newEntry(windowInstance);
    }

    public void duplicateTree(WindowInstance windowInstance) {
        if (treeViewerManager.focusTree())
            infoPanelBranch.copySelection(windowInstance);
    }
}

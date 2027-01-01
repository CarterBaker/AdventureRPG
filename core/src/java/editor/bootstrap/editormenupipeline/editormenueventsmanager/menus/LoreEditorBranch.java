package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.loreeditorpipeline.LoreEditorSetting;
import editor.bootstrap.loreeditorpipeline.loreeditormanager.LoreEditorManager;
import engine.root.BranchPackage;

public class LoreEditorBranch extends BranchPackage {

    /*
     * Menu event handlers for the Lore tab. A section's header folds it and an entry's row picks it; rows hand back
     * their section and their place in it. The file actions are those of any content entry, InfoPanelBranch's, held to
     * the entry picked in this tab whatever was last picked elsewhere.
     */

    // Internal
    private LoreEditorManager loreEditorManager;
    private InfoPanelBranch infoPanelBranch;

    // Internal \\

    @Override
    protected void get() {

        this.loreEditorManager = get(LoreEditorManager.class);
        this.infoPanelBranch = get(InfoPanelBranch.class);
    }

    // List \\

    public void toggleSection(String section) {
        loreEditorManager.toggleSection(Integer.parseInt(section));
    }

    public void selectEntry(String rowKey) {

        int separator = rowKey.indexOf(LoreEditorSetting.ROW_KEY_SEPARATOR);

        loreEditorManager.selectEntry(
                Integer.parseInt(rowKey.substring(0, separator)), Integer.parseInt(rowKey.substring(separator + 1)));
    }

    // File Menu \\

    public void newEntry(WindowInstance windowInstance) {

        loreEditorManager.showSelection();
        infoPanelBranch.newEntry(windowInstance);
    }

    public void duplicateEntry(WindowInstance windowInstance) {

        loreEditorManager.showSelection();
        infoPanelBranch.copySelection(windowInstance);
    }

    public void deleteEntry(WindowInstance windowInstance) {

        loreEditorManager.showSelection();
        infoPanelBranch.deleteSelection(windowInstance);
    }

    public void save() {

        loreEditorManager.showSelection();
        infoPanelBranch.save();
    }

    public void saveAll() {
        infoPanelBranch.saveAll();
    }

    public void revert() {

        loreEditorManager.showSelection();
        infoPanelBranch.revert();
    }
}

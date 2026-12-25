package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.propertiespipeline.properties.PropertyRowProvider;
import editor.bootstrap.propertiespipeline.properties.PropertyRowSource;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesManager;
import engine.root.BranchPackage;

public class PropertyRowBranch extends BranchPackage {

    /*
     * Menu event handlers for the Properties tab's shared value rows. Each row carries its value's key and works on
     * the window the tab shows the values of.
     */

    // Internal
    private PropertiesManager propertiesManager;
    private NameDialogBranch nameDialogBranch;

    // Internal \\

    @Override
    protected void get() {

        this.propertiesManager = get(PropertiesManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
    }

    // Rows \\

    public void decreaseRow(String key) {
        stepRow(key, -1);
    }

    public void increaseRow(String key) {
        stepRow(key, 1);
    }

    private void stepRow(String key, int steps) {

        PropertyRowSource propertyRowSource = resolveSource();

        if (propertyRowSource != null)
            propertyRowSource.stepRow(key, steps);
    }

    public void editRow(String key, WindowInstance windowInstance) {

        PropertyRowSource propertyRowSource = resolveSource();

        if (propertyRowSource == null)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_EDIT_VALUE,
                propertyRowSource.getRowText(key),
                text -> propertyRowSource.isRowTextValid(key, text),
                text -> propertyRowSource.setRowText(key, text));
    }

    // Utility \\

    private PropertyRowSource resolveSource() {
        return propertiesManager.getProvider() instanceof PropertyRowProvider propertyRowProvider
                ? propertyRowProvider.getPropertyRows()
                : null;
    }
}

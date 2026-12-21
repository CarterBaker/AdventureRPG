package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import engine.root.BranchPackage;

public class InfoPanelBranch extends BranchPackage {

    /*
     * Menu event handlers for the Info Panel. Every action works on the
     * shared selection in InfoManager; row buttons carry the path of the value
     * they act on. A number steps down and up, a choice steps back and forth
     * through what it may name, and either is also typed into the text dialog
     * like every other value; new files, map keys and duplicated map entries
     * are named through the name dialog. New, Duplicate and Delete of an entry
     * open the Info dialog, which drafts the entry until it checks out, or
     * lists everywhere it is named with what becomes of each, before acting.
     */

    // Internal
    private InfoManager infoManager;
    private NameDialogBranch nameDialogBranch;
    private InfoDialogBranch infoDialogBranch;

    // Internal \\

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
        this.infoDialogBranch = get(InfoDialogBranch.class);
    }

    // Files \\

    public void newEntry(WindowInstance windowInstance) {

        if (!infoManager.createsNewFile()) {
            infoDialogBranch.openNew(windowInstance);
            return;
        }

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_NEW_ENTRY,
                infoManager::isNewNameValid,
                infoManager::createNew);
    }

    public void copySelection(WindowInstance windowInstance) {
        infoDialogBranch.openCopy(windowInstance);
    }

    public void deleteSelection(WindowInstance windowInstance) {
        infoDialogBranch.openDelete(windowInstance);
    }

    public void save() {
        infoManager.saveSelection();
    }

    public void saveAll() {
        infoManager.saveAll();
    }

    public void revert() {
        infoManager.revertSelection();
    }

    // Fields \\

    public void editValue(String path, WindowInstance windowInstance) {

        if (infoManager.getValueType(path) == null)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_EDIT_PREFIX + toFieldLabel(path),
                infoManager.getValueText(path),
                text -> infoManager.isValueValid(path, text),
                text -> infoManager.editValue(path, text));
    }

    public void decreaseValue(String path) {
        infoManager.stepValue(path, -1);
    }

    public void increaseValue(String path) {
        infoManager.stepValue(path, 1);
    }

    public void duplicateValue(String path, WindowInstance windowInstance) {

        if (!infoManager.isMapEntry(path)) {
            infoManager.duplicateValue(path);
            return;
        }

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_DUPLICATE_KEY,
                key -> infoManager.isDuplicateKeyValid(path, key),
                key -> infoManager.duplicateMapEntry(path, key));
    }

    public void addField(String path) {
        infoManager.addField(path);
    }

    public void removeValue(String path) {
        infoManager.removeValue(path);
    }

    public void addElement(String path, WindowInstance windowInstance) {

        if (!infoManager.isMap(path)) {
            infoManager.addElement(path);
            return;
        }

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_NEW_KEY,
                key -> infoManager.isMapKeyValid(path, key),
                key -> infoManager.addMapEntry(path, key));
    }

    public void toggleGroup(String path) {
        infoManager.toggleExpanded(path);
    }

    // Utility \\

    private String toFieldLabel(String path) {
        return path.substring(path.lastIndexOf(InfoSetting.INFO_PATH_SEPARATOR) + 1);
    }
}

package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.filemenupipeline.FileMenuSetting;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuManager;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgUtility;

public class FileMenuBranch extends BranchPackage {

    /*
     * Menu event handlers for the editor's File and Edit menus. Opening
     * either names the tool it acts on at its head and after every item that
     * tool takes, in parentheses, and mutes every item it does not take; an item runs its action on that tool through
     * FileMenuManager, the one path every menu item takes.
     */

    // Internal
    private FileMenuManager fileMenuManager;

    // Colors
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct untakenColorMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.TEXT, EngineSetting.COLOR_CHANNEL_MAX);
        this.untakenColorMenuColorStruct = new MenuColorStruct(ThemeColor.TEXT_MUTED, EngineSetting.COLOR_CHANNEL_MAX);
    }

    @Override
    protected void get() {
        this.fileMenuManager = get(FileMenuManager.class);
    }

    // Dropdowns \\

    public void refreshFileMenu(MenuInstance menuInstance) {
        refresh(
                menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_FILE_MENU_LIST),
                EditorMenuSetting.ELEMENT_FILE_MENU_TARGET);
    }

    public void refreshEditMenu(MenuInstance menuInstance) {
        refresh(
                menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_EDIT_MENU_LIST),
                EditorMenuSetting.ELEMENT_EDIT_MENU_TARGET);
    }

    private void refresh(ElementInstance elementInstance, String targetElement) {

        if (elementInstance == null)
            return;

        ElementInstance targetElementInstance = elementInstance.findChildById(targetElement);

        if (targetElementInstance != null)
            targetElementInstance.setFontText(fileMenuManager.getTargetTitle());

        for (FileMenuAction action : FileMenuAction.VALUES) {

            ElementInstance labelElementInstance =
                    elementInstance.findChildById(FileMenuSetting.FILE_MENU_LABELS[action.ordinal()]);

            if (labelElementInstance == null)
                continue;

            labelElementInstance.setFontText(fileMenuManager.nameItem(action));
            labelElementInstance.setColorOverride(
                    fileMenuManager.takes(action) ? menuColorStruct : untakenColorMenuColorStruct);
        }
    }

    // Actions \\

    public void run(String actionName) {
        fileMenuManager.run(ArpgUtility.toEnum(actionName, FileMenuAction.class));
    }
}

package application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.util.NameInputUtility;
import engine.input.Input;
import engine.root.BranchPackage;

public class CreatorNameBranch extends BranchPackage {

    /*
     * Types the character's name through NameInputUtility, so every name is
     * also a valid save file name. The name field shows a blinking caret,
     * and the status line under it reports why a name was refused until
     * typing resumes.
     */

    // Name Input \\

    void updateNameInput(CreatorSessionInstance creatorSessionInstance, Input rawInput) {

        if (NameInputUtility.typeName(
                rawInput, creatorSessionInstance.getNameBuffer(), MenuSetting.CREATOR_NAME_MAX_LENGTH)) {
            showStatus(creatorSessionInstance, "");
            refreshName(creatorSessionInstance);
        }

        updateCaret(creatorSessionInstance);
    }

    // Caret \\

    private void updateCaret(CreatorSessionInstance creatorSessionInstance) {

        float elapsed = creatorSessionInstance.getCreatorMenu().getElapsed();
        boolean caretVisible =
                (int) (elapsed / MenuSetting.CREATOR_CARET_BLINK_SECONDS) % MenuSetting.CARET_BLINK_PHASES == 0;

        if (caretVisible == creatorSessionInstance.isCaretVisible())
            return;

        creatorSessionInstance.setCaretVisible(caretVisible);
        refreshName(creatorSessionInstance);
    }

    // Display \\

    void refreshName(CreatorSessionInstance creatorSessionInstance) {
        setEntryText(
                creatorSessionInstance,
                MenuSetting.ENTRY_CREATOR_NAME,
                creatorSessionInstance.isCaretVisible()
                        ? creatorSessionInstance.getNameBuffer() + MenuSetting.CREATOR_NAME_CARET
                        : creatorSessionInstance.getNameBuffer().toString());
    }

    void showStatus(CreatorSessionInstance creatorSessionInstance, String status) {
        setEntryText(creatorSessionInstance, MenuSetting.ENTRY_CREATOR_STATUS, status);
    }

    private void setEntryText(CreatorSessionInstance creatorSessionInstance, int entryPoint, String text) {

        ElementInstance labelElementInstance = creatorSessionInstance.getCreatorMenu().getEntryPoint(entryPoint);

        if (labelElementInstance != null)
            labelElementInstance.setFontText(text);
    }

    // Accessible \\

    String resolveName(CreatorSessionInstance creatorSessionInstance) {
        return creatorSessionInstance.getNameBuffer().toString().trim();
    }
}

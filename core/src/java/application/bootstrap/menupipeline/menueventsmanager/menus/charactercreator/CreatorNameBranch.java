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
    }

    // Display \\

    void refreshName(CreatorSessionInstance creatorSessionInstance) {

        String name = creatorSessionInstance.getNameBuffer().toString();
        ElementInstance labelElementInstance =
                creatorSessionInstance.getCreatorMenu().getEntryPoint(MenuSetting.ENTRY_CREATOR_NAME);

        if (labelElementInstance == null)
            return;

        labelElementInstance.setCaret(name.length());
        labelElementInstance.setFontText(name);
    }

    void showStatus(CreatorSessionInstance creatorSessionInstance, String status) {

        ElementInstance labelElementInstance =
                creatorSessionInstance.getCreatorMenu().getEntryPoint(MenuSetting.ENTRY_CREATOR_STATUS);

        if (labelElementInstance != null)
            labelElementInstance.setFontText(status);
    }

    // Accessible \\

    String resolveName(CreatorSessionInstance creatorSessionInstance) {
        return creatorSessionInstance.getNameBuffer().toString().trim();
    }
}

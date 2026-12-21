package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.stylebuilderpipeline.stylebuildermanager.StyleBuilderManager;
import engine.root.BranchPackage;

public class StyleBuilderBranch extends BranchPackage {

    /*
     * Menu event handlers for the Style Builder. Palette rows carry a style's
     * name or the slot picked's choice to be left as built; New and Duplicate
     * first open the style worked on in the Hierarchy, so the Info Panel's
     * own New and Duplicate make the style, named through the same dialogs;
     * Save and Revert act on its file.
     */

    // Internal
    private StyleBuilderManager styleBuilderManager;
    private InfoPanelBranch infoPanelBranch;

    // Internal \\

    @Override
    protected void get() {

        this.styleBuilderManager = get(StyleBuilderManager.class);
        this.infoPanelBranch = get(InfoPanelBranch.class);
    }

    // Selection \\

    public void selectRow(String key) {
        styleBuilderManager.choosePaletteRow(key);
    }

    // File \\

    public void save() {
        styleBuilderManager.save();
    }

    public void revert() {
        styleBuilderManager.revert();
    }

    public void newStyle(WindowInstance windowInstance) {
        if (styleBuilderManager.focusStyle())
            infoPanelBranch.newEntry(windowInstance);
    }

    public void duplicateStyle(WindowInstance windowInstance) {
        if (styleBuilderManager.focusStyle())
            infoPanelBranch.copySelection(windowInstance);
    }
}

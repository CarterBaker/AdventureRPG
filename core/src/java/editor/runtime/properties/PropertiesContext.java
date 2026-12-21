package editor.runtime.properties;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewStepTarget;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewPanelSystem;
import editor.bootstrap.propertiespipeline.propertiesmanager.InfoPropertiesSystem;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSystem;
import editor.bootstrap.propertiespipeline.propertiesmanager.RowPropertiesSystem;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import engine.root.ContextPackage;

public class PropertiesContext extends ContextPackage implements CharacterViewStepTarget {

    /*
     * The editor's one Properties tab, shared by every window: it shows what
     * the window worked in last provides — a tool window's rows, what it
     * picks from listed first and each number of what is picked on a slider
     * typed into its box; for the Hierarchy and every content tool the entry
     * selected there with every field to edit, the editor's Info Panel. What
     * a window picks from is the Palette tab's, never this one's.
     * Its toolbar and status line work on the entry selected in the
     * Hierarchy. It takes no File or Edit actions of its own, so working in
     * it leaves those menus on the last window that makes, saves and undoes
     * (FileMenuManager). Every edit goes through the manager that owns it, so
     * every window shows it at once. The shared tool keys work while this tab
     * is focused.
     */

    // Internal
    private RowPropertiesSystem rowPropertiesSystem;

    // Internal \\

    @Override
    protected void create() {

        create(PropertiesSystem.class);
        create(CharacterViewPanelSystem.class);
        this.rowPropertiesSystem = create(RowPropertiesSystem.class);
        create(InfoPropertiesSystem.class);
        create(ToolCanvasSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Rows \\

    @Override
    public void stepRow(String key, int steps) {
        rowPropertiesSystem.stepRow(key, steps);
    }
}

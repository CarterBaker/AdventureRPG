package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.settlementplannerpipeline.settlementplannermanager.SettlementPlannerManager;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayerProvider;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.root.BranchPackage;

public class WorldEditorBranch extends BranchPackage {

    /*
     * Menu event handlers for the World Editor's toolbar, keys and File and
     * Edit menu actions, and the Properties tab's biome palette. Saving and
     * reloading work on both of the world's layers together; undo and redo
     * work on the layer picked in the window they act on, and the player
     * marker toggle on the editor its button was clicked in. Biome rows carry
     * their biome's name. Choosing and turning what is placed works on the
     * Settlement Planner's shared design. The tools themselves are chosen
     * through ToolBranch, as every editor's are.
     */

    // Internal
    private WorldEditorManager worldEditorManager;
    private SettlementPlannerManager settlementPlannerManager;

    // Internal \\

    @Override
    protected void get() {

        this.worldEditorManager = get(WorldEditorManager.class);
        this.settlementPlannerManager = get(SettlementPlannerManager.class);
    }

    // Image \\

    public void saveImage() {
        worldEditorManager.saveWorldImage();
    }

    public void reloadImage() {
        worldEditorManager.reloadWorldImage();
    }

    public void undo(WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof WorldEditorLayerProvider worldEditorLayerProvider)
            worldEditorManager.undo(worldEditorLayerProvider.getWorldEditorLayer());
    }

    public void redo(WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof WorldEditorLayerProvider worldEditorLayerProvider)
            worldEditorManager.redo(worldEditorLayerProvider.getWorldEditorLayer());
    }

    // Placement \\

    public void deselect() {
        worldEditorManager.detachPlacement();
    }

    public void deleteSelection() {
        worldEditorManager.deleteSelection();
    }

    public void previousPlaceable() {
        settlementPlannerManager.cycleEntry(-1);
    }

    public void nextPlaceable() {
        settlementPlannerManager.cycleEntry(1);
    }

    public void turnPlacement() {
        settlementPlannerManager.turn(1);
    }
}

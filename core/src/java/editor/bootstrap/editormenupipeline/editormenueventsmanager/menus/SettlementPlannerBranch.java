package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.settlementplannerpipeline.settlementplannermanager.SettlementPlannerManager;
import editor.runtime.worldeditor.WorldEditorContext;
import engine.input.Buttons;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettlementPlannerBranch extends BranchPackage {

    /*
     * Menu event handlers for the Settlement Planner's lists and keys. Every
     * action works on the shared design and the placement it edits.
     * Catalogue rows are taken hold of rather than clicked: the press chooses
     * the entry and carries it, and letting go over a World Editor stands it
     * where it is dropped, anywhere else only chooses it. Architecture and
     * placed rows carry their index in their list.
     */

    // Internal
    private SettlementPlannerManager settlementPlannerManager;
    private InputManager inputManager;
    private WindowManager windowManager;

    // Internal \\

    @Override
    protected void get() {

        this.settlementPlannerManager = get(SettlementPlannerManager.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
    }

    @Override
    protected void update() {
        updateDrag();
    }

    private void updateDrag() {

        if (!settlementPlannerManager.isDragging())
            return;

        WindowInstance windowInstance = settlementPlannerManager.getDragWindow();

        if (!windowManager.getWindows().contains(windowInstance)) {
            settlementPlannerManager.endDrag();
            return;
        }

        if (inputManager.getRawInput(windowInstance).isMouseDown(Buttons.LEFT))
            return;

        settlementPlannerManager.endDrag();

        ObjectArrayList<WindowInstance> hoveredWindows = windowManager.getHoveredWindows();

        for (int i = 0; i < hoveredWindows.size(); i++) {

            if (!(hoveredWindows.get(i).getContext() instanceof WorldEditorContext worldEditorContext))
                continue;

            worldEditorContext.dropDesign();
            return;
        }
    }

    // Catalogue \\

    public void dragEntry(String index, WindowInstance windowInstance) {
        settlementPlannerManager.beginDrag(Integer.parseInt(index), windowInstance);
    }

    public void previousEntry() {
        settlementPlannerManager.cycleEntry(-1);
    }

    public void nextEntry() {
        settlementPlannerManager.cycleEntry(1);
    }

    public void editType(WindowInstance windowInstance) {
        settlementPlannerManager.editType(windowInstance);
    }

    // Architecture \\

    public void selectArchitecture(String index) {
        settlementPlannerManager.selectArchitecture(Integer.parseInt(index));
    }

    public void previousArchitecture() {
        settlementPlannerManager.cycleArchitecture(-1);
    }

    public void nextArchitecture() {
        settlementPlannerManager.cycleArchitecture(1);
    }

    // Layout \\

    public void previousLayout() {
        settlementPlannerManager.stepLayout(-1);
    }

    public void nextLayout() {
        settlementPlannerManager.stepLayout(1);
    }

    public void randomLayout() {
        settlementPlannerManager.randomLayout();
    }

    public void turn() {
        settlementPlannerManager.turn(1);
    }

    // Placed \\

    public void selectPlaced(String index) {
        settlementPlannerManager.selectPlacedHere(Integer.parseInt(index));
    }

    public void detach() {
        settlementPlannerManager.detach();
    }

    public void removePlaced() {
        settlementPlannerManager.removeEditedPlacement();
    }
}

package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import editor.bootstrap.cameraplannerpipeline.cameraplannermanager.CameraPlannerManager;
import engine.root.BranchPackage;

public class CameraPlannerBranch extends BranchPackage {

    /*
     * Menu event handlers for the Camera Planner's camera list and keys. Camera rows carry their index in the list.
     */

    // Internal
    private CameraPlannerManager cameraPlannerManager;

    // Internal \\

    @Override
    protected void get() {
        this.cameraPlannerManager = get(CameraPlannerManager.class);
    }

    // Cameras \\

    public void selectCamera(String index) {
        cameraPlannerManager.selectCamera(Integer.parseInt(index));
    }

    public void detach() {
        cameraPlannerManager.detach();
    }

    public void removeCamera() {
        cameraPlannerManager.removeEditedPlacement();
    }
}

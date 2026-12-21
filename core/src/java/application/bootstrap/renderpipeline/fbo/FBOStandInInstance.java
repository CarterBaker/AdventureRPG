package application.bootstrap.renderpipeline.fbo;

import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.InstancePackage;

public class FBOStandInInstance extends InstancePackage {

    /*
     * What stands in for one window's layers: the window, the target its
     * layers are gathered into instead of being shown, the target shown in
     * their place, the model that draws that target once the layers are
     * gathered, and whether the window pushed any layer this frame.
     */

    // Window
    private WindowInstance windowInstance;

    // Targets
    private FBOInstance gatherTargetFBOInstance;
    private FBOInstance standInFBOInstance;
    private ModelInstance standInModelInstance;

    // Frame
    private boolean gathered;

    // Constructor \\

    public void constructor(WindowInstance windowInstance) {

        // Window
        this.windowInstance = windowInstance;
    }

    // Management \\

    public void set(
            FBOInstance gatherTargetFBOInstance,
            FBOInstance standInFBOInstance,
            ModelInstance standInModelInstance) {

        this.gatherTargetFBOInstance = gatherTargetFBOInstance;
        this.standInFBOInstance = standInFBOInstance;
        this.standInModelInstance = standInModelInstance;
    }

    // Accessible \\

    public WindowInstance getWindow() {
        return windowInstance;
    }

    public FBOInstance getGatherTarget() {
        return gatherTargetFBOInstance;
    }

    public FBOInstance getStandIn() {
        return standInFBOInstance;
    }

    public ModelInstance getStandInModel() {
        return standInModelInstance;
    }

    public boolean isGathered() {
        return gathered;
    }

    public void setGathered(boolean gathered) {
        this.gathered = gathered;
    }
}

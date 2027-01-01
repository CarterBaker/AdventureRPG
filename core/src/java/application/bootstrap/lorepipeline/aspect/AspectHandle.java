package application.bootstrap.lorepipeline.aspect;

import engine.root.HandlePackage;

public class AspectHandle extends HandlePackage {

    /*
     * Runtime reference to a loaded aspect, delegating to its AspectData.
     */

    // Internal
    private AspectData aspectData;

    // Constructor \\

    public void constructor(AspectData aspectData) {
        this.aspectData = aspectData;
    }

    // Accessible \\

    public String getAspectName() {
        return aspectData.getAspectName();
    }

    public short getAspectID() {
        return aspectData.getAspectID();
    }
}

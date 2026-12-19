package application.bootstrap.worldpipeline.grid;

import application.bootstrap.renderpipeline.fbo.FBOInstance;
import engine.root.StructPackage;

public class WaterTargetStruct extends StructPackage {

    /*
     * Where one grid's water draws and what it reads. Water is drawn forward,
     * after deferred lighting, into its own target; it refracts the lit scene,
     * tests itself against the scene depth by hand, reflects the sky and
     * clouds as the window already drew them, and lays the clouds standing in
     * front of it over itself by the cloud target's distances. Bound onto the
     * grid by the runtime WaterSystem once every target exists.
     */

    // Target
    private final FBOInstance waterFBOInstance;

    // Inputs
    private final FBOInstance sceneFBOInstance;
    private final FBOInstance litFBOInstance;
    private final FBOInstance skyFBOInstance;
    private final FBOInstance cloudFBOInstance;
    private final String colorAttachment;
    private final String distanceAttachment;

    // Constructor \\

    public WaterTargetStruct(
            FBOInstance waterFBOInstance,
            FBOInstance sceneFBOInstance,
            FBOInstance litFBOInstance,
            FBOInstance skyFBOInstance,
            FBOInstance cloudFBOInstance,
            String colorAttachment,
            String distanceAttachment) {

        this.waterFBOInstance = waterFBOInstance;
        this.sceneFBOInstance = sceneFBOInstance;
        this.litFBOInstance = litFBOInstance;
        this.skyFBOInstance = skyFBOInstance;
        this.cloudFBOInstance = cloudFBOInstance;
        this.colorAttachment = colorAttachment;
        this.distanceAttachment = distanceAttachment;
    }

    // Accessible \\

    public FBOInstance getWaterFbo() {
        return waterFBOInstance;
    }

    public int getSceneColorTexture() {
        return litFBOInstance.getColorTexture(colorAttachment);
    }

    public int getSceneDepthTexture() {
        return sceneFBOInstance.getDepthTexture();
    }

    public int getSkyColorTexture() {
        return skyFBOInstance.getColorTexture(colorAttachment);
    }

    public int getCloudColorTexture() {
        return cloudFBOInstance.getColorTexture(colorAttachment);
    }

    public int getCloudDistanceTexture() {
        return cloudFBOInstance.getColorTexture(distanceAttachment);
    }
}

package application.bootstrap.worldpipeline.construct;

import engine.root.HandlePackage;

public class ConstructStagesHandle extends HandlePackage {

    /*
     * Persistent order structures are built in. Wraps ConstructStagesData and delegates all access through it.
     */

    // Internal
    private ConstructStagesData constructStagesData;

    // Constructor \\

    public void constructor(ConstructStagesData constructStagesData) {
        this.constructStagesData = constructStagesData;
    }

    // Accessible \\

    public String[] getStageTitles() {
        return constructStagesData.getStageTitles();
    }

    public int getFurnishingStage() {
        return constructStagesData.getFurnishingStage();
    }

    public float getFurnitureShare() {
        return constructStagesData.getFurnitureShare();
    }

    public int resolveStage(String blockName, int offsetY) {
        return constructStagesData.resolveStage(blockName, offsetY);
    }
}

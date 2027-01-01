package application.bootstrap.worldpipeline.construct;

import engine.root.DataPackage;

public class ConstructStagesData extends DataPackage {

    /*
     * Immutable order structures are built in, stage after stage, read from its file. Owned by ConstructStagesHandle.
     */

    // Stages
    private final ConstructStageStruct[] stages;
    private final String[] stageTitles;
    private int openStage;
    private int furnishingStage;

    // Constructor \\

    public ConstructStagesData(ConstructStageStruct[] stages) {

        // Stages
        this.stages = stages;
        this.stageTitles = new String[stages.length];

        for (int i = 0; i < stages.length; i++) {

            stageTitles[i] = stages[i].getTitle();

            if (stages[i].isOpen())
                this.openStage = i;

            if (stages[i].isFurnishing())
                this.furnishingStage = i;
        }
    }

    // Accessible \\

    public String[] getStageTitles() {
        return stageTitles;
    }

    public int getFurnishingStage() {
        return furnishingStage;
    }

    public float getFurnitureShare() {
        return stages[furnishingStage].getFurnitureShare();
    }

    public int resolveStage(String blockName, int offsetY) {

        for (int i = 0; i < stages.length; i++)
            if (stages[i].takes(blockName, offsetY))
                return i;

        return openStage;
    }
}

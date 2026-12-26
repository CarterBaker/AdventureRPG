package application.bootstrap.questpipeline;

import application.bootstrap.questpipeline.landmarkmanager.LandmarkManager;
import application.bootstrap.questpipeline.needmanager.NeedManager;
import application.bootstrap.questpipeline.questmanager.QuestManager;
import engine.root.PipelinePackage;

public class QuestPipeline extends PipelinePackage {

    /*
     * Registers the quest pipeline. NeedManager owns every kind of thing people ask others for, LandmarkManager what
     * people call the buildings they give directions by, and QuestManager holds every player's notebook of what it was
     * asked and settles what comes of it. The pipeline is created after the shop pipeline, whose money rewards are paid
     * in, and ahead of the entity pipeline, whose people work out what they lack and ask.
     */

    // Internal \\

    @Override
    protected void create() {

        create(NeedManager.class);
        create(LandmarkManager.class);
        create(QuestManager.class);
    }
}

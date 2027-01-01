package application.bootstrap.reputepipeline;

import application.bootstrap.reputepipeline.guisemanager.GuiseManager;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import engine.root.PipelinePackage;

public class ReputePipeline extends PipelinePackage {

    /*
     * Registers the repute pipeline: who is known where, and as whom. GuiseManager owns every kind of person somebody
     * may be dressed up as, and ReputeManager what word of a player's deeds has reached whom, who knows its face under
     * whatever it wears, and what is offered for it. It is created after the law pipeline, whose news it reads, and
     * ahead of the entity pipeline, whose people know the player by it.
     */

    // Internal \\

    @Override
    protected void create() {

        create(GuiseManager.class);
        create(ReputeManager.class);
    }
}

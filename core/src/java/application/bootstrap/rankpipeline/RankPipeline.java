package application.bootstrap.rankpipeline;

import application.bootstrap.rankpipeline.holdingmanager.HoldingManager;
import application.bootstrap.rankpipeline.rankmanager.RankManager;
import engine.root.PipelinePackage;

public class RankPipeline extends PipelinePackage {

    /*
     * Registers the rank pipeline: what one being can raise another to, and what a being owns of the world. RankManager
     * owns every rank and HoldingManager settles the shops and the land a player holds. The pipeline is created after
     * the shop pipeline, whose shops are held and whose money pays for them, and ahead of the entity pipeline, whose
     * people of standing do the raising.
     */

    // Internal \\

    @Override
    protected void create() {

        create(RankManager.class);
        create(HoldingManager.class);
    }
}

package application.bootstrap.kingdompipeline;

import application.bootstrap.kingdompipeline.heraldrymanager.HeraldryManager;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import engine.root.PipelinePackage;

public class KingdomPipeline extends PipelinePackage {

    /*
     * Registers the kingdom pipeline: who holds the land. HeraldryManager owns what a coat of arms is drawn from and
     * KingdomManager works out which kingdom holds a province on any day. The pipeline is created after the world
     * pipeline, whose provinces are held, and the naming pipeline, which names every kingdom.
     */

    // Internal \\

    @Override
    protected void create() {

        create(HeraldryManager.class);
        create(KingdomManager.class);
    }
}

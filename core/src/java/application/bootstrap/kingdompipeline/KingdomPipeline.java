package application.bootstrap.kingdompipeline;

import application.bootstrap.kingdompipeline.economymanager.EconomyManager;
import application.bootstrap.kingdompipeline.governmentmanager.GovernmentManager;
import application.bootstrap.kingdompipeline.heraldrymanager.HeraldryManager;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import engine.root.PipelinePackage;

public class KingdomPipeline extends PipelinePackage {

    /*
     * Registers the kingdom pipeline: who holds the land and how people live on it. HeraldryManager owns what a coat of
     * arms is drawn from, EconomyManager what people can live by, GovernmentManager the forms they are ruled in, and
     * KingdomManager works out which kingdom holds a province on any day and how life is there. The pipeline is created
     * after the world pipeline, whose provinces are held, the naming pipeline, which names every kingdom, and the item
     * and law pipelines, whose categories have prices and whose crimes have fines.
     */

    // Internal \\

    @Override
    protected void create() {

        create(HeraldryManager.class);
        create(EconomyManager.class);
        create(GovernmentManager.class);
        create(KingdomManager.class);
    }
}

package application.bootstrap.lorepipeline;

import application.bootstrap.lorepipeline.aspectmanager.AspectManager;
import application.bootstrap.lorepipeline.loremanager.LoreManager;
import engine.root.PipelinePackage;

public class LorePipeline extends PipelinePackage {

    /*
     * Registers the lore pipeline: what people can tell of the world they live in. AspectManager owns what can be asked
     * of a thing, and LoreManager finds the thing a line asks about and the facts its hearer knows of it. The pipeline
     * is created after the item, shop, law, crafting, universe, entity and world pipelines, whose own data the facts
     * are read from.
     */

    // Internal \\

    @Override
    protected void create() {

        create(AspectManager.class);
        create(LoreManager.class);
    }
}

package application.bootstrap.shoppipeline;

import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.PipelinePackage;

public class ShopPipeline extends PipelinePackage {

    /*
     * Registers the shop pipeline. ShopManager owns every kind of shop and
     * every shop standing in the world, so what a shop stocks, what it asks,
     * what it gives and how it is paid are settled in one place, whoever keeps
     * it. The pipeline is created after the loot pipeline, whose way of
     * forging gear its stock shares, and ahead of the entity and world
     * pipelines, whose people keep shops and whose buildings hold them.
     */

    // Internal \\

    @Override
    protected void create() {
        create(ShopManager.class);
    }
}

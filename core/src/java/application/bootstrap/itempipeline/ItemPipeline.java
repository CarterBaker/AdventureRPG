package application.bootstrap.itempipeline;

import application.bootstrap.itempipeline.bodyslotmanager.BodySlotManager;
import application.bootstrap.itempipeline.fitmanager.FitManager;
import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.itempipeline.itempatternmanager.ItemPatternManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationManager;
import application.bootstrap.itempipeline.tooltypemanager.ToolTypeManager;
import engine.root.PipelinePackage;

public class ItemPipeline extends PipelinePackage {

    /*
     * Registers all item pipeline managers in dependency order. ToolTypeManager is
     * registered first since item definitions may reference tool type IDs during
     * their build pass, then the item categories, the body slots, the fits
     * built on them and the item patterns, which item definitions name. ItemManager makes real items
     * from the loaded definitions, and ItemModelManager pools the models items are
     * drawn with.
     */

    // Internal \\

    @Override
    protected void create() {

        create(ToolTypeManager.class);
        create(ItemCategoryManager.class);
        create(BodySlotManager.class);
        create(FitManager.class);
        create(ItemPatternManager.class);
        create(ItemDefinitionManager.class);
        create(ItemRotationManager.class);
        create(ItemManager.class);
        create(ItemModelManager.class);
    }
}

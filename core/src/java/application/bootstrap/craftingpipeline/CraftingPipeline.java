package application.bootstrap.craftingpipeline;

import application.bootstrap.craftingpipeline.craftingmanager.CraftingManager;
import application.bootstrap.craftingpipeline.recipemanager.RecipeManager;
import engine.root.PipelinePackage;

public class CraftingPipeline extends PipelinePackage {

    /*
     * Registers the crafting pipeline, the framework a station's options are
     * unlocked through. RecipeManager owns every recipe; CraftingManager
     * answers which recipes a being has unlocked through its level, trades,
     * skills, deeds and professions, and what any station's options are
     * locked behind. The pipeline is created after the progression and item
     * pipelines every recipe names, and ahead of the shipwright pipeline whose
     * table it locks.
     */

    // Internal \\

    @Override
    protected void create() {

        create(RecipeManager.class);
        create(CraftingManager.class);
    }
}

package application.bootstrap.craftingpipeline;

import application.bootstrap.craftingpipeline.buildmanager.BuildManager;
import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.craftingpipeline.craftingmanager.CraftingManager;
import application.bootstrap.craftingpipeline.recipemanager.RecipeManager;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.craftingpipeline.worktypemanager.WorkTypeManager;
import engine.root.PipelinePackage;

public class CraftingPipeline extends PipelinePackage {

    /*
     * Registers the crafting pipeline, where things are made and a station's options are unlocked. WorkTypeManager owns
     * every kind of work and RecipeManager every recipe; CraftingManager answers which recipes a being has unlocked
     * through its level, trades, skills, deeds and professions, and what a drafting table's options are locked behind;
     * WorkshopManager carries out the making, mending and taking apart at stations. BuildMaterialManager owns what
     * ships and houses are built of and BuildManager has them go up piece by piece. The pipeline is created after the
     * progression and item pipelines every recipe names, and ahead of the shipwright pipeline whose table it locks.
     */

    // Internal \\

    @Override
    protected void create() {

        create(WorkTypeManager.class);
        create(RecipeManager.class);
        create(CraftingManager.class);
        create(WorkshopManager.class);
        create(BuildMaterialManager.class);
        create(BuildManager.class);
    }
}

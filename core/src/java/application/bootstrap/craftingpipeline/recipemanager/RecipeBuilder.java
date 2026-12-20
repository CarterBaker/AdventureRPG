package application.bootstrap.craftingpipeline.recipemanager;

import java.io.File;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.recipe.RecipeData;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class RecipeBuilder extends BuilderPackage {

    /*
     * Parses one recipe ARPG file into a RecipeData and wraps it in a
     * RecipeHandle: its "display_name", the "station" it belongs to (the name
     * of an item that is a station) and the "section" it is listed under,
     * the station options it "unlocks", and its "requirements" as a
     * profession's are written. Every item, trade, skill, deed and profession
     * it names is resolved here, so a recipe naming an unknown one fails at
     * boot. Bootstrap-only.
     */

    // Internal
    private RecipeManager recipeManager;
    private ItemDefinitionManager itemDefinitionManager;
    private TradeManager tradeManager;
    private SkillManager skillManager;
    private DeedManager deedManager;
    private ProfessionManager professionManager;

    // Internal \\

    @Override
    protected void get() {

        this.recipeManager = get(RecipeManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.tradeManager = get(TradeManager.class);
        this.skillManager = get(SkillManager.class);
        this.deedManager = get(DeedManager.class);
        this.professionManager = get(ProfessionManager.class);
    }

    // Build \\

    RecipeHandle build(File file, String recipeName) {

        short recipeID = recipeManager.registerRecipeName(recipeName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        String owner = "Recipe '" + recipeName + "' file";
        String stationName = ArpgUtility.validateString(arpg, CraftingSetting.RECIPE_KEY_STATION);

        if (!itemDefinitionManager.getItemHandleFromItemName(stationName).isStation())
            throwException(owner + " belongs to \"" + stationName + "\", which is no station.");

        RecipeData recipeData = new RecipeData(
                recipeName,
                recipeID,
                ArpgUtility.getString(arpg, CraftingSetting.RECIPE_KEY_DISPLAY_NAME, recipeName),
                stationName,
                ArpgUtility.getString(arpg, CraftingSetting.RECIPE_KEY_SECTION, CraftingSetting.RECIPE_SECTION_NONE),
                parseUnlocks(arpg),
                ProgressionArpgUtility.parseRequirementGroups(
                        arpg,
                        owner,
                        tradeManager::getTradeIDFromTradeName,
                        skillManager::getSkillIDFromSkillName,
                        deedManager::getDeedIDFromDeedName,
                        professionManager::getProfessionIDFromProfessionName));

        RecipeHandle recipeHandle = create(RecipeHandle.class);

        recipeHandle.constructor(recipeData);

        return recipeHandle;
    }

    private static String[] parseUnlocks(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, CraftingSetting.RECIPE_KEY_UNLOCKS))
            return new String[0];

        ArpgArrayStruct unlocksArpg = arpg.getAsArray(CraftingSetting.RECIPE_KEY_UNLOCKS);
        String[] unlocks = new String[unlocksArpg.size()];

        for (int i = 0; i < unlocks.length; i++)
            unlocks[i] = unlocksArpg.get(i).getAsString();

        return unlocks;
    }
}

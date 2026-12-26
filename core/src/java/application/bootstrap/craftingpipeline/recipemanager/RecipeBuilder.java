package application.bootstrap.craftingpipeline.recipemanager;

import java.io.File;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.recipe.RecipeData;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.craftingpipeline.recipe.RecipeStepStruct;
import application.bootstrap.craftingpipeline.worktypemanager.WorkTypeManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import application.bootstrap.universepipeline.atommanager.AtomManager;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class RecipeBuilder extends BuilderPackage {

    /*
     * Parses one recipe ARPG file into a RecipeData and wraps it in a RecipeHandle: its "display_name", the "section"
     * it is listed under, and its "requirements" as a profession's are written. A recipe for a drafting table names the
     * "station" it belongs to, an item that is one, and the options of it it "unlocks". One for a thing that is made
     * names what it "makes", an "item" and its "count", the "materials" it takes, the "steps" it goes through, the
     * "trade" that makes it better and the "limit" to how many times over it is made at once. A material lists its
     * "items", each by name or by the file they stand in, or the atom it is the "ore_of", with its "count" or its
     * "kilograms", the item it is "shown" as, needed where no single item is named, and a "label" of its own. A step
     * names its "work" and the "shapes" the piece goes through. Every name is resolved here, so a recipe naming an
     * unknown one fails at boot. Bootstrap-only.
     */

    // Internal
    private RecipeManager recipeManager;
    private ItemDefinitionManager itemDefinitionManager;
    private TradeManager tradeManager;
    private SkillManager skillManager;
    private DeedManager deedManager;
    private ProfessionManager professionManager;
    private AtomManager atomManager;
    private WorkTypeManager workTypeManager;

    // Internal \\

    @Override
    protected void get() {

        this.recipeManager = get(RecipeManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.tradeManager = get(TradeManager.class);
        this.skillManager = get(SkillManager.class);
        this.deedManager = get(DeedManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.atomManager = get(AtomManager.class);
        this.workTypeManager = get(WorkTypeManager.class);
    }

    // Build \\

    RecipeHandle build(File file, String recipeName) {

        short recipeID = recipeManager.registerRecipeName(recipeName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        String owner = "Recipe '" + recipeName + "' file";
        boolean product = ArpgUtility.hasObject(arpg, CraftingSetting.RECIPE_KEY_MAKES);

        RecipeData recipeData = new RecipeData(
                recipeName,
                recipeID,
                ArpgUtility.getString(arpg, CraftingSetting.RECIPE_KEY_DISPLAY_NAME, recipeName),
                product ? CraftingSetting.RECIPE_STATION_NONE : parseStation(arpg, owner),
                ArpgUtility.getString(arpg, CraftingSetting.RECIPE_KEY_SECTION, CraftingSetting.RECIPE_SECTION_NONE),
                parseUnlocks(arpg),
                product ? parseProduct(arpg) : null,
                product ? parseProductCount(arpg, owner) : 0,
                product ? parseMaterials(arpg, owner) : null,
                product ? parseSteps(arpg, owner) : null,
                product ? parseTrade(arpg) : CraftingSetting.RECIPE_TRADE_NONE,
                ArpgUtility.getInt(arpg, CraftingSetting.RECIPE_KEY_LIMIT, 1),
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

    // Station \\

    private String parseStation(ArpgObjectStruct arpg, String owner) {

        String stationName = ArpgUtility.validateString(arpg, CraftingSetting.RECIPE_KEY_STATION);

        if (!itemDefinitionManager.getItemHandleFromItemName(stationName).isStation())
            throwException(owner + " belongs to \"" + stationName + "\", which is no station.");

        return stationName;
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

    // Product \\

    private ItemDefinitionHandle parseProduct(ArpgObjectStruct arpg) {
        return itemDefinitionManager.getItemHandleFromItemName(ArpgUtility.validateString(
                arpg.getAsObject(CraftingSetting.RECIPE_KEY_MAKES), CraftingSetting.RECIPE_KEY_ITEM));
    }

    private int parseProductCount(ArpgObjectStruct arpg, String owner) {

        int count = ArpgUtility.getInt(
                arpg.getAsObject(CraftingSetting.RECIPE_KEY_MAKES), CraftingSetting.RECIPE_KEY_COUNT, 1);

        if (count < 1)
            throwException(owner + " makes " + count + " of its item — it must make 1 or more.");

        return count;
    }

    private short parseTrade(ArpgObjectStruct arpg) {
        return tradeManager.getTradeIDFromTradeName(
                ArpgUtility.validateString(arpg, CraftingSetting.RECIPE_KEY_TRADE));
    }

    // Materials \\

    private RecipeMaterialStruct[] parseMaterials(ArpgObjectStruct arpg, String owner) {

        ArpgArrayStruct materialsArpg = ArpgUtility.validateArray(arpg, CraftingSetting.RECIPE_KEY_MATERIALS);
        RecipeMaterialStruct[] materials = new RecipeMaterialStruct[materialsArpg.size()];

        if (materials.length == 0)
            throwException(owner + " takes no \"materials\".");

        for (int i = 0; i < materials.length; i++)
            materials[i] = parseMaterial(materialsArpg.get(i).getAsObject(), owner);

        return materials;
    }

    private RecipeMaterialStruct parseMaterial(ArpgObjectStruct materialArpg, String owner) {

        boolean weighed = ArpgUtility.hasNumber(materialArpg, CraftingSetting.RECIPE_KEY_KILOGRAMS);
        float amount = weighed
                ? ArpgUtility.validateFloat(materialArpg, CraftingSetting.RECIPE_KEY_KILOGRAMS)
                : ArpgUtility.validateInt(materialArpg, CraftingSetting.RECIPE_KEY_COUNT);
        boolean ore = ArpgUtility.hasString(materialArpg, CraftingSetting.RECIPE_KEY_ORE_OF);
        String[] itemNames = ore ? new String[0] : parseItemNames(materialArpg);
        String shownName = ArpgUtility.hasString(materialArpg, CraftingSetting.RECIPE_KEY_SHOWN) || ore
                ? ArpgUtility.validateString(materialArpg, CraftingSetting.RECIPE_KEY_SHOWN)
                : itemNames[0];
        ItemDefinitionHandle shownItemDefinitionHandle = itemDefinitionManager.getItemHandleFromItemName(shownName);

        if (amount <= 0f)
            throwException(owner + " takes " + amount + " of \"" + shownName + "\" — it must take some.");

        if (ore && !weighed)
            throwException(owner + " takes an ore without saying how many \"kilograms\" of its atom it needs.");

        return new RecipeMaterialStruct(
                itemNames,
                ore
                        ? atomManager.getAtomIDFromAtomName(
                        ArpgUtility.validateString(materialArpg, CraftingSetting.RECIPE_KEY_ORE_OF))
                        : CraftingSetting.RECIPE_ORE_NONE,
                weighed,
                amount,
                shownItemDefinitionHandle,
                ArpgUtility.getString(
                        materialArpg, CraftingSetting.RECIPE_KEY_LABEL, shownItemDefinitionHandle.getDisplayName()));
    }

    private static String[] parseItemNames(ArpgObjectStruct materialArpg) {

        ArpgArrayStruct itemsArpg = ArpgUtility.validateArray(materialArpg, CraftingSetting.RECIPE_KEY_ITEMS);
        String[] itemNames = new String[itemsArpg.size()];

        for (int i = 0; i < itemNames.length; i++)
            itemNames[i] = itemsArpg.get(i).getAsString();

        return itemNames;
    }

    // Steps \\

    private RecipeStepStruct[] parseSteps(ArpgObjectStruct arpg, String owner) {

        ArpgArrayStruct stepsArpg = ArpgUtility.validateArray(arpg, CraftingSetting.RECIPE_KEY_STEPS);
        RecipeStepStruct[] steps = new RecipeStepStruct[stepsArpg.size()];

        if (steps.length == 0)
            throwException(owner + " is made in no \"steps\".");

        boolean heated = false;

        for (int i = 0; i < steps.length; i++) {

            steps[i] = parseStep(stepsArpg.get(i).getAsObject());
            heated |= steps[i].getWorkTypeHandle().isHeating();

            if (steps[i].getWorkTypeHandle().isHot() && !heated)
                throwException(owner + " works its piece hot in step " + (i + 1) + " before any step heats it.");
        }

        return steps;
    }

    private RecipeStepStruct parseStep(ArpgObjectStruct stepArpg) {

        ArpgArrayStruct shapesArpg = ArpgUtility.hasArray(stepArpg, CraftingSetting.RECIPE_KEY_SHAPES)
                ? stepArpg.getAsArray(CraftingSetting.RECIPE_KEY_SHAPES)
                : new ArpgArrayStruct();
        ItemDefinitionHandle[] shapes = new ItemDefinitionHandle[shapesArpg.size()];

        for (int i = 0; i < shapes.length; i++)
            shapes[i] = itemDefinitionManager.getItemHandleFromItemName(shapesArpg.get(i).getAsString());

        return new RecipeStepStruct(
                workTypeManager.getWorkTypeHandleFromWorkTypeName(
                        ArpgUtility.validateString(stepArpg, CraftingSetting.RECIPE_KEY_WORK)),
                shapes);
    }
}

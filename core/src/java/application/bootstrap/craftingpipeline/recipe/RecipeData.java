package application.bootstrap.craftingpipeline.recipe;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.progressionpipeline.profession.RequirementGroupStruct;
import engine.root.DataPackage;

public class RecipeData extends DataPackage {

    /*
     * Immutable recipe: its name and the name it is shown by, the section it is listed under, and the requirement
     * groups that unlock it, any one group in full. A recipe either unlocks options of the station it belongs to, the
     * item name of the table they are drawn at, or makes a thing: an item, so many of it from the materials it takes
     * and as many times over at once as it allows, through its steps in order, trained by its trade. Owned by
     * RecipeHandle.
     */

    // Identity
    private final String recipeName;
    private final short recipeID;
    private final String displayName;

    // Station
    private final String stationName;
    private final String section;

    // Unlocks
    private final String[] unlocks;

    // Product
    private final ItemDefinitionHandle productItemDefinitionHandle;
    private final int productCount;
    private final RecipeMaterialStruct[] materials;
    private final RecipeStepStruct[] steps;
    private final short tradeID;
    private final int batchLimit;

    // Requirements
    private final RequirementGroupStruct[] requirementGroups;

    // Constructor \\

    public RecipeData(
            String recipeName,
            short recipeID,
            String displayName,
            String stationName,
            String section,
            String[] unlocks,
            ItemDefinitionHandle productItemDefinitionHandle,
            int productCount,
            RecipeMaterialStruct[] materials,
            RecipeStepStruct[] steps,
            short tradeID,
            int batchLimit,
            RequirementGroupStruct[] requirementGroups) {

        // Identity
        this.recipeName = recipeName;
        this.recipeID = recipeID;
        this.displayName = displayName;

        // Station
        this.stationName = stationName;
        this.section = section;

        // Unlocks
        this.unlocks = unlocks;

        // Product
        this.productItemDefinitionHandle = productItemDefinitionHandle;
        this.productCount = productCount;
        this.materials = materials;
        this.steps = steps;
        this.tradeID = tradeID;
        this.batchLimit = batchLimit;

        // Requirements
        this.requirementGroups = requirementGroups;
    }

    // Accessible \\

    public String getRecipeName() {
        return recipeName;
    }

    public short getRecipeID() {
        return recipeID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getStationName() {
        return stationName;
    }

    public String getSection() {
        return section;
    }

    public String[] getUnlocks() {
        return unlocks;
    }

    public ItemDefinitionHandle getProduct() {
        return productItemDefinitionHandle;
    }

    public int getProductCount() {
        return productCount;
    }

    public RecipeMaterialStruct[] getMaterials() {
        return materials;
    }

    public RecipeStepStruct[] getSteps() {
        return steps;
    }

    public short getTradeID() {
        return tradeID;
    }

    public int getBatchLimit() {
        return batchLimit;
    }

    public RequirementGroupStruct[] getRequirementGroups() {
        return requirementGroups;
    }
}

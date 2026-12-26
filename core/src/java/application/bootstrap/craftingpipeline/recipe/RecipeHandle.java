package application.bootstrap.craftingpipeline.recipe;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.progressionpipeline.profession.RequirementGroupStruct;
import engine.root.HandlePackage;

public class RecipeHandle extends HandlePackage {

    /*
     * Persistent recipe. Wraps RecipeData and delegates all access through
     * it.
     */

    // Internal
    private RecipeData recipeData;

    // Constructor \\

    public void constructor(RecipeData recipeData) {
        this.recipeData = recipeData;
    }

    // Accessible \\

    public String getRecipeName() {
        return recipeData.getRecipeName();
    }

    public short getRecipeID() {
        return recipeData.getRecipeID();
    }

    public String getDisplayName() {
        return recipeData.getDisplayName();
    }

    public String getStationName() {
        return recipeData.getStationName();
    }

    public String getSection() {
        return recipeData.getSection();
    }

    public int getUnlockCount() {
        return recipeData.getUnlocks().length;
    }

    public String getUnlock(int index) {
        return recipeData.getUnlocks()[index];
    }

    public boolean hasProduct() {
        return recipeData.getProduct() != null;
    }

    public ItemDefinitionHandle getProduct() {
        return recipeData.getProduct();
    }

    public int getProductCount() {
        return recipeData.getProductCount();
    }

    public RecipeMaterialStruct[] getMaterials() {
        return recipeData.getMaterials();
    }

    public int getStepCount() {
        return recipeData.getSteps().length;
    }

    public RecipeStepStruct getStep(int index) {
        return recipeData.getSteps()[index];
    }

    public short getTradeID() {
        return recipeData.getTradeID();
    }

    public int getBatchLimit() {
        return recipeData.getBatchLimit();
    }

    public RequirementGroupStruct[] getRequirementGroups() {
        return recipeData.getRequirementGroups();
    }
}

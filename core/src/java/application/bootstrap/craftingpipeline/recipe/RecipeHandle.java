package application.bootstrap.craftingpipeline.recipe;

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

    public RecipeData getRecipeData() {
        return recipeData;
    }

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

    public RequirementGroupStruct[] getRequirementGroups() {
        return recipeData.getRequirementGroups();
    }
}

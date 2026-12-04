package application.bootstrap.craftingpipeline.recipe;

import application.bootstrap.progressionpipeline.profession.RequirementGroupStruct;
import engine.root.DataPackage;

public class RecipeData extends DataPackage {

    /*
     * Immutable recipe: its name and the name it is shown by, the station it
     * belongs to (the item name of the table it is listed at) and the section
     * it is listed under there, the options of that station it unlocks, and
     * the requirement groups that unlock it, any one group in full. Owned by
     * RecipeHandle.
     */

    // Identity
    private final String recipeName;
    private final short recipeID;
    private final String displayName;

    // Station
    private final String stationName;
    private final String section;

    // Unlocks — the options of a station this recipe lets a being use
    private final String[] unlocks;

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

    public RequirementGroupStruct[] getRequirementGroups() {
        return requirementGroups;
    }
}

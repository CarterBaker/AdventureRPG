package application.bootstrap.craftingpipeline.recipemanager;

import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecipeManager extends ManagerPackage {

    /*
     * Owns the recipe palette. Every recipe is loaded in awake(), and every
     * station's recipes and every station option's unlocking recipes are
     * indexed by name once all are loaded, so a station lists its recipes and
     * a lock is answered without a search. Recipe IDs are assigned in
     * registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> recipeName2RecipeID;
    private ObjectArrayList<RecipeHandle> recipeID2RecipeHandle;

    // Index — recipe IDs by the station they belong to and by every option they unlock
    private Object2ObjectOpenHashMap<String, IntArrayList> stationName2RecipeIDs;
    private Object2ObjectOpenHashMap<String, IntArrayList> unlockName2RecipeIDs;
    private IntArrayList noRecipes;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.recipeName2RecipeID = RegistryUtility.createNameIndex();
        this.recipeID2RecipeHandle = RegistryUtility.createPalette();

        // Index
        this.stationName2RecipeIDs = new Object2ObjectOpenHashMap<>();
        this.unlockName2RecipeIDs = new Object2ObjectOpenHashMap<>();
        this.noRecipes = new IntArrayList();

        create(RecipeLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
        indexRecipes();
    }

    // Management \\

    short registerRecipeName(String recipeName) {
        return (short) RegistryUtility.registerID(
                recipeName2RecipeID, recipeID2RecipeHandle, recipeName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addRecipeHandle(RecipeHandle recipeHandle) {

        short recipeID = recipeHandle.getRecipeID();

        if (recipeID2RecipeHandle.get(recipeID) != null)
            throwException("Duplicate recipe name: '" + recipeHandle.getRecipeName()
                    + "' was registered more than once");

        recipeID2RecipeHandle.set(recipeID, recipeHandle);
    }

    // Every recipe filed under its station and under every option it unlocks, in registration order
    private void indexRecipes() {

        for (int recipeID = EngineSetting.REGISTRY_RESERVED_ID + 1; recipeID < recipeID2RecipeHandle.size();
                recipeID++) {

            RecipeHandle recipeHandle = recipeID2RecipeHandle.get(recipeID);

            stationName2RecipeIDs.computeIfAbsent(recipeHandle.getStationName(), name -> new IntArrayList())
                    .add(recipeID);

            for (int i = 0; i < recipeHandle.getUnlockCount(); i++)
                unlockName2RecipeIDs.computeIfAbsent(recipeHandle.getUnlock(i), name -> new IntArrayList())
                        .add(recipeID);
        }
    }

    // Accessible \\

    public RecipeHandle getRecipeHandleFromRecipeID(int recipeID) {
        return recipeID2RecipeHandle.get(recipeID);
    }

    public RecipeHandle findRecipe(String recipeName) {
        return RegistryUtility.getHandle(recipeName2RecipeID, recipeID2RecipeHandle, recipeName);
    }

    // The IDs of every recipe of a station, in registration order, none for a station with none
    public IntArrayList getStationRecipeIDs(String stationName) {
        return stationName2RecipeIDs.getOrDefault(stationName, noRecipes);
    }

    // The IDs of every recipe that unlocks a station option, none for an option nothing locks
    public IntArrayList getUnlockRecipeIDs(String unlockName) {
        return unlockName2RecipeIDs.getOrDefault(unlockName, noRecipes);
    }
}

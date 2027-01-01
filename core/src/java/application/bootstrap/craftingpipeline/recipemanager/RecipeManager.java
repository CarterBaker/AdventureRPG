package application.bootstrap.craftingpipeline.recipemanager;

import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecipeManager extends ManagerPackage {

    /*
     * Owns the recipe palette. Every recipe is loaded in awake(), and once all are, a drafting table's recipes, the
     * recipes unlocking each of its options, the recipes any step of which is done at a workshop station and the one a
     * thing is made by are indexed by name, so a station lists its recipes and a lock is answered without a search.
     * Recipe IDs are assigned in registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> recipeName2RecipeID;
    private ObjectArrayList<RecipeHandle> recipeID2RecipeHandle;

    // Index
    private Object2ObjectOpenHashMap<String, IntArrayList> stationName2RecipeIDs;
    private Object2ObjectOpenHashMap<String, IntArrayList> unlockName2RecipeIDs;
    private Object2ObjectOpenHashMap<String, IntArrayList> workshopName2RecipeIDs;
    private Int2IntOpenHashMap productItemID2RecipeID;
    private IntArrayList noRecipes;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.recipeName2RecipeID = RegistryUtility.createNameIndex();
        this.recipeID2RecipeHandle = RegistryUtility.createPalette();

        // Index
        this.stationName2RecipeIDs = new Object2ObjectOpenHashMap<>();
        this.unlockName2RecipeIDs = new Object2ObjectOpenHashMap<>();
        this.workshopName2RecipeIDs = new Object2ObjectOpenHashMap<>();
        this.productItemID2RecipeID = new Int2IntOpenHashMap();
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

    private void indexRecipes() {
        for (int recipeID = EngineSetting.REGISTRY_RESERVED_ID + 1; recipeID < recipeID2RecipeHandle.size();
                recipeID++) {

            RecipeHandle recipeHandle = recipeID2RecipeHandle.get(recipeID);

            if (recipeHandle.hasProduct())
                indexProduct(recipeHandle);
            else
                indexUnlocks(recipeHandle);
        }
    }

    private void indexUnlocks(RecipeHandle recipeHandle) {

        addIndex(stationName2RecipeIDs, recipeHandle.getStationName(), recipeHandle.getRecipeID());

        for (int i = 0; i < recipeHandle.getUnlockCount(); i++)
            addIndex(unlockName2RecipeIDs, recipeHandle.getUnlock(i), recipeHandle.getRecipeID());
    }

    private void indexProduct(RecipeHandle recipeHandle) {

        productItemID2RecipeID.putIfAbsent(recipeHandle.getProduct().getItemID(), recipeHandle.getRecipeID());

        for (int i = 0; i < recipeHandle.getStepCount(); i++)
            for (String stationName : recipeHandle.getStep(i).getWorkTypeHandle().getStationNames())
                addIndex(workshopName2RecipeIDs, stationName, recipeHandle.getRecipeID());
    }

    private void addIndex(
            Object2ObjectOpenHashMap<String, IntArrayList> name2RecipeIDs,
            String name,
            int recipeID) {

        IntArrayList recipeIDs = name2RecipeIDs.computeIfAbsent(name, key -> new IntArrayList());

        if (!recipeIDs.contains(recipeID))
            recipeIDs.add(recipeID);
    }

    // Accessible \\

    public RecipeHandle getRecipeHandleFromRecipeID(int recipeID) {
        return recipeID2RecipeHandle.get(recipeID);
    }

    public int getRecipeIDCount() {
        return recipeID2RecipeHandle.size();
    }

    public IntArrayList getStationRecipeIDs(String stationName) {
        return stationName2RecipeIDs.getOrDefault(stationName, noRecipes);
    }

    public IntArrayList getWorkshopRecipeIDs(String stationName) {
        return workshopName2RecipeIDs.getOrDefault(stationName, noRecipes);
    }

    public RecipeHandle findRecipeMaking(int itemID) {
        return recipeID2RecipeHandle.get(productItemID2RecipeID.get(itemID));
    }

    public RecipeHandle findRecipe(String recipeName) {
        return RegistryUtility.getHandle(recipeName2RecipeID, recipeID2RecipeHandle, recipeName);
    }

    public IntArrayList getUnlockRecipeIDs(String unlockName) {
        return unlockName2RecipeIDs.getOrDefault(unlockName, noRecipes);
    }
}

package application.bootstrap.craftingpipeline.workshopmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.craftingmanager.CraftingManager;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.craftingpipeline.recipemanager.RecipeManager;
import application.bootstrap.craftingpipeline.work.WorkKind;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ChoiceBranch extends BranchPackage {

    /*
     * Works out for WorkshopManager what the things laid on a station are to become when nobody has said: the recipe a
     * being knows that begins there with the tool in its hand, whose main material lies there and whose others are at
     * hand, the one that uses the most of what was laid winning. Also answers which recipes a being knows, which things
     * could be used at a station at all, and which can be mended or taken apart. Everything is read from the last look
     * MaterialBranch took around.
     */

    // Internal
    private RecipeManager recipeManager;
    private CraftingManager craftingManager;
    private MaterialBranch materialBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.recipeManager = get(RecipeManager.class);
        this.craftingManager = get(CraftingManager.class);
        this.materialBranch = get(MaterialBranch.class);
    }

    // Choose \\

    RecipeHandle choose(EntityInstance entityInstance, StationStruct stationStruct, short toolTypeID) {

        String stationName = stationStruct.getItemDefinitionHandle().getItemName();
        IntArrayList recipeIDs = recipeManager.getWorkshopRecipeIDs(stationName);
        RecipeHandle chosenRecipeHandle = null;
        float chosenUse = 0f;

        for (int i = 0; i < recipeIDs.size(); i++) {

            RecipeHandle recipeHandle = recipeManager.getRecipeHandleFromRecipeID(recipeIDs.getInt(i));
            WorkTypeHandle workTypeHandle = recipeHandle.getStep(0).getWorkTypeHandle();

            if (workTypeHandle.getToolTypeID() != toolTypeID || !workTypeHandle.isDoneAt(stationName))
                continue;

            float use = measureUse(recipeHandle);

            if (use <= chosenUse || materialBranch.countBatches(recipeHandle, 1) < 1
                    || !isKnown(entityInstance, recipeHandle))
                continue;

            chosenRecipeHandle = recipeHandle;
            chosenUse = use;
        }

        return chosenRecipeHandle;
    }

    private float measureUse(RecipeHandle recipeHandle) {

        float use = 0f;

        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials()) {

            float laid = materialBranch.count(recipeMaterialStruct, true) + CraftingSetting.MATERIAL_EPSILON;

            if (laid >= recipeMaterialStruct.getAmount())
                use += recipeMaterialStruct.getAmount();
            else if (recipeMaterialStruct == recipeHandle.getMaterials()[0])
                return 0f;
        }

        return use;
    }

    int countLaidBatches(RecipeHandle recipeHandle) {

        RecipeMaterialStruct recipeMaterialStruct = recipeHandle.getMaterials()[0];

        return Math.clamp((int) ((materialBranch.count(recipeMaterialStruct, true) + CraftingSetting.MATERIAL_EPSILON)
                / recipeMaterialStruct.getAmount()), 1, recipeHandle.getBatchLimit());
    }

    // Known \\

    boolean isKnown(EntityInstance entityInstance, RecipeHandle recipeHandle) {
        return craftingManager.isUnlocked(entityInstance, recipeHandle);
    }

    // Use \\

    boolean isUsedAt(String stationName, ItemInstance itemInstance) {

        IntArrayList recipeIDs = recipeManager.getWorkshopRecipeIDs(stationName);

        for (int i = 0; i < recipeIDs.size(); i++)
            for (RecipeMaterialStruct recipeMaterialStruct
                    : recipeManager.getRecipeHandleFromRecipeID(recipeIDs.getInt(i)).getMaterials())
                if (materialBranch.resolveWorth(recipeMaterialStruct, itemInstance) > 0f)
                    return true;

        return false;
    }

    // Tend \\

    RecipeHandle findTendRecipe(ItemInstance itemInstance) {

        if (itemInstance.isUnpaid() || itemInstance.getStackCount() > 1
                || itemInstance.hasContainer() && (!itemInstance.getContainerInstance().isEmpty()
                        || itemInstance.getWork() != null))
            return null;

        RecipeHandle recipeHandle =
                recipeManager.findRecipeMaking(itemInstance.getItemDefinitionHandle().getItemID());

        return recipeHandle != null && recipeHandle.getProductCount() == 1
                && recipeHandle.getStep(recipeHandle.getStepCount() - 1).getWorkTypeHandle().getStrokeCount() > 0
                ? recipeHandle
                : null;
    }

    boolean isWorn(ItemInstance itemInstance) {
        return itemInstance.getItemDefinitionHandle().isGear()
                && itemInstance.getCondition() < ProgressionSetting.CONDITION_NEW;
    }

    void collectTendable(WorkKind workKind, ObjectArrayList<ItemInstance> out) {
        for (int i = 0; i < materialBranch.getSourceCount(); i++) {

            ItemInstance itemInstance = materialBranch.getSource(i);

            RecipeHandle recipeHandle = findTendRecipe(itemInstance);

            if (recipeHandle != null
                    && (workKind == WorkKind.PART ? givesBack(recipeHandle) : isWorn(itemInstance)))
                out.add(itemInstance);
        }
    }

    private boolean givesBack(RecipeHandle recipeHandle) {

        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials())
            if (materialBranch.resolvePartCount(recipeMaterialStruct) > 0)
                return true;

        return false;
    }
}

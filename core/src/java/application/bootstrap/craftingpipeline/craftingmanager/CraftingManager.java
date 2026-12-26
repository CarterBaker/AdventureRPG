package application.bootstrap.craftingpipeline.craftingmanager;

import java.io.File;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftBlueprintStruct;
import application.bootstrap.craftingpipeline.drafting.DraftSessionInstance;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipemanager.RecipeManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemBlueprintStruct;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class CraftingManager extends ManagerPackage {

    /*
     * The one standard way a station's options are unlocked. A recipe is
     * unlocked for a being once it meets any one of its requirement groups —
     * its level, trades, skills, deeds, morality and professions, read by
     * ProgressionManager exactly as a profession's are — and is open to all
     * when it has none. A station's option, such as a fitting at the drafting
     * table, is locked when recipes unlock it and the being has unlocked none
     * of them; an option no recipe names is open to all, so the game is whole
     * before any recipe is written, unless it names a discovery to fall back
     * on, as a structure does: then it opens once the being has found
     * anything at or under that path. Recipes always decide where they exist,
     * so a great castle can ask for many of its rooms, a talk with an
     * architect or anything else a requirement reads. Nothing is locked for
     * no being, as at the editor's table. How recipes are crafted is not
     * decided yet. It also holds the core every drafting table shares
     * (DraftingBranch), the ship's and the structure's alike, and copies the
     * design a blueprint carries into the library its table draws from.
     */

    // Internal
    private RecipeManager recipeManager;
    private DraftingBranch draftingBranch;
    private ProgressionManager progressionManager;
    private SaveManager saveManager;

    // Blueprints
    private int copiedCount;

    // Scratch
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.stringBuilder = new StringBuilder();

        // Branches
        this.draftingBranch = create(DraftingBranch.class);
    }

    @Override
    protected void get() {

        this.recipeManager = get(RecipeManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.saveManager = get(SaveManager.class);
    }

    // Unlocks \\

    public boolean isUnlocked(EntityInstance entityInstance, RecipeHandle recipeHandle) {
        return progressionManager.meetsRequirements(entityInstance, recipeHandle.getRequirementGroups());
    }

    public boolean isLocked(EntityInstance entityInstance, String unlockName) {
        return isLocked(entityInstance, unlockName, null);
    }

    public boolean isLocked(EntityInstance entityInstance, String unlockName, String discoveryName) {

        if (entityInstance == null)
            return false;

        IntArrayList recipeIDs = recipeManager.getUnlockRecipeIDs(unlockName);

        if (recipeIDs.isEmpty())
            return discoveryName != null && progressionManager.getDiscoveryCount(entityInstance, discoveryName) == 0;

        for (int i = 0; i < recipeIDs.size(); i++)
            if (isUnlocked(entityInstance, recipeManager.getRecipeHandleFromRecipeID(recipeIDs.getInt(i))))
                return false;

        return true;
    }

    public String describeLock(String unlockName) {
        return describeLock(unlockName, null);
    }

    public String describeLock(String unlockName, String discoveryName) {

        IntArrayList recipeIDs = recipeManager.getUnlockRecipeIDs(unlockName);

        stringBuilder.setLength(0);

        if (recipeIDs.isEmpty() && discoveryName != null)
            stringBuilder.append(progressionManager.describeDiscovery(discoveryName));

        for (int i = 0; i < recipeIDs.size(); i++) {

            if (i > 0)
                stringBuilder.append(CraftingSetting.REQUIREMENT_TEXT_OR);

            stringBuilder.append(progressionManager.describeRequirements(
                    recipeManager.getRecipeHandleFromRecipeID(recipeIDs.getInt(i)).getRequirementGroups()));
        }

        return stringBuilder.toString();
    }

    // Blueprints \\

    public boolean hasBlueprint(ItemBlueprintStruct itemBlueprintStruct) {
        return saveManager.hasLibraryEntry(itemBlueprintStruct.getLibrary(), itemBlueprintStruct.getDesignName());
    }

    public boolean copyBlueprint(ItemBlueprintStruct itemBlueprintStruct) {

        if (hasBlueprint(itemBlueprintStruct))
            return false;

        File file = ArpgUtility.resolveFile(
                new File(EngineSetting.ASSET_ROOT_PATH), itemBlueprintStruct.getSourceName());

        if (!file.isFile())
            throwException("Blueprint \"" + itemBlueprintStruct.getDesignName()
                    + "\" copies a design no asset holds: " + file.getPath());

        if (!saveManager.writeLibraryEntry(
                itemBlueprintStruct.getLibrary(), itemBlueprintStruct.getDesignName(), ArpgUtility.loadObject(file)))
            return false;

        copiedCount++;

        return true;
    }

    public int getCopiedCount() {
        return copiedCount;
    }

    // Drafting \\

    public <B extends DraftBlueprintStruct<B>> boolean undoDraft(DraftSessionInstance<B> session) {
        return draftingBranch.undo(session);
    }

    public <B extends DraftBlueprintStruct<B>> boolean redoDraft(DraftSessionInstance<B> session) {
        return draftingBranch.redo(session);
    }

    public <B extends DraftBlueprintStruct<B>> B renameDraft(DraftSessionInstance<B> session, String displayName) {
        return draftingBranch.rename(session, displayName);
    }

    // Accessible \\

    public IntArrayList getStationRecipeIDs(String stationName) {
        return recipeManager.getStationRecipeIDs(stationName);
    }
}

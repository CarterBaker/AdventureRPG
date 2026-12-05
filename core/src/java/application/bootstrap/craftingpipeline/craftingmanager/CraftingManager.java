package application.bootstrap.craftingpipeline.craftingmanager;

import application.bootstrap.craftingpipeline.drafting.DraftBlueprintStruct;
import application.bootstrap.craftingpipeline.drafting.DraftSessionInstance;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipemanager.RecipeManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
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
     * (DraftingBranch), the ship's and the structure's alike.
     */

    // Internal
    private RecipeManager recipeManager;
    private DraftingBranch draftingBranch;
    private ProgressionManager progressionManager;

    // Scratch
    private StringBuilder lockText;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.lockText = new StringBuilder();

        // Branches
        this.draftingBranch = create(DraftingBranch.class);
    }

    @Override
    protected void get() {
        this.recipeManager = get(RecipeManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    // Unlocks \\

    public boolean isUnlocked(EntityInstance entity, RecipeHandle recipeHandle) {
        return progressionManager.meetsRequirements(entity, recipeHandle.getRequirementGroups());
    }

    // True when a station option is locked for a being: recipes unlock it and it has unlocked none; never for no
    // being
    public boolean isLocked(EntityInstance entity, String unlockName) {
        return isLocked(entity, unlockName, null);
    }

    // As isLocked, an option no recipe names staying locked until the being has found anything at or under the
    // discovery path given, null for none
    public boolean isLocked(EntityInstance entity, String unlockName, String discoveryName) {

        if (entity == null)
            return false;

        IntArrayList recipeIDs = recipeManager.getUnlockRecipeIDs(unlockName);

        if (recipeIDs.isEmpty())
            return discoveryName != null && progressionManager.getDiscoveryCount(entity, discoveryName) == 0;

        for (int i = 0; i < recipeIDs.size(); i++)
            if (isUnlocked(entity, recipeManager.getRecipeHandleFromRecipeID(recipeIDs.getInt(i))))
                return false;

        return true;
    }

    // What unlocks a station option, in words: every unlocking recipe's requirements offered as choices
    public String describeLock(String unlockName) {
        return describeLock(unlockName, null);
    }

    // As describeLock, the discovery path given standing for the recipes when none names the option
    public String describeLock(String unlockName, String discoveryName) {

        IntArrayList recipeIDs = recipeManager.getUnlockRecipeIDs(unlockName);

        lockText.setLength(0);

        if (recipeIDs.isEmpty() && discoveryName != null)
            lockText.append(progressionManager.describeDiscovery(discoveryName));

        for (int i = 0; i < recipeIDs.size(); i++) {

            if (i > 0)
                lockText.append(EngineSetting.REQUIREMENT_TEXT_OR);

            lockText.append(progressionManager.describeRequirements(
                    recipeManager.getRecipeHandleFromRecipeID(recipeIDs.getInt(i)).getRequirementGroups()));
        }

        return lockText.toString();
    }

    // Drafting \\

    public <B extends DraftBlueprintStruct<B>> boolean undoDraft(DraftSessionInstance<B> session) {
        return draftingBranch.undo(session);
    }

    public <B extends DraftBlueprintStruct<B>> boolean redoDraft(DraftSessionInstance<B> session) {
        return draftingBranch.redo(session);
    }

    // The blueprint as it stood before the name typed was put on it, null when the name did not change it
    public <B extends DraftBlueprintStruct<B>> B renameDraft(DraftSessionInstance<B> session, String displayName) {
        return draftingBranch.rename(session, displayName);
    }

    // Accessible \\

    // Every recipe of a station, in registration order
    public IntArrayList getStationRecipeIDs(String stationName) {
        return recipeManager.getStationRecipeIDs(stationName);
    }

    public RecipeHandle getRecipeHandle(int recipeID) {
        return recipeManager.getRecipeHandleFromRecipeID(recipeID);
    }
}

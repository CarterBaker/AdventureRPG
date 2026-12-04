package application.bootstrap.craftingpipeline.craftingmanager;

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
     * before any recipe is written. Nothing is locked for no being, as at the
     * editor's table. How recipes are crafted is not decided yet.
     */

    // Internal
    private RecipeManager recipeManager;
    private ProgressionManager progressionManager;

    // Scratch
    private StringBuilder lockText;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.lockText = new StringBuilder();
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

        if (entity == null)
            return false;

        IntArrayList recipeIDs = recipeManager.getUnlockRecipeIDs(unlockName);

        for (int i = 0; i < recipeIDs.size(); i++)
            if (isUnlocked(entity, recipeManager.getRecipeHandleFromRecipeID(recipeIDs.getInt(i))))
                return false;

        return !recipeIDs.isEmpty();
    }

    // What unlocks a station option, in words: every unlocking recipe's requirements offered as choices
    public String describeLock(String unlockName) {

        IntArrayList recipeIDs = recipeManager.getUnlockRecipeIDs(unlockName);

        lockText.setLength(0);

        for (int i = 0; i < recipeIDs.size(); i++) {

            if (i > 0)
                lockText.append(EngineSetting.REQUIREMENT_TEXT_OR);

            lockText.append(progressionManager.describeRequirements(
                    recipeManager.getRecipeHandleFromRecipeID(recipeIDs.getInt(i)).getRequirementGroups()));
        }

        return lockText.toString();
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

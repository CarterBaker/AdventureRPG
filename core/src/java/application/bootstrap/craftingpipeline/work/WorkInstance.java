package application.bootstrap.craftingpipeline.work;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeStepStruct;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.itempipeline.item.ItemInstance;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorkInstance extends InstancePackage {

    /*
     * Something being made, mended or taken apart, held by the station it lies on and saved with it. Knows its recipe,
     * how many times over it is made at once, the look it is to have, the piece standing for it on the station and what
     * was spent on it, given back if it is given up. Until the piece is there it is only planned. It stands at one step
     * with so many strokes done, and a step that goes on by itself is timed from when it began, so nothing runs while
     * nobody looks. A piece that was heated cools from the moment it left the fire; one too cold to work is sent back
     * to be heated, its step waiting where it was. Care is how cleanly each stroke by hand was struck, and an automatic
     * one is worked by its maker without being asked.
     */

    // Identity
    private RecipeHandle recipeHandle;
    private WorkKind workKind;
    private WorkTypeHandle tendWorkTypeHandle;

    // Order
    private int batchCount;
    private long look;
    private boolean automatic;

    // Piece
    private ItemInstance pieceItemInstance;
    private ObjectArrayList<ItemInstance> spentItems;

    // Progress
    private int step;
    private int strokeCount;
    private int heatingStrokeCount;
    private float care;
    private long startMillis;

    // Heat
    private boolean reheating;
    private long heatedMillis;

    // Constructor \\

    public void constructor(
            RecipeHandle recipeHandle,
            WorkKind workKind,
            WorkTypeHandle tendWorkTypeHandle,
            int batchCount,
            long look) {

        // Identity
        this.recipeHandle = recipeHandle;
        this.workKind = workKind;
        this.tendWorkTypeHandle = tendWorkTypeHandle;

        // Order
        this.batchCount = batchCount;
        this.look = look;

        // Piece
        this.spentItems = new ObjectArrayList<>();

        // Progress
        this.startMillis = CraftingSetting.WORK_TIME_NONE;

        // Heat
        this.heatedMillis = CraftingSetting.WORK_TIME_NONE;
    }

    public void restore(
            int step,
            int strokeCount,
            int heatingStrokeCount,
            float care,
            long startMillis,
            boolean reheating,
            long heatedMillis) {

        // Progress
        this.step = step;
        this.strokeCount = strokeCount;
        this.heatingStrokeCount = heatingStrokeCount;
        this.care = care;
        this.startMillis = startMillis;

        // Heat
        this.reheating = reheating;
        this.heatedMillis = heatedMillis;
    }

    // Steps \\

    public int getStepCount() {
        return workKind == WorkKind.MAKE ? recipeHandle.getStepCount() : 1;
    }

    public WorkTypeHandle getStepWorkType() {
        return workKind == WorkKind.MAKE ? recipeHandle.getStep(step).getWorkTypeHandle() : tendWorkTypeHandle;
    }

    public WorkTypeHandle getWorkType() {
        return reheating ? recipeHandle.getStep(findHeatingStep()).getWorkTypeHandle() : getStepWorkType();
    }

    public RecipeStepStruct getRecipeStep() {
        return workKind == WorkKind.MAKE ? recipeHandle.getStep(step) : null;
    }

    private int findHeatingStep() {

        for (int i = step - 1; i > 0; i--)
            if (recipeHandle.getStep(i).getWorkTypeHandle().isHeating())
                return i;

        return 0;
    }

    public boolean isFinished() {
        return step == getStepCount();
    }

    public void advance(long millis) {

        this.startMillis = CraftingSetting.WORK_TIME_NONE;

        if (getWorkType().isHeating())
            this.heatedMillis = millis;

        if (reheating) {
            this.reheating = false;
            this.heatingStrokeCount = 0;
            return;
        }

        step++;
        this.strokeCount = 0;
    }

    // Strokes \\

    public void stroke(float care) {

        this.care += care;

        if (reheating)
            heatingStrokeCount++;
        else
            strokeCount++;
    }

    public int getStrokeCount() {
        return reheating ? heatingStrokeCount : strokeCount;
    }

    public int getStepStrokeCount() {
        return strokeCount;
    }

    public int getHeatingStrokeCount() {
        return heatingStrokeCount;
    }

    public boolean isStruckOut() {
        return getStrokeCount() >= getWorkType().getStrokeCount();
    }

    public float getStepShare() {

        int strokes = getStepWorkType().getStrokeCount();

        return strokes == 0 ? 0f : (float) strokeCount / strokes;
    }

    public float getCare() {
        return care;
    }

    public float getCareShare() {

        int strokes = 0;

        for (int i = 0; i < recipeHandle.getStepCount(); i++)
            strokes += recipeHandle.getStep(i).getWorkTypeHandle().getStrokeCount();

        return strokes == 0 ? 0f : Math.min(1f, care / strokes);
    }

    // Time \\

    public void start(long millis) {
        this.startMillis = millis;
    }

    public boolean isGoing() {
        return startMillis != CraftingSetting.WORK_TIME_NONE;
    }

    public long getStartMillis() {
        return startMillis;
    }

    public float getGoingShare(long millis) {
        return isGoing()
                ? Math.clamp(
                (millis - startMillis) / (getWorkType().getSeconds() * EngineSetting.MILLIS_PER_SECOND_FLOAT), 0f, 1f)
                : 0f;
    }

    // Heat \\

    public float getHeat(long millis) {

        if (isGoing() && getWorkType().isHeating())
            return getGoingShare(millis);

        if (heatedMillis == CraftingSetting.WORK_TIME_NONE)
            return 0f;

        return Math.clamp(1f - (millis - heatedMillis)
                / (CraftingSetting.WORK_COOLING_SECONDS * EngineSetting.MILLIS_PER_SECOND_FLOAT), 0f, 1f);
    }

    public void sendBack() {
        this.reheating = true;
    }

    public boolean isReheating() {
        return reheating;
    }

    public long getHeatedMillis() {
        return heatedMillis;
    }

    // Accessible \\

    public RecipeHandle getRecipeHandle() {
        return recipeHandle;
    }

    public WorkKind getWorkKind() {
        return workKind;
    }

    public int getBatchCount() {
        return batchCount;
    }

    public void setBatchCount(int batchCount) {
        this.batchCount = batchCount;
    }

    public long getLook() {
        return look;
    }

    public boolean isAutomatic() {
        return automatic;
    }

    public void setAutomatic(boolean automatic) {
        this.automatic = automatic;
    }

    public boolean isBegun() {
        return pieceItemInstance != null;
    }

    public ItemInstance getPiece() {
        return pieceItemInstance;
    }

    public void setPiece(ItemInstance pieceItemInstance) {
        this.pieceItemInstance = pieceItemInstance;
    }

    public ObjectArrayList<ItemInstance> getSpentItems() {
        return spentItems;
    }

    public int getStep() {
        return step;
    }
}

package application.bootstrap.craftingpipeline.workshopmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.work.WorkKind;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NoteBranch extends BranchPackage {

    /*
     * Tells a being in a few words what a station it looks at is ready for, for WorkshopManager: what is being made
     * there and the one thing to do next, what is missing for it, or, with nothing begun, what the things laid there
     * would make with the tool in its hand.
     */

    // Internal
    private ClockManager clockManager;
    private WorkshopManager workshopManager;
    private StationBranch stationBranch;
    private MaterialBranch materialBranch;
    private ChoiceBranch choiceBranch;

    // Scratch
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.workshopManager = get(WorkshopManager.class);
        this.stationBranch = get(StationBranch.class);
        this.materialBranch = get(MaterialBranch.class);
        this.choiceBranch = get(ChoiceBranch.class);
    }

    // Describe \\

    String describe(EntityInstance entityInstance, StationStruct stationStruct, boolean open) {

        WorkInstance workInstance = stationBranch.findWork(stationStruct);

        stringBuilder.setLength(0);
        materialBranch.survey(entityInstance, stationStruct);

        if (workInstance == null)
            appendLaid(entityInstance, stationStruct, open);
        else if (!workInstance.isBegun())
            appendPlanned(entityInstance, stationStruct, workInstance.getRecipeHandle());
        else
            appendBegun(entityInstance, stationStruct, workInstance);

        return stringBuilder.toString();
    }

    // Laid \\

    private void appendLaid(EntityInstance entityInstance, StationStruct stationStruct, boolean open) {

        RecipeHandle recipeHandle = findLaidRecipe(entityInstance, stationStruct);

        if (recipeHandle != null) {
            stringBuilder.append(recipeHandle.getDisplayName());
            appendNext(entityInstance, stationStruct, recipeHandle.getStep(0).getWorkTypeHandle());
            return;
        }

        if (open)
            return;

        stringBuilder.append(stationStruct.getItemDefinitionHandle().getDisplayName())
                .append(CraftingSetting.NOTE_SENTENCE)
                .append(materialBranch.getLaidCount() == 0 ? CraftingSetting.NOTE_EMPTY : CraftingSetting.NOTE_LAID);
    }

    private RecipeHandle findLaidRecipe(EntityInstance entityInstance, StationStruct stationStruct) {

        if (materialBranch.getLaidCount() == 0)
            return null;

        RecipeHandle recipeHandle = choiceBranch.choose(entityInstance, stationStruct,
                WorkshopManager.toToolTypeID(entityInstance.getInventoryHandle().getMainHand()));
        ObjectArrayList<WorkTypeHandle> workTypeHandles = workshopManager.getWorkTypes(stationStruct);

        for (int i = 0; i < workTypeHandles.size() && recipeHandle == null; i++)
            recipeHandle = choiceBranch.choose(entityInstance, stationStruct, workTypeHandles.get(i).getToolTypeID());

        return recipeHandle;
    }

    // Planned \\

    private void appendPlanned(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            RecipeHandle recipeHandle) {

        stringBuilder.append(recipeHandle.getDisplayName());

        if (materialBranch.countBatches(recipeHandle, 1) > 0) {
            appendNext(entityInstance, stationStruct, recipeHandle.getStep(0).getWorkTypeHandle());
            return;
        }

        String separator = CraftingSetting.NOTE_NEEDS;

        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials()) {

            float lacking = recipeMaterialStruct.getAmount() - materialBranch.count(recipeMaterialStruct, false);

            if (lacking <= CraftingSetting.MATERIAL_EPSILON)
                continue;

            stringBuilder.append(separator);
            appendAmount(recipeMaterialStruct, lacking);
            separator = CraftingSetting.NOTE_AND;
        }
    }

    private void appendAmount(RecipeMaterialStruct recipeMaterialStruct, float amount) {

        if (recipeMaterialStruct.isWeighed())
            stringBuilder.append(String.format(CraftingSetting.NOTE_FORMAT_KILOGRAMS, amount));
        else
            stringBuilder.append(Math.round(amount)).append(CraftingSetting.NOTE_SPACE);

        stringBuilder.append(recipeMaterialStruct.getLabel());
    }

    // Begun \\

    private void appendBegun(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkInstance workInstance) {

        WorkTypeHandle workTypeHandle = workInstance.getWorkType();

        stringBuilder.append(workInstance.getWorkKind() == WorkKind.MAKE
                ? workInstance.getRecipeHandle().getDisplayName()
                : workInstance.getPiece().getItemDefinitionHandle().getDisplayName());

        if (workInstance.isGoing()) {
            stringBuilder.append(CraftingSetting.NOTE_SENTENCE).append(workTypeHandle.getDisplayName())
                    .append(CraftingSetting.NOTE_SEPARATOR)
                    .append(Math.round((1f - workInstance.getGoingShare(clockManager.getElapsedMillis()))
                            * workTypeHandle.getSeconds()))
                    .append(CraftingSetting.NOTE_SECONDS);
            return;
        }

        if (!workTypeHandle.isDoneAt(stationStruct.getItemDefinitionHandle().getItemName())) {

            if (stationBranch.findStationFor(workTypeHandle, stationStruct,
                    workInstance.getPiece().getItemDefinitionHandle().getShape()) == null)
                stringBuilder.append(CraftingSetting.NOTE_NEEDS_STATION)
                        .append(workshopManager.getStationTitle(workTypeHandle)).append(CraftingSetting.NOTE_NEARBY);

            return;
        }

        appendNext(entityInstance, stationStruct, workTypeHandle);

        if (workTypeHandle.getStrokeCount() > 1)
            stringBuilder.append(CraftingSetting.NOTE_OPEN).append(workInstance.getStrokeCount())
                    .append(CraftingSetting.NOTE_OF).append(workTypeHandle.getStrokeCount())
                    .append(CraftingSetting.NOTE_CLOSE);
    }

    private void appendNext(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkTypeHandle workTypeHandle) {
        stringBuilder.append(CraftingSetting.NOTE_SENTENCE)
                .append(stationBranch.hasAirFor(entityInstance, workTypeHandle)
                        ? workTypeHandle.getHint()
                        : workTypeHandle.isDrawing()
                                ? CraftingSetting.NOTE_NONE_DRAWN
                                : CraftingSetting.NOTE_NO_FIRE);
    }
}

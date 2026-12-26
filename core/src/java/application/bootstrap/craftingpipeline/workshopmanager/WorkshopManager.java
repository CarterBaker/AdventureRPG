package application.bootstrap.craftingpipeline.workshopmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.craftingpipeline.recipemanager.RecipeManager;
import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.work.WorkKind;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.craftingpipeline.worktypemanager.WorkTypeManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itempattern.ItemPatternOptionStruct;
import application.bootstrap.itempipeline.tooltypemanager.ToolTypeManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.worldpipeline.worlditem.WorldItemCastStruct;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorkshopManager extends ManagerPackage {

    /*
     * Making things at stations, the one way whether by hand or from the menu. A station holds the materials laid on
     * its open top and, once begun, the work itself, saved with it. strike() is one stroke of whatever the being holds
     * on a station: it begins what was planned there, or else what the things laid there make, or mends a worn thing
     * laid there, and goes on with it from then on, with a cleaner stroke for a hot piece struck while it glows and for
     * an even rhythm. order() has something made and orderTending() something mended or taken apart from the menu,
     * planned for the being's own hands or worked through for it at a steady beat; either way it costs the same and
     * comes out the same. learn() is a being reading a recipe's paper. Everything used is found by MaterialBranch, the
     * stations by StationBranch, what laid things become by ChoiceBranch, the work itself is WorkBranch's, the looking
     * after of it TendBranch's and what a being is told about it NoteBranch's.
     */

    // Internal
    private WorkTypeManager workTypeManager;
    private ClockManager clockManager;
    private ToolTypeManager toolTypeManager;
    private ItemDefinitionManager itemDefinitionManager;
    private RecipeManager recipeManager;
    private ProgressionManager progressionManager;

    // Branches
    private StationBranch stationBranch;
    private MaterialBranch materialBranch;
    private ChoiceBranch choiceBranch;
    private WorkBranch workBranch;
    private TendBranch tendBranch;
    private NoteBranch noteBranch;

    // Tending
    private WorkTypeHandle mendWorkTypeHandle;
    private WorkTypeHandle partWorkTypeHandle;

    // Rhythm
    private long strokeMillis;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.stationBranch = create(StationBranch.class);
        this.materialBranch = create(MaterialBranch.class);
        this.choiceBranch = create(ChoiceBranch.class);
        this.workBranch = create(WorkBranch.class);
        this.tendBranch = create(TendBranch.class);
        this.noteBranch = create(NoteBranch.class);
    }

    @Override
    protected void get() {

        // Internal
        this.workTypeManager = get(WorkTypeManager.class);
        this.clockManager = get(ClockManager.class);
        this.toolTypeManager = get(ToolTypeManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.recipeManager = get(RecipeManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    @Override
    protected void awake() {

        // Tending
        this.mendWorkTypeHandle =
                workTypeManager.getWorkTypeHandleFromWorkTypeName(CraftingSetting.WORK_TYPE_MENDING);
        this.partWorkTypeHandle =
                workTypeManager.getWorkTypeHandleFromWorkTypeName(CraftingSetting.WORK_TYPE_PARTING);
    }

    // Tend \\

    public void tend(EntityInstance entityInstance, float deltaTime) {
        if (!clockManager.isPaused())
            tendBranch.tend(entityInstance, deltaTime);
    }

    boolean goesByItself(StationStruct stationStruct) {

        ObjectArrayList<WorkTypeHandle> workTypeHandles = getWorkTypes(stationStruct);

        for (int i = 0; i < workTypeHandles.size(); i++)
            if (workTypeHandles.get(i).getStrokeCount() == 0)
                return true;

        return false;
    }

    // Hands \\

    public boolean takesStroke(StationStruct stationStruct, ItemInstance heldItemInstance) {

        short toolTypeID = toToolTypeID(heldItemInstance);
        WorkInstance workInstance = stationBranch.findWork(stationStruct);

        if (workInstance != null && workInstance.isBegun() && workInstance.getWorkType().getStrokeCount() > 0
                && workInstance.getWorkType().getToolTypeID() == toolTypeID)
            return true;

        ObjectArrayList<WorkTypeHandle> workTypeHandles = getWorkTypes(stationStruct);

        for (int i = 0; i < workTypeHandles.size(); i++)
            if (workTypeHandles.get(i).needsTool() && workTypeHandles.get(i).getToolTypeID() == toolTypeID)
                return true;

        return false;
    }

    public boolean strike(EntityInstance entityInstance, StationStruct stationStruct, ItemInstance heldItemInstance) {
        return strike(entityInstance, stationStruct, heldItemInstance, resolveCare(stationStruct));
    }

    public boolean strike(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            ItemInstance heldItemInstance,
            float care) {

        short toolTypeID = toToolTypeID(heldItemInstance);

        if (!isBegun(stationStruct) && !start(entityInstance, stationStruct, toolTypeID))
            return false;

        WorkInstance workInstance = stationBranch.findWork(stationStruct);

        if (workInstance.getWorkType().getToolTypeID() != toolTypeID)
            return false;

        this.strokeMillis = clockManager.getElapsedMillis();

        return workBranch.stroke(entityInstance, stationStruct, workInstance, heldItemInstance, care);
    }

    private float resolveCare(StationStruct stationStruct) {

        WorkInstance workInstance = stationBranch.findWork(stationStruct);
        long millis = clockManager.getElapsedMillis();
        boolean clean = workInstance != null && workInstance.isBegun() && workInstance.getWorkType().isHot()
                ? workInstance.getHeat(millis) >= CraftingSetting.WORK_CLEAN_HEAT
                : millis - strokeMillis >= CraftingSetting.WORK_CLEAN_MILLIS_MIN
                        && millis - strokeMillis <= CraftingSetting.WORK_CLEAN_MILLIS_MAX;

        return clean ? 1f : CraftingSetting.WORK_CARE_ROUGH;
    }

    boolean start(EntityInstance entityInstance, StationStruct stationStruct, short toolTypeID) {

        materialBranch.survey(entityInstance, stationStruct);

        WorkInstance workInstance = stationBranch.findWork(stationStruct);

        if (workInstance != null)
            return workInstance.getWorkType().getToolTypeID() == toolTypeID
                    && workBranch.begin(entityInstance, stationStruct, workInstance);

        if (materialBranch.getLaidCount() == 0)
            return false;

        RecipeHandle recipeHandle = choiceBranch.choose(entityInstance, stationStruct, toolTypeID);

        if (recipeHandle != null)
            return workBranch.begin(entityInstance, stationStruct, workBranch.plan(
                    recipeHandle, choiceBranch.countLaidBatches(recipeHandle), ItemSetting.ITEM_LOOK_DEFAULT));

        return toolTypeID == mendWorkTypeHandle.getToolTypeID() && startMending(entityInstance, stationStruct);
    }

    private boolean startMending(EntityInstance entityInstance, StationStruct stationStruct) {

        for (int i = 0; i < materialBranch.getLaidCount(); i++) {

            ItemInstance itemInstance = materialBranch.getSource(i);
            RecipeHandle recipeHandle = choiceBranch.findTendRecipe(itemInstance);

            if (recipeHandle != null && choiceBranch.isWorn(itemInstance))
                return workBranch.beginTending(entityInstance, stationStruct,
                        workBranch.planTending(recipeHandle, WorkKind.MEND, mendWorkTypeHandle), itemInstance);
        }

        return false;
    }

    // Papers \\

    public boolean learn(EntityInstance entityInstance, String recipeName) {
        return progressionManager.discover(entityInstance, CraftingSetting.DISCOVERY_PREFIX_RECIPE + recipeName);
    }

    public boolean isLearned(EntityInstance entityInstance, String recipeName) {
        return isKnown(entityInstance, recipeManager.findRecipe(recipeName));
    }

    // Lay \\

    public boolean canLay(StationStruct stationStruct, ItemInstance itemInstance) {

        if (itemInstance == null || itemInstance.isUnpaid() || isBegun(stationStruct))
            return false;

        return choiceBranch.isUsedAt(stationStruct.getItemDefinitionHandle().getItemName(), itemInstance)
                || mendWorkTypeHandle.isDoneAt(stationStruct.getItemDefinitionHandle().getItemName())
                        && choiceBranch.isWorn(itemInstance) && choiceBranch.findTendRecipe(itemInstance) != null;
    }

    public boolean lay(EntityInstance entityInstance, StationStruct stationStruct) {

        ItemInstance heldItemInstance = entityInstance.getInventoryHandle().getMainHand();

        if (!canLay(stationStruct, heldItemInstance))
            return false;

        ContainerInstance containerInstance = stationBranch.resolveItem(stationStruct).getContainerInstance();
        ItemInstance laidItemInstance = entityInstance.getInventoryHandle().takeOneFromMainHand();

        if (!containerInstance.mergeStack(laidItemInstance)
                && containerInstance.placeCentered(laidItemInstance) == null) {
            entityInstance.getInventoryHandle().give(laidItemInstance);
            return false;
        }

        stationBranch.record(stationStruct);

        return true;
    }

    public boolean isLaden(StationStruct stationStruct) {

        ItemInstance itemInstance = stationBranch.findItem(stationStruct);

        return itemInstance != null
                && (!itemInstance.getContainerInstance().isEmpty() || itemInstance.getWork() != null);
    }

    public boolean takeBack(EntityInstance entityInstance, StationStruct stationStruct) {

        if (!isLaden(stationStruct))
            return false;

        ItemInstance itemInstance = stationBranch.resolveItem(stationStruct);

        if (itemInstance.getWork() != null) {
            workBranch.abandon(entityInstance, stationStruct, itemInstance.getWork());
            return true;
        }

        ContainerInstance containerInstance = itemInstance.getContainerInstance();
        ContainerSlotStruct containerSlotStruct = containerInstance.getSlots().get(containerInstance.size() - 1);

        if (!entityInstance.getInventoryHandle().give(containerSlotStruct.getItemInstance()))
            return false;

        containerInstance.remove(containerSlotStruct);
        stationBranch.record(stationStruct);

        return true;
    }

    // Order \\

    public StationStruct order(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            RecipeHandle recipeHandle,
            int batchCount,
            long look,
            boolean automatic) {

        WorkInstance workInstance = workBranch.plan(recipeHandle, batchCount, look);
        StationStruct startStationStruct = findStart(stationStruct, workInstance.getWorkType(),
                recipeHandle.getMaterials()[0].getShownItem().getShape());

        if (startStationStruct == null || !choiceBranch.isKnown(entityInstance, recipeHandle))
            return null;

        workInstance.setAutomatic(automatic);
        materialBranch.survey(entityInstance, stationStruct);

        if ((!automatic || hasTools(workInstance))
                && workBranch.begin(entityInstance, startStationStruct, workInstance))
            return startStationStruct;

        if (automatic)
            return null;

        stationBranch.resolveItem(startStationStruct).setWork(workInstance);
        stationBranch.record(startStationStruct);

        return startStationStruct;
    }

    public StationStruct orderTending(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkKind workKind,
            ItemInstance itemInstance,
            boolean automatic) {

        WorkTypeHandle workTypeHandle = getTendWorkType(workKind);
        StationStruct startStationStruct = findStart(
                stationStruct, workTypeHandle, itemInstance.getItemDefinitionHandle().getShape());

        if (startStationStruct == null)
            return null;

        materialBranch.survey(entityInstance, stationStruct);

        RecipeHandle recipeHandle = choiceBranch.findTendRecipe(itemInstance);

        if (recipeHandle == null)
            return null;

        WorkInstance workInstance = workBranch.planTending(recipeHandle, workKind, workTypeHandle);

        workInstance.setAutomatic(automatic);

        return (!automatic || hasTools(workInstance))
                && workBranch.beginTending(entityInstance, startStationStruct, workInstance, itemInstance)
                ? startStationStruct
                : null;
    }

    private StationStruct findStart(
            StationStruct stationStruct,
            WorkTypeHandle workTypeHandle,
            ItemShapeStruct itemShapeStruct) {
        return !isBegun(stationStruct)
                && stationStruct.getItemDefinitionHandle().getContainerSpace().holds(itemShapeStruct)
                && workTypeHandle.isDoneAt(stationStruct.getItemDefinitionHandle().getItemName())
                ? stationStruct
                : stationBranch.findStationFor(workTypeHandle, stationStruct, itemShapeStruct);
    }

    private boolean hasTools(WorkInstance workInstance) {

        if (workInstance.getWorkKind() != WorkKind.MAKE)
            return hasTool(workInstance.getWorkType());

        for (int i = 0; i < workInstance.getStepCount(); i++)
            if (!hasTool(workInstance.getRecipeHandle().getStep(i).getWorkTypeHandle()))
                return false;

        return true;
    }

    public void handOver(EntityInstance entityInstance, StationStruct stationStruct, boolean automatic) {

        WorkInstance workInstance = stationBranch.findWork(stationStruct);

        if (workInstance == null)
            return;

        workInstance.setAutomatic(automatic);

        if (workInstance.isBegun())
            return;

        materialBranch.survey(entityInstance, stationStruct);

        if (automatic && !workBranch.begin(entityInstance, stationStruct, workInstance))
            workInstance.setAutomatic(false);
    }

    public void giveUp(EntityInstance entityInstance, StationStruct stationStruct) {

        WorkInstance workInstance = stationBranch.findWork(stationStruct);

        if (workInstance != null)
            workBranch.abandon(entityInstance, stationStruct, workInstance);
    }

    // Spot \\

    public void take(
            EntityInstance entityInstance,
            RecipeMaterialStruct recipeMaterialStruct,
            float amount,
            ObjectArrayList<ItemInstance> out) {
        materialBranch.take(entityInstance, recipeMaterialStruct, amount, out);
    }

    public ItemInstance findTool(WorkTypeHandle workTypeHandle) {
        return materialBranch.findTool(workTypeHandle.getToolTypeID());
    }

    public ItemInstance findItemOf(ItemDefinitionHandle[] itemDefinitionHandles) {

        for (int i = 0; i < materialBranch.getSourceCount(); i++)
            for (ItemDefinitionHandle itemDefinitionHandle : itemDefinitionHandles)
                if (materialBranch.getSource(i).getItemDefinitionHandle() == itemDefinitionHandle)
                    return materialBranch.getSource(i);

        return null;
    }

    public boolean takeItem(EntityInstance entityInstance, ItemInstance itemInstance) {
        return materialBranch.takeItem(entityInstance, itemInstance);
    }

    public void work(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkTypeHandle workTypeHandle,
            ItemInstance toolItemInstance) {
        workBranch.work(entityInstance, stationStruct, workTypeHandle, toolItemInstance);
    }

    // Look \\

    public boolean place(EntityInstance entityInstance, StationStruct stationStruct) {
        return stationBranch.place(entityInstance, stationStruct);
    }

    public void castLaid(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            WorldItemCastStruct worldItemCastStruct) {
        stationBranch.castLaid(entityInstance, origin, direction, maxDistance, worldItemCastStruct);
    }

    public void survey(EntityInstance entityInstance, StationStruct stationStruct) {
        materialBranch.survey(entityInstance, stationStruct);
    }

    public float count(RecipeMaterialStruct recipeMaterialStruct) {
        return materialBranch.count(recipeMaterialStruct, false);
    }

    public int countBatches(RecipeHandle recipeHandle, int wanted) {
        return materialBranch.countBatches(recipeHandle, wanted);
    }

    public boolean hasMaterial(RecipeMaterialStruct recipeMaterialStruct, int batchCount) {
        return materialBranch.count(recipeMaterialStruct, false) + CraftingSetting.MATERIAL_EPSILON
                >= recipeMaterialStruct.getAmount() * batchCount;
    }

    public boolean canDo(RecipeHandle recipeHandle, StationStruct stationStruct) {

        for (int i = 0; i < recipeHandle.getStepCount(); i++)
            if (!hasTool(recipeHandle.getStep(i).getWorkTypeHandle())
                    || !hasStation(recipeHandle.getStep(i).getWorkTypeHandle(), stationStruct))
                return false;

        return true;
    }

    public boolean canFit(
            EntityInstance entityInstance,
            RecipeHandle recipeHandle,
            ItemPatternOptionStruct itemPatternOptionStruct) {
        return entityInstance.getProficiencyHandle().getTrade(recipeHandle.getTradeID()).getValue()
                >= (itemPatternOptionStruct.getLowestTierID() - 1) * CraftingSetting.TRADE_LEVELS_PER_PART_TIER;
    }

    public boolean canMend(RecipeHandle recipeHandle, ItemInstance itemInstance) {
        return workBranch.canMend(recipeHandle, itemInstance);
    }

    public boolean hasTool(WorkTypeHandle workTypeHandle) {
        return !workTypeHandle.needsTool() || materialBranch.findTool(workTypeHandle.getToolTypeID()) != null;
    }

    public ItemInstance findTool(StationStruct stationStruct) {

        WorkInstance workInstance = stationBranch.findWork(stationStruct);

        return workInstance == null || !workInstance.getWorkType().needsTool()
                ? null
                : materialBranch.findTool(workInstance.getWorkType().getToolTypeID());
    }

    public boolean hasStation(WorkTypeHandle workTypeHandle, StationStruct stationStruct) {
        return stationBranch.hasStationFor(workTypeHandle, stationStruct);
    }

    public boolean isKnown(EntityInstance entityInstance, RecipeHandle recipeHandle) {
        return choiceBranch.isKnown(entityInstance, recipeHandle);
    }

    public void collectTendable(WorkKind workKind, ObjectArrayList<ItemInstance> out) {
        choiceBranch.collectTendable(workKind, out);
    }

    public RecipeHandle findTendRecipe(ItemInstance itemInstance) {
        return choiceBranch.findTendRecipe(itemInstance);
    }

    public float resolveMendAmount(
            RecipeHandle recipeHandle,
            RecipeMaterialStruct recipeMaterialStruct,
            ItemInstance itemInstance) {
        return workBranch.resolveMendAmount(recipeHandle, recipeMaterialStruct, itemInstance);
    }

    public int resolvePartCount(RecipeMaterialStruct recipeMaterialStruct) {
        return materialBranch.resolvePartCount(recipeMaterialStruct);
    }

    public static float resolveHeat(ItemInstance stationItemInstance, ItemInstance itemInstance, long millis) {

        WorkInstance workInstance = stationItemInstance.getWork();

        return workInstance != null && workInstance.getPiece() == itemInstance ? workInstance.getHeat(millis) : 0f;
    }

    // Note \\

    public String describe(EntityInstance entityInstance, StationStruct stationStruct, boolean open) {
        return noteBranch.describe(entityInstance, stationStruct, open);
    }

    public String getStationTitle(WorkTypeHandle workTypeHandle) {
        return itemDefinitionManager.getItemHandleFromItemName(workTypeHandle.getStationNames()[0]).getDisplayName();
    }

    public String getToolName(WorkTypeHandle workTypeHandle) {
        return toolTypeManager.getToolTypeHandleFromToolTypeID(workTypeHandle.getToolTypeID()).getLocalName();
    }

    // Accessible \\

    static short toToolTypeID(ItemInstance itemInstance) {
        return itemInstance == null
                ? ItemSetting.TOOL_NONE
                : itemInstance.getItemDefinitionHandle().getToolTypeID();
    }

    public boolean isBegun(StationStruct stationStruct) {

        WorkInstance workInstance = stationBranch.findWork(stationStruct);

        return workInstance != null && workInstance.isBegun();
    }

    public WorkInstance findWork(StationStruct stationStruct) {
        return stationBranch.findWork(stationStruct);
    }

    public ItemInstance findItem(StationStruct stationStruct) {
        return stationBranch.findItem(stationStruct);
    }

    public ObjectArrayList<StationStruct> getStations() {
        return stationBranch.getStations();
    }

    public ObjectArrayList<WorkTypeHandle> getWorkTypes(StationStruct stationStruct) {
        return workTypeManager.getStationWorkTypes(stationStruct.getItemDefinitionHandle().getItemName());
    }

    public WorkTypeHandle getTendWorkType(WorkKind workKind) {
        return workKind == WorkKind.MEND ? mendWorkTypeHandle : partWorkTypeHandle;
    }
}

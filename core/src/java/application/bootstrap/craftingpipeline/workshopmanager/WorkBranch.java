package application.bootstrap.craftingpipeline.workshopmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.craftingpipeline.recipe.RecipeStepStruct;
import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.work.WorkKind;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.particlemanager.PuffManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class WorkBranch extends BranchPackage {

    /*
     * Carries work through for WorkshopManager. begin() spends what the work takes, a material taken whole, as a log
     * is, giving all it holds, and lays the first of it on the station to stand for the piece; every stroke after that
     * throws up its sparks or dust, trains its skill, wears its tool and changes the piece's shape; progress() catches
     * up a step that goes on by itself with the clock, sends a piece that went cold back to the fire and moves one its
     * station can do no more for to the nearest that can. A finished thing is forged at its maker's level, a rarer tier
     * likelier the better the maker's trade and the cleaner the strokes, and lies on the station, or goes to its maker
     * when it has no room there, and so does what a spent material leaves behind, as the flask water came in. Giving
     * work up hands back whatever was spent on it. Mending puts a thing's condition right and taking it apart gives a
     * share of its materials back.
     */

    // Internal
    private ClockManager clockManager;
    private ItemManager itemManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ProgressionManager progressionManager;
    private StatManager statManager;
    private DeedManager deedManager;
    private ProjectileManager projectileManager;
    private PuffManager puffManager;
    private SoundCueManager soundCueManager;
    private StationBranch stationBranch;
    private MaterialBranch materialBranch;

    // Cues
    private int finishedCueID;

    // Deeds
    private short itemCraftedDeedID;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.itemManager = get(ItemManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.statManager = get(StatManager.class);
        this.deedManager = get(DeedManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.puffManager = get(PuffManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.stationBranch = get(StationBranch.class);
        this.materialBranch = get(MaterialBranch.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.finishedCueID = soundCueManager.getCueIDFromCueName(CraftingSetting.SOUND_CUE_FINISHED);

        // Deeds
        this.itemCraftedDeedID = deedManager.getDeedIDFromDeedName(CraftingSetting.DEED_ITEM_CRAFTED);
    }

    // Begin \\

    WorkInstance plan(RecipeHandle recipeHandle, int batchCount, long look) {

        WorkInstance workInstance = create(WorkInstance.class);

        workInstance.constructor(recipeHandle, WorkKind.MAKE, null, batchCount, look);

        return workInstance;
    }

    WorkInstance planTending(RecipeHandle recipeHandle, WorkKind workKind, WorkTypeHandle workTypeHandle) {

        WorkInstance workInstance = create(WorkInstance.class);

        workInstance.constructor(recipeHandle, workKind, workTypeHandle, 1, ItemSetting.ITEM_LOOK_DEFAULT);

        return workInstance;
    }

    boolean begin(EntityInstance entityInstance, StationStruct stationStruct, WorkInstance workInstance) {

        RecipeHandle recipeHandle = workInstance.getRecipeHandle();
        int batchCount = materialBranch.countBatches(recipeHandle, workInstance.getBatchCount());

        if (batchCount < 1 || !canStart(entityInstance, stationStruct, workInstance))
            return false;

        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials())
            materialBranch.take(entityInstance, recipeMaterialStruct, recipeMaterialStruct.getAmount() * batchCount,
                    workInstance.getSpentItems());

        workInstance.setBatchCount(Math.max(batchCount, countSpentBatches(workInstance)));
        lay(entityInstance, stationStruct, workInstance,
                itemManager.createItem(workInstance.getSpentItems().get(0).getItemDefinitionHandle()));

        return true;
    }

    private int countSpentBatches(WorkInstance workInstance) {

        RecipeMaterialStruct[] materials = workInstance.getRecipeHandle().getMaterials();

        if (materials.length > 1)
            return 1;

        float worth = 0f;

        for (int i = 0; i < workInstance.getSpentItems().size(); i++)
            worth += materialBranch.resolveWorth(materials[0], workInstance.getSpentItems().get(i))
                    * workInstance.getSpentItems().get(i).getStackCount();

        return (int) ((worth + CraftingSetting.MATERIAL_EPSILON) / materials[0].getAmount());
    }

    boolean beginTending(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkInstance workInstance,
            ItemInstance itemInstance) {

        if (!canStart(entityInstance, stationStruct, workInstance)
                || workInstance.getWorkKind() == WorkKind.MEND && !canMend(workInstance.getRecipeHandle(), itemInstance)
                || !materialBranch.takeItem(entityInstance, itemInstance))
            return false;

        if (workInstance.getWorkKind() == WorkKind.MEND)
            for (RecipeMaterialStruct recipeMaterialStruct : workInstance.getRecipeHandle().getMaterials())
                materialBranch.take(entityInstance, recipeMaterialStruct,
                        resolveMendAmount(workInstance.getRecipeHandle(), recipeMaterialStruct, itemInstance),
                        workInstance.getSpentItems());

        lay(entityInstance, stationStruct, workInstance, itemInstance);

        return true;
    }

    private boolean canStart(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkInstance workInstance) {
        return workInstance.getWorkType().isDoneAt(stationStruct.getItemDefinitionHandle().getItemName())
                && stationBranch.hasAirFor(entityInstance, workInstance.getWorkType());
    }

    private void lay(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkInstance workInstance,
            ItemInstance pieceItemInstance) {

        ItemInstance stationItemInstance = stationBranch.resolveItem(stationStruct);
        ContainerInstance containerInstance = stationItemInstance.getContainerInstance();

        workInstance.setPiece(pieceItemInstance);
        stationItemInstance.setWork(workInstance);

        if (containerInstance.placeCentered(pieceItemInstance) == null) {
            clearTop(entityInstance, containerInstance);

            if (containerInstance.placeCentered(pieceItemInstance) == null) {
                workInstance.setPiece(itemManager.createItem(
                        workInstance.getRecipeHandle().getMaterials()[0].getShownItem()));
                containerInstance.placeCentered(workInstance.getPiece());
            }
        }

        if (workInstance.isStruckOut())
            leaveGoing(stationStruct, workInstance);

        stationBranch.record(stationStruct);
    }

    private void leaveGoing(StationStruct stationStruct, WorkInstance workInstance) {

        if (workInstance.getStepWorkType().getStrokeCount() == 0)
            shape(stationStruct, workInstance, 1f);

        workInstance.start(clockManager.getElapsedMillis());
    }

    private void clearTop(EntityInstance entityInstance, ContainerInstance containerInstance) {
        while (!containerInstance.isEmpty()) {

            ContainerSlotStruct containerSlotStruct = containerInstance.getSlots().get(0);

            containerInstance.remove(containerSlotStruct);
            handOver(entityInstance, containerSlotStruct.getItemInstance());
        }
    }

    // Mend \\

    boolean canMend(RecipeHandle recipeHandle, ItemInstance itemInstance) {

        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials())
            if (materialBranch.count(recipeMaterialStruct, false)
                    < resolveMendAmount(recipeHandle, recipeMaterialStruct, itemInstance))
                return false;

        return itemInstance.getCondition() < ProgressionSetting.CONDITION_NEW;
    }

    float resolveMendAmount(
            RecipeHandle recipeHandle,
            RecipeMaterialStruct recipeMaterialStruct,
            ItemInstance itemInstance) {

        float amount = recipeMaterialStruct.getAmount() * CraftingSetting.MEND_SHARE
                * (ProgressionSetting.CONDITION_NEW - itemInstance.getCondition());

        return recipeMaterialStruct == recipeHandle.getMaterials()[0] ? (float) Math.ceil(amount) : Math.round(amount);
    }

    // Stroke \\

    boolean stroke(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkInstance workInstance,
            ItemInstance toolItemInstance,
            float care) {

        WorkTypeHandle workTypeHandle = workInstance.getWorkType();

        if (workInstance.isGoing() || workInstance.isStruckOut()
                || !workTypeHandle.isDoneAt(stationStruct.getItemDefinitionHandle().getItemName())
                || !stationBranch.hasAirFor(entityInstance, workTypeHandle))
            return false;

        workInstance.stroke(care);
        work(entityInstance, stationStruct, workTypeHandle, toolItemInstance);
        shape(stationStruct, workInstance, workInstance.getStepShare());

        if (workInstance.isStruckOut())
            if (workTypeHandle.getSeconds() > 0f)
                workInstance.start(clockManager.getElapsedMillis());
            else
                advance(entityInstance, stationStruct, workInstance, clockManager.getElapsedMillis());

        stationBranch.record(stationStruct);

        return true;
    }

    void work(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkTypeHandle workTypeHandle,
            ItemInstance toolItemInstance) {

        progressionManager.practiceSkill(
                entityInstance, workTypeHandle.getSkillID(), CraftingSetting.WORK_PRACTICE_PER_STROKE);

        if (toolItemInstance != null)
            progressionManager.wearGear(entityInstance, toolItemInstance, ProgressionSetting.TOOL_WEAR_PER_WORK);

        show(entityInstance, stationStruct, workTypeHandle);
    }

    private void show(EntityInstance entityInstance, StationStruct stationStruct, WorkTypeHandle workTypeHandle) {

        smoke(entityInstance, stationStruct, workTypeHandle);
        playCue(entityInstance, stationStruct, workTypeHandle.getCueID());
    }

    private void playCue(EntityInstance entityInstance, StationStruct stationStruct, int cueID) {
        soundCueManager.playCueAt(cueID, 1f, entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct().getChunkCoordinate(), stationStruct.getTop().x,
                stationStruct.getTop().y, stationStruct.getTop().z);
    }

    void smoke(EntityInstance entityInstance, StationStruct stationStruct, WorkTypeHandle workTypeHandle) {
        puffManager.puff(entityInstance.getWorldHandle(), workTypeHandle.getPuffStyle(),
                entityInstance.getWorldPositionStruct().getChunkCoordinate(), stationStruct.getTop().x,
                stationStruct.getTop().y, stationStruct.getTop().z, workTypeHandle.getFlakeCount(),
                workTypeHandle.getFlakeSpeed());
    }

    // Shape \\

    private void shape(StationStruct stationStruct, WorkInstance workInstance, float share) {

        RecipeStepStruct recipeStepStruct = workInstance.getRecipeStep();

        if (recipeStepStruct == null || recipeStepStruct.getShapeCount() == 0)
            return;

        int index = (int) Math.ceil(share * recipeStepStruct.getShapeCount()) - 1;

        if (index < 0)
            return;

        ItemDefinitionHandle itemDefinitionHandle = recipeStepStruct.getShape(index);

        if (workInstance.getPiece().getItemDefinitionHandle() == itemDefinitionHandle)
            return;

        ContainerInstance containerInstance =
                stationBranch.resolveItem(stationStruct).getContainerInstance();
        ContainerSlotStruct containerSlotStruct = containerInstance.findSlot(workInstance.getPiece());
        ItemInstance shapedItemInstance = itemManager.createItem(itemDefinitionHandle);

        containerInstance.remove(containerSlotStruct);

        if (containerInstance.placeCentered(shapedItemInstance) == null) {
            containerInstance.place(containerSlotStruct.getItemInstance(), containerSlotStruct.getX(),
                    containerSlotStruct.getY(), containerSlotStruct.getZ(), containerSlotStruct.getRotation());
            return;
        }

        workInstance.setPiece(shapedItemInstance);
    }

    // Progress \\

    void progress(EntityInstance entityInstance, StationStruct stationStruct, WorkInstance workInstance) {

        long millis = clockManager.getElapsedMillis();

        if (workInstance.isGoing()) {

            if (workInstance.getGoingShare(millis) < 1f)
                return;

            long endMillis = workInstance.getStartMillis()
                    + (long) (workInstance.getWorkType().getSeconds() * EngineSetting.MILLIS_PER_SECOND);

            advance(entityInstance, stationStruct, workInstance,
                    workInstance.getWorkType().isHeating() ? millis : endMillis);
            stationBranch.record(stationStruct);
            return;
        }

        if (!workInstance.isReheating() && workInstance.getStepWorkType().isHot()
                && workInstance.getHeat(millis) <= 0f)
            workInstance.sendBack();

        if (!workInstance.getWorkType().isDoneAt(stationStruct.getItemDefinitionHandle().getItemName()))
            move(stationStruct, workInstance);
    }

    private void move(StationStruct stationStruct, WorkInstance workInstance) {

        StationStruct nextStationStruct = stationBranch.findStationFor(workInstance.getWorkType(), stationStruct,
                workInstance.getPiece().getItemDefinitionHandle().getShape());

        if (nextStationStruct == null)
            return;

        ItemInstance stationItemInstance = stationBranch.resolveItem(stationStruct);
        ItemInstance nextItemInstance = stationBranch.resolveItem(nextStationStruct);

        if (nextItemInstance.getContainerInstance().placeCentered(workInstance.getPiece()) == null)
            return;

        ContainerInstance containerInstance = stationItemInstance.getContainerInstance();

        containerInstance.remove(containerInstance.findSlot(workInstance.getPiece()));
        stationItemInstance.setWork(null);
        nextItemInstance.setWork(workInstance);

        if (workInstance.isStruckOut())
            leaveGoing(nextStationStruct, workInstance);

        stationBranch.record(stationStruct);
        stationBranch.record(nextStationStruct);
    }

    private void advance(
            EntityInstance entityInstance,
            StationStruct stationStruct,
            WorkInstance workInstance,
            long millis) {

        if (!workInstance.isReheating())
            shape(stationStruct, workInstance, 1f);

        workInstance.advance(millis);

        if (workInstance.isFinished()) {
            finish(entityInstance, stationStruct, workInstance);
            return;
        }

        if (workInstance.isStruckOut()
                && workInstance.getWorkType().isDoneAt(stationStruct.getItemDefinitionHandle().getItemName()))
            leaveGoing(stationStruct, workInstance);
    }

    // Finish \\

    private void finish(EntityInstance entityInstance, StationStruct stationStruct, WorkInstance workInstance) {

        ItemInstance stationItemInstance = stationBranch.resolveItem(stationStruct);
        ContainerInstance containerInstance = stationItemInstance.getContainerInstance();

        stationItemInstance.setWork(null);

        switch (workInstance.getWorkKind()) {
            case MAKE -> {
                containerInstance.remove(containerInstance.findSlot(workInstance.getPiece()));
                make(entityInstance, containerInstance, workInstance);
                progressionManager.perform(entityInstance, itemCraftedDeedID, 1f);
            }
            case MEND -> workInstance.getPiece().setCondition(ProgressionSetting.CONDITION_NEW);
            case PART -> {
                containerInstance.remove(containerInstance.findSlot(workInstance.getPiece()));
                part(entityInstance, containerInstance, workInstance.getRecipeHandle());
            }
        }

        playCue(entityInstance, stationStruct, finishedCueID);
        entityInstance.getInventoryHandle().markChanged();
    }

    private void make(EntityInstance entityInstance, ContainerInstance containerInstance, WorkInstance workInstance) {

        RecipeHandle recipeHandle = workInstance.getRecipeHandle();
        ItemDefinitionHandle itemDefinitionHandle = recipeHandle.getProduct();
        int left = recipeHandle.getProductCount() * workInstance.getBatchCount();

        while (left > 0) {

            int count = Math.min(left, itemDefinitionHandle.getStackSize());
            ItemInstance itemInstance = itemManager.createStack(itemDefinitionHandle, count);

            forge(entityInstance, workInstance, itemInstance);
            itemInstance.setCrafted(itemDefinitionHandle.isGear());
            left -= count;
            deliver(entityInstance, containerInstance, itemInstance);
        }

        for (int i = 0; i < workInstance.getSpentItems().size(); i++)
            leave(entityInstance, containerInstance, workInstance.getSpentItems().get(i));
    }

    private void leave(
            EntityInstance entityInstance,
            ContainerInstance containerInstance,
            ItemInstance spentItemInstance) {

        if (!spentItemInstance.getItemDefinitionHandle().hasLeavings())
            return;

        ItemDefinitionHandle itemDefinitionHandle = itemDefinitionManager.getItemHandleFromItemName(
                spentItemInstance.getItemDefinitionHandle().getLeavingsItemName());

        for (int left = spentItemInstance.getStackCount(); left > 0; left -= itemDefinitionHandle.getStackSize())
            deliver(entityInstance, containerInstance, itemManager.createStack(
                    itemDefinitionHandle, Math.min(left, itemDefinitionHandle.getStackSize())));
    }

    private void forge(EntityInstance entityInstance, WorkInstance workInstance, ItemInstance itemInstance) {

        float trade = entityInstance.getProficiencyHandle().getTrade(workInstance.getRecipeHandle().getTradeID())
                .getValue();

        progressionManager.forgeGear(
                itemInstance,
                entityInstance.getLevel(),
                entityInstance.getStat(statManager.getLuckStatID()),
                trade * CraftingSetting.CRAFT_BIAS_PER_TRADE_LEVEL
                        + workInstance.getCareShare() * CraftingSetting.CRAFT_BIAS_CARE
                        + CraftingSetting.CRAFT_BIAS_BASE,
                BiomeFieldUtility.hashCell(
                        entityInstance.getConductHandle().getIdentity() ^ CraftingSetting.CRAFT_SALT,
                        (int) clockManager.getElapsedMillis(), itemInstance.getItemDefinitionHandle().getItemID()));

        if (itemInstance.getItemDefinitionHandle().hasItemPattern())
            itemInstance.setLook(workInstance.getLook());
    }

    private void part(
            EntityInstance entityInstance,
            ContainerInstance containerInstance,
            RecipeHandle recipeHandle) {
        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials()) {

            ItemDefinitionHandle itemDefinitionHandle = recipeMaterialStruct.getShownItem();
            int left = materialBranch.resolvePartCount(recipeMaterialStruct);

            while (left > 0) {

                int count = Math.min(left, itemDefinitionHandle.getStackSize());

                deliver(entityInstance, containerInstance, itemManager.createStack(itemDefinitionHandle, count));
                left -= count;
            }
        }
    }

    // Deliver \\

    private void deliver(
            EntityInstance entityInstance,
            ContainerInstance containerInstance,
            ItemInstance itemInstance) {
        if (!containerInstance.mergeStack(itemInstance) && containerInstance.placeCentered(itemInstance) == null)
            handOver(entityInstance, itemInstance);
    }

    private void handOver(EntityInstance entityInstance, ItemInstance itemInstance) {
        if (!entityInstance.getInventoryHandle().give(itemInstance))
            projectileManager.dropAround(entityInstance, itemInstance, 0, 1);
    }

    // Abandon \\

    void abandon(EntityInstance entityInstance, StationStruct stationStruct, WorkInstance workInstance) {

        ItemInstance stationItemInstance = stationBranch.resolveItem(stationStruct);
        ContainerInstance containerInstance = stationItemInstance.getContainerInstance();

        stationItemInstance.setWork(null);

        if (workInstance.isBegun() && workInstance.getWorkKind() == WorkKind.MAKE)
            containerInstance.remove(containerInstance.findSlot(workInstance.getPiece()));

        for (int i = 0; i < workInstance.getSpentItems().size(); i++)
            deliver(entityInstance, containerInstance, workInstance.getSpentItems().get(i));

        entityInstance.getInventoryHandle().markChanged();
        stationBranch.record(stationStruct);
    }
}

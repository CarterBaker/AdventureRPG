package application.bootstrap.craftingpipeline.buildmanager;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.build.BuildInstance;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.craftingpipeline.worktypemanager.WorkTypeManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

class BuildWorkBranch extends BranchPackage {

    /*
     * The building itself, for BuildManager, one way by hand and from the menu. A stroke needs a hammer and what the
     * next piece takes, first from what was already put into it, then from what lies anywhere about it or is carried,
     * taken by whole items with the rest kept there; the last stroke of a piece fits it. Taking down goes back piece
     * by piece the same way, and what a bare one still holds is handed back when it is cleared.
     */

    // Internal
    private WorkshopManager workshopManager;
    private WorkTypeManager workTypeManager;
    private BuildMaterialManager buildMaterialManager;
    private ItemManager itemManager;
    private ProjectileManager projectileManager;

    // Work
    private WorkTypeHandle workTypeHandle;

    // Scratch
    private StationStruct stationStruct;
    private ObjectArrayList<ItemInstance> takenItems;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.stationStruct = new StationStruct();
        this.takenItems = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.workshopManager = get(WorkshopManager.class);
        this.workTypeManager = get(WorkTypeManager.class);
        this.buildMaterialManager = get(BuildMaterialManager.class);
        this.itemManager = get(ItemManager.class);
        this.projectileManager = get(ProjectileManager.class);
    }

    @Override
    protected void awake() {

        // Work
        this.workTypeHandle =
                workTypeManager.getWorkTypeHandleFromWorkTypeName(CraftingSetting.BUILD_WORK_TYPE);
    }

    // Survey \\

    void survey(EntityInstance entityInstance, BuildInstance buildInstance) {

        buildInstance.getKeeper().placeSpot(entityInstance, buildInstance, stationStruct);
        workshopManager.survey(entityInstance, stationStruct);
    }

    // Stock \\

    float resolveStock(BuildInstance buildInstance, BuildMaterialHandle buildMaterialHandle) {

        float kilograms = 0f;

        for (Reference2IntOpenHashMap.Entry<ItemDefinitionHandle> entry
                : buildInstance.getStore().getStoredItems().reference2IntEntrySet())
            if (buildMaterialHandle.isMadeOf(entry.getKey()))
                kilograms += entry.getKey().getWeight() * entry.getIntValue();

        return kilograms - buildInstance.getPlan().resolveNeed(
                buildMaterialHandle, 1, buildInstance.getFittedCount());
    }

    float resolveAtHand(BuildInstance buildInstance, BuildMaterialHandle buildMaterialHandle) {
        return resolveStock(buildInstance, buildMaterialHandle)
                + workshopManager.count(buildMaterialHandle.getRecipeMaterial());
    }

    BuildMaterialHandle findShortage(BuildInstance buildInstance) {

        for (short materialID = 1; materialID <= buildMaterialManager.getMaterialCount(); materialID++) {

            BuildMaterialHandle buildMaterialHandle = buildMaterialManager.getMaterialHandleFromMaterialID(materialID);
            float need = buildInstance.getPlan().resolveNeed(buildMaterialHandle, buildInstance.getFittedCount());

            if (need > 0f
                    && resolveAtHand(buildInstance, buildMaterialHandle) + CraftingSetting.MATERIAL_EPSILON < need)
                return buildMaterialHandle;
        }

        return null;
    }

    private void supply(EntityInstance entityInstance, BuildInstance buildInstance) {

        takenItems.clear();

        for (short materialID = 1; materialID <= buildMaterialManager.getMaterialCount(); materialID++) {

            BuildMaterialHandle buildMaterialHandle = buildMaterialManager.getMaterialHandleFromMaterialID(materialID);
            float missing = buildInstance.getPlan().resolveNeed(buildMaterialHandle, buildInstance.getFittedCount())
                    - resolveStock(buildInstance, buildMaterialHandle);

            if (missing > CraftingSetting.MATERIAL_EPSILON)
                workshopManager.take(entityInstance, buildMaterialHandle.getRecipeMaterial(), missing, takenItems);
        }

        for (int i = 0; i < takenItems.size(); i++)
            buildInstance.getStore().getStoredItems().addTo(
                    takenItems.get(i).getItemDefinitionHandle(), takenItems.get(i).getStackCount());

        takenItems.clear();
    }

    // Strike \\

    boolean takesStroke(ItemInstance itemInstance) {
        return itemInstance != null
                && itemInstance.getItemDefinitionHandle().getToolTypeID() == workTypeHandle.getToolTypeID();
    }

    boolean strike(EntityInstance entityInstance, BuildInstance buildInstance, ItemInstance toolItemInstance) {

        if (buildInstance.isFinished())
            return false;

        survey(entityInstance, buildInstance);

        ItemInstance hammerItemInstance = toolItemInstance != null
                ? toolItemInstance
                : workshopManager.findTool(workTypeHandle);

        if (hammerItemInstance == null || findShortage(buildInstance) != null)
            return false;

        work(entityInstance, buildInstance, buildInstance.getFittedCount(), hammerItemInstance);

        if (!buildInstance.strike())
            return true;

        supply(entityInstance, buildInstance);
        fit(buildInstance, buildInstance.getFittedCount() + 1);

        if (buildInstance.isFinished() && buildInstance.getKeeper().isFinishedAtOnce())
            finish(entityInstance, buildInstance);

        return true;
    }

    private void work(
            EntityInstance entityInstance,
            BuildInstance buildInstance,
            int course,
            ItemInstance hammerItemInstance) {

        buildInstance.getKeeper().placeCourse(entityInstance, buildInstance, course, stationStruct.getTop());
        workshopManager.work(entityInstance, stationStruct, workTypeHandle, hammerItemInstance);
    }

    private void fit(BuildInstance buildInstance, int fittedCount) {

        int course = Math.min(fittedCount, buildInstance.getFittedCount());

        buildInstance.getStore().setFittedCount(fittedCount);
        buildInstance.getKeeper().showCourse(buildInstance, course);
    }

    boolean takeDown(EntityInstance entityInstance, BuildInstance buildInstance) {

        if (buildInstance.isBare())
            return false;

        survey(entityInstance, buildInstance);

        ItemInstance hammerItemInstance = workshopManager.findTool(workTypeHandle);

        if (hammerItemInstance == null)
            return false;

        work(entityInstance, buildInstance, buildInstance.getFittedCount() - 1, hammerItemInstance);

        if (buildInstance.strike())
            fit(buildInstance, buildInstance.getFittedCount() - 1);

        return true;
    }

    // Finish \\

    boolean finish(EntityInstance entityInstance, BuildInstance buildInstance) {

        if (!buildInstance.isFinished())
            return false;

        survey(entityInstance, buildInstance);

        if (!buildInstance.getKeeper().finish(entityInstance, buildInstance))
            return false;

        handBack(entityInstance, buildInstance);

        return true;
    }

    // Empty \\

    void handBack(EntityInstance entityInstance, BuildInstance buildInstance) {

        for (Reference2IntOpenHashMap.Entry<ItemDefinitionHandle> entry
                : buildInstance.getStore().getStoredItems().reference2IntEntrySet()) {

            int spare = Math.min(entry.getIntValue(), resolveSpare(buildInstance, entry.getKey()));

            entry.setValue(entry.getIntValue() - spare);

            while (spare > 0) {

                ItemInstance itemInstance = itemManager.createItem(entry.getKey());
                int count = Math.min(spare, entry.getKey().getStackSize());

                itemInstance.setStackCount(count);
                projectileManager.dropAround(entityInstance, itemInstance, spare,
                        CraftingSetting.BUILD_DROP_SPREAD);
                spare -= count;
            }
        }

        buildInstance.getStore().getStoredItems().clear();
    }

    private int resolveSpare(BuildInstance buildInstance, ItemDefinitionHandle itemDefinitionHandle) {

        for (short materialID = 1; materialID <= buildMaterialManager.getMaterialCount(); materialID++) {

            BuildMaterialHandle buildMaterialHandle = buildMaterialManager.getMaterialHandleFromMaterialID(materialID);

            if (buildMaterialHandle.isMadeOf(itemDefinitionHandle))
                return (int) ((resolveStock(buildInstance, buildMaterialHandle) + CraftingSetting.MATERIAL_EPSILON)
                        / itemDefinitionHandle.getWeight());
        }

        return 0;
    }
}

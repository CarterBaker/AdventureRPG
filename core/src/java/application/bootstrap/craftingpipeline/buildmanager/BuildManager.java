package application.bootstrap.craftingpipeline.buildmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.build.BuildInstance;
import application.bootstrap.craftingpipeline.build.BuildKeeper;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BuildManager extends ManagerPackage {

    /*
     * Runs everything that goes up in stages out of real materials, a ship in its yard and a house on its ground
     * alike, whoever keeps it: each BuildKeeper registers here and owns only what it stands in the world. strike() is
     * one blow of a hammer on what a being faces and setWorking() has the menu's worker go on at a steady beat, both
     * through BuildWorkBranch, while BuildOrderBranch has materials sent for. finish() takes the last step, clear()
     * hands back all that was put in, and describe() is the line a being reads by looking at it.
     */

    // Branches
    private BuildWorkBranch buildWorkBranch;
    private BuildOrderBranch buildOrderBranch;

    // Keepers
    private ObjectArrayList<BuildKeeper> buildKeepers;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.buildWorkBranch = create(BuildWorkBranch.class);
        this.buildOrderBranch = create(BuildOrderBranch.class);

        // Keepers
        this.buildKeepers = new ObjectArrayList<>();
    }

    @Override
    protected void update() {
        for (int keeper = 0; keeper < buildKeepers.size(); keeper++) {

            ObjectArrayList<? extends BuildInstance> buildInstances = buildKeepers.get(keeper).getBuilds();

            for (int i = buildInstances.size() - 1; i >= 0; i--) {
                buildOrderBranch.deliver(buildInstances.get(i));
                work(buildInstances.get(i));
            }
        }
    }

    // Management \\

    public void addKeeper(BuildKeeper buildKeeper) {
        buildKeepers.add(buildKeeper);
    }

    // Work \\

    public boolean strike(EntityInstance entityInstance, Vector3 origin, Vector3 direction, ItemInstance itemInstance) {

        if (!buildWorkBranch.takesStroke(itemInstance))
            return false;

        BuildInstance buildInstance = findTarget(entityInstance, origin, direction);

        return buildInstance != null && buildWorkBranch.strike(entityInstance, buildInstance, itemInstance);
    }

    public void setWorking(BuildInstance buildInstance, EntityInstance entityInstance, boolean takingDown) {
        buildInstance.setWorker(buildInstance.getWorker() == null ? entityInstance : null, takingDown);
    }

    private void work(BuildInstance buildInstance) {

        EntityInstance workerEntityInstance = buildInstance.getWorker();

        if (workerEntityInstance == null
                || !buildInstance.beat(internal.getDeltaTime(), CraftingSetting.WORKSHOP_STROKE_SECONDS))
            return;

        if (!isBeside(workerEntityInstance, buildInstance)
                || !(buildInstance.isTakingDown()
                        ? buildWorkBranch.takeDown(workerEntityInstance, buildInstance)
                        : buildWorkBranch.strike(workerEntityInstance, buildInstance, null)))
            buildInstance.setWorker(null, false);
    }

    // Finish \\

    public boolean finish(EntityInstance entityInstance, BuildInstance buildInstance) {
        return buildWorkBranch.finish(entityInstance, buildInstance);
    }

    public void clear(EntityInstance entityInstance, BuildInstance buildInstance) {

        handBack(entityInstance, buildInstance);
        buildInstance.getKeeper().clear(entityInstance, buildInstance);
    }

    public void handBack(EntityInstance entityInstance, BuildInstance buildInstance) {
        buildWorkBranch.handBack(entityInstance, buildInstance);
    }

    // Order \\

    public int resolveOrderPrice(BuildInstance buildInstance) {
        return buildOrderBranch.resolvePrice(buildInstance);
    }

    public boolean order(EntityInstance entityInstance, BuildInstance buildInstance) {
        return buildOrderBranch.order(entityInstance, buildInstance);
    }

    // Look \\

    public BuildInstance findTarget(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {

        for (int i = 0; i < buildKeepers.size(); i++) {

            BuildInstance buildInstance = buildKeepers.get(i).findTarget(entityInstance, origin, direction);

            if (buildInstance != null)
                return buildInstance;
        }

        return null;
    }

    public boolean isStanding(BuildInstance buildInstance) {
        return buildInstance.getKeeper().getBuilds().contains(buildInstance);
    }

    public boolean isBeside(EntityInstance entityInstance, BuildInstance buildInstance) {
        return buildInstance.getKeeper().isBeside(entityInstance, buildInstance);
    }

    public void survey(EntityInstance entityInstance, BuildInstance buildInstance) {
        buildWorkBranch.survey(entityInstance, buildInstance);
    }

    public float resolveAtHand(BuildInstance buildInstance, BuildMaterialHandle buildMaterialHandle) {
        return buildWorkBranch.resolveAtHand(buildInstance, buildMaterialHandle);
    }

    public String describe(EntityInstance entityInstance, BuildInstance buildInstance) {

        if (buildInstance.isFinished())
            return CraftingSetting.BUILD_TEXT_FINISHED;

        buildWorkBranch.survey(entityInstance, buildInstance);

        String title = buildInstance.getPlan().getStageTitle(
                buildInstance.getPlan().getStageIndex(buildInstance.getFittedCount()));
        BuildMaterialHandle buildMaterialHandle = buildWorkBranch.findShortage(buildInstance);

        if (buildMaterialHandle == null)
            return String.format(CraftingSetting.BUILD_FORMAT_READY, title);

        return String.format(CraftingSetting.BUILD_FORMAT_LACKING, title,
                buildInstance.getPlan().resolveNeed(buildMaterialHandle, buildInstance.getFittedCount()),
                buildMaterialHandle.getRecipeMaterial().getLabel(),
                buildWorkBranch.resolveAtHand(buildInstance, buildMaterialHandle));
    }
}

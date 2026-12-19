package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TreeGrowthBranch extends BranchPackage {

    /*
     * Main thread — grows every unwounded tree in the loaded world with the
     * game's days, and lets go of the shapes nothing has needed for a while.
     * A tree's shape only changes when its age crosses into its next growth
     * stage, so most checks find nothing to do; every so often the registry
     * is walked from where the last walk stopped, and only a few trees are
     * regrown and redrawn per walk, so a forest coming of age together never
     * costs a frame more than a few small rebuilds. A tree still virtual only
     * moves its age on; its new shape is grown when something first needs it.
     */

    // Internal
    private TreeManager treeManager;
    private TreeRegistryBranch treeRegistryBranch;
    private TreeRebuildBranch treeRebuildBranch;

    // Walk
    private ObjectArrayList<TreeInstance> trees;
    private int cursor;
    private float sinceCheck;

    // Internal \\

    @Override
    protected void create() {

        // Walk
        this.trees = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.treeManager = get(TreeManager.class);
        this.treeRegistryBranch = get(TreeRegistryBranch.class);
        this.treeRebuildBranch = get(TreeRebuildBranch.class);
    }

    // Update \\

    void update(float deltaTime) {

        sinceCheck += deltaTime;

        if (sinceCheck < WorldSetting.TREE_GROWTH_CHECK_SECONDS)
            return;

        float elapsed = sinceCheck;

        sinceCheck = 0f;
        treeRegistryBranch.collectTrees(trees);

        for (int i = 0; i < trees.size(); i++)
            trees.get(i).idle(elapsed);

        regrowDue(treeManager.getCurrentDay());
        trees.clear();
    }

    private void regrowDue(double currentDay) {

        int regrown = 0;

        for (int visited = 0; visited < trees.size() && regrown < WorldSetting.TREE_GROWTH_REBUILDS_PER_CHECK;
                visited++) {

            cursor = cursor >= trees.size() ? 0 : cursor;

            TreeInstance treeInstance = trees.get(cursor++);

            if (treeInstance.isWounded())
                continue;

            float age = treeInstance.resolveAge(currentDay);

            if (TreeInstance.toStage(age) == treeInstance.getGrowthStage())
                continue;

            treeInstance.regrow(age);
            treeRebuildBranch.rebuildTree(treeInstance, false);
            regrown++;
        }
    }
}

package application.bootstrap.worldpipeline.tree;

import engine.root.DataPackage;

public class TreeData extends DataPackage {

    /*
     * Persistent tree species record: registry and display names, the name
     * seed every one of its trees is salted with, the LOD seed its one shared
     * far model is grown from, its form, trunk, branching,
     * leaves, wood and growth, and how far a grown tree can reach from its
     * root sideways and upward, in blocks. Its four parts — bark, heartwood,
     * leaves and accent leaves — are resolved once at load to the texture
     * tile each is drawn from, the tint it is drawn with, the color it
     * shows from afar — its texture's average albedo under that tint —
     * whether it hides what lies behind it and whether it sways in the wind,
     * so geometry can be built on any thread without a lookup.
     */

    // Identity
    private final String treeName;
    private final String displayName;
    private final short treeID;
    private final int nameSeed;
    private final int lodSeed;

    // Shape
    private final TreeForm form;
    private final TreeTrunkStruct treeTrunkStruct;
    private final TreeBranchStruct branchesTreeBranchStruct;
    private final TreeLeafStruct leavesTreeLeafStruct;
    private final TreeWoodStruct treeWoodStruct;
    private final TreeGrowthStruct treeGrowthStruct;

    // Blocks
    private final float reachBlocks;
    private final float heightReachBlocks;

    // Parts
    private final int[] partTiles;
    private final int[] partColors;
    private final int[] partAlbedos;
    private final boolean[] partOpaque;
    private final boolean[] partSway;

    // Constructor \\

    public TreeData(
            String treeName,
            String displayName,
            short treeID,
            int nameSeed,
            int lodSeed,
            TreeForm form,
            TreeTrunkStruct treeTrunkStruct,
            TreeBranchStruct branchesTreeBranchStruct,
            TreeLeafStruct leavesTreeLeafStruct,
            TreeWoodStruct treeWoodStruct,
            TreeGrowthStruct treeGrowthStruct,
            float reachBlocks,
            float heightReachBlocks,
            int[] partTiles,
            int[] partColors,
            int[] partAlbedos,
            boolean[] partOpaque,
            boolean[] partSway) {

        this.treeName = treeName;
        this.displayName = displayName;
        this.treeID = treeID;
        this.nameSeed = nameSeed;
        this.lodSeed = lodSeed;

        this.form = form;
        this.treeTrunkStruct = treeTrunkStruct;
        this.branchesTreeBranchStruct = branchesTreeBranchStruct;
        this.leavesTreeLeafStruct = leavesTreeLeafStruct;
        this.treeWoodStruct = treeWoodStruct;
        this.treeGrowthStruct = treeGrowthStruct;

        this.reachBlocks = reachBlocks;
        this.heightReachBlocks = heightReachBlocks;

        this.partTiles = partTiles;
        this.partColors = partColors;
        this.partAlbedos = partAlbedos;
        this.partOpaque = partOpaque;
        this.partSway = partSway;
    }

    // Accessible \\

    public String getTreeName() {
        return treeName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public short getTreeID() {
        return treeID;
    }

    public int getNameSeed() {
        return nameSeed;
    }

    public int getLodSeed() {
        return lodSeed;
    }

    public TreeForm getForm() {
        return form;
    }

    public TreeTrunkStruct getTrunk() {
        return treeTrunkStruct;
    }

    public TreeBranchStruct getBranches() {
        return branchesTreeBranchStruct;
    }

    public TreeLeafStruct getLeaves() {
        return leavesTreeLeafStruct;
    }

    public TreeWoodStruct getWood() {
        return treeWoodStruct;
    }

    public TreeGrowthStruct getGrowth() {
        return treeGrowthStruct;
    }

    public float getReachBlocks() {
        return reachBlocks;
    }

    public float getHeightReachBlocks() {
        return heightReachBlocks;
    }

    public int[] getPartTiles() {
        return partTiles;
    }

    public int[] getPartColors() {
        return partColors;
    }

    public int[] getPartAlbedos() {
        return partAlbedos;
    }

    public boolean[] getPartOpaque() {
        return partOpaque;
    }

    public boolean[] getPartSway() {
        return partSway;
    }
}

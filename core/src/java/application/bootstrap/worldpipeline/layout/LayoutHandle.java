package application.bootstrap.worldpipeline.layout;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayoutHandle extends HandlePackage {

    /*
     * Persistent layout. Wraps LayoutData and delegates all access through
     * it.
     */

    // Internal
    private LayoutData layoutData;

    // Constructor \\

    public void constructor(LayoutData layoutData) {
        this.layoutData = layoutData;
    }

    // Accessible \\

    public LayoutData getLayoutData() {
        return layoutData;
    }

    public String getLayoutName() {
        return layoutData.getLayoutName();
    }

    public short getLayoutID() {
        return layoutData.getLayoutID();
    }

    public int getNameSeed() {
        return layoutData.getNameSeed();
    }

    public String getDisplayName() {
        return layoutData.getDisplayName();
    }

    public LayoutKind getKind() {
        return layoutData.getKind();
    }

    public float getWeight() {
        return layoutData.getWeight();
    }

    public int getRadiusBlocks() {
        return layoutData.getRadiusBlocks();
    }

    public int getMinGroundHeightBlocks() {
        return layoutData.getMinGroundHeightBlocks();
    }

    public int getMaxGroundHeightBlocks() {
        return layoutData.getMaxGroundHeightBlocks();
    }

    public int getMaxSlopeBlocks() {
        return layoutData.getMaxSlopeBlocks();
    }

    public String getCenterRole() {
        return layoutData.getCenterRole();
    }

    public LayoutRangeStruct getSpokes() {
        return layoutData.getSpokes();
    }

    public LayoutRangeStruct getSpokeLengthBlocks() {
        return layoutData.getSpokeLengthBlocks();
    }

    public LayoutRangeStruct getBranches() {
        return layoutData.getBranches();
    }

    public LayoutRangeStruct getBranchLengthBlocks() {
        return layoutData.getBranchLengthBlocks();
    }

    public float getBend() {
        return layoutData.getBend();
    }

    public int getSetbackBlocks() {
        return layoutData.getSetbackBlocks();
    }

    public int getMaxLots() {
        return layoutData.getMaxLots();
    }

    public String getFillRole() {
        return layoutData.getFillRole();
    }

    public ObjectArrayList<LayoutRoleStruct> getRoles() {
        return layoutData.getRoles();
    }

    public LayoutRangeStruct getOverpasses() {
        return layoutData.getOverpasses();
    }

    public int getWallRadiusBlocks() {
        return layoutData.getWallRadiusBlocks();
    }

    public boolean hasWall() {
        return layoutData.hasWall();
    }

    public int getTowerSpacingBlocks() {
        return layoutData.getTowerSpacingBlocks();
    }

    public LayoutRangeStruct getOutposts() {
        return layoutData.getOutposts();
    }

    public LayoutRangeStruct getTrailLengthBlocks() {
        return layoutData.getTrailLengthBlocks();
    }

    public float getOutpostChance() {
        return layoutData.getOutpostChance();
    }

    public LayoutRoadKind getLink() {
        return layoutData.getLink();
    }

    // The formula a dungeon grows by, null for every other kind
    public LayoutDungeonStruct getDungeon() {
        return layoutData.getDungeon();
    }

    public int getReachBlocks() {
        return layoutData.getReachBlocks();
    }
}

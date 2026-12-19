package application.bootstrap.worldpipeline.grid;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class GridRangeStruct extends StructPackage {

    /*
     * How far one grid reaches: the chunk render distance its slots are laid
     * for, the tree detail distance its trees are judged by, the reach of the
     * macro terrain beyond its rim, how far that terrain draws each tree as a
     * model of itself before its stand-ins take over, and the LOD level from
     * which its trees draw their species' shared model. A render distance of
     * zero streams no
     * chunks and a macro reach of zero no distant terrain. Grids follow a
     * shared range by reference, so a profile edited in place reaches every
     * grid following it, and keep a copy of the range their layout was last
     * laid for.
     */

    // Range
    private int renderDistance;
    private int renderHalf;
    private float renderRadius;
    private int treeDetailDistance;
    private float macroReachBlocks;
    private float treeModelBlocks;
    private int treeSharedLevel;

    // Management \\

    public void set(
            int renderDistance,
            int treeDetailDistance,
            float macroReachBlocks,
            float treeModelBlocks,
            int treeSharedLevel) {

        this.renderDistance = renderDistance;
        this.renderHalf = renderDistance / EngineSetting.RADIUS_SIDES;
        this.renderRadius = renderDistance * EngineSetting.HALF;
        this.treeDetailDistance = treeDetailDistance;
        this.macroReachBlocks = macroReachBlocks;
        this.treeModelBlocks = treeModelBlocks;
        this.treeSharedLevel = treeSharedLevel;
    }

    public void copy(GridRangeStruct gridRangeStruct) {
        set(
                gridRangeStruct.renderDistance,
                gridRangeStruct.treeDetailDistance,
                gridRangeStruct.macroReachBlocks,
                gridRangeStruct.treeModelBlocks,
                gridRangeStruct.treeSharedLevel);
    }

    public boolean matchesLayout(GridRangeStruct gridRangeStruct) {
        return renderDistance == gridRangeStruct.renderDistance && macroReachBlocks == gridRangeStruct.macroReachBlocks;
    }

    // Accessible \\

    public int getRenderDistance() {
        return renderDistance;
    }

    public int getRenderHalf() {
        return renderHalf;
    }

    public float getRenderRadius() {
        return renderRadius;
    }

    public int getTreeDetailDistance() {
        return treeDetailDistance;
    }

    public float getMacroReachBlocks() {
        return macroReachBlocks;
    }

    public float getTreeModelBlocks() {
        return treeModelBlocks;
    }

    public int getTreeSharedLevel() {
        return treeSharedLevel;
    }
}

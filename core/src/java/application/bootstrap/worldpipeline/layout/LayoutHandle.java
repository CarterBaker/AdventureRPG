package application.bootstrap.worldpipeline.layout;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayoutHandle extends HandlePackage {

    /*
     * Persistent layout. Wraps LayoutData and delegates all access through it.
     */

    // Internal
    private LayoutData layoutData;

    // Constructor \\

    public void constructor(LayoutData layoutData) {
        this.layoutData = layoutData;
    }

    // Accessible \\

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

    public boolean hasNaming() {
        return layoutData.hasNaming();
    }

    public String getNamingName() {
        return layoutData.getNamingName();
    }

    public LayoutPlacement getPlacement() {
        return layoutData.getPlacement();
    }

    public float getWeight() {
        return layoutData.getWeight();
    }

    public int getSeat() {
        return layoutData.getSeat();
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

    public ObjectArrayList<LayoutStepStruct> getSteps() {
        return layoutData.getSteps();
    }

    public LayoutRoadKind getLink() {
        return layoutData.getLink();
    }

    public int getReachBlocks() {
        return layoutData.getReachBlocks();
    }
}

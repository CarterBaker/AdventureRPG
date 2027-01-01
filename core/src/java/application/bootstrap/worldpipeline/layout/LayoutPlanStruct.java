package application.bootstrap.worldpipeline.layout;

import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import engine.root.StructPackage;

public class LayoutPlanStruct extends StructPackage {

    /*
     * A planned layout, immutable once sealed: the key no other plan of its
     * world has, the layout it follows, null for the roads between
     * settlements, the roads it lays, the passages it cuts, the walls it
     * raises and the constructs it stands on its lots, built in its
     * architecture or, where it has none, as authored: a settlement, the roads
     * between settlements, or any other pathed arrangement. Every position is
     * in the layout's own unwrapped blocks, measured around its reference
     * column, so the whole plan stays continuous across the world's wrap; a
     * world position is brought into it by its wrapped distance from the
     * reference. The bounds take in everything it lays.
     */

    // Reference
    private final long planKey;
    private final double referenceX;
    private final double referenceZ;

    // Style
    private final LayoutHandle layoutHandle;
    private final ArchitectureHandle architectureHandle;

    // Contents
    private final RoadPathStruct[] paths;
    private final PassagePathStruct[] passages;
    private final LayoutWallStruct[] walls;
    private final LayoutLotStruct[] lots;

    // Bounds
    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;

    // Constructor \\

    public LayoutPlanStruct(
            long planKey,
            double referenceX,
            double referenceZ,
            LayoutHandle layoutHandle,
            ArchitectureHandle architectureHandle,
            RoadPathStruct[] paths,
            PassagePathStruct[] passages,
            LayoutWallStruct[] walls,
            LayoutLotStruct[] lots,
            double minX,
            double maxX,
            double minZ,
            double maxZ) {

        // Reference
        this.planKey = planKey;
        this.referenceX = referenceX;
        this.referenceZ = referenceZ;

        // Style
        this.layoutHandle = layoutHandle;
        this.architectureHandle = architectureHandle;

        // Contents
        this.paths = paths;
        this.passages = passages;
        this.walls = walls;
        this.lots = lots;

        // Bounds
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
    }

    // Accessible \\

    public long getPlanKey() {
        return planKey;
    }

    public double getReferenceX() {
        return referenceX;
    }

    public double getReferenceZ() {
        return referenceZ;
    }

    public LayoutHandle getLayoutHandle() {
        return layoutHandle;
    }

    public boolean isFree() {
        return layoutHandle == null || layoutHandle.getPlacement() == LayoutPlacement.FREE;
    }

    public ArchitectureHandle getArchitectureHandle() {
        return architectureHandle;
    }

    public RoadPathStruct[] getPaths() {
        return paths;
    }

    public PassagePathStruct[] getPassages() {
        return passages;
    }

    public LayoutWallStruct[] getWalls() {
        return walls;
    }

    public LayoutLotStruct[] getLots() {
        return lots;
    }

    public double getMinX() {
        return minX;
    }

    public double getMaxX() {
        return maxX;
    }

    public double getMinZ() {
        return minZ;
    }

    public double getMaxZ() {
        return maxZ;
    }

    public boolean overlaps(double rectMinX, double rectMinZ, double rectMaxX, double rectMaxZ) {
        return rectMaxX >= minX && rectMinX <= maxX && rectMaxZ >= minZ && rectMinZ <= maxZ;
    }
}

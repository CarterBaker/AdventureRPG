package application.bootstrap.worldpipeline.settlement;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import engine.root.StructPackage;
import engine.util.mathematics.extras.Coordinate2Long;

public class SettlementSiteStruct extends StructPackage {

    /*
     * Where one settlement stands and what it is, settled before it is
     * planned: its layout and the architecture building it, the settlement
     * cell it belongs to, its centre column in wrapped world blocks and the
     * seed its layout is planned from. resolvePlanKey() tells apart every plan
     * the cell can hold, its settlement's own and the road out of each of its
     * sides, by the cell alone.
     */

    // Identity
    private final LayoutHandle layoutHandle;
    private final ArchitectureHandle architectureHandle;

    // Cell
    private final int cellX;
    private final int cellZ;

    // Centre
    private final long centerX;
    private final long centerZ;

    // Plan
    private final long seed;

    // Constructor \\

    public SettlementSiteStruct(
            LayoutHandle layoutHandle,
            ArchitectureHandle architectureHandle,
            int cellX,
            int cellZ,
            long centerX,
            long centerZ,
            long seed) {

        // Identity
        this.layoutHandle = layoutHandle;
        this.architectureHandle = architectureHandle;

        // Cell
        this.cellX = cellX;
        this.cellZ = cellZ;

        // Centre
        this.centerX = centerX;
        this.centerZ = centerZ;

        // Plan
        this.seed = seed;
    }

    // Accessible \\

    public LayoutHandle getLayoutHandle() {
        return layoutHandle;
    }

    public ArchitectureHandle getArchitectureHandle() {
        return architectureHandle;
    }

    public long getCenterX() {
        return centerX;
    }

    public long getCenterZ() {
        return centerZ;
    }

    public long getSeed() {
        return seed;
    }

    public long resolvePlanKey(int plan) {
        return Coordinate2Long.pack(cellX * WorldSetting.SETTLEMENT_PLAN_COUNT + plan, cellZ);
    }
}

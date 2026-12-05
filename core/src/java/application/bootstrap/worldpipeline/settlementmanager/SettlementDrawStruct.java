package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.layout.LayoutHandle;
import engine.root.StructPackage;

class SettlementDrawStruct extends StructPackage {

    /*
     * The village layouts one architecture grows on its own, in name order,
     * with their running weight totals, kept together so a draw never pairs
     * layouts from one table with weights from another while the tables are
     * rebuilt after a live edit.
     */

    // Draw
    private final LayoutHandle[] layouts;
    private final float[] cumulativeWeights;

    // Constructor \\

    SettlementDrawStruct(LayoutHandle[] layouts, float[] cumulativeWeights) {

        // Draw
        this.layouts = layouts;
        this.cumulativeWeights = cumulativeWeights;
    }

    // Accessible \\

    LayoutHandle[] getLayouts() {
        return layouts;
    }

    float[] getCumulativeWeights() {
        return cumulativeWeights;
    }
}

package application.bootstrap.worldpipeline.settlement;

import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import engine.root.StructPackage;

public class SettlementPlanStruct extends StructPackage {

    /*
     * A planned settlement, immutable once planned: the site it stands on, the
     * layout it lays, and its exits, the far ends of the streets leaving it,
     * each with the height of the street there and the heading it leaves
     * along, where the roads to its neighbours and its trails set out from.
     * Exits are in the layout's own unwrapped blocks.
     */

    // Site
    private final SettlementSiteStruct settlementSiteStruct;

    // Layout
    private final LayoutPlanStruct layoutPlanStruct;

    // Exits
    private final double[] exitX;
    private final double[] exitZ;
    private final float[] exitY;
    private final double[] exitHeadingX;
    private final double[] exitHeadingZ;

    // Constructor \\

    public SettlementPlanStruct(
            SettlementSiteStruct settlementSiteStruct,
            LayoutPlanStruct layoutPlanStruct,
            double[] exitX,
            double[] exitZ,
            float[] exitY,
            double[] exitHeadingX,
            double[] exitHeadingZ) {

        // Site
        this.settlementSiteStruct = settlementSiteStruct;

        // Layout
        this.layoutPlanStruct = layoutPlanStruct;

        // Exits
        this.exitX = exitX;
        this.exitZ = exitZ;
        this.exitY = exitY;
        this.exitHeadingX = exitHeadingX;
        this.exitHeadingZ = exitHeadingZ;
    }

    // Accessible \\

    public SettlementSiteStruct getSite() {
        return settlementSiteStruct;
    }

    public LayoutPlanStruct getLayout() {
        return layoutPlanStruct;
    }

    public int getExitCount() {
        return exitX.length;
    }

    public double getExitX(int index) {
        return exitX[index];
    }

    public double getExitZ(int index) {
        return exitZ[index];
    }

    public float getExitY(int index) {
        return exitY[index];
    }

    public double getExitHeadingX(int index) {
        return exitHeadingX[index];
    }

    public double getExitHeadingZ(int index) {
        return exitHeadingZ[index];
    }
}

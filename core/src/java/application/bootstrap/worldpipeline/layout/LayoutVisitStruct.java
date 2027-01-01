package application.bootstrap.worldpipeline.layout;

import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import engine.root.StructPackage;

public class LayoutVisitStruct extends StructPackage {

    /*
     * Where a point stands among the planned layouts: the plan and the lot whose construct's box holds it, or nothing.
     * Held by its reader and written again on every lookup, so finding one allocates nothing.
     */

    // Visit
    private LayoutPlanStruct layoutPlanStruct;
    private LayoutLotStruct layoutLotStruct;

    // Management \\

    public void set(LayoutPlanStruct layoutPlanStruct, LayoutLotStruct layoutLotStruct) {

        this.layoutPlanStruct = layoutPlanStruct;
        this.layoutLotStruct = layoutLotStruct;
    }

    public void clear() {

        this.layoutPlanStruct = null;
        this.layoutLotStruct = null;
    }

    // Accessible \\

    public boolean isFound() {
        return layoutLotStruct != null;
    }

    public LayoutHandle getLayoutHandle() {
        return layoutPlanStruct.getLayoutHandle();
    }

    public ConstructHandle getConstructHandle() {
        return layoutLotStruct.getConstructHandle();
    }

    public long getHomeIdentity() {
        return IdentityUtility.fromHome(
                layoutLotStruct.getAnchorX(), layoutLotStruct.getAnchorY(), layoutLotStruct.getAnchorZ(),
                getConstructHandle().getMainDwelling().getNumber());
    }

    public LayoutPlanStruct getPlan() {
        return layoutPlanStruct;
    }
}

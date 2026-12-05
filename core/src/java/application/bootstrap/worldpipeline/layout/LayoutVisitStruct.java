package application.bootstrap.worldpipeline.layout;

import application.bootstrap.worldpipeline.construct.ConstructHandle;
import engine.root.StructPackage;

public class LayoutVisitStruct extends StructPackage {

    /*
     * Where a point stands among the planned layouts: the plan and the lot
     * whose construct's box holds it, or nothing. Held by its reader and
     * written again on every lookup, so finding one allocates nothing.
     */

    // Visit
    private LayoutPlanStruct plan;
    private LayoutLotStruct lot;

    // Management \\

    public void set(LayoutPlanStruct plan, LayoutLotStruct lot) {
        this.plan = plan;
        this.lot = lot;
    }

    public void clear() {
        this.plan = null;
        this.lot = null;
    }

    // Accessible \\

    public boolean isFound() {
        return lot != null;
    }

    // The layout the lot was laid by, null for a lot of the roads between settlements
    public LayoutHandle getLayoutHandle() {
        return plan.getLayoutHandle();
    }

    public ConstructHandle getConstructHandle() {
        return lot.getConstructHandle();
    }

    public LayoutPlanStruct getPlan() {
        return plan;
    }

    public LayoutLotStruct getLot() {
        return lot;
    }
}

package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import engine.root.AsyncContainerPackage;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettlementCollectAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for gathering the layouts that reach a stretch of
     * the world: each found layout kept sorted by the key that orders it, in
     * two parallel lists reused from call to call, roads before settlements
     * and cells in one fixed order, so every chunk lays
     * overlapping layouts alike, the gathered layouts handed to a
     * single-point query, the fold and transform a globe's cells and
     * centres are carried through, and the canonical east and south
     * neighbours of the cell whose links are being gathered.
     */

    // Order
    LongArrayList orders;
    ObjectArrayList<LayoutPlanStruct> orderedLayouts;

    // Query
    ObjectArrayList<LayoutPlanStruct> layouts;

    // Globe
    GlobeFrameStruct globeFrameStruct;
    FrameTransformStruct frameTransformStruct;

    // Links
    long[] neighbourCells;
    int[] neighbourTurns;

    // Internal \\

    @Override
    protected void create() {

        this.orders = new LongArrayList();
        this.orderedLayouts = new ObjectArrayList<>();
        this.layouts = new ObjectArrayList<>();
        this.globeFrameStruct = new GlobeFrameStruct();
        this.frameTransformStruct = new FrameTransformStruct();

        // Links
        this.neighbourCells = new long[WorldSetting.SETTLEMENT_LINK_DIRECTIONS];
        this.neighbourTurns = new int[WorldSetting.SETTLEMENT_LINK_DIRECTIONS];
    }

    // Accessible \\

    @Override
    public void reset() {

        orders.clear();
        orderedLayouts.clear();
    }
}

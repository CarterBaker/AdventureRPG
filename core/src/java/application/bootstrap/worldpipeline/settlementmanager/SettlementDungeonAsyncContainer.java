package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.construct.ConstructJoinStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import engine.root.AsyncContainerPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettlementDungeonAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for planning one dungeon: the exits still open to
     * grow from and the exits closed, each the piece it leads out of, the
     * connector it is and how many joins lie between it and the start, and
     * where the piece tried last stands joined on.
     */

    // Open
    ObjectArrayList<LayoutLotStruct> openLots;
    IntArrayList openConnectors;
    IntArrayList openDepths;

    // Closed
    ObjectArrayList<LayoutLotStruct> closedLots;
    IntArrayList closedConnectors;
    IntArrayList closedDepths;

    // Join
    ConstructJoinStruct constructJoinStruct;

    // Internal \\

    @Override
    protected void create() {

        this.openLots = new ObjectArrayList<>();
        this.openConnectors = new IntArrayList();
        this.openDepths = new IntArrayList();
        this.closedLots = new ObjectArrayList<>();
        this.closedConnectors = new IntArrayList();
        this.closedDepths = new IntArrayList();
        this.constructJoinStruct = new ConstructJoinStruct();
    }

    // Accessible \\

    @Override
    public void reset() {

        openLots.clear();
        openConnectors.clear();
        openDepths.clear();
        closedLots.clear();
        closedConnectors.clear();
        closedDepths.clear();
    }
}

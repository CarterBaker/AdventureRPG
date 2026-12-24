package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructJoinStruct;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import engine.root.AsyncContainerPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettlementPlanAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for planning one settlement or one road between
     * settlements: the site planned, its draft and the draws it takes, the hub its
     * streets gather at and the anchor its centre construct stands on, with how
     * far that construct reaches, the ring around it, the spots its site rule
     * weighed, the centreline being drawn, where a point stands against a road,
     * the streets laid so far in the order lots fill them and the spokes among
     * them, the queue of roles its lots fill, its exits, the gates cut through its
     * wall, and a dungeon's exits still open to grow from and those closed, each
     * the piece it leads out of, the connector it is and how many joins lie
     * between it and the start.
     */

    // Plan
    SettlementSiteStruct settlementSiteStruct;
    LayoutDraftStruct layoutDraftStruct;
    LayoutRandomStruct layoutRandomStruct;

    // Hub
    double hubX;
    double hubZ;
    float hubY;

    // Anchor
    boolean anchored;
    double anchorX;
    double anchorZ;
    float anchorY;
    double anchorClear;
    RoadPathStruct ringRoadPathStruct;

    // Site
    double[] siteSpots;

    // Centreline
    DoubleArrayList pointX;
    DoubleArrayList pointZ;

    // Query
    RoadQueryStruct roadQueryStruct;

    // Streets
    ObjectArrayList<RoadPathStruct> streets;
    ObjectArrayList<RoadPathStruct> spokes;

    // Lots
    ObjectArrayList<String> roleQueue;

    // Exits
    DoubleArrayList exitX;
    DoubleArrayList exitZ;
    FloatArrayList exitY;
    DoubleArrayList exitHeadingX;
    DoubleArrayList exitHeadingZ;

    // Gates
    FloatArrayList gateStarts;
    FloatArrayList gateEnds;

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

    // Frames
    FrameTransformStruct frameTransformStruct;
    FrameTransformStruct identityFrameTransformStruct;

    // Internal \\

    @Override
    protected void create() {

        this.siteSpots = new double[WorldSetting.SETTLEMENT_SITE_SPOT_COUNT * WorldSetting.SETTLEMENT_SITE_SPOT_FIELDS];
        this.pointX = new DoubleArrayList();
        this.pointZ = new DoubleArrayList();
        this.roadQueryStruct = new RoadQueryStruct();
        this.streets = new ObjectArrayList<>();
        this.spokes = new ObjectArrayList<>();
        this.roleQueue = new ObjectArrayList<>();
        this.exitX = new DoubleArrayList();
        this.exitZ = new DoubleArrayList();
        this.exitY = new FloatArrayList();
        this.exitHeadingX = new DoubleArrayList();
        this.exitHeadingZ = new DoubleArrayList();
        this.gateStarts = new FloatArrayList();
        this.gateEnds = new FloatArrayList();
        this.openLots = new ObjectArrayList<>();
        this.openConnectors = new IntArrayList();
        this.openDepths = new IntArrayList();
        this.closedLots = new ObjectArrayList<>();
        this.closedConnectors = new IntArrayList();
        this.closedDepths = new IntArrayList();
        this.constructJoinStruct = new ConstructJoinStruct();
        this.frameTransformStruct = new FrameTransformStruct();
        this.identityFrameTransformStruct = new FrameTransformStruct();
    }

    // Accessible \\

    @Override
    public void reset() {

        settlementSiteStruct = null;
        layoutDraftStruct = null;
        layoutRandomStruct = null;
        anchored = false;
        ringRoadPathStruct = null;
        pointX.clear();
        pointZ.clear();
        streets.clear();
        spokes.clear();
        roleQueue.clear();
        exitX.clear();
        exitZ.clear();
        exitY.clear();
        exitHeadingX.clear();
        exitHeadingZ.clear();
        gateStarts.clear();
        gateEnds.clear();
        openLots.clear();
        openConnectors.clear();
        openDepths.clear();
        closedLots.clear();
        closedConnectors.clear();
        closedDepths.clear();
    }
}

package application.bootstrap.worldpipeline.layoutmanager;

import java.util.Arrays;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import engine.root.AsyncContainerPackage;

public class LayoutYardAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for levelling the yards of one chunk. Per quarter of a block column: how far the nearest lot
     * lies, the layer that lot's ground is levelled to, and the layers the roads near it allow. Per column: whether it
     * lies in a yard and whether a road, a wall or water holds it as it is.
     */

    // Lots
    double[] quarterDistanceSquared;
    int[] quarterGroundLayer;

    // Roads
    int[] quarterLowestLayer;
    int[] quarterHighestLayer;

    // Columns
    boolean[] columnInYard;
    boolean[] columnHeld;

    // Column
    int[] levelledLayers;

    // Query
    RoadQueryStruct roadQueryStruct;
    FrameTransformStruct frameTransformStruct;

    // Internal \\

    @Override
    protected void create() {

        // Lots
        this.quarterDistanceSquared = new double[WorldSetting.LAYOUT_YARD_CHUNK_QUARTER_COUNT];
        this.quarterGroundLayer = new int[WorldSetting.LAYOUT_YARD_CHUNK_QUARTER_COUNT];

        // Roads
        this.quarterLowestLayer = new int[WorldSetting.LAYOUT_YARD_CHUNK_QUARTER_COUNT];
        this.quarterHighestLayer = new int[WorldSetting.LAYOUT_YARD_CHUNK_QUARTER_COUNT];

        // Columns
        this.columnInYard = new boolean[WorldSetting.CONSTRUCT_STAMP_COLUMN_COUNT];
        this.columnHeld = new boolean[WorldSetting.CONSTRUCT_STAMP_COLUMN_COUNT];

        // Column
        this.levelledLayers = new int[WorldSetting.LAYOUT_YARD_COLUMN_QUARTER_COUNT];

        // Query
        this.roadQueryStruct = new RoadQueryStruct();
        this.frameTransformStruct = new FrameTransformStruct();
    }

    // Accessible \\

    @Override
    public void reset() {

        Arrays.fill(quarterDistanceSquared, Double.MAX_VALUE);
        Arrays.fill(quarterLowestLayer, Integer.MIN_VALUE);
        Arrays.fill(quarterHighestLayer, Integer.MAX_VALUE);
        Arrays.fill(columnInYard, false);
        Arrays.fill(columnHeld, false);
    }
}

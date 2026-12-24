package application.bootstrap.worldpipeline.roadmanager;

import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import engine.root.AsyncContainerPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class RoadRouteAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for routing one road: the surface sample the land is
     * read through, the grid it is routed across, where it starts, how coarse its
     * cells are and how many lie across and along, and per cell the ground's
     * height, read only once a search reaches it, whether water stands there, the
     * cheapest cost found to it, the cell it was reached from and whether it is
     * settled, with the open cells' heap by cost and the route traced back, before
     * and after it is rounded. The per-cell arrays only grow, so routing allocates
     * nothing once warm.
     */

    // Surface
    TerrainSurfaceSampleStruct terrainSurfaceSampleStruct;

    // Grid
    double gridOriginX;
    double gridOriginZ;
    double gridCellBlocks;
    int gridWidth;
    int gridHeight;

    // Cells
    float[] heights;
    boolean[] wet;
    float[] costs;
    int[] parents;
    boolean[] settled;

    // Heap
    IntArrayList heapCells;
    FloatArrayList heapKeys;

    // Route
    DoubleArrayList routeX;
    DoubleArrayList routeZ;
    DoubleArrayList swapX;
    DoubleArrayList swapZ;

    // Internal \\

    @Override
    protected void create() {

        this.terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        this.heights = new float[0];
        this.wet = new boolean[0];
        this.costs = new float[0];
        this.parents = new int[0];
        this.settled = new boolean[0];
        this.heapCells = new IntArrayList();
        this.heapKeys = new FloatArrayList();
        this.routeX = new DoubleArrayList();
        this.routeZ = new DoubleArrayList();
        this.swapX = new DoubleArrayList();
        this.swapZ = new DoubleArrayList();
    }

    // Accessible \\

    void prepare(int cellCount) {

        if (heights.length < cellCount) {
            heights = new float[cellCount];
            wet = new boolean[cellCount];
            costs = new float[cellCount];
            parents = new int[cellCount];
            settled = new boolean[cellCount];
        }

        for (int i = 0; i < cellCount; i++) {
            heights[i] = Float.NaN;
            costs[i] = Float.MAX_VALUE;
            settled[i] = false;
        }
    }

    @Override
    public void reset() {

        terrainSurfaceSampleStruct.getBlend().reset();
        heapCells.clear();
        heapKeys.clear();
        routeX.clear();
        routeZ.clear();
        swapX.clear();
        swapZ.clear();
    }
}

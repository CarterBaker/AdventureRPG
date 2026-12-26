package application.bootstrap.universepipeline.star;

import engine.root.StructPackage;

public class StarGridStruct extends StructPackage {

    /*
     * One of the grids of cells a sky of stars is written into: how many cells
     * a side of each of the six faces has, the row of the picture it starts
     * on, how many stars a cell holds, and how far past a cell's edge, in
     * cells, the light of a star in it may reach.
     */

    // Internal
    private final int cells;
    private final int firstRow;
    private final int slots;
    private final double edge;

    // Constructor \\

    public StarGridStruct(int cells, int firstRow, int slots, double edge) {

        // Internal
        this.cells = cells;
        this.firstRow = firstRow;
        this.slots = slots;
        this.edge = edge;
    }

    // Accessible \\

    public int getCells() {
        return cells;
    }

    public int getFirstRow() {
        return firstRow;
    }

    public int getSlots() {
        return slots;
    }

    public double getEdge() {
        return edge;
    }
}

package application.bootstrap.worldpipeline.world;

import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class ScatterLatticeStruct extends StructPackage {

    /*
     * The lattice of cells a scattered probable biome draws its patches in,
     * seen from one place. On a torus the cells divide the world's extent and
     * wrap with it, and the place is its world position. On a globe each cube
     * face is divided into whole square cells, the place is its position on
     * the face it stands on, and a cell beyond that face's edges is folded
     * onto the face it truly lies on: its hash is that face cell's, and what
     * it draws is laid in that face's own axes and turned into the place's, so
     * a patch is the same patch from either side of an edge. A cell resolved
     * here gives where a point drawn in it stands from the place and in the
     * world's own coordinates, and turns an offset from the place into the
     * cell's own axes.
     */

    // Query
    private boolean globe;
    private double queryX;
    private double queryZ;
    private double worldWidthBlocks;
    private double worldHeightBlocks;
    private int faceBlocks;
    private int queryFace;

    // Lattice
    private int cellCountX;
    private int cellCountZ;
    private double cellWidthBlocks;
    private double cellHeightBlocks;

    // Cell
    private int cellX;
    private int cellZ;
    private long cellKeyX;
    private int cellKeyZ;
    private int cellFace;
    private int cellTurns;
    private final GlobeFrameStruct foldGlobeFrameStruct = new GlobeFrameStruct();

    // Query \\

    public void setTorusQuery(double blockX, double blockZ, double worldWidthBlocks, double worldHeightBlocks) {

        this.globe = false;
        this.queryX = blockX;
        this.queryZ = blockZ;
        this.worldWidthBlocks = worldWidthBlocks;
        this.worldHeightBlocks = worldHeightBlocks;
    }

    public void setGlobeQuery(int faceBlocks, int face, double faceU, double faceV) {

        this.globe = true;
        this.faceBlocks = faceBlocks;
        this.queryFace = face;
        this.queryX = faceU;
        this.queryZ = faceV;
    }

    // Lattice \\

    public void configure(double cellSizeBlocks) {

        if (globe) {
            this.cellCountX = Math.max(1, (int) (faceBlocks / cellSizeBlocks));
            this.cellCountZ = cellCountX;
            this.cellWidthBlocks = (double) faceBlocks / cellCountX;
            this.cellHeightBlocks = cellWidthBlocks;
            return;
        }

        this.cellCountX = Math.max(1, (int) (worldWidthBlocks / cellSizeBlocks));
        this.cellCountZ = Math.max(1, (int) (worldHeightBlocks / cellSizeBlocks));
        this.cellWidthBlocks = worldWidthBlocks / cellCountX;
        this.cellHeightBlocks = worldHeightBlocks / cellCountZ;
    }

    public void resolveCell(int cellX, int cellZ) {

        this.cellX = cellX;
        this.cellZ = cellZ;

        if (!globe) {
            this.cellKeyX = Math.floorMod(cellX, cellCountX);
            this.cellKeyZ = Math.floorMod(cellZ, cellCountZ);
            this.cellTurns = 0;
            return;
        }

        int span = cellCountX;

        GlobeUtility.foldPoint(
                span,
                queryFace,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * cellX + 1.0 - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * cellZ + 1.0 - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * queryX / cellWidthBlocks - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * queryZ / cellHeightBlocks - span,
                0,
                foldGlobeFrameStruct);

        int keyU = (int) Math.round((foldGlobeFrameStruct.getFoldA() - 1.0 + span) * EngineSetting.HALF_DOUBLE);
        int keyV = (int) Math.round((foldGlobeFrameStruct.getFoldB() - 1.0 + span) * EngineSetting.HALF_DOUBLE);

        this.cellFace = foldGlobeFrameStruct.getFace();
        this.cellKeyX = (long) cellFace * span + keyU;
        this.cellKeyZ = keyV;
        this.cellTurns = foldGlobeFrameStruct.getTurns();
    }

    // Cell \\

    public double toQueryX(double fractionX, double fractionZ) {

        if (!globe)
            return (cellX + fractionX) * cellWidthBlocks;

        return (cellX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellWidthBlocks + GlobeUtility.turnX(
                (fractionX - EngineSetting.HALF_DOUBLE) * cellWidthBlocks, (fractionZ - EngineSetting.HALF_DOUBLE)
                * cellHeightBlocks, -cellTurns);
    }

    public double toQueryZ(double fractionX, double fractionZ) {

        if (!globe)
            return (cellZ + fractionZ) * cellHeightBlocks;

        return (cellZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellHeightBlocks + GlobeUtility.turnZ(
                (fractionX - EngineSetting.HALF_DOUBLE) * cellWidthBlocks, (fractionZ - EngineSetting.HALF_DOUBLE)
                * cellHeightBlocks, -cellTurns);
    }

    public double toCanonicalX(double fractionX, double fractionZ) {

        if (!globe)
            return toQueryX(fractionX, fractionZ);

        int keyU = (int) (cellKeyX - (long) cellFace * cellCountX);

        return GlobeUtility.faceOriginX(cellFace, faceBlocks) + (keyU + fractionX) * cellWidthBlocks;
    }

    public double toCanonicalZ(double fractionX, double fractionZ) {
        return globe ? (cellKeyZ + fractionZ) * cellHeightBlocks : toQueryZ(fractionX, fractionZ);
    }

    public double toCellX(double offsetX, double offsetZ) {
        return GlobeUtility.turnX(offsetX, offsetZ, cellTurns);
    }

    public double toCellZ(double offsetX, double offsetZ) {
        return GlobeUtility.turnZ(offsetX, offsetZ, cellTurns);
    }

    // Accessible \\

    public double getQueryX() {
        return queryX;
    }

    public double getQueryZ() {
        return queryZ;
    }

    int getCellCountX() {
        return cellCountX;
    }

    int getCellCountZ() {
        return cellCountZ;
    }

    public double getCellWidthBlocks() {
        return cellWidthBlocks;
    }

    public double getCellHeightBlocks() {
        return cellHeightBlocks;
    }

    public long getCellKeyX() {
        return cellKeyX;
    }

    public int getCellKeyZ() {
        return cellKeyZ;
    }
}

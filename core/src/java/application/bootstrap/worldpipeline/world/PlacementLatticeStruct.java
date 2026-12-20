package application.bootstrap.worldpipeline.world;

import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class PlacementLatticeStruct extends StructPackage {

    /*
     * The placement cells a planner rolls its sites in, around one home chunk.
     * On a torus they are the cells ConstructPlacementUtility lays, a spacing
     * wide and wrapping with the world, and positions are the world's own. On
     * a globe each cube face holds a whole number of square cells, as near the
     * spacing as fits, laid on the home face's plane and run on past its
     * edges; a cell resolved here is folded onto the face cell it truly is, so
     * it rolls by that cell and draws its anchor and every offset in that
     * face's axes, turned into the home's. Ranges are given and anchors
     * returned in the home's coordinates, the chart its grid holds it in, so a
     * site stands the same however a chart lays it.
     */

    // Home
    private SurfacePointStruct homeSurfacePointStruct;
    private WorldHandle worldHandle;
    private boolean globe;

    // Lattice
    private int spacingBlocks;
    private int cellsPerFace;
    private double cellBlocks;

    // Cell
    private int cellX;
    private int cellZ;
    private int keyX;
    private int keyZ;
    private int chartTurns;
    private int faceTurns;
    private final GlobeFrameStruct foldGlobeFrameStruct = new GlobeFrameStruct();

    // Home \\

    public void setHome(SurfacePointStruct homeSurfacePointStruct) {

        this.homeSurfacePointStruct = homeSurfacePointStruct;
        this.worldHandle = homeSurfacePointStruct.getWorldHandle();
        this.globe = homeSurfacePointStruct.isGlobe();
    }

    // Lattice \\

    public void configure(int spacingBlocks) {

        this.spacingBlocks = spacingBlocks;

        if (!globe)
            return;

        this.cellsPerFace = Math.max(1, homeSurfacePointStruct.getFaceBlocks() / spacingBlocks);
        this.cellBlocks = (double) homeSurfacePointStruct.getFaceBlocks() / cellsPerFace;
    }

    public void collectCells(
            long minX,
            long minZ,
            long maxX,
            long maxZ,
            IntArrayList outCellsX,
            IntArrayList outCellsZ) {

        if (!globe) {
            ConstructPlacementUtility.collectCells(
                    minX, maxX, worldHandle.getWorldScale().x, spacingBlocks, outCellsX);
            ConstructPlacementUtility.collectCells(
                    minZ, maxZ, worldHandle.getWorldScale().y, spacingBlocks, outCellsZ);
            return;
        }

        double firstU =
                Math.min(homeSurfacePointStruct.toFaceU(minX, minZ), homeSurfacePointStruct.toFaceU(maxX, maxZ));
        double lastU = Math.max(homeSurfacePointStruct.toFaceU(minX, minZ), homeSurfacePointStruct.toFaceU(maxX, maxZ));
        double firstV =
                Math.min(homeSurfacePointStruct.toFaceV(minX, minZ), homeSurfacePointStruct.toFaceV(maxX, maxZ));
        double lastV = Math.max(homeSurfacePointStruct.toFaceV(minX, minZ), homeSurfacePointStruct.toFaceV(maxX, maxZ));

        addCellSpan(firstU, lastU, outCellsX);
        addCellSpan(firstV, lastV, outCellsZ);
    }

    private void addCellSpan(double first, double last, IntArrayList outCells) {

        outCells.clear();

        for (int cell = (int) Math.floor(first / cellBlocks); cell <= (int) Math.floor(last / cellBlocks); cell++)
            outCells.add(cell);
    }

    public void resolveCell(int cellX, int cellZ) {

        this.cellX = cellX;
        this.cellZ = cellZ;

        if (!globe) {
            this.keyX = cellX;
            this.keyZ = cellZ;
            this.chartTurns = 0;
            this.faceTurns = 0;
            return;
        }

        int span = cellsPerFace;

        GlobeUtility.foldPoint(
                span,
                homeSurfacePointStruct.getHomeFace(),
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * cellX + 1.0 - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * cellZ + 1.0 - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * homeSurfacePointStruct.getHomeU() / cellBlocks - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * homeSurfacePointStruct.getHomeV() / cellBlocks - span,
                homeSurfacePointStruct.getHomeTurns(),
                foldGlobeFrameStruct);

        this.keyX = (int) GlobeUtility.faceOriginX(foldGlobeFrameStruct.getFace(), span)
                + (int) Math.round((foldGlobeFrameStruct.getFoldA() - 1.0 + span) * EngineSetting.HALF_DOUBLE);
        this.keyZ = (int) Math.round((foldGlobeFrameStruct.getFoldB() - 1.0 + span) * EngineSetting.HALF_DOUBLE);
        this.chartTurns = foldGlobeFrameStruct.getTurns();
        this.faceTurns = chartTurns - homeSurfacePointStruct.getHomeTurns();
    }

    // Anchor \\

    public long anchorX(float rollX, float rollZ, int separationBlocks) {

        if (!globe)
            return ConstructPlacementUtility.computeCellAnchor(cellX, spacingBlocks, separationBlocks, rollX);

        return (long) Math.floor(homeSurfacePointStruct.toChartX(anchorU(rollX, rollZ, separationBlocks),
                anchorV(rollX, rollZ, separationBlocks)));
    }

    public long anchorZ(float rollX, float rollZ, int separationBlocks) {

        if (!globe)
            return ConstructPlacementUtility.computeCellAnchor(cellZ, spacingBlocks, separationBlocks, rollZ);

        return (long) Math.floor(homeSurfacePointStruct.toChartZ(anchorU(rollX, rollZ, separationBlocks),
                anchorV(rollX, rollZ, separationBlocks)));
    }

    private double anchorU(float rollX, float rollZ, int separationBlocks) {
        return (cellX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellBlocks + GlobeUtility.turnX(
                drawOffset(rollX, separationBlocks), drawOffset(rollZ, separationBlocks), -faceTurns);
    }

    private double anchorV(float rollX, float rollZ, int separationBlocks) {
        return (cellZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellBlocks + GlobeUtility.turnZ(
                drawOffset(rollX, separationBlocks), drawOffset(rollZ, separationBlocks), -faceTurns);
    }

    private double drawOffset(float roll, int separationBlocks) {

        double usable = cellBlocks - separationBlocks;

        return separationBlocks * EngineSetting.HALF_DOUBLE + Math.min(roll * usable, usable - 1.0)
                - cellBlocks * EngineSetting.HALF_DOUBLE;
    }

    // Turns \\

    public double turnToChartX(double offsetX, double offsetZ) {
        return GlobeUtility.turnX(offsetX, offsetZ, -chartTurns);
    }

    public double turnToChartZ(double offsetX, double offsetZ) {
        return GlobeUtility.turnZ(offsetX, offsetZ, -chartTurns);
    }

    // Accessible \\

    public int getKeyX() {
        return keyX;
    }

    public int getKeyZ() {
        return keyZ;
    }

    public int getChartTurns() {
        return chartTurns;
    }
}

package application.bootstrap.worldpipeline.river;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class RiverNetworkStruct extends StructPackage {

    /*
     * One world's drainage, immutable once built: per drainage cell the
     * neighbour it drains into, the strength of the river it carries there as
     * steps of doubled flow past the river threshold, none where too little
     * water gathers to make one, and the level the river's surface keeps at
     * the cell's heart, never rising downstream. A near bit marks every cell
     * close enough to a river for one to reach it, so a query far from water
     * costs a single lookup. Each cell's heart is jittered by a hash so rivers
     * never run on the grid; a sink keeps its centre. Cells wrap both ways as
     * a torus does; a globe's cells are whole cells of every cube face, laid
     * face after face, a cell stepped to past a face's edge folded onto the
     * cell it truly is, each cell's directions read in its own face's axes.
     */

    // World
    private final WorldHandle worldHandle;
    private final long seed;
    private final int biomeRevision;

    // Grid
    private final int cellCountX;
    private final int cellCountZ;
    private final int cellsPerFace;
    private final double cellSizeBlocks;

    // Cells
    private final byte[] downstream;
    private final byte[] strength;
    private final short[] levelBlocks;
    private final long[] nearWords;

    // Constructor \\

    public RiverNetworkStruct(
            WorldHandle worldHandle,
            int biomeRevision,
            int cellCountX,
            int cellCountZ,
            int cellsPerFace,
            double cellSizeBlocks,
            byte[] downstream,
            byte[] strength,
            short[] levelBlocks,
            long[] nearWords) {

        // World
        this.worldHandle = worldHandle;
        this.seed = worldHandle.getSeed();
        this.biomeRevision = biomeRevision;

        // Grid
        this.cellCountX = cellCountX;
        this.cellCountZ = cellCountZ;
        this.cellsPerFace = cellsPerFace;
        this.cellSizeBlocks = cellSizeBlocks;

        // Cells
        this.downstream = downstream;
        this.strength = strength;
        this.levelBlocks = levelBlocks;
        this.nearWords = nearWords;
    }

    // Grid \\

    public static int getDirectionX(int direction) {
        return WorldSetting.RIVER_NETWORK_DIRECTION_X[direction];
    }

    public static int getDirectionZ(int direction) {
        return WorldSetting.RIVER_NETWORK_DIRECTION_Z[direction];
    }

    public static int getDirectionCount() {
        return WorldSetting.RIVER_NETWORK_DIRECTION_X.length;
    }

    public static int toIndex(
            int cellCountX,
            int cellCountZ,
            int cellsPerFace,
            int cellX,
            int cellZ,
            GlobeFrameStruct globeFrameStruct) {

        if (cellsPerFace == 0)
            return Math.floorMod(cellZ, cellCountZ) * cellCountX + Math.floorMod(cellX, cellCountX);

        int face = GlobeUtility.faceOf(cellX, cellsPerFace);

        GlobeUtility.foldPoint(
                cellsPerFace, face,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * (cellX - GlobeUtility.faceOriginX(face, cellsPerFace)) + 1.0
                - cellsPerFace,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * cellZ + 1.0 - cellsPerFace,
                0.0, 0.0, 0, globeFrameStruct);

        int u = (int) Math.round((globeFrameStruct.getFoldA() - 1.0 + cellsPerFace) * EngineSetting.HALF_DOUBLE);
        int v = (int) Math.round((globeFrameStruct.getFoldB() - 1.0 + cellsPerFace) * EngineSetting.HALF_DOUBLE);

        return (globeFrameStruct.getFace() * cellsPerFace + v) * cellsPerFace + u;
    }

    public static int toCellX(int cellCountX, int cellsPerFace, int index) {

        if (cellsPerFace == 0)
            return index % cellCountX;

        int perFace = cellsPerFace * cellsPerFace;

        return (int) GlobeUtility.faceOriginX(index / perFace, cellsPerFace) + index % perFace % cellsPerFace;
    }

    public static int toCellZ(int cellCountX, int cellsPerFace, int index) {

        if (cellsPerFace == 0)
            return index / cellCountX;

        return index % (cellsPerFace * cellsPerFace) / cellsPerFace;
    }

    public int toIndex(int cellX, int cellZ, GlobeFrameStruct globeFrameStruct) {
        return toIndex(cellCountX, cellCountZ, cellsPerFace, cellX, cellZ, globeFrameStruct);
    }

    public int getCellX(int index) {
        return toCellX(cellCountX, cellsPerFace, index);
    }

    public int getCellZ(int index) {
        return toCellZ(cellCountX, cellsPerFace, index);
    }

    public int toCellX(double worldX) {

        int cellX = (int) Math.floor(worldX / cellSizeBlocks);

        return cellsPerFace == 0 ? Math.floorMod(cellX, cellCountX) : cellX;
    }

    public int toCellZ(double worldZ) {

        int cellZ = (int) Math.floor(worldZ / cellSizeBlocks);

        return cellsPerFace == 0 ? Math.floorMod(cellZ, cellCountZ) : cellZ;
    }

    // Cells \\

    public int getDownstreamIndex(int index, GlobeFrameStruct globeFrameStruct) {

        int direction = downstream[index];

        if (direction == WorldSetting.RIVER_NETWORK_DIRECTION_NONE)
            return EngineSetting.INDEX_NOT_FOUND;

        return toIndex(getCellX(index) + WorldSetting.RIVER_NETWORK_DIRECTION_X[direction],
                getCellZ(index) + WorldSetting.RIVER_NETWORK_DIRECTION_Z[direction], globeFrameStruct);
    }

    public boolean isSink(int index) {
        return downstream[index] == WorldSetting.RIVER_NETWORK_DIRECTION_NONE;
    }

    public boolean isRiver(int index) {
        return strength[index] != 0 && downstream[index] != WorldSetting.RIVER_NETWORK_DIRECTION_NONE;
    }

    public int getStrength(int index) {
        return strength[index] & EngineSetting.UNSIGNED_BYTE_MASK;
    }

    public int getLevelBlocks(int index) {
        return levelBlocks[index];
    }

    public boolean isNear(int index) {

        long bit = 1L << (index & EngineSetting.BIT_SET_BIT_MASK);

        return (nearWords[index >>> EngineSetting.BIT_SET_WORD_SHIFT] & bit) != 0L;
    }

    public int findMainUpstream(int index, GlobeFrameStruct globeFrameStruct) {

        int cellX = getCellX(index);
        int cellZ = getCellZ(index);
        int best = EngineSetting.INDEX_NOT_FOUND;
        int bestStrength = 0;

        for (int direction = 0; direction < WorldSetting.RIVER_NETWORK_DIRECTION_X.length; direction++) {

            int neighbour = toIndex(cellX + WorldSetting.RIVER_NETWORK_DIRECTION_X[direction],
                    cellZ + WorldSetting.RIVER_NETWORK_DIRECTION_Z[direction], globeFrameStruct);

            if (!isRiver(neighbour) || getDownstreamIndex(neighbour, globeFrameStruct) != index)
                continue;

            int neighbourStrength = getStrength(neighbour);

            if (neighbourStrength > bestStrength) {
                best = neighbour;
                bestStrength = neighbourStrength;
            }
        }

        return best;
    }

    // Node — unwrapped blocks of the cell's own place on the grid \\

    public double getNodeX(int index) {
        return (getCellX(index) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE + resolveJitter(index, 0L)) * cellSizeBlocks;
    }

    public double getNodeZ(int index) {
        return (getCellZ(index) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE
                + resolveJitter(index, EngineSetting.HASH_FINALIZER_MULTIPLIER_1))
                * cellSizeBlocks;
    }

    private double resolveJitter(int index, long axisSalt) {

        if (isSink(index))
            return 0.0;

        long hash = BiomeFieldUtility.hashCell(seed ^ WorldSetting.RIVER_NODE_SALT ^ axisSalt,
                getCellX(index), getCellZ(index));

        return (BiomeFieldUtility.hash01(hash) * EngineSetting.HALVES_PER_WHOLE_DOUBLE - 1.0)
                * WorldSetting.RIVER_NODE_JITTER;
    }

    // Accessible \\

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public long getSeed() {
        return seed;
    }

    public int getBiomeRevision() {
        return biomeRevision;
    }

    public int getCellCountX() {
        return cellCountX;
    }

    public int getCellCountZ() {
        return cellCountZ;
    }

    public int getCellCount() {
        return cellCountX * cellCountZ;
    }

    public double getCellSizeBlocks() {
        return cellSizeBlocks;
    }
}

package application.bootstrap.geometrypipeline.dynamicgeometry;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class SubCellGridStruct extends StructPackage {

    /*
     * One subchunk and the one-cell shell around it, flattened for a geometry
     * build: per cell its block, the block's geometry, its sub-block mask and
     * its biome's color in struct-of-arrays order, Y-Z-X like the palettes,
     * from cell -1 to the chunk size on every axis. A cell in an unloaded
     * neighbor holds no block, no geometry, a whole mask and no biome; a cell
     * outside the world holds air, a whole mask and no biome. SubCellSampleBranch
     * fills it once per subchunk, so every sample a build takes is one array
     * read and never a walk through a handle. Beside them stands the height
     * from which every sub-block column of the shell lies open to the sky,
     * counted from the shell's floor and found when the build first asks for
     * it, so snow is laid only on faces open to the sky.
     */

    // Layout
    private final int strideZ;
    private final int strideY;
    private final int origin;
    private final int skySide;

    // Cells
    private final BlockHandle[] cellBlockHandles;
    private final DynamicGeometryType[] cellGeometries;
    private final int[] cellMasks;

    // Biome Colors
    private final boolean[] cellHasBiome;
    private final float[] cellBiomeRed;
    private final float[] cellBiomeGreen;
    private final float[] cellBiomeBlue;

    // Sky
    private final int[] skyFloors;
    private ChunkInstance chunkInstance;
    private int baseY;

    // Constructor \\

    public SubCellGridStruct(int chunkSize) {

        int side = chunkSize + GeometrySetting.SUB_CELL_GRID_BORDER_CELLS;
        int cellCount = side * side * side;

        // Layout
        this.strideZ = side;
        this.strideY = side * side;
        this.origin = strideY + strideZ + 1;
        this.skySide = side * EngineSetting.SUB_BLOCK_DIVISIONS;

        // Cells
        this.cellBlockHandles = new BlockHandle[cellCount];
        this.cellGeometries = new DynamicGeometryType[cellCount];
        this.cellMasks = new int[cellCount];

        // Biome Colors
        this.cellHasBiome = new boolean[cellCount];
        this.cellBiomeRed = new float[cellCount];
        this.cellBiomeGreen = new float[cellCount];
        this.cellBiomeBlue = new float[cellCount];

        // Sky
        this.skyFloors = new int[skySide * skySide];
    }

    // Management \\

    public void beginSky(ChunkInstance chunkInstance, int baseY) {

        this.chunkInstance = chunkInstance;
        this.baseY = baseY;
        Arrays.fill(skyFloors, EngineSetting.INDEX_NOT_FOUND);
    }

    public void setSkyFloor(int skyIndex, int skyFloor) {
        skyFloors[skyIndex] = skyFloor;
    }

    public void setCell(int index, BlockHandle blockHandle, int mask) {

        cellBlockHandles[index] = blockHandle;
        cellGeometries[index] = blockHandle != null ? blockHandle.getGeometry() : null;
        cellMasks[index] = mask;
    }

    public void setBiomeColor(int index, Color biomeColor) {

        cellHasBiome[index] = true;
        cellBiomeRed[index] = biomeColor.r;
        cellBiomeGreen[index] = biomeColor.g;
        cellBiomeBlue[index] = biomeColor.b;
    }

    public void clearBiomeColor(int index) {
        cellHasBiome[index] = false;
    }

    // Accessible \\

    public ChunkInstance getChunkInstance() {
        return chunkInstance;
    }

    public int getBaseY() {
        return baseY;
    }

    public int toSkyIndex(int subX, int subZ) {
        return (subZ + EngineSetting.SUB_BLOCK_DIVISIONS) * skySide + subX + EngineSetting.SUB_BLOCK_DIVISIONS;
    }

    public int getSkyFloor(int skyIndex) {
        return skyFloors[skyIndex];
    }

    public int toIndex(int cellX, int cellY, int cellZ) {
        return origin + cellY * strideY + cellZ * strideZ + cellX;
    }

    public int toOffset(int stepX, int stepY, int stepZ) {
        return stepY * strideY + stepZ * strideZ + stepX;
    }

    public BlockHandle getBlockHandle(int index) {
        return cellBlockHandles[index];
    }

    public DynamicGeometryType getGeometry(int index) {
        return cellGeometries[index];
    }

    public int getMask(int index) {
        return cellMasks[index];
    }

    public boolean hasBiome(int index) {
        return cellHasBiome[index];
    }

    public float getBiomeRed(int index) {
        return cellBiomeRed[index];
    }

    public float getBiomeGreen(int index) {
        return cellBiomeGreen[index];
    }

    public float getBiomeBlue(int index) {
        return cellBiomeBlue[index];
    }
}

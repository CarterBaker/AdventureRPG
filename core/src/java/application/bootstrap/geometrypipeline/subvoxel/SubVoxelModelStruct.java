package application.bootstrap.geometrypipeline.subvoxel;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SubVoxelModelStruct extends StructPackage {

    /*
     * A model of tiny cubes and flat walls on the SUB_VOXEL_RESOLUTION grid,
     * one block by default and up to SUB_VOXEL_MAX_MODEL_BLOCKS on each axis,
     * so furniture keeps its real size. Each cell stores its one-based part
     * index or SUB_VOXEL_EMPTY_CELL. A wall is one double-sided sub-voxel
     * square lying on a grid plane: it is addressed by the axis it faces along
     * and a position whose coordinate on that axis is the plane, from 0 to the
     * model's size, and whose other two are the cell it covers. Every
     * generated vertex lands exactly on a sub-voxel boundary.
     */

    // Size
    private final int blocksX;
    private final int blocksY;
    private final int blocksZ;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;

    // Parts
    private final ObjectArrayList<SubVoxelPartStruct> parts;

    // Cells
    private final byte[] cells;

    // Walls
    private final byte[] walls;
    private final int[] wallBases;
    private final int[] wallStrides;
    private final int[] wallLimits;

    // Constructor \\

    public SubVoxelModelStruct() {
        this(1, 1, 1);
    }

    public SubVoxelModelStruct(int blocksX, int blocksY, int blocksZ) {

        int maxBlocks = GeometrySetting.SUB_VOXEL_MAX_MODEL_BLOCKS;

        if (blocksX < 1 || blocksY < 1 || blocksZ < 1
                || blocksX > maxBlocks || blocksY > maxBlocks || blocksZ > maxBlocks)
            throwException("Sub-voxel model of " + blocksX + " x " + blocksY + " x " + blocksZ
                    + " blocks is outside 1 to " + maxBlocks + " blocks on an axis.");

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        // Size
        this.blocksX = blocksX;
        this.blocksY = blocksY;
        this.blocksZ = blocksZ;
        this.sizeX = blocksX * resolution;
        this.sizeY = blocksY * resolution;
        this.sizeZ = blocksZ * resolution;

        // Parts
        this.parts = new ObjectArrayList<>();

        // Cells
        this.cells = new byte[sizeX * sizeY * sizeZ];

        // Walls
        this.walls = new byte[(sizeX + 1) * sizeY * sizeZ + sizeX * (sizeY + 1) * sizeZ
                + sizeX * sizeY * (sizeZ + 1)];
        this.wallBases = new int[GeometrySetting.SUB_VOXEL_AXIS_COUNT];
        this.wallStrides = new int[GeometrySetting.SUB_VOXEL_AXIS_COUNT * GeometrySetting.SUB_VOXEL_AXIS_COUNT];
        this.wallLimits = new int[GeometrySetting.SUB_VOXEL_AXIS_COUNT * GeometrySetting.SUB_VOXEL_AXIS_COUNT];
        layoutWalls();
    }

    public SubVoxelModelStruct(SubVoxelModelStruct sourceSubVoxelModelStruct) {

        // Size
        this.blocksX = sourceSubVoxelModelStruct.blocksX;
        this.blocksY = sourceSubVoxelModelStruct.blocksY;
        this.blocksZ = sourceSubVoxelModelStruct.blocksZ;
        this.sizeX = sourceSubVoxelModelStruct.sizeX;
        this.sizeY = sourceSubVoxelModelStruct.sizeY;
        this.sizeZ = sourceSubVoxelModelStruct.sizeZ;

        // Parts
        this.parts = new ObjectArrayList<>(sourceSubVoxelModelStruct.parts.size());

        for (int i = 0; i < sourceSubVoxelModelStruct.parts.size(); i++) {
            SubVoxelPartStruct subVoxelPartStruct = sourceSubVoxelModelStruct.parts.get(i);

            this.parts.add(new SubVoxelPartStruct(subVoxelPartStruct.getPartName(),
                    subVoxelPartStruct.getTextureName()));
        }

        // Cells
        this.cells = sourceSubVoxelModelStruct.cells.clone();

        // Walls
        this.walls = sourceSubVoxelModelStruct.walls.clone();
        this.wallBases = sourceSubVoxelModelStruct.wallBases;
        this.wallStrides = sourceSubVoxelModelStruct.wallStrides;
        this.wallLimits = sourceSubVoxelModelStruct.wallLimits;
    }

    // Parts \\

    public int addPart(SubVoxelPartStruct subVoxelPartStruct) {

        if (parts.size() >= GeometrySetting.SUB_VOXEL_MAX_PARTS)
            throwException("Sub-voxel model cannot hold more than " + GeometrySetting.SUB_VOXEL_MAX_PARTS + " parts.");

        parts.add(subVoxelPartStruct);

        return parts.size() - 1;
    }

    public void removePart(int partIndex) {

        verifyPartIndex(partIndex);

        removePartEntries(cells, partIndex + 1);
        removePartEntries(walls, partIndex + 1);

        parts.remove(partIndex);
    }

    private void removePartEntries(byte[] entries, int removedEntry) {
        for (int i = 0; i < entries.length; i++) {

            int entry = entries[i] & EngineSetting.UNSIGNED_BYTE_MASK;

            if (entry == removedEntry)
                entries[i] = (byte) GeometrySetting.SUB_VOXEL_EMPTY_CELL;
            else if (entry > removedEntry)
                entries[i] = (byte) (entry - 1);
        }
    }

    public SubVoxelPartStruct getPart(int partIndex) {

        verifyPartIndex(partIndex);

        return parts.get(partIndex);
    }

    public int getPartCount() {
        return parts.size();
    }

    public boolean hasPart(int partIndex) {
        return partIndex >= 0 && partIndex < parts.size();
    }

    // Cells \\

    public boolean isInside(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < sizeX && y < sizeY && z < sizeZ;
    }

    public boolean isFilled(int x, int y, int z) {
        return isInside(x, y, z) && cells[toCellIndex(x, y, z)] != GeometrySetting.SUB_VOXEL_EMPTY_CELL;
    }

    public int getCellPart(int x, int y, int z) {

        if (!isFilled(x, y, z))
            return EngineSetting.INDEX_NOT_FOUND;

        return (cells[toCellIndex(x, y, z)] & EngineSetting.UNSIGNED_BYTE_MASK) - 1;
    }

    public void setCell(int x, int y, int z, int partIndex) {

        verifyCell(x, y, z);
        verifyPartIndex(partIndex);

        cells[toCellIndex(x, y, z)] = (byte) (partIndex + 1);
    }

    public int getCellPartAt(int cellIndex) {
        return (cells[cellIndex] & EngineSetting.UNSIGNED_BYTE_MASK) - 1;
    }

    public void setCellPartAt(int cellIndex, int partIndex) {

        if (partIndex != EngineSetting.INDEX_NOT_FOUND)
            verifyPartIndex(partIndex);

        cells[cellIndex] = (byte) (partIndex + 1);
    }

    public void clear() {

        Arrays.fill(cells, (byte) GeometrySetting.SUB_VOXEL_EMPTY_CELL);
        Arrays.fill(walls, (byte) GeometrySetting.SUB_VOXEL_EMPTY_CELL);
    }

    public int getFilledCellCount() {
        return countEntries(cells);
    }

    // Walls \\

    public boolean isWallInside(int axis, int x, int y, int z) {

        if (axis < 0 || axis >= GeometrySetting.SUB_VOXEL_AXIS_COUNT)
            return false;

        int offset = axis * GeometrySetting.SUB_VOXEL_AXIS_COUNT;

        return x >= 0 && y >= 0 && z >= 0
                && x <= wallLimits[offset + EngineSetting.AXIS_X]
                && y <= wallLimits[offset + EngineSetting.AXIS_Y]
                && z <= wallLimits[offset + EngineSetting.AXIS_Z];
    }

    public boolean hasWall(int axis, int x, int y, int z) {
        return isWallInside(axis, x, y, z)
                && walls[toWallIndex(axis, x, y, z)] != GeometrySetting.SUB_VOXEL_EMPTY_CELL;
    }

    public int getWallPart(int axis, int x, int y, int z) {

        if (!hasWall(axis, x, y, z))
            return EngineSetting.INDEX_NOT_FOUND;

        return (walls[toWallIndex(axis, x, y, z)] & EngineSetting.UNSIGNED_BYTE_MASK) - 1;
    }

    public void setWall(int axis, int x, int y, int z, int partIndex) {

        verifyWall(axis, x, y, z);
        verifyPartIndex(partIndex);

        walls[toWallIndex(axis, x, y, z)] = (byte) (partIndex + 1);
    }

    public void clearWall(int axis, int x, int y, int z) {

        verifyWall(axis, x, y, z);
        walls[toWallIndex(axis, x, y, z)] = (byte) GeometrySetting.SUB_VOXEL_EMPTY_CELL;
    }

    public int getWallCount() {
        return countEntries(walls);
    }

    // Contents \\

    public boolean isEmpty() {
        return getFilledCellCount() == 0 && getWallCount() == 0;
    }

    private int countEntries(byte[] entries) {

        int count = 0;

        for (int i = 0; i < entries.length; i++)
            if (entries[i] != GeometrySetting.SUB_VOXEL_EMPTY_CELL)
                count++;

        return count;
    }

    // Utility \\

    private void layoutWalls() {

        int base = 0;

        for (int axis = 0; axis < GeometrySetting.SUB_VOXEL_AXIS_COUNT; axis++) {

            int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % GeometrySetting.SUB_VOXEL_AXIS_COUNT;
            int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % GeometrySetting.SUB_VOXEL_AXIS_COUNT;
            int offset = axis * GeometrySetting.SUB_VOXEL_AXIS_COUNT;

            wallBases[axis] = base;
            wallStrides[offset + axis] = 1;
            wallStrides[offset + uAxis] = getSize(axis) + 1;
            wallStrides[offset + vAxis] = (getSize(axis) + 1) * getSize(uAxis);
            wallLimits[offset + axis] = getSize(axis);
            wallLimits[offset + uAxis] = getSize(uAxis) - 1;
            wallLimits[offset + vAxis] = getSize(vAxis) - 1;
            base += countWalls(axis);
        }
    }

    public int toCellIndex(int x, int y, int z) {
        return x + sizeX * (y + sizeY * z);
    }

    private int toWallIndex(int axis, int x, int y, int z) {

        int offset = axis * GeometrySetting.SUB_VOXEL_AXIS_COUNT;

        return wallBases[axis]
                + x * wallStrides[offset + EngineSetting.AXIS_X]
                + y * wallStrides[offset + EngineSetting.AXIS_Y]
                + z * wallStrides[offset + EngineSetting.AXIS_Z];
    }

    private int countWalls(int axis) {
        return (getSize(axis) + 1)
                * getSize((axis + EngineSetting.AXIS_U_OFFSET) % GeometrySetting.SUB_VOXEL_AXIS_COUNT)
                * getSize((axis + EngineSetting.AXIS_V_OFFSET) % GeometrySetting.SUB_VOXEL_AXIS_COUNT);
    }

    private void verifyCell(int x, int y, int z) {
        if (!isInside(x, y, z))
            throwException("Sub-voxel cell (" + x + ", " + y + ", " + z + ") lies outside the model grid.");
    }

    private void verifyWall(int axis, int x, int y, int z) {
        if (!isWallInside(axis, x, y, z))
            throwException("Sub-voxel wall (" + x + ", " + y + ", " + z + ") on axis " + axis
                    + " lies outside the model grid.");
    }

    private void verifyPartIndex(int partIndex) {
        if (!hasPart(partIndex))
            throwException("Sub-voxel part index " + partIndex + " does not exist — model has "
                    + parts.size() + " parts.");
    }

    // Accessible \\

    public int getBlocksX() {
        return blocksX;
    }

    public int getBlocksY() {
        return blocksY;
    }

    public int getBlocksZ() {
        return blocksZ;
    }

    public int getBlocks(int axis) {
        return axis == EngineSetting.AXIS_X ? blocksX : axis == EngineSetting.AXIS_Y ? blocksY : blocksZ;
    }

    public int getSizeX() {
        return sizeX;
    }

    public int getSizeY() {
        return sizeY;
    }

    public int getSizeZ() {
        return sizeZ;
    }

    public int getSize(int axis) {
        return axis == EngineSetting.AXIS_X ? sizeX : axis == EngineSetting.AXIS_Y ? sizeY : sizeZ;
    }

    public boolean isSingleBlock() {
        return blocksX == 1 && blocksY == 1 && blocksZ == 1;
    }
}

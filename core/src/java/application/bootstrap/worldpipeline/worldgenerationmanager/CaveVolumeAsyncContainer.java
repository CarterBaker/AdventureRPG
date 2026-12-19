package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import engine.root.AsyncContainerPackage;
import engine.root.EngineSetting;

public class CaveVolumeAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch holding one subchunk's caves, resolved a margin
     * above and below it so stalactites and stalagmites can find the rock
     * they hang from: every cell's state, the octants still solid in a cell
     * the cave cuts through, and its density, how far it lies inside the
     * hollow or the rock, with the cells beside a wall waiting to be cut at
     * octant precision while they are resolved. The chunk frame reads cave density over the
     * subchunk; the column frame reads it down one column at a time, for the
     * giant formations standing in the tall chambers it finds, which are
     * kept here too.
     */

    // Volume
    int originY;
    byte[] states;
    byte[] solidMasks;
    float[] densities;
    int[] cutCells;

    // Frames
    CaveFrameStruct chunkCaveFrameStruct;
    CaveFrameStruct columnCaveFrameStruct;
    float[] columnLattice;
    boolean[] scanHollow;

    // Formations
    CaveFormationStruct[] formations;
    int formationCount;

    // Result
    short speleothemBlockID;

    // Result
    short cellCoverage;

    // Result
    TerrainCaveProfileStruct cellTerrainCaveProfileStruct;

    @Override
    protected void create() {

        this.states = new byte[WorldSetting.CAVE_VOLUME_CELL_COUNT];
        this.solidMasks = new byte[WorldSetting.CAVE_VOLUME_CELL_COUNT];
        this.densities = new float[WorldSetting.CAVE_VOLUME_CELL_COUNT];
        this.cutCells = new int[WorldSetting.CAVE_VOLUME_CELL_COUNT];

        this.chunkCaveFrameStruct = new CaveFrameStruct();
        this.columnCaveFrameStruct = new CaveFrameStruct();
        this.columnLattice = new float[WorldSetting.CAVE_COLUMN_LATTICE_SIDE
                * WorldSetting.CAVE_COLUMN_LATTICE_SIDE * WorldSetting.CAVE_VOLUME_SCAN_LATTICE_ROWS
                * WorldSetting.CAVE_CHANNELS];
        this.scanHollow = new boolean[WorldSetting.CAVE_VOLUME_SCAN_HEIGHT];

        this.formations = new CaveFormationStruct[WorldSetting.CAVE_VOLUME_FORMATION_MAX];

        for (int i = 0; i < WorldSetting.CAVE_VOLUME_FORMATION_MAX; i++)
            this.formations[i] = new CaveFormationStruct();
    }

    // Cells \\

    int index(int localX, int worldY, int localZ) {
        return ((worldY - originY) * EngineSetting.CHUNK_SIZE + localZ) * EngineSetting.CHUNK_SIZE + localX;
    }

    int toColumnIndex(int cell) {
        return cell % (EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE);
    }

    int toWorldY(int cell) {
        return cell / (EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE) + originY;
    }

    boolean contains(int worldY) {
        return worldY >= originY && worldY < originY + WorldSetting.CAVE_VOLUME_HEIGHT;
    }

    byte getState(int localX, int worldY, int localZ) {
        return states[index(localX, worldY, localZ)];
    }

    // The octants a cell keeps solid
    int getSolidMask(int localX, int worldY, int localZ) {

        int cell = index(localX, worldY, localZ);

        return switch (states[cell]) {
            case WorldSetting.CAVE_VOLUME_STATE_SOLID -> GeometrySetting.SUB_BLOCK_MASK_FULL;
            case WorldSetting.CAVE_VOLUME_STATE_PARTIAL -> solidMasks[cell] & GeometrySetting.SUB_BLOCK_MASK_FULL;
            default -> GeometrySetting.SUB_BLOCK_MASK_EMPTY;
        };
    }

    float getDensity(int localX, int worldY, int localZ) {
        return densities[index(localX, worldY, localZ)];
    }

    boolean isHollow(int localX, int worldY, int localZ) {
        return contains(worldY) && getState(localX, worldY, localZ) == WorldSetting.CAVE_VOLUME_STATE_HOLLOW;
    }

    boolean isCavity(int localX, int worldY, int localZ) {

        if (!contains(worldY))
            return false;

        byte state = getState(localX, worldY, localZ);

        return state == WorldSetting.CAVE_VOLUME_STATE_HOLLOW || state == WorldSetting.CAVE_VOLUME_STATE_LAKE
                || state == WorldSetting.CAVE_VOLUME_STATE_SEA;
    }

    boolean isSolid(int localX, int worldY, int localZ) {
        return contains(worldY) && getState(localX, worldY, localZ) == WorldSetting.CAVE_VOLUME_STATE_SOLID;
    }

    // Formations \\

    CaveFormationStruct addFormation() {

        if (formationCount >= formations.length)
            return null;

        return formations[formationCount++];
    }
}

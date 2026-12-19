package application.bootstrap.worldpipeline.worldgenerationmanager;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.TerrainCarveUtility;
import application.kernel.kernelpipeline.kernel.KernelArgumentInstance;
import engine.root.AsyncContainerPackage;
import engine.root.EngineSetting;
import engine.util.memory.BufferUtility;

class CaveDensityAsyncContainer extends AsyncContainerPackage {

    /*
     * Per-thread memory of one cave density field, the only memory the
     * CaveDensity kernel reads and writes. bind() copies a frame's lattice and
     * lakes and a chunk's column fields in and empties the field; addPoint()
     * queues a point with a tag of the caller's own, and once
     * CaveCarveBranch.computeField() has run, every queued point holds its
     * density and whether it lies in lake water. Every buffer is sized once to
     * the largest frame, lake count and point count any caller can bind, so a
     * field allocates nothing.
     */

    // Capacity

    // Frame
    FloatBuffer lattice;
    int latticeSide;
    int latticeRows;
    int latticeOriginY;
    float latticeOffsetX;
    float latticeOffsetZ;
    FloatBuffer lakes;
    int lakeCount;

    // Columns
    IntBuffer columnFloorY;
    IntBuffer columnCeilingY;
    IntBuffer columnGroundY;
    FloatBuffer columnTunnels;
    FloatBuffer columnNoodles;
    FloatBuffer columnCaverns;
    FloatBuffer columnBarrier;

    // Points
    FloatBuffer pointX;
    FloatBuffer pointY;
    FloatBuffer pointZ;
    IntBuffer pointColumn;
    int[] pointTags;
    int pointCount;

    // Results
    FloatBuffer densities;
    ByteBuffer lakeWater;

    // Scratch
    FloatBuffer radiusScratch;
    FloatBuffer lakeScratch;

    // Kernel
    KernelArgumentInstance kernelArgumentInstance;

    @Override
    protected void create() {

        // Frame
        this.lattice = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_LATTICE_CAPACITY);
        this.lakes = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_LAKE_CAPACITY);

        // Columns
        this.columnFloorY = BufferUtility.newIntBuffer(WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        this.columnCeilingY = BufferUtility.newIntBuffer(WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        this.columnGroundY = BufferUtility.newIntBuffer(WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        this.columnTunnels = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        this.columnNoodles = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        this.columnCaverns = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        this.columnBarrier = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_COLUMN_COUNT);

        // Points
        this.pointX = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_POINT_CAPACITY);
        this.pointY = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_POINT_CAPACITY);
        this.pointZ = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_POINT_CAPACITY);
        this.pointColumn = BufferUtility.newIntBuffer(WorldSetting.CAVE_DENSITY_POINT_CAPACITY);
        this.pointTags = new int[WorldSetting.CAVE_DENSITY_POINT_CAPACITY];

        // Results
        this.densities = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_POINT_CAPACITY);
        this.lakeWater = BufferUtility.newByteBuffer(WorldSetting.CAVE_DENSITY_POINT_CAPACITY);

        // Scratch
        this.radiusScratch = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_POINT_CAPACITY);
        this.lakeScratch = BufferUtility.newFloatBuffer(WorldSetting.CAVE_DENSITY_POINT_CAPACITY);

        // Kernel
        this.kernelArgumentInstance = create(KernelArgumentInstance.class);
    }

    // Bind \\

    void bind(CaveFrameStruct caveFrameStruct, TerrainColumnAsyncContainer terrainColumnAsyncContainer) {

        int latticeFloats = caveFrameStruct.side * caveFrameStruct.side * caveFrameStruct.rows
                * WorldSetting.CAVE_CHANNELS;

        if (latticeFloats > WorldSetting.CAVE_DENSITY_LATTICE_CAPACITY)
            throwException("A cave frame of " + latticeFloats + " lattice values exceeds the density field's "
                    + WorldSetting.CAVE_DENSITY_LATTICE_CAPACITY);

        lattice.clear();
        lattice.put(caveFrameStruct.lattice, 0, latticeFloats);
        this.latticeSide = caveFrameStruct.side;
        this.latticeRows = caveFrameStruct.rows;
        this.latticeOriginY = caveFrameStruct.originY;
        this.latticeOffsetX = caveFrameStruct.latticeOffsetX;
        this.latticeOffsetZ = caveFrameStruct.latticeOffsetZ;

        bindLakes(caveFrameStruct);
        bindColumns(terrainColumnAsyncContainer);
        clearPoints();
    }

    private void bindLakes(CaveFrameStruct caveFrameStruct) {

        lakes.clear();

        for (int i = 0; i < caveFrameStruct.lakeSiteCount; i++) {

            CaveLakeSiteStruct caveLakeSiteStruct = caveFrameStruct.lakeSites[i];

            lakes.put(caveLakeSiteStruct.centerX);
            lakes.put(caveLakeSiteStruct.centerZ);
            lakes.put(caveLakeSiteStruct.waterY);
            lakes.put(caveLakeSiteStruct.radiusX);
            lakes.put(caveLakeSiteStruct.radiusZ);
            lakes.put(caveLakeSiteStruct.depth);
            lakes.put(caveLakeSiteStruct.headroom);
        }

        this.lakeCount = caveFrameStruct.lakeSiteCount;
    }

    private void bindColumns(TerrainColumnAsyncContainer terrainColumnAsyncContainer) {

        columnFloorY.clear();
        columnFloorY.put(terrainColumnAsyncContainer.columnCaveFloorY, 0, WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        columnCeilingY.clear();
        columnCeilingY.put(terrainColumnAsyncContainer.columnCaveCeilingY, 0, WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        columnGroundY.clear();
        columnGroundY.put(terrainColumnAsyncContainer.groundHeightBlocks, 0, WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        columnTunnels.clear();
        columnTunnels.put(terrainColumnAsyncContainer.columnCaveTunnels, 0, WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        columnNoodles.clear();
        columnNoodles.put(terrainColumnAsyncContainer.columnCaveNoodles, 0, WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        columnCaverns.clear();
        columnCaverns.put(terrainColumnAsyncContainer.columnCaveCaverns, 0, WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
        columnBarrier.clear();
        columnBarrier.put(terrainColumnAsyncContainer.columnCaveBarrier, 0, WorldSetting.CAVE_DENSITY_COLUMN_COUNT);
    }

    // Points \\

    void clearPoints() {
        pointCount = 0;
    }

    boolean hasRoom(int points) {
        return pointCount + points <= WorldSetting.CAVE_DENSITY_POINT_CAPACITY;
    }

    void addPoint(float frameX, float frameY, float frameZ, int columnIndex, int tag) {

        if (pointCount >= WorldSetting.CAVE_DENSITY_POINT_CAPACITY)
            throwException("A cave density field holds at most " + WorldSetting.CAVE_DENSITY_POINT_CAPACITY
                    + " points");

        pointX.put(pointCount, frameX);
        pointY.put(pointCount, frameY);
        pointZ.put(pointCount, frameZ);
        pointColumn.put(pointCount, columnIndex);
        pointTags[pointCount] = tag;
        pointCount++;
    }

    // Results \\

    float getDensity(int point) {
        return densities.get(point);
    }

    boolean isLakeWater(int point) {
        return lakeWater.get(point) != 0;
    }

    int getTag(int point) {
        return pointTags[point];
    }

    int getPointCount() {
        return pointCount;
    }
}

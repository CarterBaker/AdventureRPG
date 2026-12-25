package application.bootstrap.mappipeline.mapmanager;

import java.nio.ByteBuffer;

import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.mappipeline.map.MapTileInstance;
import application.bootstrap.mappipeline.util.MapShadeUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.LiquidColumnUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MapChunkBranch extends BranchPackage {

    /*
     * Main thread — draws the real world over the finest map tiles: for every
     * chunk a streaming grid holds under a finest tile some view shows, the
     * top block of each column, seen from straight above, overwrites the
     * generated terrain in that tile's texture. Water shows its depth over the
     * block it lies on, and land is lit by the same relief rule as the
     * generated tiles, from the same side of true north, so built, dug and grown blocks read in the same style.
     * A chunk is redrawn whenever its merge version moves, so edits appear as
     * soon as the chunk rebuilds. Blocks are read on the main thread, like
     * every other gameplay query, under the budget MapManager hands in. On a
     * globe a finest tile is a square of a block face: each of its chunks is
     * the one a streaming grid's chart lays on that face cell, read in the
     * chart's axes and turned into the face's as it is drawn.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private TextureManager textureManager;

    // Blocks
    private short airBlockID;

    // Settings
    private int chunkSize;
    private int chunksPerTile;

    // Globe
    private SurfacePointStruct chartHomeSurfacePointStruct;
    private GlobeFrameStruct globeFrameStruct;
    private Vector3Double directionScratch;

    // Scratch
    private int[] columnHeights;
    private int[] columnTopColors;
    private int[] columnSideColors;
    private float[] columnWaterDepths;
    private byte[] chunkPixels;
    private ByteBuffer chunkBuffer;
    private float lightX;
    private float lightZ;

    // Internal \\

    @Override
    protected void create() {

        // Globe
        this.chartHomeSurfacePointStruct = new SurfacePointStruct();
        this.globeFrameStruct = new GlobeFrameStruct();
        this.directionScratch = new Vector3Double();

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.chunksPerTile = WorldSetting.MACRO_TILE_SIZE_BLOCKS / chunkSize;

        // Scratch
        int columnCount = chunkSize * chunkSize;

        this.columnHeights = new int[columnCount];
        this.columnTopColors = new int[columnCount];
        this.columnSideColors = new int[columnCount];
        this.columnWaterDepths = new float[columnCount];
        this.chunkPixels = new byte[columnCount * EngineSetting.COLOR_CHANNEL_COUNT];
        this.chunkBuffer = BufferUtility.newByteBuffer(chunkPixels.length);
    }

    @Override
    protected void get() {

        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void awake() {
        this.airBlockID = (short) blockManager.getBlockIDFromBlockName(WorldSetting.AIR_BLOCK_NAME);
    }

    // Tile \\

    int refreshTile(MapTileInstance mapTileInstance, WorldHandle worldHandle, int budget) {

        int originChunkX = (int) (mapTileInstance.getMinBlockX() / chunkSize);
        int originChunkZ = (int) (mapTileInstance.getMinBlockZ() / chunkSize);
        GridInstance gridInstance = worldHandle.isGlobe() ? findGrid(worldHandle) : null;

        if (worldHandle.isGlobe() && gridInstance == null)
            return budget;

        if (gridInstance != null)
            homeOnGrid(worldHandle, gridInstance);

        for (int z = 0; z < chunksPerTile && budget > 0; z++) {
            for (int x = 0; x < chunksPerTile && budget > 0; x++) {

                int chunkIndex = z * chunksPerTile + x;
                long coordinate = Coordinate2Long.pack(originChunkX + x, originChunkZ + z);
                ChunkInstance chunkInstance = gridInstance != null
                        ? findChartChunk(gridInstance, coordinate)
                        : worldStreamManager.getChunkInstance(coordinate);

                if (chunkInstance == null
                        || !chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA))
                    continue;

                long version = chunkInstance.getMergeVersion();

                if (mapTileInstance.getChunkVersion(chunkIndex) == version)
                    continue;

                drawChunk(mapTileInstance, worldHandle, chunkInstance, coordinate, x, z);
                mapTileInstance.setChunkVersion(chunkIndex, version);
                budget--;
            }
        }

        return budget;
    }

    // Globe \\

    private GridInstance findGrid(WorldHandle worldHandle) {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        for (int i = 0; i < grids.size(); i++)
            if (grids.get(i).getWorldHandle() == worldHandle)
                return grids.get(i);

        return null;
    }

    private void homeOnGrid(WorldHandle worldHandle, GridInstance gridInstance) {

        long activeChunk = gridInstance.getActiveChunkCoordinate();

        gridInstance.resolveFrame(activeChunk, globeFrameStruct);
        chartHomeSurfacePointStruct.setHome(worldHandle, activeChunk, globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns());
    }

    private ChunkInstance findChartChunk(GridInstance gridInstance, long canonicalChunk) {

        long middleX = (long) Coordinate2Long.unpackX(canonicalChunk) * chunkSize
                + chunkSize / EngineSetting.HALVES_PER_WHOLE;
        long middleZ = (long) Coordinate2Long.unpackY(canonicalChunk) * chunkSize
                + chunkSize / EngineSetting.HALVES_PER_WHOLE;
        ChunkInstance chunkInstance = gridInstance.getActiveChunks().get(Coordinate2Long.pack(
                (int) Math.floorDiv(chartHomeSurfacePointStruct.toChartBlockX(middleX, middleZ), chunkSize),
                (int) Math.floorDiv(chartHomeSurfacePointStruct.toChartBlockZ(middleX, middleZ), chunkSize)));

        return chunkInstance != null && chunkInstance.getCanonicalCoordinate() == canonicalChunk ? chunkInstance : null;
    }

    // Chunk \\

    private void drawChunk(
            MapTileInstance mapTileInstance,
            WorldHandle worldHandle,
            ChunkInstance chunkInstance,
            long faceChunk,
            int chunkX,
            int chunkZ) {

        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();
        int topY = findHighestOccupiedY(subChunks);
        int turns = chunkInstance.getFrameTurns();
        double northHeading = WorldWrapUtility.wrappedNorthHeading(worldHandle, faceChunk, directionScratch);

        this.lightX = MapShadeUtility.resolveLightX(northHeading);
        this.lightZ = MapShadeUtility.resolveLightZ(northHeading);

        for (int z = 0; z < chunkSize; z++)
            for (int x = 0; x < chunkSize; x++)
                resolveColumn(subChunks, topY, x, z, toFaceColumn(x, z, turns));

        for (int z = 0; z < chunkSize; z++)
            for (int x = 0; x < chunkSize; x++)
                shadeColumn(x, z);

        chunkBuffer.clear();
        chunkBuffer.put(chunkPixels);
        textureManager.updateTexture2D(
                mapTileInstance.getTexture(), chunkX * chunkSize, chunkZ
                * chunkSize, chunkSize, chunkSize, chunkBuffer);
    }

    private int findHighestOccupiedY(SubChunkInstance[] subChunks) {

        for (int i = subChunks.length - 1; i >= 0; i--) {

            SubChunkInstance subChunkInstance = subChunks[i];

            if (subChunkInstance.isKnownEmpty())
                continue;

            if (!subChunkInstance.isPopulated()
                    && (!subChunkInstance.isUniformFill() || subChunkInstance.getUniformBlockID() == airBlockID))
                continue;

            return i * chunkSize + chunkSize - 1;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int toFaceColumn(int x, int z, int turns) {

        int doubledX = EngineSetting.HALVES_PER_WHOLE * x + 1 - chunkSize;
        int doubledZ = EngineSetting.HALVES_PER_WHOLE * z + 1 - chunkSize;
        int faceX = (GlobeUtility.turnX(doubledX, doubledZ, turns) + chunkSize - 1) / EngineSetting.HALVES_PER_WHOLE;
        int faceZ = (GlobeUtility.turnZ(doubledX, doubledZ, turns) + chunkSize - 1) / EngineSetting.HALVES_PER_WHOLE;

        return faceZ * chunkSize + faceX;
    }

    private void resolveColumn(SubChunkInstance[] subChunks, int topY, int x, int z, int column) {

        int y = findBlockBelow(subChunks, topY, x, z);

        columnWaterDepths[column] = 0f;

        if (y == EngineSetting.INDEX_NOT_FOUND) {
            columnHeights[column] = 0;
            columnTopColors[column] = MapSetting.MAP_COLOR_UNKNOWN;
            columnSideColors[column] = MapSetting.MAP_COLOR_UNKNOWN;
            return;
        }

        BlockHandle blockHandle = getBlock(subChunks, x, y, z);
        int surfaceY = y;

        if (LiquidColumnUtility.isLiquid(blockHandle)) {

            int floorY = y;

            while (floorY >= 0 && LiquidColumnUtility.isLiquid(blockHandle)) {
                floorY = findBlockBelow(subChunks, floorY - 1, x, z);
                blockHandle = floorY == EngineSetting.INDEX_NOT_FOUND ? null : getBlock(subChunks, x, floorY, z);
            }

            columnWaterDepths[column] = surfaceY - floorY;
        }

        columnHeights[column] = surfaceY;
        columnTopColors[column] = resolveFaceColor(blockHandle, Direction3Vector.UP);
        columnSideColors[column] = resolveFaceColor(blockHandle, Direction3Vector.NORTH);
    }

    private int findBlockBelow(SubChunkInstance[] subChunks, int fromY, int x, int z) {

        for (int y = fromY; y >= 0; y--)
            if (subChunks[y / chunkSize].getBlock(x, y % chunkSize, z) != airBlockID)
                return y;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private BlockHandle getBlock(SubChunkInstance[] subChunks, int x, int y, int z) {
        return blockManager.getBlockHandleFromBlockID(subChunks[y / chunkSize].getBlock(x, y % chunkSize, z));
    }

    private int resolveFaceColor(BlockHandle blockHandle, Direction3Vector face) {
        return blockHandle != null && blockHandle.hasMapColor()
                ? blockHandle.getMapColorForFace(face)
                : MapSetting.MAP_COLOR_UNKNOWN;
    }

    private void shadeColumn(int x, int z) {

        int column = z * chunkSize + x;
        int color;

        if (columnWaterDepths[column] > 0f)
            color = MapShadeUtility.shadeWater(columnTopColors[column], columnWaterDepths[column]);
        else {
            int westX = Math.max(x - 1, 0);
            int eastX = Math.min(x + 1, chunkSize - 1);
            int northZ = Math.max(z - 1, 0);
            int southZ = Math.min(z + 1, chunkSize - 1);

            float slopeX = (columnHeights[z * chunkSize + eastX] - columnHeights[z * chunkSize + westX])
                    / (float) (eastX - westX);
            float slopeZ = (columnHeights[southZ * chunkSize + x] - columnHeights[northZ * chunkSize + x])
                    / (float) (southZ - northZ);

            color = MapShadeUtility.shadeLand(
                    columnTopColors[column], columnSideColors[column], slopeX, slopeZ, lightX, lightZ, 1f);
        }

        MapShadeUtility.writeTexel(chunkPixels, column, color);
    }
}

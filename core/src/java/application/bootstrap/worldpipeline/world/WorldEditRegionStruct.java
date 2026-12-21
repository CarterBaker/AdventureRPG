package application.bootstrap.worldpipeline.world;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector2Int;
import engine.util.mathematics.vectors.Vector3Double;

public class WorldEditRegionStruct extends StructPackage {

    /*
     * The chunks a run of live world edits reaches, grown edit by edit and
     * cleared once streamed. Each edited pixel span is widened by how far an
     * edit reaches terrain, and every test wraps around the world's edges, so
     * a chunk or macro tile is touched only when the edit can change it. On a
     * globe the edited pixels lie on one image face and bound a cap of the
     * globe, widened the same way, and a chunk is reached when the face cell
     * its grid's chart lays it on falls within the cap; edits spanning image
     * faces reach everything. A biome rebuild can change any part of the
     * field, so it reaches everything.
     */

    // World
    private WorldHandle worldHandle;
    private boolean everything;

    // Bounds
    private int minChunkX;
    private int minChunkZ;
    private int maxChunkX;
    private int maxChunkZ;
    private boolean empty;

    // Cap
    private final GlobeCapStruct globeCapStruct;

    // Scratch
    private final Vector3Double directionScratch;
    private final GlobeFrameStruct globeFrameStruct;

    // Constructor \\

    public WorldEditRegionStruct() {

        // Cap
        this.globeCapStruct = new GlobeCapStruct();

        // Scratch
        this.directionScratch = new Vector3Double();
        this.globeFrameStruct = new GlobeFrameStruct();
        clear();
    }

    // Management \\

    public void clear() {

        globeCapStruct.clear();
        this.worldHandle = null;
        this.everything = false;
        this.minChunkX = Integer.MAX_VALUE;
        this.minChunkZ = Integer.MAX_VALUE;
        this.maxChunkX = Integer.MIN_VALUE;
        this.maxChunkZ = Integer.MIN_VALUE;
        this.empty = true;
    }

    public void includePixels(
            WorldHandle editedWorldHandle,
            int minPixelX,
            int minPixelZ,
            int maxPixelX,
            int maxPixelZ) {

        if (!empty && editedWorldHandle != worldHandle) {
            includeEverything();
            return;
        }

        if (editedWorldHandle.isGlobe()) {
            includeGlobePixels(editedWorldHandle, minPixelX, minPixelZ, maxPixelX, maxPixelZ);
            return;
        }

        int chunksPerPixel = EngineSetting.CHUNKS_PER_PIXEL;
        int margin = WorldSetting.WORLD_LIVE_REBUILD_MARGIN_CHUNKS;

        this.worldHandle = editedWorldHandle;
        this.minChunkX = Math.min(minChunkX, minPixelX * chunksPerPixel - margin);
        this.minChunkZ = Math.min(minChunkZ, minPixelZ * chunksPerPixel - margin);
        this.maxChunkX = Math.max(maxChunkX, (maxPixelX + 1) * chunksPerPixel - 1 + margin);
        this.maxChunkZ = Math.max(maxChunkZ, (maxPixelZ + 1) * chunksPerPixel - 1 + margin);
        this.empty = false;
    }

    private void includeGlobePixels(
            WorldHandle editedWorldHandle,
            int minPixelX,
            int minPixelZ,
            int maxPixelX,
            int maxPixelZ) {

        this.worldHandle = editedWorldHandle;

        globeCapStruct.includeImagePixels(
                editedWorldHandle, minPixelX, minPixelZ, maxPixelX, maxPixelZ,
                WorldSetting.WORLD_LIVE_REBUILD_MARGIN_CHUNKS * EngineSetting.CHUNK_SIZE
                        / GlobeUtility.getRadiusBlocks(editedWorldHandle));
        this.empty = false;
    }

    public void includeEverything() {

        this.everything = true;
        this.empty = false;
    }

    // Reach \\

    public boolean reaches(GridInstance gridInstance, long originChunkCoordinate, int sizeChunks) {

        if (empty)
            return false;

        if (everything)
            return true;

        WorldHandle streamedWorldHandle = gridInstance.getWorldHandle();

        if (streamedWorldHandle != worldHandle)
            return false;

        if (worldHandle.isGlobe())
            return reachesCap(gridInstance, originChunkCoordinate, sizeChunks);

        Vector2Int worldScale = worldHandle.getWorldScale();

        return overlapsWrapped(
                Coordinate2Long.unpackX(originChunkCoordinate),
                sizeChunks,
                minChunkX,
                maxChunkX,
                worldScale.x / EngineSetting.CHUNK_SIZE)
                && overlapsWrapped(
                        Coordinate2Long.unpackY(originChunkCoordinate),
                        sizeChunks,
                        minChunkZ,
                        maxChunkZ,
                        worldScale.y / EngineSetting.CHUNK_SIZE);
    }

    private boolean reachesCap(GridInstance gridInstance, long originChunkCoordinate, int sizeChunks) {

        gridInstance.resolveFrame(
                Coordinate2Long.pack(
                        Coordinate2Long.unpackX(originChunkCoordinate) + sizeChunks / EngineSetting.HALVES_PER_WHOLE,
                        Coordinate2Long.unpackY(originChunkCoordinate) + sizeChunks / EngineSetting.HALVES_PER_WHOLE),
                globeFrameStruct);
        GlobeUtility.resolveChunkDirection(worldHandle, globeFrameStruct.getCanonicalCoordinate(), directionScratch);

        return globeCapStruct.reaches(directionScratch.x, directionScratch.y, directionScratch.z,
                sizeChunks * EngineSetting.CHUNK_SIZE * EngineSetting.SQUARE_DIAGONAL_RATIO * EngineSetting.HALF
                / GlobeUtility.getRadiusBlocks(worldHandle));
    }

    private boolean overlapsWrapped(int origin, int size, int min, int max, int worldChunks) {

        int span = max - min + 1;

        if (span >= worldChunks)
            return true;

        return Math.floorMod(origin - min, worldChunks) < span
                || Math.floorMod(min - origin, worldChunks) < size;
    }

    // Accessible \\

    public boolean isEmpty() {
        return empty;
    }
}

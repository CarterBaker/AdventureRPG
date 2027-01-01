package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.PeriodUtility;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class WorldWrapUtility extends EngineUtility {

    /*
     * Wraps chunk-local positions, chunk coordinates and block coordinates
     * around the world's edges, and measures the shortest wrapped distance
     * between two positions. A globe world reads its planetary phase,
     * latitude and the heading of true north from its true direction on the
     * ball instead (see GlobeUtility). A globe grid's coordinates are cells
     * of its own flat chart, which never wraps, so every wrap below leaves a
     * globe's positions as they are and every delta is a plain difference.
     */

    public static Vector3 wrapAroundChunk(Vector3 input) {

        float x = input.x % EngineSetting.CHUNK_SIZE;

        if (x < 0)
            x += EngineSetting.CHUNK_SIZE;

        float z = input.z % EngineSetting.CHUNK_SIZE;

        if (z < 0)
            z += EngineSetting.CHUNK_SIZE;

        input.x = x;
        input.z = z;

        return input;
    }

    public static long wrapAroundWorld(WorldHandle worldHandle, long input) {

        if (worldHandle.isGlobe())
            return input;

        int maxX = spanX(worldHandle) / EngineSetting.CHUNK_SIZE;
        int maxY = spanZ(worldHandle) / EngineSetting.CHUNK_SIZE;

        int inputX = Coordinate2Long.unpackX(input);
        int inputY = Coordinate2Long.unpackY(input);

        int x = inputX % maxX;

        if (x < 0)
            x += maxX;

        int y = inputY % maxY;

        if (y < 0)
            y += maxY;

        return Coordinate2Long.pack(x, y);
    }

    public static long unwrapToGridCoordinate(
            WorldHandle worldHandle,
            long activeChunkCoordinate,
            long chunkCoordinate) {

        int worldWidthChunks = spanX(worldHandle) / EngineSetting.CHUNK_SIZE;
        int worldHeightChunks = spanZ(worldHandle) / EngineSetting.CHUNK_SIZE;

        int deltaX = unwrapAxisDelta(
                Coordinate2Long.unpackX(chunkCoordinate),
                Coordinate2Long.unpackX(activeChunkCoordinate),
                worldWidthChunks);

        int deltaY = unwrapAxisDelta(
                Coordinate2Long.unpackY(chunkCoordinate),
                Coordinate2Long.unpackY(activeChunkCoordinate),
                worldHeightChunks);

        return Coordinate2Long.pack(deltaX, deltaY);
    }

    private static int unwrapAxisDelta(int coordinate, int activeCoordinate, int worldSizeChunks) {

        if (worldSizeChunks <= 0)
            return coordinate - activeCoordinate;

        int delta = ((coordinate - activeCoordinate) % worldSizeChunks + worldSizeChunks) % worldSizeChunks;

        if (delta > worldSizeChunks / EngineSetting.HALVES_PER_WHOLE)
            delta -= worldSizeChunks;

        return delta;
    }

    // Wrapped Delta \\

    public static double wrappedDelta(double a, double b, double period) {

        if (period <= 0)
            return a - b;

        double delta = a - b;
        double halfPeriod = period * EngineSetting.HALF;

        return ((delta + halfPeriod) % period + period) % period - halfPeriod;
    }

    public static double wrappedDeltaX(WorldHandle worldHandle, double a, double b) {

        int worldWidthChunks = spanX(worldHandle) / EngineSetting.CHUNK_SIZE;

        return wrappedDelta(a, b, worldWidthChunks);
    }

    public static double wrappedDeltaZ(WorldHandle worldHandle, double a, double b) {

        int worldHeightChunks = spanZ(worldHandle) / EngineSetting.CHUNK_SIZE;

        return wrappedDelta(a, b, worldHeightChunks);
    }

    // Block Wrap \\

    public static long wrapBlockX(WorldHandle worldHandle, long blockX) {
        return PeriodUtility.wrap(blockX, spanX(worldHandle));
    }

    public static long wrapBlockZ(WorldHandle worldHandle, long blockZ) {
        return PeriodUtility.wrap(blockZ, spanZ(worldHandle));
    }

    public static double wrapBlockX(WorldHandle worldHandle, double blockX) {
        return PeriodUtility.wrap(blockX, (double) spanX(worldHandle));
    }

    public static double wrapBlockZ(WorldHandle worldHandle, double blockZ) {
        return PeriodUtility.wrap(blockZ, (double) spanZ(worldHandle));
    }

    public static long wrappedBlockDeltaX(WorldHandle worldHandle, long a, long b) {
        return (long) wrappedDelta(a, b, spanX(worldHandle));
    }

    public static long wrappedBlockDeltaZ(WorldHandle worldHandle, long a, long b) {
        return (long) wrappedDelta(a, b, spanZ(worldHandle));
    }

    public static double wrappedBlockDeltaX(WorldHandle worldHandle, double a, double b) {
        return wrappedDelta(a, b, spanX(worldHandle));
    }

    public static double wrappedBlockDeltaZ(WorldHandle worldHandle, double a, double b) {
        return wrappedDelta(a, b, spanZ(worldHandle));
    }

    public static double unwrapBlockX(WorldHandle worldHandle, double blockX, double referenceX) {
        return referenceX + wrappedBlockDeltaX(worldHandle, blockX, referenceX);
    }

    public static double unwrapBlockZ(WorldHandle worldHandle, double blockZ, double referenceZ) {
        return referenceZ + wrappedBlockDeltaZ(worldHandle, blockZ, referenceZ);
    }

    // Span \\

    public static boolean holdsBlock(WorldHandle worldHandle, long blockX, long blockZ) {

        long spanZ = worldHandle.getWorldScale().y;

        if (blockZ < 0 || blockZ >= spanZ || blockX < 0)
            return false;

        if (!worldHandle.isGlobe())
            return blockX < worldHandle.getWorldScale().x;

        int face = GlobeUtility.faceOf(blockX, (int) spanZ);
        long faceX = blockX - GlobeUtility.faceOriginX(face, (int) spanZ);

        return face < WorldSetting.GLOBE_FACE_COUNT && faceX >= 0 && faceX < spanZ;
    }

    public static int spanX(WorldHandle worldHandle) {
        return worldHandle.isGlobe() ? 0 : worldHandle.getWorldScale().x;
    }

    public static int spanZ(WorldHandle worldHandle) {
        return worldHandle.isGlobe() ? 0 : worldHandle.getWorldScale().y;
    }

    public static double getCircumferenceBlocks(WorldHandle worldHandle) {
        return worldHandle.isGlobe()
                ? (double) GlobeUtility.getFaceBlocks(worldHandle) * WorldSetting.GLOBE_GREAT_CIRCLE_FACES
                : worldHandle.getWorldScale().x;
    }

    // Axis Fraction \\

    private static double wrappedXFraction(WorldHandle worldHandle, long chunkCoordinate) {
        return wrappedFraction(Coordinate2Long.unpackX(chunkCoordinate), worldHandle.getWorldScale().x);
    }

    private static double wrappedYFraction(WorldHandle worldHandle, long chunkCoordinate) {
        return wrappedFraction(Coordinate2Long.unpackY(chunkCoordinate), worldHandle.getWorldScale().y);
    }

    private static double wrappedFraction(long chunk, int worldSpanBlocks) {

        int worldSpanChunks = worldSpanBlocks / EngineSetting.CHUNK_SIZE;

        if (worldSpanChunks <= 0)
            return 0.0;

        long wrapped = ((chunk % worldSpanChunks) + worldSpanChunks) % worldSpanChunks;

        return (double) wrapped / worldSpanChunks;
    }

    // Planetary Phase \\

    public static double wrappedPlanetaryOffset(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3Double scratch) {

        double xFraction = worldHandle.isGlobe()
                ? GlobeUtility.resolveLongitudeFraction(resolveGlobeDirection(worldHandle, chunkCoordinate, scratch))
                : wrappedXFraction(worldHandle, chunkCoordinate);
        double offset = xFraction - worldHandle.getPlanetaryOffset();

        return PeriodUtility.wrapFraction(offset);
    }

    public static double wrappedDaysAhead(
            WorldHandle worldHandle,
            double blockX,
            double blockZ,
            Vector3Double scratch) {

        if (!worldHandle.isTickTime())
            return 0.0;

        double ahead = wrappedPlanetaryOffset(worldHandle, wrapAroundWorld(worldHandle, Coordinate2Long.pack(
                (int) Math.floor(blockX / EngineSetting.CHUNK_SIZE),
                (int) Math.floor(blockZ / EngineSetting.CHUNK_SIZE))), scratch);

        return ahead - Math.rint(ahead);
    }

    // Latitude Bend \\

    public static double wrappedLatitudeFactor(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3Double scratch) {

        if (worldHandle.isGlobe())
            return GlobeUtility.resolveLatitudeFactor(resolveGlobeDirection(worldHandle, chunkCoordinate, scratch));

        double yFraction = wrappedYFraction(worldHandle, chunkCoordinate);

        return Math.sin(yFraction * EngineSetting.FULL_TURN_RADIANS_DOUBLE);
    }

    public static double wrappedNorthHeading(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3Double scratch) {

        if (!worldHandle.isGlobe())
            return 0.0;

        return GlobeUtility.resolveNorthHeading(
                worldHandle,
                chunkCoordinate,
                resolveGlobeDirection(worldHandle, chunkCoordinate, scratch));
    }

    private static Vector3Double resolveGlobeDirection(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3Double scratch) {

        GlobeUtility.resolveChunkDirection(worldHandle, chunkCoordinate, scratch);

        return scratch;
    }
}
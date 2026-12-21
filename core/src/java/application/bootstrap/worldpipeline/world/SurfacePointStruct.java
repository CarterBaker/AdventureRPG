package application.bootstrap.worldpipeline.world;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3Double;

public class SurfacePointStruct extends StructPackage {

    /*
     * One place on a world's ground as everything that samples the ground
     * reads it: noise, the world's images and anything hashed by position.
     * Positions are given in the coordinates of a home chunk — the chart a
     * grid holds that chunk in — and resolve to the place they stand. A torus
     * place is its own coordinate, read by the circle its X rides and the
     * periods it wraps after. A globe place is folded from the home chunk's
     * own frame onto the face it lies on: its face, its place there in blocks,
     * the turns from the home's axes into that face's, its true direction in
     * the globe's frame and its point on the ball, at the radius where a block
     * spans a block of arc, which three-dimensional noise reads with no seam,
     * and where that direction falls on the world's images.
     * The face tangent of the last U and V resolved is kept, so samples that
     * share a row or column of the face work it out once. resolveFace() folds
     * only, for callers that need the face and the place on it and nothing
     * read through the direction.
     * One struct per thread, homed once per chunk and resolved per sample.
     */

    // Home
    private WorldHandle worldHandle;
    private boolean globe;
    private int faceBlocks;
    private double radiusBlocks;
    private double homeChartX;
    private double homeChartZ;
    private int homeFace;
    private double homeU;
    private double homeV;
    private int homeTurns;

    // Point
    private double x;
    private double z;
    private int face;
    private double u;
    private double v;
    private int turns;
    private final Vector3Double direction;
    private final GlobeTexelStruct globeTexelStruct;
    private final GlobeTexelStruct scratchGlobeTexelStruct;

    // Torus
    private double cosAngle;
    private double sinAngle;

    // Fold
    private final GlobeFrameStruct foldGlobeFrameStruct;

    // Tangent
    private double tangentU;
    private double tangentS;
    private double tangentV;
    private double tangentT;

    // Constructor \\

    public SurfacePointStruct() {

        // Point
        this.direction = new Vector3Double();
        this.globeTexelStruct = new GlobeTexelStruct();
        this.scratchGlobeTexelStruct = new GlobeTexelStruct();

        // Fold
        this.foldGlobeFrameStruct = new GlobeFrameStruct();

        // Tangent
        this.tangentU = Double.NaN;
        this.tangentV = Double.NaN;
    }

    // Home \\

    public void setHome(WorldHandle worldHandle, long chartChunk, long canonicalChunk, int turns) {

        this.worldHandle = worldHandle;
        this.globe = worldHandle.isGlobe();
        this.homeChartX = (Coordinate2Long.unpackX(chartChunk) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                * EngineSetting.CHUNK_SIZE;
        this.homeChartZ = (Coordinate2Long.unpackY(chartChunk) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                * EngineSetting.CHUNK_SIZE;
        this.homeFace = 0;
        this.homeTurns = 0;
        this.tangentU = Double.NaN;
        this.tangentV = Double.NaN;

        if (!globe)
            return;

        int faceChunks = GlobeUtility.getFaceChunks(worldHandle);
        int canonicalX = Coordinate2Long.unpackX(canonicalChunk);

        this.faceBlocks = GlobeUtility.getFaceBlocks(worldHandle);
        this.radiusBlocks = GlobeUtility.getRadiusBlocks(worldHandle);
        this.homeFace = GlobeUtility.faceOf(canonicalX, faceChunks);
        this.homeU = (canonicalX - GlobeUtility.faceOriginX(homeFace, faceChunks)
                + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * EngineSetting.CHUNK_SIZE;
        this.homeV = (Coordinate2Long.unpackY(canonicalChunk) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                * EngineSetting.CHUNK_SIZE;
        this.homeTurns = turns;
    }

    public void setCanonicalHome(WorldHandle worldHandle, double blockX, double blockZ) {

        long chunk = Coordinate2Long.pack(
                Math.floorDiv((int) Math.floor(blockX), EngineSetting.CHUNK_SIZE),
                Math.floorDiv((int) Math.floor(blockZ), EngineSetting.CHUNK_SIZE));

        setHome(worldHandle, chunk, chunk, 0);
    }

    public void copyHome(SurfacePointStruct otherSurfacePointStruct) {

        this.worldHandle = otherSurfacePointStruct.worldHandle;
        this.globe = otherSurfacePointStruct.globe;
        this.faceBlocks = otherSurfacePointStruct.faceBlocks;
        this.radiusBlocks = otherSurfacePointStruct.radiusBlocks;
        this.homeChartX = otherSurfacePointStruct.homeChartX;
        this.homeChartZ = otherSurfacePointStruct.homeChartZ;
        this.homeFace = otherSurfacePointStruct.homeFace;
        this.homeU = otherSurfacePointStruct.homeU;
        this.homeV = otherSurfacePointStruct.homeV;
        this.homeTurns = otherSurfacePointStruct.homeTurns;
        this.tangentU = Double.NaN;
        this.tangentV = Double.NaN;
    }

    // Resolve \\

    public SurfacePointStruct resolve(double x, double z) {

        this.x = x;
        this.z = z;

        if (!globe) {

            double spatialAngle = (x / worldHandle.getWorldScale().x) * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

            this.turns = 0;

            this.cosAngle = Math.cos(spatialAngle);
            this.sinAngle = Math.sin(spatialAngle);
            return this;
        }

        foldOntoFace(x, z);

        if (u != tangentU) {

            this.tangentU = u;
            this.tangentS = GlobeUtility.toFaceTangent(faceBlocks, u);
        }

        if (v != tangentV) {

            this.tangentV = v;
            this.tangentT = GlobeUtility.toFaceTangent(faceBlocks, v);
        }

        GlobeUtility.resolveTangentDirection(worldHandle, face, tangentS, tangentT, direction);
        GlobeUtility.locateTexel(
                direction.x, direction.y, direction.z, worldHandle.getWorld().getHeight(), globeTexelStruct);

        return this;
    }

    public SurfacePointStruct resolveFace(double x, double z) {

        this.x = x;
        this.z = z;

        if (globe)
            foldOntoFace(x, z);

        return this;
    }

    private void foldOntoFace(double x, double z) {

        double offsetX = x - homeChartX;
        double offsetZ = z - homeChartZ;
        double referenceA = EngineSetting.HALVES_PER_WHOLE_DOUBLE * homeU - faceBlocks;
        double referenceB = EngineSetting.HALVES_PER_WHOLE_DOUBLE * homeV - faceBlocks;

        GlobeUtility.foldPoint(
                faceBlocks,
                homeFace,
                referenceA + EngineSetting.HALVES_PER_WHOLE_DOUBLE * GlobeUtility.turnX(offsetX, offsetZ, homeTurns),
                referenceB + EngineSetting.HALVES_PER_WHOLE_DOUBLE * GlobeUtility.turnZ(offsetX, offsetZ, homeTurns),
                referenceA,
                referenceB,
                homeTurns,
                foldGlobeFrameStruct);

        this.face = foldGlobeFrameStruct.getFace();
        this.u = (foldGlobeFrameStruct.getFoldA() + faceBlocks) * EngineSetting.HALF_DOUBLE;
        this.v = (foldGlobeFrameStruct.getFoldB() + faceBlocks) * EngineSetting.HALF_DOUBLE;
        this.turns = foldGlobeFrameStruct.getTurns();
    }

    // Home Frame \\

    public double toFaceU(double x, double z) {
        return globe ? homeU + GlobeUtility.turnX(x - homeChartX, z - homeChartZ, homeTurns) : x;
    }

    public double toFaceV(double x, double z) {
        return globe ? homeV + GlobeUtility.turnZ(x - homeChartX, z - homeChartZ, homeTurns) : z;
    }

    public double toChartX(double faceU, double faceV) {
        return globe ? homeChartX + GlobeUtility.turnX(faceU - homeU, faceV - homeV, -homeTurns) : faceU;
    }

    public double toChartZ(double faceU, double faceV) {
        return globe ? homeChartZ + GlobeUtility.turnZ(faceU - homeU, faceV - homeV, -homeTurns) : faceV;
    }

    public int getHomeFace() {
        return homeFace;
    }

    public double getHomeU() {
        return homeU;
    }

    public double getHomeV() {
        return homeV;
    }

    public int getHomeTurns() {
        return homeTurns;
    }

    public int getFaceBlocks() {
        return faceBlocks;
    }

    // Blocks \\

    public SurfacePointStruct resolveBlock(long x, long z) {
        return resolve(x + WorldSetting.BLOCK_CENTER_OFFSET, z + WorldSetting.BLOCK_CENTER_OFFSET);
    }

    public long getCanonicalBlockX() {
        return (long) Math.floor(getCanonicalX());
    }

    public long getCanonicalBlockZ() {
        return (long) Math.floor(getCanonicalZ());
    }

    public long toChartBlockX(long canonicalX, long canonicalZ) {

        if (!globe)
            return WorldWrapUtility.wrapBlockX(worldHandle, canonicalX);

        if (!unfoldFromHome(canonicalX, canonicalZ))
            return (long) homeChartX - (long) faceBlocks * WorldSetting.GLOBE_FACE_STRIDE_SPANS;

        return (long) Math.floor(toChartX(unfoldedU(), unfoldedV()));
    }

    public long toChartBlockZ(long canonicalX, long canonicalZ) {

        if (!globe)
            return WorldWrapUtility.wrapBlockZ(worldHandle, canonicalZ);

        if (!unfoldFromHome(canonicalX, canonicalZ))
            return (long) homeChartZ - (long) faceBlocks * WorldSetting.GLOBE_FACE_STRIDE_SPANS;

        return (long) Math.floor(toChartZ(unfoldedU(), unfoldedV()));
    }

    private boolean unfoldFromHome(long canonicalX, long canonicalZ) {

        GlobeUtility.unfoldBlock(
                worldHandle,
                homeFace,
                canonicalX + WorldSetting.BLOCK_CENTER_OFFSET,
                canonicalZ + WorldSetting.BLOCK_CENTER_OFFSET,
                foldGlobeFrameStruct);

        return foldGlobeFrameStruct.getFace() == homeFace;
    }

    private double unfoldedU() {
        return (foldGlobeFrameStruct.getFoldA() + faceBlocks) * EngineSetting.HALF_DOUBLE;
    }

    private double unfoldedV() {
        return (foldGlobeFrameStruct.getFoldB() + faceBlocks) * EngineSetting.HALF_DOUBLE;
    }

    // Home Block \\

    public long toHomeBlockX(int localX, int localZ) {

        if (!globe)
            return (long) (homeChartX - EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE) + localX;

        double offsetX = localX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE
                - EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE;
        double offsetZ = localZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE
                - EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE;

        return GlobeUtility.faceOriginX(homeFace, faceBlocks)
                + Math.round(homeU + GlobeUtility.turnX(offsetX, offsetZ, homeTurns) - EngineSetting.HALF_DOUBLE);
    }

    public long toHomeBlockZ(int localX, int localZ) {

        if (!globe)
            return (long) (homeChartZ - EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE) + localZ;

        double offsetX = localX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE
                - EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE;
        double offsetZ = localZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE
                - EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE;

        return Math.round(homeV + GlobeUtility.turnZ(offsetX, offsetZ, homeTurns) - EngineSetting.HALF_DOUBLE);
    }

    // Accessible \\

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public boolean isGlobe() {
        return globe;
    }

    public double getX() {
        return x;
    }

    public double getZ() {
        return z;
    }

    public double getCanonicalX() {
        return globe ? GlobeUtility.faceOriginX(face, faceBlocks) + u : x;
    }

    public double getCanonicalZ() {
        return globe ? v : z;
    }

    public int getFace() {
        return face;
    }

    public double getFaceU() {
        return u;
    }

    public double getFaceV() {
        return v;
    }

    public int getTurns() {
        return turns;
    }

    public Vector3Double getDirection() {
        return direction;
    }

    public GlobeTexelStruct getTexel() {
        return globeTexelStruct;
    }

    public GlobeTexelStruct getTexelScratch() {
        return scratchGlobeTexelStruct;
    }

    public double getNoiseX() {
        return direction.x * radiusBlocks;
    }

    public double getNoiseY() {
        return direction.y * radiusBlocks;
    }

    public double getNoiseZ() {
        return direction.z * radiusBlocks;
    }

    public double getCosAngle() {
        return cosAngle;
    }

    public double getSinAngle() {
        return sinAngle;
    }

    public double getWrapWidth() {
        return worldHandle.getWorldScale().x;
    }

    public double getWrapHeight() {
        return worldHandle.getWorldScale().y;
    }
}

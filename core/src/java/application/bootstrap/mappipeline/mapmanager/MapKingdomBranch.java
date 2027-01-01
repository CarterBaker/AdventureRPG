package application.bootstrap.mappipeline.mapmanager;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.kingdompipeline.kingdom.KingdomStruct;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.memory.BufferUtility;

class MapKingdomBranch extends BranchPackage {

    /*
     * Keeps the images a globe's map view colors its land by who holds it from. One says which province every part of
     * the globe lies in and whether it is land, its six faces side by side with each face's outer texels on its edges,
     * and is worked out once for a world and again when a biome changes. The other is small, a pixel to a province, and
     * says each day which kingdom holds it, told by the province of its capital, and in the rows beneath, in what
     * color. Both are worked out on the WorldMap pool, a face to a task, and shown once all of it is done.
     */

    // Internal
    private ThreadHandle threadHandle;
    private TextureManager textureManager;
    private ClockManager clockManager;
    private BiomeManager biomeManager;
    private PlaceManager placeManager;
    private KingdomManager kingdomManager;

    // Images
    private int provinceTexture;
    private ByteBuffer provinceBuffer;
    private int holderTexture;
    private ByteBuffer holderBuffer;
    private int holderColumns;
    private int holderRows;
    private long requestFrame;

    // Pass
    private WorldHandle worldHandle;
    private int biomeRevision;
    private long holderDay;
    private boolean provincesStale;
    private int runningTasks;
    private boolean ready;
    private AtomicInteger finishedTasks;

    // Internal \\

    @Override
    protected void create() {

        // Images
        this.requestFrame = EngineSetting.INDEX_NOT_FOUND;

        // Pass
        this.finishedTasks = new AtomicInteger();
    }

    @Override
    protected void get() {

        this.threadHandle = getThreadHandleFromThreadName(MapSetting.MAP_THREAD_NAME);
        this.textureManager = get(TextureManager.class);
        this.clockManager = get(ClockManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.placeManager = get(PlaceManager.class);
        this.kingdomManager = get(KingdomManager.class);
    }

    @Override
    protected void dispose() {

        if (provinceTexture != 0)
            textureManager.deleteTexture2D(provinceTexture);

        if (holderTexture != 0)
            textureManager.deleteTexture2D(holderTexture);
    }

    // Request \\

    void request(long frame) {
        this.requestFrame = frame;
    }

    // Update \\

    void update(WorldHandle shownWorldHandle, long frame) {

        if (runningTasks > 0) {
            finishPass();
            return;
        }

        if (requestFrame >= frame - 1 && shownWorldHandle.isGlobe() && needsPass(shownWorldHandle))
            beginPass(shownWorldHandle);
    }

    // Pass \\

    private boolean needsPass(WorldHandle shownWorldHandle) {
        return shownWorldHandle != worldHandle || biomeManager.getRevision() != biomeRevision
                || resolveDay() != holderDay;
    }

    private long resolveDay() {
        return (long) Math.floor(clockManager.getCalendarDay());
    }

    private void beginPass(WorldHandle shownWorldHandle) {

        this.provincesStale = shownWorldHandle != worldHandle || biomeManager.getRevision() != biomeRevision;
        this.ready &= shownWorldHandle == worldHandle;
        this.worldHandle = shownWorldHandle;
        this.biomeRevision = biomeManager.getRevision();
        this.holderDay = resolveDay();

        if (provincesStale)
            resolveImages();

        this.runningTasks = provincesStale ? WorldSetting.GLOBE_FACE_COUNT + 1 : 1;
        finishedTasks.set(0);
        executeAsync(threadHandle, this::fillHolders);

        for (int face = 0; face < runningTasks - 1; face++) {

            int filledFace = face;

            executeAsync(threadHandle, () -> fillFace(filledFace));
        }
    }

    private void finishPass() {

        if (finishedTasks.get() < runningTasks)
            return;

        if (provincesStale)
            textureManager.updateTexture2D(
                    provinceTexture, 0, 0, MapSetting.MAP_KINGDOM_TEXELS * WorldSetting.GLOBE_FACE_COUNT,
                    MapSetting.MAP_KINGDOM_TEXELS, provinceBuffer);

        textureManager.updateTexture2D(
                holderTexture, 0, 0, holderColumns, holderRows * MapSetting.MAP_KINGDOM_HOLDER_ROWS, holderBuffer);

        this.runningTasks = 0;
        this.ready = true;
    }

    // Images \\

    private void resolveImages() {

        int provincesPerFace = placeManager.countProvincesPerFace(worldHandle);
        int width = MapSetting.MAP_KINGDOM_TEXELS * WorldSetting.GLOBE_FACE_COUNT;

        if (provinceTexture == 0) {
            this.provinceBuffer = BufferUtility.newByteBuffer(
                    width * MapSetting.MAP_KINGDOM_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT);
            this.provinceTexture = textureManager.createTexture2D(
                    width, MapSetting.MAP_KINGDOM_TEXELS, EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_NEAREST);
        }

        if (provincesPerFace == holderRows)
            return;

        if (holderTexture != 0)
            textureManager.deleteTexture2D(holderTexture);

        this.holderRows = provincesPerFace;
        this.holderColumns = provincesPerFace * WorldSetting.GLOBE_FACE_COUNT;
        this.holderBuffer = BufferUtility.newByteBuffer(
                holderColumns * holderRows * MapSetting.MAP_KINGDOM_HOLDER_ROWS * EngineSetting.COLOR_CHANNEL_COUNT);
        this.holderTexture = textureManager.createTexture2D(
                holderColumns, holderRows * MapSetting.MAP_KINGDOM_HOLDER_ROWS, EngineSetting.GL_CLAMP_TO_EDGE,
                EngineSetting.GL_NEAREST);
    }

    private void fillFace(int face) {
        try {

            int texels = MapSetting.MAP_KINGDOM_TEXELS;
            int faceBlocks = GlobeUtility.getFaceBlocks(worldHandle);
            long originX = GlobeUtility.faceOriginX(face, faceBlocks);

            for (int row = 0; row < texels; row++)
                for (int column = 0; column < texels; column++)
                    writeProvince(
                            row * texels * WorldSetting.GLOBE_FACE_COUNT + face * texels + column,
                            originX + resolveFaceBlock(column, faceBlocks), resolveFaceBlock(row, faceBlocks));
        } finally {
            finishedTasks.incrementAndGet();
        }
    }

    private double resolveFaceBlock(int texel, int faceBlocks) {
        return Math.min(faceBlocks - 1.0, texel / (MapSetting.MAP_KINGDOM_TEXELS - 1.0) * faceBlocks);
    }

    private void writeProvince(int pixel, double worldX, double worldZ) {

        boolean land = !biomeManager.getBiome(
                worldHandle, Coordinate2Long.pack(
                        (int) Math.floor(worldX / EngineSetting.CHUNK_SIZE),
                        (int) Math.floor(worldZ / EngineSetting.CHUNK_SIZE))).hasOceanWater();

        writePixel(
                provinceBuffer, pixel,
                land ? toHolderPixel(placeManager.resolveProvince(worldHandle, worldX, worldZ).getPlaceID()) : 0,
                land ? MapSetting.MAP_KINGDOM_CHANNEL_MAX : 0);
    }

    // Holders \\

    private void fillHolders() {
        try {
            for (int pixel = 0; pixel < holderColumns * holderRows; pixel++) {

                KingdomStruct kingdomStruct = kingdomManager.findKingdom(
                        worldHandle, Coordinate2Long.pack(pixel % holderColumns, pixel / holderColumns));
                int held = kingdomStruct != null ? MapSetting.MAP_KINGDOM_CHANNEL_MAX : 0;

                writePixel(
                        holderBuffer, pixel,
                        kingdomStruct != null ? toHolderPixel(kingdomStruct.getCapitalProvinceID()) : 0, held);
                writePixel(
                        holderBuffer, holderColumns * holderRows + pixel,
                        kingdomStruct != null ? kingdomStruct.getArms().getFieldColor() : 0, held);
            }
        } finally {
            finishedTasks.incrementAndGet();
        }
    }

    private int toHolderPixel(long provinceID) {
        return Coordinate2Long.unpackY(provinceID) * holderColumns + Coordinate2Long.unpackX(provinceID);
    }

    // Utility \\

    private void writePixel(ByteBuffer byteBuffer, int pixel, int color, int alpha) {

        int offset = pixel * EngineSetting.COLOR_CHANNEL_COUNT;

        byteBuffer.put(offset + EngineSetting.RGBA_RED_OFFSET, (byte) (color >> EngineSetting.PACKED_COLOR_RED_SHIFT));
        byteBuffer.put(
                offset + EngineSetting.RGBA_GREEN_OFFSET, (byte) (color >> EngineSetting.PACKED_COLOR_GREEN_SHIFT));
        byteBuffer.put(offset + EngineSetting.RGBA_BLUE_OFFSET, (byte) color);
        byteBuffer.put(offset + EngineSetting.RGBA_ALPHA_OFFSET, (byte) alpha);
    }

    // Accessible \\

    boolean isReady(WorldHandle shownWorldHandle) {
        return ready && shownWorldHandle == worldHandle;
    }

    int getProvinceTexture() {
        return provinceTexture;
    }

    int getHolderTexture() {
        return holderTexture;
    }
}

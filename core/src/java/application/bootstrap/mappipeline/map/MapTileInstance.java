package application.bootstrap.mappipeline.map;

import java.util.Arrays;

import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.InstancePackage;

public class MapTileInstance extends InstancePackage {

    /*
     * One square of the world map at one zoom level, MAP_TILE_TEXELS on a side,
     * from its first block to where its ground ends, which on a tile hanging
     * over the edge of its face comes before its last texel.
     * Pooled by MapManager with the texture it draws from, so a tile
     * reused for another place uploads into the texture it already owns. A
     * worker fills the pixels and then raises the generated flag, which the
     * main thread reads before uploading, so the pixels are always whole when
     * they reach the GPU, and a tile stays generating until then, so it is
     * never recycled with a worker still writing into it. A tile at the
     * finest level also remembers, chunk by chunk, which version of a real
     * chunk it was last drawn from, and the frame a view last showed it at
     * that level, so its chunks are refreshed once per frame however many
     * views show it.
     */

    // Identity
    private int level;
    private long minBlockX;
    private long minBlockZ;
    private long endBlockX;
    private long endBlockZ;
    private long key;

    // GPU
    private int texture;
    private boolean uploaded;

    // Generation
    private byte[] pixels;
    private boolean generating;
    private volatile boolean generated;
    private boolean stale;

    // Use
    private long lastUsedFrame;
    private long shownFinestFrame;

    // Chunks
    private long[] chunkVersions;

    // Internal \\

    @Override
    protected void create() {

        int chunksPerSide = WorldSetting.MACRO_TILE_SIZE_BLOCKS / EngineSetting.CHUNK_SIZE;

        this.pixels = new byte[MapSetting.MAP_TILE_TEXELS * MapSetting.MAP_TILE_TEXELS
                * EngineSetting.COLOR_CHANNEL_COUNT];
        this.chunkVersions = new long[chunksPerSide * chunksPerSide];
    }

    // Constructor \\

    public void constructor(
            int level,
            long minBlockX,
            long minBlockZ,
            long endBlockX,
            long endBlockZ,
            long key,
            int texture) {

        this.level = level;
        this.minBlockX = minBlockX;
        this.minBlockZ = minBlockZ;
        this.endBlockX = endBlockX;
        this.endBlockZ = endBlockZ;
        this.key = key;
        this.texture = texture;
        this.uploaded = false;
        this.generating = false;
        this.generated = false;
        this.stale = false;
        this.shownFinestFrame = EngineSetting.INDEX_NOT_FOUND;

        Arrays.fill(chunkVersions, MapSetting.MAP_CHUNK_VERSION_NONE);
    }

    // Generation \\

    public void beginGeneration() {

        this.generating = true;
        this.generated = false;
        this.stale = false;
    }

    public void finishGeneration() {
        this.generated = true;
    }

    public boolean isGenerating() {
        return generating;
    }

    public boolean isAwaitingUpload() {
        return generating && generated;
    }

    public void markUploaded() {

        this.uploaded = true;
        this.generating = false;
        this.generated = false;

        Arrays.fill(chunkVersions, MapSetting.MAP_CHUNK_VERSION_NONE);
    }

    public void markStale() {
        this.stale = true;
    }

    // Use \\

    public void touch(long frame) {
        this.lastUsedFrame = frame;
    }

    public boolean markShownFinest(long frame) {

        if (shownFinestFrame == frame)
            return false;

        this.shownFinestFrame = frame;

        return true;
    }

    // Chunks \\

    public long getChunkVersion(int chunkIndex) {
        return chunkVersions[chunkIndex];
    }

    public void setChunkVersion(int chunkIndex, long version) {
        chunkVersions[chunkIndex] = version;
    }

    // Accessible \\

    public int getLevel() {
        return level;
    }

    public long getMinBlockX() {
        return minBlockX;
    }

    public long getMinBlockZ() {
        return minBlockZ;
    }

    public long getEndBlockX() {
        return endBlockX;
    }

    public long getEndBlockZ() {
        return endBlockZ;
    }

    public long getKey() {
        return key;
    }

    public int getTexture() {
        return texture;
    }

    public boolean isUploaded() {
        return uploaded;
    }

    public boolean isRequested() {
        return generating || (uploaded && !stale);
    }

    public byte[] getPixels() {
        return pixels;
    }

    public long getLastUsedFrame() {
        return lastUsedFrame;
    }
}

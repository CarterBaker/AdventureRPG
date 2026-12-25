package editor.bootstrap.worldeditorpipeline.worldmap;

import java.nio.ByteBuffer;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.memory.BufferUtility;

public class WorldMapPageLoadStruct extends StructPackage {

    /*
     * One page of a planet's map on its way to the GPU: which page it is, the
     * texels a worker fills for it, and whether the map was painted under it
     * meanwhile, so it is cut again. Reused from page to page.
     */

    // Texels
    private final ByteBuffer texels;

    // Page
    private int page;
    private boolean stale;

    // State
    private boolean loading;
    private volatile boolean filled;

    // Constructor \\

    public WorldMapPageLoadStruct() {

        // Texels
        this.texels = BufferUtility.newByteBuffer(
                WorldSetting.WORLD_MAP_PAGE_TEXELS * WorldSetting.WORLD_MAP_PAGE_TEXELS
                        * EngineSetting.BYTES_PER_PIXEL_RGBA);

        // Page
        this.page = EngineSetting.INDEX_NOT_FOUND;
    }

    // State \\

    public void begin(int page) {

        this.page = page;
        this.stale = false;
        this.loading = true;
        this.filled = false;
        texels.clear();
    }

    public void markStale() {
        this.stale = true;
    }

    public void finish() {
        this.filled = true;
    }

    public void end() {
        this.loading = false;
    }

    // Accessible \\

    public ByteBuffer getTexels() {
        return texels;
    }

    public int getPage() {
        return page;
    }

    public boolean isStale() {
        return stale;
    }

    public boolean isLoading() {
        return loading;
    }

    public boolean isFilled() {
        return filled;
    }
}

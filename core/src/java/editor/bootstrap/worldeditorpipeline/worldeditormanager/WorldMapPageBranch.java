package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import java.nio.ByteBuffer;

import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldMapPageUtility;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldMapStruct;
import application.kernel.threadpipeline.thread.ThreadHandle;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldmap.WorldMapPageLoadStruct;
import editor.bootstrap.worldeditorpipeline.worldmap.WorldMapPyramidStruct;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class WorldMapPageBranch extends BranchPackage {

    /*
     * Keeps on the GPU just the part of the shown planet's map that is in
     * view, at the detail it is seen at, so a map of any size draws from one
     * fixed atlas. Each view casts a grid of rays at the globe and asks for
     * the page under each at the level its pixels need, with every coarser
     * page above it; the coarsest missing page is cut first, on a worker, a
     * few at a time, and laid in the slot longest unwanted. The page table
     * tells the shader where each page lies, or, while it is on its way, the
     * nearest coarser one over it. A page painted on is cut again. Until the
     * full map is in memory the overview stands in for the coarsest level,
     * which is all a planet seen from afar needs.
     */

    // Internal
    private TextureManager textureManager;
    private ThreadHandle threadHandle;

    // World
    private WorldHandle worldHandle;
    private WorldMapPyramidStruct worldMapPyramidStruct;
    private boolean opened;

    // Atlas
    private int atlasTexture;
    private int[] slot2Page;

    // Table
    private int tableTexture;
    private ByteBuffer tableEntries;
    private boolean tableChanged;

    // Wanted
    private IntArrayList[] level2WantedPages;
    private int frame;

    // Loads
    private WorldMapPageLoadStruct[] worldMapPageLoadStructs;

    // Scratch
    private Vector3Double direction;
    private GlobeTexelStruct globeTexelStruct;

    // Internal \\

    @Override
    protected void create() {

        // Atlas
        this.slot2Page = new int[
                WorldEditorSetting.MAP_ATLAS_PAGES_PER_SIDE * WorldEditorSetting.MAP_ATLAS_PAGES_PER_SIDE];

        // Wanted
        this.level2WantedPages = new IntArrayList[Integer.SIZE];

        for (int level = 0; level < level2WantedPages.length; level++)
            level2WantedPages[level] = new IntArrayList();

        // Loads
        this.worldMapPageLoadStructs = new WorldMapPageLoadStruct[WorldEditorSetting.MAP_PAGE_LOADS];

        for (int i = 0; i < worldMapPageLoadStructs.length; i++)
            worldMapPageLoadStructs[i] = new WorldMapPageLoadStruct();

        // Scratch
        this.direction = new Vector3Double();
        this.globeTexelStruct = new GlobeTexelStruct();
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);
    }

    @Override
    protected void dispose() {
        if (atlasTexture != 0) {
            textureManager.deleteTexture2D(atlasTexture);
            textureManager.deleteTexture2D(tableTexture);
        }
    }

    // World \\

    private void show(WorldHandle shownWorldHandle) {

        this.worldHandle = shownWorldHandle;
        this.worldMapPyramidStruct = new WorldMapPyramidStruct(shownWorldHandle.getWorld().getHeight());
        this.opened = false;

        for (int slot = 0; slot < slot2Page.length; slot++)
            slot2Page[slot] = EngineSetting.INDEX_NOT_FOUND;

        for (int level = 0; level < level2WantedPages.length; level++)
            level2WantedPages[level].clear();

        createTextures();

        for (int face = 0; face < WorldSetting.GLOBE_FACE_COUNT; face++)
            layOverview(face);
    }

    private void createTextures() {

        int atlasTexels = WorldEditorSetting.MAP_ATLAS_PAGES_PER_SIDE * WorldSetting.WORLD_MAP_PAGE_TEXELS;

        if (atlasTexture == 0)
            this.atlasTexture = textureManager.createTexture2D(
                    atlasTexels, atlasTexels, EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_NEAREST);

        if (tableTexture != 0)
            textureManager.deleteTexture2D(tableTexture);

        this.tableTexture = textureManager.createTexture2D(
                worldMapPyramidStruct.getTableWidth(), worldMapPyramidStruct.getTableHeight(),
                EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_NEAREST);
        this.tableEntries = BufferUtility.newByteBuffer(
                worldMapPyramidStruct.getTableWidth() * worldMapPyramidStruct.getTableHeight()
                        * EngineSetting.BYTES_PER_PIXEL_RGBA);
        this.tableChanged = true;
    }

    private void layOverview(int face) {

        WorldMapPageLoadStruct worldMapPageLoadStruct = worldMapPageLoadStructs[0];
        Pixmap overview = worldHandle.getMap().getOverview();
        ByteBuffer texels = worldMapPageLoadStruct.getTexels();
        int side = overview.getHeight();

        texels.clear();

        for (int y = 0; y < WorldSetting.WORLD_MAP_PAGE_TEXELS; y++) {

            int row = Math.min(side - 1, y);

            overview.readPixels(face * side, row, side, 1, texels);

            for (int x = side; x < WorldSetting.WORLD_MAP_PAGE_TEXELS; x++)
                overview.readPixels((face + 1) * side - 1, row, 1, 1, texels);
        }

        layPage(worldMapPyramidStruct.toPage(worldMapPyramidStruct.getTopLevel(), face, 0, 0), face, texels);
    }

    // Want \\

    void request(WorldHandle shownWorldHandle, GlobeViewStruct globeViewStruct, int width, int height) {

        if (shownWorldHandle != worldHandle) {

            if (isAnyLoading())
                return;

            show(shownWorldHandle);
        }

        int topLevel = worldMapPyramidStruct.getTopLevel();
        int step = WorldEditorSetting.MAP_PAGE_RAY_STEP_PIXELS;

        for (int face = 0; face < WorldSetting.GLOBE_FACE_COUNT; face++)
            want(topLevel, face, 0, 0);

        for (int y = step / EngineSetting.HALVES_PER_WHOLE; y < height + step; y += step)
            for (int x = step / EngineSetting.HALVES_PER_WHOLE; x < width + step; x += step)
                if (globeViewStruct.strike(
                        Math.min(x, width) * EngineSetting.CLIP_SPACE_SPAN / width - 1f,
                        Math.min(y, height) * EngineSetting.CLIP_SPACE_SPAN / height - 1f, direction))
                    wantUnder(globeViewStruct, height);
    }

    private void wantUnder(GlobeViewStruct globeViewStruct, int height) {

        int faceTexels = worldMapPyramidStruct.getFaceTexels();

        GlobeUtility.locateTexel(direction.x, direction.y, direction.z, faceTexels, globeTexelStruct);

        int face = globeTexelStruct.getFace();
        int texelX = Math.max(0, Math.min(faceTexels - 1, (int) globeTexelStruct.getX()));
        int texelY = Math.max(0, Math.min(faceTexels - 1, (int) globeTexelStruct.getY()));

        for (int level = resolveLevel(globeViewStruct, height);
                level <= worldMapPyramidStruct.getTopLevel(); level++)
            if (!want(
                    level, face,
                    (texelX >> level) / WorldSetting.WORLD_MAP_PAGE_TEXELS,
                    (texelY >> level) / WorldSetting.WORLD_MAP_PAGE_TEXELS))
                return;
    }

    private int resolveLevel(GlobeViewStruct globeViewStruct, int height) {

        double major = Math.max(Math.abs(direction.x), Math.max(Math.abs(direction.y), Math.abs(direction.z)));
        double span = globeViewStruct.resolveSpanPerPixel(
                globeViewStruct.distanceTo(direction.x, direction.y, direction.z), height)
                * worldMapPyramidStruct.getFaceTexels() * EngineSetting.HALF_DOUBLE / major;
        int level = 0;

        while (level < worldMapPyramidStruct.getTopLevel()
                && span >= (1 << level) * WorldEditorSetting.MAP_PAGE_LEVEL_SPAN)
            level++;

        return level;
    }

    private boolean want(int level, int face, int pageX, int pageY) {

        int page = worldMapPyramidStruct.toPage(level, face, pageX, pageY);

        if (worldMapPyramidStruct.getWantedFrame(page) == frame)
            return false;

        worldMapPyramidStruct.setWantedFrame(page, frame);
        level2WantedPages[level].add(page);

        return true;
    }

    // Update \\

    @Override
    protected void update() {

        if (worldHandle == null)
            return;

        if (worldHandle.getMap().isOpen() != opened) {

            this.opened = worldHandle.getMap().isOpen();

            if (opened)
                markAllStale();
        }

        for (int i = 0; i < worldMapPageLoadStructs.length; i++)
            finishLoad(worldMapPageLoadStructs[i]);

        if (opened)
            for (int level = worldMapPyramidStruct.getTopLevel(); level >= 0; level--)
                loadWanted(level2WantedPages[level], level);

        if (tableChanged) {
            textureManager.updateTexture2D(
                    tableTexture, 0, 0, worldMapPyramidStruct.getTableWidth(), worldMapPyramidStruct.getTableHeight(),
                    tableEntries);
            this.tableChanged = false;
        }

        for (int level = 0; level < level2WantedPages.length; level++)
            level2WantedPages[level].clear();

        this.frame++;
    }

    private void loadWanted(IntArrayList wantedPages, int level) {
        for (int i = 0; i < wantedPages.size(); i++) {

            int page = wantedPages.getInt(i);

            if (worldMapPyramidStruct.getSlot(page) != EngineSetting.INDEX_NOT_FOUND
                    && !worldMapPyramidStruct.isStale(page)
                    || isLoading(page))
                continue;

            WorldMapPageLoadStruct worldMapPageLoadStruct = findFreeLoad();

            if (worldMapPageLoadStruct == null)
                return;

            beginLoad(worldMapPageLoadStruct, page, level);
        }
    }

    // Loads \\

    private void beginLoad(WorldMapPageLoadStruct worldMapPageLoadStruct, int page, int level) {

        WorldMapStruct worldMapStruct = worldHandle.getMap();
        int face = worldMapPyramidStruct.toFace(page, level);
        int pageX = worldMapPyramidStruct.toPageX(page, level);
        int pageY = worldMapPyramidStruct.toPageY(page, level);

        worldMapPageLoadStruct.begin(page);
        worldMapPyramidStruct.setStale(page, false);

        executeAsync(threadHandle, () -> {
            try {
                WorldMapPageUtility.fillPage(
                        worldMapStruct, face, level, pageX, pageY, worldMapPageLoadStruct.getTexels());
            } finally {
                worldMapPageLoadStruct.finish();
            }
        });
    }

    private void finishLoad(WorldMapPageLoadStruct worldMapPageLoadStruct) {

        if (!worldMapPageLoadStruct.isLoading() || !worldMapPageLoadStruct.isFilled())
            return;

        int page = worldMapPageLoadStruct.getPage();
        int slot = worldMapPyramidStruct.getSlot(page);

        worldMapPageLoadStruct.end();

        if (slot == EngineSetting.INDEX_NOT_FOUND)
            slot = takeSlot();

        if (slot == EngineSetting.INDEX_NOT_FOUND)
            return;

        layPage(page, slot, worldMapPageLoadStruct.getTexels());
        worldMapPyramidStruct.setStale(page, worldMapPageLoadStruct.isStale());
    }

    private WorldMapPageLoadStruct findFreeLoad() {

        for (int i = 0; i < worldMapPageLoadStructs.length; i++)
            if (!worldMapPageLoadStructs[i].isLoading())
                return worldMapPageLoadStructs[i];

        return null;
    }

    private boolean isLoading(int page) {

        for (int i = 0; i < worldMapPageLoadStructs.length; i++)
            if (worldMapPageLoadStructs[i].isLoading() && worldMapPageLoadStructs[i].getPage() == page)
                return true;

        return false;
    }

    private boolean isAnyLoading() {

        for (int i = 0; i < worldMapPageLoadStructs.length; i++)
            if (worldMapPageLoadStructs[i].isLoading())
                return true;

        return false;
    }

    // Atlas \\

    private int takeSlot() {

        int oldestSlot = EngineSetting.INDEX_NOT_FOUND;
        int oldestFrame = frame - 1;

        for (int slot = 0; slot < slot2Page.length; slot++) {

            if (slot2Page[slot] == EngineSetting.INDEX_NOT_FOUND)
                return slot;

            int wantedFrame = worldMapPyramidStruct.getWantedFrame(slot2Page[slot]);

            if (wantedFrame < oldestFrame) {
                oldestSlot = slot;
                oldestFrame = wantedFrame;
            }
        }

        if (oldestSlot != EngineSetting.INDEX_NOT_FOUND) {

            int page = slot2Page[oldestSlot];

            worldMapPyramidStruct.setSlot(page, EngineSetting.INDEX_NOT_FOUND);
            slot2Page[oldestSlot] = EngineSetting.INDEX_NOT_FOUND;
            refreshTable(page);
        }

        return oldestSlot;
    }

    private void layPage(int page, int slot, ByteBuffer texels) {

        int side = WorldSetting.WORLD_MAP_PAGE_TEXELS;

        textureManager.updateTexture2D(
                atlasTexture,
                slot % WorldEditorSetting.MAP_ATLAS_PAGES_PER_SIDE * side,
                slot / WorldEditorSetting.MAP_ATLAS_PAGES_PER_SIDE * side,
                side,
                side,
                texels);
        slot2Page[slot] = page;
        worldMapPyramidStruct.setSlot(page, slot);
        refreshTable(page);
    }

    // Table \\

    private void refreshTable(int page) {

        int topLevel = worldMapPyramidStruct.toLevel(page);
        int face = worldMapPyramidStruct.toFace(page, topLevel);
        int topPageX = worldMapPyramidStruct.toPageX(page, topLevel);
        int topPageY = worldMapPyramidStruct.toPageY(page, topLevel);

        for (int level = topLevel; level >= 0; level--) {

            int pagesPerSide = worldMapPyramidStruct.getPagesPerSide(level);
            int shift = topLevel - level;
            int toX = Math.min(pagesPerSide, topPageX + 1 << shift);
            int toY = Math.min(pagesPerSide, topPageY + 1 << shift);

            for (int pageY = topPageY << shift; pageY < toY; pageY++)
                for (int pageX = topPageX << shift; pageX < toX; pageX++)
                    writeEntry(level, face, pageX, pageY);
        }

        this.tableChanged = true;
    }

    private void writeEntry(int level, int face, int pageX, int pageY) {

        int slot = worldMapPyramidStruct.getSlot(worldMapPyramidStruct.toPage(level, face, pageX, pageY));
        int entry = toEntry(level, face, pageX, pageY);

        if (slot != EngineSetting.INDEX_NOT_FOUND) {
            tableEntries.put(
                    entry + EngineSetting.RGBA_RED_OFFSET,
                    (byte) (slot % WorldEditorSetting.MAP_ATLAS_PAGES_PER_SIDE));
            tableEntries.put(
                    entry + EngineSetting.RGBA_GREEN_OFFSET,
                    (byte) (slot / WorldEditorSetting.MAP_ATLAS_PAGES_PER_SIDE));
            tableEntries.put(entry + EngineSetting.RGBA_BLUE_OFFSET, (byte) level);
            tableEntries.put(entry + EngineSetting.RGBA_ALPHA_OFFSET, (byte) EngineSetting.PACKED_COLOR_CHANNEL_MASK);
            return;
        }

        if (level == worldMapPyramidStruct.getTopLevel()) {
            tableEntries.putInt(entry, 0);
            return;
        }

        tableEntries.putInt(
                entry,
                tableEntries.getInt(toEntry(
                        level + 1, face, pageX / EngineSetting.HALVES_PER_WHOLE,
                        pageY / EngineSetting.HALVES_PER_WHOLE)));
    }

    private int toEntry(int level, int face, int pageX, int pageY) {
        return ((worldMapPyramidStruct.getTableRow(level) + pageY) * worldMapPyramidStruct.getTableWidth()
                + face * worldMapPyramidStruct.getPagesPerSide(level) + pageX) * EngineSetting.BYTES_PER_PIXEL_RGBA;
    }

    // Edits \\

    void markEdited(WorldHandle editedWorldHandle, ImageRegionStruct imageRegionStruct) {

        if (editedWorldHandle != worldHandle)
            return;

        for (int slot = 0; slot < slot2Page.length; slot++)
            if (slot2Page[slot] != EngineSetting.INDEX_NOT_FOUND && covers(slot2Page[slot], imageRegionStruct))
                worldMapPyramidStruct.setStale(slot2Page[slot], true);

        for (int i = 0; i < worldMapPageLoadStructs.length; i++)
            if (worldMapPageLoadStructs[i].isLoading()
                    && covers(worldMapPageLoadStructs[i].getPage(), imageRegionStruct))
                worldMapPageLoadStructs[i].markStale();
    }

    private boolean covers(int page, ImageRegionStruct imageRegionStruct) {

        int level = worldMapPyramidStruct.toLevel(page);
        long span = (long) WorldSetting.WORLD_MAP_PAGE_TEXELS << level;
        long minX = (long) worldMapPyramidStruct.toFace(page, level) * worldMapPyramidStruct.getFaceTexels()
                + worldMapPyramidStruct.toPageX(page, level) * span;
        long minY = worldMapPyramidStruct.toPageY(page, level) * span;

        return imageRegionStruct.getMinX() < minX + span && imageRegionStruct.getMaxX() >= minX
                && imageRegionStruct.getMinY() < minY + span && imageRegionStruct.getMaxY() >= minY;
    }

    private void markAllStale() {
        for (int slot = 0; slot < slot2Page.length; slot++)
            if (slot2Page[slot] != EngineSetting.INDEX_NOT_FOUND)
                worldMapPyramidStruct.setStale(slot2Page[slot], true);
    }

    // Accessible \\

    int getAtlasTexture() {
        return atlasTexture;
    }

    int getTableTexture() {
        return tableTexture;
    }

    int getTopLevel() {
        return worldMapPyramidStruct.getTopLevel();
    }

    boolean isShowing(WorldHandle shownWorldHandle) {
        return worldHandle == shownWorldHandle;
    }
}

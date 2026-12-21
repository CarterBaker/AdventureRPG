package application.bootstrap.mappipeline.mapmanager;

import java.nio.ByteBuffer;

import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.mappipeline.map.MapDrawStruct;
import application.bootstrap.mappipeline.map.MapMarkerStruct;
import application.bootstrap.mappipeline.map.MapTileInstance;
import application.bootstrap.mappipeline.map.MapViewStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeCapStruct;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

public class MapManager extends ManagerPackage {

    /*
     * Owns the world map: a pyramid of tiles generated on the fly and shared
     * by every view that shows the world from above. Level zero covers the
     * world in a few tiles, every level below splits each tile into four, and
     * the finest shows one block per texel, one macro tile per tile.
     * resolveView() picks the level whose texels best match a view's zoom,
     * asks for the tiles it shows, and stands a coarser tile already drawn in
     * for any tile still generating, so detail sharpens in place as tiles
     * arrive. Tiles generate on the WorldMap pool, upload under a per-frame
     * budget, have the real chunks under them drawn in once a view shows them
     * at the finest level, and are recycled with their textures once no view
     * has shown them for longest; the level zero tiles are always kept, so the
     * whole world shows at once. Tile indices wrap with the world. Live edits
     * mark the tiles they reach stale — an edited region of the world image,
     * or every tile once a biome is rebuilt — and a stale tile keeps showing
     * until its fresh pixels upload, so edits sharpen in place. Views may also
     * show the shared day and night and weather overlays MapOverlayBranch
     * keeps over their tiles, and any map can ask where the players stand.
     * The editor may hand over one preview layout, drawn on every tile it
     * reaches as if it stood but never laid into the world; changing it marks
     * the tiles under the old and the new one stale.
     * On a globe the pyramid stands on the block cube's six faces, level
     * zero a face to a tile, so every tile is a square of one face; a view
     * refines each face's tiles until a texel shows no wider than a pixel,
     * keeping only those the camera sees above the horizon and inside the
     * window, and hands each over with the window rectangle it shows in and
     * its square of its face, which the globe's shader keeps it to. Edits
     * reach the tiles within the cap of the globe they touch.
     */

    // Internal
    private TextureManager textureManager;
    private BiomeManager biomeManager;
    private MapGenerationBranch mapGenerationBranch;
    private MapChunkBranch mapChunkBranch;
    private MapOverlayBranch mapOverlayBranch;
    private MapMarkerBranch mapMarkerBranch;

    // World
    private WorldHandle worldHandle;
    private long worldWidthBlocks;
    private long worldHeightBlocks;
    private int maxLevel;

    // Globe
    private boolean globe;
    private long spanWidthBlocks;
    private long spanHeightBlocks;
    private double radiusBlocks;

    // Palette
    private Long2ObjectOpenHashMap<MapTileInstance> key2MapTile;
    private ObjectArrayList<MapTileInstance> tilePool;
    private ObjectArrayList<MapTileInstance> retiredTiles;
    private ObjectArrayList<MapTileInstance> shownFinestTiles;
    private long frame;

    // Live Edits
    private int shownBiomeRevision;

    // Preview
    private volatile WorldHandle previewWorldHandle;
    private volatile LayoutPlanStruct previewLayoutPlanStruct;

    // Scratch
    private ByteBuffer uploadBuffer;

    // Drawable
    private int drawableTexture;
    private float drawableU0;
    private float drawableV0;
    private float drawableU1;
    private float drawableV1;

    // Globe Scratch
    private Vector3Double globeDirection;
    private GlobeCapStruct editGlobeCapStruct;

    // Internal \\

    @Override
    protected void create() {

        // Globe Scratch
        this.globeDirection = new Vector3Double();
        this.editGlobeCapStruct = new GlobeCapStruct();

        // Internal
        this.mapGenerationBranch = create(MapGenerationBranch.class);
        this.mapChunkBranch = create(MapChunkBranch.class);
        this.mapOverlayBranch = create(MapOverlayBranch.class);
        this.mapMarkerBranch = create(MapMarkerBranch.class);

        // Palette
        this.key2MapTile = new Long2ObjectOpenHashMap<>();
        this.tilePool = new ObjectArrayList<>();
        this.retiredTiles = new ObjectArrayList<>();
        this.shownFinestTiles = new ObjectArrayList<>();

        // Scratch
        this.uploadBuffer = BufferUtility.newByteBuffer(
                MapSetting.MAP_TILE_TEXELS * MapSetting.MAP_TILE_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT);
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.biomeManager = get(BiomeManager.class);
    }

    @Override
    protected void dispose() {

        retireAllTiles();

        for (int i = 0; i < tilePool.size(); i++)
            textureManager.deleteTexture2D(tilePool.get(i).getTexture());

        for (int i = 0; i < retiredTiles.size(); i++)
            textureManager.deleteTexture2D(retiredTiles.get(i).getTexture());

        tilePool.clear();
        retiredTiles.clear();
    }

    // Update \\

    @Override
    protected void update() {

        frame++;
        recycleRetiredTiles();
        syncBiomeRevision();

        if (worldHandle == null)
            return;

        uploadGeneratedTiles();
        refreshShownChunks();
        evictStaleTiles();
        mapOverlayBranch.update(worldHandle, frame);
    }

    // World \\

    private void resolveWorld(WorldHandle nextWorldHandle) {

        if (nextWorldHandle == worldHandle)
            return;

        retireAllTiles();

        this.worldHandle = nextWorldHandle;
        this.worldWidthBlocks = nextWorldHandle.getWorldScale().x;
        this.worldHeightBlocks = nextWorldHandle.getWorldScale().y;
        this.globe = nextWorldHandle.isGlobe();
        this.spanWidthBlocks = globe ? GlobeUtility.getFaceBlocks(nextWorldHandle) : worldWidthBlocks;
        this.spanHeightBlocks = globe ? GlobeUtility.getFaceBlocks(nextWorldHandle) : worldHeightBlocks;
        this.radiusBlocks = globe ? GlobeUtility.getRadiusBlocks(nextWorldHandle) : 0.0;

        long finestTileBlocks = WorldSetting.MACRO_TILE_SIZE_BLOCKS;

        if (spanWidthBlocks % finestTileBlocks != 0 || spanHeightBlocks % finestTileBlocks != 0)
            throwException("World \"" + nextWorldHandle.getWorldName() + "\" spans " + spanWidthBlocks + "x"
                    + spanHeightBlocks + " blocks " + (globe ? "a face" : "") + ", which the map's finest tile ("
                    + finestTileBlocks + " blocks) does not divide.");

        int levels = 0;

        while (levels + 1 < MapSetting.MAP_MAX_LEVELS
                && spanWidthBlocks % (finestTileBlocks << (levels + 1)) == 0
                && spanHeightBlocks % (finestTileBlocks << (levels + 1)) == 0)
            levels++;

        this.maxLevel = levels;
    }

    private long getTileBlocks(int level) {
        return (long) WorldSetting.MACRO_TILE_SIZE_BLOCKS << (maxLevel - level);
    }

    private int getTilesAcrossX(int level) {
        return (int) (spanWidthBlocks / getTileBlocks(level));
    }

    private int getTilesAcrossZ(int level) {
        return (int) (spanHeightBlocks / getTileBlocks(level));
    }

    private int getFaceOriginTile(int face, int level) {
        return globe ? (int) (GlobeUtility.faceOriginX(face, (int) spanWidthBlocks) / getTileBlocks(level)) : 0;
    }

    private int getSpanCount() {
        return globe ? WorldSetting.GLOBE_FACE_COUNT : 1;
    }

    private int selectLevel(double blocksPerPixel) {

        for (int level = 0; level < maxLevel; level++)
            if (getTileBlocks(level) / (double) MapSetting.MAP_TILE_TEXELS <= blocksPerPixel)
                return level;

        return maxLevel;
    }

    private long toKey(int level, int tileX, int tileZ) {
        return ((long) level << MapSetting.MAP_TILE_KEY_LEVEL_SHIFT)
                | (((long) tileX & MapSetting.MAP_TILE_KEY_AXIS_MASK) << MapSetting.MAP_TILE_KEY_X_SHIFT)
                | ((long) tileZ & MapSetting.MAP_TILE_KEY_AXIS_MASK);
    }

    // View \\

    public void resolveView(MapViewStruct mapViewStruct) {

        resolveWorld(mapViewStruct.getWorldHandle());

        if (globe) {
            resolveGlobeView(mapViewStruct);
            return;
        }

        int level = selectLevel(mapViewStruct.getBlocksPerPixel());
        long tileBlocks = getTileBlocks(level);

        mapViewStruct.beginDraws(level);
        requestBaseTiles();
        requestOverlays(mapViewStruct);

        long firstX = (long) Math.floor(mapViewStruct.screenToWorldX(0f) / tileBlocks);
        long lastX = (long) Math.floor(mapViewStruct.screenToWorldX(mapViewStruct.getWidth()) / tileBlocks);
        long firstZ = (long) Math.floor(mapViewStruct.screenToWorldZ(mapViewStruct.getHeight()) / tileBlocks);
        long lastZ = (long) Math.floor(mapViewStruct.screenToWorldZ(0f) / tileBlocks);

        for (long tileZ = firstZ; tileZ <= lastZ; tileZ++)
            for (long tileX = firstX; tileX <= lastX; tileX++)
                resolveViewTile(mapViewStruct, level, tileX, tileZ, tileBlocks);
    }

    private void resolveViewTile(MapViewStruct mapViewStruct, int level, long tileX, long tileZ, long tileBlocks) {

        int wrappedX = (int) Math.floorMod(tileX, (long) getTilesAcrossX(level));
        int wrappedZ = (int) Math.floorMod(tileZ, (long) getTilesAcrossZ(level));

        if (!resolveDrawable(level, wrappedX, wrappedZ))
            return;

        MapDrawStruct mapDrawStruct = mapViewStruct.nextDraw();

        mapDrawStruct.set(
                drawableTexture,
                mapViewStruct.worldToScreenX((double) tileX * tileBlocks),
                mapViewStruct.worldToScreenY((double) (tileZ + 1) * tileBlocks),
                mapViewStruct.worldToScreenX((double) (tileX + 1) * tileBlocks),
                mapViewStruct.worldToScreenY((double) tileZ * tileBlocks));
        mapDrawStruct.setRegion(drawableU0, drawableV0, drawableU1, drawableV1);
        setWorldRegion(mapDrawStruct, tileX, tileZ, tileBlocks);
    }

    private boolean resolveDrawable(int level, int tileX, int tileZ) {

        MapTileInstance mapTileInstance = acquireTile(level, tileX, tileZ);

        if (mapTileInstance.isUploaded()) {

            setDrawable(mapTileInstance.getTexture(), 0f, 0f, 1f, 1f);

            if (level == maxLevel && mapTileInstance.markShownFinest(frame))
                shownFinestTiles.add(mapTileInstance);

            return true;
        }

        for (int ancestorLevel = level - 1; ancestorLevel >= 0; ancestorLevel--) {

            int depth = level - ancestorLevel;
            MapTileInstance ancestorMapTileInstance =
                    key2MapTile.get(toKey(ancestorLevel, tileX >> depth, tileZ >> depth));

            if (ancestorMapTileInstance == null || !ancestorMapTileInstance.isUploaded())
                continue;

            ancestorMapTileInstance.touch(frame);

            float span = 1 << depth;
            float u0 = (tileX - ((tileX >> depth) << depth)) / span;
            float v0 = (tileZ - ((tileZ >> depth) << depth)) / span;

            setDrawable(ancestorMapTileInstance.getTexture(), u0, v0, u0 + 1f / span, v0 + 1f / span);
            return true;
        }

        return false;
    }

    private void setDrawable(int texture, float u0, float v0, float u1, float v1) {

        this.drawableTexture = texture;
        this.drawableU0 = u0;
        this.drawableV0 = v0;
        this.drawableU1 = u1;
        this.drawableV1 = v1;
    }

    // Globe View \\

    private void resolveGlobeView(MapViewStruct mapViewStruct) {

        mapViewStruct.beginDraws(0);
        requestBaseTiles();
        requestOverlays(mapViewStruct);

        for (int face = 0; face < WorldSetting.GLOBE_FACE_COUNT; face++)
            for (int tileZ = 0; tileZ < getTilesAcrossZ(0); tileZ++)
                for (int tileX = 0; tileX < getTilesAcrossX(0); tileX++)
                    refineGlobeTile(mapViewStruct, face, 0, getFaceOriginTile(face, 0) + tileX, tileZ);
    }

    private void refineGlobeTile(MapViewStruct mapViewStruct, int face, int level, int tileX, int tileZ) {

        long tileBlocks = getTileBlocks(level);
        GlobeViewStruct globeViewStruct = mapViewStruct.getGlobeView();
        Vector3 camera = globeViewStruct.getPosition();
        double cameraDistance = globeViewStruct.getCameraDistance();

        GlobeUtility.resolveDirection(worldHandle, (tileX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * tileBlocks,
                (tileZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * tileBlocks,
                globeDirection);

        double reach = tileBlocks * MapSetting.MAP_GLOBE_TILE_REACH / radiusBlocks;
        double towardCamera = (globeDirection.x * camera.x + globeDirection.y * camera.y
                + globeDirection.z * camera.z) / cameraDistance;
        double horizon = Math.acos(Math.min(1.0, 1.0 / cameraDistance));

        if (Math.acos(Math.max(-1.0, Math.min(1.0, towardCamera))) - reach > horizon)
            return;

        double distance = globeViewStruct.distanceTo(globeDirection.x, globeDirection.y, globeDirection.z);
        double nearest = Math.max(distance - reach, EngineSetting.DIVISION_EPSILON);
        double shownPixels = tileBlocks / radiusBlocks
                / globeViewStruct.resolveSpanPerPixel(nearest, mapViewStruct.getHeight());

        if (isOffWindow(globeViewStruct, distance, reach))
            return;

        if (level < maxLevel && shownPixels > MapSetting.MAP_TILE_TEXELS) {

            for (int childZ = 0; childZ < MapSetting.MAP_TILE_CHILDREN_PER_AXIS; childZ++)
                for (int childX = 0; childX < MapSetting.MAP_TILE_CHILDREN_PER_AXIS; childX++)
                    refineGlobeTile(mapViewStruct, face, level + 1,
                            tileX * MapSetting.MAP_TILE_CHILDREN_PER_AXIS + childX,
                            tileZ * MapSetting.MAP_TILE_CHILDREN_PER_AXIS + childZ);

            return;
        }

        drawGlobeTile(mapViewStruct, face, level, tileX, tileZ, tileBlocks);
    }

    private boolean isOffWindow(GlobeViewStruct globeViewStruct, double distance, double reach) {

        if (distance <= reach)
            return false;

        Vector3 camera = globeViewStruct.getPosition();
        Vector3 forward = globeViewStruct.getForward();
        Vector3 right = globeViewStruct.getRight();
        Vector3 up = globeViewStruct.getUp();
        double along = ((globeDirection.x - camera.x) * forward.x + (globeDirection.y - camera.y) * forward.y
                + (globeDirection.z - camera.z) * forward.z) / distance;
        double fromAxis = Math.acos(Math.max(-1.0, Math.min(1.0, along)));
        double spanned = Math.asin(reach / distance);
        double viewReach = Math.atan(Math.sqrt(right.x * right.x + right.y * right.y + right.z * right.z
                + up.x * up.x + up.y * up.y + up.z * up.z));

        return fromAxis - spanned > viewReach;
    }

    private void drawGlobeTile(
            MapViewStruct mapViewStruct,
            int face,
            int level,
            int tileX,
            int tileZ,
            long tileBlocks) {

        if (!resolveDrawable(level, tileX, tileZ))
            return;

        GlobeViewStruct globeViewStruct = mapViewStruct.getGlobeView();
        float left = Float.MAX_VALUE;
        float bottom = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float top = -Float.MAX_VALUE;
        boolean behind = false;
        int steps = MapSetting.MAP_GLOBE_TILE_BOUND_STEPS;

        for (int stepZ = 0; stepZ <= steps && !behind; stepZ++) {
            for (int stepX = 0; stepX <= steps && !behind; stepX++) {

                GlobeUtility.resolveDirection(
                        worldHandle,
                        (tileX + stepX / (double) steps) * tileBlocks,
                        (tileZ + stepZ / (double) steps) * tileBlocks,
                        globeDirection);

                behind = !globeViewStruct.project(
                        globeDirection.x, globeDirection.y, globeDirection.z, mapViewStruct.getWidth(),
                        mapViewStruct.getHeight());
                left = Math.min(left, globeViewStruct.getProjectedX());
                bottom = Math.min(bottom, globeViewStruct.getProjectedY());
                right = Math.max(right, globeViewStruct.getProjectedX());
                top = Math.max(top, globeViewStruct.getProjectedY());
            }
        }

        float bow = Math.max(right - left, top - bottom) * MapSetting.MAP_GLOBE_TILE_BOW_SHARE
                + MapSetting.MAP_GLOBE_TILE_BOW_PIXELS;

        left = behind ? 0f : Math.max(0f, left - bow);
        bottom = behind ? 0f : Math.max(0f, bottom - bow);
        right = behind ? mapViewStruct.getWidth() : Math.min(mapViewStruct.getWidth(), right + bow);
        top = behind ? mapViewStruct.getHeight() : Math.min(mapViewStruct.getHeight(), top + bow);

        if (right <= left || top <= bottom)
            return;

        long faceOrigin = GlobeUtility.faceOriginX(face, (int) spanWidthBlocks);
        MapDrawStruct mapDrawStruct = mapViewStruct.nextDraw();

        mapDrawStruct.set(drawableTexture, left, bottom, right, top);
        mapDrawStruct.setRegion(drawableU0, drawableV0, drawableU1, drawableV1);
        mapDrawStruct.setFace(face);
        mapDrawStruct.setWorldRegion(
                (float) ((tileX * tileBlocks - faceOrigin) / (double) spanWidthBlocks),
                (float) (tileZ * tileBlocks / (double) spanHeightBlocks),
                (float) (((tileX + 1) * tileBlocks - faceOrigin) / (double) spanWidthBlocks),
                (float) ((tileZ + 1) * tileBlocks / (double) spanHeightBlocks));
    }

    private void setWorldRegion(MapDrawStruct mapDrawStruct, long tileX, long tileZ, long tileBlocks) {
        mapDrawStruct.setWorldRegion(
                (float) ((double) tileX * tileBlocks / worldWidthBlocks),
                (float) ((double) tileZ * tileBlocks / worldHeightBlocks),
                (float) ((double) (tileX + 1) * tileBlocks / worldWidthBlocks),
                (float) ((double) (tileZ + 1) * tileBlocks / worldHeightBlocks));
    }

    // Overlays \\

    private void requestOverlays(MapViewStruct mapViewStruct) {

        if (mapViewStruct.isShowingDayNight())
            mapOverlayBranch.requestDayNight(frame);

        if (mapViewStruct.isShowingWeather())
            mapOverlayBranch.requestWeather(frame);
    }

    // Markers \\

    public int resolveMarkers(WorldHandle markerWorldHandle, ObjectArrayList<MapMarkerStruct> markers) {
        return mapMarkerBranch.resolveMarkers(markerWorldHandle, markers);
    }

    public void resolveMarker(GridInstance gridInstance, MapMarkerStruct mapMarkerStruct) {
        mapMarkerBranch.resolveMarker(gridInstance, mapMarkerStruct);
    }

    // Live Edits \\

    public void invalidateWorldPixels(
            WorldHandle editedWorldHandle,
            int minPixelX,
            int minPixelZ,
            int maxPixelX,
            int maxPixelZ) {

        if (editedWorldHandle != worldHandle)
            return;

        double pixelBlocks = EngineSetting.CHUNKS_PER_PIXEL * (double) EngineSetting.CHUNK_SIZE;
        int margin = WorldSetting.MAP_EDIT_MARGIN_PIXELS;

        if (globe) {
            invalidateGlobePixels(minPixelX, minPixelZ, maxPixelX, maxPixelZ, margin * pixelBlocks / radiusBlocks);
            return;
        }

        invalidateWorldBlocks(
                (minPixelX - margin) * pixelBlocks,
                (minPixelZ - margin) * pixelBlocks,
                (maxPixelX + 1 + margin) * pixelBlocks,
                (maxPixelZ + 1 + margin) * pixelBlocks);
    }

    private void invalidateWorldBlocks(double minBlockX, double minBlockZ, double maxBlockX, double maxBlockZ) {
        for (MapTileInstance mapTileInstance : key2MapTile.values()) {

            long tileBlocks = getTileBlocks(mapTileInstance.getLevel());
            double reach = mapGenerationBranch.resolveSpacing(tileBlocks);
            double tileMinX = (double) mapTileInstance.getTileX() * tileBlocks - reach;
            double tileMinZ = (double) mapTileInstance.getTileZ() * tileBlocks - reach;

            if (overlapsWrapped(tileMinX, tileMinX + tileBlocks + reach * EngineSetting.HALVES_PER_WHOLE, minBlockX,
                    maxBlockX, worldWidthBlocks)
                    && overlapsWrapped(
                            tileMinZ, tileMinZ + tileBlocks
                            + reach * EngineSetting.HALVES_PER_WHOLE, minBlockZ, maxBlockZ, worldHeightBlocks))
                mapTileInstance.markStale();
        }
    }

    private void invalidateGlobePixels(int minPixelX, int minPixelZ, int maxPixelX, int maxPixelZ, double margin) {

        editGlobeCapStruct.clear();
        editGlobeCapStruct.includeImagePixels(worldHandle, minPixelX, minPixelZ, maxPixelX, maxPixelZ, margin);

        for (MapTileInstance mapTileInstance : key2MapTile.values()) {

            long tileBlocks = getTileBlocks(mapTileInstance.getLevel());

            GlobeUtility.resolveDirection(
                    worldHandle, (mapTileInstance.getTileX() + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                    * tileBlocks, (mapTileInstance.getTileZ() + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * tileBlocks,
                    globeDirection);

            if (editGlobeCapStruct.reaches(globeDirection.x, globeDirection.y, globeDirection.z,
                    tileBlocks * MapSetting.MAP_GLOBE_TILE_REACH / radiusBlocks))
                mapTileInstance.markStale();
        }
    }

    // Preview \\

    public void setPreviewLayout(WorldHandle worldHandle, LayoutPlanStruct layoutPlanStruct) {

        invalidatePreview();

        this.previewLayoutPlanStruct = null;
        this.previewWorldHandle = worldHandle;
        this.previewLayoutPlanStruct = layoutPlanStruct;

        invalidatePreview();
    }

    private void invalidatePreview() {

        LayoutPlanStruct layoutPlanStruct = previewLayoutPlanStruct;

        if (layoutPlanStruct == null || previewWorldHandle != worldHandle)
            return;

        invalidateWorldBlocks(layoutPlanStruct.getMinX(), layoutPlanStruct.getMinZ(), layoutPlanStruct.getMaxX(),
                layoutPlanStruct.getMaxZ());
    }

    // Worker
    LayoutPlanStruct getPreviewLayout(WorldHandle tileWorldHandle) {

        LayoutPlanStruct layoutPlanStruct = previewLayoutPlanStruct;

        return layoutPlanStruct != null && previewWorldHandle == tileWorldHandle ? layoutPlanStruct : null;
    }

    private void syncBiomeRevision() {

        int biomeRevision = biomeManager.getRevision();

        if (biomeRevision == shownBiomeRevision)
            return;

        this.shownBiomeRevision = biomeRevision;

        for (MapTileInstance mapTileInstance : key2MapTile.values())
            mapTileInstance.markStale();
    }

    private boolean overlapsWrapped(double min, double max, double regionMin, double regionMax, double period) {

        if (globe)
            return min < regionMax && regionMin < max;

        if (regionMax - regionMin >= period)
            return true;

        double shift = Math.floor(regionMin / period) * period;
        double wrappedMin = regionMin - shift;
        double wrappedMax = regionMax - shift;

        for (int copy = -1; copy <= 1; copy++)
            if (min < wrappedMax + copy * period && wrappedMin + copy * period < max)
                return true;

        return false;
    }

    // Tiles \\

    private void requestBaseTiles() {
        for (int span = 0; span < getSpanCount(); span++)
            for (int tileZ = 0; tileZ < getTilesAcrossZ(0); tileZ++)
                for (int tileX = 0; tileX < getTilesAcrossX(0); tileX++)
                    acquireTile(0, getFaceOriginTile(span, 0) + tileX, tileZ);
    }

    private MapTileInstance acquireTile(int level, int tileX, int tileZ) {

        long key = toKey(level, tileX, tileZ);
        MapTileInstance mapTileInstance = key2MapTile.get(key);

        if (mapTileInstance == null) {
            mapTileInstance = obtainPooledTile();
            mapTileInstance.constructor(level, tileX, tileZ, key, mapTileInstance.getTexture());
            key2MapTile.put(key, mapTileInstance);
        }

        mapTileInstance.touch(frame);

        if (!mapTileInstance.isRequested() && mapGenerationBranch.hasCapacity())
            mapGenerationBranch.generateTile(mapTileInstance, worldHandle, getTileBlocks(level));

        return mapTileInstance;
    }

    private MapTileInstance obtainPooledTile() {

        if (!tilePool.isEmpty())
            return tilePool.pop();

        MapTileInstance mapTileInstance = create(MapTileInstance.class);
        int texture = textureManager.createTexture2D(
                MapSetting.MAP_TILE_TEXELS,
                MapSetting.MAP_TILE_TEXELS,
                EngineSetting.GL_CLAMP_TO_EDGE,
                EngineSetting.GL_NEAREST);

        mapTileInstance.constructor(0, 0, 0, 0L, texture);

        return mapTileInstance;
    }

    // Upload \\

    private void uploadGeneratedTiles() {

        int uploads = 0;
        ObjectIterator<Long2ObjectMap.Entry<MapTileInstance>> iterator = key2MapTile.long2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext() && uploads < MapSetting.MAP_TILE_UPLOADS_PER_FRAME) {

            MapTileInstance mapTileInstance = iterator.next().getValue();

            if (!mapTileInstance.isAwaitingUpload())
                continue;

            uploadBuffer.clear();
            uploadBuffer.put(mapTileInstance.getPixels());
            textureManager.updateTexture2D(
                    mapTileInstance.getTexture(), 0, 0, MapSetting.MAP_TILE_TEXELS, MapSetting.MAP_TILE_TEXELS,
                    uploadBuffer);

            mapTileInstance.markUploaded();
            uploads++;
        }
    }

    // Chunks \\

    private void refreshShownChunks() {

        int budget = MapSetting.MAP_CHUNKS_PER_FRAME;

        for (int i = 0; i < shownFinestTiles.size() && budget > 0; i++)
            budget = mapChunkBranch.refreshTile(shownFinestTiles.get(i), worldHandle, budget);

        shownFinestTiles.clear();
    }

    // Eviction \\

    private void evictStaleTiles() {
        while (key2MapTile.size() > MapSetting.MAP_TILE_CACHE_MAX) {

            MapTileInstance stalestMapTileInstance = null;

            for (MapTileInstance mapTileInstance : key2MapTile.values()) {

                if (mapTileInstance.getLevel() == 0 || mapTileInstance.isGenerating()
                        || mapTileInstance.getLastUsedFrame() >= frame - 1)
                    continue;

                if (stalestMapTileInstance == null
                        || mapTileInstance.getLastUsedFrame() < stalestMapTileInstance.getLastUsedFrame())
                    stalestMapTileInstance = mapTileInstance;
            }

            if (stalestMapTileInstance == null)
                return;

            key2MapTile.remove(stalestMapTileInstance.getKey());
            tilePool.push(stalestMapTileInstance);
        }
    }

    private void retireAllTiles() {

        for (MapTileInstance mapTileInstance : key2MapTile.values()) {

            if (mapTileInstance.isGenerating())
                retiredTiles.add(mapTileInstance);
            else
                tilePool.push(mapTileInstance);
        }

        key2MapTile.clear();
        shownFinestTiles.clear();
    }

    private void recycleRetiredTiles() {
        for (int i = retiredTiles.size() - 1; i >= 0; i--) {

            MapTileInstance mapTileInstance = retiredTiles.get(i);

            if (!mapTileInstance.isAwaitingUpload())
                continue;

            mapTileInstance.markUploaded();
            tilePool.push(mapTileInstance);
            retiredTiles.remove(i);
        }
    }

    // Accessible \\

    public boolean hasDayNightOverlay() {
        return mapOverlayBranch.isDaylightReady();
    }

    public boolean hasWeatherOverlay() {
        return mapOverlayBranch.isWeatherReady();
    }

    public int getDaylightTexture() {
        return mapOverlayBranch.getDaylightTexture();
    }

    public int getWeatherTexture() {
        return mapOverlayBranch.getWeatherTexture();
    }

    public float getWeatherOffsetU() {
        return mapOverlayBranch.getWeatherOffsetU();
    }

    public float getWeatherOffsetV() {
        return mapOverlayBranch.getWeatherOffsetV();
    }
}

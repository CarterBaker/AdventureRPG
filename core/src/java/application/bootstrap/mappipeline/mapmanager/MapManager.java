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
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

public class MapManager extends ManagerPackage {

    /*
     * Owns the world map: a pyramid of tiles generated on the fly and shared by every view that shows the world from
     * above. The finest level shows one block per texel, one macro tile per tile, every level above joins four tiles
     * into one, and level zero is the first whose tile covers the world's shorter side, whatever the world's size: a
     * tile past the edge hangs over it, and only its part inside is drawn, so a world of any size stands whole in a few
     * tiles. resolveView() picks the level whose texels best match a view's zoom, asks for the tiles it shows, and
     * stands a coarser tile already drawn in for any tile still generating, so detail sharpens in place as tiles
     * arrive. Tiles generate on the WorldMap pool, upload under a per-frame budget, have the real chunks under them
     * drawn in once a view shows them at the finest level, and are recycled with their textures once no view has shown
     * them for longest; the level zero tiles are always kept, so the whole world shows at once. Tile indices wrap with
     * the world. Live edits mark the tiles they reach stale — an edited region of the world image, or every tile once a
     * biome is rebuilt — and a stale tile keeps showing until its fresh pixels upload, so edits sharpen in place. Views
     * may also show the shared day and night and weather overlays MapOverlayBranch keeps over their tiles, and any map
     * can ask where the players stand. The editor may hand over one preview layout, drawn on every tile it reaches as
     * if it stood but never laid into the world; changing it marks the tiles under the old and the new one stale. On a
     * globe the pyramid stands on the block cube's six faces, level zero a face to a tile, so every tile is a square of
     * one face; a view refines each face's tiles until a texel shows no wider than a pixel, keeping only those the
     * camera sees above the horizon and inside the window, and hands each over with the window rectangle it shows in
     * and its square of its face, which the globe's shader keeps it to. Edits reach the tiles within the cap of the
     * globe they touch.
     */

    // Internal
    private TextureManager textureManager;
    private BiomeManager biomeManager;
    private MapGenerationBranch mapGenerationBranch;
    private MapChunkBranch mapChunkBranch;
    private MapDaylightBranch mapDaylightBranch;
    private MapWeatherBranch mapWeatherBranch;
    private MapKingdomBranch mapKingdomBranch;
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
        this.mapDaylightBranch = create(MapDaylightBranch.class);
        this.mapWeatherBranch = create(MapWeatherBranch.class);
        this.mapKingdomBranch = create(MapKingdomBranch.class);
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
        mapDaylightBranch.update(worldHandle, frame);
        mapWeatherBranch.update(worldHandle, frame);
        mapKingdomBranch.update(worldHandle, frame);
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

        long shorterSpanBlocks = Math.min(spanWidthBlocks, spanHeightBlocks);
        int levels = 0;

        while (levels + 1 < MapSetting.MAP_MAX_LEVELS
                && (long) WorldSetting.MACRO_TILE_SIZE_BLOCKS << levels < shorterSpanBlocks)
            levels++;

        this.maxLevel = levels;
    }

    private long getTileBlocks(int level) {
        return (long) WorldSetting.MACRO_TILE_SIZE_BLOCKS << (maxLevel - level);
    }

    private int getTilesAcrossX(int level) {
        return (int) Math.ceilDiv(spanWidthBlocks, getTileBlocks(level));
    }

    private int getTilesAcrossZ(int level) {
        return (int) Math.ceilDiv(spanHeightBlocks, getTileBlocks(level));
    }

    private long getSpanMinBlockX(int span) {
        return globe ? GlobeUtility.faceOriginX(span, (int) spanWidthBlocks) : 0L;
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

    private long toKey(int span, int level, int tileX, int tileZ) {
        return ((long) level << MapSetting.MAP_TILE_KEY_LEVEL_SHIFT)
                | ((long) span << MapSetting.MAP_TILE_KEY_SPAN_SHIFT)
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

        double minX = mapViewStruct.screenToWorldX(0f);
        double maxX = mapViewStruct.screenToWorldX(mapViewStruct.getWidth());
        double minZ = mapViewStruct.screenToWorldZ(mapViewStruct.getHeight());
        double maxZ = mapViewStruct.screenToWorldZ(0f);

        for (long copyZ = (long) Math.floor(minZ / spanHeightBlocks); copyZ * spanHeightBlocks <= maxZ; copyZ++)
            for (long copyX = (long) Math.floor(minX / spanWidthBlocks); copyX * spanWidthBlocks <= maxX; copyX++)
                resolveViewCopy(
                        mapViewStruct, level, tileBlocks, copyX * spanWidthBlocks, copyZ * spanHeightBlocks, minX, minZ,
                        maxX, maxZ);
    }

    private void resolveViewCopy(
            MapViewStruct mapViewStruct,
            int level,
            long tileBlocks,
            long copyBlockX,
            long copyBlockZ,
            double minX,
            double minZ,
            double maxX,
            double maxZ) {

        int firstX = (int) Math.max(0.0, Math.floor((minX - copyBlockX) / tileBlocks));
        int firstZ = (int) Math.max(0.0, Math.floor((minZ - copyBlockZ) / tileBlocks));
        int lastX = (int) Math.min(getTilesAcrossX(level) - 1, Math.floor((maxX - copyBlockX) / tileBlocks));
        int lastZ = (int) Math.min(getTilesAcrossZ(level) - 1, Math.floor((maxZ - copyBlockZ) / tileBlocks));

        for (int tileZ = firstZ; tileZ <= lastZ; tileZ++)
            for (int tileX = firstX; tileX <= lastX; tileX++)
                resolveViewTile(mapViewStruct, level, tileX, tileZ, tileBlocks, copyBlockX, copyBlockZ);
    }

    private void resolveViewTile(
            MapViewStruct mapViewStruct,
            int level,
            int tileX,
            int tileZ,
            long tileBlocks,
            long copyBlockX,
            long copyBlockZ) {

        if (!resolveDrawable(0, level, tileX, tileZ))
            return;

        long blocksX = Math.min(tileBlocks, spanWidthBlocks - tileX * tileBlocks);
        long blocksZ = Math.min(tileBlocks, spanHeightBlocks - tileZ * tileBlocks);
        double minX = copyBlockX + tileX * tileBlocks;
        double minZ = copyBlockZ + tileZ * tileBlocks;
        MapDrawStruct mapDrawStruct = mapViewStruct.nextDraw();

        mapDrawStruct.set(
                drawableTexture,
                mapViewStruct.worldToScreenX(minX),
                mapViewStruct.worldToScreenY(minZ + blocksZ),
                mapViewStruct.worldToScreenX(minX + blocksX),
                mapViewStruct.worldToScreenY(minZ));
        setRegion(mapDrawStruct, blocksX / (float) tileBlocks, blocksZ / (float) tileBlocks);
        mapDrawStruct.setWorldRegion(
                (float) (minX / worldWidthBlocks),
                (float) (minZ / worldHeightBlocks),
                (float) ((minX + blocksX) / worldWidthBlocks),
                (float) ((minZ + blocksZ) / worldHeightBlocks));
    }

    private void setRegion(MapDrawStruct mapDrawStruct, float shareX, float shareZ) {
        mapDrawStruct.setRegion(
                drawableU0, drawableV0, drawableU0 + (drawableU1 - drawableU0) * shareX,
                drawableV0 + (drawableV1 - drawableV0) * shareZ);
    }

    private boolean resolveDrawable(int span, int level, int tileX, int tileZ) {

        MapTileInstance mapTileInstance = acquireTile(span, level, tileX, tileZ);

        if (mapTileInstance.isUploaded()) {

            setDrawable(mapTileInstance.getTexture(), 0f, 0f, 1f, 1f);

            if (level == maxLevel && mapTileInstance.markShownFinest(frame))
                shownFinestTiles.add(mapTileInstance);

            return true;
        }

        for (int ancestorLevel = level - 1; ancestorLevel >= 0; ancestorLevel--) {

            int depth = level - ancestorLevel;
            MapTileInstance ancestorMapTileInstance =
                    key2MapTile.get(toKey(span, ancestorLevel, tileX >> depth, tileZ >> depth));

            if (ancestorMapTileInstance == null || !ancestorMapTileInstance.isUploaded())
                continue;

            ancestorMapTileInstance.touch(frame);

            float share = 1f / (1 << depth);
            float u0 = (tileX - ((tileX >> depth) << depth)) * share;
            float v0 = (tileZ - ((tileZ >> depth) << depth)) * share;

            setDrawable(ancestorMapTileInstance.getTexture(), u0, v0, u0 + share, v0 + share);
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
                    refineGlobeTile(mapViewStruct, face, 0, tileX, tileZ);
    }

    private void refineGlobeTile(MapViewStruct mapViewStruct, int face, int level, int tileX, int tileZ) {

        long tileBlocks = getTileBlocks(level);
        long blocksX = Math.min(tileBlocks, spanWidthBlocks - tileX * tileBlocks);
        long blocksZ = Math.min(tileBlocks, spanHeightBlocks - tileZ * tileBlocks);

        if (blocksX <= 0 || blocksZ <= 0)
            return;

        GlobeViewStruct globeViewStruct = mapViewStruct.getGlobeView();
        Vector3 camera = globeViewStruct.getPosition();
        double cameraDistance = globeViewStruct.getCameraDistance();

        GlobeUtility.resolveDirection(
                worldHandle,
                getSpanMinBlockX(face) + tileX * tileBlocks + blocksX * EngineSetting.CELL_CENTER_OFFSET_DOUBLE,
                tileZ * tileBlocks + blocksZ * EngineSetting.CELL_CENTER_OFFSET_DOUBLE, globeDirection);

        double reach = Math.max(blocksX, blocksZ) * MapSetting.MAP_GLOBE_TILE_REACH / radiusBlocks;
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

        drawGlobeTile(mapViewStruct, face, level, tileX, tileZ, tileBlocks, blocksX, blocksZ);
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
            long tileBlocks,
            long blocksX,
            long blocksZ) {

        if (!resolveDrawable(face, level, tileX, tileZ))
            return;

        GlobeViewStruct globeViewStruct = mapViewStruct.getGlobeView();
        long minBlockX = tileX * tileBlocks;
        long minBlockZ = tileZ * tileBlocks;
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
                        getSpanMinBlockX(face) + minBlockX + blocksX * stepX / (double) steps,
                        minBlockZ + blocksZ * stepZ / (double) steps,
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

        MapDrawStruct mapDrawStruct = mapViewStruct.nextDraw();

        mapDrawStruct.set(drawableTexture, left, bottom, right, top);
        setRegion(mapDrawStruct, blocksX / (float) tileBlocks, blocksZ / (float) tileBlocks);
        mapDrawStruct.setFace(face);
        mapDrawStruct.setWorldRegion(
                (float) (minBlockX / (double) spanWidthBlocks),
                (float) (minBlockZ / (double) spanHeightBlocks),
                (float) ((minBlockX + blocksX) / (double) spanWidthBlocks),
                (float) ((minBlockZ + blocksZ) / (double) spanHeightBlocks));
    }

    // Overlays \\

    private void requestOverlays(MapViewStruct mapViewStruct) {

        if (mapViewStruct.isShowingDayNight())
            mapDaylightBranch.request(frame);

        if (mapViewStruct.isShowingWeather())
            mapWeatherBranch.request(frame);

        if (mapViewStruct.isShowingKingdoms())
            mapKingdomBranch.request(frame);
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

        double pixelBlocks = worldHandle.getBlocksPerPixel();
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

            double reach = mapGenerationBranch.resolveSpacing(getTileBlocks(mapTileInstance.getLevel()));

            if (overlapsWrapped(
                    mapTileInstance.getMinBlockX() - reach, mapTileInstance.getEndBlockX() + reach, minBlockX,
                    maxBlockX, worldWidthBlocks)
                    && overlapsWrapped(
                            mapTileInstance.getMinBlockZ() - reach, mapTileInstance.getEndBlockZ() + reach, minBlockZ,
                            maxBlockZ, worldHeightBlocks))
                mapTileInstance.markStale();
        }
    }

    private void invalidateGlobePixels(int minPixelX, int minPixelZ, int maxPixelX, int maxPixelZ, double margin) {

        editGlobeCapStruct.clear();
        editGlobeCapStruct.includeImagePixels(worldHandle, minPixelX, minPixelZ, maxPixelX, maxPixelZ, margin);

        for (MapTileInstance mapTileInstance : key2MapTile.values()) {

            long blocksX = mapTileInstance.getEndBlockX() - mapTileInstance.getMinBlockX();
            long blocksZ = mapTileInstance.getEndBlockZ() - mapTileInstance.getMinBlockZ();

            GlobeUtility.resolveDirection(
                    worldHandle,
                    mapTileInstance.getMinBlockX() + blocksX * EngineSetting.CELL_CENTER_OFFSET_DOUBLE,
                    mapTileInstance.getMinBlockZ() + blocksZ * EngineSetting.CELL_CENTER_OFFSET_DOUBLE, globeDirection);

            if (editGlobeCapStruct.reaches(globeDirection.x, globeDirection.y, globeDirection.z,
                    Math.max(blocksX, blocksZ) * MapSetting.MAP_GLOBE_TILE_REACH / radiusBlocks))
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
                    acquireTile(span, 0, tileX, tileZ);
    }

    private MapTileInstance acquireTile(int span, int level, int tileX, int tileZ) {

        long key = toKey(span, level, tileX, tileZ);
        MapTileInstance mapTileInstance = key2MapTile.get(key);

        if (mapTileInstance == null) {

            long tileBlocks = getTileBlocks(level);
            long spanMinBlockX = getSpanMinBlockX(span);

            mapTileInstance = obtainPooledTile();
            mapTileInstance.constructor(
                    level, spanMinBlockX + tileX * tileBlocks, tileZ * tileBlocks,
                    spanMinBlockX + Math.min(spanWidthBlocks, (tileX + 1) * tileBlocks),
                    Math.min(spanHeightBlocks, (tileZ + 1) * tileBlocks), key, mapTileInstance.getTexture());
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

        mapTileInstance.constructor(0, 0L, 0L, 0L, 0L, 0L, texture);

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

    public boolean hasDaylight() {
        return globe || mapDaylightBranch.isReady(worldHandle);
    }

    public boolean hasWeather() {
        return mapWeatherBranch.isReady(worldHandle);
    }

    public boolean hasKingdoms() {
        return mapKingdomBranch.isReady(worldHandle);
    }

    public int getDaylightTexture() {
        return mapDaylightBranch.getDaylightTexture();
    }

    public int getWeatherTexture() {
        return mapWeatherBranch.getImageTexture();
    }

    public int getWeatherTableTexture() {
        return mapWeatherBranch.getTableTexture();
    }

    public int getProvinceTexture() {
        return mapKingdomBranch.getProvinceTexture();
    }

    public int getProvinceHolderTexture() {
        return mapKingdomBranch.getHolderTexture();
    }

    public void resolveWeatherTurn(Vector2 out) {
        mapWeatherBranch.resolveTurn(out);
    }
}

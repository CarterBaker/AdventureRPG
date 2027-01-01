package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.kingdompipeline.kingdom.KingdomStruct;
import application.bootstrap.kingdompipeline.kingdom.ProvinceLifeStruct;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.place.PlaceSpotStruct;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayer;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class WorldMapMenuSystem extends SystemPackage {

    /*
     * Opens the status bar over the world map. It names the block under the pointer, or the view's centre while the
     * pointer is elsewhere, with the biome there and, on a globe, what the town and the place there, the land around
     * it and its province are called. They are sampled only when the named block changes, and the label rewrites only
     * on change. Over the star system it names the planet under the pointer, else the one nearest the player in space
     * or the one in the middle, with how far it lies from its star, the universe they are in and how far it lies from
     * a player out in space, rounded so it reads steadily.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private WorldGenerationManager worldGenerationManager;
    private BiomeManager biomeManager;
    private PlaceManager placeManager;
    private SettlementManager settlementManager;
    private KingdomManager kingdomManager;
    private EditorInputSystem editorInputSystem;
    private WorldMapViewSystem worldMapViewSystem;
    private WorldEditorManager worldEditorManager;
    private SpaceManager spaceManager;
    private UniverseManager universeManager;
    private StarMapSystem starMapSystem;

    // Menus
    private MenuInstance menuInstance;

    // Status
    private TerrainSurfaceSampleStruct terrainSurfaceSampleStruct;
    private WorldHandle sampledWorldHandle;
    private long sampledBlockX;
    private long sampledBlockZ;
    private SurfacePointStruct surfacePointStruct;
    private PlaceSpotStruct placeSpotStruct;
    private String groundNames;
    private String shownStatus;

    // Star Map
    private SpaceBodyStruct namedSpaceBodyStruct;
    private long namedStarKilometers;
    private long namedPlayerKilometers;
    private String starMapStatus;

    // Internal \\

    @Override
    protected void create() {

        this.terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        this.sampledBlockX = Long.MIN_VALUE;
        this.sampledBlockZ = Long.MIN_VALUE;
        this.surfacePointStruct = new SurfacePointStruct();
        this.placeSpotStruct = new PlaceSpotStruct();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.placeManager = get(PlaceManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.kingdomManager = get(KingdomManager.class);
        this.editorInputSystem = get(EditorInputSystem.class);
        this.worldMapViewSystem = get(WorldMapViewSystem.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.spaceManager = get(SpaceManager.class);
        this.universeManager = get(UniverseManager.class);
        this.starMapSystem = get(StarMapSystem.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(WorldEditorSetting.WORLD_MAP_MENU_STATUS, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        String status = resolveStatus();

        if (status.equals(shownStatus))
            return;

        this.shownStatus = status;

        ElementInstance elementInstance = menuInstance.getEntryPoint(WorldEditorSetting.WORLD_MAP_ENTRY_STATUS);

        if (elementInstance != null)
            elementInstance.setFontText(status);
    }

    // Status \\

    private String resolveStarMapStatus() {

        SpaceFrameStruct spaceFrameStruct = starMapSystem.getPlayerFrame();
        SpaceBodyStruct spaceBodyStruct = starMapSystem.findPointed(worldMapViewSystem.getMapView().getGlobeView());

        if (spaceBodyStruct == null)
            spaceBodyStruct = spaceFrameStruct != null
                    ? spaceManager.findNearest(spaceFrameStruct)
                    : starMapSystem.getMiddleBody();

        long starKilometers = roundKilometers(spaceBodyStruct.getStarDistance());
        long playerKilometers = spaceFrameStruct != null
                ? roundKilometers(spaceManager.resolveHeight(spaceBodyStruct, spaceFrameStruct))
                : EngineSetting.INDEX_NOT_FOUND;

        if (spaceBodyStruct == namedSpaceBodyStruct && starKilometers == namedStarKilometers
                && playerKilometers == namedPlayerKilometers)
            return starMapStatus;

        this.namedSpaceBodyStruct = spaceBodyStruct;
        this.namedStarKilometers = starKilometers;
        this.namedPlayerKilometers = playerKilometers;
        this.starMapStatus = spaceBodyStruct.getWorldHandle().getWorldName()
                + WorldEditorSetting.WORLD_MAP_STATUS_SEPARATOR
                + String.format(WorldEditorSetting.STAR_MAP_STATUS_KILOMETERS_FORMAT, starKilometers)
                + WorldEditorSetting.STAR_MAP_STATUS_FROM + spaceManager.getStarSystem().getSystemName()
                + WorldEditorSetting.STAR_MAP_STATUS_IN + universeManager.getDisplayName();

        if (spaceFrameStruct != null)
            this.starMapStatus += WorldEditorSetting.WORLD_MAP_STATUS_SEPARATOR
                    + String.format(WorldEditorSetting.STAR_MAP_STATUS_KILOMETERS_FORMAT, playerKilometers)
                    + WorldEditorSetting.STAR_MAP_STATUS_FROM_PLAYER;

        return starMapStatus;
    }

    private long roundKilometers(double meters) {

        double kilometers = Math.max(1.0, meters / EngineSetting.METERS_PER_KILOMETER);
        double step = Math.max(1.0, Math.pow(
                EngineSetting.DECIMAL_BASE,
                Math.floor(Math.log10(kilometers)) - WorldEditorSetting.STAR_MAP_STATUS_DIGITS + 1));

        return Math.round(Math.rint(kilometers / step) * step);
    }

    private String resolveStatus() {

        if (!worldMapViewSystem.hasWorld())
            return worldEditorManager.getStatusText(WorldEditorLayer.BIOMES, false, 0, 0);

        if (starMapSystem.isShown())
            return resolveStarMapStatus();

        WorldHandle worldHandle = worldMapViewSystem.getWorldHandle();
        double worldX = worldMapViewSystem.getCenterX();
        double worldZ = worldMapViewSystem.getCenterZ();
        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        boolean pointed = editorInputSystem.isPointerActive()
                && worldMapViewSystem.locatePointer(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());

        if (pointed) {
            worldX = worldMapViewSystem.getPointerX();
            worldZ = worldMapViewSystem.getPointerZ();
        }

        long blockX = (long) Math.floor(WorldWrapUtility.wrapBlockX(worldHandle, worldX));
        long blockZ = (long) Math.floor(WorldWrapUtility.wrapBlockZ(worldHandle, worldZ));

        if (worldHandle != sampledWorldHandle || blockX != sampledBlockX || blockZ != sampledBlockZ) {
            sampledWorldHandle = worldHandle;
            sampledBlockX = blockX;
            sampledBlockZ = blockZ;
            worldGenerationManager.sampleSurface(worldHandle, blockX, blockZ, terrainSurfaceSampleStruct);
            groundNames = resolveGroundNames(worldHandle, blockX, blockZ);
        }

        String place = WorldEditorSetting.WORLD_MAP_STATUS_X + blockX
                + WorldEditorSetting.WORLD_MAP_STATUS_Z + blockZ
                + WorldEditorSetting.WORLD_MAP_STATUS_SEPARATOR + groundNames;

        if (!worldMapViewSystem.isShown())
            return place + WorldEditorSetting.WORLD_MAP_STATUS_SEPARATOR + WorldEditorSetting.WORLD_MAP_STATUS_SCALE
                    + String.format(
                    WorldEditorSetting.WORLD_MAP_STATUS_SCALE_FORMAT, worldMapViewSystem.getBlocksPerPixel());

        if (!pointed)
            return place;

        return place + WorldEditorSetting.WORLD_MAP_STATUS_SEPARATOR + WorldEditorSetting.WORLD_MAP_STATUS_LATITUDE
                + String.format(
                WorldEditorSetting.WORLD_MAP_STATUS_DEGREES_FORMAT, worldMapViewSystem.getPointerLatitude())
                + WorldEditorSetting.WORLD_MAP_STATUS_LONGITUDE
                + String.format(
                WorldEditorSetting.WORLD_MAP_STATUS_DEGREES_FORMAT, worldMapViewSystem.getPointerLongitude());
    }

    private String resolveGroundNames(WorldHandle worldHandle, long blockX, long blockZ) {

        String biomeName = biomeManager.getDisplayName(terrainSurfaceSampleStruct.getBlend().getDominantBiome());

        if (!worldHandle.isGlobe())
            return biomeName;

        surfacePointStruct.setCanonicalHome(worldHandle, blockX, blockZ);
        placeManager.resolvePlaces(surfacePointStruct.resolveBlock(blockX, blockZ), placeSpotStruct);

        String names = biomeName + WorldEditorSetting.WORLD_MAP_STATUS_SEPARATOR;
        LayoutPlanStruct layoutPlanStruct = settlementManager.findTown(
                worldHandle, blockX, terrainSurfaceSampleStruct.getGroundHeightBlocks(), blockZ);

        if (layoutPlanStruct != null)
            names += placeManager.resolveTown(worldHandle, layoutPlanStruct).getPlaceName()
                    + WorldEditorSetting.WORLD_MAP_STATUS_WITHIN;

        if (placeSpotStruct.isWithinStretch())
            names += placeSpotStruct.getPlace().getPlaceName() + WorldEditorSetting.WORLD_MAP_STATUS_WITHIN;

        names += placeSpotStruct.getStretch().getPlaceName() + WorldEditorSetting.WORLD_MAP_STATUS_WITHIN
                + placeSpotStruct.getSurroundings().getPlaceName();

        return placeSpotStruct.getProvince().isOpenSea() || !worldHandle.hasNaturalSettlements()
                ? names
                : names + WorldEditorSetting.WORLD_MAP_STATUS_SEPARATOR + resolveHolder(worldHandle);
    }

    private String resolveHolder(WorldHandle worldHandle) {

        long provinceID = placeSpotStruct.getProvince().getPlaceID();
        KingdomStruct kingdomStruct = kingdomManager.findKingdom(worldHandle, provinceID);
        ProvinceLifeStruct provinceLifeStruct = kingdomManager.findLife(worldHandle, provinceID);

        return (kingdomStruct != null ? kingdomStruct.getKingdomName() : WorldEditorSetting.WORLD_MAP_STATUS_FREE_LAND)
                + WorldEditorSetting.WORLD_MAP_STATUS_WITHIN
                + kingdomManager.findGovernment(worldHandle, provinceID).getDisplayName()
                + WorldEditorSetting.WORLD_MAP_STATUS_WITHIN
                + provinceLifeStruct.getEconomy().getDisplayName()
                + String.format(
                WorldEditorSetting.WORLD_MAP_STATUS_LIFE_FORMAT,
                provinceLifeStruct.getProsperity() * EngineSetting.PERCENT_MAX,
                provinceLifeStruct.getTax() * EngineSetting.PERCENT_MAX);
    }
}

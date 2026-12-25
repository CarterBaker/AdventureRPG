package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayer;
import engine.root.SystemPackage;

public class WorldMapMenuSystem extends SystemPackage {

    /*
     * Opens the status bar over the world map. It names the block under the
     * pointer, or the view's centre while the pointer is elsewhere, with the
     * biome there, and the follow button shows whether the view is on the
     * character. The biome is sampled only when the named block changes, and every
     * label rewrites only on change.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private WorldGenerationManager worldGenerationManager;
    private BiomeManager biomeManager;
    private EditorInputSystem editorInputSystem;
    private WorldMapViewSystem worldMapViewSystem;
    private WorldEditorManager worldEditorManager;

    // Menus
    private MenuInstance menuInstance;

    // Status
    private TerrainSurfaceSampleStruct terrainSurfaceSampleStruct;
    private WorldHandle sampledWorldHandle;
    private long sampledBlockX;
    private long sampledBlockZ;
    private String biomeName;
    private String shownStatus;
    private String shownFollow;

    // Internal \\

    @Override
    protected void create() {

        this.terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        this.sampledBlockX = Long.MIN_VALUE;
        this.sampledBlockZ = Long.MIN_VALUE;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.editorInputSystem = get(EditorInputSystem.class);
        this.worldMapViewSystem = get(WorldMapViewSystem.class);
        this.worldEditorManager = get(WorldEditorManager.class);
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

        if (!status.equals(shownStatus)) {
            shownStatus = status;
            setEntryText(WorldEditorSetting.WORLD_MAP_ENTRY_STATUS, status);
        }

        String follow = worldMapViewSystem.isFollowing()
                ? WorldEditorSetting.WORLD_MAP_FOLLOW_ON
                : WorldEditorSetting.WORLD_MAP_FOLLOW_OFF;

        if (!follow.equals(shownFollow)) {
            shownFollow = follow;
            setEntryText(WorldEditorSetting.WORLD_MAP_ENTRY_FOLLOW_LABEL, follow);
        }
    }

    private void setEntryText(int entry, String text) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entry);

        if (elementInstance != null)
            elementInstance.setFontText(text);
    }

    // Status \\

    private String resolveStatus() {

        if (!worldMapViewSystem.hasWorld())
            return worldEditorManager.getStatusText(WorldEditorLayer.BIOMES, false, 0, 0);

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
            biomeName = biomeManager.getDisplayName(terrainSurfaceSampleStruct.getBlend().getDominantBiome());
        }

        String place = WorldEditorSetting.WORLD_MAP_STATUS_X + blockX
                + WorldEditorSetting.WORLD_MAP_STATUS_Z + blockZ
                + WorldEditorSetting.WORLD_MAP_STATUS_SEPARATOR + biomeName
                + WorldEditorSetting.WORLD_MAP_STATUS_SEPARATOR;

        if (!worldMapViewSystem.isShown())
            return place + WorldEditorSetting.WORLD_MAP_STATUS_SCALE
                    + String.format(
                    WorldEditorSetting.WORLD_MAP_STATUS_SCALE_FORMAT, worldMapViewSystem.getBlocksPerPixel());

        if (!pointed)
            return place;

        return place + WorldEditorSetting.WORLD_MAP_STATUS_LATITUDE
                + String.format(
                WorldEditorSetting.WORLD_MAP_STATUS_DEGREES_FORMAT, worldMapViewSystem.getPointerLatitude())
                + WorldEditorSetting.WORLD_MAP_STATUS_LONGITUDE
                + String.format(
                WorldEditorSetting.WORLD_MAP_STATUS_DEGREES_FORMAT, worldMapViewSystem.getPointerLongitude());
    }
}

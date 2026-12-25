package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import java.io.File;
import java.io.IOException;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.assets.image.PngUtility;
import engine.assets.image.TilePixmap;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorldPlanetBranch extends BranchPackage {

    /*
     * Holds the planet the editor's world tools work on: the one last picked
     * in the Hierarchy, or, while none is, the one the game is being played
     * on, found as the grid whose window holds a player out of the menus. Its full map is asked
     * for as long as it is shown. A new planet with no images yet is given
     * blank ones, all its first biome, so it can be painted at once; one that
     * cannot be shown yet says in the status line what it is missing.
     */

    // Internal
    private InfoManager infoManager;
    private WorldManager worldManager;
    private UniverseManager universeManager;
    private BiomeManager biomeManager;
    private WorldStreamManager worldStreamManager;
    private PlayerManager playerManager;
    private WorldEditorManager worldEditorManager;

    // Planet
    private WorldHandle worldHandle;
    private boolean open;

    // Internal \\

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.worldManager = get(WorldManager.class);
        this.universeManager = get(UniverseManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.playerManager = get(PlayerManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
    }

    @Override
    protected void awake() {
        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_PLANETS, this::show);
    }

    @Override
    protected void update() {

        if (worldHandle == null)
            return;

        boolean ready = worldManager.requestMap(worldHandle);

        if (ready == open)
            return;

        this.open = ready;
        worldEditorManager.notifyChanged();
    }

    // Show \\

    private void show(InfoEntryStruct infoEntryStruct) {

        String planetName = infoEntryStruct.getEntryName();

        if (worldHandle != null && worldHandle.getWorldName().equals(planetName))
            return;

        if (!universeManager.hasPlanet(planetName)) {
            worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_NO_STAR + planetName);
            return;
        }

        if (!worldManager.hasPlanetFile(planetName)) {
            worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_NOT_SAVED + planetName);
            return;
        }

        if (!worldManager.hasPlanetImages(planetName) && !paintBlank(planetName, infoEntryStruct.getArpg()))
            return;

        open(worldManager.getWorldHandleFromWorldName(planetName));
    }

    void select(WorldHandle selectedWorldHandle) {
        infoManager.selectEntry(
                InfoSetting.INFO_SCHEMA_PLANETS, selectedWorldHandle.getWorldName(),
                selectedWorldHandle.getWorldName());
    }

    // Play \\

    GridInstance findPlayingGrid() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        for (int i = 0; i < grids.size(); i++)
            if (isPlaying(grids.get(i)))
                return grids.get(i);

        return null;
    }

    private boolean isPlaying(GridInstance gridInstance) {

        if (gridInstance.getFocalEntity() == null || gridInstance.getWindowInstance() == null)
            return false;

        int windowID = gridInstance.getWindowInstance().getWindowID();

        return playerManager.hasPlayerForWindow(windowID)
                && !playerManager.isMenuViewForWindow(windowID)
                && !playerManager.isCharacterPreview(windowID);
    }

    void adoptPlayed() {

        if (worldHandle != null)
            return;

        GridInstance gridInstance = findPlayingGrid();

        if (gridInstance != null && universeManager.hasPlanet(gridInstance.getWorldHandle().getWorldName()))
            open(gridInstance.getWorldHandle());
    }

    private void open(WorldHandle openedWorldHandle) {

        this.worldHandle = openedWorldHandle;
        this.open = worldManager.requestMap(worldHandle);
        worldEditorManager.adoptWorld(worldHandle);
    }

    // Blank \\

    private boolean paintBlank(String planetName, ArpgObjectStruct arpg) {

        String biomeName = findFirstBiome(arpg);

        if (biomeName == null) {
            worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_NO_BIOMES + planetName);
            return false;
        }

        int side = WorldEditorSetting.WORLD_EDITOR_BLANK_FACE_TEXELS;
        TilePixmap tilePixmap = new TilePixmap(side, side, worldEditorManager.toImageColor(
                biomeManager.getMapColor(biomeManager.getBiomeHandleFromBiomeName(biomeName))));

        try {
            for (File file : worldManager.createPlanetImageFiles(planetName, WorldSetting.GLOBE_FACE_COUNT))
                PngUtility.writeTiles(file, tilePixmap, 0, 0, side, side);
        } catch (IOException e) {
            errorLog("Failed to write the blank map of \"" + planetName + "\"", e);
            worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_SAVE_FAILED + planetName);
            return false;
        }

        return true;
    }

    private String findFirstBiome(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, WorldEditorSetting.WORLD_EDITOR_KEY_BIOMES))
            return null;

        ArpgArrayStruct biomesArpg = arpg.getAsArray(WorldEditorSetting.WORLD_EDITOR_KEY_BIOMES);

        for (int i = 0; i < biomesArpg.size(); i++)
            if (biomeManager.hasBiome(biomesArpg.get(i).getAsString()))
                return biomesArpg.get(i).getAsString();

        return null;
    }

    // Accessible \\

    WorldHandle getWorldHandle() {
        return worldHandle;
    }

    WorldHandle getOpenWorldHandle() {
        return open ? worldHandle : null;
    }
}

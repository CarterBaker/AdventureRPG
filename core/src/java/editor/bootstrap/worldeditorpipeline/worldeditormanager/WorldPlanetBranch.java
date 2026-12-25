package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import java.io.File;
import java.io.IOException;

import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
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

class WorldPlanetBranch extends BranchPackage {

    /*
     * Holds the planet the editor's world tools work on: the one last picked
     * in the Hierarchy, and none until one is picked. Its full map is asked
     * for as long as it is shown. A new planet with no images yet is given
     * blank ones, all its first biome, so it can be painted at once; one that
     * cannot be shown yet says in the status line what it is missing.
     */

    // Internal
    private InfoManager infoManager;
    private WorldManager worldManager;
    private UniverseManager universeManager;
    private BiomeManager biomeManager;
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

        this.worldHandle = worldManager.getWorldHandleFromWorldName(planetName);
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

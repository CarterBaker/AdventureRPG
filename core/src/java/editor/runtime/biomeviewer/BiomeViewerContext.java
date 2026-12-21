package editor.runtime.biomeviewer;

import application.bootstrap.entitypipeline.playermanager.InputSystem;
import application.bootstrap.entitypipeline.playermanager.PlayerSystem;
import application.bootstrap.menupipeline.menumanager.MenuSystem;
import application.bootstrap.renderpipeline.postprocessingmanager.PostProcessingManager;
import application.bootstrap.weatherpipeline.cloudmanager.WeatherSystem;
import application.bootstrap.weatherpipeline.precipitationmanager.PrecipitationSystem;
import application.bootstrap.weatherpipeline.skymanager.SkySystem;
import application.bootstrap.weatherpipeline.skymanager.SquintSystem;
import application.bootstrap.weatherpipeline.windmanager.FallingLeafSystem;
import application.bootstrap.weatherpipeline.windmanager.WindLineSystem;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.BubbleSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterfallSpraySystem;
import application.bootstrap.worldpipeline.treemanager.TreeSystem;
import editor.bootstrap.biomeplannerpipeline.BiomePlannerSetting;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomePlannerManager;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomeViewerMenuSystem;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomeViewerMinimapSystem;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomeViewerPauseSystem;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomeViewerSystem;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.propertiespipeline.properties.BiomePaletteSource;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BiomeViewerContext extends ContextPackage
        implements PropertiesProvider, PaletteProvider, BiomePaletteSource, FileMenuProvider {

    /*
     * Editor tab flying a free camera over the biome planner's world, so the
     * biomes laid in its grid are seen exactly as the game generates them —
     * their relief, cliffs, rivers, coverings, trees and the biomes they
     * spawn within themselves, and how they blend into each other. It runs
     * the systems the game draws a world with and nothing that plays it: no
     * main menu, character, fighting or creatures. Biomes are made in the
     * Hierarchy, Info Panel and Biome Planner; every change there regenerates
     * what this tab shows. Its Palette tab lists every biome a map can paint
     * and its File menu makes, copies and deletes them, both shared with the
     * Biome Planner. It opens paused with the cursor free; Pause or
     * Fly hands it the camera and Pause again lets go. A minimap in the
     * corner shows where the camera stands over the planner's grid.
     */

    // Internal
    private BiomePlannerManager biomePlannerManager;

    // Menu
    private BiomeViewerPauseSystem biomeViewerPauseSystem;

    // Internal \\

    @Override
    protected void create() {

        // Viewer
        create(BiomeViewerSystem.class);

        // Runtime
        create(SkySystem.class);
        create(PlayerSystem.class);
        create(MenuSystem.class);
        create(WorldSystem.class);
        create(InputSystem.class);
        create(PostProcessingManager.class);
        create(WeatherSystem.class);
        create(WaterSystem.class);
        create(PrecipitationSystem.class);
        create(WindLineSystem.class);
        create(FallingLeafSystem.class);
        create(BubbleSystem.class);
        create(WaterfallSpraySystem.class);
        create(SquintSystem.class);
        create(TreeSystem.class);

        // Menu
        create(BiomeViewerMenuSystem.class);
        create(BiomeViewerMinimapSystem.class);
        this.biomeViewerPauseSystem = create(BiomeViewerPauseSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.biomePlannerManager = get(BiomePlannerManager.class);
    }

    public void resume() {
        biomeViewerPauseSystem.resume();
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.BIOMES;
    }

    @Override
    public ObjectArrayList<WorldBiomeEntryStruct> getBiomePalette() {
        return biomePlannerManager.getPalette();
    }

    @Override
    public int getBiomePaletteRevision() {
        return biomePlannerManager.getPaletteRevision();
    }

    @Override
    public String getChosenBiomeName() {
        return biomePlannerManager.getChosenBiomeName();
    }

    @Override
    public void chooseBiome(String biomeName) {
        biomePlannerManager.chooseBiome(biomeName);
    }

    @Override
    public void showChosenBiome() {
        biomePlannerManager.showChosenBiome();
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return BiomePlannerSetting.FILE_MENU_BIOME_PLANNER;
    }
}

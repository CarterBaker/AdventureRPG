package editor.runtime.biomeviewer;

import application.runtime.input.InputSystem;
import application.runtime.menu.MenuSystem;
import application.runtime.player.PlayerSystem;
import application.runtime.postprocessing.PostProcessingManager;
import application.runtime.sky.SkySystem;
import application.runtime.sky.SquintSystem;
import application.runtime.tree.TreeSystem;
import application.runtime.water.BubbleSystem;
import application.runtime.water.WaterSystem;
import application.runtime.water.WaterfallSpraySystem;
import application.runtime.weather.FallingLeafSystem;
import application.runtime.weather.PrecipitationSystem;
import application.runtime.weather.WeatherSystem;
import application.runtime.weather.WindLineSystem;
import application.runtime.world.WorldSystem;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomePlannerManager;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.propertiespipeline.properties.BiomePaletteSource;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
import editor.runtime.EditorSetting;
import editor.runtime.biomeviewer.menu.BiomeViewerMenuSystem;
import editor.runtime.biomeviewer.minimap.BiomeViewerMinimapSystem;
import editor.runtime.biomeviewer.pause.BiomeViewerPauseSystem;
import editor.runtime.biomeviewer.view.BiomeViewerSystem;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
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

    // Viewer — created first so the player is sent to the planner's world before it spawns
    private BiomeViewerSystem biomeViewerSystem;

    // Runtime
    private SkySystem skySystem;
    private PlayerSystem playerSystem;
    private MenuSystem menuSystem;
    private WorldSystem worldSystem;
    private InputSystem inputSystem;
    private PostProcessingManager postProcessingManager;
    private WeatherSystem weatherSystem;
    private WaterSystem waterSystem;
    private PrecipitationSystem precipitationSystem;
    private WindLineSystem windLineSystem;
    private FallingLeafSystem fallingLeafSystem;
    private BubbleSystem bubbleSystem;
    private WaterfallSpraySystem waterfallSpraySystem;
    private SquintSystem squintSystem;
    private TreeSystem treeSystem;

    // Menu
    private BiomeViewerMenuSystem biomeViewerMenuSystem;
    private BiomeViewerMinimapSystem biomeViewerMinimapSystem;
    private BiomeViewerPauseSystem biomeViewerPauseSystem;
    private PropertiesSourceSystem propertiesSourceSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;

    // Internal \\

    @Override
    protected void create() {

        // Viewer
        this.biomeViewerSystem = create(BiomeViewerSystem.class);

        // Runtime
        this.skySystem = create(SkySystem.class);
        this.playerSystem = create(PlayerSystem.class);
        this.menuSystem = create(MenuSystem.class);
        this.worldSystem = create(WorldSystem.class);
        this.inputSystem = create(InputSystem.class);
        this.postProcessingManager = create(PostProcessingManager.class);
        this.weatherSystem = create(WeatherSystem.class);
        this.waterSystem = create(WaterSystem.class);
        this.precipitationSystem = create(PrecipitationSystem.class);
        this.windLineSystem = create(WindLineSystem.class);
        this.fallingLeafSystem = create(FallingLeafSystem.class);
        this.bubbleSystem = create(BubbleSystem.class);
        this.waterfallSpraySystem = create(WaterfallSpraySystem.class);
        this.squintSystem = create(SquintSystem.class);
        this.treeSystem = create(TreeSystem.class);

        // Menu
        this.biomeViewerMenuSystem = create(BiomeViewerMenuSystem.class);
        this.biomeViewerMinimapSystem = create(BiomeViewerMinimapSystem.class);
        this.biomeViewerPauseSystem = create(BiomeViewerPauseSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.biomePlannerManager = get(BiomePlannerManager.class);
    }

    // Management \

    public void resume() {
        biomeViewerPauseSystem.resume();
    }

    // Properties \\

    // What this tool works on is content selected in the Hierarchy, shown in the Properties tab for editing
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // Palette \\

    // Every biome a map can paint, the one chosen the Hierarchy's selection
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

    // The Biome Planner's biome actions, on the biome chosen
    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_BIOME_PLANNER;
    }
}

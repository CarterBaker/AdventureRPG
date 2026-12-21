package editor.runtime.biomeplanner;

import editor.bootstrap.biomeplannerpipeline.BiomePlannerSetting;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomePlannerManager;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomePlannerMenuSystem;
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

public class BiomePlannerContext extends ContextPackage
        implements PropertiesProvider, PaletteProvider, BiomePaletteSource, FileMenuProvider {

    /*
     * Editor tab for making biomes, the way the Settlement Planner is for
     * settlements: a grid of cells whose centre is always the biome chosen in
     * the Palette tab, which lists every biome a map can paint, or in the
     * Hierarchy. Clicking a cell paints the chosen biome into it, so a biome
     * can be set beside the ones it is meant to meet; the Biome Viewer flies
     * over the world the grid lays out. The File menu's New, Duplicate and
     * Delete work on the chosen biome through the Info dialog, and every
     * field of one is edited in the Properties tab.
     */

    // Internal
    private BiomePlannerManager biomePlannerManager;

    // Internal \\

    @Override
    protected void create() {

        create(BiomePlannerMenuSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.biomePlannerManager = get(BiomePlannerManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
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

package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import editor.bootstrap.propertiespipeline.properties.BiomePaletteSource;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesManager;
import engine.root.BranchPackage;

public class BiomePaletteBranch extends BranchPackage {

    /*
     * Menu event handler for the Palette tab's biome swatches. A swatch
     * carries its biome's name, and pressing it chooses that biome for the
     * window the palette shows, the World Editor's brush or the Biome
     * Planner's centre, which selects it in the Hierarchy.
     */

    // Internal
    private PropertiesManager propertiesManager;

    // Internal \\

    @Override
    protected void get() {
        this.propertiesManager = get(PropertiesManager.class);
    }

    // Palette \\

    public void chooseBiome(String biomeName) {
        if (propertiesManager.getPalette() instanceof BiomePaletteSource biomePaletteSource)
            biomePaletteSource.chooseBiome(biomeName);
    }
}

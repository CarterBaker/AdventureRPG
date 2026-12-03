package editor.bootstrap.propertiespipeline.properties;

import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public interface BiomePaletteSource {

    /*
     * A window whose Palette tab is a grid of biome swatches: the biomes it
     * offers, a revision that moves whenever they or the choice do, the one
     * chosen, and the choice made from a swatch. The choice is the
     * Hierarchy's selection, so a biome chosen here is the one every tab
     * shows, and showing the palette selects it there.
     */

    ObjectArrayList<WorldBiomeEntryStruct> getBiomePalette();

    int getBiomePaletteRevision();

    String getChosenBiomeName();

    void chooseBiome(String biomeName);

    void showChosenBiome();
}

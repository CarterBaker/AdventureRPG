package editor.runtime.palette.panel;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.util.StripLayoutUtility;
import editor.bootstrap.propertiespipeline.properties.BiomePaletteSource;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
import editor.runtime.palette.PaletteSetting;
import engine.graphics.color.PackedColorUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BiomePaletteSystem extends SystemPackage implements PaletteView {

    /*
     * The Palette tab's grid of biome swatches, as a terrain tool's paint
     * palette, for any window that is a BiomePaletteSource: the World
     * Editor's Biomes layer lists the biomes its world paints with, the Biome
     * Planner and Biome Viewer every biome. Each swatch has its name under it,
     * the one chosen highlighted and every cell carrying its biome's name, as
     * many to a row as the tab's width holds (StripLayoutUtility). The biome
     * chosen is selected in the Hierarchy as the palette is shown and
     * whenever a cell is pressed, so the Properties tab holds its fields. The
     * grid is laid out again only when the palette moves, the window shown
     * changes or the tab's width changes how many fit a row.
     */

    // Internal
    private MenuManager menuManager;
    private PaletteSystem paletteSystem;

    // Rows — the grid's rows, the source and palette they show and how many cells each holds
    private ObjectArrayList<ElementInstance> rowElements;
    private BiomePaletteSource shownSource;
    private int shownPaletteRevision;
    private int shownPerRow;

    // Base \\

    @Override
    protected void create() {

        // Rows
        this.rowElements = new ObjectArrayList<>();
        this.shownPaletteRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownPerRow = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {
        this.menuManager = get(MenuManager.class);
        this.paletteSystem = get(PaletteSystem.class);
    }

    // View \\

    @Override
    public boolean refresh(PaletteProvider provider, boolean force) {

        if (!(provider instanceof BiomePaletteSource source))
            return false;

        if (force) {
            paletteSystem.placeRows(false);
            source.showChosenBiome();
        }

        int perRow = resolvePerRow(source);

        if (!force && source == shownSource && source.getBiomePaletteRevision() == shownPaletteRevision
                && perRow == shownPerRow)
            return false;

        clear();
        this.shownSource = source;
        this.shownPaletteRevision = source.getBiomePaletteRevision();
        this.shownPerRow = perRow;
        injectPalette(source, perRow);

        return true;
    }

    @Override
    public void clear() {

        MenuInstance menu = paletteSystem.getMenu();

        for (int i = 0; i < rowElements.size(); i++)
            menuManager.eject(menu, PaletteSetting.ENTRY_ROWS, rowElements.get(i));

        rowElements.clear();
        this.shownSource = null;
        this.shownPaletteRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownPerRow = EngineSetting.INDEX_NOT_FOUND;
    }

    // Palette \\

    // How many cells a row of the tab's width holds
    private int resolvePerRow(BiomePaletteSource source) {
        return StripLayoutUtility.resolvePerRow(
                resolveWidth(),
                source.getBiomePalette().size(),
                PaletteSetting.BIOME_CELL_MIN_WIDTH_PIXELS,
                PaletteSetting.BIOME_CELL_SPACING_PIXELS);
    }

    private float resolveWidth() {
        ElementInstance rows = paletteSystem.getMenu().getEntryPoint(PaletteSetting.ENTRY_ROWS);
        return rows != null ? rows.getComputedW() : 0f;
    }

    private void injectPalette(BiomePaletteSource source, int perRow) {

        ObjectArrayList<WorldBiomeEntryStruct> palette = source.getBiomePalette();
        DimensionVector2Struct cellSize = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(StripLayoutUtility.resolveWidth(
                        resolveWidth(),
                        perRow,
                        PaletteSetting.BIOME_CELL_MAX_WIDTH_PIXELS,
                        PaletteSetting.BIOME_CELL_SPACING_PIXELS)),
                DimensionValueStruct.ofAbsolute(PaletteSetting.BIOME_CELL_HEIGHT_PIXELS));
        ElementInstance row = null;

        for (int i = 0; i < palette.size(); i++) {

            if (i % perRow == 0) {
                row = menuManager.inject(
                        paletteSystem.getMenu(),
                        PaletteSetting.ENTRY_ROWS,
                        PaletteSetting.TEMPLATE_BIOME_GRID_ROW);
                rowElements.add(row);
            }

            injectBiome(row, palette.get(i), source.getChosenBiomeName(), cellSize);
        }
    }

    private void injectBiome(
            ElementInstance row,
            WorldBiomeEntryStruct entry,
            String chosenBiomeName,
            DimensionVector2Struct cellSize) {

        String template = entry.getBiomeName().equals(chosenBiomeName)
                ? PaletteSetting.TEMPLATE_BIOME_CELL_SELECTED
                : PaletteSetting.TEMPLATE_BIOME_CELL;
        MenuColorStruct swatchColor = new MenuColorStruct(PackedColorUtility.toColor(entry.getMapColor()));

        menuManager.inject(
                row, template,
                element -> {
                    element.setActionArgOverride(entry.getBiomeName());
                    element.setSizeOverride(cellSize);

                    ElementInstance swatch = element.findChildById(PaletteSetting.ELEMENT_BIOME_SWATCH);
                    ElementInstance label = element.findChildById(PaletteSetting.ELEMENT_BIOME_LABEL);

                    if (swatch != null)
                        swatch.setColorOverride(swatchColor);

                    if (label != null)
                        label.setFontText(entry.getDisplayName());
                });
    }
}

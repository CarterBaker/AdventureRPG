package editor.bootstrap.propertiespipeline.propertiesmanager;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.StripLayoutUtility;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.properties.BiomePaletteSource;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteView;
import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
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

    // Rows
    private ObjectArrayList<ElementInstance> rowElements;
    private BiomePaletteSource shownBiomePaletteSource;
    private int shownPaletteRevision;
    private int shownPerRow;

    // Internal \\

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
    public boolean refresh(PaletteProvider paletteProvider, boolean force) {

        if (!(paletteProvider instanceof BiomePaletteSource biomePaletteSource))
            return false;

        if (force) {
            paletteSystem.placeRows(false);
            biomePaletteSource.showChosenBiome();
        }

        int perRow = resolvePerRow(biomePaletteSource);

        if (!force && biomePaletteSource == shownBiomePaletteSource
                && biomePaletteSource.getBiomePaletteRevision() == shownPaletteRevision
                && perRow == shownPerRow)
            return false;

        clear();
        this.shownBiomePaletteSource = biomePaletteSource;
        this.shownPaletteRevision = biomePaletteSource.getBiomePaletteRevision();
        this.shownPerRow = perRow;
        injectPalette(biomePaletteSource, perRow);

        return true;
    }

    @Override
    public void clear() {

        MenuInstance menuInstance = paletteSystem.getMenu();

        for (int i = 0; i < rowElements.size(); i++)
            menuManager.eject(menuInstance, PropertiesSetting.PALETTE_ENTRY_ROWS, rowElements.get(i));

        rowElements.clear();
        this.shownBiomePaletteSource = null;
        this.shownPaletteRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownPerRow = EngineSetting.INDEX_NOT_FOUND;
    }

    // Palette \\

    private int resolvePerRow(BiomePaletteSource biomePaletteSource) {
        return StripLayoutUtility.resolvePerRow(
                resolveWidth(),
                biomePaletteSource.getBiomePalette().size(),
                PropertiesSetting.PALETTE_BIOME_CELL_MIN_WIDTH_PIXELS,
                PropertiesSetting.PALETTE_BIOME_CELL_SPACING_PIXELS);
    }

    private float resolveWidth() {

        ElementInstance elementInstance = paletteSystem.getMenu().getEntryPoint(PropertiesSetting.PALETTE_ENTRY_ROWS);

        return elementInstance != null ? elementInstance.getComputedW() : 0f;
    }

    private void injectPalette(BiomePaletteSource biomePaletteSource, int perRow) {

        ObjectArrayList<WorldBiomeEntryStruct> palette = biomePaletteSource.getBiomePalette();
        DimensionVector2Struct dimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(StripLayoutUtility.resolveWidth(
                        resolveWidth(),
                        perRow,
                        PropertiesSetting.PALETTE_BIOME_CELL_MAX_WIDTH_PIXELS,
                        PropertiesSetting.PALETTE_BIOME_CELL_SPACING_PIXELS)),
                DimensionValueStruct.ofAbsolute(PropertiesSetting.PALETTE_BIOME_CELL_HEIGHT_PIXELS));
        ElementInstance elementInstance = null;

        for (int i = 0; i < palette.size(); i++) {

            if (i % perRow == 0) {
                elementInstance = menuManager.inject(
                        paletteSystem.getMenu(),
                        PropertiesSetting.PALETTE_ENTRY_ROWS,
                        PropertiesSetting.PALETTE_TEMPLATE_BIOME_GRID_ROW);
                rowElements.add(elementInstance);
            }

            injectBiome(
                    elementInstance, palette.get(i), biomePaletteSource.getChosenBiomeName(), dimensionVector2Struct);
        }
    }

    private void injectBiome(
            ElementInstance rowElementInstance,
            WorldBiomeEntryStruct worldBiomeEntryStruct,
            String chosenBiomeName,
            DimensionVector2Struct dimensionVector2Struct) {

        String template = worldBiomeEntryStruct.getBiomeName().equals(chosenBiomeName)
                ? PropertiesSetting.PALETTE_TEMPLATE_BIOME_CELL_SELECTED
                : PropertiesSetting.PALETTE_TEMPLATE_BIOME_CELL;
        MenuColorStruct menuColorStruct =
                new MenuColorStruct(PackedColorUtility.toColor(worldBiomeEntryStruct.getMapColor()));

        menuManager.inject(
                rowElementInstance, template,
                element -> {
                    element.setActionArgOverride(worldBiomeEntryStruct.getBiomeName());
                    element.setSizeOverride(dimensionVector2Struct);

                    ElementInstance elementInstance =
                            element.findChildById(PropertiesSetting.PALETTE_ELEMENT_BIOME_SWATCH);
                    ElementInstance labelElementInstance =
                            element.findChildById(PropertiesSetting.PALETTE_ELEMENT_BIOME_LABEL);

                    if (elementInstance != null)
                        elementInstance.setColorOverride(menuColorStruct);

                    if (labelElementInstance != null)
                        labelElementInstance.setFontText(worldBiomeEntryStruct.getDisplayName());
                });
    }
}

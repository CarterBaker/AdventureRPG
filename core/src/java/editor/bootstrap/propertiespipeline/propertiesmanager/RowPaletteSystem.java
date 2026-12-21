package editor.bootstrap.propertiespipeline.propertiesmanager;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewPanelSystem;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PaletteView;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RowPaletteSystem extends SystemPackage implements PaletteView {

    /*
     * The Palette tab's view of what a window's tools pick from: the rows the
     * window lists (its parts, bones, gear, layers, nodes or maps, the one
     * picked marked), through the window's own row templates, listed again
     * whenever the window's palette revision moves, filling the tab under its
     * header; or one line saying there is nothing to pick from, for a window
     * that lists none in what it works on now. The image view lays the same
     * rows under the colour wheel. The steps the rows' sliders ask for go
     * back to the window listed.
     */

    // Internal
    private PaletteSystem paletteSystem;
    private CharacterViewPanelSystem characterViewPanelSystem;

    // Source
    private PaletteRowSource shownPaletteRowSource;
    private int shownRevision;

    // Rows
    private ObjectArrayList<CharacterViewRowStruct> rows;

    // Internal \\

    @Override
    protected void create() {

        // Source
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;

        // Rows
        this.rows = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.paletteSystem = get(PaletteSystem.class);
        this.characterViewPanelSystem = get(CharacterViewPanelSystem.class);
    }

    // View \\

    @Override
    public boolean refresh(PaletteProvider paletteProvider, boolean force) {

        if (force)
            paletteSystem.placeRows(false);

        return fillRows(paletteProvider, force);
    }

    @Override
    public void clear() {

        characterViewPanelSystem.clear(paletteSystem.getMenu(), PropertiesSetting.PALETTE_ENTRY_ROWS);
        this.shownPaletteRowSource = null;
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    // Rows \\

    boolean fillRows(PaletteProvider paletteProvider, boolean force) {

        PaletteRowSource paletteRowSource = paletteProvider instanceof PaletteRowSource rowSource
                && paletteProvider.getPaletteContent() != PaletteContent.NONE
                ? rowSource
                : null;
        int revision = paletteRowSource != null ? paletteRowSource.getPaletteRevision() : 0;

        if (!force && paletteRowSource == shownPaletteRowSource && revision == shownRevision)
            return false;

        this.shownPaletteRowSource = paletteRowSource;
        this.shownRevision = revision;

        rows.clear();

        if (paletteRowSource != null)
            paletteRowSource.buildPaletteRows(rows);
        else
            rows.add(CharacterViewRowStruct.header(PropertiesSetting.PALETTE_HEADER_NONE));

        characterViewPanelSystem.fill(
                paletteSystem.getMenu(),
                PropertiesSetting.PALETTE_ENTRY_ROWS,
                rows,
                paletteRowSource != null ? paletteRowSource.getPaletteTemplates()
                : CharacterEditorSetting.CHARACTER_EDITOR_ROW_TEMPLATES);

        return true;
    }

    public boolean listsRow(String key) {

        for (int i = 0; i < rows.size(); i++)
            if (key.equals(rows.get(i).getKey()))
                return true;

        return false;
    }

    public void stepRow(String key, int steps) {
        if (shownPaletteRowSource != null)
            shownPaletteRowSource.stepPaletteRow(key, steps);
    }
}

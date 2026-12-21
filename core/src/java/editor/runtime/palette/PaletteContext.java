package editor.runtime.palette;

import application.bootstrap.menupipeline.element.ElementInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewPanelSystem;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.BiomePaletteSystem;
import editor.bootstrap.propertiespipeline.propertiesmanager.ColorWheelSystem;
import editor.bootstrap.propertiespipeline.propertiesmanager.ImagePaletteSystem;
import editor.bootstrap.propertiespipeline.propertiesmanager.PaletteSystem;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesManager;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.propertiesmanager.RowPaletteSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class PaletteContext extends ContextPackage implements PropertiesProvider, CharacterViewRowSource {

    /*
     * The editor's one Palette tab, shared by every window, where a tool's
     * choices are picked as Krita's and Photoshop's palettes and swatches are:
     * it shows what the window worked in last that has a paletteProvider offers — the
     * colour wheel over the maps of the image it paints, the list a tool
     * picks from (parts, bones, gear, layers, nodes), the biomes the World
     * Editor paints, or nothing to pick from — and what is picked is that
     * window's shared choice. While it is the window worked in last and shows
     * the wheel, the Properties tab holds the colour's hue, saturation and
     * brightness and its red, green and blue, so turning the wheel moves the
     * sliders and dragging a slider turns the wheel; otherwise the Properties
     * tab keeps what the window it lists shows there, the settings of what is
     * picked here.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private PropertiesManager propertiesManager;
    private ColorWheelSystem colorWheelSystem;
    private RowPaletteSystem rowPaletteSystem;

    // Internal \\

    @Override
    protected void create() {

        create(CharacterViewPanelSystem.class);
        this.colorWheelSystem = create(ColorWheelSystem.class);
        create(PaletteSystem.class);
        create(ImagePaletteSystem.class);
        this.rowPaletteSystem = create(RowPaletteSystem.class);
        create(BiomePaletteSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.propertiesManager = get(PropertiesManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Wheel \\

    public void dragWheel(ElementInstance elementInstance) {
        colorWheelSystem.drag(elementInstance);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {

        PaletteProvider paletteProvider = propertiesManager.getPalette();

        if (paletteProvider == null || paletteProvider.getPaletteContent() == PaletteContent.IMAGE)
            return PropertiesContent.ROWS;

        return paletteProvider instanceof PropertiesProvider propertiesProvider
                ? propertiesProvider.getPropertiesContent()
                : PropertiesContent.INFO;
    }

    @Override
    public int getRowRevision() {

        CharacterViewRowSource characterViewRowSource = resolveListedRows();

        return characterViewRowSource != null ? characterViewRowSource.getRowRevision()
                : characterEditorManager.getRevision();
    }

    @Override
    public String getRowTitle() {

        CharacterViewRowSource characterViewRowSource = resolveListedRows();

        return characterViewRowSource != null ? characterViewRowSource.getRowTitle()
                : PropertiesSetting.CHARACTER_PAINT_HEADER_COLOR;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        CharacterViewRowSource characterViewRowSource = resolveListedRows();

        if (characterViewRowSource != null)
            characterViewRowSource.buildRows(rows);
        else
            characterEditorManager.buildColorRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {

        CharacterViewRowSource characterViewRowSource = resolveListedRows();

        return characterViewRowSource != null ? characterViewRowSource.getRowTemplates()
                : CharacterEditorSetting.CHARACTER_EDITOR_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {

        CharacterViewRowSource characterViewRowSource = resolveListedRows();

        if (rowPaletteSystem.listsRow(key))
            rowPaletteSystem.stepRow(key, steps);
        else if (characterViewRowSource != null)
            characterViewRowSource.stepRow(key, steps);
        else
            characterEditorManager.step(key, steps);
    }

    private CharacterViewRowSource resolveListedRows() {

        PaletteProvider paletteProvider = propertiesManager.getPalette();

        return paletteProvider != null
                && paletteProvider.getPaletteContent() != PaletteContent.IMAGE
                && paletteProvider instanceof CharacterViewRowSource characterViewRowSource
                ? characterViewRowSource
                : null;
    }
}

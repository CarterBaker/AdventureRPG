package editor.runtime.shipwright;

import application.bootstrap.menupipeline.menueventsmanager.menus.shipwright.ShipwrightBranch;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightCatalogueSystem;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightDialogSystem;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightRenderSystem;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightSystem;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.shipviewerpipeline.ShipViewerSetting;
import editor.bootstrap.shipviewerpipeline.shipviewermanager.ShipwrightTabSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipwrightContext extends ContextPackage
        implements FileMenuProvider, LayersProvider, PaletteRowSource, PropertiesProvider {

    /*
     * Editor tab holding the drafting table, the very table a player stands
     * at in the game — the same systems, menus and branch — except that the
     * ships drawn at it are written into the game's assets, and the table
     * stays open for as long as the tab does; closing the tab over unsaved
     * work asks first. The table keeps its own buttons, and the shared tabs
     * drive it as well, without changing the game's table: its decks are
     * layers in the Layers tab, the deck picked the one drawn; the options of
     * the catalogue's tab open are the Palette tab's rows under their
     * sections, the one in hand marked, a row picked taken into the hand as
     * its tile is; and the Properties tab holds the vehicle's entry.
     */

    // Internal
    private ShipwrightTabSystem shipwrightTabSystem;

    // Internal \\

    @Override
    protected void create() {

        create(ShipwrightSystem.class);
        create(ShipwrightCatalogueSystem.class);
        create(ShipwrightDialogSystem.class);
        create(ShipwrightRenderSystem.class);
        create(ShipwrightBranch.class);
        this.shipwrightTabSystem = create(ShipwrightTabSystem.class);
        create(FileMenuSourceSystem.class);
        create(LayersSourceSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return shipwrightTabSystem.getDeckLayerRevision();
    }

    @Override
    public String getLayerTitle() {
        return ShipViewerSetting.SHIPWRIGHT_LAYER_TITLE;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        shipwrightTabSystem.buildDeckLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        shipwrightTabSystem.selectDeckLayer(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return shipwrightTabSystem.getPaletteRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        shipwrightTabSystem.buildPaletteRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return ShipViewerSetting.SHIPWRIGHT_PALETTE_ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    public void choosePaletteRow(String rowKey) {
        shipwrightTabSystem.choosePaletteRow(rowKey);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return ShipViewerSetting.FILE_MENU_SHIPWRIGHT;
    }
}

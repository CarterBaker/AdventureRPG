package editor.runtime.shipwright;

import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightManager;
import application.runtime.menueventsmanager.menus.shipwright.ShipwrightBranch;
import application.runtime.shipwright.ShipwrightCatalogueSystem;
import application.runtime.shipwright.ShipwrightDialogSystem;
import application.runtime.shipwright.ShipwrightRenderSystem;
import application.runtime.shipwright.ShipwrightSystem;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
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
    private ShipwrightManager shipwrightManager;
    private ShipwrightSystem shipwrightSystem;
    private ShipwrightCatalogueSystem shipwrightCatalogueSystem;
    private ShipwrightDialogSystem shipwrightDialogSystem;
    private ShipwrightRenderSystem shipwrightRenderSystem;
    private ShipwrightBranch shipwrightBranch;
    private ShipwrightTabSystem shipwrightTabSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;
    private LayersSourceSystem layersSourceSystem;
    private PropertiesSourceSystem propertiesSourceSystem;

    // Internal \\

    @Override
    protected void create() {
        this.shipwrightSystem = create(ShipwrightSystem.class);
        this.shipwrightCatalogueSystem = create(ShipwrightCatalogueSystem.class);
        this.shipwrightDialogSystem = create(ShipwrightDialogSystem.class);
        this.shipwrightRenderSystem = create(ShipwrightRenderSystem.class);
        this.shipwrightBranch = create(ShipwrightBranch.class);
        this.shipwrightTabSystem = create(ShipwrightTabSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
        this.layersSourceSystem = create(LayersSourceSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
    }

    @Override
    protected void get() {
        this.shipwrightManager = get(ShipwrightManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Layers \\

    // Moves whenever the deck picked or the number of decks does
    @Override
    public int getLayerRevision() {

        if (!shipwrightSystem.isOpen())
            return EngineSetting.INDEX_NOT_FOUND;

        ShipwrightSessionInstance session = shipwrightSystem.getSession();

        return session.getBlueprint().getDeckCount() * EngineSetting.SHIP_MAX_DECKS + session.getDeck();
    }

    @Override
    public String getLayerTitle() {
        return EditorSetting.SHIPWRIGHT_LAYER_TITLE;
    }

    // Every deck, the top first, the one drawn picked
    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        if (!shipwrightSystem.isOpen())
            return;

        ShipwrightSessionInstance session = shipwrightSystem.getSession();

        for (int deck = session.getBlueprint().getDeckCount() - 1; deck >= 0; deck--)
            roots.add(new LayerNodeStruct(Integer.toString(deck),
                    EngineSetting.SHIPWRIGHT_TEXT_DECK + (deck + 1), deck == session.getDeck()));
    }

    @Override
    public void selectLayer(String layerKey) {

        if (!shipwrightSystem.isOpen())
            return;

        ShipwrightSessionInstance session = shipwrightSystem.getSession();

        shipwrightManager.stepDeck(session, Integer.parseInt(layerKey) - session.getDeck());
    }

    // No deck can be hidden
    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // Decks are added and taken away by the table's own buttons
    @Override
    public String getAddLayerKey() {
        return "";
    }

    @Override
    public String getRemoveLayerKey() {
        return "";
    }

    // Palette \\

    // The options of the catalogue's tab open
    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    // Moves whenever the tab open, the option in hand or how many it lists does
    @Override
    public int getPaletteRevision() {

        if (!shipwrightSystem.isOpen())
            return EngineSetting.INDEX_NOT_FOUND;

        ShipwrightSessionInstance session = shipwrightSystem.getSession();
        int options = shipwrightManager.getOptionCount(session);

        int span = EditorSetting.SHIPWRIGHT_PALETTE_REVISION_SPAN;

        return (session.getTab().ordinal() * span + shipwrightManager.getOptionIndex(session) + 1) * span + options;
    }

    // The tab open's title, then every option it lists under its section, the one in hand marked
    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        if (!shipwrightSystem.isOpen())
            return;

        ShipwrightSessionInstance session = shipwrightSystem.getSession();
        int held = shipwrightManager.getOptionIndex(session);
        String section = null;

        rows.add(CharacterViewRowStruct.header(session.getTab().getTitle()));

        for (int entry = 0; entry < shipwrightManager.getOptionCount(session); entry++) {

            String entrySection = shipwrightManager.getEntrySection(session, entry);

            if (!entrySection.equals(section)) {
                section = entrySection;
                rows.add(CharacterViewRowStruct.header(section));
            }

            rows.add(CharacterViewRowStruct.item(
                    EditorSetting.SHIPWRIGHT_PALETTE_ROW_ENTRY + entry,
                    shipwrightManager.getOptionName(session, shipwrightManager.getEntryTool(session, entry),
                            shipwrightManager.getEntryOption(session, entry)),
                    entry == held));
        }
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return EditorSetting.SHIPWRIGHT_PALETTE_ROW_TEMPLATES;
    }

    // The palette holds no numbers to step
    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // A Palette row picked, its option taken into the hand as its catalogue tile would be
    public void choosePaletteRow(String rowKey) {
        if (shipwrightSystem.isOpen() && rowKey.startsWith(EditorSetting.SHIPWRIGHT_PALETTE_ROW_ENTRY))
            shipwrightManager.pickOption(shipwrightSystem.getSession(),
                    Integer.parseInt(rowKey.substring(EditorSetting.SHIPWRIGHT_PALETTE_ROW_ENTRY.length())));
    }

    // Properties \\

    // The vehicle selected in the Hierarchy, the ship last written from the table among them
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_SHIPWRIGHT;
    }
}

package editor.bootstrap.shipviewerpipeline.shipviewermanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftAssetWriter;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightDialogSystem;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightManager;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.shipviewerpipeline.ShipViewerSetting;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipwrightTabSystem extends SystemPackage {

    /*
     * Sets the editor's drafting table up in its tab: the tab's menus are
     * drawn into a target of their own, and the table opens at once writing
     * ship files into the game's assets — each through InfoManager, so a ship
     * is checked and recorded as every content file is, and the Info Panel
     * shows what was written. Closing the tab over unsaved work asks first
     * through the table's dialog, and closing the table closes the tab. The
     * table is chosen for the Ship Viewer once it opens and again whenever a
     * ship is written from it, so the viewer shows the ship as it is drawn.
     * Closing the tab takes back its asset writer and the session it chose.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private ShipwrightManager shipwrightManager;
    private InfoManager infoManager;
    private ShipwrightSystem shipwrightSystem;
    private ShipwrightDialogSystem shipwrightDialogSystem;
    private TabManager tabManager;
    private ShipViewerManager shipViewerManager;

    // Writer
    private DraftAssetWriter assetWriter;

    // Ship Viewer
    private int chosenRevision;
    private ShipwrightSessionInstance shipwrightSessionInstance;

    // Internal \\

    @Override
    protected void create() {

        this.assetWriter = this::writeShip;
        this.chosenRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.shipwrightManager = get(ShipwrightManager.class);
        this.infoManager = get(InfoManager.class);
        this.shipwrightSystem = get(ShipwrightSystem.class);
        this.shipwrightDialogSystem = get(ShipwrightDialogSystem.class);
        this.tabManager = get(TabManager.class);
        this.shipViewerManager = get(ShipViewerManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        shipwrightManager.setAssetWriter(assetWriter);
        shipwrightDialogSystem.setCloseAction(() -> tabManager.closeTabOf(windowInstance));
        tabManager.setCloseGuard(windowInstance, shipwrightDialogSystem::allowClose);
        shipwrightSystem.open(DraftStorage.ASSETS, null);
    }

    @Override
    protected void dispose() {

        shipwrightManager.clearAssetWriter(assetWriter);
        shipViewerManager.releaseSession(shipwrightSessionInstance);
    }

    // Update \\

    @Override
    protected void update() {
        if (shipwrightSystem.isOpen() && shipViewerManager.getSession() == null && !isChosenElsewhere())
            chooseTable();
    }

    private boolean isChosenElsewhere() {
        return chosenRevision != EngineSetting.INDEX_NOT_FOUND && shipViewerManager.getRevision() != chosenRevision;
    }

    // Write \\

    private String writeShip(String shipName, ArpgObjectStruct shipArpg) {

        if (!infoManager.writeDocument(InfoSetting.INFO_SCHEMA_VEHICLES, shipName, shipArpg))
            return infoManager.getRefusal();

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_VEHICLES, shipName, shipName);
        chooseTable();

        return CraftingSetting.DRAFTING_STATUS_NONE;
    }

    private void chooseTable() {

        this.shipwrightSessionInstance = shipwrightSystem.getSession();
        shipViewerManager.chooseSession(shipwrightSessionInstance);
        this.chosenRevision = shipViewerManager.getRevision();
    }

    // Accessible \\

    public int getDeckLayerRevision() {

        if (!shipwrightSystem.isOpen())
            return EngineSetting.INDEX_NOT_FOUND;

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();

        return shipwrightSessionInstance.getBlueprint().getDeckCount() * ShipwrightSetting.SHIP_MAX_DECKS
                + shipwrightSessionInstance.getDeck();
    }

    public void buildDeckLayers(ObjectArrayList<LayerNodeStruct> roots) {

        if (!shipwrightSystem.isOpen())
            return;

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();

        for (int deck = shipwrightSessionInstance.getBlueprint().getDeckCount() - 1; deck >= 0; deck--)
            roots.add(new LayerNodeStruct(Integer.toString(deck),
                    ShipwrightSetting.SHIPWRIGHT_TEXT_DECK + (deck + 1), deck == shipwrightSessionInstance.getDeck()));
    }

    public void selectDeckLayer(String layerKey) {

        if (!shipwrightSystem.isOpen())
            return;

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();

        shipwrightManager.stepDeck(
                shipwrightSessionInstance, Integer.parseInt(layerKey) - shipwrightSessionInstance.getDeck());
    }

    public int getPaletteRevision() {

        if (!shipwrightSystem.isOpen())
            return EngineSetting.INDEX_NOT_FOUND;

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();
        int options = shipwrightManager.getOptionCount(shipwrightSessionInstance);

        int span = ShipViewerSetting.SHIPWRIGHT_PALETTE_REVISION_SPAN;

        return (
                shipwrightSessionInstance.getTab().ordinal() * span
                + shipwrightManager.getOptionIndex(shipwrightSessionInstance) + 1) * span + options;
    }

    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        if (!shipwrightSystem.isOpen())
            return;

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();
        int held = shipwrightManager.getOptionIndex(shipwrightSessionInstance);
        String section = null;

        rows.add(CharacterViewRowStruct.header(shipwrightSessionInstance.getTab().getTitle()));

        for (int entry = 0; entry < shipwrightManager.getOptionCount(shipwrightSessionInstance); entry++) {

            String entrySection = shipwrightManager.getEntrySection(shipwrightSessionInstance, entry);

            if (!entrySection.equals(section)) {
                section = entrySection;
                rows.add(CharacterViewRowStruct.header(section));
            }

            rows.add(CharacterViewRowStruct.item(
                    ShipViewerSetting.SHIPWRIGHT_PALETTE_ROW_ENTRY + entry,
                    shipwrightManager.getOptionName(
                    shipwrightSessionInstance, shipwrightManager.getEntryTool(shipwrightSessionInstance, entry),
                            shipwrightManager.getEntryOption(shipwrightSessionInstance, entry)),
                    entry == held));
        }
    }

    public void choosePaletteRow(String rowKey) {
        if (shipwrightSystem.isOpen() && rowKey.startsWith(ShipViewerSetting.SHIPWRIGHT_PALETTE_ROW_ENTRY))
            shipwrightManager.pickOption(shipwrightSystem.getSession(),
                    Integer.parseInt(rowKey.substring(ShipViewerSetting.SHIPWRIGHT_PALETTE_ROW_ENTRY.length())));
    }
}

package application.bootstrap.shipwrightpipeline.shipwrightmanager;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipwright.ShipPreviewStruct;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTab;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightTool;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipwrightCatalogueSystem extends SystemPackage {

    /*
     * The catalogue of the tab open under a drafting table's sheet: one
     * scrolling list of every option the tab lists, laid out under a heading
     * for each section — the tab's own, the masts, or furniture by the folder
     * its table is kept in, every furnishing in the game — a row of tiles at
     * a time, each tile the option's name under its picture:
     * the item it stands for, or the fitting built as a ship builds it, which
     * ShipwrightRenderSystem draws; an option with neither is a tile of its
     * name alone. The
     * option picked is lit; picked by the bindings, it is scrolled into view.
     * The list is laid out again only when the table opens, the tab changes
     * or the options it lists do, never while it is merely scrolled or
     * picked from.
     */

    // Internal
    private ShipwrightSystem shipwrightSystem;
    private ShipwrightManager shipwrightManager;
    private MenuManager menuManager;

    // Layout
    private MenuInstance shownMenuInstance;
    private ShipwrightTab shownTab;
    private int shownOptionCount;
    private int shownOption;
    private boolean scrollPending;

    // Tiles
    private ObjectArrayList<ElementInstance> tileElements;
    private ObjectArrayList<ElementInstance> iconElements;
    private ObjectArrayList<ItemDefinitionHandle> tileItems;
    private ObjectArrayList<ShipPreviewStruct> tilePreviews;
    private IntArrayList tileOptions;

    // Colors
    private MenuColorStruct pickedMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Tiles
        this.tileElements = new ObjectArrayList<>();
        this.iconElements = new ObjectArrayList<>();
        this.tileItems = new ObjectArrayList<>();
        this.tilePreviews = new ObjectArrayList<>();
        this.tileOptions = new IntArrayList();

        // Colors
        this.pickedMenuColorStruct = new MenuColorStruct(ShipwrightSetting.SHIPWRIGHT_PICKED_TOOL_COLOR);
    }

    @Override
    protected void get() {

        this.shipwrightSystem = get(ShipwrightSystem.class);
        this.shipwrightManager = get(ShipwrightManager.class);
        this.menuManager = get(MenuManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        if (!shipwrightSystem.isOpen()) {
            this.shownMenuInstance = null;
            return;
        }

        ShipwrightSessionInstance shipwrightSessionInstance = shipwrightSystem.getSession();
        ShipwrightTab tab = shipwrightSessionInstance.getTab();
        int count = shipwrightManager.getOptionCount(shipwrightSessionInstance);
        int option = shipwrightManager.getOptionIndex(shipwrightSessionInstance);

        if (shipwrightSystem.getTableMenu() != shownMenuInstance || tab != shownTab || count != shownOptionCount)
            layOut(shipwrightSessionInstance, tab, count);

        if (option != shownOption)
            pick(option);

        scrollToPicked();
    }

    // Layout \\

    private void layOut(ShipwrightSessionInstance shipwrightSessionInstance, ShipwrightTab tab, int count) {

        MenuInstance tableMenuInstance = shipwrightSystem.getTableMenu();

        this.shownMenuInstance = tableMenuInstance;
        this.shownTab = tab;
        this.shownOptionCount = count;
        this.shownOption = EngineSetting.INDEX_NOT_FOUND;

        menuManager.ejectAll(tableMenuInstance, ShipwrightSetting.SHIPWRIGHT_ENTRY_CATALOGUE);
        tileElements.clear();
        iconElements.clear();
        tileItems.clear();
        tilePreviews.clear();
        tileOptions.clear();

        ElementInstance listElementInstance =
                tableMenuInstance.getEntryPoint(ShipwrightSetting.SHIPWRIGHT_ENTRY_CATALOGUE);
        String section = null;
        ElementInstance rowElementInstance = null;

        if (listElementInstance != null)
            listElementInstance.setScrollY(0f);

        for (int entry = 0; entry < count; entry++) {

            String optionSection = shipwrightManager.getEntrySection(shipwrightSessionInstance, entry);

            if (!optionSection.equals(section)) {
                section = optionSection;
                rowElementInstance = null;
                injectHeading(tableMenuInstance, optionSection);
            }

            if (rowElementInstance == null
                    || rowElementInstance.getChildren().size() == ShipwrightSetting.SHIPWRIGHT_CATALOGUE_COLUMNS)
                rowElementInstance = menuManager.inject(tableMenuInstance, ShipwrightSetting.SHIPWRIGHT_ENTRY_CATALOGUE,
                        ShipwrightSetting.SHIPWRIGHT_TEMPLATE_CATALOGUE_ROW);

            injectTile(rowElementInstance, shipwrightSessionInstance, entry);
        }
    }

    private void injectHeading(MenuInstance tableMenuInstance, String section) {
        menuManager.inject(tableMenuInstance, ShipwrightSetting.SHIPWRIGHT_ENTRY_CATALOGUE,
                ShipwrightSetting.SHIPWRIGHT_TEMPLATE_CATALOGUE_HEADING,
                element -> element.findChildById(ShipwrightSetting.SHIPWRIGHT_ELEMENT_CATALOGUE_HEADING_LABEL)
                        .setFontText(section));
    }

    private void injectTile(
            ElementInstance rowElementInstance,
            ShipwrightSessionInstance shipwrightSessionInstance,
            int entry) {

        ShipwrightTool tool = shipwrightManager.getEntryTool(shipwrightSessionInstance, entry);
        int option = shipwrightManager.getEntryOption(shipwrightSessionInstance, entry);
        String name = shipwrightManager.getOptionName(shipwrightSessionInstance, tool, option);
        ItemDefinitionHandle itemDefinitionHandle = shipwrightManager.getOptionItem(tool, option);
        ShipPreviewStruct shipPreviewStruct = shipwrightManager.getOptionPreview(tool, option);
        String template = itemDefinitionHandle == null && shipPreviewStruct == null
                ? ShipwrightSetting.SHIPWRIGHT_TEMPLATE_CATALOGUE_TEXT
                : ShipwrightSetting.SHIPWRIGHT_TEMPLATE_CATALOGUE_ITEM;
        ElementInstance tileElementInstance = menuManager.inject(rowElementInstance, template, element -> {
            element.setActionArgOverride(Integer.toString(entry));
            element.findChildById(ShipwrightSetting.SHIPWRIGHT_ELEMENT_CATALOGUE_LABEL).setFontText(name);
        });

        tileElements.add(tileElementInstance);
        iconElements.add(tileElementInstance.findChildById(ShipwrightSetting.SHIPWRIGHT_ELEMENT_CATALOGUE_ICON));
        tileItems.add(itemDefinitionHandle);
        tilePreviews.add(shipPreviewStruct);
        tileOptions.add(entry);
    }

    // Pick \\

    private void pick(int option) {

        this.shownOption = option;
        this.scrollPending = true;

        for (int i = 0; i < tileElements.size(); i++)
            tileElements.get(i).setColorOverride(tileOptions.getInt(i) == option ? pickedMenuColorStruct : null);
    }

    private void scrollToPicked() {

        if (!scrollPending)
            return;

        ElementInstance listElementInstance =
                shownMenuInstance.getEntryPoint(ShipwrightSetting.SHIPWRIGHT_ENTRY_CATALOGUE);
        int index = tileOptions.indexOf(shownOption);

        if (listElementInstance == null || index == EngineSetting.INDEX_NOT_FOUND) {
            this.scrollPending = false;
            return;
        }

        ElementInstance tileElementInstance = tileElements.get(index);

        if (tileElementInstance.getComputedH() <= 0f || listElementInstance.getComputedH() <= 0f)
            return;

        float listLow = listElementInstance.getComputedTop();
        float listHigh = listLow + listElementInstance.getComputedH();
        float tileLow = tileElementInstance.getComputedTop();
        float tileHigh = tileLow + tileElementInstance.getComputedH();

        if (tileHigh > listHigh)
            listElementInstance.setScrollY(listElementInstance.getScrollY() - (tileHigh - listHigh));
        else if (tileLow < listLow)
            listElementInstance.setScrollY(listElementInstance.getScrollY() + (listLow - tileLow));

        this.scrollPending = false;
    }

    // Accessible \\

    public ElementInstance getListElement() {
        return shownMenuInstance != null
                ? shownMenuInstance.getEntryPoint(ShipwrightSetting.SHIPWRIGHT_ENTRY_CATALOGUE)
                : null;
    }

    public int getTileCount() {
        return tileElements.size();
    }

    public ElementInstance getIconElement(int tileIndex) {
        return iconElements.get(tileIndex);
    }

    public ItemDefinitionHandle getTileItem(int tileIndex) {
        return tileItems.get(tileIndex);
    }

    public ShipPreviewStruct getTilePreview(int tileIndex) {
        return tilePreviews.get(tileIndex);
    }
}

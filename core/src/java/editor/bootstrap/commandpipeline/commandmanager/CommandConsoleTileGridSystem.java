package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.itempipeline.itemdefinition.ItemCategory;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.command.CommandConsoleTileGridStruct;
import editor.bootstrap.commandpipeline.command.CommandHandle;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CommandConsoleTileGridSystem extends SystemPackage {

    /*
     * Fills every tile grid the command tree lays out, one per category, with
     * a tile for each item or vehicle type in it, named in order, so a command
     * that takes an item — give — or a vehicle — spawnvehicle — is run by
     * picking one. Every item a container can hold is listed, every block's
     * piece in a grid of its own and every other item under its category.
     * Items and vehicles lay out identically: a row holds as many tiles as
     * the grid is wide and reflows whenever its width changes, and a grid is
     * exactly as tall as its rows, so the whole tree scrolls as one.
     * Pressing a tile hands its command and entry to CommandManager's drag:
     * let go on the same tile and it runs on every Dev window, drop it on a
     * Dev window and it runs there.
     */

    // Internal
    private MenuManager menuManager;
    private CommandManager commandManager;
    private ItemDefinitionManager itemDefinitionManager;
    private VehicleManager vehicleManager;

    // Grids
    private ObjectArrayList<CommandConsoleTileGridStruct<ItemDefinitionHandle>> itemGrids;
    private ObjectArrayList<CommandConsoleTileGridStruct<VehicleHandle>> vehicleGrids;
    private int resolvedColumns;

    // Scratch
    private ObjectArrayList<ItemDefinitionHandle> categoryItems;
    private ObjectArrayList<VehicleHandle> categoryVehicles;

    // Internal \\

    @Override
    protected void create() {

        // Grids
        this.itemGrids = new ObjectArrayList<>();
        this.vehicleGrids = new ObjectArrayList<>();
        this.resolvedColumns = CommandSetting.COMMAND_CONSOLE_TILE_GRID_MIN_COLUMNS;

        // Scratch
        this.categoryItems = new ObjectArrayList<>();
        this.categoryVehicles = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.commandManager = get(CommandManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.vehicleManager = get(VehicleManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        for (int i = 0; i < itemGrids.size(); i++)
            refreshGrid(itemGrids.get(i));

        for (int i = 0; i < vehicleGrids.size(); i++)
            refreshGrid(vehicleGrids.get(i));
    }

    private void refreshGrid(CommandConsoleTileGridStruct<?> commandConsoleTileGridStruct) {

        int columns = resolveColumns(commandConsoleTileGridStruct);

        if (columns == commandConsoleTileGridStruct.getColumns())
            return;

        layoutGrid(commandConsoleTileGridStruct, columns);
        this.resolvedColumns = columns;
    }

    // Layout \\

    private void layoutGrid(CommandConsoleTileGridStruct<?> commandConsoleTileGridStruct, int columns) {

        ElementInstance elementInstance = commandConsoleTileGridStruct.getGridElement();

        while (!elementInstance.getChildren().isEmpty())
            menuManager.eject(elementInstance, elementInstance.getChildren().get(0));

        commandConsoleTileGridStruct.clearTiles();
        commandConsoleTileGridStruct.setColumns(columns);

        ElementInstance rowElementInstance = null;

        for (int i = 0; i < commandConsoleTileGridStruct.getEntryCount(); i++) {

            if (i % columns == 0)
                rowElementInstance =
                menuManager.inject(elementInstance, CommandSetting.COMMAND_CONSOLE_MENU_TILE_ROW, null);

            injectTile(commandConsoleTileGridStruct, rowElementInstance, i);
        }

        fitGrid(commandConsoleTileGridStruct);
    }

    private void injectTile(
            CommandConsoleTileGridStruct<?> commandConsoleTileGridStruct,
            ElementInstance elementInstance,
            int index) {

        ElementInstance tileElementInstance = menuManager.inject(
                elementInstance, CommandSetting.COMMAND_CONSOLE_MENU_TILE,
                element -> element.findChildById(CommandSetting.COMMAND_CONSOLE_ELEMENT_TILE_LABEL)
                        .setFontText(commandConsoleTileGridStruct.getEntryLabel(index)));

        commandConsoleTileGridStruct.addTile(
                tileElementInstance,
                tileElementInstance.findChildById(CommandSetting.COMMAND_CONSOLE_ELEMENT_TILE_ICON));
    }

    private void fitGrid(CommandConsoleTileGridStruct<?> commandConsoleTileGridStruct) {

        ElementInstance elementInstance = commandConsoleTileGridStruct.getGridElement();
        ObjectArrayList<ElementInstance> rows = elementInstance.getChildren();
        float gridW = elementInstance.getComputedW();
        float gridH = elementInstance.getComputedH();
        DimensionValueStruct dimensionValueStruct = elementInstance.getElementData().getSpacing();
        float spacingH = dimensionValueStruct != null ? dimensionValueStruct.resolve(gridH) : 0f;
        float height = 0f;

        for (int i = 0; i < rows.size(); i++)
            height += rows.get(i).getElementData().getLayout().resolveHeight(gridW, gridH) + (i > 0 ? spacingH : 0f);

        elementInstance.setSizeOverride(new DimensionVector2Struct(
                elementInstance.getElementData().getLayout().getSize().getX(),
                DimensionValueStruct.ofAbsolute(height)));
    }

    private int resolveColumns(CommandConsoleTileGridStruct<?> commandConsoleTileGridStruct) {

        ElementInstance elementInstance = commandConsoleTileGridStruct.getGridElement();
        float gridW = elementInstance.getComputedW();

        if (gridW <= 0f || commandConsoleTileGridStruct.getTileCount() == 0)
            return commandConsoleTileGridStruct.getColumns();

        ElementInstance rowElementInstance = elementInstance.getChildren().get(0);
        DimensionValueStruct dimensionValueStruct = rowElementInstance.getElementData().getSpacing();
        float spacingW = dimensionValueStruct != null ? dimensionValueStruct.resolve(gridW) : 0f;
        float tileW =
                commandConsoleTileGridStruct.getTileElement(0).getElementData().getLayout().resolveWidth(
                gridW, rowElementInstance.getComputedH());

        if (tileW <= 0f)
            return commandConsoleTileGridStruct.getColumns();

        return Math.max(
                CommandSetting.COMMAND_CONSOLE_TILE_GRID_MIN_COLUMNS, (int) ((gridW + spacingW) / (tileW + spacingW)));
    }

    // Drag \\

    public void dragTile(ElementInstance elementInstance, WindowInstance windowInstance) {
        if (!dragTile(itemGrids, elementInstance, windowInstance))
            dragTile(vehicleGrids, elementInstance, windowInstance);
    }

    private <T> boolean dragTile(
            ObjectArrayList<CommandConsoleTileGridStruct<T>> grids,
            ElementInstance elementInstance,
            WindowInstance windowInstance) {

        for (int i = 0; i < grids.size(); i++) {

            CommandConsoleTileGridStruct<T> commandConsoleTileGridStruct = grids.get(i);
            int index = commandConsoleTileGridStruct.indexOfTile(elementInstance);

            if (index == EngineSetting.INDEX_NOT_FOUND)
                continue;

            commandManager.dragCommand(
                    commandConsoleTileGridStruct.getCommandHandle().getCommandName()
                    + CommandSetting.COMMAND_TOKEN_SEPARATOR
                            + commandConsoleTileGridStruct.getEntryArgument(index),
                    commandConsoleTileGridStruct.getEntryLabel(index),
                    windowInstance,
                    elementInstance);
            return true;
        }

        return false;
    }

    // Accessible \\

    public ObjectArrayList<ItemDefinitionHandle> collectItems(ItemCategory itemCategory) {

        ObjectArrayList<ItemDefinitionHandle> items = itemDefinitionManager.getItemHandles();

        categoryItems.clear();

        for (int i = 0; i < items.size(); i++)
            if (items.get(i).getCategory() == itemCategory && !items.get(i).isBlockPiece())
                categoryItems.add(items.get(i));

        return sortItems();
    }

    public ObjectArrayList<ItemDefinitionHandle> collectBlockPieces() {

        ObjectArrayList<ItemDefinitionHandle> items = itemDefinitionManager.getItemHandles();

        categoryItems.clear();

        for (int i = 0; i < items.size(); i++)
            if (items.get(i).isBlockPiece())
                categoryItems.add(items.get(i));

        return sortItems();
    }

    private ObjectArrayList<ItemDefinitionHandle> sortItems() {

        categoryItems.sort((first, second) -> first.getDisplayName().compareTo(second.getDisplayName()));

        return categoryItems;
    }

    public ObjectArrayList<VehicleHandle> collectVehicles(VehicleCategory vehicleCategory) {

        ObjectArrayList<VehicleHandle> vehicles = vehicleManager.getVehicleHandles();

        categoryVehicles.clear();

        for (int i = 0; i < vehicles.size(); i++)
            if (vehicles.get(i).getCategory() == vehicleCategory)
                categoryVehicles.add(vehicles.get(i));

        categoryVehicles.sort((first, second) -> first.getDisplayName().compareTo(second.getDisplayName()));

        return categoryVehicles;
    }

    public void addItemGrid(
            ElementInstance elementInstance,
            CommandHandle commandHandle,
            ObjectArrayList<ItemDefinitionHandle> items) {

        CommandConsoleTileGridStruct<ItemDefinitionHandle> commandConsoleTileGridStruct =
                new CommandConsoleTileGridStruct<>(
                elementInstance, commandHandle);

        for (int i = 0; i < items.size(); i++)
            commandConsoleTileGridStruct.addEntry(
            items.get(i), items.get(i).getItemName(), items.get(i).getDisplayName());

        itemGrids.add(commandConsoleTileGridStruct);
        layoutGrid(commandConsoleTileGridStruct, resolvedColumns);
    }

    public void addVehicleGrid(
            ElementInstance elementInstance,
            CommandHandle commandHandle,
            ObjectArrayList<VehicleHandle> vehicles) {

        CommandConsoleTileGridStruct<VehicleHandle> commandConsoleTileGridStruct = new CommandConsoleTileGridStruct<>(
                elementInstance, commandHandle);

        for (int i = 0; i < vehicles.size(); i++)
            commandConsoleTileGridStruct.addEntry(
            vehicles.get(i), vehicles.get(i).getVehicleName(), vehicles.get(i).getDisplayName());

        vehicleGrids.add(commandConsoleTileGridStruct);
        layoutGrid(commandConsoleTileGridStruct, resolvedColumns);
    }

    public void clearGrids() {

        itemGrids.clear();
        vehicleGrids.clear();
    }

    public ObjectArrayList<CommandConsoleTileGridStruct<ItemDefinitionHandle>> getItemGrids() {
        return itemGrids;
    }

    public ObjectArrayList<CommandConsoleTileGridStruct<VehicleHandle>> getVehicleGrids() {
        return vehicleGrids;
    }
}

package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.entitypipeline.speciesmanager.SpeciesManager;
import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.command.CommandHandle;
import editor.bootstrap.commandpipeline.command.CommandTarget;
import editor.bootstrap.commandpipeline.command.DevTimeUnit;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class CommandConsoleTreeSystem extends SystemPackage {

    /*
     * Lays out the command console's tree, one group per command file. A group
     * lists every command that takes no arguments first, each run with a
     * single click, then a section per item or vehicle category that holds
     * any, and one of every block's piece after the item categories, each a
     * grid of tiles filled by the tile grid system, for every command that
     * takes one, a row of X and Y fields, filled by the chunk field system,
     * for every command that takes a chunk, and a section of
     * dials per group of the clock's units, filled by the dial system, for
     * every command that takes a time unit and its value. An item or time
     * command heads its sections with its own name; a vehicle's tile is the
     * command itself, so its sections sit straight under the group. A group
     * with none of these is left out, and so is one whose commands run
     * anywhere but where the view does: the character tabs while one of them
     * was worked in after any Dev window, the Dev windows otherwise, so the
     * console turns to the character being made or the game being played
     * and is laid out again when that changes. A unit the world's calendar
     * does not have gets no dial.
     * Groups and categories start collapsed and expand on click; the tree is
     * laid out on the first frame and again only when one of them is toggled.
     */

    // Internal
    private MenuManager menuManager;
    private ItemCategoryManager itemCategoryManager;
    private CommandManager commandManager;
    private SpeciesManager speciesManager;
    private UniverseManager universeManager;
    private CommandConsolePanelSystem commandConsolePanelSystem;
    private CommandConsoleTileGridSystem commandConsoleTileGridSystem;
    private CommandConsoleChunkFieldSystem commandConsoleChunkFieldSystem;
    private CommandConsoleDialSystem commandConsoleDialSystem;

    // Tree
    private ObjectArrayList<ElementInstance> treeElements;
    private ObjectOpenHashSet<String> expandedNodeKeys;
    private boolean layoutPending;

    // View
    private CommandTarget viewCommandTarget;
    private int viewRevision;

    // Internal \\

    @Override
    protected void create() {

        // Tree
        this.treeElements = new ObjectArrayList<>();
        this.expandedNodeKeys = new ObjectOpenHashSet<>();
        this.layoutPending = true;

        // View
        this.viewRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.itemCategoryManager = get(ItemCategoryManager.class);
        this.commandManager = get(CommandManager.class);
        this.speciesManager = get(SpeciesManager.class);
        this.universeManager = get(UniverseManager.class);
        this.commandConsolePanelSystem = get(CommandConsolePanelSystem.class);
        this.commandConsoleTileGridSystem = get(CommandConsoleTileGridSystem.class);
        this.commandConsoleChunkFieldSystem = get(CommandConsoleChunkFieldSystem.class);
        this.commandConsoleDialSystem = get(CommandConsoleDialSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        followView();

        if (!layoutPending)
            return;

        layoutTree();
        this.layoutPending = false;
    }

    private void followView() {

        if (commandManager.getViewRevision() == viewRevision)
            return;

        this.viewRevision = commandManager.getViewRevision();

        CommandTarget commandTarget = commandManager.resolveViewTarget();

        if (commandTarget == viewCommandTarget)
            return;

        this.viewCommandTarget = commandTarget;
        this.layoutPending = true;
    }

    // Layout \\

    private void layoutTree() {

        MenuInstance menuInstance = commandConsolePanelSystem.getCommandConsoleMenu();
        ObjectArrayList<String> groupNames = commandManager.getGroupNames();

        commandConsoleTileGridSystem.clearGrids();
        commandConsoleChunkFieldSystem.clearFields();
        commandConsoleDialSystem.clearDials();

        for (int i = 0; i < treeElements.size(); i++)
            menuManager.eject(menuInstance, CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_TREE, treeElements.get(i));

        treeElements.clear();

        for (int i = 0; i < groupNames.size(); i++)
            injectGroup(menuInstance, groupNames.get(i));
    }

    private void injectGroup(MenuInstance menuInstance, String groupName) {

        ObjectArrayList<CommandHandle> commandHandles = commandManager.getCommandHandles(groupName);

        if (!hasListedCommand(commandHandles, viewCommandTarget))
            return;

        boolean expanded = expandedNodeKeys.contains(groupName);

        treeElements.add(menuManager.inject(
                menuInstance,
                CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_TREE,
                CommandSetting.COMMAND_CONSOLE_MENU_COMMAND_GROUP,
                element -> {
                    element.setActionArgOverride(groupName);
                    setChildText(element, CommandSetting.COMMAND_CONSOLE_ELEMENT_GROUP_MARKER, toMarker(expanded));
                    setChildText(element, CommandSetting.COMMAND_CONSOLE_ELEMENT_GROUP_LABEL, groupName);
                }));

        if (!expanded)
            return;

        for (int i = 0; i < commandHandles.size(); i++)
            if (commandHandles.get(i).isArgumentFree())
                injectCommand(menuInstance, commandHandles.get(i));

        for (int i = 0; i < commandHandles.size(); i++) {

            CommandHandle commandHandle = commandHandles.get(i);

            if (commandHandle.takesItem())
                injectItemCommand(menuInstance, commandHandle);
            else if (commandHandle.takesVehicle())
                injectVehicleCommand(menuInstance, commandHandle);
            else if (commandHandle.takesPlanet())
                injectNameCommand(menuInstance, commandHandle, universeManager.getPlanetNames());
            else if (commandHandle.takesSpecies())
                injectNameCommand(menuInstance, commandHandle, speciesManager.getSpeciesNames());
            else if (commandHandle.takesChunk())
                injectChunkCommand(menuInstance, commandHandle);
            else if (commandHandle.takesTime())
                injectTimeCommand(menuInstance, commandHandle);
        }
    }

    private void injectCommand(MenuInstance menuInstance, CommandHandle commandHandle) {
        injectEntry(menuInstance, commandHandle.getCommandName(), commandHandle.getLabel());
    }

    private void injectNameCommand(
            MenuInstance menuInstance,
            CommandHandle commandHandle,
            ObjectArrayList<String> names) {
        for (int i = 0; i < names.size(); i++)
            injectEntry(
                    menuInstance,
                    commandHandle.getCommandName() + CommandSetting.COMMAND_TOKEN_SEPARATOR + names.get(i),
                    commandHandle.getLabel() + CommandSetting.COMMAND_TOKEN_SEPARATOR + names.get(i));
    }

    private void injectEntry(MenuInstance menuInstance, String commandLine, String label) {
        treeElements.add(menuManager.inject(
                menuInstance,
                CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_TREE,
                CommandSetting.COMMAND_CONSOLE_MENU_COMMAND_ENTRY,
                element -> {
                    element.setActionArgOverride(commandLine);
                    setChildText(element, CommandSetting.COMMAND_CONSOLE_ELEMENT_COMMAND_LABEL, label);
                }));
    }

    private void injectItemCommand(MenuInstance menuInstance, CommandHandle commandHandle) {

        injectHeader(
                menuInstance,
                commandHandle,
                CommandSetting.COMMAND_CONSOLE_MENU_TILE_HEADER,
                CommandSetting.COMMAND_CONSOLE_ELEMENT_TILE_HEADER_LABEL);

        for (short itemCategoryID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                itemCategoryID < itemCategoryManager.getItemCategoryIDCount(); itemCategoryID++)
            injectItemGrid(
                    menuInstance,
                    commandHandle,
                    itemCategoryManager.getItemCategoryHandleFromItemCategoryID(itemCategoryID).getDisplayName(),
                    commandConsoleTileGridSystem.collectItems(itemCategoryID));

        injectItemGrid(
                menuInstance,
                commandHandle,
                CommandSetting.COMMAND_CONSOLE_TILE_CATEGORY_BLOCKS,
                commandConsoleTileGridSystem.collectBlockPieces());
    }

    private void injectItemGrid(
            MenuInstance menuInstance,
            CommandHandle commandHandle,
            String categoryTitle,
            ObjectArrayList<ItemDefinitionHandle> items) {

        if (items.isEmpty())
            return;

        ElementInstance elementInstance = injectCategory(
                menuInstance,
                commandHandle,
                categoryTitle,
                CommandSetting.COMMAND_CONSOLE_MENU_TILE_GRID);

        if (elementInstance != null)
            commandConsoleTileGridSystem.addItemGrid(elementInstance, commandHandle, items);
    }

    private void injectVehicleCommand(MenuInstance menuInstance, CommandHandle commandHandle) {
        for (VehicleCategory vehicleCategory : VehicleCategory.VALUES) {

            ObjectArrayList<VehicleHandle> vehicles = commandConsoleTileGridSystem.collectVehicles(vehicleCategory);

            if (vehicles.isEmpty())
                continue;

            ElementInstance elementInstance = injectCategory(
                    menuInstance,
                    commandHandle,
                    vehicleCategory.getTitle(),
                    CommandSetting.COMMAND_CONSOLE_MENU_TILE_GRID);

            if (elementInstance != null)
                commandConsoleTileGridSystem.addVehicleGrid(elementInstance, commandHandle, vehicles);
        }
    }

    private void injectChunkCommand(MenuInstance menuInstance, CommandHandle commandHandle) {
        treeElements.add(menuManager.inject(
                menuInstance,
                CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_TREE,
                CommandSetting.COMMAND_CONSOLE_MENU_CHUNK_ENTRY,
                element -> {
                    setChildText(element, CommandSetting.COMMAND_CONSOLE_ELEMENT_CHUNK_LABEL, commandHandle.getLabel());
                    commandConsoleChunkFieldSystem.addChunkFields(element, commandHandle);
                }));
    }

    private void injectTimeCommand(MenuInstance menuInstance, CommandHandle commandHandle) {

        injectHeader(
                menuInstance,
                commandHandle,
                CommandSetting.COMMAND_CONSOLE_MENU_DIAL_HEADER,
                CommandSetting.COMMAND_CONSOLE_ELEMENT_DIAL_HEADER_LABEL);

        String groupTitle = null;
        ElementInstance elementInstance = null;

        for (DevTimeUnit unit : DevTimeUnit.VALUES) {

            if (!commandConsoleDialSystem.isAvailable(unit))
                continue;

            if (!unit.getGroupTitle().equals(groupTitle)) {
                groupTitle = unit.getGroupTitle();
                elementInstance = injectCategory(
                        menuInstance,
                        commandHandle,
                        groupTitle,
                        CommandSetting.COMMAND_CONSOLE_MENU_DIAL_ROW);
            }

            if (elementInstance != null)
                commandConsoleDialSystem.addDial(elementInstance, commandHandle, unit);
        }
    }

    private void injectHeader(
            MenuInstance menuInstance,
            CommandHandle commandHandle,
            String headerMenu,
            String labelId) {
        treeElements.add(menuManager.inject(
                menuInstance,
                CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_TREE,
                headerMenu,
                element -> setChildText(element, labelId, commandHandle.getLabel())));
    }

    private ElementInstance injectCategory(
            MenuInstance menuInstance,
            CommandHandle commandHandle,
            String categoryTitle,
            String contentMenu) {

        String categoryKey = commandHandle.getCommandName() + CommandSetting.COMMAND_CONSOLE_CATEGORY_KEY_SEPARATOR
                + categoryTitle;
        boolean expanded = expandedNodeKeys.contains(categoryKey);

        treeElements.add(menuManager.inject(
                menuInstance,
                CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_TREE,
                CommandSetting.COMMAND_CONSOLE_MENU_TILE_CATEGORY,
                element -> {
                    element.setActionArgOverride(categoryKey);
                    setChildText(
                            element, CommandSetting.COMMAND_CONSOLE_ELEMENT_TILE_CATEGORY_MARKER, toMarker(expanded));
                    setChildText(element, CommandSetting.COMMAND_CONSOLE_ELEMENT_TILE_CATEGORY_LABEL, categoryTitle);
                }));

        if (!expanded)
            return null;

        ElementInstance elementInstance = menuManager.inject(
                menuInstance,
                CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_TREE,
                contentMenu);

        treeElements.add(elementInstance);

        return elementInstance;
    }

    // Utility \\

    private boolean hasListedCommand(ObjectArrayList<CommandHandle> commandHandles, CommandTarget commandTarget) {

        for (int i = 0; i < commandHandles.size(); i++)
            if (commandHandles.get(i).getTarget() == commandTarget
                    && (commandHandles.get(i).isArgumentFree() || commandHandles.get(i).takesItem()
                    || commandHandles.get(i).takesVehicle() || commandHandles.get(i).takesPlanet()
                    || commandHandles.get(i).takesSpecies()
                    || commandHandles.get(i).takesChunk() || commandHandles.get(i).takesTime()))
                return true;

        return false;
    }

    private String toMarker(boolean expanded) {
        return expanded ? MenuSetting.HIERARCHY_EXPANDED_MARKER : MenuSetting.HIERARCHY_COLLAPSED_MARKER;
    }

    private void setChildText(ElementInstance elementInstance, String childId, String text) {

        ElementInstance childElementInstance = elementInstance.findChildById(childId);

        if (childElementInstance != null)
            childElementInstance.setFontText(text);
    }

    // Accessible \\

    public void toggleTreeNode(String nodeKey) {

        if (!expandedNodeKeys.remove(nodeKey))
            expandedNodeKeys.add(nodeKey);

        this.layoutPending = true;
    }
}

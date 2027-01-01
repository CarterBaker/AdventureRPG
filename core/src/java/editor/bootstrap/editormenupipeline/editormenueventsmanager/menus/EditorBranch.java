package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.layerspipeline.layersmanager.LayersManager;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesManager;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.tabpipeline.layoutmanager.LayoutManager;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EditorBranch extends BranchPackage {

    /*
     * Menu event handlers for the editor toolbar. Each dropdown's operations
     * open their tool's tab in the clicked OS window; the Tools menu, as it
     * opens, names after each shared tab the window it would serve now, the
     * way the File menu names the tool it acts on; layout operations list
     * saved layouts and create, load, save over, and delete them, listing
     * them again the moment one is created or deleted so the dropdown never
     * shows a layout that is not on disk. Saving over a layout asks first,
     * its name already filled in, so a stray click never replaces it.
     */

    // Internal
    private MenuManager menuManager;
    private TabManager tabManager;
    private LayoutManager layoutManager;
    private NameDialogBranch nameDialogBranch;
    private ActiveWindowManager activeWindowManager;
    private PropertiesManager propertiesManager;
    private LayersManager layersManager;
    private ToolManager toolManager;

    // Layouts
    private MenuInstance menuInstance;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.tabManager = get(TabManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.propertiesManager = get(PropertiesManager.class);
        this.layersManager = get(LayersManager.class);
        this.toolManager = get(ToolManager.class);
    }

    // Tools Dropdown \\

    public void refreshToolsMenu(MenuInstance menuInstance) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_TOOLS_MENU_LIST);

        if (elementInstance == null)
            return;

        WindowInstance windowInstance = toolManager.getCanvasWindow();

        nameEntry(elementInstance, EditorMenuSetting.ELEMENT_TOOLS_MENU_PROPERTIES, TabSetting.TAB_TITLE_PROPERTIES,
                propertiesManager.getProviderWindow());
        nameEntry(elementInstance, EditorMenuSetting.ELEMENT_TOOLS_MENU_LAYERS, TabSetting.TAB_TITLE_LAYERS,
                layersManager.getProviderWindow());
        nameEntry(
                elementInstance, EditorMenuSetting.ELEMENT_TOOLS_MENU_TOOLS, TabSetting.TAB_TITLE_TOOLS,
                windowInstance);
        nameEntry(
                elementInstance, EditorMenuSetting.ELEMENT_TOOLS_MENU_BRUSHES, TabSetting.TAB_TITLE_BRUSHES,
                windowInstance);
        nameEntry(
                elementInstance, EditorMenuSetting.ELEMENT_TOOLS_MENU_STAMPS, TabSetting.TAB_TITLE_STAMPS,
                windowInstance);
        nameEntry(elementInstance, EditorMenuSetting.ELEMENT_TOOLS_MENU_PALETTE, TabSetting.TAB_TITLE_PALETTE,
                propertiesManager.getPaletteWindow());
    }

    private void nameEntry(
            ElementInstance listElementInstance,
            String labelId,
            String title,
            WindowInstance windowInstance) {

        ElementInstance elementInstance = listElementInstance.findChildById(labelId);

        if (elementInstance != null)
            elementInstance.setFontText(activeWindowManager.nameContext(title, windowInstance));
    }

    public void openHierarchy(WindowInstance windowInstance) {
        tabManager.openHierarchy(windowInstance.getGLWindow());
    }

    public void openProperties(WindowInstance windowInstance) {
        tabManager.openProperties(windowInstance.getGLWindow());
    }

    public void openLayers(WindowInstance windowInstance) {
        tabManager.openLayers(windowInstance.getGLWindow());
    }

    public void openArpgViewer(WindowInstance windowInstance) {
        tabManager.openArpgViewer(windowInstance.getGLWindow());
    }

    public void openTools(WindowInstance windowInstance) {
        tabManager.openTools(windowInstance.getGLWindow());
    }

    public void openBrushes(WindowInstance windowInstance) {
        tabManager.openBrushes(windowInstance.getGLWindow());
    }

    public void openStamps(WindowInstance windowInstance) {
        tabManager.openStamps(windowInstance.getGLWindow());
    }

    public void openPalette(WindowInstance windowInstance) {
        tabManager.openPalette(windowInstance.getGLWindow());
    }

    public void openRecorder(WindowInstance windowInstance) {
        tabManager.openRecorder(windowInstance.getGLWindow());
    }

    // Assets Dropdown \\

    public void openItemEditor(WindowInstance windowInstance) {
        tabManager.openItemEditor(windowInstance.getGLWindow());
    }

    public void openShipwright(WindowInstance windowInstance) {
        tabManager.openShipwright(windowInstance.getGLWindow());
    }

    public void openShipViewer(WindowInstance windowInstance) {
        tabManager.openShipViewer(windowInstance.getGLWindow());
    }

    public void openShipDesigns(WindowInstance windowInstance) {
        tabManager.openShipDesigns(windowInstance.getGLWindow());
    }

    public void openStyleBuilder(WindowInstance windowInstance) {
        tabManager.openStyleBuilder(windowInstance.getGLWindow());
    }

    // Textures Dropdown \\

    public void openImageEditor(WindowInstance windowInstance) {
        tabManager.openImageEditor(windowInstance.getGLWindow());
    }

    // Characters Dropdown \\

    public void openCharacterAppearance(WindowInstance windowInstance) {
        tabManager.openCharacterAppearance(windowInstance.getGLWindow());
    }

    public void openCharacterEquipment(WindowInstance windowInstance) {
        tabManager.openCharacterEquipment(windowInstance.getGLWindow());
    }

    public void openCharacterMesh(WindowInstance windowInstance) {
        tabManager.openCharacterMesh(windowInstance.getGLWindow());
    }

    public void openCharacterTopology(WindowInstance windowInstance) {
        tabManager.openCharacterTopology(windowInstance.getGLWindow());
    }

    public void openCharacterSculpt(WindowInstance windowInstance) {
        tabManager.openCharacterSculpt(windowInstance.getGLWindow());
    }

    public void openCharacterWeights(WindowInstance windowInstance) {
        tabManager.openCharacterWeights(windowInstance.getGLWindow());
    }

    public void openCharacterPaint(WindowInstance windowInstance) {
        tabManager.openCharacterPaint(windowInstance.getGLWindow());
    }

    public void openCharacterRig(WindowInstance windowInstance) {
        tabManager.openCharacterRig(windowInstance.getGLWindow());
    }

    public void openCharacterUV(WindowInstance windowInstance) {
        tabManager.openCharacterUV(windowInstance.getGLWindow());
    }

    public void openUVEditor(WindowInstance windowInstance) {
        tabManager.openUVEditor(windowInstance.getGLWindow());
    }

    public void openCharacterHair(WindowInstance windowInstance) {
        tabManager.openCharacterHair(windowInstance.getGLWindow());
    }

    public void openMaterials(WindowInstance windowInstance) {
        tabManager.openMaterials(windowInstance.getGLWindow());
    }

    public void openMaterialViewer(WindowInstance windowInstance) {
        tabManager.openMaterialViewer(windowInstance.getGLWindow());
    }

    public void openAnimationEditor(WindowInstance windowInstance) {
        tabManager.openAnimationEditor(windowInstance.getGLWindow());
    }

    public void openAnimationTreeGraph(WindowInstance windowInstance) {
        tabManager.openAnimationTreeGraph(windowInstance.getGLWindow());
    }

    public void openAnimationTreeEditor(WindowInstance windowInstance) {
        tabManager.openAnimationTreeEditor(windowInstance.getGLWindow());
    }

    // World Dropdown \\

    public void openWorldMap(WindowInstance windowInstance) {
        tabManager.openWorldMap(windowInstance.getGLWindow());
    }

    public void openWorldEditor(WindowInstance windowInstance) {
        tabManager.openWorldEditor(windowInstance.getGLWindow());
    }

    public void openSettlementPlanner(WindowInstance windowInstance) {
        tabManager.openSettlementPlanner(windowInstance.getGLWindow());
    }

    public void openCameraPlanner(WindowInstance windowInstance) {
        tabManager.openCameraPlanner(windowInstance.getGLWindow());
    }

    public void openBiomePlanner(WindowInstance windowInstance) {
        tabManager.openBiomePlanner(windowInstance.getGLWindow());
    }

    public void openBiomeViewer(WindowInstance windowInstance) {
        tabManager.openBiomeViewer(windowInstance.getGLWindow());
    }

    public void openTreePlanner(WindowInstance windowInstance) {
        tabManager.openTreePlanner(windowInstance.getGLWindow());
    }

    public void openArchitectureBuilder(WindowInstance windowInstance) {
        tabManager.openArchitectureBuilder(windowInstance.getGLWindow());
    }

    public void openConstructEditor(WindowInstance windowInstance) {
        tabManager.openConstructEditor(windowInstance.getGLWindow());
    }

    public void openConnections(WindowInstance windowInstance) {
        tabManager.openConnections(windowInstance.getGLWindow());
    }

    public void openStructureTable(WindowInstance windowInstance) {
        tabManager.openStructureTable(windowInstance.getGLWindow());
    }

    public void openLayoutPlanner(WindowInstance windowInstance) {
        tabManager.openLayoutPlanner(windowInstance.getGLWindow());
    }

    public void openTreeViewer(WindowInstance windowInstance) {
        tabManager.openTreeViewer(windowInstance.getGLWindow());
    }

    // Media Dropdown \\

    public void openTimeline(WindowInstance windowInstance) {
        tabManager.openTimeline(windowInstance.getGLWindow());
    }

    public void openRecorderKeys(WindowInstance windowInstance) {
        tabManager.openRecorderKeys(windowInstance.getGLWindow());
    }

    public void openRecorderKeyGraph(WindowInstance windowInstance) {
        tabManager.openRecorderKeyGraph(windowInstance.getGLWindow());
    }

    public void openSoundLibrary(WindowInstance windowInstance) {
        tabManager.openSoundLibrary(windowInstance.getGLWindow());
    }

    public void openNoteLibrary(WindowInstance windowInstance) {
        tabManager.openNoteLibrary(windowInstance.getGLWindow());
    }

    public void openTransitions(WindowInstance windowInstance) {
        tabManager.openTransitions(windowInstance.getGLWindow());
    }

    public void openFilters(WindowInstance windowInstance) {
        tabManager.openFilters(windowInstance.getGLWindow());
    }

    // Dialogue Dropdown \\

    public void openDialogueTrainer(WindowInstance windowInstance) {
        tabManager.openDialogueTrainer(windowInstance.getGLWindow());
    }

    public void openLanguageTrainer(WindowInstance windowInstance) {
        tabManager.openLanguageTrainer(windowInstance.getGLWindow());
    }

    public void openLoreEditor(WindowInstance windowInstance) {
        tabManager.openLoreEditor(windowInstance.getGLWindow());
    }

    // Debug Dropdown \\

    public void openPreview(WindowInstance windowInstance) {
        tabManager.openPreview(windowInstance.getGLWindow());
    }

    public void openSceneAssets(WindowInstance windowInstance) {
        tabManager.openSceneAssets(windowInstance.getGLWindow());
    }

    public void openConsole(WindowInstance windowInstance) {
        tabManager.openConsole(windowInstance.getGLWindow());
    }

    public void openCommandConsole(WindowInstance windowInstance) {
        tabManager.openCommandConsole(windowInstance.getGLWindow());
    }

    public void openProfiler(WindowInstance windowInstance) {
        tabManager.openProfiler(windowInstance.getGLWindow());
    }

    // Layout Dropdown \\

    public void refreshLayoutList(MenuInstance menuMenuInstance) {

        this.menuInstance = menuMenuInstance;

        ElementInstance elementInstance = menuMenuInstance.getEntryPoint(EditorMenuSetting.ENTRY_LAYOUTS_LIST);

        if (elementInstance == null)
            return;

        ObjectArrayList<ElementInstance> staleItems = new ObjectArrayList<>(elementInstance.getChildren());

        for (int i = 0; i < staleItems.size(); i++)
            menuManager.eject(menuMenuInstance, EditorMenuSetting.ENTRY_LAYOUTS_LIST, staleItems.get(i));

        ObjectArrayList<String> layoutNames = layoutManager.getLayoutNames();

        for (int i = 0; i < layoutNames.size(); i++)
            injectLayoutItem(menuMenuInstance, layoutNames.get(i));

        fitLayoutList(menuMenuInstance, elementInstance, layoutNames.size());
    }

    private void fitLayoutList(MenuInstance menuInstance, ElementInstance listElementInstance, int layoutCount) {

        float listHeight = layoutCount * EditorMenuSetting.LAYOUTS_ROW_PIXELS;

        listElementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX),
                DimensionValueStruct.ofAbsolute(listHeight)));

        ElementInstance panelElementInstance = menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_LAYOUTS_PANEL);

        if (panelElementInstance != null)
            panelElementInstance.setSizeOverride(new DimensionVector2Struct(
                    DimensionValueStruct.ofAbsolute(EditorMenuSetting.LAYOUTS_DROPDOWN_WIDTH_PIXELS),
                    DimensionValueStruct.ofAbsolute(listHeight + EditorMenuSetting.LAYOUTS_DROPDOWN_BASE_PIXELS)));
    }

    private void injectLayoutItem(MenuInstance menuInstance, String layoutName) {
        menuManager.inject(
                menuInstance, EditorMenuSetting.ENTRY_LAYOUTS_LIST, EditorMenuSetting.MENU_EDITOR_LAYOUT_ITEM_TEMPLATE,
                item -> {
                    item.findChildById(EditorMenuSetting.ELEMENT_LAYOUT_ITEM_LOAD).setActionArgOverride(layoutName);
                    item.findChildById(EditorMenuSetting.ELEMENT_LAYOUT_ITEM_SAVE).setActionArgOverride(layoutName);
                    item.findChildById(EditorMenuSetting.ELEMENT_LAYOUT_ITEM_DELETE).setActionArgOverride(layoutName);
                    item.findChildById(EditorMenuSetting.ELEMENT_LAYOUT_ITEM_LABEL).setFontText(layoutName);
                });
    }

    // Layout Operations \\

    public void openCreateLayoutDialog(WindowInstance windowInstance) {
        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_CREATE_LAYOUT,
                layoutManager::isLayoutNameAvailable,
                this::createLayout);
    }

    public void loadLayout(String layoutName) {
        layoutManager.loadLayout(layoutName);
    }

    public void saveLayout(String layoutName, WindowInstance windowInstance) {
        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_SAVE_OVER_PREFIX + layoutName
                + EditorMenuSetting.DIALOG_TITLE_SAVE_OVER_SUFFIX,
                layoutName,
                layoutName::equals,
                layoutManager::saveLayout);
    }

    public void deleteLayout(String layoutName, WindowInstance windowInstance) {
        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_DELETE_PREFIX + layoutName
                + EditorMenuSetting.DIALOG_TITLE_DELETE_SUFFIX,
                layoutName::equals,
                this::removeLayout);
    }

    private void createLayout(String layoutName) {

        layoutManager.createLayout(layoutName);
        refreshLayoutList(menuInstance);
    }

    private void removeLayout(String layoutName) {

        layoutManager.deleteLayout(layoutName);
        refreshLayoutList(menuInstance);
    }
}

package editor.bootstrap.tabpipeline.tabmanager;

import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.tabpipeline.docklayoutsystem.DockLayoutSystem;
import editor.bootstrap.tabpipeline.docknode.DockNodeStruct;
import editor.bootstrap.tabpipeline.layoutmanager.LayoutManager;
import editor.bootstrap.tabpipeline.tab.TabContext;
import editor.bootstrap.tabpipeline.tab.TabData;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import editor.bootstrap.tabpipeline.util.DropZone;
import editor.bootstrap.tabpipeline.util.TabGroup;
import editor.runtime.EditorSecondaryWindowContext;
import editor.runtime.animationeditor.AnimationEditorContext;
import editor.runtime.animationtreeeditor.AnimationTreeEditorContext;
import editor.runtime.animationtreegraph.AnimationTreeGraphContext;
import editor.runtime.architecturebuilder.ArchitectureBuilderContext;
import editor.runtime.arpgviewer.ArpgViewerContext;
import editor.runtime.biomeplanner.BiomePlannerContext;
import editor.runtime.biomeviewer.BiomeViewerContext;
import editor.runtime.brushes.BrushesContext;
import editor.runtime.cameraplanner.CameraPlannerContext;
import editor.runtime.charactereditor.CharacterAppearanceContext;
import editor.runtime.charactereditor.CharacterEquipmentContext;
import editor.runtime.charactereditor.CharacterHairContext;
import editor.runtime.charactereditor.CharacterMeshContext;
import editor.runtime.charactereditor.CharacterPaintContext;
import editor.runtime.charactereditor.CharacterRigContext;
import editor.runtime.charactereditor.CharacterSculptContext;
import editor.runtime.charactereditor.CharacterTopologyContext;
import editor.runtime.charactereditor.CharacterUVContext;
import editor.runtime.charactereditor.CharacterWeightsContext;
import editor.runtime.commandconsole.CommandConsoleContext;
import editor.runtime.console.ConsoleContext;
import editor.runtime.constructeditor.ConnectionsContext;
import editor.runtime.constructeditor.ConstructEditorContext;
import editor.runtime.dev.DevContext;
import editor.runtime.dialoguetrainer.DialogueTrainerContext;
import editor.runtime.filters.FiltersContext;
import editor.runtime.hierarchy.HierarchyContext;
import editor.runtime.imageeditor.ImageEditorContext;
import editor.runtime.itemeditor.ItemEditorContext;
import editor.runtime.languagetrainer.LanguageTrainerContext;
import editor.runtime.layers.LayersContext;
import editor.runtime.layoutplanner.LayoutPlannerContext;
import editor.runtime.loreeditor.LoreEditorContext;
import editor.runtime.materials.MaterialsContext;
import editor.runtime.materialviewer.MaterialViewerContext;
import editor.runtime.notelibrary.NoteLibraryContext;
import editor.runtime.palette.PaletteContext;
import editor.runtime.profiler.ProfilerContext;
import editor.runtime.properties.PropertiesContext;
import editor.runtime.recorder.RecorderContext;
import editor.runtime.recorderkeygraph.RecorderKeyGraphContext;
import editor.runtime.recorderkeys.RecorderKeysContext;
import editor.runtime.sceneassets.SceneAssetsContext;
import editor.runtime.settlementplanner.SettlementPlannerContext;
import editor.runtime.shipdesign.ShipDesignContext;
import editor.runtime.shipviewer.ShipViewerContext;
import editor.runtime.shipwright.ShipwrightContext;
import editor.runtime.soundlibrary.SoundLibraryContext;
import editor.runtime.stamps.StampsContext;
import editor.runtime.structuretable.StructureTableContext;
import editor.runtime.stylebuilder.StyleBuilderContext;
import editor.runtime.timeline.TimelineContext;
import editor.runtime.tools.ToolsContext;
import editor.runtime.transitions.TransitionsContext;
import editor.runtime.treeplanner.TreePlannerContext;
import editor.runtime.treeviewer.TreeViewerContext;
import editor.runtime.uveditor.UVEditorContext;
import editor.runtime.worldeditor.WorldEditorContext;
import editor.runtime.worldmap.WorldMapContext;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TabManager extends ManagerPackage {

    /*
     * Coordinates tabs across every editor OS window, main and secondary alike.
     * Each structural operation has one owner: openTab(), closeTab(),
     * dockTab(), activateTab(), openSecondaryOsWindow() and
     * closeOsWindowIfEmpty(). Each leaf shows one tab of its stack and the rest
     * wait withdrawn behind it. Tab content runs isolated, so a crashing tab
     * closes instead of taking the editor down. pushRects() and
     * notifyLayoutChanged() are the single call sites for rect propagation and
     * layout saving and no-op while a batch is open. Tab IDs are assigned in
     * registration order and never reused. A tab opened by the owner joins the
     * stack holding tabs of its own group, the one being worked in first, and a
     * window tab takes the focus so the shared panels follow it. A tab's content may set a close
     * guard: closing it from its chrome asks the guard first, so content
     * holding unsaved work can ask before it goes and close itself after.
     */

    @FunctionalInterface
    public interface TabCloseGuard {
        boolean allowClose();
    }

    // Palette
    private Object2IntOpenHashMap<String> tabName2TabID;
    private ObjectArrayList<TabHandle> tabID2TabHandle;

    // Active
    private ObjectArrayList<TabHandle> openTabs;

    // Counter
    private Object2IntOpenHashMap<Class<? extends ContextPackage>> classInstanceCounter;

    // Dock Rects
    private Object2ObjectOpenHashMap<WindowInstance, float[]> osWindow2DockRect;

    // Batch
    private boolean batching;

    // Titles
    private Object2ObjectOpenHashMap<Class<? extends ContextPackage>, String> contentClass2BaseTitle;
    private Object2ObjectOpenHashMap<Class<? extends ContextPackage>, TabGroup> contentClass2TabGroup;

    // Guards
    private Object2ObjectOpenHashMap<WindowInstance, TabCloseGuard> contentWindow2CloseGuard;

    // Internal
    private WindowManager windowManager;
    private DockLayoutSystem dockLayoutSystem;
    private InputManager inputManager;
    private LayoutManager layoutManager;
    private ActiveWindowManager activeWindowManager;

    // Internal \\

    @Override
    protected void create() {

        tabName2TabID = RegistryUtility.createNameIndex();
        tabID2TabHandle = RegistryUtility.createPalette();
        openTabs = new ObjectArrayList<>();
        classInstanceCounter = new Object2IntOpenHashMap<>();
        classInstanceCounter.defaultReturnValue(0);
        osWindow2DockRect = new Object2ObjectOpenHashMap<>();
        contentWindow2CloseGuard = new Object2ObjectOpenHashMap<>();
        contentClass2BaseTitle = new Object2ObjectOpenHashMap<>();
        contentClass2TabGroup = new Object2ObjectOpenHashMap<>();
        registerTitle(DevContext.class, TabSetting.TAB_TITLE_PREVIEW, TabGroup.WINDOW);
        registerTitle(HierarchyContext.class, TabSetting.TAB_TITLE_HIERARCHY, TabGroup.PANEL);
        registerTitle(PropertiesContext.class, TabSetting.TAB_TITLE_PROPERTIES, TabGroup.PANEL);
        registerTitle(LayersContext.class, TabSetting.TAB_TITLE_LAYERS, TabGroup.PANEL);
        registerTitle(PaletteContext.class, TabSetting.TAB_TITLE_PALETTE, TabGroup.PANEL);
        registerTitle(ImageEditorContext.class, TabSetting.TAB_TITLE_IMAGE_EDITOR, TabGroup.WINDOW);
        registerTitle(ItemEditorContext.class, TabSetting.TAB_TITLE_ITEM_EDITOR, TabGroup.WINDOW);
        registerTitle(CharacterAppearanceContext.class, TabSetting.TAB_TITLE_CHARACTER_APPEARANCE, TabGroup.WINDOW);
        registerTitle(CharacterEquipmentContext.class, TabSetting.TAB_TITLE_CHARACTER_EQUIPMENT, TabGroup.WINDOW);
        registerTitle(CharacterMeshContext.class, TabSetting.TAB_TITLE_CHARACTER_MESH, TabGroup.WINDOW);
        registerTitle(CharacterTopologyContext.class, TabSetting.TAB_TITLE_CHARACTER_TOPOLOGY, TabGroup.WINDOW);
        registerTitle(CharacterSculptContext.class, TabSetting.TAB_TITLE_CHARACTER_SCULPT, TabGroup.WINDOW);
        registerTitle(CharacterWeightsContext.class, TabSetting.TAB_TITLE_CHARACTER_WEIGHTS, TabGroup.WINDOW);
        registerTitle(CharacterPaintContext.class, TabSetting.TAB_TITLE_CHARACTER_PAINT, TabGroup.WINDOW);
        registerTitle(CharacterRigContext.class, TabSetting.TAB_TITLE_CHARACTER_RIG, TabGroup.WINDOW);
        registerTitle(CharacterUVContext.class, TabSetting.TAB_TITLE_CHARACTER_UV, TabGroup.WINDOW);
        registerTitle(CharacterHairContext.class, TabSetting.TAB_TITLE_CHARACTER_HAIR, TabGroup.WINDOW);
        registerTitle(MaterialsContext.class, TabSetting.TAB_TITLE_MATERIALS, TabGroup.PANEL);
        registerTitle(MaterialViewerContext.class, TabSetting.TAB_TITLE_MATERIAL_VIEWER, TabGroup.WINDOW);
        registerTitle(UVEditorContext.class, TabSetting.TAB_TITLE_UV_EDITOR, TabGroup.WINDOW);
        registerTitle(AnimationEditorContext.class, TabSetting.TAB_TITLE_ANIMATION_EDITOR, TabGroup.WINDOW);
        registerTitle(AnimationTreeGraphContext.class, TabSetting.TAB_TITLE_ANIMATION_TREE_GRAPH, TabGroup.WINDOW);
        registerTitle(AnimationTreeEditorContext.class, TabSetting.TAB_TITLE_ANIMATION_TREE_EDITOR, TabGroup.WINDOW);
        registerTitle(ShipwrightContext.class, TabSetting.TAB_TITLE_SHIPWRIGHT, TabGroup.WINDOW);
        registerTitle(ShipDesignContext.class, TabSetting.TAB_TITLE_SHIP_DESIGNS, TabGroup.PANEL);
        registerTitle(StyleBuilderContext.class, TabSetting.TAB_TITLE_STYLE_BUILDER, TabGroup.WINDOW);
        registerTitle(ShipViewerContext.class, TabSetting.TAB_TITLE_SHIP_VIEWER, TabGroup.WINDOW);
        registerTitle(WorldMapContext.class, TabSetting.TAB_TITLE_WORLD_MAP, TabGroup.WINDOW);
        registerTitle(WorldEditorContext.class, TabSetting.TAB_TITLE_WORLD_EDITOR, TabGroup.WINDOW);
        registerTitle(SettlementPlannerContext.class, TabSetting.TAB_TITLE_SETTLEMENT_PLANNER, TabGroup.WINDOW);
        registerTitle(CameraPlannerContext.class, TabSetting.TAB_TITLE_CAMERA_PLANNER, TabGroup.WINDOW);
        registerTitle(ToolsContext.class, TabSetting.TAB_TITLE_TOOLS, TabGroup.PANEL);
        registerTitle(BrushesContext.class, TabSetting.TAB_TITLE_BRUSHES, TabGroup.PANEL);
        registerTitle(StampsContext.class, TabSetting.TAB_TITLE_STAMPS, TabGroup.PANEL);
        registerTitle(BiomePlannerContext.class, TabSetting.TAB_TITLE_BIOME_PLANNER, TabGroup.WINDOW);
        registerTitle(BiomeViewerContext.class, TabSetting.TAB_TITLE_BIOME_VIEWER, TabGroup.WINDOW);
        registerTitle(TreePlannerContext.class, TabSetting.TAB_TITLE_TREE_PLANNER, TabGroup.WINDOW);
        registerTitle(ArchitectureBuilderContext.class, TabSetting.TAB_TITLE_ARCHITECTURE_BUILDER, TabGroup.WINDOW);
        registerTitle(ConstructEditorContext.class, TabSetting.TAB_TITLE_CONSTRUCT_EDITOR, TabGroup.WINDOW);
        registerTitle(ConnectionsContext.class, TabSetting.TAB_TITLE_CONNECTIONS, TabGroup.WINDOW);
        registerTitle(StructureTableContext.class, TabSetting.TAB_TITLE_STRUCTURE_TABLE, TabGroup.WINDOW);
        registerTitle(LayoutPlannerContext.class, TabSetting.TAB_TITLE_LAYOUT_PLANNER, TabGroup.WINDOW);
        registerTitle(TreeViewerContext.class, TabSetting.TAB_TITLE_TREE_VIEWER, TabGroup.WINDOW);
        registerTitle(ConsoleContext.class, TabSetting.TAB_TITLE_CONSOLE, TabGroup.STRIP);
        registerTitle(CommandConsoleContext.class, TabSetting.TAB_TITLE_COMMAND_CONSOLE, TabGroup.STRIP);
        registerTitle(ProfilerContext.class, TabSetting.TAB_TITLE_PROFILER, TabGroup.STRIP);
        registerTitle(ArpgViewerContext.class, TabSetting.TAB_TITLE_ARPG_VIEWER, TabGroup.STRIP);
        registerTitle(RecorderContext.class, TabSetting.TAB_TITLE_RECORDER, TabGroup.WINDOW);
        registerTitle(TimelineContext.class, TabSetting.TAB_TITLE_TIMELINE, TabGroup.STRIP);
        registerTitle(RecorderKeysContext.class, TabSetting.TAB_TITLE_RECORDER_KEYS, TabGroup.STRIP);
        registerTitle(RecorderKeyGraphContext.class, TabSetting.TAB_TITLE_RECORDER_KEY_GRAPH, TabGroup.STRIP);
        registerTitle(SoundLibraryContext.class, TabSetting.TAB_TITLE_SOUND_LIBRARY, TabGroup.PANEL);
        registerTitle(SceneAssetsContext.class, TabSetting.TAB_TITLE_SCENE_ASSETS, TabGroup.PANEL);
        registerTitle(DialogueTrainerContext.class, TabSetting.TAB_TITLE_DIALOGUE_TRAINER, TabGroup.WINDOW);
        registerTitle(LanguageTrainerContext.class, TabSetting.TAB_TITLE_LANGUAGE_TRAINER, TabGroup.PANEL);
        registerTitle(LoreEditorContext.class, TabSetting.TAB_TITLE_LORE_EDITOR, TabGroup.PANEL);
        registerTitle(NoteLibraryContext.class, TabSetting.TAB_TITLE_NOTE_LIBRARY, TabGroup.PANEL);
        registerTitle(TransitionsContext.class, TabSetting.TAB_TITLE_TRANSITIONS, TabGroup.PANEL);
        registerTitle(FiltersContext.class, TabSetting.TAB_TITLE_FILTERS, TabGroup.PANEL);
    }

    private void registerTitle(
            Class<? extends ContextPackage> contentClass,
            String baseTitle,
            TabGroup tabGroup) {

        contentClass2BaseTitle.put(contentClass, baseTitle);
        contentClass2TabGroup.put(contentClass, tabGroup);
    }

    @Override
    protected void get() {

        windowManager = get(WindowManager.class);
        dockLayoutSystem = get(DockLayoutSystem.class);
        inputManager = get(InputManager.class);
        layoutManager = get(LayoutManager.class);
        activeWindowManager = get(ActiveWindowManager.class);
        inputManager.setAuthorityResolver(this::resolveContentWindow);
    }

    @Override
    protected void awake() {
        registerOsWindow(windowManager.getMainWindow());
    }

    @Override
    protected void update() {

        Object[] elements = openTabs.elements();
        int size = openTabs.size();

        for (int i = 0; i < size; i++)
            ((TabHandle) elements[i]).getTabContext().syncContent();
    }

    // Management \\

    public TabHandle openPreview(WindowInstance osWindowInstance) {
        return openTab(DevContext.class, osWindowInstance);
    }

    public TabHandle openHierarchy(WindowInstance osWindowInstance) {
        return openTab(HierarchyContext.class, osWindowInstance);
    }

    public TabHandle openProperties(WindowInstance osWindowInstance) {
        return openTab(PropertiesContext.class, osWindowInstance);
    }

    public TabHandle openLayers(WindowInstance osWindowInstance) {
        return openTab(LayersContext.class, osWindowInstance);
    }

    public TabHandle openPalette(WindowInstance osWindowInstance) {
        return openTab(PaletteContext.class, osWindowInstance);
    }

    public TabHandle openImageEditor(WindowInstance osWindowInstance) {
        return openTab(ImageEditorContext.class, osWindowInstance);
    }

    public TabHandle openItemEditor(WindowInstance osWindowInstance) {
        return openTab(ItemEditorContext.class, osWindowInstance);
    }

    public TabHandle openCharacterAppearance(WindowInstance osWindowInstance) {
        return openTab(CharacterAppearanceContext.class, osWindowInstance);
    }

    public TabHandle openCharacterEquipment(WindowInstance osWindowInstance) {
        return openTab(CharacterEquipmentContext.class, osWindowInstance);
    }

    public TabHandle openCharacterMesh(WindowInstance osWindowInstance) {
        return openTab(CharacterMeshContext.class, osWindowInstance);
    }

    public TabHandle openCharacterTopology(WindowInstance osWindowInstance) {
        return openTab(CharacterTopologyContext.class, osWindowInstance);
    }

    public TabHandle openCharacterSculpt(WindowInstance osWindowInstance) {
        return openTab(CharacterSculptContext.class, osWindowInstance);
    }

    public TabHandle openCharacterWeights(WindowInstance osWindowInstance) {
        return openTab(CharacterWeightsContext.class, osWindowInstance);
    }

    public TabHandle openCharacterPaint(WindowInstance osWindowInstance) {
        return openTab(CharacterPaintContext.class, osWindowInstance);
    }

    public TabHandle showCharacterPaint(WindowInstance osWindowInstance) {
        return showTab(CharacterPaintContext.class, osWindowInstance);
    }

    public TabHandle openCharacterRig(WindowInstance osWindowInstance) {
        return openTab(CharacterRigContext.class, osWindowInstance);
    }

    public TabHandle openCharacterUV(WindowInstance osWindowInstance) {
        return openTab(CharacterUVContext.class, osWindowInstance);
    }

    public TabHandle openCharacterHair(WindowInstance osWindowInstance) {
        return openTab(CharacterHairContext.class, osWindowInstance);
    }

    public TabHandle openMaterials(WindowInstance osWindowInstance) {
        return openTab(MaterialsContext.class, osWindowInstance);
    }

    public TabHandle openMaterialViewer(WindowInstance osWindowInstance) {
        return openTab(MaterialViewerContext.class, osWindowInstance);
    }

    public TabHandle openUVEditor(WindowInstance osWindowInstance) {
        return openTab(UVEditorContext.class, osWindowInstance);
    }

    public TabHandle openAnimationEditor(WindowInstance osWindowInstance) {
        return openTab(AnimationEditorContext.class, osWindowInstance);
    }

    public TabHandle openAnimationTreeGraph(WindowInstance osWindowInstance) {
        return openTab(AnimationTreeGraphContext.class, osWindowInstance);
    }

    public TabHandle openAnimationTreeEditor(WindowInstance osWindowInstance) {
        return openTab(AnimationTreeEditorContext.class, osWindowInstance);
    }

    public TabHandle openShipwright(WindowInstance osWindowInstance) {
        return openTab(ShipwrightContext.class, osWindowInstance);
    }

    public TabHandle openShipViewer(WindowInstance osWindowInstance) {
        return openTab(ShipViewerContext.class, osWindowInstance);
    }

    public TabHandle openShipDesigns(WindowInstance osWindowInstance) {
        return openTab(ShipDesignContext.class, osWindowInstance);
    }

    public TabHandle openStyleBuilder(WindowInstance osWindowInstance) {
        return openTab(StyleBuilderContext.class, osWindowInstance);
    }

    public TabHandle openWorldMap(WindowInstance osWindowInstance) {
        return openTab(WorldMapContext.class, osWindowInstance);
    }

    public TabHandle openWorldEditor(WindowInstance osWindowInstance) {
        return openTab(WorldEditorContext.class, osWindowInstance);
    }

    public TabHandle openSettlementPlanner(WindowInstance osWindowInstance) {
        return openTab(SettlementPlannerContext.class, osWindowInstance);
    }

    public TabHandle openCameraPlanner(WindowInstance osWindowInstance) {
        return openTab(CameraPlannerContext.class, osWindowInstance);
    }

    public TabHandle openTools(WindowInstance osWindowInstance) {
        return openTab(ToolsContext.class, osWindowInstance);
    }

    public TabHandle openBrushes(WindowInstance osWindowInstance) {
        return openTab(BrushesContext.class, osWindowInstance);
    }

    public TabHandle openStamps(WindowInstance osWindowInstance) {
        return openTab(StampsContext.class, osWindowInstance);
    }

    public TabHandle openBiomePlanner(WindowInstance osWindowInstance) {
        return openTab(BiomePlannerContext.class, osWindowInstance);
    }

    public TabHandle openBiomeViewer(WindowInstance osWindowInstance) {
        return openTab(BiomeViewerContext.class, osWindowInstance);
    }

    public TabHandle openTreePlanner(WindowInstance osWindowInstance) {
        return openTab(TreePlannerContext.class, osWindowInstance);
    }

    public TabHandle openArchitectureBuilder(WindowInstance osWindowInstance) {
        return openTab(ArchitectureBuilderContext.class, osWindowInstance);
    }

    public TabHandle openConstructEditor(WindowInstance osWindowInstance) {
        return openTab(ConstructEditorContext.class, osWindowInstance);
    }

    public TabHandle openConnections(WindowInstance osWindowInstance) {
        return openTab(ConnectionsContext.class, osWindowInstance);
    }

    public TabHandle openStructureTable(WindowInstance osWindowInstance) {
        return openTab(StructureTableContext.class, osWindowInstance);
    }

    public TabHandle openLayoutPlanner(WindowInstance osWindowInstance) {
        return openTab(LayoutPlannerContext.class, osWindowInstance);
    }

    public TabHandle openTreeViewer(WindowInstance osWindowInstance) {
        return openTab(TreeViewerContext.class, osWindowInstance);
    }

    public TabHandle openConsole(WindowInstance osWindowInstance) {
        return openTab(ConsoleContext.class, osWindowInstance);
    }

    public TabHandle openCommandConsole(WindowInstance osWindowInstance) {
        return openTab(CommandConsoleContext.class, osWindowInstance);
    }

    public TabHandle openProfiler(WindowInstance osWindowInstance) {
        return openTab(ProfilerContext.class, osWindowInstance);
    }

    public TabHandle openArpgViewer(WindowInstance osWindowInstance) {
        return openTab(ArpgViewerContext.class, osWindowInstance);
    }

    public TabHandle openRecorder(WindowInstance osWindowInstance) {
        return openTab(RecorderContext.class, osWindowInstance);
    }

    public TabHandle openTimeline(WindowInstance osWindowInstance) {
        return openTab(TimelineContext.class, osWindowInstance);
    }

    public TabHandle openRecorderKeys(WindowInstance osWindowInstance) {
        return openTab(RecorderKeysContext.class, osWindowInstance);
    }

    public TabHandle openRecorderKeyGraph(WindowInstance osWindowInstance) {
        return openTab(RecorderKeyGraphContext.class, osWindowInstance);
    }

    public TabHandle openSoundLibrary(WindowInstance osWindowInstance) {
        return openTab(SoundLibraryContext.class, osWindowInstance);
    }

    public TabHandle openSceneAssets(WindowInstance osWindowInstance) {
        return openTab(SceneAssetsContext.class, osWindowInstance);
    }

    public TabHandle openDialogueTrainer(WindowInstance osWindowInstance) {
        return openTab(DialogueTrainerContext.class, osWindowInstance);
    }

    public TabHandle openLanguageTrainer(WindowInstance osWindowInstance) {
        return openTab(LanguageTrainerContext.class, osWindowInstance);
    }

    public TabHandle openLoreEditor(WindowInstance osWindowInstance) {
        return openTab(LoreEditorContext.class, osWindowInstance);
    }

    public TabHandle openNoteLibrary(WindowInstance osWindowInstance) {
        return openTab(NoteLibraryContext.class, osWindowInstance);
    }

    public TabHandle openTransitions(WindowInstance osWindowInstance) {
        return openTab(TransitionsContext.class, osWindowInstance);
    }

    public TabHandle openFilters(WindowInstance osWindowInstance) {
        return openTab(FiltersContext.class, osWindowInstance);
    }

    public TabHandle showTab(
            Class<? extends ContextPackage> contentClass,
            WindowInstance osWindowInstance) {

        for (int i = 0; i < openTabs.size(); i++)
            if (openTabs.get(i).getContentContextClass() == contentClass && openTabs.get(i).isOpen()) {
                activateTab(openTabs.get(i));
                return openTabs.get(i);
            }

        return openTab(contentClass, osWindowInstance);
    }

    public TabHandle openTab(
            Class<? extends ContextPackage> contentClass,
            WindowInstance osWindowInstance) {

        if (contentClass == null)
            throwException("Cannot open a tab without a content context class.");

        String baseTitle = contentClass2BaseTitle.get(contentClass);

        if (baseTitle == null)
            throwException("Cannot open a tab of " + contentClass.getName() + ": it has no registered title.");

        if (!osWindow2DockRect.containsKey(osWindowInstance))
            throwException("Cannot open tab '" + baseTitle + "' on an unregistered editor OS window.");

        int instance = classInstanceCounter.getInt(contentClass) + 1;

        classInstanceCounter.put(contentClass, instance);

        String title = baseTitle + " " + instance;

        if (hasTab(title))
            throwException("Tab title collision: " + title);

        // Handle
        int tabID = RegistryUtility.registerID(
                tabName2TabID, tabID2TabHandle, title, EngineSetting.REGISTRY_INT_ID_COUNT);
        TabHandle tabHandle = create(TabHandle.class);

        tabHandle.constructor(new TabData(baseTitle, title, tabID, contentClass));

        // Chrome window
        WindowInstance tabWindowInstance = windowManager.createLogicalWindow(title, osWindowInstance);

        tabWindowInstance.setCaptureEligible(false);
        tabWindowInstance.setFocusIndependent(true);

        // Content window
        WindowInstance contentWindowInstance = windowManager.createLogicalWindow(title, osWindowInstance);

        contentWindowInstance.setCaptureEligible(true);

        // Contexts
        TabContext tabContext = internal.createContext(TabContext.class, tabWindowInstance);
        ContextPackage contentContext = internal.createContext(
                contentClass,
                contentWindowInstance,
                () -> closeCrashedTab(tabHandle));

        tabContext.linkContent(contentContext);
        tabContext.bringToFront();
        tabHandle.mount(tabContext);
        tabContext.setOwnerHandle(tabHandle);
        tabID2TabHandle.set(tabID, tabHandle);
        openTabs.add(tabHandle);
        activeWindowManager.openWindow(contentWindowInstance);
        placeNewTab(osWindowInstance, tabHandle);
        pushRects();
        notifyLayoutChanged();

        return tabHandle;
    }

    private void placeNewTab(WindowInstance osWindowInstance, TabHandle tabHandle) {

        DockNodeStruct leafDockNodeStruct = batching ? null : findGroupLeaf(osWindowInstance, tabHandle);

        if (leafDockNodeStruct == null)
            dockLayoutSystem.addTab(osWindowInstance, tabHandle);
        else
            dockLayoutSystem.stackTab(leafDockNodeStruct, tabHandle);

        if (!batching && contentClass2TabGroup.get(tabHandle.getContentContextClass()) == TabGroup.WINDOW)
            windowManager.setFocusedWindow(tabHandle.getWindow());
    }

    private DockNodeStruct findGroupLeaf(WindowInstance osWindowInstance, TabHandle newTabHandle) {

        TabGroup tabGroup = contentClass2TabGroup.get(newTabHandle.getContentContextClass());
        DockNodeStruct largestDockNodeStruct = null;

        for (int i = 0; i < openTabs.size(); i++) {

            TabHandle tabHandle = openTabs.get(i);

            if (tabHandle == newTabHandle || contentClass2TabGroup.get(tabHandle.getContentContextClass()) != tabGroup)
                continue;

            DockNodeStruct leafDockNodeStruct = dockLayoutSystem.findLeaf(osWindowInstance, tabHandle);

            if (leafDockNodeStruct == null)
                continue;

            if (activeWindowManager.isActive(tabHandle.getWindow()))
                return leafDockNodeStruct;

            if (largestDockNodeStruct == null
                    || leafDockNodeStruct.getW() * leafDockNodeStruct.getH()
                    > largestDockNodeStruct.getW() * largestDockNodeStruct.getH())
                largestDockNodeStruct = leafDockNodeStruct;
        }

        return largestDockNodeStruct;
    }

    public boolean isTabClass(Class<? extends ContextPackage> contentClass) {
        return contentClass2BaseTitle.containsKey(contentClass);
    }

    public void requestCloseTab(TabHandle tabHandle) {

        TabCloseGuard guard = contentWindow2CloseGuard.get(tabHandle.getTabContext().getContentContext().getWindow());

        if (guard == null || guard.allowClose())
            closeTab(tabHandle);
    }

    public void closeTabOf(WindowInstance contentWindowInstance) {

        TabHandle tabHandle = getTabHandleForContentWindow(contentWindowInstance);

        if (tabHandle != null)
            closeTab(tabHandle);
    }

    public void setCloseGuard(WindowInstance contentWindowInstance, TabCloseGuard guard) {
        contentWindow2CloseGuard.put(contentWindowInstance, guard);
    }

    public void closeTab(TabHandle tabHandle) {

        if (tabHandle == null)
            throwException("Cannot close a null tab handle.");

        if (!tabHandle.isOpen())
            throwException("Cannot close tab that is not open: " + tabHandle.getTabTitle());

        contentWindow2CloseGuard.remove(tabHandle.getTabContext().getContentContext().getWindow());

        WindowInstance osWindowInstance = tabHandle.getTabContext().getWindow().getGLWindow();

        tabHandle.getTabContext().getWindow().dispose();
        closeOsWindowIfEmpty(osWindowInstance);
        pushRects();
        notifyLayoutChanged();
    }

    private void closeCrashedTab(TabHandle tabHandle) {

        if (!tabHandle.isOpen())
            return;

        errorLog("Tab '" + tabHandle.getTabTitle() + "' crashed and was closed.");
        closeTab(tabHandle);
    }

    public void closeAll() {

        ObjectArrayList<WindowInstance> osWindows = new ObjectArrayList<>(osWindow2DockRect.keySet());

        for (int i = 0; i < osWindows.size(); i++)
            closeOsWindow(osWindows.get(i));

        ObjectArrayList<TabHandle> remaining = new ObjectArrayList<>(openTabs);

        for (int i = 0; i < remaining.size(); i++)
            closeTab(remaining.get(i));
    }

    public void deregisterTab(TabHandle tabHandle) {

        if (tabHandle == null || !openTabs.contains(tabHandle))
            return;

        tabName2TabID.removeInt(tabHandle.getTabTitle());
        tabID2TabHandle.set(tabHandle.getTabID(), null);
        openTabs.remove(tabHandle);
        activeWindowManager.closeWindow(tabHandle.getWindow());
        tabHandle.mount(null);
    }

    public void dockTab(
            TabHandle tabHandle,
            WindowInstance targetOsWindowInstance,
            DockNodeStruct leafDockNodeStruct,
            DropZone zone) {

        if (tabHandle == null)
            throwException("Cannot dock a null tab handle.");

        if (targetOsWindowInstance == null)
            throwException("Cannot dock tab '" + tabHandle.getTabTitle() + "' onto a null OS window.");

        WindowInstance sourceOsWindowInstance = tabHandle.getTabContext().getWindow().getGLWindow();

        tabHandle.getTabContext().moveTo(targetOsWindowInstance);

        if (leafDockNodeStruct != null)
            dockLayoutSystem.addTabToLeaf(leafDockNodeStruct, tabHandle, zone);
        else
            dockLayoutSystem.addTab(targetOsWindowInstance, tabHandle);

        closeOsWindowIfEmpty(sourceOsWindowInstance);
        pushRects();
        notifyLayoutChanged();
    }

    public void openSecondaryWindowForTab(TabHandle tabHandle) {
        dockTab(tabHandle, openSecondaryOsWindow(), null, null);
    }

    public void activateTab(TabHandle tabHandle) {

        if (tabHandle == null || !tabHandle.isOpen())
            throwException("Cannot show a tab that is not open.");

        DockNodeStruct leafDockNodeStruct =
                dockLayoutSystem.findLeaf(tabHandle.getTabContext().getWindow().getGLWindow(), tabHandle);

        if (leafDockNodeStruct == null)
            throwException("Cannot show tab '" + tabHandle.getTabTitle() + "' while it is out of every dock.");

        dockLayoutSystem.activateTab(leafDockNodeStruct, tabHandle);
        tabHandle.getTabContext().bringToFront();
        windowManager.setFocusedWindow(tabHandle.getWindow());
        pushRects();
        notifyLayoutChanged();
    }

    // OS Window Lifecycle \\

    public WindowInstance openSecondaryOsWindow() {

        WindowInstance osWindowInstance = windowManager.openWindow(
                EngineSetting.LAUNCHER_EDITOR_WINDOW_TITLE,
                EditorSecondaryWindowContext.class);

        registerOsWindow(osWindowInstance);

        return osWindowInstance;
    }

    private void registerOsWindow(WindowInstance osWindowInstance) {

        dockLayoutSystem.initWindow(osWindowInstance);
        osWindow2DockRect.put(osWindowInstance, new float[EngineSetting.RECT_COMPONENT_COUNT]);
        osWindowInstance.setDisposeListener(() -> {
            dockLayoutSystem.removeWindow(osWindowInstance);
            osWindow2DockRect.remove(osWindowInstance);
            notifyLayoutChanged();
        });
    }

    public boolean isOsWindowEmpty(WindowInstance osWindowInstance) {

        Object[] elements = openTabs.elements();
        int size = openTabs.size();

        for (int i = 0; i < size; i++) {
            TabHandle tabHandle = (TabHandle) elements[i];

            if (tabHandle.getTabContext().getWindow().getGLWindow() == osWindowInstance)
                return false;
        }

        return true;
    }

    public void closeOsWindowIfEmpty(WindowInstance osWindowInstance) {
        if (isOsWindowEmpty(osWindowInstance))
            closeOsWindow(osWindowInstance);
    }

    public void closeOsWindow(WindowInstance osWindowInstance) {

        if (osWindowInstance == null || osWindowInstance == windowManager.getMainWindow())
            return;

        windowManager.destroyOsWindow(osWindowInstance);
    }

    // Rect Propagation \\

    public void setDockRect(WindowInstance osWindowInstance, float x, float y, float w, float h) {

        float[] rect = osWindow2DockRect.get(osWindowInstance);

        if (rect == null)
            throwException("Dock rect published for an unregistered editor OS window.");

        if (rect[EngineSetting.RECT_X] == x && rect[EngineSetting.RECT_Y] == y
                && rect[EngineSetting.RECT_WIDTH] == w && rect[EngineSetting.RECT_HEIGHT] == h)
            return;

        rect[0] = x;
        rect[1] = y;
        rect[EngineSetting.RECT_WIDTH] = w;
        rect[EngineSetting.RECT_HEIGHT] = h;
        pushRects();
    }

    public void pushRects() {

        if (batching)
            return;

        computeAndPlaceRects();
    }

    private void computeAndPlaceRects() {

        for (Object2ObjectOpenHashMap.Entry<WindowInstance, float[]> entry : osWindow2DockRect
                .object2ObjectEntrySet()) {
            float[] dockRect = entry.getValue();

            if (dockRect[EngineSetting.RECT_WIDTH] <= 0 || dockRect[EngineSetting.RECT_HEIGHT] <= 0)
                continue;

            dockLayoutSystem.computeRects(
                    entry.getKey(),
                    dockRect[EngineSetting.RECT_X],
                    dockRect[EngineSetting.RECT_Y],
                    dockRect[EngineSetting.RECT_WIDTH],
                    dockRect[EngineSetting.RECT_HEIGHT]);
        }

        Object[] elements = openTabs.elements();
        int size = openTabs.size();

        for (int i = 0; i < size; i++) {
            TabHandle tabHandle = (TabHandle) elements[i];
            DockNodeStruct leafDockNodeStruct =
                    dockLayoutSystem.findLeaf(tabHandle.getTabContext().getWindow().getGLWindow(), tabHandle);

            if (leafDockNodeStruct != null)
                tabHandle.getTabContext().dockIn(leafDockNodeStruct);
        }
    }

    // Layout \\

    public void notifyLayoutChanged() {

        if (batching)
            return;

        layoutManager.notifyLayoutChanged();
    }

    public void beginBatch() {
        batching = true;
    }

    public void endBatch() {

        batching = false;
        computeAndPlaceRects();
    }

    public void resetCounters() {
        classInstanceCounter.clear();
    }

    // Lookup \\

    public TabHandle getTabHandleForWindow(WindowInstance windowInstance) {

        Object[] elements = openTabs.elements();
        int size = openTabs.size();

        for (int i = 0; i < size; i++) {
            TabHandle tabHandle = (TabHandle) elements[i];

            if (tabHandle.getTabContext().getWindow() == windowInstance)
                return tabHandle;
        }

        return null;
    }

    public TabHandle getTabHandleForContentWindow(WindowInstance contentWindowInstance) {

        for (int i = 0; i < openTabs.size(); i++)
            if (openTabs.get(i).getTabContext().getContentContext().getWindow() == contentWindowInstance)
                return openTabs.get(i);

        return null;
    }

    public ObjectArrayList<TabHandle> getStackOf(WindowInstance contentWindowInstance) {

        TabHandle tabHandle = getTabHandleForContentWindow(contentWindowInstance);

        if (tabHandle == null)
            return null;

        DockNodeStruct leafDockNodeStruct =
                dockLayoutSystem.findLeaf(tabHandle.getTabContext().getWindow().getGLWindow(), tabHandle);

        return leafDockNodeStruct != null ? leafDockNodeStruct.getTabs() : null;
    }

    public WindowInstance resolveContentWindow(WindowInstance windowInstance) {

        TabHandle tabHandle = getTabHandleForWindow(windowInstance);

        return tabHandle != null ? tabHandle.getWindow() : windowInstance;
    }

    public boolean hasTab(String name) {
        return RegistryUtility.getHandle(tabName2TabID, tabID2TabHandle, name) != null;
    }

    public int getTabIDFromTabName(String name) {

        if (!hasTab(name))
            throwException("Tab name not found: " + name);

        return tabName2TabID.getInt(name);
    }

    public TabHandle getTabHandleFromTabID(int id) {

        TabHandle tabHandle = RegistryUtility.getHandle(tabID2TabHandle, id);

        if (tabHandle == null)
            throwException("Tab ID not found: " + id);

        return tabHandle;
    }

    public TabHandle getTabHandleFromTabName(String name) {
        return getTabHandleFromTabID(getTabIDFromTabName(name));
    }

    public ObjectArrayList<TabHandle> getOpenTabs() {
        return openTabs;
    }
}

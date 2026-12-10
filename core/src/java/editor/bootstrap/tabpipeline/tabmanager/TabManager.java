package editor.bootstrap.tabpipeline.tabmanager;

import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.tabpipeline.docklayoutsystem.DockLayoutSystem;
import editor.bootstrap.tabpipeline.docknode.DockNodeStruct;
import editor.bootstrap.tabpipeline.layoutmanager.LayoutManager;
import editor.bootstrap.tabpipeline.tab.TabContext;
import editor.bootstrap.tabpipeline.tab.TabData;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import editor.bootstrap.tabpipeline.util.DropZone;
import editor.runtime.EditorSecondaryWindowContext;
import editor.runtime.EditorSetting;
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
import editor.runtime.layers.LayersContext;
import editor.runtime.layoutplanner.LayoutPlannerContext;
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
     * registration order and never reused. A tab's content may set a close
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
    // Dock Rects — one float[4] {x, y, w, h} per registered OS window
    private Object2ObjectOpenHashMap<WindowInstance, float[]> osWindow2DockRect;
    // Batch — suppresses pushRects()/notifyLayoutChanged() side effects while
    // many structural changes happen back to back
    private boolean batching;
    // Titles — the title every tab of a content class opens under, so a renamed tab reads its new name
    // wherever it opens, restored layouts included
    private Object2ObjectOpenHashMap<Class<? extends ContextPackage>, String> contentClass2BaseTitle;
    // Guards — the close guard of each content window that set one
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
        registerTitle(DevContext.class, EditorSetting.TAB_TITLE_PREVIEW);
        registerTitle(HierarchyContext.class, EditorSetting.TAB_TITLE_HIERARCHY);
        registerTitle(PropertiesContext.class, EditorSetting.TAB_TITLE_PROPERTIES);
        registerTitle(LayersContext.class, EditorSetting.TAB_TITLE_LAYERS);
        registerTitle(PaletteContext.class, EditorSetting.TAB_TITLE_PALETTE);
        registerTitle(ImageEditorContext.class, EditorSetting.TAB_TITLE_IMAGE_EDITOR);
        registerTitle(ItemEditorContext.class, EditorSetting.TAB_TITLE_ITEM_EDITOR);
        registerTitle(CharacterAppearanceContext.class, EditorSetting.TAB_TITLE_CHARACTER_APPEARANCE);
        registerTitle(CharacterEquipmentContext.class, EditorSetting.TAB_TITLE_CHARACTER_EQUIPMENT);
        registerTitle(CharacterMeshContext.class, EditorSetting.TAB_TITLE_CHARACTER_MESH);
        registerTitle(CharacterTopologyContext.class, EditorSetting.TAB_TITLE_CHARACTER_TOPOLOGY);
        registerTitle(CharacterSculptContext.class, EditorSetting.TAB_TITLE_CHARACTER_SCULPT);
        registerTitle(CharacterWeightsContext.class, EditorSetting.TAB_TITLE_CHARACTER_WEIGHTS);
        registerTitle(CharacterPaintContext.class, EditorSetting.TAB_TITLE_CHARACTER_PAINT);
        registerTitle(CharacterRigContext.class, EditorSetting.TAB_TITLE_CHARACTER_RIG);
        registerTitle(CharacterUVContext.class, EditorSetting.TAB_TITLE_CHARACTER_UV);
        registerTitle(CharacterHairContext.class, EditorSetting.TAB_TITLE_CHARACTER_HAIR);
        registerTitle(MaterialsContext.class, EditorSetting.TAB_TITLE_MATERIALS);
        registerTitle(MaterialViewerContext.class, EditorSetting.TAB_TITLE_MATERIAL_VIEWER);
        registerTitle(UVEditorContext.class, EditorSetting.TAB_TITLE_UV_EDITOR);
        registerTitle(AnimationEditorContext.class, EditorSetting.TAB_TITLE_ANIMATION_EDITOR);
        registerTitle(AnimationTreeGraphContext.class, EditorSetting.TAB_TITLE_ANIMATION_TREE_GRAPH);
        registerTitle(AnimationTreeEditorContext.class, EditorSetting.TAB_TITLE_ANIMATION_TREE_EDITOR);
        registerTitle(ShipwrightContext.class, EditorSetting.TAB_TITLE_SHIPWRIGHT);
        registerTitle(ShipDesignContext.class, EditorSetting.TAB_TITLE_SHIP_DESIGNS);
        registerTitle(StyleBuilderContext.class, EditorSetting.TAB_TITLE_STYLE_BUILDER);
        registerTitle(ShipViewerContext.class, EditorSetting.TAB_TITLE_SHIP_VIEWER);
        registerTitle(WorldMapContext.class, EditorSetting.TAB_TITLE_WORLD_MAP);
        registerTitle(WorldEditorContext.class, EditorSetting.TAB_TITLE_WORLD_EDITOR);
        registerTitle(SettlementPlannerContext.class, EditorSetting.TAB_TITLE_SETTLEMENT_PLANNER);
        registerTitle(CameraPlannerContext.class, EditorSetting.TAB_TITLE_CAMERA_PLANNER);
        registerTitle(ToolsContext.class, EditorSetting.TAB_TITLE_TOOLS);
        registerTitle(BrushesContext.class, EditorSetting.TAB_TITLE_BRUSHES);
        registerTitle(StampsContext.class, EditorSetting.TAB_TITLE_STAMPS);
        registerTitle(BiomePlannerContext.class, EditorSetting.TAB_TITLE_BIOME_PLANNER);
        registerTitle(BiomeViewerContext.class, EditorSetting.TAB_TITLE_BIOME_VIEWER);
        registerTitle(TreePlannerContext.class, EditorSetting.TAB_TITLE_TREE_PLANNER);
        registerTitle(ArchitectureBuilderContext.class, EditorSetting.TAB_TITLE_ARCHITECTURE_BUILDER);
        registerTitle(ConstructEditorContext.class, EditorSetting.TAB_TITLE_CONSTRUCT_EDITOR);
        registerTitle(ConnectionsContext.class, EditorSetting.TAB_TITLE_CONNECTIONS);
        registerTitle(StructureTableContext.class, EditorSetting.TAB_TITLE_STRUCTURE_TABLE);
        registerTitle(LayoutPlannerContext.class, EditorSetting.TAB_TITLE_LAYOUT_PLANNER);
        registerTitle(TreeViewerContext.class, EditorSetting.TAB_TITLE_TREE_VIEWER);
        registerTitle(ConsoleContext.class, EditorSetting.TAB_TITLE_CONSOLE);
        registerTitle(CommandConsoleContext.class, EditorSetting.TAB_TITLE_COMMAND_CONSOLE);
        registerTitle(ProfilerContext.class, EditorSetting.TAB_TITLE_PROFILER);
        registerTitle(ArpgViewerContext.class, EditorSetting.TAB_TITLE_ARPG_VIEWER);
        registerTitle(RecorderContext.class, EditorSetting.TAB_TITLE_RECORDER);
        registerTitle(TimelineContext.class, EditorSetting.TAB_TITLE_TIMELINE);
        registerTitle(RecorderKeysContext.class, EditorSetting.TAB_TITLE_RECORDER_KEYS);
        registerTitle(RecorderKeyGraphContext.class, EditorSetting.TAB_TITLE_RECORDER_KEY_GRAPH);
        registerTitle(SoundLibraryContext.class, EditorSetting.TAB_TITLE_SOUND_LIBRARY);
        registerTitle(SceneAssetsContext.class, EditorSetting.TAB_TITLE_SCENE_ASSETS);
        registerTitle(DialogueTrainerContext.class, EditorSetting.TAB_TITLE_DIALOGUE_TRAINER);
        registerTitle(NoteLibraryContext.class, EditorSetting.TAB_TITLE_NOTE_LIBRARY);
        registerTitle(TransitionsContext.class, EditorSetting.TAB_TITLE_TRANSITIONS);
        registerTitle(FiltersContext.class, EditorSetting.TAB_TITLE_FILTERS);
    }

    private void registerTitle(Class<? extends ContextPackage> contentClass, String baseTitle) {
        contentClass2BaseTitle.put(contentClass, baseTitle);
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
    public TabHandle openPreview(WindowInstance osWindow) {
        return openTab(DevContext.class, osWindow);
    }

    public TabHandle openHierarchy(WindowInstance osWindow) {
        return openTab(HierarchyContext.class, osWindow);
    }

    public TabHandle openProperties(WindowInstance osWindow) {
        return openTab(PropertiesContext.class, osWindow);
    }

    public TabHandle openLayers(WindowInstance osWindow) {
        return openTab(LayersContext.class, osWindow);
    }

    public TabHandle openPalette(WindowInstance osWindow) {
        return openTab(PaletteContext.class, osWindow);
    }

    public TabHandle openImageEditor(WindowInstance osWindow) {
        return openTab(ImageEditorContext.class, osWindow);
    }

    public TabHandle openItemEditor(WindowInstance osWindow) {
        return openTab(ItemEditorContext.class, osWindow);
    }

    public TabHandle openCharacterAppearance(WindowInstance osWindow) {
        return openTab(CharacterAppearanceContext.class, osWindow);
    }

    public TabHandle openCharacterEquipment(WindowInstance osWindow) {
        return openTab(CharacterEquipmentContext.class, osWindow);
    }

    public TabHandle openCharacterMesh(WindowInstance osWindow) {
        return openTab(CharacterMeshContext.class, osWindow);
    }

    public TabHandle openCharacterTopology(WindowInstance osWindow) {
        return openTab(CharacterTopologyContext.class, osWindow);
    }

    public TabHandle openCharacterSculpt(WindowInstance osWindow) {
        return openTab(CharacterSculptContext.class, osWindow);
    }

    public TabHandle openCharacterWeights(WindowInstance osWindow) {
        return openTab(CharacterWeightsContext.class, osWindow);
    }

    public TabHandle openCharacterPaint(WindowInstance osWindow) {
        return openTab(CharacterPaintContext.class, osWindow);
    }

    // The Paint tab brought forward, a new one opened only when none is
    public TabHandle showCharacterPaint(WindowInstance osWindow) {
        return showTab(CharacterPaintContext.class, osWindow);
    }

    public TabHandle openCharacterRig(WindowInstance osWindow) {
        return openTab(CharacterRigContext.class, osWindow);
    }

    public TabHandle openCharacterUV(WindowInstance osWindow) {
        return openTab(CharacterUVContext.class, osWindow);
    }

    public TabHandle openCharacterHair(WindowInstance osWindow) {
        return openTab(CharacterHairContext.class, osWindow);
    }

    public TabHandle openMaterials(WindowInstance osWindow) {
        return openTab(MaterialsContext.class, osWindow);
    }

    public TabHandle openMaterialViewer(WindowInstance osWindow) {
        return openTab(MaterialViewerContext.class, osWindow);
    }

    public TabHandle openUVEditor(WindowInstance osWindow) {
        return openTab(UVEditorContext.class, osWindow);
    }

    public TabHandle openAnimationEditor(WindowInstance osWindow) {
        return openTab(AnimationEditorContext.class, osWindow);
    }

    public TabHandle openAnimationTreeGraph(WindowInstance osWindow) {
        return openTab(AnimationTreeGraphContext.class, osWindow);
    }

    public TabHandle openAnimationTreeEditor(WindowInstance osWindow) {
        return openTab(AnimationTreeEditorContext.class, osWindow);
    }

    public TabHandle openShipwright(WindowInstance osWindow) {
        return openTab(ShipwrightContext.class, osWindow);
    }

    public TabHandle openShipViewer(WindowInstance osWindow) {
        return openTab(ShipViewerContext.class, osWindow);
    }

    public TabHandle openShipDesigns(WindowInstance osWindow) {
        return openTab(ShipDesignContext.class, osWindow);
    }

    public TabHandle openStyleBuilder(WindowInstance osWindow) {
        return openTab(StyleBuilderContext.class, osWindow);
    }

    public TabHandle openWorldMap(WindowInstance osWindow) {
        return openTab(WorldMapContext.class, osWindow);
    }

    public TabHandle openWorldEditor(WindowInstance osWindow) {
        return openTab(WorldEditorContext.class, osWindow);
    }

    public TabHandle openSettlementPlanner(WindowInstance osWindow) {
        return openTab(SettlementPlannerContext.class, osWindow);
    }

    public TabHandle openCameraPlanner(WindowInstance osWindow) {
        return openTab(CameraPlannerContext.class, osWindow);
    }

    public TabHandle openTools(WindowInstance osWindow) {
        return openTab(ToolsContext.class, osWindow);
    }

    public TabHandle openBrushes(WindowInstance osWindow) {
        return openTab(BrushesContext.class, osWindow);
    }

    public TabHandle openStamps(WindowInstance osWindow) {
        return openTab(StampsContext.class, osWindow);
    }

    public TabHandle openBiomePlanner(WindowInstance osWindow) {
        return openTab(BiomePlannerContext.class, osWindow);
    }

    public TabHandle openBiomeViewer(WindowInstance osWindow) {
        return openTab(BiomeViewerContext.class, osWindow);
    }

    public TabHandle openTreePlanner(WindowInstance osWindow) {
        return openTab(TreePlannerContext.class, osWindow);
    }

    public TabHandle openArchitectureBuilder(WindowInstance osWindow) {
        return openTab(ArchitectureBuilderContext.class, osWindow);
    }

    public TabHandle openConstructEditor(WindowInstance osWindow) {
        return openTab(ConstructEditorContext.class, osWindow);
    }

    public TabHandle openConnections(WindowInstance osWindow) {
        return openTab(ConnectionsContext.class, osWindow);
    }

    public TabHandle openStructureTable(WindowInstance osWindow) {
        return openTab(StructureTableContext.class, osWindow);
    }

    public TabHandle openLayoutPlanner(WindowInstance osWindow) {
        return openTab(LayoutPlannerContext.class, osWindow);
    }

    public TabHandle openTreeViewer(WindowInstance osWindow) {
        return openTab(TreeViewerContext.class, osWindow);
    }

    public TabHandle openConsole(WindowInstance osWindow) {
        return openTab(ConsoleContext.class, osWindow);
    }

    public TabHandle openCommandConsole(WindowInstance osWindow) {
        return openTab(CommandConsoleContext.class, osWindow);
    }

    public TabHandle openProfiler(WindowInstance osWindow) {
        return openTab(ProfilerContext.class, osWindow);
    }

    public TabHandle openArpgViewer(WindowInstance osWindow) {
        return openTab(ArpgViewerContext.class, osWindow);
    }

    public TabHandle openRecorder(WindowInstance osWindow) {
        return openTab(RecorderContext.class, osWindow);
    }

    public TabHandle openTimeline(WindowInstance osWindow) {
        return openTab(TimelineContext.class, osWindow);
    }

    public TabHandle openRecorderKeys(WindowInstance osWindow) {
        return openTab(RecorderKeysContext.class, osWindow);
    }

    public TabHandle openRecorderKeyGraph(WindowInstance osWindow) {
        return openTab(RecorderKeyGraphContext.class, osWindow);
    }

    public TabHandle openSoundLibrary(WindowInstance osWindow) {
        return openTab(SoundLibraryContext.class, osWindow);
    }

    public TabHandle openSceneAssets(WindowInstance osWindow) {
        return openTab(SceneAssetsContext.class, osWindow);
    }

    public TabHandle openDialogueTrainer(WindowInstance osWindow) {
        return openTab(DialogueTrainerContext.class, osWindow);
    }

    public TabHandle openNoteLibrary(WindowInstance osWindow) {
        return openTab(NoteLibraryContext.class, osWindow);
    }

    public TabHandle openTransitions(WindowInstance osWindow) {
        return openTab(TransitionsContext.class, osWindow);
    }

    public TabHandle openFilters(WindowInstance osWindow) {
        return openTab(FiltersContext.class, osWindow);
    }

    // The first open tab of a kind brought forward, or a new one opened when there is none
    public TabHandle showTab(
            Class<? extends ContextPackage> contentClass,
            WindowInstance osWindow) {

        for (int i = 0; i < openTabs.size(); i++)
            if (openTabs.get(i).getContentContextClass() == contentClass && openTabs.get(i).isOpen()) {
                activateTab(openTabs.get(i));
                return openTabs.get(i);
            }

        return openTab(contentClass, osWindow);
    }

    public TabHandle openTab(
            Class<? extends ContextPackage> contentClass,
            WindowInstance osWindow) {
        if (contentClass == null)
            throwException("Cannot open a tab without a content context class.");
        String baseTitle = contentClass2BaseTitle.get(contentClass);
        if (baseTitle == null)
            throwException("Cannot open a tab of " + contentClass.getName() + ": it has no registered title.");
        if (!osWindow2DockRect.containsKey(osWindow))
            throwException("Cannot open tab '" + baseTitle + "' on an unregistered editor OS window.");
        int instance = classInstanceCounter.getInt(contentClass) + 1;
        classInstanceCounter.put(contentClass, instance);
        String title = baseTitle + " " + instance;
        if (hasTab(title))
            throwException("Tab title collision: " + title);
        // Handle
        int tabID = RegistryUtility.registerID(
                tabName2TabID, tabID2TabHandle, title, EngineSetting.REGISTRY_INT_ID_COUNT);
        TabHandle handle = create(TabHandle.class);
        handle.constructor(new TabData(baseTitle, title, tabID, contentClass));
        // Chrome window
        WindowInstance tabWindow = windowManager.createLogicalWindow(title, osWindow);
        tabWindow.setCaptureEligible(false);
        tabWindow.setFocusIndependent(true);
        // Content window
        WindowInstance contentWindow = windowManager.createLogicalWindow(title, osWindow);
        contentWindow.setCaptureEligible(true);
        // Contexts
        TabContext tabContext = internal.createContext(TabContext.class, tabWindow);
        ContextPackage contentContext = internal.createContext(
                contentClass,
                contentWindow,
                () -> closeCrashedTab(handle));
        tabContext.linkContent(contentContext);
        tabContext.bringToFront();
        handle.mount(tabContext);
        tabContext.setOwnerHandle(handle);
        tabID2TabHandle.set(tabID, handle);
        openTabs.add(handle);
        activeWindowManager.openWindow(contentWindow);
        dockLayoutSystem.addTab(osWindow, handle);
        pushRects();
        notifyLayoutChanged();
        return handle;
    }

    public boolean isTabClass(Class<? extends ContextPackage> contentClass) {
        return contentClass2BaseTitle.containsKey(contentClass);
    }

    // Closes a tab as its chrome asks: only once its content's close guard, if it set one, allows it
    public void requestCloseTab(TabHandle handle) {
        TabCloseGuard guard = contentWindow2CloseGuard.get(handle.getTabContext().getContentContext().getWindow());
        if (guard == null || guard.allowClose())
            closeTab(handle);
    }

    // The tab whose content runs in a window closed without asking its guard
    public void closeTabOf(WindowInstance contentWindow) {

        TabHandle handle = getTabHandleForContentWindow(contentWindow);

        if (handle != null)
            closeTab(handle);
    }

    public void setCloseGuard(WindowInstance contentWindow, TabCloseGuard guard) {
        contentWindow2CloseGuard.put(contentWindow, guard);
    }

    public void closeTab(TabHandle handle) {
        if (handle == null)
            throwException("Cannot close a null tab handle.");
        if (!handle.isOpen())
            throwException("Cannot close tab that is not open: " + handle.getTabTitle());
        contentWindow2CloseGuard.remove(handle.getTabContext().getContentContext().getWindow());
        WindowInstance osWindow = handle.getTabContext().getWindow().getGLWindow();
        handle.getTabContext().getWindow().dispose();
        closeOsWindowIfEmpty(osWindow);
        pushRects();
        notifyLayoutChanged();
    }

    private void closeCrashedTab(TabHandle handle) {
        if (!handle.isOpen())
            return;
        errorLog("Tab '" + handle.getTabTitle() + "' crashed and was closed.");
        closeTab(handle);
    }

    public void closeAll() {
        ObjectArrayList<WindowInstance> osWindows = new ObjectArrayList<>(osWindow2DockRect.keySet());
        for (int i = 0; i < osWindows.size(); i++)
            closeOsWindow(osWindows.get(i));
        ObjectArrayList<TabHandle> remaining = new ObjectArrayList<>(openTabs);
        for (int i = 0; i < remaining.size(); i++)
            closeTab(remaining.get(i));
    }

    public void deregisterTab(TabHandle handle) {
        if (handle == null || !openTabs.contains(handle))
            return;
        tabName2TabID.removeInt(handle.getTabTitle());
        tabID2TabHandle.set(handle.getTabID(), null);
        openTabs.remove(handle);
        activeWindowManager.closeWindow(handle.getWindow());
        handle.mount(null);
    }

    public void dockTab(TabHandle handle, WindowInstance targetOsWindow, DockNodeStruct leaf, DropZone zone) {
        if (handle == null)
            throwException("Cannot dock a null tab handle.");
        if (targetOsWindow == null)
            throwException("Cannot dock tab '" + handle.getTabTitle() + "' onto a null OS window.");
        WindowInstance sourceOsWindow = handle.getTabContext().getWindow().getGLWindow();
        handle.getTabContext().moveTo(targetOsWindow);
        if (leaf != null)
            dockLayoutSystem.addTabToLeaf(leaf, handle, zone);
        else
            dockLayoutSystem.addTab(targetOsWindow, handle);
        closeOsWindowIfEmpty(sourceOsWindow);
        pushRects();
        notifyLayoutChanged();
    }

    public void openSecondaryWindowForTab(TabHandle handle) {
        dockTab(handle, openSecondaryOsWindow(), null, null);
    }

    public void activateTab(TabHandle handle) {
        if (handle == null || !handle.isOpen())
            throwException("Cannot show a tab that is not open.");
        DockNodeStruct leaf = dockLayoutSystem.findLeaf(handle.getTabContext().getWindow().getGLWindow(), handle);
        if (leaf == null)
            throwException("Cannot show tab '" + handle.getTabTitle() + "' while it is out of every dock.");
        dockLayoutSystem.activateTab(leaf, handle);
        handle.getTabContext().bringToFront();
        windowManager.setFocusedWindow(handle.getWindow());
        pushRects();
        notifyLayoutChanged();
    }

    // OS Window Lifecycle \\
    public WindowInstance openSecondaryOsWindow() {
        WindowInstance osWindow = windowManager.openWindow(
                EngineSetting.LAUNCHER_EDITOR_WINDOW_TITLE,
                EditorSecondaryWindowContext.class);
        registerOsWindow(osWindow);
        return osWindow;
    }

    private void registerOsWindow(WindowInstance osWindow) {
        dockLayoutSystem.initWindow(osWindow);
        osWindow2DockRect.put(osWindow, new float[4]);
        osWindow.setDisposeListener(() -> {
            dockLayoutSystem.removeWindow(osWindow);
            osWindow2DockRect.remove(osWindow);
            notifyLayoutChanged();
        });
    }

    public boolean isOsWindowEmpty(WindowInstance osWindow) {
        Object[] elements = openTabs.elements();
        int size = openTabs.size();
        for (int i = 0; i < size; i++) {
            TabHandle h = (TabHandle) elements[i];
            if (h.getTabContext().getWindow().getGLWindow() == osWindow)
                return false;
        }
        return true;
    }

    public void closeOsWindowIfEmpty(WindowInstance osWindow) {
        if (isOsWindowEmpty(osWindow))
            closeOsWindow(osWindow);
    }

    public void closeOsWindow(WindowInstance osWindow) {
        if (osWindow == null || osWindow == windowManager.getMainWindow())
            return;
        windowManager.destroyOsWindow(osWindow);
    }

    // Rect Propagation \\
    public void setDockRect(WindowInstance osWindow, float x, float y, float w, float h) {
        float[] rect = osWindow2DockRect.get(osWindow);
        if (rect == null)
            throwException("Dock rect published for an unregistered editor OS window.");
        if (rect[0] == x && rect[1] == y && rect[2] == w && rect[3] == h)
            return;
        rect[0] = x;
        rect[1] = y;
        rect[2] = w;
        rect[3] = h;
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
            float[] r = entry.getValue();
            if (r[2] <= 0 || r[3] <= 0)
                continue;
            dockLayoutSystem.computeRects(entry.getKey(), r[0], r[1], r[2], r[3]);
        }
        Object[] elements = openTabs.elements();
        int size = openTabs.size();
        for (int i = 0; i < size; i++) {
            TabHandle h = (TabHandle) elements[i];
            DockNodeStruct leaf = dockLayoutSystem.findLeaf(h.getTabContext().getWindow().getGLWindow(), h);
            if (leaf != null)
                h.getTabContext().dockIn(leaf);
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
    public TabHandle getTabHandleForWindow(WindowInstance window) {
        Object[] elements = openTabs.elements();
        int size = openTabs.size();
        for (int i = 0; i < size; i++) {
            TabHandle h = (TabHandle) elements[i];
            if (h.getTabContext().getWindow() == window)
                return h;
        }
        return null;
    }

    // The window a tab's content runs in for its chrome, else the window itself
    // The tab whose content runs in a window, null for a window no tab holds
    public TabHandle getTabHandleForContentWindow(WindowInstance contentWindow) {

        for (int i = 0; i < openTabs.size(); i++)
            if (openTabs.get(i).getTabContext().getContentContext().getWindow() == contentWindow)
                return openTabs.get(i);

        return null;
    }

    // The stack of tabs a content window's tab is docked in, null while it is out of every dock
    public ObjectArrayList<TabHandle> getStackOf(WindowInstance contentWindow) {

        TabHandle handle = getTabHandleForContentWindow(contentWindow);

        if (handle == null)
            return null;

        DockNodeStruct leaf = dockLayoutSystem.findLeaf(handle.getTabContext().getWindow().getGLWindow(), handle);

        return leaf != null ? leaf.getTabs() : null;
    }

    public WindowInstance resolveContentWindow(WindowInstance window) {
        TabHandle tab = getTabHandleForWindow(window);
        return tab != null ? tab.getWindow() : window;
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
        TabHandle handle = RegistryUtility.getHandle(tabID2TabHandle, id);
        if (handle == null)
            throwException("Tab ID not found: " + id);
        return handle;
    }

    public TabHandle getTabHandleFromTabName(String name) {
        return getTabHandleFromTabID(getTabIDFromTabName(name));
    }

    public ObjectArrayList<TabHandle> getOpenTabs() {
        return openTabs;
    }
}

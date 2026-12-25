package editor.bootstrap.shortcutpipeline.shortcutmanager;

import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ExportDialogBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.NameDialogBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.search.EditorSearchBranch;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings.EditorSettingsBranch;
import editor.bootstrap.shortcutpipeline.ShortcutSetting;
import editor.bootstrap.shortcutpipeline.shortcut.ShortcutData;
import editor.bootstrap.shortcutpipeline.shortcut.ShortcutHandle;
import editor.bootstrap.shortcutpipeline.util.ShortcutModifier;
import editor.bootstrap.shortcutpipeline.util.ShortcutUtility;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.input.Input;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShortcutManager extends ManagerPackage {

    /*
     * Owns every editor shortcut and is the one route from a key to the tool
     * it belongs to. Shortcuts load from ARPG, one tool's to a file, and are
     * registered by their qualified names. Each frame the active window, the
     * one ActiveWindowManager names whether or not the pointer is over it, is
     * matched to its context's shortcuts, and the first one pressed runs its
     * action through ElementHitSystem, exactly as a menu button would, inside
     * that context's crash boundary. A key pressed with the pointer over a
     * view, while a panel is active, makes the view active and runs a frame
     * later, once the view has read the pointer, so a tool picked in the
     * Tools tab is worked straight away. A tool reads a held shortcut by the ID its name
     * resolves to once, so a gesture's modifiers are bound in data like
     * every key. A shortcut kept to some canvases or tools runs, and is
     * hinted, only on those, so one key may do a different job on each and a
     * key a window keeps for one canvas stays the shared tool key on the
     * others. Two shortcuts of one tool on the same keys that reach the same
     * canvas and tool are rejected at load, and nothing is pressed while a dialog takes typed text or the
     * settings dialog is open. A shortcut rebound there takes its new keys in
     * place, under the same ID, once its file is saved. A file marked shared
     * holds keys that also work in every window ToolManager opens, the shared
     * tool keys, after that window's own, so a window's own key wins where the
     * two share one. The shortcuts that carry a hint are read out for the
     * hint bar through appendHints(), the window's own first, and a rebind
     * moves the revision so the bar reads them again. A window holding a modal gesture (a
     * transform under way, an option pulled with the pointer) reads that
     * gesture's keys itself, so none of its shortcuts runs until it lets go.
     */

    // Internal
    private ActiveWindowManager activeWindowManager;
    private WindowManager windowManager;
    private InputManager inputManager;
    private ToolManager toolManager;
    private ElementHitSystem elementHitSystem;
    private NameDialogBranch nameDialogBranch;
    private ExportDialogBranch exportDialogBranch;
    private EditorSettingsBranch editorSettingsBranch;
    private EditorSearchBranch editorSearchBranch;

    // Palette
    private Object2IntOpenHashMap<String> shortcutName2ShortcutID;
    private ObjectArrayList<ShortcutHandle> shortcutID2ShortcutHandle;
    private Object2ObjectOpenHashMap<Class<? extends ContextPackage>, ObjectArrayList<ShortcutHandle>>
            contextClass2PressedShortcuts;
    private Object2ObjectOpenHashMap<Class<? extends ContextPackage>, ObjectArrayList<ShortcutHandle>>
            contextClass2HintedShortcuts;
    private ObjectArrayList<Class<? extends ContextPackage>> sharedContextClasses;

    // Focus
    private ShortcutHandle awaitedShortcutHandle;
    private boolean focusMoved;

    // Gesture
    private WindowInstance gestureWindowInstance;

    // Status
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.shortcutName2ShortcutID = RegistryUtility.createNameIndex();
        this.shortcutID2ShortcutHandle = RegistryUtility.createPalette();
        this.contextClass2PressedShortcuts = new Object2ObjectOpenHashMap<>();
        this.contextClass2HintedShortcuts = new Object2ObjectOpenHashMap<>();
        this.sharedContextClasses = new ObjectArrayList<>();
        create(ShortcutLoader.class);
    }

    @Override
    protected void get() {

        this.activeWindowManager = get(ActiveWindowManager.class);
        this.windowManager = get(WindowManager.class);
        this.inputManager = get(InputManager.class);
        this.toolManager = get(ToolManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
        this.exportDialogBranch = get(ExportDialogBranch.class);
        this.editorSettingsBranch = get(EditorSettingsBranch.class);
        this.editorSearchBranch = get(EditorSearchBranch.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    int registerShortcutName(String shortcutName) {
        return RegistryUtility.registerID(
                shortcutName2ShortcutID, shortcutID2ShortcutHandle, shortcutName,
                EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    void addShortcutHandle(ShortcutHandle shortcutHandle) {

        int shortcutID = shortcutHandle.getShortcutID();

        if (shortcutID2ShortcutHandle.get(shortcutID) != null)
            throwException("Duplicate shortcut name: '" + shortcutHandle.getShortcutName()
                    + "' is declared more than once — every shortcut name must be unique in its file");

        shortcutID2ShortcutHandle.set(shortcutID, shortcutHandle);

        if (shortcutHandle.hasAction())
            addPressedShortcut(shortcutHandle);

        if (shortcutHandle.getHint() != null)
            findOrCreateShortcuts(contextClass2HintedShortcuts, shortcutHandle.getContextClass()).add(shortcutHandle);
    }

    void shareContext(Class<? extends ContextPackage> contextClass) {
        if (!sharedContextClasses.contains(contextClass))
            sharedContextClasses.add(contextClass);
    }

    private void addPressedShortcut(ShortcutHandle shortcutHandle) {

        elementHitSystem.verifyAction(shortcutHandle.getActionClass(), shortcutHandle.getActionMethod());

        ObjectArrayList<ShortcutHandle> pressedShortcuts = findOrCreateShortcuts(
                contextClass2PressedShortcuts, shortcutHandle.getContextClass());

        ShortcutHandle clashShortcutHandle = findPressedClash(
                shortcutHandle,
                shortcutHandle.getKey(),
                shortcutHandle.getModifiers());

        if (clashShortcutHandle != null)
            throwException("Shortcuts '" + clashShortcutHandle.getShortcutName() + "' and '"
                    + shortcutHandle.getShortcutName() + "' are both pressed with the same keys in one tool.");

        pressedShortcuts.add(shortcutHandle);
    }

    private ObjectArrayList<ShortcutHandle> findOrCreateShortcuts(
            Object2ObjectOpenHashMap<Class<? extends ContextPackage>, ObjectArrayList<ShortcutHandle>> shortcuts,
            Class<? extends ContextPackage> contextClass) {

        ObjectArrayList<ShortcutHandle> contextShortcuts = shortcuts.get(contextClass);

        if (contextShortcuts == null) {
            contextShortcuts = new ObjectArrayList<>();
            shortcuts.put(contextClass, contextShortcuts);
        }

        return contextShortcuts;
    }

    public void rebindShortcut(int shortcutID, int key, int modifiers) {

        ShortcutHandle shortcutHandle = getShortcutHandleFromShortcutID(shortcutID);
        ShortcutData shortcutData = shortcutHandle.getShortcutData();

        if (shortcutHandle.hasAction() && key == EngineSetting.INDEX_NOT_FOUND)
            throwException("Shortcut '" + shortcutHandle.getShortcutName() + "' is pressed, so it needs a key.");

        if (key == EngineSetting.INDEX_NOT_FOUND && modifiers == ShortcutSetting.SHORTCUT_MODIFIERS_NONE)
            throwException("Shortcut '" + shortcutHandle.getShortcutName()
                    + "' is held, so it needs a key or a modifier to hold.");

        ShortcutHandle clashShortcutHandle = findPressedClash(shortcutHandle, key, modifiers);

        if (clashShortcutHandle != null)
            throwException("Shortcut '" + shortcutHandle.getShortcutName() + "' cannot take the keys of '"
                    + clashShortcutHandle.getShortcutName() + "' in the same tool.");

        shortcutHandle.constructor(new ShortcutData(
                shortcutData.getShortcutName(),
                shortcutData.getShortcutID(),
                shortcutData.getContextClass(),
                key,
                modifiers,
                shortcutData.getActionClass(),
                shortcutData.getActionMethod(),
                shortcutData.getActionArg(),
                shortcutData.isRepeat(),
                shortcutData.getHint(),
                shortcutData.getCanvasMask(),
                shortcutData.getToolMask()));
        revision++;
    }

    // Update \\

    @Override
    protected void update() {

        this.focusMoved = !isWithheld() && gestureWindowInstance == null && focusView();

        WindowInstance windowInstance = activeWindowManager.getActiveWindow();

        if (windowInstance == null || windowInstance.getContext() == null || isWithheld()
                || windowInstance == gestureWindowInstance)
            return;

        if (awaitedShortcutHandle != null) {

            ShortcutHandle shortcutHandle = awaitedShortcutHandle;

            this.awaitedShortcutHandle = null;
            runShortcut(shortcutHandle, windowInstance);
            return;
        }

        Input input = inputManager.getRawInput(windowInstance);
        int heldModifiers = ShortcutModifier.resolveHeld(input);
        ToolCanvas canvas = toolManager.getWindowCanvas(windowInstance);
        ObjectArrayList<ShortcutHandle> ownShortcuts = findShortcuts(
                contextClass2PressedShortcuts, windowInstance.getContext().getClass());

        if (runPressed(ownShortcuts, windowInstance, canvas, input, heldModifiers)
                || !toolManager.isToolWindow(windowInstance))
            return;

        ToolCanvas targetCanvas = canvas != null ? canvas : toolManager.getCanvas();

        for (int i = 0; i < sharedContextClasses.size(); i++) {

            ObjectArrayList<ShortcutHandle> sharedShortcuts = contextClass2PressedShortcuts.get(
                    sharedContextClasses.get(i));

            if (runPressed(sharedShortcuts, windowInstance, targetCanvas, input, heldModifiers))
                return;
        }
    }

    private boolean focusView() {

        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();

        if (hoveredWindowInstance == null
                || toolManager.getWindowCanvas(hoveredWindowInstance) == null
                || toolManager.getWindowCanvas(activeWindowManager.getActiveWindow()) != null
                || !isAnyKeyClicked(inputManager.getRawInput(hoveredWindowInstance)))
            return false;

        windowManager.setFocusedWindow(hoveredWindowInstance);

        return true;
    }

    private boolean isAnyKeyClicked(Input input) {

        for (int i = 0; i < EngineSetting.INPUT_KEY_CODE_COUNT; i++)
            if (input.isKeyClicked(i))
                return true;

        return false;
    }

    private ObjectArrayList<ShortcutHandle> findShortcuts(
            Object2ObjectOpenHashMap<Class<? extends ContextPackage>, ObjectArrayList<ShortcutHandle>> shortcuts,
            Class<?> contextClass) {

        for (Class<?> type = contextClass; type != null; type = type.getSuperclass()) {

            ObjectArrayList<ShortcutHandle> contextShortcuts = shortcuts.get(type);

            if (contextShortcuts != null)
                return contextShortcuts;
        }

        return null;
    }

    private boolean runPressed(
            ObjectArrayList<ShortcutHandle> pressedShortcuts,
            WindowInstance windowInstance,
            ToolCanvas canvas,
            Input input,
            int heldModifiers) {

        if (pressedShortcuts == null)
            return false;

        EditorTool tool = canvas != null ? toolManager.getTool(canvas) : null;

        for (int i = 0; i < pressedShortcuts.size(); i++) {

            ShortcutHandle shortcutHandle = pressedShortcuts.get(i);

            if (!shortcutHandle.isPressed(input, heldModifiers) || !shortcutHandle.reaches(canvas, tool))
                continue;

            if (focusMoved)
                this.awaitedShortcutHandle = shortcutHandle;
            else
                runShortcut(shortcutHandle, windowInstance);

            return true;
        }

        return false;
    }

    private void runShortcut(ShortcutHandle shortcutHandle, WindowInstance windowInstance) {
        elementHitSystem.executeAction(
                shortcutHandle.getActionClass(),
                shortcutHandle.getActionMethod(),
                shortcutHandle.getActionArg(),
                windowInstance);
    }

    // Gestures \\

    public void holdGesture(WindowInstance windowInstance) {
        this.gestureWindowInstance = windowInstance;
    }

    public void releaseGesture(WindowInstance windowInstance) {
        if (gestureWindowInstance == windowInstance)
            this.gestureWindowInstance = null;
    }

    private boolean isWithheld() {
        return nameDialogBranch.isOpen()
                || exportDialogBranch.isOpen()
                || editorSettingsBranch.isOpen()
                || editorSearchBranch.isFocused();
    }

    // Hints \\

    public void appendHints(
            StringBuilder textStringBuilder,
            WindowInstance windowInstance,
            ToolCanvas canvas,
            EditorTool tool) {

        if (windowInstance == null || windowInstance.getContext() == null)
            return;

        appendHints(textStringBuilder,
                findShortcuts(contextClass2HintedShortcuts, windowInstance.getContext().getClass()),
                canvas, tool);

        if (!toolManager.isToolWindow(windowInstance))
            return;

        for (int i = 0; i < sharedContextClasses.size(); i++)
            appendHints(textStringBuilder, contextClass2HintedShortcuts.get(sharedContextClasses.get(i)), canvas, tool);
    }

    private void appendHints(
            StringBuilder textStringBuilder,
            ObjectArrayList<ShortcutHandle> hintedShortcuts,
            ToolCanvas canvas,
            EditorTool tool) {

        if (hintedShortcuts == null)
            return;

        for (int i = 0; i < hintedShortcuts.size(); i++) {

            ShortcutHandle shortcutHandle = hintedShortcuts.get(i);

            if (!shortcutHandle.reaches(canvas, tool))
                continue;

            if (!textStringBuilder.isEmpty())
                textStringBuilder.append(ShortcutSetting.HINT_BAR_ENTRY_SEPARATOR);

            ShortcutUtility.appendChord(textStringBuilder, shortcutHandle.getKey(), shortcutHandle.getModifiers());
            textStringBuilder.append(ShortcutSetting.HINT_BAR_KEY_SEPARATOR).append(shortcutHandle.getHint());
        }
    }

    // Accessible \\

    public ShortcutHandle findPressedClash(ShortcutHandle shortcutHandle, int key, int modifiers) {

        if (!shortcutHandle.hasAction())
            return null;

        ObjectArrayList<ShortcutHandle> pressedShortcuts = contextClass2PressedShortcuts.get(
                shortcutHandle.getContextClass());

        if (pressedShortcuts == null)
            return null;

        for (int i = 0; i < pressedShortcuts.size(); i++) {

            ShortcutHandle otherShortcutHandle = pressedShortcuts.get(i);

            if (otherShortcutHandle != shortcutHandle && otherShortcutHandle.getKey() == key
                    && otherShortcutHandle.getModifiers() == modifiers
                    && otherShortcutHandle.sharesReach(shortcutHandle))
                return otherShortcutHandle;
        }

        return null;
    }

    public int getRevision() {
        return revision;
    }

    public int getShortcutIDCount() {
        return shortcutID2ShortcutHandle.size();
    }

    public boolean hasShortcut(String shortcutName) {
        return RegistryUtility.getHandle(shortcutName2ShortcutID, shortcutID2ShortcutHandle, shortcutName) != null;
    }

    public int getShortcutIDFromShortcutName(String shortcutName) {

        if (!hasShortcut(shortcutName))
            throwException("Shortcut not found: \"" + shortcutName + "\"");

        return shortcutName2ShortcutID.getInt(shortcutName);
    }

    public ShortcutHandle getShortcutHandleFromShortcutID(int shortcutID) {

        ShortcutHandle shortcutHandle = RegistryUtility.getHandle(shortcutID2ShortcutHandle, shortcutID);

        if (shortcutHandle == null)
            throwException("Shortcut ID not found: " + shortcutID);

        return shortcutHandle;
    }

    public boolean isPressed(int shortcutID, WindowInstance windowInstance) {

        Input input = inputManager.getRawInput(windowInstance);

        return getShortcutHandleFromShortcutID(shortcutID).isPressed(input, ShortcutModifier.resolveHeld(input));
    }

    public boolean isHeld(int shortcutID, WindowInstance windowInstance) {

        Input input = inputManager.getRawInput(windowInstance);

        return getShortcutHandleFromShortcutID(shortcutID).isHeld(input, ShortcutModifier.resolveHeld(input));
    }
}

package editor.bootstrap.tabpipeline.tabmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.SystemPackage;

public class EditorHintBarSystem extends SystemPackage {

    /*
     * Owns the hint bar along the foot of the editor's main window: the
     * active window named in parentheses, then the keys of that window
     * alone, on the canvas it works on and with the tool chosen there, each
     * read out from its shortcut file's hints by
     * ShortcutManager. The bar is read out again only when the active
     * window, its canvas, its tool or a shortcut's keys change, never while
     * they hold.
     */

    // Internal
    private ActiveWindowManager activeWindowManager;
    private ToolManager toolManager;
    private ShortcutManager shortcutManager;
    private EditorDockSystem editorDockSystem;

    // Bar
    private ElementInstance elementInstance;
    private StringBuilder stringBuilder;

    // Shown
    private WindowInstance windowInstance;
    private ToolCanvas shownCanvas;
    private EditorTool shownTool;
    private int shownActiveRevision;
    private int shownShortcutRevision;

    // Internal \\

    @Override
    protected void create() {

        // Bar
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.activeWindowManager = get(ActiveWindowManager.class);
        this.toolManager = get(ToolManager.class);
        this.shortcutManager = get(ShortcutManager.class);
        this.editorDockSystem = get(EditorDockSystem.class);
    }

    @Override
    protected void start() {

        this.elementInstance = editorDockSystem.getBaseMenu().getEntryPoint(TabSetting.HINT_BAR_ENTRY_LABEL);
        showHints();
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowWindowInstance = activeWindowManager.getActiveWindow();
        ToolCanvas canvas = toolManager.getWindowCanvas(windowWindowInstance);
        EditorTool tool = canvas != null ? toolManager.getTool(canvas) : null;

        if (windowWindowInstance == windowInstance
                && canvas == shownCanvas
                && tool == shownTool
                && activeWindowManager.getRevision() == shownActiveRevision
                && shortcutManager.getRevision() == shownShortcutRevision)
            return;

        showHints();
    }

    private void showHints() {

        this.windowInstance = activeWindowManager.getActiveWindow();
        this.shownCanvas = toolManager.getWindowCanvas(windowInstance);
        this.shownTool = shownCanvas != null ? toolManager.getTool(shownCanvas) : null;
        this.shownActiveRevision = activeWindowManager.getRevision();
        this.shownShortcutRevision = shortcutManager.getRevision();

        stringBuilder.setLength(0);
        appendContext(activeWindowManager.getWindowTitle(windowInstance));
        shortcutManager.appendHints(stringBuilder, windowInstance, shownCanvas, shownTool);
        elementInstance.setFontText(stringBuilder.toString());
    }

    private void appendContext(String windowTitle) {

        if (windowTitle == null)
            return;

        stringBuilder.append(TabSetting.HINT_BAR_CONTEXT_OPEN).append(windowTitle).append(TabSetting.CONTEXT_CLOSE);
    }
}

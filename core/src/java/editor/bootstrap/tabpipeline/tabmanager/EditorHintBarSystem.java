package editor.bootstrap.tabpipeline.tabmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class EditorHintBarSystem extends SystemPackage {

    /*
     * Owns the hint bar along the foot of the editor's main window: the
     * active window named in parentheses, then the keys of that window
     * alone, on the canvas it works on and with the tool chosen there, each
     * read out from its shortcut file's hints by
     * ShortcutManager. The bar is read out again only when the active
     * window, its canvas, its tool or a shortcut's keys change, never while
     * they hold. What a tool last did or refused takes the bar for a few
     * seconds, whole and in the plain text colour, then the keys return.
     */

    // Internal
    private ActiveWindowManager activeWindowManager;
    private ToolManager toolManager;
    private ShortcutManager shortcutManager;
    private EditorDockSystem editorDockSystem;
    private EditorMessageManager editorMessageManager;

    // Bar
    private ElementInstance elementInstance;
    private StringBuilder stringBuilder;
    private MenuColorStruct messageMenuColorStruct;

    // Shown
    private WindowInstance windowInstance;
    private ToolCanvas shownCanvas;
    private EditorTool shownTool;
    private int shownActiveRevision;
    private int shownShortcutRevision;
    private int shownMessageRevision;
    private float messageSeconds;

    // Internal \\

    @Override
    protected void create() {

        // Bar
        this.stringBuilder = new StringBuilder();
        this.messageMenuColorStruct = new MenuColorStruct(ThemeColor.TEXT, EngineSetting.COLOR_CHANNEL_MAX);
    }

    @Override
    protected void get() {

        this.activeWindowManager = get(ActiveWindowManager.class);
        this.toolManager = get(ToolManager.class);
        this.shortcutManager = get(ShortcutManager.class);
        this.editorDockSystem = get(EditorDockSystem.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void start() {

        this.elementInstance = editorDockSystem.getBaseMenu().getEntryPoint(TabSetting.HINT_BAR_ENTRY_LABEL);
        showHints();
    }

    // Update \\

    @Override
    protected void update() {

        if (editorMessageManager.getRevision() != shownMessageRevision)
            showMessage();

        if (messageSeconds > 0f) {
            tickMessage();
            return;
        }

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

    private void showMessage() {

        this.shownMessageRevision = editorMessageManager.getRevision();
        this.messageSeconds = TabSetting.HINT_BAR_MESSAGE_SECONDS;
        elementInstance.setColorOverride(messageMenuColorStruct);
        elementInstance.setFontText(editorMessageManager.getMessage());
    }

    private void tickMessage() {

        this.messageSeconds -= internal.getDeltaTime();

        if (messageSeconds > 0f)
            return;

        elementInstance.setColorOverride(null);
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

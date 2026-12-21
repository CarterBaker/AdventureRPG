package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import engine.root.SystemPackage;
import engine.util.log.LogLevel;
import engine.util.log.LogLineStruct;
import engine.util.log.LogUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConsolePanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and mirrors the session log into
     * the console menu. Each frame it injects the lines written since the last
     * one, keeps the newest lines on screen up to the console's limit, and
     * follows the newest line until the list is scrolled up.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;

    // Lines
    private ObjectArrayList<LogLineStruct> pendingLines;
    private ObjectArrayList<ElementInstance> lineElements;
    private long nextLine;

    // Scroll
    private boolean following;
    private float followedScrollY;

    // Internal \\

    @Override
    protected void create() {

        // Lines
        this.pendingLines = new ObjectArrayList<>();
        this.lineElements = new ObjectArrayList<>();

        // Scroll
        this.following = true;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(CommandSetting.CONSOLE_MENU_CONSOLE, windowInstance);
        this.elementInstance = menuInstance.getEntryPoint(CommandSetting.CONSOLE_ENTRY_LINES);

        if (elementInstance == null)
            throwException("Console menu '" + CommandSetting.CONSOLE_MENU_CONSOLE + "' has no line list entry point.");
    }

    // Update \\

    @Override
    protected void update() {

        pullLines();
        followNewestLine();
    }

    private void pullLines() {

        this.nextLine = LogUtility.copyLines(nextLine, pendingLines);

        for (int i = Math.max(0, pendingLines.size() - CommandSetting.CONSOLE_MAX_LINES); i < pendingLines.size(); i++)
            injectLine(pendingLines.get(i));

        while (lineElements.size() > CommandSetting.CONSOLE_MAX_LINES)
            menuManager.eject(menuInstance, CommandSetting.CONSOLE_ENTRY_LINES, lineElements.remove(0));
    }

    private void injectLine(LogLineStruct logLineStruct) {

        String template = logLineStruct.getLogLevel() == LogLevel.ERROR
                ? CommandSetting.CONSOLE_MENU_LINE_ERROR
                : CommandSetting.CONSOLE_MENU_LINE;
        String text = LogUtility.formatLine(logLineStruct)
                .replace(CommandSetting.CONSOLE_TAB_CHARACTER, CommandSetting.CONSOLE_TAB_REPLACEMENT);

        lineElements.add(menuManager.inject(
                menuInstance,
                CommandSetting.CONSOLE_ENTRY_LINES,
                template,
                element -> element.setFontText(text)));
    }

    private void followNewestLine() {

        float scrollY = elementInstance.getScrollY();

        if (scrollY < followedScrollY)
            following = false;

        if (scrollY >= elementInstance.getMaxScrollY())
            following = true;

        if (following)
            elementInstance.setScrollY(elementInstance.getMaxScrollY());

        this.followedScrollY = elementInstance.getScrollY();
    }

    // Accessible \\

    public void clear() {

        for (int i = 0; i < lineElements.size(); i++)
            menuManager.eject(menuInstance, CommandSetting.CONSOLE_ENTRY_LINES, lineElements.get(i));

        lineElements.clear();
        this.following = true;
    }
}

package editor.bootstrap.infopipeline.infomanager;

import java.io.File;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.infopipeline.InfoSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ArpgViewerPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the selected file in
     * the viewer menu. Whenever InfoManager's revision moves it reads the
     * selected file from disk, formats the decoded tree as text, and injects
     * one line per row, or the reason the file could not be read.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private InfoManager infoManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;

    // Lines
    private ObjectArrayList<ElementInstance> lineElements;
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // Lines
        this.lineElements = new ObjectArrayList<>();
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.infoManager = get(InfoManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(InfoSetting.ARPG_VIEWER_MENU_ARPG_VIEWER, windowInstance);
        this.elementInstance = menuInstance.getEntryPoint(InfoSetting.ARPG_VIEWER_ENTRY_LINES);

        if (elementInstance == null)
            throwException("ARPG viewer menu '" + InfoSetting.ARPG_VIEWER_MENU_ARPG_VIEWER
                    + "' has no line list entry point.");
    }

    // Update \\

    @Override
    protected void update() {

        if (infoManager.getRevision() == shownRevision)
            return;

        this.shownRevision = infoManager.getRevision();
        showFile(infoManager.getSelectedFile());
    }

    private void showFile(File file) {

        clearLines();

        if (file == null) {
            setTitleText(InfoSetting.ARPG_VIEWER_TITLE_NO_SELECTION);
            injectLine(InfoSetting.ARPG_VIEWER_MESSAGE_NO_SELECTION, false);
            return;
        }

        setTitleText(file.getPath());

        if (!file.isFile()) {
            injectLine(InfoSetting.ARPG_VIEWER_MESSAGE_NOT_ON_DISK, false);
            return;
        }

        try {
            injectLines(ArpgUtility.formatText(ArpgUtility.readObject(file)));
        } catch (InternalException e) {
            injectLine(e.getMessage(), true);
        }
    }

    // Lines \\

    private void injectLines(String text) {

        String[] lines = text.split(InfoSetting.ARPG_VIEWER_LINE_SEPARATOR);

        lineElements.ensureCapacity(lines.length);

        for (int i = 0; i < lines.length; i++)
            injectLine(lines[i], false);
    }

    private void injectLine(String text, boolean error) {

        String template = error
                ? InfoSetting.ARPG_VIEWER_MENU_LINE_ERROR
                : InfoSetting.ARPG_VIEWER_MENU_LINE;

        lineElements.add(menuManager.inject(
                menuInstance,
                InfoSetting.ARPG_VIEWER_ENTRY_LINES,
                template,
                element -> element.setFontText(text)));
    }

    private void clearLines() {

        for (int i = 0; i < lineElements.size(); i++)
            menuManager.eject(menuInstance, InfoSetting.ARPG_VIEWER_ENTRY_LINES, lineElements.get(i));

        lineElements.clear();
        elementInstance.setScrollY(0f);
    }

    // Utility \\

    private void setTitleText(String text) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(InfoSetting.ARPG_VIEWER_ENTRY_TITLE);

        if (elementInstance != null)
            elementInstance.setFontText(text);
    }
}

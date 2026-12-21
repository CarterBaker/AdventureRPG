package editor.bootstrap.sceneassetspipeline.sceneassetsmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.sceneassetspipeline.SceneAssetsSetting;
import editor.bootstrap.sceneassetspipeline.sceneassets.SceneAssetRowStruct;
import editor.bootstrap.sceneassetspipeline.sceneassets.SceneAssetSectionStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class SceneAssetsPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the scene's assets.
     * Every frame it keeps the scene watched, so a Dev window feeds it only
     * while a Scene Assets tab is open; when the revision moves it refills
     * the list — a head for every section that holds anything, with how many
     * it holds, pressed to open or close it, and beneath an opened one a row
     * for each asset beside what it says of it, a row naming content pressed
     * to open it in the Properties tab.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private SceneAssetsManager sceneAssetsManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;

    // State
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.sceneAssetsManager = get(SceneAssetsManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(SceneAssetsSetting.SCENE_ASSETS_MENU, windowInstance);
        this.elementInstance = requireEntryPoint(SceneAssetsSetting.ENTRY_TITLE);

        requireEntryPoint(SceneAssetsSetting.ENTRY_ROWS);
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException("Scene assets menu '" + SceneAssetsSetting.SCENE_ASSETS_MENU + "' has no entry point "
                    + entryPoint + ".");

        return elementInstance;
    }

    // Update \\

    @Override
    protected void update() {

        sceneAssetsManager.watch();

        if (sceneAssetsManager.getRevision() == shownRevision)
            return;

        this.shownRevision = sceneAssetsManager.getRevision();
        refreshRows();
    }

    // Rows \\

    private void refreshRows() {

        menuManager.ejectAll(menuInstance, SceneAssetsSetting.ENTRY_ROWS);
        elementInstance.setFontText(String.format(SceneAssetsSetting.FORMAT_TITLE, sceneAssetsManager.getStatusText()));

        if (!sceneAssetsManager.isOwned()) {
            injectText(SceneAssetsSetting.TEXT_HINT_OPEN_DEV);
            return;
        }

        SceneAssetSectionStruct[] sections = sceneAssetsManager.getSections();

        for (int i = 0; i < sections.length; i++)
            if (sections[i].size() > 0)
                injectSection(sections[i], i);
    }

    private void injectSection(SceneAssetSectionStruct sceneAssetSectionStruct, int sectionIndex) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance, SceneAssetsSetting.ENTRY_ROWS, SceneAssetsSetting.TEMPLATE_SECTION_ROW);

        elementInstance.setActionArgOverride(Integer.toString(sectionIndex));
        elementInstance.findChildById(SceneAssetsSetting.ELEMENT_ROW_LABEL).setFontText(
                (sceneAssetSectionStruct.isOpened() ? SceneAssetsSetting.TEXT_SECTION_OPENED
                : SceneAssetsSetting.TEXT_SECTION_CLOSED)
                        + sceneAssetSectionStruct.getKind().getLabel());
        elementInstance.findChildById(SceneAssetsSetting.ELEMENT_ROW_VALUE).setFontText(
                Integer.toString(sceneAssetSectionStruct.size()));

        if (!sceneAssetSectionStruct.isOpened())
            return;

        for (int i = 0; i < sceneAssetSectionStruct.size(); i++)
            injectRow(sceneAssetSectionStruct.get(i), sectionIndex, i);
    }

    private void injectRow(SceneAssetRowStruct sceneAssetRowStruct, int sectionIndex, int rowIndex) {

        ElementInstance elementInstance =
                menuManager.inject(menuInstance, SceneAssetsSetting.ENTRY_ROWS, sceneAssetRowStruct.isContent()
                ? SceneAssetsSetting.TEMPLATE_LINK_ROW
                : SceneAssetsSetting.TEMPLATE_ROW);

        if (sceneAssetRowStruct.isContent())
            elementInstance.setActionArgOverride(
            String.format(SceneAssetsSetting.FORMAT_ROW_KEY, sectionIndex, rowIndex));

        elementInstance.findChildById(SceneAssetsSetting.ELEMENT_ROW_LABEL).setFontText(sceneAssetRowStruct.getLabel());
        elementInstance.findChildById(SceneAssetsSetting.ELEMENT_ROW_VALUE).setFontText(sceneAssetRowStruct.getValue());
    }

    private void injectText(String text) {
        menuManager.inject(menuInstance, SceneAssetsSetting.ENTRY_ROWS, SceneAssetsSetting.TEMPLATE_TEXT_ROW)
                .findChildById(SceneAssetsSetting.ELEMENT_ROW_LABEL).setFontText(text);
    }
}

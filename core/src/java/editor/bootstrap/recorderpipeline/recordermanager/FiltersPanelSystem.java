package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.photofilter.PhotoFilterHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FiltersPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the filters. When the
     * recorder's revision moves it refills the list — a row for every filter
     * a clip may hold by its display name, the one picked marked — and the
     * picked filter's details: its name, its contrast, vignette and grain,
     * and how it is laid. The status line follows the recorder's, so laying a
     * filter says what it did.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private RecorderManager recorderManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance listTitleElementInstance;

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
        this.recorderManager = get(RecorderManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(RecorderSetting.FILTERS_MENU, windowInstance);

        this.elementInstance = requireEntryPoint(RecorderSetting.FILTERS_ENTRY_STATUS);
        this.listTitleElementInstance = requireEntryPoint(RecorderSetting.FILTERS_ENTRY_LIST_TITLE);

        requireEntryPoint(RecorderSetting.FILTERS_ENTRY_FILTERS);
        requireEntryPoint(RecorderSetting.FILTERS_ENTRY_DETAILS);
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException(
            "Filters menu '" + RecorderSetting.FILTERS_MENU + "' has no entry point " + entryPoint + ".");

        return elementInstance;
    }

    // Update \\

    @Override
    protected void update() {

        if (recorderManager.getRevision() == shownRevision)
            return;

        this.shownRevision = recorderManager.getRevision();
        elementInstance.setFontText(recorderManager.getStatusText());
        refreshFilters();
        refreshDetails();
    }

    // Filters \\

    private void refreshFilters() {

        menuManager.ejectAll(menuInstance, RecorderSetting.FILTERS_ENTRY_FILTERS);

        ObjectArrayList<PhotoFilterHandle> filters = recorderManager.getFilters();
        String selected = recorderManager.getSelectedFilterName();

        listTitleElementInstance.setFontText(String.format(RecorderSetting.FILTERS_FORMAT_LIST_TITLE, filters.size()));

        if (filters.isEmpty()) {
            injectText(RecorderSetting.FILTERS_ENTRY_FILTERS, RecorderSetting.FILTERS_TEXT_NO_FILTERS);
            return;
        }

        for (int i = 0; i < filters.size(); i++) {

            PhotoFilterHandle photoFilterHandle = filters.get(i);
            ElementInstance elementInstance = menuManager.inject(
                    menuInstance,
                    RecorderSetting.FILTERS_ENTRY_FILTERS,
                    photoFilterHandle.getPhotoFilterName().equals(selected)
                            ? RecorderSetting.FILTERS_TEMPLATE_FILTER_ROW_SELECTED
                            : RecorderSetting.FILTERS_TEMPLATE_FILTER_ROW);

            elementInstance.setOnDragArgOverride(photoFilterHandle.getPhotoFilterName());
            elementInstance.findChildById(RecorderSetting.FILTERS_ELEMENT_ROW_LABEL).setFontText(
                    photoFilterHandle.getDisplayName());
            elementInstance.findChildById(RecorderSetting.FILTERS_ELEMENT_ROW_VALUE).setFontText(
                    photoFilterHandle.getPhotoFilterName());
        }
    }

    // Details \\

    private void refreshDetails() {

        menuManager.ejectAll(menuInstance, RecorderSetting.FILTERS_ENTRY_DETAILS);

        PhotoFilterHandle photoFilterHandle =
                recorderManager.resolveFilterHandle(recorderManager.getSelectedFilterName());

        if (photoFilterHandle != null) {
            injectHeader(photoFilterHandle.getDisplayName());
            injectDetail(RecorderSetting.FILTERS_TEXT_NAME, photoFilterHandle.getPhotoFilterName());
            injectDetail(RecorderSetting.FILTERS_TEXT_CONTRAST,
                    String.format(RecorderSetting.FILTERS_FORMAT_DECIMAL, photoFilterHandle.getContrast()));
            injectDetail(RecorderSetting.FILTERS_TEXT_VIGNETTE,
                    String.format(RecorderSetting.FILTERS_FORMAT_DECIMAL, photoFilterHandle.getVignette()));
            injectDetail(
                    RecorderSetting.FILTERS_TEXT_GRAIN,
                    String.format(RecorderSetting.FILTERS_FORMAT_DECIMAL, photoFilterHandle.getGrain()));
        }

        injectText(RecorderSetting.FILTERS_ENTRY_DETAILS, RecorderSetting.FILTERS_TEXT_DRAG_HINT);
        injectText(RecorderSetting.FILTERS_ENTRY_DETAILS, RecorderSetting.FILTERS_TEXT_FADE_HINT);
        injectText(RecorderSetting.FILTERS_ENTRY_DETAILS, RecorderSetting.FILTERS_TEXT_APPLY_HINT);
        injectText(RecorderSetting.FILTERS_ENTRY_DETAILS, RecorderSetting.FILTERS_TEXT_CHANGE_HINT);
        injectText(RecorderSetting.FILTERS_ENTRY_DETAILS, RecorderSetting.FILTERS_TEXT_EDIT_HINT);
    }

    private void injectDetail(String label, String value) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance, RecorderSetting.FILTERS_ENTRY_DETAILS, RecorderSetting.FILTERS_TEMPLATE_DETAIL_ROW);

        elementInstance.findChildById(RecorderSetting.FILTERS_ELEMENT_ROW_LABEL).setFontText(label);
        elementInstance.findChildById(RecorderSetting.FILTERS_ELEMENT_ROW_VALUE).setFontText(value);
    }

    // Utility \\

    private void injectHeader(String text) {
        menuManager.inject(
                menuInstance, RecorderSetting.FILTERS_ENTRY_DETAILS, RecorderSetting.FILTERS_TEMPLATE_HEADER_ROW)
                .findChildById(RecorderSetting.FILTERS_ELEMENT_ROW_LABEL).setFontText(text);
    }

    private void injectText(int entryPoint, String text) {
        menuManager.inject(menuInstance, entryPoint, RecorderSetting.FILTERS_TEMPLATE_TEXT_ROW)
                .findChildById(RecorderSetting.FILTERS_ELEMENT_ROW_LABEL).setFontText(text);
    }
}

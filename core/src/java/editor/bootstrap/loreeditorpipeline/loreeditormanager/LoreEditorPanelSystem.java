package editor.bootstrap.loreeditorpipeline.loreeditormanager;

import application.bootstrap.historypipeline.historymanager.HistoryManager;
import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.lore.LoreSureness;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.loreeditorpipeline.LoreEditorSetting;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LoreEditorPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the Lore tab. When the lore's revision or that of the content
     * moves it refills both sides: the written lore under its two sections, each folding at its header, the entry
     * picked marked; and who knows that entry, fact by fact. For something that happened each fact says how many are
     * sure of it, among most people and among the profession that knows most, and how many have at least heard of it,
     * worked out from the depth and obscurity set. For how the world works it says who knows it. The status line is the
     * content's own, which says what keeps an entry from being loaded or saved.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private InfoManager infoManager;
    private LoreEditorManager loreEditorManager;
    private HistoryManager historyManager;
    private ProfessionManager professionManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance statusElementInstance;

    // State
    private int shownRevision;
    private int shownInfoRevision;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownInfoRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.infoManager = get(InfoManager.class);
        this.loreEditorManager = get(LoreEditorManager.class);
        this.historyManager = get(HistoryManager.class);
        this.professionManager = get(ProfessionManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));

        // Menus
        this.menuInstance = menuManager.openMenu(LoreEditorSetting.LORE_EDITOR_MENU, windowInstance);
        this.statusElementInstance = requireEntryPoint(LoreEditorSetting.ENTRY_STATUS);

        requireEntryPoint(LoreEditorSetting.ENTRY_LIST_ROWS);
        requireEntryPoint(LoreEditorSetting.ENTRY_DETAIL_ROWS);
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException("Lore menu '" + LoreEditorSetting.LORE_EDITOR_MENU + "' has no entry point "
                    + entryPoint + ".");

        return elementInstance;
    }

    // Update \\

    @Override
    protected void update() {

        if (loreEditorManager.getRevision() == shownRevision && infoManager.getRevision() == shownInfoRevision)
            return;

        this.shownRevision = loreEditorManager.getRevision();
        this.shownInfoRevision = infoManager.getRevision();
        refreshList();
        refreshDetails();
        statusElementInstance.setFontText(infoManager.getStatusText());
    }

    // List \\

    private void refreshList() {

        menuManager.ejectAll(menuInstance, LoreEditorSetting.ENTRY_LIST_ROWS);

        for (int section = 0; section < LoreEditorSetting.LORE_EDITOR_SECTION_TITLES.length; section++) {

            ObjectArrayList<InfoEntryStruct> entries = loreEditorManager.getEntries(section);

            injectSection(section, entries.size());

            if (!loreEditorManager.isSectionOpened(section))
                continue;

            for (int i = 0; i < entries.size(); i++)
                injectEntry(section, i, entries.get(i));
        }
    }

    private void injectSection(int section, int entryCount) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance, LoreEditorSetting.ENTRY_LIST_ROWS, LoreEditorSetting.TEMPLATE_SECTION_ROW);

        elementInstance.setActionArgOverride(Integer.toString(section));
        setRow(
                elementInstance,
                (loreEditorManager.isSectionOpened(section)
                        ? LoreEditorSetting.TEXT_SECTION_OPENED
                        : LoreEditorSetting.TEXT_SECTION_CLOSED)
                        + LoreEditorSetting.LORE_EDITOR_SECTION_TITLES[section],
                Integer.toString(entryCount));
    }

    private void injectEntry(int section, int index, InfoEntryStruct infoEntryStruct) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance,
                LoreEditorSetting.ENTRY_LIST_ROWS,
                loreEditorManager.isSelected(infoEntryStruct)
                        ? LoreEditorSetting.TEMPLATE_ENTRY_ROW_SELECTED
                        : LoreEditorSetting.TEMPLATE_ENTRY_ROW);

        elementInstance.setActionArgOverride(section + LoreEditorSetting.ROW_KEY_SEPARATOR + index);
        elementInstance.findChildById(LoreEditorSetting.ELEMENT_ROW_LABEL)
                .setFontText(LabelUtility.toWords(infoEntryStruct.getEntryName()));
    }

    // Details \\

    private void refreshDetails() {

        menuManager.ejectAll(menuInstance, LoreEditorSetting.ENTRY_DETAIL_ROWS);

        if (!loreEditorManager.hasSelection()) {
            injectText(LoreEditorSetting.TEXT_NO_SELECTION);
            injectText(LoreEditorSetting.TEXT_HINT_FILE);
            return;
        }

        if (loreEditorManager.getSelectedSection() == LoreEditorSetting.LORE_EDITOR_SECTION_HISTORIES)
            refreshHistory(loreEditorManager.getSelectedEntry().getEntryName());
        else
            refreshLore(loreEditorManager.getSelectedEntry().getArpg());

        injectText(LoreEditorSetting.TEXT_HINT_EDIT);
        injectText(LoreEditorSetting.TEXT_HINT_FILE);
    }

    private void refreshHistory(String historyName) {

        short historyID = historyManager.getHistoryIDFromHistoryName(historyName);

        if (!historyManager.hasHistory(historyID)) {
            injectText(LoreEditorSetting.TEXT_NOT_HELD);
            return;
        }

        if (!historyManager.isPast(historyID)) {
            injectText(LoreEditorSetting.TEXT_NOT_PAST);
            return;
        }

        int factCount = historyManager.getHistoryHandleFromHistoryID(historyID).getFacts().length;
        short keenestProfessionID = historyManager.findKeenestProfessionID();

        for (int fact = 0; fact < factCount; fact++) {
            injectHeader(historyManager.getFactLine(historyID, fact));
            injectShare(
                    LoreEditorSetting.TEXT_SURE,
                    historyManager.resolveShare(
                            historyID, fact, EngineSetting.REGISTRY_RESERVED_ID, LoreSureness.SURE));
            injectShare(
                    String.format(
                            LoreEditorSetting.TEXT_FORMAT_SURE_KEENEST,
                            professionManager.getProfessionHandleFromProfessionID(keenestProfessionID)
                                    .getDisplayName()),
                    historyManager.resolveShare(historyID, fact, keenestProfessionID, LoreSureness.SURE));
            injectShare(
                    LoreEditorSetting.TEXT_HEARD,
                    historyManager.resolveShare(
                            historyID, fact, EngineSetting.REGISTRY_RESERVED_ID, LoreSureness.HEARSAY));
        }
    }

    private void refreshLore(ArpgObjectStruct loreArpg) {

        injectHeader(describeKnownBy(loreArpg));

        if (!ArpgUtility.hasArray(loreArpg, LoreSetting.LORE_KEY_FACTS))
            return;

        ArpgArrayStruct factArray = loreArpg.getAsArray(LoreSetting.LORE_KEY_FACTS);

        for (int i = 0; i < factArray.size(); i++)
            injectHeader(ArpgUtility.getString(
                    factArray.get(i).getAsObject(), LoreSetting.LORE_KEY_FACT, null));
    }

    private String describeKnownBy(ArpgObjectStruct loreArpg) {

        if (!ArpgUtility.hasArray(loreArpg, LoreSetting.LORE_KEY_PROFESSIONS))
            return LoreEditorSetting.TEXT_KNOWN_BY + LoreEditorSetting.TEXT_KNOWN_BY_EVERYBODY;

        ArpgArrayStruct professionArray = loreArpg.getAsArray(LoreSetting.LORE_KEY_PROFESSIONS);

        if (professionArray.isEmpty())
            return LoreEditorSetting.TEXT_KNOWN_BY + LoreEditorSetting.TEXT_KNOWN_BY_EVERYBODY;

        StringBuilder stringBuilder = new StringBuilder(LoreEditorSetting.TEXT_KNOWN_BY);

        for (int i = 0; i < professionArray.size(); i++) {

            if (i > 0)
                stringBuilder.append(LoreEditorSetting.TEXT_KNOWN_BY_SEPARATOR);

            stringBuilder.append(LabelUtility.toWords(professionArray.get(i).getAsString()));
        }

        return stringBuilder.toString();
    }

    // Utility \\

    private void injectShare(String label, float share) {
        injectDetail(label, describeShare(share));
    }

    private String describeShare(float share) {

        if (share < LoreEditorSetting.SHARE_NOBODY_BELOW)
            return LoreEditorSetting.TEXT_SHARE_NOBODY;

        if (share >= LoreEditorSetting.SHARE_EVERYBODY_FROM)
            return LoreEditorSetting.TEXT_SHARE_EVERYBODY;

        return share >= LoreEditorSetting.SHARE_COMMON_FROM
                ? String.format(
                        LoreEditorSetting.TEXT_FORMAT_SHARE_COMMON,
                        Math.round(share * LoreEditorSetting.SHARE_PERCENT))
                : String.format(LoreEditorSetting.TEXT_FORMAT_SHARE_RARE, Math.round(1f / share));
    }

    private void injectHeader(String text) {
        inject(LoreEditorSetting.TEMPLATE_HEADER_ROW).findChildById(LoreEditorSetting.ELEMENT_ROW_LABEL)
                .setFontText(text == null || text.isEmpty() ? LoreEditorSetting.TEXT_NOT_WRITTEN : text);
    }

    private void injectText(String text) {
        inject(LoreEditorSetting.TEMPLATE_TEXT_ROW).findChildById(LoreEditorSetting.ELEMENT_ROW_LABEL)
                .setFontText(text);
    }

    private void injectDetail(String label, String value) {
        setRow(inject(LoreEditorSetting.TEMPLATE_DETAIL_ROW), label, value);
    }

    private ElementInstance inject(String template) {
        return menuManager.inject(menuInstance, LoreEditorSetting.ENTRY_DETAIL_ROWS, template);
    }

    private void setRow(ElementInstance elementInstance, String label, String value) {

        elementInstance.findChildById(LoreEditorSetting.ELEMENT_ROW_LABEL).setFontText(label);
        elementInstance.findChildById(LoreEditorSetting.ELEMENT_ROW_VALUE).setFontText(value);
    }
}

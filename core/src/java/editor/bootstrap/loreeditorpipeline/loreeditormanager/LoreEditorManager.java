package editor.bootstrap.loreeditorpipeline.loreeditormanager;

import application.bootstrap.historypipeline.historymanager.HistoryManager;
import application.bootstrap.lorepipeline.loremanager.LoreManager;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.loreeditorpipeline.LoreEditorSetting;
import engine.root.ManagerPackage;
import engine.root.UtilityPackage.InternalException;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LoreEditorManager extends ManagerPackage {

    /*
     * Owns what every Lore tab shows: the written lore in its two sections, what happened and how the world works,
     * which of them are open, and the entry picked. The entries are content like any other, kept by InfoManager and
     * changed in Properties; an entry picked here is the one Properties shows, and one picked in the Hierarchy is
     * picked here. Every edit reaches the game in the frame it is made: all the lore is built again from the entries as
     * they stand, edits not yet saved among them, so people know it the next time they are asked. An entry the game
     * could not load is left out until it can. Lore drawn from a universe's seed is nobody's to write and is not
     * listed.
     */

    // Internal
    private InfoManager infoManager;
    private HistoryManager historyManager;
    private LoreManager loreManager;

    // Sections
    private boolean[] sectionsOpened;

    // Selection
    private InfoEntryStruct selectedInfoEntryStruct;
    private int selectedSection;

    // Status
    private boolean stale;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Sections
        this.sectionsOpened = new boolean[LoreEditorSetting.LORE_EDITOR_SECTION_SCHEMAS.length];
    }

    @Override
    protected void get() {

        // Internal
        this.infoManager = get(InfoManager.class);
        this.historyManager = get(HistoryManager.class);
        this.loreManager = get(LoreManager.class);
    }

    @Override
    protected void awake() {
        for (int i = 0; i < LoreEditorSetting.LORE_EDITOR_SECTION_SCHEMAS.length; i++) {

            String schemaName = LoreEditorSetting.LORE_EDITOR_SECTION_SCHEMAS[i];
            int section = i;

            infoManager.addSelectionListener(schemaName, entry -> applySelection(section, entry));
            infoManager.addChangeListener(schemaName, entry -> applyEdit());
            infoManager.addDeleteListener(schemaName, this::applyDelete);
        }
    }

    @Override
    protected void update() {

        if (!stale)
            return;

        this.stale = false;
        rebuild();
        revision++;
    }

    // Live Edit \\

    private void applyEdit() {
        this.stale = true;
    }

    private void applyDelete(InfoEntryStruct infoEntryStruct) {

        this.stale = true;

        if (isSelected(infoEntryStruct))
            this.selectedInfoEntryStruct = null;
    }

    private void rebuild() {

        historyManager.retireHistories();
        loreManager.retireLores();

        for (int section = 0; section < sectionsOpened.length; section++) {

            ObjectArrayList<InfoEntryStruct> entries = getEntries(section);

            for (int i = 0; i < entries.size(); i++)
                rebuildEntry(section, entries.get(i));
        }

        loreManager.gatherSubjects();
    }

    private void rebuildEntry(int section, InfoEntryStruct infoEntryStruct) {
        try {
            if (section == LoreEditorSetting.LORE_EDITOR_SECTION_HISTORIES)
                historyManager.rebuildHistory(infoEntryStruct.getArpg());
            else
                loreManager.rebuildLore(infoEntryStruct.getArpg());
        } catch (InternalException e) {
            errorLog(LoreEditorSetting.LORE_EDITOR_MESSAGE_REFUSED + e.getMessage());
        }
    }

    // Selection \\

    private void applySelection(int section, InfoEntryStruct infoEntryStruct) {

        this.selectedSection = section;
        this.selectedInfoEntryStruct = infoEntryStruct;
        this.sectionsOpened[section] = true;
        revision++;
    }

    public void selectEntry(int section, int index) {

        InfoEntryStruct infoEntryStruct = getEntries(section).get(index);

        infoManager.selectEntry(
                infoEntryStruct.getSchemaName(), infoEntryStruct.getDefinitionName(), infoEntryStruct.getEntryName());
    }

    public void showSelection() {

        if (selectedInfoEntryStruct == null) {
            infoManager.selectTab(LoreEditorSetting.LORE_EDITOR_SECTION_SCHEMAS[selectedSection]);
            return;
        }

        infoManager.selectEntry(
                selectedInfoEntryStruct.getSchemaName(), selectedInfoEntryStruct.getDefinitionName(),
                selectedInfoEntryStruct.getEntryName());
    }

    // Sections \\

    public void toggleSection(int section) {

        this.sectionsOpened[section] = !sectionsOpened[section];
        this.selectedSection = section;
        revision++;
    }

    // Accessible \\

    public boolean isSectionOpened(int section) {
        return sectionsOpened[section];
    }

    public ObjectArrayList<InfoEntryStruct> getEntries(int section) {
        return infoManager.getEntries(LoreEditorSetting.LORE_EDITOR_SECTION_SCHEMAS[section]);
    }

    public boolean isSelected(InfoEntryStruct infoEntryStruct) {
        return selectedInfoEntryStruct != null
                && selectedInfoEntryStruct.getSchemaName().equals(infoEntryStruct.getSchemaName())
                && selectedInfoEntryStruct.getDefinitionName().equals(infoEntryStruct.getDefinitionName())
                && selectedInfoEntryStruct.getEntryName().equals(infoEntryStruct.getEntryName());
    }

    public boolean hasSelection() {
        return selectedInfoEntryStruct != null;
    }

    public InfoEntryStruct getSelectedEntry() {
        return selectedInfoEntryStruct;
    }

    public int getSelectedSection() {
        return selectedSection;
    }

    public int getRevision() {
        return revision;
    }
}

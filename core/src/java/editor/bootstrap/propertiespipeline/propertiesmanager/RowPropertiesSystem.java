package editor.bootstrap.propertiespipeline.propertiesmanager;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewPanelSystem;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesView;
import editor.bootstrap.propertiespipeline.properties.PropertyRowProvider;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RowPropertiesSystem extends SystemPackage implements PropertiesView {

    /*
     * The Properties tab's view of a character, face or animation window's
     * value rows: the rows its window lists, through CharacterViewPanelSystem,
     * listed again whenever the window's revision moves — values that moved
     * set in place, so a dragged slider keeps its row — and the steps their
     * sliders ask for handed back to that window. The title is the window's.
     */

    // Internal
    private CharacterViewPanelSystem characterViewPanelSystem;
    private PropertiesSystem propertiesSystem;

    // Source
    private CharacterViewRowSource shownCharacterViewRowSource;

    // Rows
    private ObjectArrayList<CharacterViewRowStruct> rows;

    // Status
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // Rows
        this.rows = new ObjectArrayList<>();

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.characterViewPanelSystem = get(CharacterViewPanelSystem.class);
        this.propertiesSystem = get(PropertiesSystem.class);
    }

    // View \\

    @Override
    public boolean refresh(PropertiesProvider propertiesProvider, boolean force) {

        CharacterViewRowSource characterViewRowSource = resolveSource(propertiesProvider);

        if (!force && characterViewRowSource == shownCharacterViewRowSource
                && characterViewRowSource.getRowRevision() == shownRevision)
            return false;

        this.shownCharacterViewRowSource = characterViewRowSource;
        this.shownRevision = characterViewRowSource.getRowRevision();

        rows.clear();
        characterViewRowSource.buildRows(rows);
        characterViewPanelSystem.fill(
                propertiesSystem.getMenu(),
                PropertiesSetting.ENTRY_ROWS,
                rows,
                characterViewRowSource.getRowTemplates());

        return true;
    }

    @Override
    public String getTitle(PropertiesProvider propertiesProvider) {
        return resolveSource(propertiesProvider).getRowTitle();
    }

    @Override
    public void clear() {

        characterViewPanelSystem.clear(propertiesSystem.getMenu(), PropertiesSetting.ENTRY_ROWS);
        this.shownCharacterViewRowSource = null;
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    private CharacterViewRowSource resolveSource(PropertiesProvider propertiesProvider) {

        if (propertiesProvider instanceof PropertyRowProvider propertyRowProvider)
            return propertyRowProvider.getPropertyRows();

        if (!(propertiesProvider instanceof CharacterViewRowSource))
            throwException("A window that shows value rows in the Properties tab must supply them.");

        return (CharacterViewRowSource) propertiesProvider;
    }

    // Slider \\

    public void stepRow(String key, int steps) {
        if (shownCharacterViewRowSource != null)
            shownCharacterViewRowSource.stepRow(key, steps);
    }
}

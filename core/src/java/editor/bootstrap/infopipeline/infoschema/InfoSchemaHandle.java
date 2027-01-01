package editor.bootstrap.infopipeline.infoschema;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InfoSchemaHandle extends HandlePackage {

    /*
     * Persistent reference to one loaded info schema. Registered and owned by
     * InfoManager. Delegates all accessors through InfoSchemaData.
     */

    // Internal
    private InfoSchemaData infoSchemaData;

    // Constructor \\

    public void constructor(InfoSchemaData infoSchemaData) {

        // Internal
        this.infoSchemaData = infoSchemaData;
    }

    // Accessible \\

    public String getSchemaName() {
        return infoSchemaData.getSchemaName();
    }

    public String getTabName() {
        return infoSchemaData.getTabName();
    }

    public int getOrder() {
        return infoSchemaData.getOrder();
    }

    public String getDirectory() {
        return infoSchemaData.getDirectory();
    }

    public String getEntriesKey() {
        return infoSchemaData.getEntriesKey();
    }

    public String getNameField() {
        return infoSchemaData.getNameField();
    }

    public String getDefaultFile() {
        return infoSchemaData.getDefaultFile();
    }

    public boolean isReferencedByName() {
        return infoSchemaData.isReferencedByName();
    }

    public ObjectArrayList<String> getRequiredNames() {
        return infoSchemaData.getRequiredNames();
    }

    public boolean hasFixedEntries() {
        return infoSchemaData.hasFixedEntries();
    }

    public InfoPairStruct getPairs() {
        return infoSchemaData.getPairs();
    }

    public InfoPieceStruct getPieces() {
        return infoSchemaData.getPieces();
    }

    public ObjectArrayList<String> getNamedInSchemaNames() {
        return infoSchemaData.getNamedInSchemaNames();
    }

    public InfoFieldStruct getRootField() {
        return infoSchemaData.getRootField();
    }

    public ObjectArrayList<String> getUniqueKeys() {
        return infoSchemaData.getUniqueKeys();
    }

    public ObjectArrayList<String> getReferencedSchemaNames() {
        return infoSchemaData.getReferencedSchemaNames();
    }

    public ObjectArrayList<String> getReferencedDirectories() {
        return infoSchemaData.getReferencedDirectories();
    }

    public boolean isArrayLayout() {
        return infoSchemaData.isArrayLayout();
    }
}

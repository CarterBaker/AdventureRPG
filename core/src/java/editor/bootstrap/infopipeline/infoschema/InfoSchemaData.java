package editor.bootstrap.infopipeline.infoschema;

import engine.root.DataPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InfoSchemaData extends DataPackage {

    /*
     * Immutable description of one kind of ARPG content: the hierarchy tab it
     * appears under, the asset directory its files live in, and the fields an
     * entry allows. With an entries key every file holds many named entries in
     * that array, and new entries land in the default file when none is
     * chosen; without one every file is a single entry. Entries of an array
     * layout are referenced by their file and name, or by their name alone
     * when the game registers them so, and required names are the entries the
     * game cannot start without. Fixed entries are the game's own: they are
     * edited and deleted, but no new one is made or copied. Pairs tell which
     * entries stand for many names the game makes of them, and pieces which
     * entries are also named in another schema. The schemas its entries are
     * named in are its own and then that one. Unique keys name the top-level
     * fields no two entries may share, and the schemas and resource
     * directories its fields reference are what its entries depend on.
     */

    // Identity
    private final String schemaName;
    private final String tabName;
    private final int order;

    // Files
    private final String directory;
    private final String entriesKey;
    private final String nameField;
    private final String defaultFile;
    private final boolean referencedByName;
    private final ObjectArrayList<String> requiredNames;
    private final boolean fixedEntries;
    private final InfoPairStruct infoPairStruct;
    private final InfoPieceStruct infoPieceStruct;
    private final ObjectArrayList<String> namedInSchemaNames;

    // Fields
    private final InfoFieldStruct rootInfoFieldStruct;
    private final ObjectArrayList<String> uniqueKeys;

    // Dependencies
    private final ObjectArrayList<String> referencedSchemaNames;
    private final ObjectArrayList<String> referencedDirectories;

    // Constructor \\

    public InfoSchemaData(
            String schemaName,
            String tabName,
            int order,
            String directory,
            String entriesKey,
            String nameField,
            String defaultFile,
            boolean referencedByName,
            ObjectArrayList<String> requiredNames,
            boolean fixedEntries,
            InfoPairStruct infoPairStruct,
            InfoPieceStruct infoPieceStruct,
            InfoFieldStruct rootInfoFieldStruct,
            ObjectArrayList<String> uniqueKeys,
            ObjectArrayList<String> referencedSchemaNames,
            ObjectArrayList<String> referencedDirectories) {

        // Identity
        this.schemaName = schemaName;
        this.tabName = tabName;
        this.order = order;

        // Files
        this.directory = directory;
        this.entriesKey = entriesKey;
        this.nameField = nameField;
        this.defaultFile = defaultFile;
        this.referencedByName = referencedByName;
        this.requiredNames = requiredNames;
        this.fixedEntries = fixedEntries;
        this.infoPairStruct = infoPairStruct;
        this.infoPieceStruct = infoPieceStruct;
        this.namedInSchemaNames = infoPieceStruct != null
                ? ObjectArrayList.of(schemaName, infoPieceStruct.getTargetSchemaName())
                : ObjectArrayList.of(schemaName);

        // Fields
        this.rootInfoFieldStruct = rootInfoFieldStruct;
        this.uniqueKeys = uniqueKeys;

        // Dependencies
        this.referencedSchemaNames = referencedSchemaNames;
        this.referencedDirectories = referencedDirectories;
    }

    // Accessible \\

    public String getSchemaName() {
        return schemaName;
    }

    public String getTabName() {
        return tabName;
    }

    public int getOrder() {
        return order;
    }

    public String getDirectory() {
        return directory;
    }

    public String getEntriesKey() {
        return entriesKey;
    }

    public String getNameField() {
        return nameField;
    }

    public String getDefaultFile() {
        return defaultFile;
    }

    public boolean isReferencedByName() {
        return referencedByName;
    }

    public ObjectArrayList<String> getRequiredNames() {
        return requiredNames;
    }

    public boolean hasFixedEntries() {
        return fixedEntries;
    }

    public InfoPairStruct getPairs() {
        return infoPairStruct;
    }

    public InfoPieceStruct getPieces() {
        return infoPieceStruct;
    }

    public ObjectArrayList<String> getNamedInSchemaNames() {
        return namedInSchemaNames;
    }

    public InfoFieldStruct getRootField() {
        return rootInfoFieldStruct;
    }

    public ObjectArrayList<String> getUniqueKeys() {
        return uniqueKeys;
    }

    public ObjectArrayList<String> getReferencedSchemaNames() {
        return referencedSchemaNames;
    }

    public ObjectArrayList<String> getReferencedDirectories() {
        return referencedDirectories;
    }

    public boolean isArrayLayout() {
        return entriesKey != null;
    }
}

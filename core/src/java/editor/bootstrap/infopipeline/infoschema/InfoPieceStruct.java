package editor.bootstrap.infopipeline.infoschema;

import engine.root.StructPackage;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;

public class InfoPieceStruct extends StructPackage {

    /*
     * How an entry also stands for a name in another schema, as a block that breaks does for the item its piece is:
     * the schema the name is found in, the prefix set before the entry's own name there, and the text field that must
     * be filled in for the entry to have a piece at all.
     */

    // Names
    private final String targetSchemaName;
    private final String prefix;

    // Condition
    private final String fieldKey;

    // Constructor \\

    public InfoPieceStruct(String targetSchemaName, String prefix, String fieldKey) {

        // Names
        this.targetSchemaName = targetSchemaName;
        this.prefix = prefix;

        // Condition
        this.fieldKey = fieldKey;
    }

    // Accessible \\

    public String getTargetSchemaName() {
        return targetSchemaName;
    }

    public String toPieceName(String name) {
        return prefix + name;
    }

    public boolean hasPiece(ArpgObjectStruct entryArpg) {

        ArpgElementStruct value = entryArpg.get(fieldKey);

        return value != null && value.isValue() && !value.getAsString().isEmpty();
    }
}

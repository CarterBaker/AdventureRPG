package application.bootstrap.itempipeline.tooltype;

import engine.root.DataPackage;

public class ToolTypeData extends DataPackage {

    /*
     * Immutable tool type definition loaded from ARPG. Holds identity and the
     * default model path for one tool type — the mesh a tool item of this
     * type is drawn with unless it names its own. How a tool is swung is the
     * weapon its item names, and where a settlement gets what blocks needing
     * it are made of when it mends them. Owned by ToolTypeHandle for the
     * engine lifetime.
     */

    // Identity
    private final String toolTypeName;
    private final String localName;
    private final short toolTypeID;

    // Model
    private final String defaultModelPath;

    // Material
    private final MaterialSource materialSource;

    // Constructor \\

    public ToolTypeData(
            String toolTypeName,
            String localName,
            short toolTypeID,
            String defaultModelPath,
            MaterialSource materialSource) {

        // Identity
        this.toolTypeName = toolTypeName;
        this.localName = localName;
        this.toolTypeID = toolTypeID;

        // Model
        this.defaultModelPath = defaultModelPath;

        // Material
        this.materialSource = materialSource;
    }

    // Accessible \\

    public String getToolTypeName() {
        return toolTypeName;
    }

    public String getLocalName() {
        return localName;
    }

    public short getToolTypeID() {
        return toolTypeID;
    }

    public String getDefaultModelPath() {
        return defaultModelPath;
    }

    // Where a settlement gets what blocks needing a tool of this type are made of
    public MaterialSource getMaterialSource() {
        return materialSource;
    }
}

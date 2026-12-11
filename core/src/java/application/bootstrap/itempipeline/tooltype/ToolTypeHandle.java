package application.bootstrap.itempipeline.tooltype;

import engine.root.HandlePackage;

public class ToolTypeHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded tool type definition. Registered and
     * owned by ToolTypeManager. Delegates all accessors through ToolTypeData.
     */

    // Internal
    private ToolTypeData toolTypeData;

    // Constructor \\

    public void constructor(ToolTypeData toolTypeData) {

        // Internal
        this.toolTypeData = toolTypeData;
    }

    // Accessible \\

    public ToolTypeData getToolTypeData() {
        return toolTypeData;
    }

    public String getToolTypeName() {
        return toolTypeData.getToolTypeName();
    }

    public String getLocalName() {
        return toolTypeData.getLocalName();
    }

    public short getToolTypeID() {
        return toolTypeData.getToolTypeID();
    }

    public MaterialSource getMaterialSource() {
        return toolTypeData.getMaterialSource();
    }

    public String getDefaultModelPath() {
        return toolTypeData.getDefaultModelPath();
    }
}

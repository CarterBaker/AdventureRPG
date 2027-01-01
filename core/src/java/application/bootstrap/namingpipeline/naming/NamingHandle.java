package application.bootstrap.namingpipeline.naming;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

public class NamingHandle extends HandlePackage {

    /*
     * Persistent reference to one loaded file of naming rules. Registered and owned by NamingManager. Delegates all
     * accessors through NamingData.
     */

    // Internal
    private NamingData namingData;

    // Constructor \\

    public void constructor(NamingData namingData) {

        // Internal
        this.namingData = namingData;
    }

    // Accessible \\

    public String getNamingName() {
        return namingData.getNamingName();
    }

    public short getNamingID() {
        return namingData.getNamingID();
    }

    public Short2ObjectOpenHashMap<NamingFormStruct[]> getWordID2Forms() {
        return namingData.getWordID2Forms();
    }

    public NamingFormStruct[] getForms(short wordID) {
        return namingData.getWordID2Forms().get(wordID);
    }
}

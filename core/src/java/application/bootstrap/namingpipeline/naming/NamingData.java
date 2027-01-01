package application.bootstrap.namingpipeline.naming;

import engine.root.DataPackage;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

public class NamingData extends DataPackage {

    /*
     * One file of words and the rules that join them: for each word it explains, every form that word may take, all as
     * likely as one another. A word it uses and does not explain is left to the tongue a name is drawn in. Owned by
     * NamingHandle for the engine lifetime.
     */

    // Identity
    private final String namingName;
    private final short namingID;

    // Rules
    private final Short2ObjectOpenHashMap<NamingFormStruct[]> wordID2Forms;

    // Constructor \\

    public NamingData(
            String namingName,
            short namingID,
            Short2ObjectOpenHashMap<NamingFormStruct[]> wordID2Forms) {

        // Identity
        this.namingName = namingName;
        this.namingID = namingID;

        // Rules
        this.wordID2Forms = wordID2Forms;
    }

    // Accessible \\

    public String getNamingName() {
        return namingName;
    }

    public short getNamingID() {
        return namingID;
    }

    public Short2ObjectOpenHashMap<NamingFormStruct[]> getWordID2Forms() {
        return wordID2Forms;
    }
}

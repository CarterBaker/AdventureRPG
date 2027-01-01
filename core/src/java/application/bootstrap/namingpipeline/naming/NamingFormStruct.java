package application.bootstrap.namingpipeline.naming;

import engine.root.StructPackage;

public class NamingFormStruct extends StructPackage {

    /*
     * One way a naming rule may be written: its plain text, cut wherever another rule's word stands, and the words that
     * stand there. There is always one more text than there are words.
     */

    // Form
    private final String[] texts;
    private final short[] wordIDs;

    // Constructor \\

    public NamingFormStruct(String[] texts, short[] wordIDs) {

        // Form
        this.texts = texts;
        this.wordIDs = wordIDs;
    }

    // Accessible \\

    public String getText(int index) {
        return texts[index];
    }

    public short getWordID(int index) {
        return wordIDs[index];
    }

    public int getWordCount() {
        return wordIDs.length;
    }
}

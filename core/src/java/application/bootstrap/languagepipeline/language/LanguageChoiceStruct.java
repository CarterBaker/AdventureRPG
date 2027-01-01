package application.bootstrap.languagepipeline.language;

import engine.root.StructPackage;

public class LanguageChoiceStruct extends StructPackage {

    /*
     * The names a language model may answer a line with when it is asked what was meant, each as the tokens it is
     * written in, so the model is only ever weighed on names that exist. A name's place in the list is what a
     * conversation reports as chosen. Immutable, so any number of conversations share one.
     */

    // Names
    private final int[][] nameTokenIDs;

    // Constructor \\

    public LanguageChoiceStruct(int[][] nameTokenIDs) {

        // Names
        this.nameTokenIDs = nameTokenIDs;
    }

    // Accessible \\

    public int getCount() {
        return nameTokenIDs.length;
    }

    public int getLength(int choice) {
        return nameTokenIDs[choice].length;
    }

    public int getTokenID(int choice, int place) {
        return nameTokenIDs[choice][place];
    }
}

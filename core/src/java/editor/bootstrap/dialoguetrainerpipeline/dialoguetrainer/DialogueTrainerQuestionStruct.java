package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class DialogueTrainerQuestionStruct extends StructPackage {

    /*
     * One word of a line waiting to be said that the dictionary tags, asked
     * about before the line is said: where it lies in the line, the word as
     * typed, the tags it may be swapped for, and the tag chosen, none while
     * the word is kept as typed.
     */

    // Word
    private final int start;
    private final int end;
    private final String word;

    // Tags
    private final String[] tagNames;
    private int chosen;

    // Constructor \\

    public DialogueTrainerQuestionStruct(int start, int end, String word, String[] tagNames) {

        // Word
        this.start = start;
        this.end = end;
        this.word = word;

        // Tags
        this.tagNames = tagNames;
        this.chosen = EngineSetting.INDEX_NOT_FOUND;
    }

    // Management \\

    // A tag chosen, or chosen again to keep the word
    public void choose(int option) {
        this.chosen = option == chosen ? EngineSetting.INDEX_NOT_FOUND : option;
    }

    // Accessible \\

    public int getStart() {
        return start;
    }

    public int getEnd() {
        return end;
    }

    public String getWord() {
        return word;
    }

    public String[] getTagNames() {
        return tagNames;
    }

    public int getChosen() {
        return chosen;
    }

    public boolean isSwapped() {
        return chosen != EngineSetting.INDEX_NOT_FOUND;
    }
}

package application.bootstrap.dialoguepipeline.util;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class DialogueOfferStruct extends StructPackage {

    /*
     * The quick replies a talk offers its speaker after a turn, best first:
     * each line's words as they would be said, values of the talk filled in.
     * consider() keeps the best QUICK_REPLY_OFFERED of everything offered,
     * in order of worth, without allocating. Filled by DialogueManager.offer
     * and held by whoever holds the talk; picking a line is saying its words.
     */

    // Offered
    private final int[] lineIndices;
    private final float[] worths;
    private final StringBuilder[] texts;
    private int count;

    // Constructor \\

    public DialogueOfferStruct() {

        // Offered
        this.lineIndices = new int[EngineSetting.QUICK_REPLY_OFFERED];
        this.worths = new float[EngineSetting.QUICK_REPLY_OFFERED];
        this.texts = new StringBuilder[EngineSetting.QUICK_REPLY_OFFERED];

        for (int i = 0; i < texts.length; i++)
            texts[i] = new StringBuilder();
    }

    // Offer \\

    public void clear() {
        count = 0;
    }

    // A line kept in its place by worth when it is worth more than the least of a full offer
    public void consider(int lineIndex, float worth) {

        if (count == lineIndices.length && worth <= worths[count - 1])
            return;

        int place = Math.min(count, lineIndices.length - 1);

        while (place > 0 && worths[place - 1] < worth) {
            lineIndices[place] = lineIndices[place - 1];
            worths[place] = worths[place - 1];
            place--;
        }

        lineIndices[place] = lineIndex;
        worths[place] = worth;
        count = Math.min(count + 1, lineIndices.length);
    }

    // Accessible \\

    public int getCount() {
        return count;
    }

    public int getLineIndex(int place) {
        return lineIndices[place];
    }

    public StringBuilder getText(int place) {
        return texts[place];
    }
}

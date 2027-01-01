package application.bootstrap.lorepipeline.lore;

import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.lorepipeline.LoreSetting;
import engine.root.StructPackage;

public class LorePhraseStruct extends StructPackage {

    /*
     * A line broken into its words, each held as its stable number, so any run of them can be looked up as one phrase
     * without a string being built. A run may also be asked for with the plural ending of its last word dropped. Words
     * past the most it holds are left out.
     */

    // Words
    private final int[] wordHashes;
    private final int[] singularWordHashes;
    private int wordCount;

    // Constructor \\

    public LorePhraseStruct() {

        // Words
        this.wordHashes = new int[LoreSetting.LORE_TEXT_MAX_WORDS];
        this.singularWordHashes = new int[LoreSetting.LORE_TEXT_MAX_WORDS];
    }

    // Read \\

    public void read(CharSequence text) {

        this.wordCount = 0;

        for (int start = DialogueTextUtility.findWordStart(text, 0);
                start < text.length() && wordCount < wordHashes.length;) {

            int end = DialogueTextUtility.findWordEnd(text, start);
            boolean plural = end - start > 1
                    && Character.toLowerCase(text.charAt(end - 1)) == LoreSetting.LORE_PLURAL_ENDING;

            wordHashes[wordCount] = DialogueTextUtility.hashWord(text, start, end);
            singularWordHashes[wordCount] = plural
                    ? DialogueTextUtility.hashWord(text, start, end - 1)
                    : wordHashes[wordCount];
            wordCount++;
            start = DialogueTextUtility.findWordStart(text, end);
        }
    }

    // Accessible \\

    public int getWordCount() {
        return wordCount;
    }

    public int getWordHash(int word) {
        return wordHashes[word];
    }

    public int hash(int word, int count) {
        return DialogueFeatureUtility.mix(hashLeading(word, count), wordHashes[word + count - 1]);
    }

    public int hashSingular(int word, int count) {
        return DialogueFeatureUtility.mix(hashLeading(word, count), singularWordHashes[word + count - 1]);
    }

    public int hashAll() {
        return hash(0, wordCount);
    }

    private int hashLeading(int word, int count) {

        int hash = count;

        for (int i = word; i < word + count - 1; i++)
            hash = DialogueFeatureUtility.mix(hash, wordHashes[i]);

        return hash;
    }
}

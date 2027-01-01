package application.bootstrap.lorepipeline.loremanager;

import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.lore.LorePhraseStruct;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

class LoreIndexBranch extends BranchPackage {

    /*
     * Finds the thing a line speaks of, for LoreManager. Every source names what it holds through add(), each under
     * the words it is spoken of by, and the first to claim a phrase keeps it, so a source gathered earlier is asked
     * first. find() takes the longest run of a line's words that names something, in the plural as in the singular,
     * and keeps where in the line it stood. refersBack() tells whether a line that names nothing speaks of the thing
     * named before it.
     */

    // Phrases
    private Int2LongOpenHashMap phraseHash2Subject;
    private IntOpenHashSet carryingWordHashes;

    // Found
    private int foundWord;
    private int foundWordCount;

    // Scratch
    private LorePhraseStruct phraseScratchLorePhraseStruct;

    // Internal \\

    @Override
    protected void create() {

        // Phrases
        this.phraseHash2Subject = new Int2LongOpenHashMap();
        this.carryingWordHashes = new IntOpenHashSet();

        phraseHash2Subject.defaultReturnValue(LoreSetting.LORE_SUBJECT_NONE);

        for (String word : LoreSetting.LORE_CARRYING_WORDS)
            carryingWordHashes.add(DialogueTextUtility.hashWord(word, 0, word.length()));

        // Scratch
        this.phraseScratchLorePhraseStruct = new LorePhraseStruct();
    }

    // Management \\

    void clear() {
        phraseHash2Subject.clear();
    }

    void add(String phrase, int source, int subjectID) {

        phraseScratchLorePhraseStruct.read(phrase);

        if (phraseScratchLorePhraseStruct.getWordCount() > 0)
            phraseHash2Subject.putIfAbsent(phraseScratchLorePhraseStruct.hashAll(), pack(source, subjectID));
    }

    void addShortened(String phrase, int source, int subjectID) {

        phraseScratchLorePhraseStruct.read(phrase);

        int wordCount = phraseScratchLorePhraseStruct.getWordCount() - 1;

        if (wordCount > 0)
            phraseHash2Subject
                    .putIfAbsent(phraseScratchLorePhraseStruct.hash(1, wordCount), pack(source, subjectID));
    }

    private long pack(int source, int subjectID) {
        return (long) source << LoreSetting.LORE_SUBJECT_SOURCE_SHIFT | subjectID;
    }

    // Find \\

    long find(LorePhraseStruct lorePhraseStruct) {

        long found = LoreSetting.LORE_SUBJECT_NONE;

        this.foundWord = 0;
        this.foundWordCount = 0;

        for (int word = 0; word < lorePhraseStruct.getWordCount(); word++) {

            int limit = Math.min(lorePhraseStruct.getWordCount() - word, LoreSetting.LORE_PHRASE_MAX_WORDS);

            for (int wordCount = foundWordCount + 1; wordCount <= limit; wordCount++) {

                long subject = phraseHash2Subject.get(lorePhraseStruct.hash(word, wordCount));

                if (subject == LoreSetting.LORE_SUBJECT_NONE)
                    subject = phraseHash2Subject.get(lorePhraseStruct.hashSingular(word, wordCount));

                if (subject == LoreSetting.LORE_SUBJECT_NONE)
                    continue;

                found = subject;
                this.foundWord = word;
                this.foundWordCount = wordCount;
            }
        }

        return found;
    }

    boolean refersBack(LorePhraseStruct lorePhraseStruct) {

        for (int word = 0; word < lorePhraseStruct.getWordCount(); word++)
            if (carryingWordHashes.contains(lorePhraseStruct.getWordHash(word)))
                return true;

        return lorePhraseStruct.getWordCount() <= LoreSetting.LORE_CARRIED_MAX_WORDS;
    }

    // Accessible \\

    int getFoundWord() {
        return foundWord;
    }

    int getFoundWordCount() {
        return foundWordCount;
    }
}

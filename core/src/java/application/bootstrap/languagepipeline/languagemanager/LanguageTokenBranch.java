package application.bootstrap.languagepipeline.languagemanager;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.languagepipeline.language.LanguageHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class LanguageTokenBranch extends BranchPackage {

    /*
     * Cuts text into the tokens a language model reads, for LanguageManager and LanguageThinkBranch. The text is first
     * cut into pieces exactly as the models were trained to see it: a contraction's ending, a run of letters or of
     * marks with the one space before it, each digit alone, and runs of blank space. A piece starts as one token a byte
     * of its UTF-8, and the two neighbours whose merge was learned earliest are merged until none are left to merge.
     * Text never yields a turn mark, whatever it spells: those are only ever written by appendOpening() and
     * appendClosing(). Every piece is held on the calling thread's own scratch, so any thread may cut text.
     */

    // Scratch
    private LanguageTokenAsyncContainer languageTokenAsyncContainer;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.languageTokenAsyncContainer = create(LanguageTokenAsyncContainer.class);
    }

    // Turns \\

    void appendOpening(LanguageHandle languageHandle, String role, IntArrayList tokenIDs) {

        tokenIDs.add(languageHandle.getTurnOpenTokenID());
        encode(languageHandle, role, tokenIDs);
    }

    void appendClosing(LanguageHandle languageHandle, IntArrayList tokenIDs) {

        tokenIDs.add(languageHandle.getTurnCloseTokenID());
        encode(languageHandle, LanguageSetting.LANGUAGE_LINE_BREAK, tokenIDs);
    }

    void appendName(LanguageHandle languageHandle, String name, IntArrayList tokenIDs) {

        encode(languageHandle, name, tokenIDs);
        encode(languageHandle, LanguageSetting.LANGUAGE_LINE_BREAK, tokenIDs);
    }

    void appendBrief(LanguageHandle languageHandle, String brief, IntArrayList tokenIDs) {

        encode(languageHandle, brief, tokenIDs);
        encode(languageHandle, LanguageSetting.LANGUAGE_LINE_BREAK, tokenIDs);
    }

    // Encode \\

    void encode(LanguageHandle languageHandle, CharSequence text, IntArrayList tokenIDs) {

        LanguageTokenAsyncContainer threadLanguageTokenAsyncContainer = languageTokenAsyncContainer.getInstance();

        for (int start = 0; start < text.length();) {

            int end = findPieceEnd(text, start);

            threadLanguageTokenAsyncContainer.split(languageHandle, text, start, end);
            merge(languageHandle, threadLanguageTokenAsyncContainer);

            for (int i = 0; i < threadLanguageTokenAsyncContainer.pieceTokenCount; i++)
                tokenIDs.add(threadLanguageTokenAsyncContainer.pieceTokenIDs[i]);

            start = end;
        }
    }

    private void merge(LanguageHandle languageHandle, LanguageTokenAsyncContainer threadLanguageTokenAsyncContainer) {

        int[] pieceTokenIDs = threadLanguageTokenAsyncContainer.pieceTokenIDs;

        while (true) {

            int earliest = Integer.MAX_VALUE;
            int place = EngineSetting.INDEX_NOT_FOUND;

            for (int i = 0; i + 1 < threadLanguageTokenAsyncContainer.pieceTokenCount; i++) {

                int merged = languageHandle.getTokenIDFromMergedPair(packPair(pieceTokenIDs[i], pieceTokenIDs[i + 1]));

                if (merged != EngineSetting.INDEX_NOT_FOUND && merged < earliest) {
                    earliest = merged;
                    place = i;
                }
            }

            if (place == EngineSetting.INDEX_NOT_FOUND)
                return;

            threadLanguageTokenAsyncContainer.join(place, earliest);
        }
    }

    static long packPair(int leftTokenID, int rightTokenID) {
        return (long) leftTokenID << LanguageSetting.LANGUAGE_MERGE_SHIFT
                | rightTokenID & LanguageSetting.LANGUAGE_MERGE_MASK;
    }

    // Pieces \\

    private int findPieceEnd(CharSequence text, int start) {

        if (Character.isDigit(text.charAt(start)))
            return start + 1;

        int contractionEnd = findContractionEnd(text, start);

        if (contractionEnd > start)
            return contractionEnd;

        int bodyStart = text.charAt(start) == ' ' && start + 1 < text.length() ? start + 1 : start;
        char opening = text.charAt(bodyStart);

        if (Character.isLetter(opening))
            return findLetterEnd(text, bodyStart);

        if (!Character.isWhitespace(opening) && !Character.isDigit(opening))
            return findMarkEnd(text, bodyStart);

        return findBlankEnd(text, start);
    }

    private int findContractionEnd(CharSequence text, int start) {

        for (int i = 0; i < LanguageSetting.LANGUAGE_CONTRACTIONS.length; i++) {

            String contraction = LanguageSetting.LANGUAGE_CONTRACTIONS[i];

            if (matches(text, start, contraction))
                return start + contraction.length();
        }

        return start;
    }

    private boolean matches(CharSequence text, int start, String sought) {

        if (start + sought.length() > text.length())
            return false;

        for (int i = 0; i < sought.length(); i++)
            if (text.charAt(start + i) != sought.charAt(i))
                return false;

        return true;
    }

    private int findLetterEnd(CharSequence text, int start) {

        int end = start;

        while (end < text.length() && Character.isLetter(text.charAt(end)))
            end++;

        return end;
    }

    private int findMarkEnd(CharSequence text, int start) {

        int end = start;

        while (end < text.length() && !Character.isLetterOrDigit(text.charAt(end))
                && !Character.isWhitespace(text.charAt(end)))
            end++;

        return end;
    }

    private int findBlankEnd(CharSequence text, int start) {

        int end = start;

        while (end < text.length() && Character.isWhitespace(text.charAt(end)))
            end++;

        return end == text.length() || Character.isDigit(text.charAt(end)) || end == start + 1 ? end : end - 1;
    }
}

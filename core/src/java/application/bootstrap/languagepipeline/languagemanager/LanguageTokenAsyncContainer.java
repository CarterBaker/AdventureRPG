package application.bootstrap.languagepipeline.languagemanager;

import java.nio.charset.StandardCharsets;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.languagepipeline.language.LanguageHandle;
import engine.root.AsyncContainerPackage;

class LanguageTokenAsyncContainer extends AsyncContainerPackage {

    /*
     * Per-thread memory of one piece of text being cut into tokens. split() starts it as one token for every byte of
     * the piece, and join() puts a merged token in the place of the two it was made of. A piece longer than
     * LANGUAGE_PIECE_BYTES_MAX keeps only its start.
     */

    // Piece
    int[] pieceTokenIDs;
    int pieceTokenCount;

    // Internal \\

    @Override
    protected void create() {

        // Piece
        this.pieceTokenIDs = new int[LanguageSetting.LANGUAGE_PIECE_BYTES_MAX];
    }

    // Piece \\

    void split(LanguageHandle languageHandle, CharSequence text, int start, int end) {

        this.pieceTokenCount = 0;

        for (int i = start; i < end;) {

            int letter = Character.codePointAt(text, i);

            if (letter <= LanguageSetting.LANGUAGE_SAYABLE_LAST)
                add(languageHandle, letter);
            else
                splitWide(languageHandle, letter);

            i += Character.charCount(letter);
        }
    }

    private void splitWide(LanguageHandle languageHandle, int letter) {

        byte[] letterBytes = Character.toString(letter).getBytes(StandardCharsets.UTF_8);

        for (int i = 0; i < letterBytes.length; i++)
            add(languageHandle, letterBytes[i] & LanguageSetting.LANGUAGE_BYTE_MASK);
    }

    private void add(LanguageHandle languageHandle, int byteValue) {
        if (pieceTokenCount < pieceTokenIDs.length)
            pieceTokenIDs[pieceTokenCount++] = languageHandle.getTokenIDFromByteValue(byteValue);
    }

    void join(int place, int mergedTokenID) {

        pieceTokenIDs[place] = mergedTokenID;
        this.pieceTokenCount--;
        System.arraycopy(
                pieceTokenIDs, place + LanguageSetting.LANGUAGE_MERGE_TOKENS, pieceTokenIDs, place + 1,
                pieceTokenCount - place - 1);
    }
}

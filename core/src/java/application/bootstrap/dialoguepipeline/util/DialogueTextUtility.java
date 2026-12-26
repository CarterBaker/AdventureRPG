package application.bootstrap.dialoguepipeline.util;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class DialogueTextUtility extends EngineUtility {

    /*
     * Finishes generated speech and reads it back. polish() makes the pieces a reply was assembled from read as one
     * sentence, in place: runs of spaces closed up and none left before a mark, a full stop dropped where a sentence
     * had already ended, "a" and "an" matched to the word that follows, every sentence opened with a capital and the
     * last one closed. An action written between asterisks keeps its small letters; tidy() only closes up the spaces,
     * as a name is written. hashWords() walks finished text word by word, handing back the stable number of each in
     * lower case, which the wording model pairs. readValue() reads a value written in angle brackets, as a quick reply
     * names one, and namesValue() tells whether a text names one at all.
     */

    // Polish \\

    public static void polish(StringBuilder textStringBuilder) {

        closeSpaces(textStringBuilder);
        matchArticles(textStringBuilder);
        capitalise(textStringBuilder);
        closeSentence(textStringBuilder);
    }

    public static void tidy(StringBuilder textStringBuilder) {
        closeSpaces(textStringBuilder);
    }

    private static void closeSpaces(StringBuilder textStringBuilder) {

        int write = 0;
        boolean spaced = false;

        for (int read = 0; read < textStringBuilder.length(); read++) {

            char character = textStringBuilder.charAt(read);

            if (Character.isWhitespace(character)) {
                spaced = write > 0;
                continue;
            }

            if (character == DialogueSetting.DIALOGUE_SENTENCE_CLOSE && write > 0
                    && isSentenceEnd(textStringBuilder.charAt(write - 1)))
                continue;

            if (spaced && !isMark(character))
                textStringBuilder.setCharAt(write++, ' ');

            spaced = false;
            textStringBuilder.setCharAt(write++, character);
        }

        textStringBuilder.setLength(write);
    }

    private static void matchArticles(StringBuilder textStringBuilder) {
        for (int i = 0; i < textStringBuilder.length(); i++) {

            if (Character.toLowerCase(textStringBuilder.charAt(i)) != 'a'
                    || (i > 0 && isWordCharacter(textStringBuilder.charAt(i - 1))))
                continue;

            boolean lengthened =
                    i + 1 < textStringBuilder.length() && Character.toLowerCase(textStringBuilder.charAt(i + 1)) == 'n';
            int end = lengthened ? i + DialogueSetting.DIALOGUE_ARTICLE_LONG_LETTERS : i + 1;

            if (end + 1 >= textStringBuilder.length() || textStringBuilder.charAt(end) != ' '
                    || !Character.isLetter(textStringBuilder.charAt(end + 1)))
                continue;

            boolean vowel = DialogueSetting.DIALOGUE_VOWELS.indexOf(
                    Character.toLowerCase(textStringBuilder.charAt(end + 1))) != EngineSetting.INDEX_NOT_FOUND;

            if (vowel && !lengthened)
                textStringBuilder.insert(i + 1, 'n');

            if (!vowel && lengthened)
                textStringBuilder.deleteCharAt(i + 1);
        }
    }

    private static void capitalise(StringBuilder textStringBuilder) {

        boolean opening = true;

        for (int i = 0; i < textStringBuilder.length(); i++) {

            char character = textStringBuilder.charAt(i);

            if (isSentenceEnd(character)) {
                opening = true;
                continue;
            }

            if (Character.isWhitespace(character))
                continue;

            if (opening && Character.isLetter(character))
                textStringBuilder.setCharAt(i, Character.toUpperCase(character));

            opening = false;
        }
    }

    private static void closeSentence(StringBuilder textStringBuilder) {
        if (textStringBuilder.length() > 0
                && Character.isLetterOrDigit(textStringBuilder.charAt(textStringBuilder.length() - 1)))
            textStringBuilder.append(DialogueSetting.DIALOGUE_SENTENCE_CLOSE);
    }

    public static void appendCapitalised(StringBuilder textStringBuilder, String word) {

        if (word.isEmpty())
            return;

        textStringBuilder.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
    }

    public static String toName(String word) {
        return word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }

    // Words \\

    public static int findWordEnd(CharSequence text, int start) {

        int end = start;

        while (end < text.length() && isWordCharacter(text.charAt(end)))
            end++;

        return end;
    }

    public static int findWordStart(CharSequence text, int from) {

        int start = from;

        while (start < text.length() && !isWordCharacter(text.charAt(start)))
            start++;

        return start;
    }

    public static int hashWord(CharSequence text, int start, int end) {

        int hash = EngineSetting.FNV_OFFSET_BASIS;

        for (int i = start; i < end; i++) {
            hash ^= Character.toLowerCase(text.charAt(i));
            hash *= EngineSetting.FNV_PRIME;
        }

        return hash;
    }

    public static boolean isWordCharacter(char character) {
        return DialogueArpgUtility.isWordCharacter(character);
    }

    // Values \\

    public static DialogueValue readValue(String text, int open) {

        int close = text.indexOf(DialogueSetting.DIALOGUE_LINE_VALUE_CLOSE, open);

        return close == EngineSetting.INDEX_NOT_FOUND ? null : DialogueValue.find(text, open + 1, close);
    }

    public static boolean namesValue(String text, DialogueValue value) {

        int open = text.indexOf(DialogueSetting.DIALOGUE_LINE_VALUE_OPEN);

        while (open != EngineSetting.INDEX_NOT_FOUND) {

            if (readValue(text, open) == value)
                return true;

            open = text.indexOf(DialogueSetting.DIALOGUE_LINE_VALUE_OPEN, open + 1);
        }

        return false;
    }

    private static boolean isMark(char character) {
        return DialogueSetting.DIALOGUE_MARKS.indexOf(character) != EngineSetting.INDEX_NOT_FOUND;
    }

    private static boolean isSentenceEnd(char character) {
        return DialogueSetting.DIALOGUE_SENTENCE_ENDS.indexOf(character) != EngineSetting.INDEX_NOT_FOUND;
    }
}

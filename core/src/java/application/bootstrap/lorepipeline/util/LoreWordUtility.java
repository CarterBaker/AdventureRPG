package application.bootstrap.lorepipeline.util;

import application.bootstrap.lorepipeline.LoreSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class LoreWordUtility extends EngineUtility {

    /*
     * Writes the names of things into told facts as a person would say them, in small letters: one of a thing with its
     * article, several with their count, a thing that is not counted, or whose name is a plural already, as it stands.
     * appendSeparator() sets the members of a list apart. Everything is written into the text it is given and nothing
     * is made on the way.
     */

    // Names \\

    public static void appendDescribed(StringBuilder stringBuilder, String name, String description) {

        appendName(stringBuilder, name);
        capitalise(stringBuilder, stringBuilder.length() - name.length());
        stringBuilder.append(LoreSetting.LORE_DESCRIPTION_OPENING).append(description);
    }

    public static void appendName(StringBuilder stringBuilder, String name) {
        for (int i = 0; i < name.length(); i++)
            stringBuilder.append(Character.toLowerCase(name.charAt(i)));
    }

    public static void appendCount(StringBuilder stringBuilder, String name, int count) {

        if (count > 1) {
            stringBuilder.append(count).append(' ');
            appendPlural(stringBuilder, name);
            return;
        }

        if (!isUncounted(name))
            stringBuilder.append(isVowel(name.charAt(0))
                    ? LoreSetting.LORE_ARTICLE_VOWEL
                    : LoreSetting.LORE_ARTICLE);

        appendName(stringBuilder, name);
    }

    public static void appendPlural(StringBuilder stringBuilder, String name) {

        appendName(stringBuilder, name);

        if (isUncounted(name))
            return;

        int last = stringBuilder.length() - 1;
        char ending = stringBuilder.charAt(last);

        if (ending == LoreSetting.LORE_PLURAL_TURNED_LETTER
                && name.length() >= LoreSetting.LORE_PLURAL_TURNED_MIN_LETTERS
                && !isVowel(stringBuilder.charAt(last - 1))) {
            stringBuilder.setLength(last);
            stringBuilder.append(LoreSetting.LORE_PLURAL_TURNED);
        } else if (LoreSetting.LORE_PLURAL_LONG_LETTERS.indexOf(ending) != EngineSetting.INDEX_NOT_FOUND)
            stringBuilder.append(LoreSetting.LORE_PLURAL_LONG);
        else
            stringBuilder.append(LoreSetting.LORE_PLURAL_ENDING);
    }

    public static void capitalise(StringBuilder stringBuilder, int start) {
        stringBuilder.setCharAt(start, Character.toUpperCase(stringBuilder.charAt(start)));
    }

    private static boolean isUncounted(String name) {

        if (Character.toLowerCase(name.charAt(name.length() - 1)) == LoreSetting.LORE_PLURAL_ENDING)
            return true;

        for (int i = 0; i < LoreSetting.LORE_UNCOUNTED_WORDS.length; i++) {

            String word = LoreSetting.LORE_UNCOUNTED_WORDS[i];
            int start = name.length() - word.length();

            if (start >= 0 && name.regionMatches(true, start, word, 0, word.length())
                    && (start == 0 || name.charAt(start - 1) == ' '))
                return true;
        }

        return false;
    }

    private static boolean isVowel(char character) {
        return LoreSetting.LORE_VOWELS.indexOf(Character.toLowerCase(character)) != EngineSetting.INDEX_NOT_FOUND;
    }

    // Lists \\

    public static void appendSeparator(StringBuilder stringBuilder, int index, int count) {
        if (index > 0)
            stringBuilder.append(index == count - 1 ? LoreSetting.LORE_LIST_LAST : LoreSetting.LORE_LIST_SEPARATOR);
    }
}

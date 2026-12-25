package editor.bootstrap.propertiespipeline.util;

import editor.bootstrap.infopipeline.InfoSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class LabelUtility extends EngineUtility {

    /*
     * Stateless text every editor label shares: a data key read as words,
     * each begun in upper case, so a field, a rig part or any other name
     * written in lower case with underscores reads as a person would write
     * it.
     */

    // Words \\

    public static String splitWords(String name) {

        StringBuilder stringBuilder = new StringBuilder(name.length() * EngineSetting.SCRATCH_BUFFER_GROWTH_FACTOR);

        for (int i = 0; i < name.length(); i++) {

            if (i > 0 && Character.isUpperCase(name.charAt(i)) && !Character.isUpperCase(name.charAt(i - 1)))
                stringBuilder.append(InfoSetting.INFO_LABEL_WORD_SEPARATOR);

            stringBuilder.append(name.charAt(i));
        }

        return stringBuilder.toString();
    }

    public static String toWords(String key) {

        StringBuilder stringBuilder = new StringBuilder(key.length());
        boolean wordStart = true;

        for (int i = 0; i < key.length(); i++) {

            char character = key.charAt(i);

            if (character == InfoSetting.INFO_KEY_WORD_SEPARATOR) {
                stringBuilder.append(InfoSetting.INFO_LABEL_WORD_SEPARATOR);
                wordStart = true;
                continue;
            }

            stringBuilder.append(wordStart ? Character.toUpperCase(character) : character);
            wordStart = false;
        }

        return stringBuilder.toString();
    }
}

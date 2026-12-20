package application.bootstrap.craftingpipeline.util;

import application.bootstrap.craftingpipeline.CraftingSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class DraftNameUtility extends EngineUtility {

    /*
     * The one way a name typed at a drafting table or the easel becomes
     * the resource name a ship, a structure or a design is kept under: its words run
     * together into one PascalCase word, every character that is no letter
     * or digit dropped, a space or a hyphen starting a new word. A resource
     * name read back as words splits it before each capital that follows a
     * lower-case letter.
     */

    // Names \\

    public static String toResourceName(String displayName) {

        StringBuilder stringBuilder = new StringBuilder(displayName.length());
        boolean wordStart = true;

        for (int i = 0; i < displayName.length(); i++) {

            char character = displayName.charAt(i);

            if (!Character.isLetterOrDigit(character)) {
                wordStart = character == CraftingSetting.DRAFTING_NAME_WORD_SEPARATOR
                        || character == CraftingSetting.DRAFTING_NAME_WORD_JOINER || wordStart;
                continue;
            }

            stringBuilder.append(wordStart ? Character.toUpperCase(character) : character);
            wordStart = false;
        }

        return stringBuilder.toString();
    }

    public static String toWords(String resourceName) {

        StringBuilder stringBuilder = new StringBuilder(resourceName.length()
                + resourceName.length() / EngineSetting.HALVES_PER_WHOLE);

        for (int i = 0; i < resourceName.length(); i++) {

            char character = resourceName.charAt(i);

            if (i > 0 && Character.isUpperCase(character) && !Character.isUpperCase(resourceName.charAt(i - 1)))
                stringBuilder.append(CraftingSetting.DRAFTING_NAME_WORD_SEPARATOR);

            stringBuilder.append(character);
        }

        return stringBuilder.toString();
    }
}

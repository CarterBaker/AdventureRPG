package application.bootstrap.shipwrightpipeline.util;

import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class ShipNameUtility extends EngineUtility {

    /*
     * The one way a name typed at the drafting table or the easel becomes
     * the resource name a ship or a design is kept under: its words run
     * together into one PascalCase word, every character that is no letter
     * or digit dropped, a space or a hyphen starting a new word. A resource
     * name read back as words splits it before each capital that follows a
     * lower-case letter.
     */

    // Names \\

    // A display name's words run together into one PascalCase word, empty when it holds no letter or digit
    public static String toResourceName(String displayName) {

        StringBuilder resourceName = new StringBuilder(displayName.length());
        boolean wordStart = true;

        for (int i = 0; i < displayName.length(); i++) {

            char character = displayName.charAt(i);

            if (!Character.isLetterOrDigit(character)) {
                wordStart = character == EngineSetting.SHIP_NAME_WORD_SEPARATOR
                        || character == EngineSetting.SHIP_NAME_WORD_JOINER || wordStart;
                continue;
            }

            resourceName.append(wordStart ? Character.toUpperCase(character) : character);
            wordStart = false;
        }

        return resourceName.toString();
    }

    // A resource name read as words: NordicCross reads Nordic Cross
    public static String toWords(String resourceName) {

        StringBuilder words = new StringBuilder(resourceName.length() + resourceName.length() / 2);

        for (int i = 0; i < resourceName.length(); i++) {

            char character = resourceName.charAt(i);

            if (i > 0 && Character.isUpperCase(character) && !Character.isUpperCase(resourceName.charAt(i - 1)))
                words.append(EngineSetting.SHIP_NAME_WORD_SEPARATOR);

            words.append(character);
        }

        return words.toString();
    }
}

package application.bootstrap.menupipeline.util;

import engine.input.Input;
import engine.input.Keys;
import engine.root.EngineUtility;

public class NameInputUtility extends EngineUtility {

    /*
     * The one way a name is typed in the game, shared by every name field. Keys
     * only ever produce letters, digits, single inner spaces, hyphens and
     * apostrophes, so every name is also a valid save file name, and every key
     * pressed in a frame is taken, so fast typing never drops a letter.
     * Backspace takes the last character back, and goes on taking them while it is held.
     */

    // Typing \\

    public static boolean typeName(Input rawInput, StringBuilder nameStringBuilder, int maxLength) {

        boolean changed = false;

        if (rawInput.isKeyRepeated(Keys.BACKSPACE) && nameStringBuilder.length() > 0) {
            nameStringBuilder.deleteCharAt(nameStringBuilder.length() - 1);
            changed = true;
        }

        boolean shift = rawInput.isKeyDown(Keys.SHIFT_LEFT) || rawInput.isKeyDown(Keys.SHIFT_RIGHT);

        for (int key = Keys.A; key <= Keys.Z; key++)
            if (rawInput.isKeyClicked(key))
                changed |= append(nameStringBuilder, shift ? (char) key : Character.toLowerCase((char) key), maxLength);

        for (int key = Keys.NUM_0; key <= Keys.NUM_9; key++)
            if (rawInput.isKeyClicked(key))
                changed |= append(nameStringBuilder, (char) key, maxLength);

        if (rawInput.isKeyClicked(Keys.MINUS))
            changed |= append(nameStringBuilder, '-', maxLength);

        if (rawInput.isKeyClicked(Keys.APOSTROPHE))
            changed |= append(nameStringBuilder, '\'', maxLength);

        if (rawInput.isKeyClicked(Keys.SPACE) && canAppendSpace(nameStringBuilder))
            changed |= append(nameStringBuilder, ' ', maxLength);

        return changed;
    }

    private static boolean canAppendSpace(StringBuilder nameStringBuilder) {
        return nameStringBuilder.length() > 0 && nameStringBuilder.charAt(nameStringBuilder.length() - 1) != ' ';
    }

    private static boolean append(StringBuilder nameStringBuilder, char character, int maxLength) {

        if (nameStringBuilder.length() >= maxLength)
            return false;

        nameStringBuilder.append(character);

        return true;
    }
}

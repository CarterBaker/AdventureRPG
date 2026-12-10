package application.runtime.menueventsmanager.util;

import application.bootstrap.menupipeline.menu.MenuInstance;
import engine.root.EngineUtility;

public class SpeechLineUtility extends EngineUtility {

    /*
     * The one way spoken words are laid over a menu's lines, shared by the talk
     * menu's papers and the bubbles over speakers' heads. The text is broken at
     * spaces so each line holds as many words as fit its length, and whatever
     * is left over is kept on the last line.
     */

    // Lines \\

    // The text broken over consecutive entry points of the menu, from the first
    public static void showLines(MenuInstance menu, int firstEntry, int lineCount, int lineLength, CharSequence text) {

        int start = 0;

        for (int line = 0; line < lineCount; line++) {

            int end = line == lineCount - 1 ? text.length() : findBreak(text, start, lineLength);

            menu.getEntryPoint(firstEntry + line).setFontText(text.subSequence(start, end).toString());
            start = Math.min(text.length(), end + 1);
        }
    }

    // Where the line starting at an index ends: the last space within the line's length, or the text's end
    private static int findBreak(CharSequence text, int start, int lineLength) {

        if (text.length() - start <= lineLength)
            return text.length();

        for (int i = start + lineLength; i > start; i--)
            if (text.charAt(i) == ' ')
                return i;

        return start + lineLength;
    }
}

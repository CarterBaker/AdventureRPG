package editor.bootstrap.shortcutpipeline.util;

import engine.input.InputCode;
import engine.input.InputNameUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class ShortcutUtility extends EngineUtility {

    /*
     * Stateless text every shortcut is read out with: its keys as the editor
     * names them, modifiers first, "Ctrl + Shift + S", appended to a builder
     * its caller keeps, so the Settings page and the hint bar always read a
     * chord the same way and neither allocates to do it.
     */

    // Text \\

    public static void appendChord(StringBuilder textStringBuilder, int key, int modifiers) {

        int start = textStringBuilder.length();

        for (ShortcutModifier modifier : ShortcutModifier.VALUES) {

            if ((modifiers & modifier.getBit()) == 0)
                continue;

            if (textStringBuilder.length() > start)
                textStringBuilder.append(EngineSetting.INPUT_NAME_COMBO_SEPARATOR);

            textStringBuilder.append(modifier.getLabel());
        }

        if (key == EngineSetting.INDEX_NOT_FOUND)
            return;

        if (textStringBuilder.length() > start)
            textStringBuilder.append(EngineSetting.INPUT_NAME_COMBO_SEPARATOR);

        textStringBuilder.append(InputNameUtility.getName(InputCode.key(key)));
    }
}

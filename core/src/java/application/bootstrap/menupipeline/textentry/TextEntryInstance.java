package application.bootstrap.menupipeline.textentry;

import application.bootstrap.menupipeline.MenuSetting;
import engine.input.Input;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.InstancePackage;

public class TextEntryInstance extends InstancePackage {

    /*
     * One piece of text being typed, and its caret, the place the next character goes in at. Takes every character the
     * font can draw up to its longest length. Backspace and Delete take the character before or after the caret, Left
     * and Right step over one, Home and End go to either end; each goes on while its key is held, and Control makes the
     * step a whole word. The menu showing it hands it the window's characters and keys and draws the caret.
     */

    // Text
    private StringBuilder textStringBuilder;
    private int caret;

    // Settings
    private int maxLength;

    // Internal \\

    @Override
    protected void create() {
        this.textStringBuilder = new StringBuilder();
    }

    // Constructor \\

    public void constructor(int maxLength) {
        this.maxLength = maxLength;
    }

    // Text \\

    public void clear() {

        textStringBuilder.setLength(0);
        this.caret = 0;
    }

    public void set(CharSequence text) {

        clear();
        textStringBuilder.append(text);
        this.caret = textStringBuilder.length();
    }

    // Typing \\

    public boolean type(char character) {

        if (textStringBuilder.length() >= maxLength
                || MenuSetting.FONT_DEFAULT_CHARSET.indexOf(character) == EngineSetting.INDEX_NOT_FOUND)
            return false;

        textStringBuilder.insert(caret, character);
        this.caret++;

        return true;
    }

    public boolean edit(Input rawInput) {

        int lastCaret = caret;
        int lastLength = textStringBuilder.length();
        boolean words = rawInput.isKeyDown(Keys.CONTROL_LEFT) || rawInput.isKeyDown(Keys.CONTROL_RIGHT);

        if (rawInput.isKeyRepeated(Keys.BACKSPACE))
            take(findBefore(words), caret);

        if (rawInput.isKeyRepeated(Keys.DELETE))
            take(caret, findAfter(words));

        if (rawInput.isKeyRepeated(Keys.LEFT))
            this.caret = findBefore(words);

        if (rawInput.isKeyRepeated(Keys.RIGHT))
            this.caret = findAfter(words);

        if (rawInput.isKeyRepeated(Keys.HOME))
            this.caret = 0;

        if (rawInput.isKeyRepeated(Keys.END))
            this.caret = textStringBuilder.length();

        return caret != lastCaret || textStringBuilder.length() != lastLength;
    }

    private void take(int start, int end) {

        textStringBuilder.delete(start, end);
        this.caret = start;
    }

    private int findBefore(boolean word) {

        int place = Math.max(0, caret - 1);

        while (word && place > 0 && !isWordStart(place))
            place--;

        return place;
    }

    private int findAfter(boolean word) {

        int length = textStringBuilder.length();
        int place = Math.min(length, caret + 1);

        while (word && place < length && !isWordStart(place))
            place++;

        return place;
    }

    private boolean isWordStart(int place) {
        return textStringBuilder.charAt(place) != ' ' && textStringBuilder.charAt(place - 1) == ' ';
    }

    // Accessible \\

    public boolean isEmpty() {
        return textStringBuilder.isEmpty();
    }

    public CharSequence getText() {
        return textStringBuilder;
    }

    public int getCaret() {
        return caret;
    }
}

package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.search;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class SearchFieldStruct extends StructPackage {

    /*
     * The text typed into one search field and the label that shows it: the
     * placeholder in the muted color while it is empty and not focused,
     * otherwise the query with a caret while focused. It takes any character
     * the editor font draws, up to the search length, and matches text
     * ignoring case, so every search box in the editor types and matches the
     * same way.
     */

    // Field
    private final StringBuilder stringBuilder;
    private final String placeholder;
    private ElementInstance elementInstance;
    private boolean focused;

    // Colors
    private final MenuColorStruct menuColorStruct;
    private final MenuColorStruct placeholderColorMenuColorStruct;

    // Constructor \\

    public SearchFieldStruct(String placeholder) {

        // Field
        this.stringBuilder = new StringBuilder();
        this.placeholder = placeholder;

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.TEXT, MenuSetting.MENU_THEME_ALPHA_DEFAULT);
        this.placeholderColorMenuColorStruct =
                new MenuColorStruct(ThemeColor.TEXT_MUTED, MenuSetting.MENU_THEME_ALPHA_DEFAULT);
    }

    // Management \\

    public void bind(ElementInstance elementInstance) {

        this.elementInstance = elementInstance;
        refreshLabel();
    }

    public void focus() {

        this.focused = true;
        refreshLabel();
    }

    public void blur() {

        this.focused = false;
        refreshLabel();
    }

    public boolean type(char character) {

        if (!focused
                || MenuSetting.FONT_DEFAULT_CHARSET.indexOf(character) == EngineSetting.INDEX_NOT_FOUND
                || stringBuilder.length() >= EditorMenuSetting.SEARCH_QUERY_MAX_LENGTH)
            return false;

        stringBuilder.append(character);
        refreshLabel();

        return true;
    }

    public boolean erase() {

        if (stringBuilder.length() == 0)
            return false;

        stringBuilder.setLength(stringBuilder.length() - 1);
        refreshLabel();

        return true;
    }

    public boolean clear() {

        if (stringBuilder.length() == 0)
            return false;

        stringBuilder.setLength(0);
        refreshLabel();

        return true;
    }

    private void refreshLabel() {

        if (elementInstance == null)
            return;

        boolean showsPlaceholder = stringBuilder.length() == 0 && !focused;

        elementInstance.setFontText(showsPlaceholder
                ? placeholder
                : focused ? stringBuilder + EditorMenuSetting.SEARCH_CARET : stringBuilder.toString());
        elementInstance.setColorOverride(showsPlaceholder ? placeholderColorMenuColorStruct : menuColorStruct);
    }

    // Matching \\

    public boolean matches(String text) {
        return indexIn(text) != EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean opens(String text) {
        return indexIn(text) == 0;
    }

    private int indexIn(String text) {

        int length = stringBuilder.length();

        if (length == 0)
            return 0;

        if (text == null)
            return EngineSetting.INDEX_NOT_FOUND;

        for (int start = 0; start + length <= text.length(); start++)
            if (regionMatches(text, start, length))
                return start;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean regionMatches(String text, int start, int length) {

        for (int i = 0; i < length; i++)
            if (Character.toLowerCase(text.charAt(start + i)) != Character.toLowerCase(stringBuilder.charAt(i)))
                return false;

        return true;
    }

    // Accessible \\

    public boolean isFocused() {
        return focused;
    }

    public boolean isEmpty() {
        return stringBuilder.length() == 0;
    }
}

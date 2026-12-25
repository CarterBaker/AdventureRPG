package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import java.util.function.Consumer;
import java.util.function.Predicate;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.runtime.EditorSetting;
import engine.input.Input;
import engine.input.InputListener;
import engine.input.Keys;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.io.FileUtility;

public class NameDialogBranch extends BranchPackage implements InputListener {

    /*
     * The editor's one text-entry dialog. Callers supply a title, a validation
     * rule, and a confirm action. Both forms read the dialog window's typed
     * characters, so every key layout, Shift and dead key types what it
     * should: a name dialog starts empty and takes any character the editor
     * font can draw that a file name may hold (spaces and underscores
     * included), a text dialog starts from the given text and takes any
     * character the font can draw. The given text starts selected, so typing
     * replaces it; the Right arrow or End keeps it and types after it, and
     * Ctrl+A selects it again. A mark shows the selection, or the caret at the
     * text's end.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;

    // Dialog
    private MenuInstance menuInstance;
    private Input textInput;
    private boolean freeText;
    private int maxLength;
    private StringBuilder stringBuilder;
    private Predicate<String> nameValidator;
    private Consumer<String> confirmAction;

    // Mark
    private boolean selected;
    private boolean markedSelected;
    private float markedWidth;

    // Internal \\

    @Override
    protected void create() {
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void update() {

        if (menuInstance == null)
            return;

        if (!menuInstance.getWindow().hasCompositeTarget()) {
            close();
            return;
        }

        updateNameInput();
        updateMark();
    }

    // Management \\

    public void open(
            WindowInstance windowInstance,
            String title,
            Predicate<String> nameValidator,
            Consumer<String> confirmAction) {
        openDialog(windowInstance, title, "", false, nameValidator, confirmAction);
    }

    public void openText(
            WindowInstance windowInstance,
            String title,
            String initialText,
            Predicate<String> textValidator,
            Consumer<String> confirmAction) {
        openDialog(windowInstance, title, initialText, true, textValidator, confirmAction);
    }

    private void openDialog(
            WindowInstance windowInstance,
            String title,
            String initialText,
            boolean freeText,
            Predicate<String> nameValidator,
            Consumer<String> confirmAction) {

        if (menuInstance != null)
            return;

        this.nameValidator = nameValidator;
        this.confirmAction = confirmAction;
        this.freeText = freeText;
        this.maxLength = freeText ? EditorMenuSetting.TEXT_INPUT_MAX_LENGTH : EditorSetting.NAME_INPUT_MAX_LENGTH;
        stringBuilder.setLength(0);
        stringBuilder.append(initialText, 0, Math.min(initialText.length(), maxLength));
        this.selected = !stringBuilder.isEmpty();
        this.markedWidth = EngineSetting.INDEX_NOT_FOUND;

        menuInstance =
                menuManager.openMenuWindow(EditorMenuSetting.MENU_EDITOR_NAME_DIALOG, windowInstance.getGLWindow());
        setEntryText(EditorMenuSetting.ENTRY_NAME_DIALOG_TITLE, title);
        refreshNameLabel();

        this.textInput = inputManager.getRawInput(menuInstance.getWindow());
        textInput.addListener(this);
    }

    public boolean isOpen() {
        return menuInstance != null;
    }

    // Dialog Events \\

    public void confirm() {

        if (menuInstance == null)
            return;

        String name = stringBuilder.toString();

        if (!nameValidator.test(name))
            return;

        Consumer<String> action = confirmAction;

        close();
        action.accept(name);
    }

    public void cancel() {
        close();
    }

    private void close() {

        if (menuInstance == null)
            return;

        if (textInput != null) {
            textInput.removeListener(this);
            textInput = null;
        }

        menuManager.closeMenuWindow(menuInstance);
        menuInstance = null;
        nameValidator = null;
        confirmAction = null;
        stringBuilder.setLength(0);
    }

    // Name Input \\

    private void updateNameInput() {

        Input rawInput = inputManager.getRawInput(menuInstance.getWindow());

        if (rawInput.isKeyClicked(Keys.ESCAPE)) {
            close();
            return;
        }

        if (rawInput.isKeyClicked(Keys.ENTER)
                || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            confirm();
            return;
        }

        if (rawInput.isKeyClicked(Keys.A)
                && (rawInput.isKeyDown(Keys.CONTROL_LEFT) || rawInput.isKeyDown(Keys.CONTROL_RIGHT)))
            this.selected = !stringBuilder.isEmpty();

        if (rawInput.isKeyClicked(Keys.RIGHT) || rawInput.isKeyClicked(Keys.END))
            this.selected = false;

        if (rawInput.isKeyClicked(Keys.BACKSPACE) || rawInput.isKeyRepeated(Keys.BACKSPACE)
                || selected && rawInput.isKeyClicked(Keys.DELETE))
            removeNameCharacter();
    }

    @Override
    public void onChar(char character) {

        if (textInput == null || MenuSetting.FONT_DEFAULT_CHARSET.indexOf(character) == EngineSetting.INDEX_NOT_FOUND)
            return;

        if (freeText || FileUtility.isFileNameCharacter(character))
            appendNameCharacter(character);
    }

    private void appendNameCharacter(char character) {

        clearSelection();

        if (stringBuilder.length() >= maxLength)
            return;

        stringBuilder.append(character);
        refreshNameLabel();
    }

    private void removeNameCharacter() {

        if (stringBuilder.length() == 0)
            return;

        if (!selected)
            stringBuilder.deleteCharAt(stringBuilder.length() - 1);

        clearSelection();
        refreshNameLabel();
    }

    private void clearSelection() {

        if (selected)
            stringBuilder.setLength(0);

        this.selected = false;
    }

    private void updateMark() {

        if (menuInstance == null)
            return;

        ElementInstance labelElementInstance = menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_NAME_DIALOG_LABEL);
        float padding = MenuSetting.FONT_FIT_PADDING_X_PIXELS * MenuSetting.FONT_FIT_PADDED_SIDES;
        float width = stringBuilder.isEmpty() ? 0f : Math.max(0f, Math.min(
                labelElementInstance.getComputedW(),
                labelElementInstance.resolveTextWidth(
                        labelElementInstance.resolveFontSize(labelElementInstance.getComputedH()))) - padding);

        if (width == markedWidth && selected == markedSelected)
            return;

        ElementInstance markElementInstance = menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_NAME_DIALOG_MARK);

        this.markedWidth = width;
        this.markedSelected = selected;
        markElementInstance.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(
                        EditorMenuSetting.TEXT_INPUT_MARK_LEFT_PIXELS + (selected ? 0f : width)),
                DimensionValueStruct.ofAbsolute(0f)));
        markElementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(selected ? width : EditorMenuSetting.TEXT_INPUT_CARET_PIXELS),
                DimensionValueStruct.ofAbsolute(EditorMenuSetting.TEXT_INPUT_MARK_HEIGHT_PIXELS)));
    }

    private void refreshNameLabel() {
        setEntryText(EditorMenuSetting.ENTRY_NAME_DIALOG_LABEL, stringBuilder.toString());
    }

    private void setEntryText(int entryPoint, String text) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance != null)
            elementInstance.setFontText(text);
    }
}

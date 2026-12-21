package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageeditormanager.ImageEditorManager;
import editor.bootstrap.propertiespipeline.util.SliderUtility;
import engine.input.Input;
import engine.input.Keys;
import engine.root.BranchPackage;

public class NewImageDialogBranch extends BranchPackage {

    /*
     * The File menu's New dialog for the Image Editor, as a painting tool's
     * New Document dialog: opened over the whole window the request came
     * from once the image is named, it holds the name, the width and height
     * (each a slider across the sizes an image may take, step buttons and a
     * typed value) and the background its first layer is filled with, clear,
     * white, black or the paint colour. Create makes the image and closes;
     * Cancel or Escape closes with nothing made. It follows its window's size
     * while open.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private ImageEditorManager imageEditorManager;
    private NameDialogBranch nameDialogBranch;

    // Dialog
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance widthRowElementInstance;
    private ElementInstance heightRowElementInstance;
    private ElementInstance backgroundRowElementInstance;

    // Image
    private String imageName;
    private int width;
    private int height;
    private int background;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.imageEditorManager = get(ImageEditorManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
    }

    @Override
    protected void update() {

        if (menuInstance == null)
            return;

        WindowInstance windowInstance = menuInstance.getWindow();

        if (!windowInstance.hasCompositeTarget()) {
            close();
            return;
        }

        fitToWindow(windowInstance);

        Input rawInput = inputManager.getRawInput(windowInstance);

        if (!nameDialogBranch.isOpen() && rawInput.isKeyClicked(Keys.ESCAPE))
            cancel();
    }

    // Dialog \\

    public void open(WindowInstance windowInstance, String imageName) {

        if (menuInstance != null)
            return;

        this.imageName = imageName;
        this.width = EditorMenuSetting.IMAGE_EDITOR_SIZE_DEFAULT;
        this.height = EditorMenuSetting.IMAGE_EDITOR_SIZE_DEFAULT;
        this.background = EditorMenuSetting.IMAGE_EDITOR_BACKGROUND_DEFAULT;
        this.menuInstance =
                menuManager.openMenuWindow(EditorMenuSetting.MENU_NEW_IMAGE_DIALOG, windowInstance.getGLWindow());

        menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_NEW_IMAGE_TITLE).setFontText(
                EditorMenuSetting.NEW_IMAGE_TITLE);
        menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_NEW_IMAGE_STATUS).setFontText(
                EditorMenuSetting.NEW_IMAGE_HINT);
        injectRows();
        refreshRows();
    }

    private void close() {

        if (menuInstance == null)
            return;

        menuManager.closeMenuWindow(menuInstance);
        this.menuInstance = null;
    }

    private void fitToWindow(WindowInstance windowInstance) {

        WindowInstance osWindowInstance = windowInstance.getGLWindow();

        if (!windowInstance.isPlacedAt(0f, 0f, osWindowInstance.getWidth(), osWindowInstance.getHeight()))
            windowInstance.place(0f, 0f, osWindowInstance.getWidth(), osWindowInstance.getHeight());
    }

    // Rows \\

    private void injectRows() {

        menuManager.inject(
                menuInstance, EditorMenuSetting.ENTRY_NEW_IMAGE_OPTIONS, EditorMenuSetting.MENU_NEW_IMAGE_HEADER_ROW,
                row -> row.findChildById(EditorMenuSetting.ELEMENT_NEW_IMAGE_ROW_LABEL)
                        .setFontText(EditorMenuSetting.NEW_IMAGE_HEADER));
        this.elementInstance = injectRow(EditorMenuSetting.MENU_NEW_IMAGE_TEXT_ROW,
                EditorMenuSetting.NEW_IMAGE_LABEL_NAME, EditorMenuSetting.NEW_IMAGE_FIELD_NAME);
        this.widthRowElementInstance = injectRow(EditorMenuSetting.MENU_NEW_IMAGE_SLIDER_ROW,
                EditorMenuSetting.NEW_IMAGE_LABEL_WIDTH, EditorMenuSetting.NEW_IMAGE_FIELD_WIDTH);
        this.heightRowElementInstance = injectRow(EditorMenuSetting.MENU_NEW_IMAGE_SLIDER_ROW,
                EditorMenuSetting.NEW_IMAGE_LABEL_HEIGHT, EditorMenuSetting.NEW_IMAGE_FIELD_HEIGHT);
        this.backgroundRowElementInstance = injectRow(EditorMenuSetting.MENU_NEW_IMAGE_OPTION_ROW,
                EditorMenuSetting.NEW_IMAGE_LABEL_BACKGROUND, EditorMenuSetting.NEW_IMAGE_FIELD_BACKGROUND);
    }

    private ElementInstance injectRow(String template, String label, String field) {
        return menuManager.inject(menuInstance, EditorMenuSetting.ENTRY_NEW_IMAGE_OPTIONS, template, row -> {
            row.findChildById(EditorMenuSetting.ELEMENT_NEW_IMAGE_ROW_LABEL).setFontText(label);
            bind(row, EditorMenuSetting.ELEMENT_NEW_IMAGE_ROW_VALUE_BUTTON, field);
            bind(row, EditorMenuSetting.ELEMENT_NEW_IMAGE_ROW_PREVIOUS, field);
            bind(row, EditorMenuSetting.ELEMENT_NEW_IMAGE_ROW_NEXT, field);

            ElementInstance elementInstance = row.findChildById(EditorMenuSetting.ELEMENT_NEW_IMAGE_SLIDER_TRACK);

            if (elementInstance != null)
                elementInstance.setOnDragArgOverride(field);
        });
    }

    private void bind(ElementInstance elementInstance, String elementID, String field) {

        ElementInstance elementElementInstance = elementInstance.findChildById(elementID);

        if (elementElementInstance != null)
            elementElementInstance.setActionArgOverride(field);
    }

    private void refreshRows() {

        setValue(elementInstance, imageName);
        refreshSize(widthRowElementInstance, width);
        refreshSize(heightRowElementInstance, height);
        setValue(backgroundRowElementInstance, EditorMenuSetting.IMAGE_EDITOR_BACKGROUND_LABELS[background]);
    }

    private void refreshSize(ElementInstance elementInstance, int size) {

        ElementInstance trackElementInstance =
                elementInstance.findChildById(EditorMenuSetting.ELEMENT_NEW_IMAGE_SLIDER_TRACK);

        SliderUtility.placeKnob(
                trackElementInstance, EditorMenuSetting.ELEMENT_NEW_IMAGE_SLIDER_KNOB, SliderUtility.resolveStep(
                (float) (size - ImageEditorSetting.IMAGE_EDITOR_SIZE_MIN)
                        / (ImageEditorSetting.IMAGE_EDITOR_SIZE_MAX - ImageEditorSetting.IMAGE_EDITOR_SIZE_MIN)));
        setValue(elementInstance, Integer.toString(size));
    }

    private void setValue(ElementInstance elementInstance, String value) {
        elementInstance.findChildById(EditorMenuSetting.ELEMENT_NEW_IMAGE_ROW_VALUE).setFontText(value);
    }

    // Fields \\

    public void dragSlider(String field, WindowInstance windowInstance, ElementInstance elementInstance) {

        if (menuInstance == null)
            return;

        float fraction = SliderUtility.toFraction(SliderUtility.resolveStep(
                SliderUtility.resolveFraction(inputManager.getHoverMouseX(windowInstance), elementInstance)));

        setSize(field, Math.round(ImageEditorSetting.IMAGE_EDITOR_SIZE_MIN
                + fraction * (ImageEditorSetting.IMAGE_EDITOR_SIZE_MAX - ImageEditorSetting.IMAGE_EDITOR_SIZE_MIN)));
    }

    public void previousOption(String field) {
        stepField(field, -1);
    }

    public void nextOption(String field) {
        stepField(field, 1);
    }

    private void stepField(String field, int direction) {

        if (menuInstance == null)
            return;

        if (field.equals(EditorMenuSetting.NEW_IMAGE_FIELD_BACKGROUND)) {
            this.background = Math.floorMod(
                    background + direction,
                    EditorMenuSetting.IMAGE_EDITOR_BACKGROUND_LABELS.length);
            refreshRows();
            return;
        }

        setSize(field, getSize(field) + direction * EditorMenuSetting.IMAGE_EDITOR_SIZE_STEP);
    }

    public void typeOption(String field, WindowInstance windowInstance) {

        if (menuInstance == null || field.equals(EditorMenuSetting.NEW_IMAGE_FIELD_BACKGROUND))
            return;

        if (field.equals(EditorMenuSetting.NEW_IMAGE_FIELD_NAME)) {
            nameDialogBranch.openText(windowInstance, EditorMenuSetting.DIALOG_TITLE_NEW_IMAGE, imageName,
                    imageEditorManager::isImageNameAvailable, typed -> {
                        this.imageName = typed;
                        refreshRows();
                    });
            return;
        }

        nameDialogBranch.openText(
                windowInstance, EditorMenuSetting.DIALOG_TITLE_EDIT_VALUE, Integer.toString(getSize(field)),
                typed -> CharacterViewUtility.isNumber(typed)
                        && imageEditorManager.isSizeValid(Math.round(CharacterViewUtility.parseNumber(typed))),
                typed -> setSize(field, Math.round(CharacterViewUtility.parseNumber(typed))));
    }

    private void setSize(String field, int size) {

        int held = Math.clamp(size, ImageEditorSetting.IMAGE_EDITOR_SIZE_MIN, ImageEditorSetting.IMAGE_EDITOR_SIZE_MAX);

        if (field.equals(EditorMenuSetting.NEW_IMAGE_FIELD_WIDTH))
            this.width = held;
        else
            this.height = held;

        refreshRows();
    }

    private int getSize(String field) {
        return field.equals(EditorMenuSetting.NEW_IMAGE_FIELD_WIDTH) ? width : height;
    }

    // Buttons \\

    public void create() {

        if (menuInstance == null)
            return;

        imageEditorManager.newImage(imageName, width, height, imageEditorManager.resolveBackground(background));
        close();
    }

    public void cancel() {
        close();
    }
}

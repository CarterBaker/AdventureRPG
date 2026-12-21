package application.bootstrap.menupipeline.menueventsmanager.menus.settings;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.quickreply.QuickReplyLineStruct;
import application.bootstrap.dialoguepipeline.quickreplymanager.QuickReplyManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;
import engine.input.InputListener;
import engine.input.Keys;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettingsQuickReplyBranch extends BranchPackage implements InputListener {

    /*
     * Fills the Talk tab with the quick replies the talk board offers, one
     * folding section to each occasion — the opening of a talk, after each
     * thing a speaker may mean, and any turn — every section starting
     * folded. A line's switch turns it on or off; a click on its words
     * rewrites them in place, Enter keeping them and Escape leaving them, and
     * words cleared give a line back its own or take a line of the player's
     * away. Each section ends with a row adding a line of the player's own
     * for its occasion, and the page with one restoring every line. Every
     * edit goes through QuickReplyManager, which writes it into the settings
     * the menu saves as it closes. Only the game holds quick replies: where
     * this branch is not created, as in the launcher, the tab shows a note.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private IntentManager intentManager;
    private QuickReplyManager quickReplyManager;
    private SettingsMenuBranch settingsMenuBranch;

    // Colors
    private MenuColorStruct offMenuColorStruct;
    private MenuColorStruct writingMenuColorStruct;

    // Writing
    private SettingsSessionInstance writingSettingsSessionInstance;
    private String writingKey;
    private String writingOccasion;
    private StringBuilder writingStringBuilder;
    private ElementInstance writingLabelElementInstance;
    private Input writingInput;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.offMenuColorStruct = new MenuColorStruct(MenuSetting.SETTINGS_REPLY_OFF_COLOR);
        this.writingMenuColorStruct = new MenuColorStruct(MenuSetting.SETTINGS_REPLY_WRITING_COLOR);

        // Writing
        this.writingStringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.intentManager = get(IntentManager.class);
        this.quickReplyManager = get(QuickReplyManager.class);
        this.settingsMenuBranch = get(SettingsMenuBranch.class);
    }

    @Override
    protected void awake() {
        settingsMenuBranch.setQuickReplyBranch(this);
    }

    @Override
    protected void dispose() {
        releaseInput();
    }

    // Populate \\

    void populateQuickReplies(SettingsSessionInstance settingsSessionInstance) {

        ObjectArrayList<String> occasions = quickReplyManager.getOccasions();

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_QUICK_REPLIES);
        settingsMenuBranch.injectNote(settingsSessionInstance, MenuSetting.SETTINGS_NOTE_QUICK_REPLIES);
        settingsMenuBranch.injectNote(settingsSessionInstance, MenuSetting.SETTINGS_NOTE_QUICK_REPLY_WORDS);

        for (int i = 0; i < occasions.size(); i++)
            populateOccasion(settingsSessionInstance, occasions.get(i));

        injectAction(
                settingsSessionInstance,
                MenuSetting.MENU_SETTINGS_REPLY_RESTORE,
                MenuSetting.SETTINGS_ACTION_RESTORE_REPLIES,
                DialogueSetting.DIALOGUE_TEXT_NONE);
    }

    private void populateOccasion(SettingsSessionInstance settingsSessionInstance, String occasion) {

        ObjectArrayList<QuickReplyLineStruct> lines = quickReplyManager.getLines();
        boolean open = settingsSessionInstance.isOccasionOpen(occasion);
        int count = 0;

        for (int i = 0; i < lines.size(); i++)
            count += lines.get(i).getOccasion().equals(occasion) ? 1 : 0;

        injectHeader(settingsSessionInstance, occasion, open, count);

        if (!open)
            return;

        for (int i = 0; i < lines.size(); i++)
            if (lines.get(i).getOccasion().equals(occasion))
                injectLine(settingsSessionInstance, lines.get(i));

        if (isWriting(settingsSessionInstance) && writingKey == null && writingOccasion.equals(occasion))
            injectNewLine(settingsSessionInstance);

        injectAction(
                settingsSessionInstance,
                MenuSetting.MENU_SETTINGS_REPLY_ADD,
                MenuSetting.SETTINGS_ACTION_ADD_REPLY,
                occasion);
    }

    private void injectHeader(
            SettingsSessionInstance settingsSessionInstance,
            String occasion,
            boolean open,
            int count) {
        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_REPLY_HEADER,
                header -> {
                    header.setActionArgOverride(occasion);
                    header.findChildById(MenuSetting.ELEMENT_SETTINGS_REPLY_HEADER_LABEL).setFontText(
                            String.format(
                                    MenuSetting.SETTINGS_FORMAT_REPLY_HEADER,
                                    open ? MenuSetting.SETTINGS_REPLY_FOLD_OPEN
                                            : MenuSetting.SETTINGS_REPLY_FOLD_SHUT,
                                    resolveTitle(occasion),
                                    count));
                });
    }

    private void injectLine(
            SettingsSessionInstance settingsSessionInstance,
            QuickReplyLineStruct quickReplyLineStruct) {

        boolean written = isWriting(settingsSessionInstance) && quickReplyLineStruct.getKey().equals(writingKey);

        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_REPLY_ROW,
                row -> {
                    ElementInstance wordsElementInstance =
                            row.findChildById(MenuSetting.ELEMENT_SETTINGS_REPLY_WORDS);
                    ElementInstance labelElementInstance =
                            wordsElementInstance.findChildById(MenuSetting.ELEMENT_SETTINGS_REPLY_WORDS_LABEL);
                    ElementInstance turnElementInstance = row.findChildById(MenuSetting.ELEMENT_SETTINGS_REPLY_TURN);

                    wordsElementInstance.setActionArgOverride(quickReplyLineStruct.getKey());
                    turnElementInstance.setActionArgOverride(quickReplyLineStruct.getKey());
                    turnElementInstance.findChildById(
                            MenuSetting.ELEMENT_SETTINGS_REPLY_TURN_LABEL).setFontText(quickReplyLineStruct.isOn()
                                    ? MenuSetting.SETTINGS_VALUE_ON
                                    : MenuSetting.SETTINGS_VALUE_OFF);
                    labelElementInstance.setFontText(quickReplyLineStruct.getText());

                    if (!quickReplyLineStruct.isOn())
                        labelElementInstance.setColorOverride(offMenuColorStruct);

                    if (written)
                        showWriting(labelElementInstance);
                });
    }

    private void injectNewLine(SettingsSessionInstance settingsSessionInstance) {
        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_REPLY_ROW,
                row -> {
                    row.findChildById(MenuSetting.ELEMENT_SETTINGS_REPLY_TURN)
                            .findChildById(MenuSetting.ELEMENT_SETTINGS_REPLY_TURN_LABEL)
                            .setFontText(MenuSetting.SETTINGS_VALUE_ON);
                    showWriting(row.findChildById(MenuSetting.ELEMENT_SETTINGS_REPLY_WORDS)
                            .findChildById(MenuSetting.ELEMENT_SETTINGS_REPLY_WORDS_LABEL));
                });
    }

    private void injectAction(
            SettingsSessionInstance settingsSessionInstance,
            String template,
            String text,
            String argument) {
        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS, template,
                row -> {
                    row.setActionArgOverride(argument);
                    row.findChildById(MenuSetting.ELEMENT_SETTINGS_REPLY_ACTION_LABEL).setFontText(text);
                });
    }

    private String resolveTitle(String occasion) {

        if (occasion.equals(DialogueSetting.QUICK_REPLY_OCCASION_OPENING))
            return MenuSetting.SETTINGS_REPLY_OPENING;

        if (occasion.equals(DialogueSetting.QUICK_REPLY_OCCASION_ANY))
            return MenuSetting.SETTINGS_REPLY_ANY;

        String description = intentManager.getIntentHandleFromIntentName(occasion).getDescription();
        int end = description.endsWith(MenuSetting.SETTINGS_REPLY_DESCRIPTION_STOP)
                ? description.length() - MenuSetting.SETTINGS_REPLY_DESCRIPTION_STOP.length()
                : description.length();

        return String.format(MenuSetting.SETTINGS_FORMAT_REPLY_AFTER, description.substring(0, end));
    }

    // Actions \\

    public void foldOccasion(String occasion, WindowInstance windowInstance) {

        SettingsSessionInstance settingsSessionInstance = settingsMenuBranch.getSession(windowInstance);

        if (settingsSessionInstance == null)
            return;

        settingsSessionInstance.toggleOccasion(occasion);
        settingsMenuBranch.refreshOptions(settingsSessionInstance);
    }

    public void turnLine(String key, WindowInstance windowInstance) {

        SettingsSessionInstance settingsSessionInstance = settingsMenuBranch.getSession(windowInstance);

        if (settingsSessionInstance == null)
            return;

        quickReplyManager.turnLine(key);
        settingsMenuBranch.refreshOptions(settingsSessionInstance);
    }

    public void writeLine(String key, WindowInstance windowInstance) {

        QuickReplyLineStruct quickReplyLineStruct = quickReplyManager.findLine(key);

        if (quickReplyLineStruct != null)
            beginWriting(windowInstance, key, null, quickReplyLineStruct.getText());
    }

    public void addLine(String occasion, WindowInstance windowInstance) {
        beginWriting(windowInstance, null, occasion, DialogueSetting.DIALOGUE_TEXT_NONE);
    }

    public void restoreLines(WindowInstance windowInstance) {

        SettingsSessionInstance settingsSessionInstance = settingsMenuBranch.getSession(windowInstance);

        if (settingsSessionInstance == null)
            return;

        endWriting();
        quickReplyManager.restoreLines();
        settingsMenuBranch.refreshOptions(settingsSessionInstance);
    }

    // Writing \\

    private void beginWriting(WindowInstance windowInstance, String key, String occasion, String text) {

        SettingsSessionInstance settingsSessionInstance = settingsMenuBranch.getSession(windowInstance);

        if (settingsSessionInstance == null)
            return;

        endWriting();

        this.writingSettingsSessionInstance = settingsSessionInstance;
        this.writingKey = key;
        this.writingOccasion = occasion;
        this.writingInput = inputManager.getRawInput(windowInstance);

        writingStringBuilder.setLength(0);
        writingStringBuilder.append(text);
        writingInput.addListener(this);
        settingsMenuBranch.refreshOptions(settingsSessionInstance);
    }

    boolean isWriting(SettingsSessionInstance settingsSessionInstance) {
        return writingSettingsSessionInstance == settingsSessionInstance;
    }

    void updateWriting(SettingsSessionInstance settingsSessionInstance, Input rawInput) {

        if (rawInput.isKeyClicked(Keys.ESCAPE)) {
            endWriting();
            settingsMenuBranch.refreshOptions(settingsSessionInstance);
            return;
        }

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            keepWriting();
            return;
        }

        if (rawInput.isKeyClicked(Keys.BACKSPACE) && writingStringBuilder.length() > 0) {
            writingStringBuilder.setLength(writingStringBuilder.length() - 1);
            showWriting(writingLabelElementInstance);
        }
    }

    @Override
    public void onChar(char character) {

        if (writingSettingsSessionInstance == null
                || writingStringBuilder.length() >= DialogueSetting.QUICK_REPLY_LENGTH_MAX
                || MenuSetting.FONT_DEFAULT_CHARSET.indexOf(character) == EngineSetting.INDEX_NOT_FOUND)
            return;

        writingStringBuilder.append(character);
        showWriting(writingLabelElementInstance);
    }

    private void keepWriting() {

        SettingsSessionInstance settingsSessionInstance = writingSettingsSessionInstance;
        String text = writingStringBuilder.toString();

        if (writingKey != null)
            quickReplyManager.rewordLine(writingKey, text);
        else
            quickReplyManager.addLine(writingOccasion, text);

        endWriting();
        settingsMenuBranch.refreshOptions(settingsSessionInstance);
    }

    void endWriting() {

        releaseInput();

        this.writingSettingsSessionInstance = null;
        this.writingKey = null;
        this.writingOccasion = null;
        this.writingLabelElementInstance = null;
    }

    private void releaseInput() {

        if (writingInput == null)
            return;

        writingInput.removeListener(this);
        this.writingInput = null;
    }

    private void showWriting(ElementInstance labelElementInstance) {

        this.writingLabelElementInstance = labelElementInstance;

        labelElementInstance.setFontText(writingStringBuilder + MenuSetting.DIALOGUE_CARET);
        labelElementInstance.setColorOverride(writingMenuColorStruct);
    }
}

package application.runtime.menueventsmanager.menus.settings;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.quickreply.QuickReplyLineStruct;
import application.bootstrap.dialoguepipeline.quickreplymanager.QuickReplyManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.RuntimeSetting;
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
    private MenuColorStruct offColor;
    private MenuColorStruct writingColor;

    // Writing — the session a line is written in, the line's key or for a new line its occasion, the words so far
    // and the label showing them
    private SettingsSessionStruct writingSession;
    private String writingKey;
    private String writingOccasion;
    private StringBuilder writing;
    private ElementInstance writingLabel;
    private Input writingInput;

    // Base \\

    @Override
    protected void create() {

        // Colors
        this.offColor = new MenuColorStruct(RuntimeSetting.SETTINGS_REPLY_OFF_COLOR);
        this.writingColor = new MenuColorStruct(RuntimeSetting.SETTINGS_REPLY_WRITING_COLOR);

        // Writing
        this.writing = new StringBuilder();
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

    void populateQuickReplies(SettingsSessionStruct session) {

        ObjectArrayList<String> occasions = quickReplyManager.getOccasions();

        settingsMenuBranch.injectSectionHeader(session, RuntimeSetting.SETTINGS_SECTION_QUICK_REPLIES);
        settingsMenuBranch.injectNote(session, RuntimeSetting.SETTINGS_NOTE_QUICK_REPLIES);
        settingsMenuBranch.injectNote(session, RuntimeSetting.SETTINGS_NOTE_QUICK_REPLY_WORDS);

        for (int i = 0; i < occasions.size(); i++)
            populateOccasion(session, occasions.get(i));

        injectAction(
                session,
                RuntimeSetting.MENU_SETTINGS_REPLY_RESTORE,
                RuntimeSetting.SETTINGS_ACTION_RESTORE_REPLIES,
                DialogueSetting.DIALOGUE_TEXT_NONE);
    }

    private void populateOccasion(SettingsSessionStruct session, String occasion) {

        ObjectArrayList<QuickReplyLineStruct> lines = quickReplyManager.getLines();
        boolean open = session.isOccasionOpen(occasion);
        int count = 0;

        for (int i = 0; i < lines.size(); i++)
            count += lines.get(i).getOccasion().equals(occasion) ? 1 : 0;

        injectHeader(session, occasion, open, count);

        if (!open)
            return;

        for (int i = 0; i < lines.size(); i++)
            if (lines.get(i).getOccasion().equals(occasion))
                injectLine(session, lines.get(i));

        if (isWriting(session) && writingKey == null && writingOccasion.equals(occasion))
            injectNewLine(session);

        injectAction(
                session,
                RuntimeSetting.MENU_SETTINGS_REPLY_ADD,
                RuntimeSetting.SETTINGS_ACTION_ADD_REPLY,
                occasion);
    }

    private void injectHeader(SettingsSessionStruct session, String occasion, boolean open, int count) {
        menuManager.inject(
                session.getSettingsMenu(), RuntimeSetting.ENTRY_SETTINGS_OPTIONS,
                RuntimeSetting.MENU_SETTINGS_REPLY_HEADER,
                header -> {
                    header.setActionArgOverride(occasion);
                    header.findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_HEADER_LABEL).setFontText(
                            String.format(
                                    RuntimeSetting.SETTINGS_FORMAT_REPLY_HEADER,
                                    open ? RuntimeSetting.SETTINGS_REPLY_FOLD_OPEN
                                            : RuntimeSetting.SETTINGS_REPLY_FOLD_SHUT,
                                    resolveTitle(occasion),
                                    count));
                });
    }

    private void injectLine(SettingsSessionStruct session, QuickReplyLineStruct line) {

        boolean written = isWriting(session) && line.getKey().equals(writingKey);

        menuManager.inject(
                session.getSettingsMenu(), RuntimeSetting.ENTRY_SETTINGS_OPTIONS,
                RuntimeSetting.MENU_SETTINGS_REPLY_ROW,
                row -> {
                    ElementInstance words = row.findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_WORDS);
                    ElementInstance label = words.findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_WORDS_LABEL);
                    ElementInstance turn = row.findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_TURN);

                    words.setActionArgOverride(line.getKey());
                    turn.setActionArgOverride(line.getKey());
                    turn.findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_TURN_LABEL).setFontText(
                            line.isOn() ? RuntimeSetting.SETTINGS_VALUE_ON : RuntimeSetting.SETTINGS_VALUE_OFF);
                    label.setFontText(line.getText());

                    if (!line.isOn())
                        label.setColorOverride(offColor);

                    if (written)
                        showWriting(label);
                });
    }

    // The row a new line is written on, before it has words to keep
    private void injectNewLine(SettingsSessionStruct session) {
        menuManager.inject(
                session.getSettingsMenu(), RuntimeSetting.ENTRY_SETTINGS_OPTIONS,
                RuntimeSetting.MENU_SETTINGS_REPLY_ROW,
                row -> {
                    row.findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_TURN)
                            .findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_TURN_LABEL)
                            .setFontText(RuntimeSetting.SETTINGS_VALUE_ON);
                    showWriting(row.findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_WORDS)
                            .findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_WORDS_LABEL));
                });
    }

    private void injectAction(SettingsSessionStruct session, String template, String text, String argument) {
        menuManager.inject(
                session.getSettingsMenu(), RuntimeSetting.ENTRY_SETTINGS_OPTIONS, template,
                row -> {
                    row.setActionArgOverride(argument);
                    row.findChildById(RuntimeSetting.ELEMENT_SETTINGS_REPLY_ACTION_LABEL).setFontText(text);
                });
    }

    // What an occasion is called: the opening, any turn, or after the intent its description names
    private String resolveTitle(String occasion) {

        if (occasion.equals(DialogueSetting.QUICK_REPLY_OCCASION_OPENING))
            return RuntimeSetting.SETTINGS_REPLY_OPENING;

        if (occasion.equals(DialogueSetting.QUICK_REPLY_OCCASION_ANY))
            return RuntimeSetting.SETTINGS_REPLY_ANY;

        String description = intentManager.getIntentHandleFromIntentName(occasion).getDescription();
        int end = description.endsWith(RuntimeSetting.SETTINGS_REPLY_DESCRIPTION_STOP)
                ? description.length() - RuntimeSetting.SETTINGS_REPLY_DESCRIPTION_STOP.length()
                : description.length();

        return String.format(RuntimeSetting.SETTINGS_FORMAT_REPLY_AFTER, description.substring(0, end));
    }

    // Actions \\

    public void foldOccasion(String occasion, WindowInstance window) {

        SettingsSessionStruct session = settingsMenuBranch.getSession(window);

        if (session == null)
            return;

        session.toggleOccasion(occasion);
        settingsMenuBranch.refreshOptions(session);
    }

    public void turnLine(String key, WindowInstance window) {

        SettingsSessionStruct session = settingsMenuBranch.getSession(window);

        if (session == null)
            return;

        quickReplyManager.turnLine(key);
        settingsMenuBranch.refreshOptions(session);
    }

    public void writeLine(String key, WindowInstance window) {

        QuickReplyLineStruct line = quickReplyManager.findLine(key);

        if (line != null)
            beginWriting(window, key, null, line.getText());
    }

    public void addLine(String occasion, WindowInstance window) {
        beginWriting(window, null, occasion, DialogueSetting.DIALOGUE_TEXT_NONE);
    }

    public void restoreLines(WindowInstance window) {

        SettingsSessionStruct session = settingsMenuBranch.getSession(window);

        if (session == null)
            return;

        endWriting();
        quickReplyManager.restoreLines();
        settingsMenuBranch.refreshOptions(session);
    }

    // Writing \\

    private void beginWriting(WindowInstance window, String key, String occasion, String text) {

        SettingsSessionStruct session = settingsMenuBranch.getSession(window);

        if (session == null)
            return;

        endWriting();

        this.writingSession = session;
        this.writingKey = key;
        this.writingOccasion = occasion;
        this.writingInput = inputManager.getRawInput(window);

        writing.setLength(0);
        writing.append(text);
        writingInput.addListener(this);
        settingsMenuBranch.refreshOptions(session);
    }

    boolean isWriting(SettingsSessionStruct session) {
        return writingSession == session;
    }

    // Enter keeps the words written, Escape leaves the line as it was, Backspace takes the last character back
    void updateWriting(SettingsSessionStruct session, Input rawInput) {

        if (rawInput.isKeyClicked(Keys.ESCAPE)) {
            endWriting();
            settingsMenuBranch.refreshOptions(session);
            return;
        }

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            keepWriting();
            return;
        }

        if (rawInput.isKeyClicked(Keys.BACKSPACE) && writing.length() > 0) {
            writing.setLength(writing.length() - 1);
            showWriting(writingLabel);
        }
    }

    @Override
    public void onChar(char character) {

        if (writingSession == null || writing.length() >= DialogueSetting.QUICK_REPLY_LENGTH_MAX
                || MenuSetting.FONT_DEFAULT_CHARSET.indexOf(character) == EngineSetting.INDEX_NOT_FOUND)
            return;

        writing.append(character);
        showWriting(writingLabel);
    }

    // The words written kept: a line reworded, or a new line added for its occasion
    private void keepWriting() {

        SettingsSessionStruct session = writingSession;
        String text = writing.toString();

        if (writingKey != null)
            quickReplyManager.rewordLine(writingKey, text);
        else
            quickReplyManager.addLine(writingOccasion, text);

        endWriting();
        settingsMenuBranch.refreshOptions(session);
    }

    // Writing stopped without keeping anything, as when its tab or the menu closes
    void endWriting() {

        releaseInput();

        this.writingSession = null;
        this.writingKey = null;
        this.writingOccasion = null;
        this.writingLabel = null;
    }

    private void releaseInput() {

        if (writingInput == null)
            return;

        writingInput.removeListener(this);
        this.writingInput = null;
    }

    private void showWriting(ElementInstance label) {

        this.writingLabel = label;

        label.setFontText(writing + RuntimeSetting.DIALOGUE_CARET);
        label.setColorOverride(writingColor);
    }
}

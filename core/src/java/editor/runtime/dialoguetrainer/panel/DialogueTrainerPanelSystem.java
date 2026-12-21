package editor.runtime.dialoguetrainer.panel;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.verdict.VerdictHandle;
import application.bootstrap.dialoguepipeline.verdictmanager.VerdictManager;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.dialoguetrainerpipeline.DialogueTrainerSetting;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerQuestionStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager.DialogueTrainerManager;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DialogueTrainerPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the Dialogue
     * Trainer: Play, Stop and the Detect Tags switch along its header beside
     * the status line, Play lit while a talk is held and the switch while
     * tags are detected. When the revision moves it refills its rows: while a
     * line waits, every word of it the dictionary tags with a button for
     * each of its tags, the one chosen lit, then Send and Edit; while an
     * answer waits, a button for every verdict, those that accept first and
     * those that turn it down after, each with its icon, name and what it
     * means; otherwise a hint saying what to do next.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private SpriteManager spriteManager;
    private VerdictManager verdictManager;
    private DialogueTrainerManager dialogueTrainerManager;

    // Menus
    private MenuInstance trainerMenu;
    private ElementInstance statusLabel;
    private ElementInstance playIcon;
    private ElementInstance detectIcon;

    // Colors
    private MenuColorStruct litColor;

    // State
    private int shownRevision;

    // Base \\

    @Override
    protected void create() {

        // Colors
        this.litColor = new MenuColorStruct(ThemeColor.ACCENT, EngineSetting.COLOR_CHANNEL_MAX);

        // State
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {
        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.spriteManager = get(SpriteManager.class);
        this.verdictManager = get(VerdictManager.class);
        this.dialogueTrainerManager = get(DialogueTrainerManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance window = context.getWindow();

        menuManager.setMenuTargetFbo(window, fboManager.cloneFbo(RenderSetting.FBO_UI, window));
        this.trainerMenu = menuManager.openMenu(EditorSetting.DIALOGUE_TRAINER_MENU, window);
        this.statusLabel = requireEntryPoint(DialogueTrainerSetting.ENTRY_STATUS);
        this.playIcon = requireEntryPoint(DialogueTrainerSetting.ENTRY_PLAY_ICON);
        this.detectIcon = requireEntryPoint(DialogueTrainerSetting.ENTRY_DETECT_ICON);

        requireEntryPoint(DialogueTrainerSetting.ENTRY_ROWS);
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance element = trainerMenu.getEntryPoint(entryPoint);

        if (element == null)
            throwException("Dialogue trainer menu '" + EditorSetting.DIALOGUE_TRAINER_MENU + "' has no entry point "
                    + entryPoint + ".");

        return element;
    }

    // Update \\

    @Override
    protected void update() {

        if (dialogueTrainerManager.getRevision() == shownRevision)
            return;

        this.shownRevision = dialogueTrainerManager.getRevision();
        statusLabel.setFontText(dialogueTrainerManager.getStatusText());
        playIcon.setColorOverride(dialogueTrainerManager.isPlaying() ? litColor : null);
        detectIcon.setColorOverride(dialogueTrainerManager.isDetecting() ? litColor : null);
        refreshRows();
    }

    // Rows \\

    private void refreshRows() {

        menuManager.ejectAll(trainerMenu, DialogueTrainerSetting.ENTRY_ROWS);

        if (dialogueTrainerManager.isAsking()) {
            injectQuestions();
            return;
        }

        if (dialogueTrainerManager.isAwaiting()) {
            injectVerdicts(DialogueTrainerSetting.TEXT_SECTION_ACCEPT, false);
            injectVerdicts(DialogueTrainerSetting.TEXT_SECTION_REJECT, true);
            return;
        }

        if (!dialogueTrainerManager.isPlaying()) {
            injectLine(DialogueTrainerSetting.TEXT_HINT_IDLE);
            return;
        }

        injectLine(DialogueTrainerSetting.TEXT_HINT_TALKING);
        injectLine(DialogueTrainerSetting.TEXT_HINT_TAGS);

        if (dialogueTrainerManager.isDetecting())
            injectLine(DialogueTrainerSetting.TEXT_HINT_DETECTING);
    }

    // Every word asked about, each tag it may be swapped for a button, then Send and Edit
    private void injectQuestions() {

        ObjectArrayList<DialogueTrainerQuestionStruct> questions = dialogueTrainerManager.getQuestions();

        injectSection(DialogueTrainerSetting.TEXT_SECTION_WORDS);
        injectLine(DialogueTrainerSetting.TEXT_LINE_PREFIX + dialogueTrainerManager.getWaitingLine());

        for (int i = 0; i < questions.size(); i++)
            injectQuestion(questions.get(i), i);

        menuManager.inject(trainerMenu, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_SEND_ROW);
    }

    private void injectQuestion(DialogueTrainerQuestionStruct question, int questionIndex) {

        ElementInstance row = menuManager.inject(
                trainerMenu, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_QUESTION_ROW);
        ElementInstance options = row.findChildById(DialogueTrainerSetting.ELEMENT_QUESTION_OPTIONS);
        String[] tagNames = question.getTagNames();

        row.findChildById(DialogueTrainerSetting.ELEMENT_QUESTION_WORD).setFontText(question.getWord());

        for (int option = 0; option < tagNames.length; option++) {

            ElementInstance button = menuManager.inject(options, option == question.getChosen()
                    ? DialogueTrainerSetting.TEMPLATE_OPTION_BUTTON_SELECTED
                    : DialogueTrainerSetting.TEMPLATE_OPTION_BUTTON, null);

            button.setActionArgOverride(questionIndex + DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_SEPARATOR + option);
            button.findChildById(DialogueTrainerSetting.ELEMENT_OPTION_LABEL).setFontText(
                    DialogueSetting.DIALOGUE_HEARD_TAG_OPEN + tagNames[option]
                    + DialogueSetting.DIALOGUE_HEARD_TAG_CLOSE);
        }
    }

    // Every verdict that turns an answer down, or every one that lets it stand, under its section
    private void injectVerdicts(String section, boolean rejecting) {

        injectSection(section);

        for (short verdictID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                verdictID < verdictManager.getVerdictIDCount(); verdictID++) {

            VerdictHandle verdict = verdictManager.getVerdictHandleFromVerdictID(verdictID);

            if (verdict.isRejecting() == rejecting)
                injectVerdict(verdict);
        }
    }

    private void injectVerdict(VerdictHandle verdict) {

        ElementInstance row = menuManager.inject(
                trainerMenu, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_VERDICT_ROW);
        ElementInstance icon = row.findChildById(DialogueTrainerSetting.ELEMENT_VERDICT_ICON);

        row.setActionArgOverride(verdict.getVerdictName());
        row.findChildById(DialogueTrainerSetting.ELEMENT_VERDICT_NAME).setFontText(verdict.getDisplayName());
        row.findChildById(DialogueTrainerSetting.ELEMENT_VERDICT_DESCRIPTION).setFontText(verdict.getDescription());

        if (icon.hasSprite())
            icon.getSpriteInstance().setTexture(spriteManager.getSpriteHandleFromSpriteName(verdict.getIcon().isEmpty()
                    ? DialogueTrainerSetting.ICON_VERDICT_DEFAULT
                    : verdict.getIcon()).getGpuHandle());
    }

    private void injectSection(String text) {
        menuManager.inject(trainerMenu, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_SECTION_ROW)
                .findChildById(DialogueTrainerSetting.ELEMENT_SECTION_LABEL).setFontText(text);
    }

    private void injectLine(String text) {
        menuManager.inject(trainerMenu, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_TEXT_LINE)
                .findChildById(DialogueTrainerSetting.ELEMENT_LINE_LABEL).setFontText(text);
    }
}

package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager;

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
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DialogueTrainerPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the Dialogue Trainer: Play, Stop and the Detect Tags switch
     * along its header beside the status line, Play lit while a talk is held and the switch while tags are detected.
     * When the revision moves it refills its rows: while a line waits, every word of it the dictionary tags with a
     * button for each of its tags, the one chosen lit, then Send and Edit; while an answer waits, how to have it said
     * better if the language model worded it, then a button for every verdict, those that accept first and those that
     * turn it down after, each with its icon, name and what it means; otherwise a hint saying what to do next.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private SpriteManager spriteManager;
    private VerdictManager verdictManager;
    private DialogueTrainerManager dialogueTrainerManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance playIconElementInstance;
    private ElementInstance detectIconElementInstance;

    // Colors
    private MenuColorStruct menuColorStruct;

    // State
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, EngineSetting.COLOR_CHANNEL_MAX);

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

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(DialogueTrainerSetting.DIALOGUE_TRAINER_MENU, windowInstance);
        this.elementInstance = requireEntryPoint(DialogueTrainerSetting.ENTRY_STATUS);
        this.playIconElementInstance = requireEntryPoint(DialogueTrainerSetting.ENTRY_PLAY_ICON);
        this.detectIconElementInstance = requireEntryPoint(DialogueTrainerSetting.ENTRY_DETECT_ICON);

        requireEntryPoint(DialogueTrainerSetting.ENTRY_ROWS);
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException(
            "Dialogue trainer menu '" + DialogueTrainerSetting.DIALOGUE_TRAINER_MENU + "' has no entry point "
                    + entryPoint + ".");

        return elementInstance;
    }

    // Update \\

    @Override
    protected void update() {

        if (dialogueTrainerManager.getRevision() == shownRevision)
            return;

        this.shownRevision = dialogueTrainerManager.getRevision();
        elementInstance.setFontText(dialogueTrainerManager.getStatusText());
        playIconElementInstance.setColorOverride(dialogueTrainerManager.isPlaying() ? menuColorStruct : null);
        detectIconElementInstance.setColorOverride(dialogueTrainerManager.isDetecting() ? menuColorStruct : null);
        refreshRows();
    }

    // Rows \\

    private void refreshRows() {

        menuManager.ejectAll(menuInstance, DialogueTrainerSetting.ENTRY_ROWS);

        if (dialogueTrainerManager.isAsking()) {
            injectQuestions();
            return;
        }

        if (dialogueTrainerManager.isAwaiting()) {

            if (dialogueTrainerManager.isRewordable())
                injectLine(DialogueTrainerSetting.TEXT_HINT_REWORDING);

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

    private void injectQuestions() {

        ObjectArrayList<DialogueTrainerQuestionStruct> questions = dialogueTrainerManager.getQuestions();

        injectSection(DialogueTrainerSetting.TEXT_SECTION_WORDS);
        injectLine(DialogueTrainerSetting.TEXT_LINE_PREFIX + dialogueTrainerManager.getWaitingLine());

        for (int i = 0; i < questions.size(); i++)
            injectQuestion(questions.get(i), i);

        menuManager.inject(menuInstance, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_SEND_ROW);
    }

    private void injectQuestion(DialogueTrainerQuestionStruct dialogueTrainerQuestionStruct, int questionIndex) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_QUESTION_ROW);
        ElementInstance optionsElementInstance =
                elementInstance.findChildById(DialogueTrainerSetting.ELEMENT_QUESTION_OPTIONS);
        String[] tagNames = dialogueTrainerQuestionStruct.getTagNames();

        elementInstance.findChildById(DialogueTrainerSetting.ELEMENT_QUESTION_WORD).setFontText(
                dialogueTrainerQuestionStruct.getWord());

        for (int option = 0; option < tagNames.length; option++) {

            ElementInstance buttonElementInstance =
                    menuManager.inject(optionsElementInstance, option == dialogueTrainerQuestionStruct.getChosen()
                    ? DialogueTrainerSetting.TEMPLATE_OPTION_BUTTON_SELECTED
                    : DialogueTrainerSetting.TEMPLATE_OPTION_BUTTON, null);

            buttonElementInstance.setActionArgOverride(
                    questionIndex + DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_SEPARATOR + option);
            buttonElementInstance.findChildById(DialogueTrainerSetting.ELEMENT_OPTION_LABEL).setFontText(
                    DialogueSetting.DIALOGUE_HEARD_TAG_OPEN + tagNames[option]
                    + DialogueSetting.DIALOGUE_HEARD_TAG_CLOSE);
        }
    }

    private void injectVerdicts(String section, boolean rejecting) {

        injectSection(section);

        for (short verdictID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                verdictID < verdictManager.getVerdictIDCount(); verdictID++) {

            VerdictHandle verdictHandle = verdictManager.getVerdictHandleFromVerdictID(verdictID);

            if (verdictHandle.isRejecting() == rejecting)
                injectVerdict(verdictHandle);
        }
    }

    private void injectVerdict(VerdictHandle verdictHandle) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_VERDICT_ROW);
        ElementInstance iconElementInstance =
                elementInstance.findChildById(DialogueTrainerSetting.ELEMENT_VERDICT_ICON);

        elementInstance.setActionArgOverride(verdictHandle.getVerdictName());
        elementInstance.findChildById(DialogueTrainerSetting.ELEMENT_VERDICT_NAME).setFontText(
                verdictHandle.getDisplayName());
        elementInstance.findChildById(DialogueTrainerSetting.ELEMENT_VERDICT_DESCRIPTION).setFontText(
                verdictHandle.getDescription());

        if (iconElementInstance.hasSprite())
            iconElementInstance.getSpriteInstance().setTexture(
            spriteManager.getSpriteHandleFromSpriteName(verdictHandle.getIcon().isEmpty()
                    ? DialogueTrainerSetting.ICON_VERDICT_DEFAULT
                    : verdictHandle.getIcon()).getGpuHandle());
    }

    private void injectSection(String text) {
        menuManager.inject(menuInstance, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_SECTION_ROW)
                .findChildById(DialogueTrainerSetting.ELEMENT_SECTION_LABEL).setFontText(text);
    }

    private void injectLine(String text) {
        menuManager.inject(menuInstance, DialogueTrainerSetting.ENTRY_ROWS, DialogueTrainerSetting.TEMPLATE_TEXT_LINE)
                .findChildById(DialogueTrainerSetting.ELEMENT_LINE_LABEL).setFontText(text);
    }
}

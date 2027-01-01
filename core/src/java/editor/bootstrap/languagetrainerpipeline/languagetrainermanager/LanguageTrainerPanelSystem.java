package editor.bootstrap.languagetrainerpipeline.languagetrainermanager;

import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerConversationStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerTurnStruct;
import editor.bootstrap.languagetrainerpipeline.LanguageTrainerSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LanguageTrainerPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the Language Trainer: Train, Stop and Forget along its header
     * beside the status line, Train lit while the language model learns. When the revision moves it refills its rows:
     * what the buttons do and where the talks the model was made from are kept, then the talks held in the Dialogue
     * Trainer, newest first, each by who was talked to and the first line said.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private LanguageTrainerManager languageTrainerManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance statusElementInstance;
    private ElementInstance trainLabelElementInstance;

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

        // Internal
        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.languageTrainerManager = get(LanguageTrainerManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));

        // Menus
        this.menuInstance = menuManager.openMenu(LanguageTrainerSetting.LANGUAGE_TRAINER_MENU, windowInstance);
        this.statusElementInstance = requireEntryPoint(LanguageTrainerSetting.ENTRY_STATUS);
        this.trainLabelElementInstance = requireEntryPoint(LanguageTrainerSetting.ENTRY_TRAIN_LABEL);

        requireEntryPoint(LanguageTrainerSetting.ENTRY_ROWS);
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException(
                    "Language trainer menu '" + LanguageTrainerSetting.LANGUAGE_TRAINER_MENU
                    + "' has no entry point " + entryPoint + ".");

        return elementInstance;
    }

    // Update \\

    @Override
    protected void update() {

        if (languageTrainerManager.getRevision() == shownRevision)
            return;

        this.shownRevision = languageTrainerManager.getRevision();
        statusElementInstance.setFontText(languageTrainerManager.getStatusText());
        trainLabelElementInstance.setColorOverride(languageTrainerManager.isTraining() ? menuColorStruct : null);
        refreshRows();
    }

    // Rows \\

    private void refreshRows() {

        ObjectArrayList<DialogueTrainerConversationStruct> talks = languageTrainerManager.getTalks();

        menuManager.ejectAll(menuInstance, LanguageTrainerSetting.ENTRY_ROWS);
        injectLine(LanguageTrainerSetting.TEXT_HINT_TRAINING);
        injectLine(LanguageTrainerSetting.TEXT_HINT_FORGETTING);
        injectLine(LanguageTrainerSetting.TEXT_HINT_TALKS);
        injectSection(String.format(LanguageTrainerSetting.TEXT_FORMAT_SECTION_TALKS, talks.size()));

        if (talks.isEmpty())
            injectLine(LanguageTrainerSetting.TEXT_HINT_NO_TALKS);

        int shownTalks = Math.min(talks.size(), LanguageTrainerSetting.TALK_LINES_MAX);

        for (int i = 0; i < shownTalks; i++)
            injectTalk(talks.get(i));

        if (shownTalks < talks.size())
            injectLine(String.format(LanguageTrainerSetting.TEXT_FORMAT_MORE_TALKS, talks.size() - shownTalks));
    }

    private void injectTalk(DialogueTrainerConversationStruct dialogueTrainerConversationStruct) {

        ObjectArrayList<DialogueTrainerTurnStruct> turns = dialogueTrainerConversationStruct.getTurns();

        injectLine(String.format(
                LanguageTrainerSetting.TEXT_FORMAT_TALK,
                DialogueTextUtility.toName(dialogueTrainerConversationStruct.getBeingName()),
                turns.size(), turns.get(0).getHeard()));
    }

    private void injectSection(String text) {
        menuManager.inject(menuInstance, LanguageTrainerSetting.ENTRY_ROWS, LanguageTrainerSetting.TEMPLATE_SECTION_ROW)
                .findChildById(LanguageTrainerSetting.ELEMENT_SECTION_LABEL).setFontText(text);
    }

    private void injectLine(String text) {
        menuManager.inject(menuInstance, LanguageTrainerSetting.ENTRY_ROWS, LanguageTrainerSetting.TEMPLATE_TEXT_LINE)
                .findChildById(LanguageTrainerSetting.ELEMENT_LINE_LABEL).setFontText(text);
    }
}

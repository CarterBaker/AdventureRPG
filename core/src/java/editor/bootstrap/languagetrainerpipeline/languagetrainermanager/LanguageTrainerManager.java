package editor.bootstrap.languagetrainerpipeline.languagetrainermanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.languagepipeline.language.LanguageLearningInstance;
import application.bootstrap.languagepipeline.language.LanguageLearningState;
import application.bootstrap.languagepipeline.languagemanager.LanguageManager;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerConversationStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager.DialogueTrainerManager;
import editor.bootstrap.languagetrainerpipeline.LanguageTrainerSetting;
import editor.bootstrap.languagetrainerpipeline.talk.TalkCourseStruct;
import editor.bootstrap.languagetrainerpipeline.talkmanager.TalkManager;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LanguageTrainerManager extends ManagerPackage {

    /*
     * Trains the language model itself, for the Language Trainer tab. train() asks for every training talk and, once
     * they are read, adds the talks held in the Dialogue Trainer, and has the model learn those and rehearse the rest
     * on threads of its own while the editor is worked in. Every training starts from the model as it came, so what it
     * was taught is always exactly the lessons and talks there are now. stop() calls it off with nothing changed, and
     * forget() goes back to the model as it came. How far it is, and about how long it has left, is the status; the
     * revision moves with it and with the talks waiting to be taught.
     */

    // Internal
    private TalkManager talkManager;
    private LanguageManager languageManager;
    private DialogueTrainerManager dialogueTrainerManager;
    private EditorMessageManager editorMessageManager;
    private LanguageTrainerLessonBranch languageTrainerLessonBranch;

    // State
    private boolean gathering;
    private LanguageLearningInstance languageLearningInstance;
    private int shownCount;
    private long startNanos;
    private int shownTalkRevision;

    // Status
    private int revision;
    private String statusText;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.languageTrainerLessonBranch = create(LanguageTrainerLessonBranch.class);

        // State
        this.shownTalkRevision = EngineSetting.INDEX_NOT_FOUND;

        // Status
        this.statusText = LanguageTrainerSetting.LANGUAGE_TRAINER_STATUS_IDLE;
    }

    @Override
    protected void get() {

        // Internal
        this.talkManager = get(TalkManager.class);
        this.languageManager = get(LanguageManager.class);
        this.dialogueTrainerManager = get(DialogueTrainerManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        if (dialogueTrainerManager.getTalkRevision() != shownTalkRevision) {
            this.shownTalkRevision = dialogueTrainerManager.getTalkRevision();
            revision++;
        }

        if (gathering)
            begin();
        else if (languageLearningInstance != null)
            follow();
    }

    private void begin() {

        TalkCourseStruct talkCourseStruct = talkManager.take();

        if (talkCourseStruct == null)
            return;

        this.gathering = false;
        talkCourseStruct.getTaughtTalks().addAll(languageTrainerLessonBranch.gather(getTalks()));

        if (talkCourseStruct.getTaughtTalks().isEmpty()) {
            setStatus(LanguageTrainerSetting.LANGUAGE_TRAINER_STATUS_NOTHING_TO_TEACH);
            return;
        }

        this.languageLearningInstance = languageManager.learn(
                resolveLanguageID(), talkCourseStruct.getTaughtTalks(), talkCourseStruct.getKnownTalks());
        this.shownCount = 0;
        this.startNanos = System.nanoTime();
        setStatus(describeCourse());
    }

    private void follow() {

        LanguageLearningState languageLearningState = languageLearningInstance.getState();

        if (languageLearningState == LanguageLearningState.LEARNING) {
            followCourse();
            return;
        }

        String endedText = languageLearningState == LanguageLearningState.LEARNED
                ? String.format(
                        LanguageTrainerSetting.LANGUAGE_TRAINER_FORMAT_LEARNED,
                        languageLearningInstance.getLastShare() * LanguageTrainerSetting.LANGUAGE_TRAINER_PERCENT,
                        languageLearningInstance.getFirstShare() * LanguageTrainerSetting.LANGUAGE_TRAINER_PERCENT)
                : LanguageTrainerSetting.LANGUAGE_TRAINER_STATUS_STOPPED;

        this.languageLearningInstance = null;
        setStatus(endedText);
    }

    private void followCourse() {

        if (languageLearningInstance.getLearnedCount() == shownCount)
            return;

        this.shownCount = languageLearningInstance.getLearnedCount();
        setStatus(describeCourse());
    }

    private String describeCourse() {

        int courseLength = languageLearningInstance.getCourseLength();

        if (shownCount == 0)
            return String.format(LanguageTrainerSetting.LANGUAGE_TRAINER_FORMAT_LEARNING_BEGUN, courseLength);

        return String.format(
                LanguageTrainerSetting.LANGUAGE_TRAINER_FORMAT_LEARNING, shownCount, courseLength,
                Math.ceilDiv(
                        (System.nanoTime() - startNanos) / shownCount * (courseLength - shownCount),
                        LanguageTrainerSetting.LANGUAGE_TRAINER_NANOS_PER_MINUTE));
    }

    // Train \\

    public void train() {

        if (isTraining())
            return;

        this.gathering = true;
        talkManager.request();
        setStatus(LanguageTrainerSetting.LANGUAGE_TRAINER_STATUS_GATHERING);
    }

    public void stop() {

        if (languageLearningInstance != null) {
            languageLearningInstance.stop();
            return;
        }

        if (!gathering)
            return;

        this.gathering = false;
        setStatus(LanguageTrainerSetting.LANGUAGE_TRAINER_STATUS_STOPPED);
    }

    public void forget() {

        if (isTraining())
            return;

        languageManager.forget(resolveLanguageID());
        setStatus(LanguageTrainerSetting.LANGUAGE_TRAINER_STATUS_FORGOTTEN);
    }

    // Utility \\

    private int resolveLanguageID() {
        return languageManager.getLanguageIDFromLanguageName(DialogueSetting.DIALOGUE_LANGUAGE);
    }

    private void setStatus(String statusText) {

        this.statusText = statusText;
        editorMessageManager.report(statusText);
        revision++;
    }

    // Accessible \\

    public boolean isTraining() {
        return gathering || languageLearningInstance != null;
    }

    public ObjectArrayList<DialogueTrainerConversationStruct> getTalks() {
        return dialogueTrainerManager.getConversations();
    }

    public int getRevision() {
        return revision;
    }

    public String getStatusText() {
        return statusText;
    }
}

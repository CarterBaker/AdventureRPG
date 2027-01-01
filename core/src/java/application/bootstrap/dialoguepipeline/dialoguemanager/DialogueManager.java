package application.bootstrap.dialoguepipeline.dialoguemanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueOfferStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueWeightStruct;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.lesson.LessonStruct;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.DispositionHandle;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DialogueManager extends ManagerPackage {

    /*
     * The one way a being is talked to. converse() takes one exchange through a turn: DialogueUnderstandBranch works
     * out what its heard sentence meant, DialogueRespondBranch lets that land on the being and chooses what it answers
     * with, and DialogueWordingBranch puts the answer into words. Each is led by a small learned model, a table of
     * weights over hashed features, held here. Nothing of a model is ever stored: every boot DialogueLearnBranch builds
     * all three from the content and the lessons, the judged turns kept under the lesson directory, so the models
     * always match the dictionary and the replies as they stand. judge() records a verdict on the turn an exchange just
     * held as a lesson and teaches it at once, saveLessons() writes the lessons the trainer recorded back to its file,
     * and retrain() rebuilds the models from everything. A talk with a living being goes through the converse() that
     * names it and whoever speaks: DialogueBeingBranch copies the being into the exchange, and what the turn moved in
     * it is written back, and what the speaker said is practice for it the first time it comes up in that talk.
     * answerAgain() puts the being back as it stood before the last turn and answers what it heard once more, the
     * replies turned down on that turn barred, for the trainer to judge each answer until one stands, and reword() has
     * it say an answer in the trainer's words instead of the model's. react() holds a turn on an event intent rather
     * than on words — a being seen, struck or listened in on, or one opening a chat on a topic drawTopic() chose from
     * those it knows — so barks and chatter between beings are answered and worded exactly as talk is. offer() lists
     * the quick replies a speaker may say next instead of typing. drawTraits() draws the traits a being of an identity
     * is made with, a child keeping some of its parent's, disposeBeing() gives a being those traits, its name and
     * resting moods as it enters the world, relateBeings() binds two of them, callBeing() has one call another by the
     * name it gave, and introduceBeing() has one give another its own, known to that one from then on. Turns are
     * answered on the main thread; a turn costs microseconds and allocates only the words it reads. A talk a player
     * holds is lent a language model besides, by DialogueVoiceBranch: openVoice() begins it, listen() has the model
     * work out what was heard before converse() is called, and speak() has it word the answer and followSpeech() takes
     * up what it wrote once that is whole, each of them worked on the language thread and asked after once a frame.
     */

    // Internal
    private IntentManager intentManager;
    private ReplyManager replyManager;
    private MoodManager moodManager;
    private TraitManager traitManager;
    private ProgressionManager progressionManager;

    // Branches
    private DialogueUnderstandBranch dialogueUnderstandBranch;
    private DialogueRespondBranch dialogueRespondBranch;
    private DialogueWordingBranch dialogueWordingBranch;
    private DialogueLearnBranch dialogueLearnBranch;
    private DialogueBeingBranch dialogueBeingBranch;
    private DialogueOfferBranch dialogueOfferBranch;
    private DialogueVoiceBranch dialogueVoiceBranch;

    // Models
    private DialogueWeightStruct understandingWeightsDialogueWeightStruct;
    private DialogueWeightStruct responseWeightsDialogueWeightStruct;
    private DialogueWeightStruct wordingWeightsDialogueWeightStruct;

    // Lessons
    private ObjectArrayList<LessonStruct> lessons;

    // Internal \\

    @Override
    protected void create() {

        // Lessons
        this.lessons = new ObjectArrayList<>();
        create(DialogueLoader.class);

        // Branches
        this.dialogueUnderstandBranch = create(DialogueUnderstandBranch.class);
        this.dialogueRespondBranch = create(DialogueRespondBranch.class);
        create(DialogueStandingBranch.class);
        this.dialogueWordingBranch = create(DialogueWordingBranch.class);
        this.dialogueLearnBranch = create(DialogueLearnBranch.class);
        this.dialogueBeingBranch = create(DialogueBeingBranch.class);
        this.dialogueOfferBranch = create(DialogueOfferBranch.class);
        this.dialogueVoiceBranch = create(DialogueVoiceBranch.class);
    }

    @Override
    protected void get() {

        // Internal
        this.intentManager = get(IntentManager.class);
        this.replyManager = get(ReplyManager.class);
        this.moodManager = get(MoodManager.class);
        this.traitManager = get(TraitManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        // Models
        this.understandingWeightsDialogueWeightStruct = new DialogueWeightStruct(
                DialogueSetting.DIALOGUE_UNDERSTANDING_BUCKETS, intentManager.getIntentIDCount());
        this.responseWeightsDialogueWeightStruct = new DialogueWeightStruct(
                DialogueSetting.DIALOGUE_RESPONSE_BUCKETS, replyManager.getReplyIDCount());
        this.wordingWeightsDialogueWeightStruct = new DialogueWeightStruct(DialogueSetting.DIALOGUE_WORDING_BUCKETS, 1);
    }

    // Management \\

    void addLesson(LessonStruct lessonStruct) {
        lessons.add(lessonStruct);
    }

    // Talk \\

    public DialogueExchangeInstance createExchange() {

        DialogueExchangeInstance dialogueExchangeInstance = create(DialogueExchangeInstance.class);

        dialogueExchangeInstance.constructor(
                moodManager.getMoodIDCount(), replyManager.getReplyIDCount(), intentManager.getIntentIDCount());

        return dialogueExchangeInstance;
    }

    public void converse(DialogueExchangeInstance dialogueExchangeInstance) {

        dialogueExchangeInstance.countTurn();
        dialogueVoiceBranch.collect(dialogueExchangeInstance);
        answer(dialogueExchangeInstance);
    }

    public void converse(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance) {

        dialogueBeingBranch.read(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
        dialogueBeingBranch.keep(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
        converse(dialogueExchangeInstance);
        dialogueBeingBranch.write(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
        practice(dialogueExchangeInstance, speakerEntityInstance);
    }

    private void practice(DialogueExchangeInstance dialogueExchangeInstance, EntityInstance speakerEntityInstance) {

        short deedID = intentManager.getIntentHandleFromIntentID(dialogueExchangeInstance.getIntentID()).getDeedID();

        if (deedID != EngineSetting.REGISTRY_RESERVED_ID && dialogueExchangeInstance.markMeant())
            progressionManager.perform(speakerEntityInstance, deedID, 1f);
    }

    public boolean answerAgain(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance) {

        if (!dialogueExchangeInstance.isKept())
            return false;

        dialogueVoiceBranch.reconsider(dialogueExchangeInstance);
        dialogueBeingBranch.restore(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
        dialogueBeingBranch.read(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
        answer(dialogueExchangeInstance);
        dialogueBeingBranch.write(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);

        return true;
    }

    public void react(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance,
            short intentID,
            short topicID) {

        dialogueBeingBranch.read(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
        dialogueExchangeInstance.countTurn();
        dialogueExchangeInstance.beginTurn();
        dialogueUnderstandBranch.sense(dialogueExchangeInstance, intentID, topicID);
        dialogueRespondBranch.respond(dialogueExchangeInstance);
        dialogueWordingBranch.word(dialogueExchangeInstance);
        dialogueBeingBranch.write(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
    }

    public void utter(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance,
            short replyID,
            CharSequence line) {

        dialogueBeingBranch.read(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
        dialogueExchangeInstance.beginTurn();
        dialogueRespondBranch.give(dialogueExchangeInstance, replyID);
        dialogueExchangeInstance.getDecided().copy(dialogueExchangeInstance.getProfile());
        dialogueWordingBranch.word(dialogueExchangeInstance);

        if (line != null)
            dialogueExchangeInstance.replaceSaid(line);

        dialogueVoiceBranch.recite(dialogueExchangeInstance);

        if (line == null)
            dialogueBeingBranch.write(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
    }

    public short drawTopic(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance) {

        dialogueBeingBranch.read(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);

        return dialogueRespondBranch.drawTopic(dialogueExchangeInstance);
    }

    public void offer(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance,
            DialogueOfferStruct dialogueOfferStruct) {

        dialogueBeingBranch.read(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
        dialogueOfferBranch.offer(dialogueExchangeInstance, dialogueOfferStruct);
    }

    private void answer(DialogueExchangeInstance dialogueExchangeInstance) {

        dialogueExchangeInstance.beginTurn();
        dialogueUnderstandBranch.hear(dialogueExchangeInstance);
        dialogueRespondBranch.respond(dialogueExchangeInstance);
        dialogueWordingBranch.word(dialogueExchangeInstance);
    }

    // Voice \\

    public void openVoice(
            DialogueExchangeInstance dialogueExchangeInstance,
            EntityInstance listenerEntityInstance,
            EntityInstance speakerEntityInstance) {

        dialogueBeingBranch.read(dialogueExchangeInstance, listenerEntityInstance, speakerEntityInstance);
        dialogueVoiceBranch.open(dialogueExchangeInstance);
    }

    public void closeVoice(DialogueExchangeInstance dialogueExchangeInstance) {
        dialogueVoiceBranch.close(dialogueExchangeInstance);
    }

    public boolean listen(DialogueExchangeInstance dialogueExchangeInstance) {
        return dialogueVoiceBranch.listen(dialogueExchangeInstance);
    }

    public boolean isListening(DialogueExchangeInstance dialogueExchangeInstance) {
        return dialogueVoiceBranch.isListening(dialogueExchangeInstance);
    }

    public boolean speak(DialogueExchangeInstance dialogueExchangeInstance) {
        return dialogueVoiceBranch.speak(dialogueExchangeInstance);
    }

    public boolean followSpeech(DialogueExchangeInstance dialogueExchangeInstance) {
        return dialogueVoiceBranch.followSpeech(dialogueExchangeInstance);
    }

    public boolean reword(DialogueExchangeInstance dialogueExchangeInstance, String line) {
        return dialogueVoiceBranch.reword(dialogueExchangeInstance, line);
    }

    // Beings \\

    public int drawTraits(
            short[] traitIDs,
            short[] traitPoolIDs,
            int traitDraws,
            long identity,
            short[] parentTraitIDs,
            int parentTraitCount,
            short[] drawn) {
        return dialogueBeingBranch.drawTraits(
                traitIDs, traitPoolIDs, traitDraws, identity, parentTraitIDs, parentTraitCount, drawn);
    }

    public void disposeBeing(
            EntityInstance entityInstance,
            short[] traitIDs,
            int traitCount,
            boolean young,
            long identity) {
        dialogueBeingBranch.dispose(entityInstance, traitIDs, traitCount, young, identity);
    }

    public String drawName(short genderID, long identity) {
        return dialogueBeingBranch.drawName(genderID, identity);
    }

    public String describeSituation(DialogueExchangeInstance dialogueExchangeInstance) {
        return dialogueVoiceBranch.describeSituation(dialogueExchangeInstance);
    }

    public void nameBeing(EntityInstance entityInstance, String name) {
        entityInstance.getDispositionHandle().setName(name);
    }

    public void relateBeings(EntityInstance entityInstance, EntityInstance otherEntityInstance, short relationID) {
        dialogueBeingBranch.relate(entityInstance, otherEntityInstance, relationID);
    }

    public void callBeing(EntityInstance entityInstance, EntityInstance otherEntityInstance, CharSequence name) {
        dialogueBeingBranch.call(entityInstance, otherEntityInstance, name);
    }

    public void introduceBeing(EntityInstance entityInstance, EntityInstance otherEntityInstance) {
        dialogueBeingBranch.introduce(entityInstance, otherEntityInstance);
    }

    public String resolveTitle(EntityInstance entityInstance) {
        return dialogueBeingBranch.resolveTitle(entityInstance);
    }

    public float resolveSociability(EntityInstance entityInstance) {

        DispositionHandle dispositionHandle = entityInstance.getDispositionHandle();
        float sociability = 1f;

        for (int i = 0; i < dispositionHandle.getTraitCount(); i++)
            sociability *= traitManager.getTraitHandleFromTraitID(dispositionHandle.getTraitID(i)).getSociability();

        return sociability;
    }

    public void recallCalledName(EntityInstance entityInstance, long otherIdentity, String name) {
        entityInstance.getDispositionHandle().call(otherIdentity, name);
    }

    public void recallKnownName(EntityInstance entityInstance, long otherIdentity) {
        entityInstance.getDispositionHandle().learnName(otherIdentity);
    }

    // Lessons \\

    public LessonStruct judge(
            DialogueExchangeInstance dialogueExchangeInstance,
            String verdictName,
            float understanding,
            float response,
            float wording,
            short intentID,
            short betterReplyID) {

        LessonStruct lessonStruct = dialogueLearnBranch.record(
                dialogueExchangeInstance, verdictName, understanding, response, wording, intentID, betterReplyID);

        lessons.add(lessonStruct);
        dialogueLearnBranch.learn(lessonStruct);
        dialogueVoiceBranch.correct(dialogueExchangeInstance, intentID);

        return lessonStruct;
    }

    public boolean forgetLesson() {

        if (lessons.isEmpty() || !lessons.get(lessons.size() - 1).isRecorded())
            return false;

        lessons.remove(lessons.size() - 1);
        retrain();

        return true;
    }

    public boolean saveLessons() {

        ArpgObjectStruct rootArpg = new ArpgObjectStruct();
        ArpgArrayStruct lessonArray = new ArpgArrayStruct();

        for (int i = 0; i < lessons.size(); i++)
            if (lessons.get(i).isRecorded())
                lessonArray.add(lessons.get(i).toArpg());

        rootArpg.add(DialogueSetting.DIALOGUE_KEY_LESSONS, lessonArray);

        return ArpgUtility.tryWriteObject(
                ArpgUtility.resolveFile(new File(EngineSetting.LESSON_PATH), DialogueSetting.DIALOGUE_LESSON_FILE),
                rootArpg);
    }

    public void retrain() {
        dialogueLearnBranch.train();
    }

    // Models \\

    DialogueWeightStruct getUnderstandingWeights() {
        return understandingWeightsDialogueWeightStruct;
    }

    DialogueWeightStruct getResponseWeights() {
        return responseWeightsDialogueWeightStruct;
    }

    DialogueWeightStruct getWordingWeights() {
        return wordingWeightsDialogueWeightStruct;
    }

    int resolveMoodSeed(short moodID) {
        return moodID == EngineSetting.REGISTRY_RESERVED_ID
                ? 0
                : moodManager.getMoodHandleFromMoodID(moodID).getSeed();
    }

    // Accessible \\

    ObjectArrayList<LessonStruct> getLessons() {
        return lessons;
    }

    public int getLessonCount() {
        return lessons.size();
    }

    public LessonStruct getLesson(int index) {
        return lessons.get(index);
    }
}

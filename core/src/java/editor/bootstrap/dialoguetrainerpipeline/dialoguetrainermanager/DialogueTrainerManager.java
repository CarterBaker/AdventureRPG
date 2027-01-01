package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.lesson.LessonStruct;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.dialoguepipeline.verdict.VerdictHandle;
import application.bootstrap.dialoguepipeline.verdictmanager.VerdictManager;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.dialoguetrainerpipeline.DialogueTrainerSetting;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerAnswerStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerConversationStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerQuestionStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerTurnStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DialogueTrainerManager extends ManagerPackage {

    /*
     * Owns the Dialogue Trainer's shared state: a trained talk held in the Preview, and every talk trained before. Play
     * asks the Preview worked in last to open a trained talk on somebody near at peace, drawn by chance; its
     * DevDialogueTrainerSystem carries out every request made here on that window's talk board and reports back what
     * the board did. A line said there waits: while tags are detected, every word of it the dictionary tags is asked
     * about first, each kept or swapped for one of its tags, and the line is said as composed (Send) or handed back to
     * be typed again (Edit). Each answer waits for a verdict: one that rejects bars the reply when it is worth less to
     * the choice of reply and has the being answer the same line again, one that does not lets the answer stand. An
     * answer the language model worded may be typed over in the Preview first, and is judged as it then reads. Every
     * verdict is kept as a lesson through DialogueManager.judge, which teaches it at once, and the lessons are written
     * when a talk ends or on Save. The talks are gathered from the lessons whenever their count moves; the Palette tab
     * lists the tags, clicked or carried into the Preview to type them, and every talk under the topic it raised; the
     * Layers tab the talk picked, each turn holding every answer given; the Properties tab the answer picked, and for
     * the one waiting what the line truly meant and the reply that would have been better, which the next verdict
     * teaches. The Language Trainer teaches the talks held here to the language model itself.
     */

    // Internal
    private DialogueManager dialogueManager;
    private IntentManager intentManager;
    private ReplyManager replyManager;
    private TopicManager topicManager;
    private VerdictManager verdictManager;
    private WordManager wordManager;
    private WindowManager windowManager;
    private DialogueTrainerConversationBranch dialogueTrainerConversationBranch;
    private DialogueTrainerTagBranch dialogueTrainerTagBranch;
    private EditorMessageManager editorMessageManager;

    // Session
    private boolean playRequested;
    private boolean stopRequested;
    private int sessionWindowID;
    private String sessionTalkName;
    private String sessionBeingName;

    // Line
    private boolean detecting;
    private String waitingLine;
    private ObjectArrayList<DialogueTrainerQuestionStruct> questions;
    private String approvedLine;
    private boolean lineReturned;
    private StringBuilder typedRequestStringBuilder;

    // Answer
    private boolean awaiting;
    private int awaitingTurn;
    private String awaitingHeard;
    private String awaitingSaid;
    private String awaitingBuilt;
    private String awaitingReplyName;
    private String awaitingTopicName;
    private short understoodIntentID;
    private float understoodConfidence;
    private short meantIntentID;
    private short betterReplyID;
    private VerdictHandle requestedVerdictHandle;

    // Talks
    private ObjectArrayList<DialogueTrainerConversationStruct> conversations;
    private int gatheredLessonCount;
    private boolean talksDirty;
    private int talkRevision;
    private String pickedTalkName;
    private String pickedAnswerKey;
    private String draggedTag;
    private boolean dragReported;

    // Scratch
    private ObjectArrayList<String> topicScratch;

    // Status
    private int revision;
    private String statusText;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.dialogueTrainerConversationBranch = create(DialogueTrainerConversationBranch.class);
        this.dialogueTrainerTagBranch = create(DialogueTrainerTagBranch.class);

        // Session
        this.sessionWindowID = EngineSetting.INDEX_NOT_FOUND;
        this.sessionTalkName = DialogueSetting.DIALOGUE_TEXT_NONE;
        this.sessionBeingName = DialogueSetting.DIALOGUE_TEXT_NONE;

        // Line
        this.detecting = true;
        this.questions = new ObjectArrayList<>();
        this.typedRequestStringBuilder = new StringBuilder();

        // Answer
        this.meantIntentID = EngineSetting.REGISTRY_RESERVED_ID;
        this.betterReplyID = EngineSetting.REGISTRY_RESERVED_ID;

        // Talks
        this.conversations = new ObjectArrayList<>();
        this.gatheredLessonCount = EngineSetting.INDEX_NOT_FOUND;
        this.pickedTalkName = DialogueSetting.DIALOGUE_TEXT_NONE;
        this.pickedAnswerKey = DialogueSetting.DIALOGUE_TEXT_NONE;

        // Scratch
        this.topicScratch = new ObjectArrayList<>();

        // Status
        this.statusText = DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_IDLE;
    }

    @Override
    protected void get() {

        // Internal
        this.dialogueManager = get(DialogueManager.class);
        this.intentManager = get(IntentManager.class);
        this.replyManager = get(ReplyManager.class);
        this.topicManager = get(TopicManager.class);
        this.verdictManager = get(VerdictManager.class);
        this.wordManager = get(WordManager.class);
        this.windowManager = get(WindowManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        if (talksDirty || dialogueManager.getLessonCount() != gatheredLessonCount)
            gatherTalks();

        if (draggedTag == null)
            return;

        if (dragReported) {
            this.dragReported = false;
            return;
        }

        String tagName = draggedTag;

        this.draggedTag = null;
        dropTag(tagName);
    }

    private void gatherTalks() {

        this.gatheredLessonCount = dialogueManager.getLessonCount();
        this.talksDirty = false;
        dialogueTrainerConversationBranch.gather(conversations);

        if (awaiting)
            addAwaitingAnswer();

        talkRevision++;
        revision++;
    }

    private void addAwaitingAnswer() {

        DialogueTrainerConversationStruct dialogueTrainerConversationStruct = findConversation(sessionTalkName);

        if (dialogueTrainerConversationStruct == null) {

            dialogueTrainerConversationStruct = new DialogueTrainerConversationStruct(
                    sessionTalkName, awaitingTopicName, sessionBeingName);
            conversations.add(0, dialogueTrainerConversationStruct);
        }

        dialogueTrainerConversationStruct.fileUnder(awaitingTopicName);

        DialogueTrainerTurnStruct dialogueTrainerTurnStruct = dialogueTrainerConversationStruct.resolveTurn(
                dialogueTrainerConversationBranch.toTurnKey(
                        sessionTalkName, dialogueTrainerConversationStruct.getTurns().size()),
                awaitingTurn, awaitingHeard);

        this.pickedAnswerKey = dialogueTrainerConversationBranch.toAnswerKey(
                dialogueTrainerTurnStruct.getKey(), dialogueTrainerTurnStruct.getAnswers().size());

        dialogueTrainerTurnStruct.addAnswer(new DialogueTrainerAnswerStruct(
                pickedAnswerKey,
                awaitingSaid,
                awaitingReplyName,
                intentManager.getIntentHandleFromIntentID(understoodIntentID).getIntentName(),
                DialogueSetting.DIALOGUE_TEXT_NONE,
                false,
                null));
    }

    // Session \\

    public void requestPlay() {

        requestStop();

        this.playRequested = true;
        setStatus(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_STARTING);
    }

    public void requestStop() {
        if (isPlaying())
            this.stopRequested = true;
    }

    public boolean takePlay() {

        boolean taken = playRequested;

        this.playRequested = false;

        return taken;
    }

    public boolean takeStop() {

        boolean taken = stopRequested;

        this.stopRequested = false;

        return taken;
    }

    public void refusePlay(String reason) {
        setStatus(reason);
    }

    public void beginSession(int windowID, String talkName, String beingName, String situation) {

        this.sessionWindowID = windowID;
        this.sessionTalkName = talkName;
        this.sessionBeingName = beingName;
        this.pickedTalkName = talkName;
        this.pickedAnswerKey = DialogueSetting.DIALOGUE_TEXT_NONE;

        clearLine();
        clearAnswer();
        setStatus(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_TALKING + DialogueTextUtility.toName(beingName)
                + DialogueTrainerSetting.DIALOGUE_TRAINER_SITUATION_SEPARATOR + situation);
    }

    public void endSession() {

        if (!isPlaying())
            return;

        this.sessionWindowID = EngineSetting.INDEX_NOT_FOUND;
        this.stopRequested = false;

        clearLine();
        clearAnswer();
        this.talksDirty = true;
        setStatus(dialogueManager.saveLessons()
                ? DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_ENDED
                : DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_SAVE_FAILED);
    }

    public boolean isPlaying() {
        return sessionWindowID != EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean isSessionWindow(int windowID) {
        return windowID == sessionWindowID;
    }

    // Line \\

    public void toggleDetecting() {

        this.detecting = !detecting;
        revision++;
    }

    public void receiveLine(String line) {

        this.waitingLine = line;

        if (detecting)
            dialogueTrainerTagBranch.ask(line, questions);
        else
            questions.clear();

        if (questions.isEmpty()) {
            sendLine();
            return;
        }

        setStatus(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_ASKING);
    }

    public void chooseOption(int questionIndex, int option) {

        if (questionIndex < 0 || questionIndex >= questions.size()
                || option < 0 || option >= questions.get(questionIndex).getTagNames().length)
            return;

        questions.get(questionIndex).choose(option);
        revision++;
    }

    public void sendLine() {

        if (waitingLine == null)
            return;

        this.approvedLine = dialogueTrainerTagBranch.compose(waitingLine, questions);
        clearLine();
        setStatus(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_SAID);
    }

    public void editLine() {

        if (waitingLine == null)
            return;

        this.lineReturned = true;
        clearLine();
        setStatus(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_TALKING + sessionBeingName);
    }

    public String takeApprovedLine() {

        String line = approvedLine;

        this.approvedLine = null;

        return line;
    }

    public boolean takeReturnedLine() {

        boolean returned = lineReturned;

        this.lineReturned = false;

        return returned;
    }

    private void clearLine() {

        this.waitingLine = null;
        questions.clear();
        revision++;
    }

    // Typing \\

    public void typeTag(String tagName) {

        if (!isPlaying() || !wordManager.hasTag(tagName))
            return;

        typedRequestStringBuilder.append(dialogueTrainerTagBranch.writeTag(tagName));
    }

    public String takeTypedText() {

        if (typedRequestStringBuilder.length() == 0)
            return null;

        String text = typedRequestStringBuilder.toString();

        typedRequestStringBuilder.setLength(0);

        return text;
    }

    public void dragTag(String tagName) {

        this.draggedTag = tagName;
        this.dragReported = true;
    }

    private void dropTag(String tagName) {

        WindowInstance windowInstance = windowManager.getHoveredWindow();

        if (windowInstance != null && isSessionWindow(windowInstance.getWindowID()))
            typeTag(tagName);
    }

    // Answer \\

    public void receiveAnswer(DialogueExchangeInstance dialogueExchangeInstance) {

        if (!awaiting) {
            this.meantIntentID = dialogueExchangeInstance.getIntentID();
            this.betterReplyID = EngineSetting.REGISTRY_RESERVED_ID;
        }

        this.awaiting = true;
        this.awaitingTurn = dialogueExchangeInstance.getTurnCount();
        this.awaitingHeard = dialogueExchangeInstance.getHeard().toString();
        this.awaitingSaid = dialogueExchangeInstance.getSaid().toString();
        this.awaitingBuilt = dialogueExchangeInstance.isWorded()
                ? dialogueExchangeInstance.getBuilt().toString()
                : DialogueSetting.DIALOGUE_TEXT_NONE;
        this.awaitingReplyName = dialogueExchangeInstance.hasReply()
                ? replyManager.getReplyHandleFromReplyID(dialogueExchangeInstance.getReplyID()).getReplyName()
                : DialogueSetting.DIALOGUE_TEXT_NONE;
        this.awaitingTopicName = dialogueExchangeInstance.getTopicID() == EngineSetting.REGISTRY_RESERVED_ID
                ? DialogueSetting.DIALOGUE_TEXT_NONE
                : topicManager.getTopicHandleFromTopicID(dialogueExchangeInstance.getTopicID()).getTopicName();
        this.understoodIntentID = dialogueExchangeInstance.getIntentID();
        this.understoodConfidence = dialogueExchangeInstance.getConfidence();
        this.talksDirty = true;
        this.pickedTalkName = sessionTalkName;
        this.pickedAnswerKey = DialogueSetting.DIALOGUE_TEXT_NONE;

        setStatus(DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_AWAITING);
    }

    private void clearAnswer() {

        this.awaiting = false;
        this.requestedVerdictHandle = null;
        this.meantIntentID = EngineSetting.REGISTRY_RESERVED_ID;
        this.betterReplyID = EngineSetting.REGISTRY_RESERVED_ID;
        this.talksDirty = true;
    }

    // Verdict \\

    public void requestVerdict(String verdictName) {

        if (!awaiting || !verdictManager.hasVerdict(verdictName))
            return;

        this.requestedVerdictHandle = verdictManager.getVerdictHandleFromVerdictName(verdictName);
    }

    public VerdictHandle takeVerdict() {

        VerdictHandle verdictHandle = requestedVerdictHandle;

        this.requestedVerdictHandle = null;

        return verdictHandle;
    }

    public void judge(DialogueExchangeInstance dialogueExchangeInstance, VerdictHandle verdictHandle) {

        boolean corrected = meantIntentID != understoodIntentID;

        dialogueManager.judge(
                dialogueExchangeInstance,
                verdictHandle.getVerdictName(),
                corrected ? DialogueTrainerSetting.DIALOGUE_TRAINER_WORTH_CORRECTED : verdictHandle.getUnderstanding(),
                verdictHandle.getResponse(),
                verdictHandle.getWording(),
                meantIntentID,
                betterReplyID);

        if (verdictHandle.isRejecting() && verdictHandle.getResponse() < 0f)
            dialogueExchangeInstance.barReply(dialogueExchangeInstance.getReplyID());

        clearAnswer();
        setStatus(verdictHandle.isRejecting()
                ? DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_REJECTED + verdictHandle.getDisplayName()
                : DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_ACCEPTED + verdictHandle.getDisplayName());
    }

    // Corrections \\

    private void stepMeant(int steps) {

        int count = intentManager.getIntentIDCount();
        short intentID = meantIntentID;

        for (int moved = 0; moved < Math.abs(steps);) {

            intentID = (short) Math.floorMod(intentID + Integer.signum(steps), count);

            if (intentID != EngineSetting.REGISTRY_RESERVED_ID
                    && !intentManager.getIntentHandleFromIntentID(intentID).isEvent())
                moved++;
        }

        this.meantIntentID = intentID;
        revision++;
    }

    private void stepBetter(int steps) {

        this.betterReplyID = (short) Math.floorMod(betterReplyID + steps, replyManager.getReplyIDCount());
        revision++;
    }

    // Save \\

    public void save() {
        setStatus(dialogueManager.saveLessons()
                ? DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_SAVED
                : DialogueTrainerSetting.DIALOGUE_TRAINER_STATUS_SAVE_FAILED);
    }

    // Palette \\

    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(DialogueTrainerSetting.DIALOGUE_TRAINER_HEADER_TAGS));

        for (int tagID = EngineSetting.REGISTRY_RESERVED_ID + 1; tagID < wordManager.getTagIDCount(); tagID++)
            rows.add(CharacterViewRowStruct.item(
                    DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_TAG + wordManager.getTagName(tagID),
                    dialogueTrainerTagBranch.writeTag(wordManager.getTagName(tagID)),
                    false));

        topicScratch.clear();

        for (int i = 0; i < conversations.size(); i++)
            if (!topicScratch.contains(conversations.get(i).getTopicName()))
                topicScratch.add(conversations.get(i).getTopicName());

        for (int i = 0; i < topicScratch.size(); i++)
            addTopicRows(topicScratch.get(i), rows);
    }

    private void addTopicRows(String topicName, ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(
                DialogueTrainerSetting.DIALOGUE_TRAINER_HEADER_TOPIC + resolveTopicLabel(topicName)));

        for (int i = 0; i < conversations.size(); i++) {

            DialogueTrainerConversationStruct dialogueTrainerConversationStruct = conversations.get(i);

            if (dialogueTrainerConversationStruct.getTopicName().equals(topicName))
                rows.add(
                        CharacterViewRowStruct.item(
                                DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_TALK
                                        + dialogueTrainerConversationStruct.getTalkName(),
                                String.format(
                                        DialogueTrainerSetting.DIALOGUE_TRAINER_FORMAT_TALK,
                                        resolveBeingLabel(dialogueTrainerConversationStruct.getBeingName()),
                                        dialogueTrainerConversationStruct.getTurns().size()),
                                dialogueTrainerConversationStruct.getTalkName().equals(pickedTalkName)));
        }
    }

    public void selectPaletteRow(String key) {

        if (key.startsWith(DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_TAG)) {
            typeTag(key.substring(DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_TAG.length()));
            return;
        }

        if (!key.startsWith(DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_TALK))
            return;

        this.pickedTalkName = key.substring(DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_TALK.length());
        this.pickedAnswerKey = DialogueSetting.DIALOGUE_TEXT_NONE;
        revision++;
    }

    public void dragPaletteRow(String key) {
        if (key.startsWith(DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_TAG))
            dragTag(key.substring(DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_TAG.length()));
    }

    // Layers \\

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        DialogueTrainerConversationStruct dialogueTrainerConversationStruct = findConversation(pickedTalkName);

        if (dialogueTrainerConversationStruct == null)
            return;

        ObjectArrayList<DialogueTrainerTurnStruct> turns = dialogueTrainerConversationStruct.getTurns();

        for (int i = 0; i < turns.size(); i++) {

            DialogueTrainerTurnStruct dialogueTrainerTurnStruct = turns.get(i);
            LayerNodeStruct turnLayerNodeStruct = new LayerNodeStruct(
                    dialogueTrainerTurnStruct.getKey(),
                    String.format(
                            DialogueTrainerSetting.DIALOGUE_TRAINER_FORMAT_TURN, i + 1,
                            dialogueTrainerTurnStruct.getHeard()),
                    holdsPicked(dialogueTrainerTurnStruct));

            for (int j = 0; j < dialogueTrainerTurnStruct.getAnswers().size(); j++) {

                DialogueTrainerAnswerStruct dialogueTrainerAnswerStruct = dialogueTrainerTurnStruct.getAnswers().get(j);

                turnLayerNodeStruct.addChild(
                        new LayerNodeStruct(
                                dialogueTrainerAnswerStruct.getKey(), resolveAnswerLabel(dialogueTrainerAnswerStruct),
                                dialogueTrainerAnswerStruct.getKey().equals(pickedAnswerKey)));
            }

            roots.add(turnLayerNodeStruct);
        }
    }

    private boolean holdsPicked(DialogueTrainerTurnStruct dialogueTrainerTurnStruct) {

        for (int i = 0; i < dialogueTrainerTurnStruct.getAnswers().size(); i++)
            if (dialogueTrainerTurnStruct.getAnswers().get(i).getKey().equals(pickedAnswerKey))
                return true;

        return false;
    }

    private String resolveAnswerLabel(DialogueTrainerAnswerStruct dialogueTrainerAnswerStruct) {

        if (dialogueTrainerAnswerStruct.isAwaiting())
            return DialogueTrainerSetting.DIALOGUE_TRAINER_LABEL_AWAITING + dialogueTrainerAnswerStruct.getSaid();

        return String.format(
                dialogueTrainerAnswerStruct.isRejected()
                        ? DialogueTrainerSetting.DIALOGUE_TRAINER_FORMAT_REJECTED
                        : DialogueTrainerSetting.DIALOGUE_TRAINER_FORMAT_STOOD,
                resolveVerdictLabel(dialogueTrainerAnswerStruct.getVerdictName()),
                dialogueTrainerAnswerStruct.getSaid());
    }

    public void selectLayer(String layerKey) {

        if (findAnswer(layerKey) == null)
            return;

        this.pickedAnswerKey = layerKey;
        revision++;
    }

    // Properties \\

    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        DialogueTrainerAnswerStruct dialogueTrainerAnswerStruct = findAnswer(pickedAnswerKey);

        if (dialogueTrainerAnswerStruct == null) {
            addSessionRows(rows);
            return;
        }

        if (dialogueTrainerAnswerStruct.isAwaiting()) {
            addAwaitingRows(rows);
            return;
        }

        addLessonRows(dialogueTrainerAnswerStruct.getLesson(), dialogueTrainerAnswerStruct, rows);
    }

    private void addSessionRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(DialogueTrainerSetting.DIALOGUE_TRAINER_HEADER_SESSION));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_STATUS, statusText));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_BEING,
                isPlaying() ? sessionBeingName : DialogueTrainerSetting.DIALOGUE_TRAINER_TEXT_NO_ONE));
        rows.add(
                text(
                        DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_LESSONS,
                        Integer.toString(dialogueManager.getLessonCount())));
        rows.add(
                text(
                        DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_DETECTING,
                        detecting
                                ? DialogueTrainerSetting.DIALOGUE_TRAINER_TEXT_ON
                                : DialogueTrainerSetting.DIALOGUE_TRAINER_TEXT_OFF));
    }

    private void addAwaitingRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(DialogueTrainerSetting.DIALOGUE_TRAINER_HEADER_ANSWER));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_HEARD, awaitingHeard));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_SAID, awaitingSaid));

        if (isRewordable())
            rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_BUILT, awaitingBuilt));

        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_UNDERSTOOD, String.format(
                DialogueTrainerSetting.DIALOGUE_TRAINER_FORMAT_UNDERSTOOD,
                intentManager.getIntentHandleFromIntentID(understoodIntentID).getIntentName(),
                understoodConfidence * DialogueTrainerSetting.DIALOGUE_TRAINER_PERCENT)));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_REPLY, awaitingReplyName));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_TOPIC, resolveTopicLabel(awaitingTopicName)));
        rows.add(
                text(
                        DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_VERDICT,
                        DialogueTrainerSetting.DIALOGUE_TRAINER_TEXT_AWAITING));
        rows.add(CharacterViewRowStruct.header(DialogueTrainerSetting.DIALOGUE_TRAINER_HEADER_CORRECTIONS));
        rows.add(CharacterViewRowStruct.choice(
                DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_MEANT,
                DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_MEANT,
                intentManager.getIntentHandleFromIntentID(meantIntentID).getIntentName()));
        rows.add(CharacterViewRowStruct.choice(
                DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_BETTER,
                DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_BETTER,
                betterReplyID == EngineSetting.REGISTRY_RESERVED_ID
                        ? DialogueTrainerSetting.DIALOGUE_TRAINER_TEXT_NONE
                        : replyManager.getReplyHandleFromReplyID(betterReplyID).getReplyName()));
    }

    private void addLessonRows(
            LessonStruct lessonStruct,
            DialogueTrainerAnswerStruct dialogueTrainerAnswerStruct,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(DialogueTrainerSetting.DIALOGUE_TRAINER_HEADER_ANSWER));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_HEARD, lessonStruct.getHeard()));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_SAID, lessonStruct.getAnswer()));

        if (lessonStruct.isWorded())
            rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_BUILT, lessonStruct.getSaid()));

        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_MEANT, lessonStruct.getIntentName()));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_REPLY, lessonStruct.getReplyName()));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_BETTER, lessonStruct.getBetterReplyName().isEmpty()
                ? DialogueTrainerSetting.DIALOGUE_TRAINER_TEXT_NONE
                : lessonStruct.getBetterReplyName()));
        rows.add(
                text(
                        DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_TOPIC,
                        resolveTopicLabel(lessonStruct.getTopicName())));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_VERDICT, String.format(
                dialogueTrainerAnswerStruct.isRejected()
                        ? DialogueTrainerSetting.DIALOGUE_TRAINER_FORMAT_VERDICT_REJECTED
                        : DialogueTrainerSetting.DIALOGUE_TRAINER_FORMAT_VERDICT_STOOD,
                resolveVerdictLabel(lessonStruct.getVerdictName()))));
        rows.add(CharacterViewRowStruct.header(DialogueTrainerSetting.DIALOGUE_TRAINER_HEADER_BEING));
        rows.add(
                text(
                        DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_BEING,
                        resolveBeingLabel(lessonStruct.getBeingName())));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_PROFESSION, lessonStruct.getProfessionName()));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_TRAITS,
                String.join(DialogueTrainerSetting.DIALOGUE_TRAINER_LIST_SEPARATOR, lessonStruct.getTraitNames())));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_MOODS,
                String.join(DialogueTrainerSetting.DIALOGUE_TRAINER_LIST_SEPARATOR, lessonStruct.getMoodNames())));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_REGARD,
                String.format(DialogueTrainerSetting.DIALOGUE_TRAINER_FORMAT_NUMBER, lessonStruct.getAffinity())));
        rows.add(text(DialogueTrainerSetting.DIALOGUE_TRAINER_ROW_RELATION, lessonStruct.getRelationName().isEmpty()
                ? DialogueSetting.DIALOGUE_RELATION_STRANGER
                : lessonStruct.getRelationName()));
    }

    private CharacterViewRowStruct text(String label, String value) {
        return CharacterViewRowStruct.text(label, label, value);
    }

    public void stepRow(String key, int steps) {

        if (!awaiting)
            return;

        if (key.equals(DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_MEANT))
            stepMeant(steps);
        else if (key.equals(DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_BETTER))
            stepBetter(steps);
    }

    // Utility \\

    private DialogueTrainerConversationStruct findConversation(String talkName) {

        for (int i = 0; i < conversations.size(); i++)
            if (conversations.get(i).getTalkName().equals(talkName))
                return conversations.get(i);

        return null;
    }

    private DialogueTrainerAnswerStruct findAnswer(String answerKey) {

        DialogueTrainerConversationStruct dialogueTrainerConversationStruct = findConversation(pickedTalkName);

        if (dialogueTrainerConversationStruct == null || answerKey.isEmpty())
            return null;

        for (int i = 0; i < dialogueTrainerConversationStruct.getTurns().size(); i++) {

            ObjectArrayList<DialogueTrainerAnswerStruct> answers =
                    dialogueTrainerConversationStruct.getTurns().get(i).getAnswers();

            for (int j = 0; j < answers.size(); j++)
                if (answers.get(j).getKey().equals(answerKey))
                    return answers.get(j);
        }

        return null;
    }

    private String resolveTopicLabel(String topicName) {

        if (topicName.isEmpty())
            return DialogueTrainerSetting.DIALOGUE_TRAINER_TEXT_NO_TOPIC;

        return topicManager.hasTopic(topicName)
                ? topicManager.getTopicHandleFromTopicName(topicName).getDisplayName()
                : topicName;
    }

    private String resolveBeingLabel(String beingName) {
        return beingName.isEmpty() ? DialogueTrainerSetting.DIALOGUE_TRAINER_TEXT_UNNAMED : beingName;
    }

    private String resolveVerdictLabel(String verdictName) {
        return verdictManager.hasVerdict(verdictName)
                ? verdictManager.getVerdictHandleFromVerdictName(verdictName).getDisplayName()
                : verdictName;
    }

    private void setStatus(String statusText) {

        this.statusText = statusText;
        editorMessageManager.report(statusText);
        revision++;
    }

    // Accessible \\

    public boolean isDetecting() {
        return detecting;
    }

    public boolean isAwaiting() {
        return awaiting;
    }

    public boolean isRewordable() {
        return awaiting && !awaitingBuilt.isEmpty();
    }

    public String getWaitingLine() {
        return waitingLine;
    }

    public boolean isAsking() {
        return waitingLine != null && !questions.isEmpty();
    }

    public ObjectArrayList<DialogueTrainerQuestionStruct> getQuestions() {
        return questions;
    }

    public ObjectArrayList<DialogueTrainerConversationStruct> getConversations() {
        return conversations;
    }

    public int getTalkRevision() {
        return talkRevision;
    }

    public int getRevision() {
        return revision;
    }

    public String getStatusText() {
        return statusText;
    }
}

package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.intent.IntentHandle;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.lesson.LessonStruct;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.verdict.VerdictHandle;
import application.bootstrap.dialoguepipeline.verdictmanager.VerdictManager;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerAnswerStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerConversationStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerQuestionStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerTurnStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DialogueTrainerManager extends ManagerPackage {

    /*
     * Owns the Dialogue Trainer's shared state: a trained talk held in the
     * Preview, and every talk trained before. Play asks the Preview worked in
     * last to open a trained talk on the nearest being at peace; its
     * DevDialogueTrainerSystem carries out every request made here on that
     * window's talk board and reports back what the board did. A line said
     * there waits: while tags are detected, every word of it the dictionary
     * tags is asked about first, each kept or swapped for one of its tags,
     * and the line is said as composed (Send) or handed back to be typed
     * again (Edit). Each answer waits for a verdict: one that rejects bars
     * the reply when it is worth less to the choice of reply and has the
     * being answer the same line again, one that does not lets the answer
     * stand. Every verdict is kept as a lesson through DialogueManager.judge,
     * which teaches it at once, and the lessons are written when a talk ends
     * or on Save. The talks are gathered from the lessons whenever their
     * count moves; the Palette tab lists the tags, clicked or carried into
     * the Preview to type them, and every talk under the topic it raised; the
     * Layers tab the talk picked, each turn holding every answer given; the
     * Properties tab the answer picked, and for the one waiting what the
     * line truly meant and the reply that would have been better, which the
     * next verdict teaches.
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

    // Session — the Preview window holding the talk, and what was asked of it
    private boolean playRequested;
    private boolean stopRequested;
    private int sessionWindowID;
    private String sessionTalkName;
    private String sessionBeingName;

    // Line — the line waiting to be said, the words asked about, and what is handed back to the board
    private boolean detecting;
    private String waitingLine;
    private ObjectArrayList<DialogueTrainerQuestionStruct> questions;
    private String approvedLine;
    private boolean lineReturned;
    private StringBuilder typedRequest;

    // Answer — the answer waiting for its verdict, what was meant and the better reply, and the verdict passed
    private boolean awaiting;
    private int awaitingTurn;
    private String awaitingHeard;
    private String awaitingSaid;
    private String awaitingReplyName;
    private String awaitingTopicName;
    private short understoodIntentID;
    private float understoodConfidence;
    private short meantIntentID;
    private short betterReplyID;
    private VerdictHandle requestedVerdict;

    // Talks — every talk gathered from the lessons, the talk and answer picked, and the tag carried
    private ObjectArrayList<DialogueTrainerConversationStruct> conversations;
    private int gatheredLessonCount;
    private boolean talksDirty;
    private String pickedTalkName;
    private String pickedAnswerKey;
    private String draggedTag;
    private boolean dragReported;

    // Scratch
    private ObjectArrayList<String> topicScratch;

    // Status
    private int revision;
    private String statusText;

    // Base \\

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
        this.typedRequest = new StringBuilder();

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
        this.statusText = EditorSetting.DIALOGUE_TRAINER_STATUS_IDLE;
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

    // Every talk gathered again, the answer waiting added to the talk in hand
    private void gatherTalks() {

        this.gatheredLessonCount = dialogueManager.getLessonCount();
        this.talksDirty = false;
        dialogueTrainerConversationBranch.gather(conversations);

        if (awaiting)
            addAwaitingAnswer();

        revision++;
    }

    // The answer waiting is the one picked, so its corrections are the Properties tab's at once
    private void addAwaitingAnswer() {

        DialogueTrainerConversationStruct conversation = findConversation(sessionTalkName);

        if (conversation == null) {

            conversation = new DialogueTrainerConversationStruct(
                    sessionTalkName, awaitingTopicName, sessionBeingName);
            conversations.add(0, conversation);
        }

        conversation.fileUnder(awaitingTopicName);

        DialogueTrainerTurnStruct turn = conversation.resolveTurn(
                dialogueTrainerConversationBranch.toTurnKey(sessionTalkName, conversation.getTurns().size()),
                awaitingTurn,
                awaitingHeard);

        this.pickedAnswerKey = dialogueTrainerConversationBranch.toAnswerKey(turn.getKey(), turn.getAnswers().size());

        turn.addAnswer(new DialogueTrainerAnswerStruct(
                pickedAnswerKey,
                awaitingSaid,
                awaitingReplyName,
                intentManager.getIntentHandleFromIntentID(understoodIntentID).getIntentName(),
                DialogueSetting.DIALOGUE_TEXT_NONE,
                false,
                null));
    }

    // Session \\

    // Play asks the Preview worked in last for a trained talk; one already held is stopped first
    public void requestPlay() {

        if (isPlaying())
            requestStop();

        this.playRequested = true;
        setStatus(EditorSetting.DIALOGUE_TRAINER_STATUS_STARTING);
    }

    public void requestStop() {

        if (isPlaying())
            this.stopRequested = true;
    }

    // The Preview taking the play request, true once only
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

    // The Preview found no talk to open, and says why
    public void refusePlay(String reason) {
        setStatus(reason);
    }

    // A trained talk opened in the Preview window given, with the being named
    public void beginSession(int windowID, String talkName, String beingName) {

        this.sessionWindowID = windowID;
        this.sessionTalkName = talkName;
        this.sessionBeingName = beingName;
        this.pickedTalkName = talkName;
        this.pickedAnswerKey = DialogueSetting.DIALOGUE_TEXT_NONE;

        clearLine();
        clearAnswer();
        setStatus(EditorSetting.DIALOGUE_TRAINER_STATUS_TALKING + beingName);
    }

    // The talk is over, ended by the trainer or the talk itself: every lesson recorded is written
    public void endSession() {

        if (!isPlaying())
            return;

        this.sessionWindowID = EngineSetting.INDEX_NOT_FOUND;
        this.stopRequested = false;

        clearLine();
        clearAnswer();
        this.talksDirty = true;
        setStatus(dialogueManager.saveLessons()
                ? EditorSetting.DIALOGUE_TRAINER_STATUS_ENDED
                : EditorSetting.DIALOGUE_TRAINER_STATUS_SAVE_FAILED);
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

    // A line said on the board waits: it is asked about while tags are detected and any word of it may be
    // swapped, and handed straight back to be said otherwise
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

        setStatus(EditorSetting.DIALOGUE_TRAINER_STATUS_ASKING);
    }

    // A word's tag chosen, or chosen again to keep the word
    public void chooseOption(int questionIndex, int option) {

        if (questionIndex < 0 || questionIndex >= questions.size()
                || option < 0 || option >= questions.get(questionIndex).getTagNames().length)
            return;

        questions.get(questionIndex).choose(option);
        revision++;
    }

    // The line said as its words were chosen
    public void sendLine() {

        if (waitingLine == null)
            return;

        this.approvedLine = dialogueTrainerTagBranch.compose(waitingLine, questions);
        clearLine();
        setStatus(EditorSetting.DIALOGUE_TRAINER_STATUS_SAID);
    }

    // The line handed back to the board to be typed again
    public void editLine() {

        if (waitingLine == null)
            return;

        this.lineReturned = true;
        clearLine();
        setStatus(EditorSetting.DIALOGUE_TRAINER_STATUS_TALKING + sessionBeingName);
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

    // A tag typed into the line on the board, as written
    public void typeTag(String tagName) {

        if (!isPlaying() || !wordManager.hasTag(tagName))
            return;

        typedRequest.append(dialogueTrainerTagBranch.writeTag(tagName));
    }

    public String takeTypedText() {

        if (typedRequest.length() == 0)
            return null;

        String text = typedRequest.toString();

        typedRequest.setLength(0);
        return text;
    }

    // Reported every frame a tag's Palette row is held, from the press until it is let go
    public void dragTag(String tagName) {
        this.draggedTag = tagName;
        this.dragReported = true;
    }

    // Let go over the Preview holding the talk, the tag is typed there
    private void dropTag(String tagName) {

        WindowInstance window = windowManager.getHoveredWindow();

        if (window != null && isSessionWindow(window.getWindowID()))
            typeTag(tagName);
    }

    // Answer \\

    // The being answered: the answer waits for its verdict, what the line meant taken as understood
    public void receiveAnswer(DialogueExchangeInstance exchange) {

        this.awaiting = true;
        this.awaitingTurn = exchange.getTurnCount();
        this.awaitingHeard = exchange.getHeard().toString();
        this.awaitingSaid = exchange.getSaid().toString();
        this.awaitingReplyName = exchange.hasReply()
                ? replyManager.getReplyHandleFromReplyID(exchange.getReplyID()).getReplyName()
                : DialogueSetting.DIALOGUE_TEXT_NONE;
        this.awaitingTopicName = exchange.getTopicID() == EngineSetting.REGISTRY_RESERVED_ID
                ? DialogueSetting.DIALOGUE_TEXT_NONE
                : topicManager.getTopicHandleFromTopicID(exchange.getTopicID()).getTopicName();
        this.understoodIntentID = exchange.getIntentID();
        this.understoodConfidence = exchange.getConfidence();
        this.meantIntentID = exchange.getIntentID();
        this.betterReplyID = EngineSetting.REGISTRY_RESERVED_ID;
        this.talksDirty = true;
        this.pickedTalkName = sessionTalkName;
        this.pickedAnswerKey = DialogueSetting.DIALOGUE_TEXT_NONE;

        setStatus(EditorSetting.DIALOGUE_TRAINER_STATUS_AWAITING);
    }

    private void clearAnswer() {
        this.awaiting = false;
        this.requestedVerdict = null;
        this.meantIntentID = EngineSetting.REGISTRY_RESERVED_ID;
        this.betterReplyID = EngineSetting.REGISTRY_RESERVED_ID;
        this.talksDirty = true;
    }

    // Verdict \\

    // A verdict passed on the answer waiting, carried out by the Preview
    public void requestVerdict(String verdictName) {

        if (!awaiting || !verdictManager.hasVerdict(verdictName))
            return;

        this.requestedVerdict = verdictManager.getVerdictHandleFromVerdictName(verdictName);
    }

    public VerdictHandle takeVerdict() {

        VerdictHandle verdict = requestedVerdict;

        this.requestedVerdict = null;
        return verdict;
    }

    // The verdict kept as a lesson and taught at once: a sentence meant otherwise than understood teaches that in
    // full, and a verdict that rejects and is worth less to the choice of reply bars the reply from the next answer
    public void judge(DialogueExchangeInstance exchange, VerdictHandle verdict) {

        boolean corrected = meantIntentID != understoodIntentID;

        dialogueManager.judge(
                exchange,
                verdict.getVerdictName(),
                corrected ? EditorSetting.DIALOGUE_TRAINER_WORTH_CORRECTED : verdict.getUnderstanding(),
                verdict.getResponse(),
                verdict.getWording(),
                meantIntentID,
                betterReplyID);

        if (verdict.isRejecting() && verdict.getResponse() < 0f)
            exchange.barReply(exchange.getReplyID());

        clearAnswer();
        setStatus(verdict.isRejecting()
                ? EditorSetting.DIALOGUE_TRAINER_STATUS_REJECTED + verdict.getDisplayName()
                : EditorSetting.DIALOGUE_TRAINER_STATUS_ACCEPTED + verdict.getDisplayName());
    }

    // Corrections \\

    // What the line waiting truly meant, stepped round every intent words can be heard as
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

    // The reply that would have been better, stepped round every reply and none
    private void stepBetter(int steps) {
        this.betterReplyID = (short) Math.floorMod(betterReplyID + steps, replyManager.getReplyIDCount());
        revision++;
    }

    // Save \\

    public void save() {
        setStatus(dialogueManager.saveLessons()
                ? EditorSetting.DIALOGUE_TRAINER_STATUS_SAVED
                : EditorSetting.DIALOGUE_TRAINER_STATUS_SAVE_FAILED);
    }

    // Palette \\

    // Every tag, then every talk under the topic it raised, the topics in the order their newest talk came
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(EditorSetting.DIALOGUE_TRAINER_HEADER_TAGS));

        for (int tagID = EngineSetting.REGISTRY_RESERVED_ID + 1; tagID < wordManager.getTagIDCount(); tagID++)
            rows.add(CharacterViewRowStruct.item(
                    EditorSetting.DIALOGUE_TRAINER_KEY_TAG + wordManager.getTagName(tagID),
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
                EditorSetting.DIALOGUE_TRAINER_HEADER_TOPIC + resolveTopicLabel(topicName)));

        for (int i = 0; i < conversations.size(); i++) {

            DialogueTrainerConversationStruct conversation = conversations.get(i);

            if (conversation.getTopicName().equals(topicName))
                rows.add(CharacterViewRowStruct.item(
                        EditorSetting.DIALOGUE_TRAINER_KEY_TALK + conversation.getTalkName(),
                        String.format(
                                EditorSetting.DIALOGUE_TRAINER_FORMAT_TALK,
                                resolveBeingLabel(conversation.getBeingName()),
                                conversation.getTurns().size()),
                        conversation.getTalkName().equals(pickedTalkName)));
        }
    }

    // A tag clicked is typed into the talk; a talk clicked is listed in the Layers tab
    public void selectPaletteRow(String key) {

        if (key.startsWith(EditorSetting.DIALOGUE_TRAINER_KEY_TAG)) {
            typeTag(key.substring(EditorSetting.DIALOGUE_TRAINER_KEY_TAG.length()));
            return;
        }

        if (!key.startsWith(EditorSetting.DIALOGUE_TRAINER_KEY_TALK))
            return;

        this.pickedTalkName = key.substring(EditorSetting.DIALOGUE_TRAINER_KEY_TALK.length());
        this.pickedAnswerKey = DialogueSetting.DIALOGUE_TEXT_NONE;
        revision++;
    }

    // A tag's row held is carried until let go
    public void dragPaletteRow(String key) {
        if (key.startsWith(EditorSetting.DIALOGUE_TRAINER_KEY_TAG))
            dragTag(key.substring(EditorSetting.DIALOGUE_TRAINER_KEY_TAG.length()));
    }

    // Layers \\

    // The talk picked, a group to each turn holding every answer given to it in order
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        DialogueTrainerConversationStruct conversation = findConversation(pickedTalkName);

        if (conversation == null)
            return;

        ObjectArrayList<DialogueTrainerTurnStruct> turns = conversation.getTurns();

        for (int i = 0; i < turns.size(); i++) {

            DialogueTrainerTurnStruct turn = turns.get(i);
            LayerNodeStruct turnNode = new LayerNodeStruct(
                    turn.getKey(),
                    String.format(EditorSetting.DIALOGUE_TRAINER_FORMAT_TURN, i + 1, turn.getHeard()),
                    holdsPicked(turn));

            for (int j = 0; j < turn.getAnswers().size(); j++) {

                DialogueTrainerAnswerStruct answer = turn.getAnswers().get(j);

                turnNode.addChild(new LayerNodeStruct(
                        answer.getKey(), resolveAnswerLabel(answer), answer.getKey().equals(pickedAnswerKey)));
            }

            roots.add(turnNode);
        }
    }

    private boolean holdsPicked(DialogueTrainerTurnStruct turn) {

        for (int i = 0; i < turn.getAnswers().size(); i++)
            if (turn.getAnswers().get(i).getKey().equals(pickedAnswerKey))
                return true;

        return false;
    }

    private String resolveAnswerLabel(DialogueTrainerAnswerStruct answer) {

        if (answer.isAwaiting())
            return EditorSetting.DIALOGUE_TRAINER_LABEL_AWAITING + answer.getSaid();

        return String.format(
                answer.isRejected()
                        ? EditorSetting.DIALOGUE_TRAINER_FORMAT_REJECTED
                        : EditorSetting.DIALOGUE_TRAINER_FORMAT_STOOD,
                resolveVerdictLabel(answer.getVerdictName()),
                answer.getSaid());
    }

    // An answer picked is shown in the Properties tab
    public void selectLayer(String layerKey) {

        if (findAnswer(layerKey) == null)
            return;

        this.pickedAnswerKey = layerKey;
        revision++;
    }

    // Properties \\

    // The answer picked, else the talk in hand
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        DialogueTrainerAnswerStruct answer = findAnswer(pickedAnswerKey);

        if (answer == null) {
            addSessionRows(rows);
            return;
        }

        if (answer.isAwaiting()) {
            addAwaitingRows(rows);
            return;
        }

        addLessonRows(answer.getLesson(), answer, rows);
    }

    private void addSessionRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(EditorSetting.DIALOGUE_TRAINER_HEADER_SESSION));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_STATUS, statusText));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_BEING,
                isPlaying() ? sessionBeingName : EditorSetting.DIALOGUE_TRAINER_TEXT_NO_ONE));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_LESSONS, Integer.toString(dialogueManager.getLessonCount())));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_DETECTING,
                detecting ? EditorSetting.DIALOGUE_TRAINER_TEXT_ON : EditorSetting.DIALOGUE_TRAINER_TEXT_OFF));
    }

    private void addAwaitingRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(EditorSetting.DIALOGUE_TRAINER_HEADER_ANSWER));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_HEARD, awaitingHeard));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_SAID, awaitingSaid));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_UNDERSTOOD, String.format(
                EditorSetting.DIALOGUE_TRAINER_FORMAT_UNDERSTOOD,
                intentManager.getIntentHandleFromIntentID(understoodIntentID).getIntentName(),
                understoodConfidence * EditorSetting.DIALOGUE_TRAINER_PERCENT)));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_REPLY, awaitingReplyName));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_TOPIC, resolveTopicLabel(awaitingTopicName)));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_VERDICT, EditorSetting.DIALOGUE_TRAINER_TEXT_AWAITING));
        rows.add(CharacterViewRowStruct.header(EditorSetting.DIALOGUE_TRAINER_HEADER_CORRECTIONS));
        rows.add(CharacterViewRowStruct.choice(
                EditorSetting.DIALOGUE_TRAINER_KEY_MEANT,
                EditorSetting.DIALOGUE_TRAINER_ROW_MEANT,
                intentManager.getIntentHandleFromIntentID(meantIntentID).getIntentName()));
        rows.add(CharacterViewRowStruct.choice(
                EditorSetting.DIALOGUE_TRAINER_KEY_BETTER,
                EditorSetting.DIALOGUE_TRAINER_ROW_BETTER,
                betterReplyID == EngineSetting.REGISTRY_RESERVED_ID
                        ? EditorSetting.DIALOGUE_TRAINER_TEXT_NONE
                        : replyManager.getReplyHandleFromReplyID(betterReplyID).getReplyName()));
    }

    private void addLessonRows(
            LessonStruct lesson,
            DialogueTrainerAnswerStruct answer,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(EditorSetting.DIALOGUE_TRAINER_HEADER_ANSWER));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_HEARD, lesson.getHeard()));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_SAID, lesson.getSaid()));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_MEANT, lesson.getIntentName()));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_REPLY, lesson.getReplyName()));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_BETTER, lesson.getBetterReplyName().isEmpty()
                ? EditorSetting.DIALOGUE_TRAINER_TEXT_NONE
                : lesson.getBetterReplyName()));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_TOPIC, resolveTopicLabel(lesson.getTopicName())));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_VERDICT, String.format(
                answer.isRejected()
                        ? EditorSetting.DIALOGUE_TRAINER_FORMAT_VERDICT_REJECTED
                        : EditorSetting.DIALOGUE_TRAINER_FORMAT_VERDICT_STOOD,
                resolveVerdictLabel(lesson.getVerdictName()))));
        rows.add(CharacterViewRowStruct.header(EditorSetting.DIALOGUE_TRAINER_HEADER_BEING));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_BEING, resolveBeingLabel(lesson.getBeingName())));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_PROFESSION, lesson.getProfessionName()));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_TRAITS,
                String.join(EditorSetting.DIALOGUE_TRAINER_LIST_SEPARATOR, lesson.getTraitNames())));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_MOODS,
                String.join(EditorSetting.DIALOGUE_TRAINER_LIST_SEPARATOR, lesson.getMoodNames())));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_REGARD,
                String.format(EditorSetting.DIALOGUE_TRAINER_FORMAT_NUMBER, lesson.getAffinity())));
        rows.add(text(EditorSetting.DIALOGUE_TRAINER_ROW_RELATION, lesson.getRelationName().isEmpty()
                ? DialogueSetting.DIALOGUE_RELATION_STRANGER
                : lesson.getRelationName()));
    }

    private CharacterViewRowStruct text(String label, String value) {
        return CharacterViewRowStruct.text(label, label, value);
    }

    // The choices of the answer waiting stepped: what it meant and the better reply
    public void stepRow(String key, int steps) {

        if (!awaiting)
            return;

        if (key.equals(EditorSetting.DIALOGUE_TRAINER_KEY_MEANT))
            stepMeant(steps);
        else if (key.equals(EditorSetting.DIALOGUE_TRAINER_KEY_BETTER))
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

        DialogueTrainerConversationStruct conversation = findConversation(pickedTalkName);

        if (conversation == null || answerKey.isEmpty())
            return null;

        for (int i = 0; i < conversation.getTurns().size(); i++) {

            ObjectArrayList<DialogueTrainerAnswerStruct> answers = conversation.getTurns().get(i).getAnswers();

            for (int j = 0; j < answers.size(); j++)
                if (answers.get(j).getKey().equals(answerKey))
                    return answers.get(j);
        }

        return null;
    }

    private String resolveTopicLabel(String topicName) {

        if (topicName.isEmpty())
            return EditorSetting.DIALOGUE_TRAINER_TEXT_NO_TOPIC;

        return topicManager.hasTopic(topicName)
                ? topicManager.getTopicHandleFromTopicName(topicName).getDisplayName()
                : topicName;
    }

    private String resolveBeingLabel(String beingName) {
        return beingName.isEmpty() ? EditorSetting.DIALOGUE_TRAINER_TEXT_UNNAMED : beingName;
    }

    private String resolveVerdictLabel(String verdictName) {
        return verdictManager.hasVerdict(verdictName)
                ? verdictManager.getVerdictHandleFromVerdictName(verdictName).getDisplayName()
                : verdictName;
    }

    private void setStatus(String statusText) {
        this.statusText = statusText;
        revision++;
    }

    // Accessible \\

    public boolean isDetecting() {
        return detecting;
    }

    public boolean isAwaiting() {
        return awaiting;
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

    public int getRevision() {
        return revision;
    }

    public String getStatusText() {
        return statusText;
    }
}

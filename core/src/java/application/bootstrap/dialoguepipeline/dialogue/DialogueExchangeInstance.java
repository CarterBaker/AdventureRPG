package application.bootstrap.dialoguepipeline.dialogue;

import java.util.Arrays;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.languagepipeline.language.LanguageTalkInstance;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DialogueExchangeInstance extends InstancePackage {

    /*
     * One talk between a speaker and the being it speaks to, a turn at a time: the being's profile, what was last heard
     * and what was last said in answer, and nothing earlier — a talk keeps no history. Around those it carries
     * everything the turn worked out, so the turn can be judged and learned from afterwards: what was understood and
     * how surely, the topic raised and where the being stands on it, the name the speaker gave for itself when what it
     * meant gives one, the profile as it stood when the reply was chosen, the replies that were open and the share each
     * was given, the reply chosen, what it did, and the lines and dictionary words its wording was built from. The
     * matters standing between the two are written into it before each turn by whatever knows of them. Each exchange
     * draws from its own stream of rolls, so one seeded alike answers alike; the seed also names the talk, and the
     * turns are counted, so a judged turn knows the talk it belongs to. It keeps how the being stood toward the speaker
     * before the turn, so a turn turned down can be answered again from the same place, and the replies turned down on
     * that turn are barred from the next answer. What the speaker has meant so far is marked, so a thing said twice in
     * a talk is practice once. A talk a language model listens and speaks in carries its conversation with the model,
     * what the model took the line heard to mean, and, for an answer the model words, what it was told and the line
     * built for it, whose place its words take. The thing of the world it last spoke of is kept as whoever finds it
     * numbered it, so a line may refer back to it. While the being waits to hear something, the answers standing open
     * to the speaker are listed beside the matters, and the one it gave is kept with the turn. Created through
     * DialogueManager, which sizes it from the registries.
     */

    // Talk
    private DialogueProfileStruct dialogueProfileStruct;
    private DialogueMatterStruct dialogueMatterStruct;
    private StringBuilder heardStringBuilder;
    private StringBuilder saidStringBuilder;
    private StringBuilder builtStringBuilder;
    private LanguageTalkInstance languageTalkInstance;
    private String card;
    private String brief;
    private long rollState;
    private long talkSeed;
    private int turnCount;

    // Kept
    private float[] keptMoodLevels;
    private float keptRegard;
    private boolean kept;

    // Barred
    private boolean[] barredReplies;
    private int barredCount;

    // Meant
    private boolean[] meantIntents;

    // Understanding
    private int[] heardFeatures;
    private int heardFeatureCount;
    private int knownWordCount;
    private short intentID;
    private float confidence;
    private short sensedIntentID;
    private float sensedShare;
    private float tone;
    private short topicID;
    private int subjectWordID;
    private DialogueTopicState topicState;
    private StringBuilder givenStringBuilder;

    // Response
    private DialogueProfileStruct decidedDialogueProfileStruct;
    private int[] responseFeatures;
    private int responseFeatureCount;
    private short[] candidateIDs;
    private float[] candidateShares;
    private int candidateCount;
    private short replyID;
    private DialogueAction action;
    private float affinityShift;

    // Wording
    private IntArrayList lineKeys;
    private IntArrayList wordIDs;
    private int saidHash;

    // Subject
    private long subject;

    // Standings
    private ObjectArrayList<DialogueStandingStruct> standings;
    private DialogueStandingStruct givenDialogueStandingStruct;

    // Constructor \\

    public void constructor(int moodIDCount, int replyIDCount, int intentIDCount) {

        // Talk
        this.dialogueProfileStruct = new DialogueProfileStruct(moodIDCount);
        this.dialogueMatterStruct = new DialogueMatterStruct();
        this.heardStringBuilder = new StringBuilder();
        this.saidStringBuilder = new StringBuilder();
        this.builtStringBuilder = new StringBuilder();
        this.card = DialogueSetting.DIALOGUE_TEXT_NONE;
        this.brief = DialogueSetting.DIALOGUE_TEXT_NONE;
        this.rollState = DialogueSetting.DIALOGUE_ROLL_SEED;

        // Kept
        this.keptMoodLevels = new float[moodIDCount];

        // Barred
        this.barredReplies = new boolean[replyIDCount];

        // Meant
        this.meantIntents = new boolean[intentIDCount];

        // Understanding
        this.heardFeatures = new int[DialogueSetting.DIALOGUE_HEARD_FEATURE_CAPACITY];
        this.topicState = DialogueTopicState.NONE;
        this.givenStringBuilder = new StringBuilder();

        // Response
        this.decidedDialogueProfileStruct = new DialogueProfileStruct(moodIDCount);
        this.responseFeatures = new int[DialogueSetting.DIALOGUE_RESPONSE_FEATURE_CAPACITY];
        this.candidateIDs = new short[replyIDCount];
        this.candidateShares = new float[replyIDCount];
        this.action = DialogueAction.NONE;

        // Wording
        this.lineKeys = new IntArrayList();
        this.wordIDs = new IntArrayList();

        // Standings
        this.standings = new ObjectArrayList<>();
    }

    // Talk \\

    public void begin(long seed) {

        heardStringBuilder.setLength(0);
        saidStringBuilder.setLength(0);
        this.rollState = seed == 0L ? DialogueSetting.DIALOGUE_ROLL_SEED : seed;
        this.talkSeed = rollState;
        this.turnCount = 0;
        this.kept = false;
        this.saidHash = 0;
        this.subject = EngineSetting.INDEX_NOT_FOUND;
        standings.clear();

        Arrays.fill(meantIntents, false);
        unbarReplies();
        senseIntent(EngineSetting.REGISTRY_RESERVED_ID, 0f);
        beginTurn();
    }

    public void bindTalk(LanguageTalkInstance languageTalkInstance, String card) {

        this.languageTalkInstance = languageTalkInstance;
        this.card = card;
    }

    public void countTurn() {

        turnCount++;
        unbarReplies();
    }

    public void beginTurn() {

        // Understanding
        this.heardFeatureCount = 0;
        this.knownWordCount = 0;
        this.intentID = EngineSetting.REGISTRY_RESERVED_ID;
        this.confidence = 0f;
        this.tone = 0f;
        this.topicID = EngineSetting.REGISTRY_RESERVED_ID;
        this.subjectWordID = EngineSetting.REGISTRY_RESERVED_ID;
        this.topicState = DialogueTopicState.NONE;
        givenStringBuilder.setLength(0);

        // Response
        this.responseFeatureCount = 0;
        this.candidateCount = 0;
        this.replyID = EngineSetting.REGISTRY_RESERVED_ID;
        this.action = DialogueAction.NONE;
        this.affinityShift = 0f;

        // Wording
        this.brief = DialogueSetting.DIALOGUE_TEXT_NONE;
        lineKeys.clear();
        wordIDs.clear();

        // Standings
        this.givenDialogueStandingStruct = null;
    }

    public float roll() {

        rollState ^= rollState >>> DialogueSetting.DIALOGUE_ROLL_SHIFT_FIRST;
        rollState ^= rollState << DialogueSetting.DIALOGUE_ROLL_SHIFT_SECOND;
        rollState ^= rollState >>> DialogueSetting.DIALOGUE_ROLL_SHIFT_THIRD;

        return ((rollState * DialogueSetting.DIALOGUE_ROLL_MULTIPLIER) >>> DialogueSetting.DIALOGUE_ROLL_OUTPUT_SHIFT)
                * DialogueSetting.DIALOGUE_ROLL_SCALE;
    }

    // Kept \\

    public void keep(float regard, DialogueProfileStruct beforeDialogueProfileStruct) {

        this.keptRegard = regard;
        this.kept = true;

        for (short moodID = 0; moodID < keptMoodLevels.length; moodID++)
            keptMoodLevels[moodID] = beforeDialogueProfileStruct.getMoodLevel(moodID);
    }

    // Barred \\

    public void barReply(short replyID) {

        if (replyID == EngineSetting.REGISTRY_RESERVED_ID || barredReplies[replyID])
            return;

        barredReplies[replyID] = true;
        barredCount++;
    }

    public void unbarReplies() {

        if (barredCount == 0)
            return;

        for (int i = 0; i < barredReplies.length; i++)
            barredReplies[i] = false;

        this.barredCount = 0;
    }

    public boolean isBarred(short replyID) {
        return barredReplies[replyID];
    }

    public boolean hasBarred() {
        return barredCount > 0;
    }

    // Meant \\

    public boolean markMeant() {

        boolean meant = meantIntents[intentID];

        meantIntents[intentID] = true;

        return !meant;
    }

    // Understanding \\

    public void addHeardFeature(int feature) {
        if (heardFeatureCount < heardFeatures.length)
            heardFeatures[heardFeatureCount++] = feature;
    }

    public void addResponseFeature(int feature) {
        if (responseFeatureCount < responseFeatures.length)
            responseFeatures[responseFeatureCount++] = feature;
    }

    public void countKnownWord() {
        knownWordCount++;
    }

    public void setUnderstanding(short intentID, float confidence) {

        this.intentID = intentID;
        this.confidence = confidence;
    }

    public void senseIntent(short sensedIntentID, float sensedShare) {

        this.sensedIntentID = sensedIntentID;
        this.sensedShare = sensedShare;
    }

    public void setTone(float tone) {
        this.tone = tone;
    }

    public void setTopic(short topicID, int subjectWordID) {

        this.topicID = topicID;
        this.subjectWordID = subjectWordID;
    }

    public void setTopicState(DialogueTopicState topicState) {
        this.topicState = topicState;
    }

    // Response \\

    public void clearCandidates() {
        candidateCount = 0;
    }

    public void addCandidate(short replyID) {
        candidateIDs[candidateCount++] = replyID;
    }

    public int findCandidate(short replyID) {

        for (int i = 0; i < candidateCount; i++)
            if (candidateIDs[i] == replyID)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public void setReply(short replyID, DialogueAction action) {

        this.replyID = replyID;
        this.action = action;
    }

    public void addAffinityShift(float amount) {
        affinityShift += amount;
    }

    // Wording \\

    public void withholdSaid(String brief) {

        this.brief = brief;
        builtStringBuilder.setLength(0);
        builtStringBuilder.append(saidStringBuilder);
        saidStringBuilder.setLength(0);
    }

    public void replaceSaid(CharSequence said) {

        saidStringBuilder.setLength(0);
        saidStringBuilder.append(said);
    }

    public void setSaidHash(int saidHash) {
        this.saidHash = saidHash;
    }

    // Standings \\

    public void clearStandings() {
        standings.clear();
    }

    public void addStanding(DialogueStandingStruct dialogueStandingStruct) {
        standings.add(dialogueStandingStruct);
    }

    public void giveStanding(DialogueStandingStruct dialogueStandingStruct) {
        this.givenDialogueStandingStruct = dialogueStandingStruct;
    }

    // Accessible \\

    public ObjectArrayList<DialogueStandingStruct> getStandings() {
        return standings;
    }

    public DialogueStandingStruct getGivenStanding() {
        return givenDialogueStandingStruct;
    }

    public DialogueProfileStruct getProfile() {
        return dialogueProfileStruct;
    }

    public DialogueMatterStruct getMatters() {
        return dialogueMatterStruct;
    }

    public long getSubject() {
        return subject;
    }

    public void setSubject(long subject) {
        this.subject = subject;
    }

    public StringBuilder getHeard() {
        return heardStringBuilder;
    }

    public StringBuilder getSaid() {
        return saidStringBuilder;
    }

    public StringBuilder getBuilt() {
        return builtStringBuilder;
    }

    public StringBuilder getWritten() {
        return isWorded() ? builtStringBuilder : saidStringBuilder;
    }

    public boolean isWorded() {
        return !brief.isEmpty();
    }

    public String getCard() {
        return card;
    }

    public String getBrief() {
        return brief;
    }

    public LanguageTalkInstance getTalk() {
        return languageTalkInstance;
    }

    public long getSeed() {
        return talkSeed;
    }

    public String getTalkName() {
        return Long.toHexString(talkSeed);
    }

    public int getTurnCount() {
        return turnCount;
    }

    public boolean isKept() {
        return kept;
    }

    public float getKeptRegard() {
        return keptRegard;
    }

    public float getKeptMoodLevel(short moodID) {
        return keptMoodLevels[moodID];
    }

    public int[] getHeardFeatures() {
        return heardFeatures;
    }

    public int getHeardFeatureCount() {
        return heardFeatureCount;
    }

    public int getKnownWordCount() {
        return knownWordCount;
    }

    public short getIntentID() {
        return intentID;
    }

    public float getConfidence() {
        return confidence;
    }

    public short getSensedIntentID() {
        return sensedIntentID;
    }

    public float getSensedShare() {
        return sensedShare;
    }

    public float getTone() {
        return tone;
    }

    public int getToneBand() {

        if (tone <= -DialogueSetting.DIALOGUE_TONE_BAND)
            return -1;

        return tone >= DialogueSetting.DIALOGUE_TONE_BAND ? 1 : 0;
    }

    public short getTopicID() {
        return topicID;
    }

    public int getSubjectWordID() {
        return subjectWordID;
    }

    public DialogueTopicState getTopicState() {
        return topicState;
    }

    public StringBuilder getGiven() {
        return givenStringBuilder;
    }

    public boolean hasGiven() {
        return givenStringBuilder.length() > 0;
    }

    public DialogueProfileStruct getDecided() {
        return decidedDialogueProfileStruct;
    }

    public int[] getResponseFeatures() {
        return responseFeatures;
    }

    public int getResponseFeatureCount() {
        return responseFeatureCount;
    }

    public void clearResponseFeatures() {
        responseFeatureCount = 0;
    }

    public short[] getCandidateIDs() {
        return candidateIDs;
    }

    public float[] getCandidateShares() {
        return candidateShares;
    }

    public int getCandidateCount() {
        return candidateCount;
    }

    public short getReplyID() {
        return replyID;
    }

    public boolean hasReply() {
        return replyID != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public DialogueAction getAction() {
        return action;
    }

    public float getAffinityShift() {
        return affinityShift;
    }

    public IntArrayList getLineKeys() {
        return lineKeys;
    }

    public IntArrayList getWordIDs() {
        return wordIDs;
    }

    public int getSaidHash() {
        return saidHash;
    }
}

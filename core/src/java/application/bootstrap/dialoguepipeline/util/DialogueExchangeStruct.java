package application.bootstrap.dialoguepipeline.util;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class DialogueExchangeStruct extends StructPackage {

    /*
     * One talk between a speaker and the being it speaks to, a turn at a
     * time: the being's profile, what was last heard and what was last said
     * in answer, and nothing earlier — a talk keeps no history. Around those
     * it carries everything the turn worked out, so the turn can be judged
     * and learned from afterwards: what was understood and how surely, the
     * topic raised and where the being stands on it, the name the speaker
     * gave for itself when what it meant gives one, the profile as it stood
     * when the reply was chosen, the replies that were open and the share
     * each was given, the reply chosen, what it did, and the lines and
     * dictionary words its wording was built from. Each exchange draws from
     * its own stream of rolls, so one seeded alike answers alike; the seed
     * also names the talk, and the turns are counted, so a judged turn knows
     * the talk it belongs to. It keeps how the being stood toward the speaker
     * before the turn, so a turn turned down can be answered again from the
     * same place, and the replies turned down on that turn are barred from
     * the next answer. Created through DialogueManager, which sizes it from
     * the registries.
     */

    // Talk
    private final DialogueProfileStruct profile;
    private final StringBuilder heard;
    private final StringBuilder said;
    private long rollState;
    private long talkSeed;
    private int turnCount;

    // Kept — how the being stood toward the speaker before the turn: its own regard, unswayed, and its moods
    private final float[] keptMoodLevels;
    private float keptRegard;
    private boolean kept;

    // Barred — the replies turned down on this turn, never drawn again until every open one has been
    private final boolean[] barredReplies;
    private int barredCount;

    // Understanding
    private final int[] heardFeatures;
    private int heardFeatureCount;
    private int knownWordCount;
    private short intentID;
    private float confidence;
    private float tone;
    private short topicID;
    private int subjectWordID;
    private DialogueTopicState topicState;
    private final StringBuilder given;

    // Response
    private final DialogueProfileStruct decided;
    private final int[] responseFeatures;
    private int responseFeatureCount;
    private final short[] candidateIDs;
    private final float[] candidateShares;
    private int candidateCount;
    private short replyID;
    private DialogueAction action;
    private float affinityShift;

    // Wording
    private final IntArrayList lineKeys;
    private final IntArrayList wordIDs;
    private int saidHash;

    // Constructor \\

    public DialogueExchangeStruct(int moodIDCount, int replyIDCount) {

        // Talk
        this.profile = new DialogueProfileStruct(moodIDCount);
        this.heard = new StringBuilder();
        this.said = new StringBuilder();
        this.rollState = EngineSetting.DIALOGUE_ROLL_SEED;

        // Kept
        this.keptMoodLevels = new float[moodIDCount];

        // Barred
        this.barredReplies = new boolean[replyIDCount];

        // Understanding
        this.heardFeatures = new int[EngineSetting.DIALOGUE_HEARD_FEATURE_CAPACITY];
        this.topicState = DialogueTopicState.NONE;
        this.given = new StringBuilder();

        // Response
        this.decided = new DialogueProfileStruct(moodIDCount);
        this.responseFeatures = new int[EngineSetting.DIALOGUE_RESPONSE_FEATURE_CAPACITY];
        this.candidateIDs = new short[replyIDCount];
        this.candidateShares = new float[replyIDCount];
        this.action = DialogueAction.NONE;

        // Wording
        this.lineKeys = new IntArrayList();
        this.wordIDs = new IntArrayList();
    }

    // Talk \\

    // A new talk: nothing heard, nothing said and nothing remembered of the last one
    public void begin(long seed) {

        heard.setLength(0);
        said.setLength(0);
        this.rollState = seed == 0L ? EngineSetting.DIALOGUE_ROLL_SEED : seed;
        this.talkSeed = rollState;
        this.turnCount = 0;
        this.kept = false;
        this.saidHash = 0;

        unbarReplies();
        beginTurn();
    }

    // A turn of the talk held on something new: counted, and no reply is barred from it
    public void countTurn() {
        turnCount++;
        unbarReplies();
    }

    // A new turn forgets everything the last one worked out but what was said, which the next wording steers off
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
        given.setLength(0);

        // Response
        this.responseFeatureCount = 0;
        this.candidateCount = 0;
        this.replyID = EngineSetting.REGISTRY_RESERVED_ID;
        this.action = DialogueAction.NONE;
        this.affinityShift = 0f;

        // Wording
        lineKeys.clear();
        wordIDs.clear();
    }

    // The next roll from 0 up to but never reaching 1
    public float roll() {

        rollState ^= rollState >>> 12;
        rollState ^= rollState << 25;
        rollState ^= rollState >>> 27;

        return ((rollState * EngineSetting.DIALOGUE_ROLL_MULTIPLIER) >>> 40) * EngineSetting.DIALOGUE_ROLL_SCALE;
    }

    // Kept \\

    // How the being stands toward the speaker before the turn: its own regard and every mood
    public void keep(float regard, DialogueProfileStruct before) {

        this.keptRegard = regard;
        this.kept = true;

        for (short moodID = 0; moodID < keptMoodLevels.length; moodID++)
            keptMoodLevels[moodID] = before.getMoodLevel(moodID);
    }

    // Barred \\

    public void barReply(short replyID) {

        if (replyID == EngineSetting.REGISTRY_RESERVED_ID || barredReplies[replyID])
            return;

        barredReplies[replyID] = true;
        barredCount++;
    }

    // Every reply open again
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

    // Understanding \\

    // A feature past the most a sentence may raise is left off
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

    // The place of a reply among the candidates, not found when it was never open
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

    public void setSaidHash(int saidHash) {
        this.saidHash = saidHash;
    }

    // Accessible \\

    public DialogueProfileStruct getProfile() {
        return profile;
    }

    public StringBuilder getHeard() {
        return heard;
    }

    public StringBuilder getSaid() {
        return said;
    }

    // The seed the talk began with, its rolls drawn from it
    public long getSeed() {
        return talkSeed;
    }

    // The name the talk is known by in the lessons judged on it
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

    public float getTone() {
        return tone;
    }

    // -1 for harsh words, 1 for kind ones and 0 between
    public int getToneBand() {

        if (tone <= -EngineSetting.DIALOGUE_TONE_BAND)
            return -1;

        return tone >= EngineSetting.DIALOGUE_TONE_BAND ? 1 : 0;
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

    // The name whoever spoke gave for themselves, empty when what was meant gives none
    public StringBuilder getGiven() {
        return given;
    }

    public boolean hasGiven() {
        return given.length() > 0;
    }

    public DialogueProfileStruct getDecided() {
        return decided;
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

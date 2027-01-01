package application.bootstrap.languagepipeline.language;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import application.bootstrap.languagepipeline.LanguageSetting;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class LanguageTalkInstance extends InstancePackage {

    /*
     * One conversation held with a language model: everything read in it so far, kept as the model's attention memory,
     * so each turn only reads what is new. Its opening, who the model is speaking as, is remembered apart, and a
     * conversation that has filled its memory goes back to it and forgets the turns since. Where the last choice and
     * the last speech began are remembered too, so either can be taken back. The main thread asks through
     * LanguageManager and reads the state, the name chosen and the speech written so far; everything else belongs to
     * the language thread. With the speech goes how sure of it the model was, the share it gave each token it wrote
     * taken together. Every begin() starts another revision, and work asked for under an earlier one stops by itself.
     */

    // Internal
    private LanguageHandle languageHandle;

    // State
    private volatile LanguageTalkState state;
    private volatile int revision;

    // Choice
    private volatile int choice;
    private volatile float choiceShare;

    // Speech
    private char[] speech;
    private int speechLength;
    private int speechTokenCount;
    private float speechLogShare;
    private IntArrayList saidTokenIDs;

    // Memory
    private ByteBuffer keys;
    private FloatBuffer keyScales;
    private ByteBuffer values;
    private FloatBuffer valueScales;
    private int position;
    private int openingEnd;
    private int choiceStart;
    private int speechStart;

    // Tokens
    private IntArrayList unreadTokenIDs;
    private long rollState;

    // Constructor \\

    public void constructor(LanguageHandle languageHandle) {

        int memoryHeads = languageHandle.getLayerCount() * languageHandle.getKeyHeadCount()
                * LanguageSetting.LANGUAGE_CONTEXT_TOKENS;

        // Internal
        this.languageHandle = languageHandle;

        // State
        this.state = LanguageTalkState.IDLE;

        // Choice
        this.choice = EngineSetting.INDEX_NOT_FOUND;

        // Speech
        this.speech = new char[LanguageSetting.LANGUAGE_SPEECH_LETTERS_MAX];
        this.saidTokenIDs = new IntArrayList(LanguageSetting.LANGUAGE_CONTEXT_TOKENS);

        // Memory
        this.keys = BufferUtility.newByteBuffer(memoryHeads * languageHandle.getHeadWidth());
        this.keyScales = BufferUtility.newFloatBuffer(memoryHeads);
        this.values = BufferUtility.newByteBuffer(memoryHeads * languageHandle.getHeadWidth());
        this.valueScales = BufferUtility.newFloatBuffer(memoryHeads);

        // Tokens
        this.unreadTokenIDs = new IntArrayList(LanguageSetting.LANGUAGE_CONTEXT_TOKENS);
    }

    // Management \\

    public void begin() {

        this.revision++;
        this.state = LanguageTalkState.IDLE;
        this.choice = EngineSetting.INDEX_NOT_FOUND;
        clearSpeech();
    }

    public void setState(LanguageTalkState state) {
        this.state = state;
    }

    public void open(long seed) {

        this.position = 0;
        this.openingEnd = 0;
        this.rollState = seed == 0L ? 1L : seed;
        unreadTokenIDs.clear();
        saidTokenIDs.clear();
    }

    public void closeOpening() {
        this.openingEnd = position;
    }

    public void returnToOpening() {

        this.position = openingEnd;
        unreadTokenIDs.clear();
        saidTokenIDs.clear();
    }

    public void markChoice() {
        this.choiceStart = position + unreadTokenIDs.size();
    }

    public void returnToChoice() {

        this.position = choiceStart;
        unreadTokenIDs.clear();
    }

    public void markSpeech() {
        this.speechStart = position;
    }

    public void returnToSpeech() {

        this.position = speechStart;
        unreadTokenIDs.clear();
    }

    public void advance(int tokenCount) {
        this.position += tokenCount;
    }

    public float roll() {

        rollState ^= rollState >>> LanguageSetting.LANGUAGE_ROLL_SHIFT_FIRST;
        rollState ^= rollState << LanguageSetting.LANGUAGE_ROLL_SHIFT_SECOND;
        rollState ^= rollState >>> LanguageSetting.LANGUAGE_ROLL_SHIFT_THIRD;

        return ((rollState * LanguageSetting.LANGUAGE_ROLL_MULTIPLIER) >>> LanguageSetting.LANGUAGE_ROLL_OUTPUT_SHIFT)
                * LanguageSetting.LANGUAGE_ROLL_SCALE;
    }

    // Choice \\

    public void choose(int choice, float choiceShare) {

        this.choiceShare = choiceShare;
        this.choice = choice;
    }

    // Speech \\

    public void clearSpeech() {

        this.speechLength = 0;
        this.speechTokenCount = 0;
        this.speechLogShare = 0f;
    }

    public void weighSpeech(float logShare) {

        this.speechLogShare += logShare;
        speechTokenCount++;
    }

    public boolean addSpeech(byte[] tokenBytes, int start, int end) {

        int length = speechLength;

        if (length + end - start > speech.length)
            return false;

        for (int i = start; i < end; i++)
            if (length > 0 || tokenBytes[i] != ' ')
                speech[length++] = (char) tokenBytes[i];

        this.speechLength = length;

        return true;
    }

    public void trimSpeech() {

        int length = speechLength;

        while (length > 0 && LanguageSetting.LANGUAGE_SENTENCE_ENDS.indexOf(speech[length - 1])
                == EngineSetting.INDEX_NOT_FOUND)
            length--;

        this.speechLength = length;
    }

    // Accessible \\

    public LanguageHandle getLanguageHandle() {
        return languageHandle;
    }

    public LanguageTalkState getState() {
        return state;
    }

    public int getRevision() {
        return revision;
    }

    public int getChoice() {
        return choice;
    }

    public float getChoiceShare() {
        return choiceShare;
    }

    public int getSpeechLength() {
        return speechLength;
    }

    public float getSpeechShare() {
        return speechTokenCount == 0 ? 0f : (float) Math.exp(speechLogShare / speechTokenCount);
    }

    public char getSpeechLetter(int place) {
        return speech[place];
    }

    public ByteBuffer getKeys() {
        return keys;
    }

    public FloatBuffer getKeyScales() {
        return keyScales;
    }

    public ByteBuffer getValues() {
        return values;
    }

    public FloatBuffer getValueScales() {
        return valueScales;
    }

    public int getPosition() {
        return position;
    }

    public IntArrayList getSaidTokenIDs() {
        return saidTokenIDs;
    }

    public IntArrayList getUnreadTokenIDs() {
        return unreadTokenIDs;
    }
}

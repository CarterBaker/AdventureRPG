package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.util.DialogueMathUtility;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.dialoguepipeline.word.WordHandle;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class DialogueUnderstandBranch extends BranchPackage {

    /*
     * Works out what was meant by what was heard, for DialogueManager. read()
     * walks the sentence word by word through the dictionary and raises a
     * feature for every word it knows, every tag that word carries, every
     * word it does not know, the word the sentence opens with, each pair of
     * neighbouring words and each mark it ends on; it also takes the
     * sentence's tone from the words that carry one and the topic from the
     * first word that raises one. A tag's name written in braces, {violence},
     * stands for any word carrying that tag: it raises only the tag's feature,
     * the very feature each such word raises, so a lesson written with it
     * teaches every word of the class at once. weigh() scores those features
     * against every
     * intent with the understanding model and turns the scores into shares.
     * hear() does both and settles on the intent with the largest share, or
     * on the confused intent when no word was known or no intent is sure
     * enough. When the intent settled on is a naming one, the name the
     * speaker gave is taken from what it said: the last word the dictionary
     * does not know or knows as a name, else the last word it knows as a
     * thing said after a word that only joins others ("call me sir"),
     * written as a name; one that gives none was not understood.
     * Event intents are never heard from words: sense() hands a turn one
     * directly, with the topic it bears on.
     */

    // Internal
    private DialogueManager dialogueManager;
    private WordManager wordManager;
    private TopicManager topicManager;
    private IntentManager intentManager;

    // Scratch
    private StringBuilder tokenScratch;
    private float[] shareScratch;
    private int tagEnd;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.tokenScratch = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.dialogueManager = get(DialogueManager.class);
        this.wordManager = get(WordManager.class);
        this.topicManager = get(TopicManager.class);
        this.intentManager = get(IntentManager.class);
    }

    @Override
    protected void awake() {

        // Scratch
        this.shareScratch = new float[intentManager.getIntentIDCount()];
    }

    // Hear \\

    void hear(DialogueExchangeStruct exchange) {

        read(exchange);

        float[] shares = weigh(exchange.getHeardFeatures(), exchange.getHeardFeatureCount());
        int likeliest = DialogueMathUtility.findHighest(shares, shares.length);
        boolean sure = exchange.getKnownWordCount() > 0
                && shares[likeliest] >= EngineSetting.DIALOGUE_CONFIDENCE_MIN;

        exchange.setUnderstanding(
                sure ? (short) likeliest : intentManager.getConfusedIntentID(),
                shares[likeliest]);

        if (intentManager.getIntentHandleFromIntentID(exchange.getIntentID()).isNaming() && !readGiven(exchange))
            exchange.setUnderstanding(intentManager.getConfusedIntentID(), shares[likeliest]);
    }

    // The name the speaker gave written into the exchange, false when it gave none
    private boolean readGiven(DialogueExchangeStruct exchange) {

        CharSequence heard = exchange.getHeard();
        int nameStart = EngineSetting.INDEX_NOT_FOUND;
        int nameEnd = EngineSetting.INDEX_NOT_FOUND;
        int wordStart = EngineSetting.INDEX_NOT_FOUND;
        int wordEnd = EngineSetting.INDEX_NOT_FOUND;
        boolean joined = false;

        for (int start = DialogueTextUtility.findWordStart(heard, 0); start < heard.length();) {

            int end = DialogueTextUtility.findWordEnd(heard, start);
            int wordID = readTag(heard, start) == EngineSetting.INDEX_NOT_FOUND
                    ? wordManager.findWordID(toToken(heard, start, end))
                    : EngineSetting.INDEX_NOT_FOUND;

            if (wordID == EngineSetting.REGISTRY_RESERVED_ID
                    || (wordID != EngineSetting.INDEX_NOT_FOUND
                            && wordManager.carriesTag(wordID, EngineSetting.DIALOGUE_TAG_NAME))) {
                nameStart = start;
                nameEnd = end;
            } else if (joined && wordID != EngineSetting.INDEX_NOT_FOUND
                    && wordManager.carriesTag(wordID, EngineSetting.DIALOGUE_TAG_NOUN)) {
                wordStart = start;
                wordEnd = end;
            }

            joined |= wordID != EngineSetting.INDEX_NOT_FOUND
                    && wordID != EngineSetting.REGISTRY_RESERVED_ID
                    && wordManager.carriesTag(wordID, EngineSetting.DIALOGUE_TAG_FUNCTION);

            start = DialogueTextUtility.findWordStart(heard, end);
        }

        if (nameStart == EngineSetting.INDEX_NOT_FOUND) {
            nameStart = wordStart;
            nameEnd = wordEnd;
        }

        if (nameStart == EngineSetting.INDEX_NOT_FOUND)
            return false;

        StringBuilder given = exchange.getGiven();

        given.append(Character.toUpperCase(heard.charAt(nameStart)));

        for (int i = nameStart + 1; i < nameEnd; i++)
            given.append(Character.toLowerCase(heard.charAt(i)));

        return true;
    }

    // The turn takes an event as surely meant, on a topic when one is given, its subject the first word raising it
    void sense(DialogueExchangeStruct exchange, short intentID, short topicID) {

        exchange.getHeard().setLength(0);
        exchange.setUnderstanding(intentID, 1f);

        if (topicID != EngineSetting.REGISTRY_RESERVED_ID)
            exchange.setTopic(topicID, topicManager.getTopicHandleFromTopicID(topicID).getWordIDs()[0]);
    }

    // Read \\

    // Every feature, the tone and the topic of what the exchange heard
    void read(DialogueExchangeStruct exchange) {

        CharSequence heard = exchange.getHeard();
        float toneTotal = 0f;
        int tonedCount = 0;
        int previousSeed = 0;
        int wordIndex = 0;

        exchange.addHeardFeature(DialogueFeatureUtility.mix(EngineSetting.DIALOGUE_SALT_BIAS, 0));

        for (int start = DialogueTextUtility.findWordStart(heard, 0); start < heard.length();) {

            int end = DialogueTextUtility.findWordEnd(heard, start);
            int tagID = readTag(heard, start);
            String token = toToken(heard, start, end);
            int wordID = wordManager.findWordID(token);
            int seed = DialogueFeatureUtility.hashName(token);

            if (tagID != EngineSetting.INDEX_NOT_FOUND) {
                seed = wordManager.getTagSeed(tagID);
                end = tagEnd;
                raiseTag(exchange, seed);
            } else if (wordID != EngineSetting.REGISTRY_RESERVED_ID) {

                WordHandle wordHandle = wordManager.getWordHandleFromWordID(wordID);

                seed = wordHandle.getSeed();
                raiseWord(exchange, wordHandle);

                if (wordHandle.getTone() != 0f) {
                    toneTotal += wordHandle.getTone();
                    tonedCount++;
                }
            } else
                exchange.addHeardFeature(DialogueFeatureUtility.mix(EngineSetting.DIALOGUE_SALT_UNKNOWN, seed));

            exchange.addHeardFeature(wordIndex == 0
                    ? DialogueFeatureUtility.mix(EngineSetting.DIALOGUE_SALT_FIRST, seed)
                    : DialogueFeatureUtility.mix(EngineSetting.DIALOGUE_SALT_PAIR, previousSeed, seed));

            previousSeed = seed;
            wordIndex++;
            start = DialogueTextUtility.findWordStart(heard, end);
        }

        raiseMarks(exchange, heard);
        exchange.setTone(tonedCount > 0 ? toneTotal / tonedCount : 0f);
        exchange.addHeardFeature(
                DialogueFeatureUtility.mix(EngineSetting.DIALOGUE_SALT_TONE, exchange.getToneBand()));
    }

    private String toToken(CharSequence heard, int start, int end) {

        tokenScratch.setLength(0);

        for (int i = start; i < end; i++)
            tokenScratch.append(Character.toLowerCase(heard.charAt(i)));

        return tokenScratch.toString();
    }

    // The tag the braces opening just before the start name, not found when there are none or they name no tag the
    // dictionary holds; tagEnd is left just past the closing brace
    private int readTag(CharSequence heard, int start) {

        if (start == 0 || heard.charAt(start - 1) != EngineSetting.DIALOGUE_HEARD_TAG_OPEN)
            return EngineSetting.INDEX_NOT_FOUND;

        int close = start;

        while (close < heard.length() && heard.charAt(close) != EngineSetting.DIALOGUE_HEARD_TAG_CLOSE)
            close++;

        if (close == heard.length())
            return EngineSetting.INDEX_NOT_FOUND;

        String tagName = toToken(heard, start, close);

        if (!wordManager.hasTag(tagName))
            return EngineSetting.INDEX_NOT_FOUND;

        this.tagEnd = close + 1;

        return wordManager.getTagIDFromTagName(tagName);
    }

    // A tag written for any word carrying it counts as a known word and raises only the tag
    private void raiseTag(DialogueExchangeStruct exchange, int tagSeed) {
        exchange.countKnownWord();
        exchange.addHeardFeature(DialogueFeatureUtility.mix(EngineSetting.DIALOGUE_SALT_TAG, tagSeed));
    }

    // A known word raises itself and each of its tags, and the first to raise a topic sets the talk's
    private void raiseWord(DialogueExchangeStruct exchange, WordHandle wordHandle) {

        int[] tagIDs = wordHandle.getTagIDs();

        exchange.countKnownWord();
        exchange.addHeardFeature(
                DialogueFeatureUtility.mix(EngineSetting.DIALOGUE_SALT_WORD, wordHandle.getSeed()));

        for (int i = 0; i < tagIDs.length; i++)
            exchange.addHeardFeature(
                    DialogueFeatureUtility.mix(EngineSetting.DIALOGUE_SALT_TAG, wordManager.getTagSeed(tagIDs[i])));

        if (exchange.getTopicID() != EngineSetting.REGISTRY_RESERVED_ID)
            return;

        short topicID = topicManager.getTopicIDFromWordID(wordHandle.getWordID());

        if (topicID != EngineSetting.REGISTRY_RESERVED_ID)
            exchange.setTopic(topicID, wordHandle.getWordID());
    }

    private void raiseMarks(DialogueExchangeStruct exchange, CharSequence heard) {

        for (int i = 0; i < EngineSetting.DIALOGUE_SENTENCE_MARKS.length(); i++) {

            char mark = EngineSetting.DIALOGUE_SENTENCE_MARKS.charAt(i);

            if (contains(heard, mark))
                exchange.addHeardFeature(DialogueFeatureUtility.mix(EngineSetting.DIALOGUE_SALT_MARK, mark));
        }
    }

    private boolean contains(CharSequence text, char character) {

        for (int i = 0; i < text.length(); i++)
            if (text.charAt(i) == character)
                return true;

        return false;
    }

    // Weigh \\

    // The share of belief each intent is given for the features, indexed by intent ID — neither the reserved ID nor
    // the confused intent ever takes a share. The array is this branch's scratch, read before the next call
    float[] weigh(int[] features, int featureCount) {

        for (int intentID = 0; intentID < shareScratch.length; intentID++)
            shareScratch[intentID] = 0f;

        dialogueManager.getUnderstandingWeights().score(
                features, featureCount, toScale(featureCount), shareScratch);

        shareScratch[EngineSetting.REGISTRY_RESERVED_ID] = Float.NEGATIVE_INFINITY;
        shareScratch[intentManager.getConfusedIntentID()] = Float.NEGATIVE_INFINITY;

        short[] eventIntentIDs = intentManager.getEventIntentIDs();

        for (int i = 0; i < eventIntentIDs.length; i++)
            shareScratch[eventIntentIDs[i]] = Float.NEGATIVE_INFINITY;

        DialogueMathUtility.softmax(shareScratch, shareScratch.length, 1f);

        return shareScratch;
    }

    // What every feature's weight counts for, so a long sentence weighs no more than a short one
    float toScale(int featureCount) {
        return 1f / (float) Math.sqrt(Math.max(1, featureCount));
    }
}

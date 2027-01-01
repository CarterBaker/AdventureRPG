package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.util.DialogueMathUtility;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.dialoguepipeline.word.WordHandle;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class DialogueUnderstandBranch extends BranchPackage {

    /*
     * Works out what was meant by what was heard, for DialogueManager. read() walks the sentence word by word through
     * the dictionary and raises a feature for every word it knows, every tag that word carries, every word it does not
     * know, the word the sentence opens with, each pair of neighbouring words and each mark it ends on; it also takes
     * the sentence's tone from the words that carry one and the topic from the first word that raises one. A tag's name
     * written in braces, {violence}, stands for any word carrying that tag: it raises only the tag's feature, the very
     * feature each such word raises, so a lesson written with it teaches every word of the class at once. weigh()
     * scores those features against every intent with the understanding model and turns the scores into shares. hear()
     * does both and settles on the intent with the largest share, or on the confused intent when no word was known or
     * no intent is sure enough. What a language model took the line to mean goes before that, unless the model was in
     * doubt and the learned one is all but certain, as it is of what a lesson taught it, or finds a grave intent the
     * likeliest, which either one alone is enough for. A line holding one of the signs of a grave intent is that
     * intent, whatever either makes of it. When the intent settled on is a naming one, the name the speaker gave is
     * taken from what it said: the last word the dictionary does not know or knows as a name, else the last word it
     * knows as a thing said after a word that only joins others ("call me sir"), written as a name; one that gives none
     * was not understood. Event intents are never heard from words: sense() hands a turn one directly, with the topic
     * it bears on.
     */

    // Internal
    private DialogueManager dialogueManager;
    private WordManager wordManager;
    private TopicManager topicManager;
    private IntentManager intentManager;

    // Scratch
    private StringBuilder spacedScratchStringBuilder;
    private StringBuilder tokenScratchStringBuilder;
    private float[] shareScratch;
    private int tagEnd;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.spacedScratchStringBuilder = new StringBuilder();
        this.tokenScratchStringBuilder = new StringBuilder();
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

    void hear(DialogueExchangeInstance dialogueExchangeInstance) {

        read(dialogueExchangeInstance);

        float[] shares =
                weigh(dialogueExchangeInstance.getHeardFeatures(), dialogueExchangeInstance.getHeardFeatureCount());
        int likeliest = DialogueMathUtility.findHighest(shares, shares.length);
        boolean sure = dialogueExchangeInstance.getKnownWordCount() > 0
                && shares[likeliest] >= DialogueSetting.DIALOGUE_CONFIDENCE_MIN;

        short graveIntentID = findGraveIntentID(dialogueExchangeInstance.getHeard());

        if (graveIntentID != EngineSetting.REGISTRY_RESERVED_ID)
            dialogueExchangeInstance.setUnderstanding(graveIntentID, 1f);
        else if (isSensed(dialogueExchangeInstance, likeliest, shares[likeliest]))
            dialogueExchangeInstance.setUnderstanding(
                    dialogueExchangeInstance.getSensedIntentID(), dialogueExchangeInstance.getSensedShare());
        else
            dialogueExchangeInstance.setUnderstanding(
                    sure ? (short) likeliest : intentManager.getConfusedIntentID(),
                    shares[likeliest]);

        if (intentManager.getIntentHandleFromIntentID(dialogueExchangeInstance.getIntentID()).isNaming()
                && !readGiven(dialogueExchangeInstance))
            dialogueExchangeInstance.setUnderstanding(intentManager.getConfusedIntentID(), shares[likeliest]);
    }

    private short findGraveIntentID(CharSequence heard) {

        short[] graveIntentIDs = intentManager.getGraveIntentIDs();

        spacedScratchStringBuilder.setLength(0);
        spacedScratchStringBuilder.append(' ');

        for (int start = DialogueTextUtility.findWordStart(heard, 0); start < heard.length();) {

            int end = DialogueTextUtility.findWordEnd(heard, start);

            for (int i = start; i < end; i++)
                if (Character.isLetterOrDigit(heard.charAt(i)))
                    spacedScratchStringBuilder.append(Character.toLowerCase(heard.charAt(i)));

            spacedScratchStringBuilder.append(' ');
            start = DialogueTextUtility.findWordStart(heard, end);
        }

        for (int i = 0; i < graveIntentIDs.length; i++)
            if (holdsSign(intentManager.getIntentHandleFromIntentID(graveIntentIDs[i]).getSigns()))
                return graveIntentIDs[i];

        return EngineSetting.REGISTRY_RESERVED_ID;
    }

    private boolean holdsSign(String[] signs) {

        for (int i = 0; i < signs.length; i++) {

            int found = spacedScratchStringBuilder.indexOf(signs[i]);

            while (found > 0) {

                if (spacedScratchStringBuilder.charAt(found - 1) == ' '
                        && spacedScratchStringBuilder.charAt(found + signs[i].length()) == ' ')
                    return true;

                found = spacedScratchStringBuilder.indexOf(signs[i], found + 1);
            }
        }

        return false;
    }

    private boolean isSensed(DialogueExchangeInstance dialogueExchangeInstance, int likeliest, float likeliestShare) {
        return dialogueExchangeInstance.getSensedIntentID() != EngineSetting.REGISTRY_RESERVED_ID
                && !isGrave(likeliest, likeliestShare)
                && (likeliestShare < DialogueSetting.DIALOGUE_UNPLACED_SHARE
                        || dialogueExchangeInstance.getSensedIntentID() != intentManager.getConfusedIntentID())
                && (likeliestShare < DialogueSetting.DIALOGUE_OVERRULE_SHARE
                        || dialogueExchangeInstance.getSensedShare() > DialogueSetting.DIALOGUE_OVERRULED_SHARE_MAX);
    }

    private boolean isGrave(int likeliest, float likeliestShare) {
        return likeliestShare >= DialogueSetting.DIALOGUE_GRAVE_SHARE_MIN
                && intentManager.getIntentHandleFromIntentID((short) likeliest).isGrave();
    }

    private boolean readGiven(DialogueExchangeInstance dialogueExchangeInstance) {

        CharSequence heard = dialogueExchangeInstance.getHeard();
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
                            && wordManager.carriesTag(wordID, DialogueSetting.DIALOGUE_TAG_NAME))) {
                nameStart = start;
                nameEnd = end;
            } else if (joined && wordID != EngineSetting.INDEX_NOT_FOUND
                    && wordManager.carriesTag(wordID, DialogueSetting.DIALOGUE_TAG_NOUN)) {
                wordStart = start;
                wordEnd = end;
            }

            joined |= wordID != EngineSetting.INDEX_NOT_FOUND
                    && wordID != EngineSetting.REGISTRY_RESERVED_ID
                    && wordManager.carriesTag(wordID, DialogueSetting.DIALOGUE_TAG_FUNCTION);

            start = DialogueTextUtility.findWordStart(heard, end);
        }

        if (nameStart == EngineSetting.INDEX_NOT_FOUND) {
            nameStart = wordStart;
            nameEnd = wordEnd;
        }

        if (nameStart == EngineSetting.INDEX_NOT_FOUND)
            return false;

        StringBuilder givenStringBuilder = dialogueExchangeInstance.getGiven();

        givenStringBuilder.append(Character.toUpperCase(heard.charAt(nameStart)));

        for (int i = nameStart + 1; i < nameEnd; i++)
            givenStringBuilder.append(Character.toLowerCase(heard.charAt(i)));

        return true;
    }

    void sense(DialogueExchangeInstance dialogueExchangeInstance, short intentID, short topicID) {

        dialogueExchangeInstance.getHeard().setLength(0);
        dialogueExchangeInstance.setUnderstanding(intentID, 1f);

        if (topicID != EngineSetting.REGISTRY_RESERVED_ID)
            dialogueExchangeInstance.setTopic(topicID, topicManager.getTopicHandleFromTopicID(topicID).getWordIDs()[0]);
    }

    // Read \\

    void read(DialogueExchangeInstance dialogueExchangeInstance) {

        CharSequence heard = dialogueExchangeInstance.getHeard();
        float toneTotal = 0f;
        int tonedCount = 0;
        int previousSeed = 0;
        int wordIndex = 0;

        dialogueExchangeInstance.addHeardFeature(DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_BIAS, 0));

        for (int start = DialogueTextUtility.findWordStart(heard, 0); start < heard.length();) {

            int end = DialogueTextUtility.findWordEnd(heard, start);
            int tagID = readTag(heard, start);
            String token = toToken(heard, start, end);
            int wordID = wordManager.findWordID(token);
            int seed = DialogueFeatureUtility.hashName(token);

            if (tagID != EngineSetting.INDEX_NOT_FOUND) {
                seed = wordManager.getTagSeed(tagID);
                end = tagEnd;
                raiseTag(dialogueExchangeInstance, seed);
            } else if (wordID != EngineSetting.REGISTRY_RESERVED_ID) {

                WordHandle wordHandle = wordManager.getWordHandleFromWordID(wordID);

                seed = wordHandle.getSeed();
                raiseWord(dialogueExchangeInstance, wordHandle);

                if (wordHandle.getTone() != 0f) {
                    toneTotal += wordHandle.getTone();
                    tonedCount++;
                }
            } else
                dialogueExchangeInstance
                        .addHeardFeature(DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_UNKNOWN, seed));

            dialogueExchangeInstance.addHeardFeature(wordIndex == 0
                    ? DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_FIRST, seed)
                    : DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_PAIR, previousSeed, seed));

            previousSeed = seed;
            wordIndex++;
            start = DialogueTextUtility.findWordStart(heard, end);
        }

        raiseMarks(dialogueExchangeInstance, heard);
        dialogueExchangeInstance.setTone(tonedCount > 0 ? toneTotal / tonedCount : 0f);
        dialogueExchangeInstance.addHeardFeature(
                DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_TONE, dialogueExchangeInstance.getToneBand()));
    }

    private String toToken(CharSequence heard, int start, int end) {

        tokenScratchStringBuilder.setLength(0);

        for (int i = start; i < end; i++)
            tokenScratchStringBuilder.append(Character.toLowerCase(heard.charAt(i)));

        return tokenScratchStringBuilder.toString();
    }

    private int readTag(CharSequence heard, int start) {

        if (start == 0 || heard.charAt(start - 1) != DialogueSetting.DIALOGUE_HEARD_TAG_OPEN)
            return EngineSetting.INDEX_NOT_FOUND;

        int close = start;

        while (close < heard.length() && heard.charAt(close) != DialogueSetting.DIALOGUE_HEARD_TAG_CLOSE)
            close++;

        if (close == heard.length())
            return EngineSetting.INDEX_NOT_FOUND;

        String tagName = toToken(heard, start, close);

        if (!wordManager.hasTag(tagName))
            return EngineSetting.INDEX_NOT_FOUND;

        this.tagEnd = close + 1;

        return wordManager.getTagIDFromTagName(tagName);
    }

    private void raiseTag(DialogueExchangeInstance dialogueExchangeInstance, int tagSeed) {

        dialogueExchangeInstance.countKnownWord();
        dialogueExchangeInstance.addHeardFeature(
                DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_TAG, tagSeed));
    }

    private void raiseWord(DialogueExchangeInstance dialogueExchangeInstance, WordHandle wordHandle) {

        int[] tagIDs = wordHandle.getTagIDs();

        dialogueExchangeInstance.countKnownWord();
        dialogueExchangeInstance.addHeardFeature(
                DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_WORD, wordHandle.getSeed()));

        for (int i = 0; i < tagIDs.length; i++)
            dialogueExchangeInstance.addHeardFeature(
                    DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_TAG, wordManager.getTagSeed(tagIDs[i])));

        if (dialogueExchangeInstance.getTopicID() != EngineSetting.REGISTRY_RESERVED_ID)
            return;

        short topicID = topicManager.getTopicIDFromWordID(wordHandle.getWordID());

        if (topicID != EngineSetting.REGISTRY_RESERVED_ID)
            dialogueExchangeInstance.setTopic(topicID, wordHandle.getWordID());
    }

    private void raiseMarks(DialogueExchangeInstance dialogueExchangeInstance, CharSequence heard) {
        for (int i = 0; i < DialogueSetting.DIALOGUE_SENTENCE_MARKS.length(); i++) {

            char mark = DialogueSetting.DIALOGUE_SENTENCE_MARKS.charAt(i);

            if (contains(heard, mark))
                dialogueExchangeInstance
                        .addHeardFeature(DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_MARK, mark));
        }
    }

    private boolean contains(CharSequence text, char character) {

        for (int i = 0; i < text.length(); i++)
            if (text.charAt(i) == character)
                return true;

        return false;
    }

    // Weigh \\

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

    float toScale(int featureCount) {
        return 1f / (float) Math.sqrt(Math.max(1, featureCount));
    }
}

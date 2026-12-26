package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueLineStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueProfileStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueTopicState;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.dialogue.DialogueWeightStruct;
import application.bootstrap.dialoguepipeline.phrasemanager.PhraseManager;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.util.DialogueMathUtility;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.dialoguepipeline.word.WordHandle;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class DialogueWordingBranch extends BranchPackage {

    /*
     * Puts a chosen reply into words, for DialogueManager. A reply is worded several times over, and each wording is
     * built from the top down: one of the reply's lines the being may say is drawn, then every phrase it calls for is
     * drawn the same way, every dictionary draw is filled by a word carrying its tags that the being may say, and every
     * value is taken from the talk. Lines and words are drawn by their weight times what the wording model has learned
     * of them, so wording that was judged badly is built less often. Each finished wording is polished and scored by
     * the model on the lines it used, the words it drew and every pair of neighbouring words it ended up with; a
     * wording that repeats what was said last is marked down, and one is drawn by those scores. raiseFeatures() names a
     * wording to the model the same way for LearnBranch, from a lesson's record of it. nickname() words what a being
     * calls another from the nickname phrase: one of its lines the being may say and every word it draws, each drawn by
     * a seed the two beings share rather than by the talk's rolls, so the name holds for as long as the being's regard
     * and bond leave the same lines open.
     */

    // Internal
    private DialogueManager dialogueManager;
    private ReplyManager replyManager;
    private PhraseManager phraseManager;
    private TopicManager topicManager;
    private WordManager wordManager;

    // Candidates
    private StringBuilder[] candidateTexts;
    private IntArrayList[] candidateLineKeys;
    private IntArrayList[] candidateWordIDs;
    private float[] candidateShares;

    // Scratch
    private IntArrayList choiceScratch;
    private FloatArrayList weightScratch;
    private IntArrayList seedScratch;
    private int[] featureScratch;

    // Internal \\

    @Override
    protected void create() {

        // Candidates
        this.candidateTexts = new StringBuilder[DialogueSetting.DIALOGUE_WORDING_CANDIDATES];
        this.candidateLineKeys = new IntArrayList[DialogueSetting.DIALOGUE_WORDING_CANDIDATES];
        this.candidateWordIDs = new IntArrayList[DialogueSetting.DIALOGUE_WORDING_CANDIDATES];
        this.candidateShares = new float[DialogueSetting.DIALOGUE_WORDING_CANDIDATES];

        for (int i = 0; i < DialogueSetting.DIALOGUE_WORDING_CANDIDATES; i++) {
            candidateTexts[i] = new StringBuilder();
            candidateLineKeys[i] = new IntArrayList();
            candidateWordIDs[i] = new IntArrayList();
        }

        // Scratch
        this.choiceScratch = new IntArrayList();
        this.weightScratch = new FloatArrayList();
        this.seedScratch = new IntArrayList();
        this.featureScratch = new int[DialogueSetting.DIALOGUE_WORDING_FEATURE_CAPACITY];
    }

    @Override
    protected void get() {

        // Internal
        this.dialogueManager = get(DialogueManager.class);
        this.replyManager = get(ReplyManager.class);
        this.phraseManager = get(PhraseManager.class);
        this.topicManager = get(TopicManager.class);
        this.wordManager = get(WordManager.class);
    }

    // Word \\

    void word(DialogueExchangeInstance dialogueExchangeInstance) {

        StringBuilder saidStringBuilder = dialogueExchangeInstance.getSaid();

        saidStringBuilder.setLength(0);

        if (!dialogueExchangeInstance.hasReply())
            return;

        DialogueLineStruct[] lines =
                replyManager.getReplyHandleFromReplyID(dialogueExchangeInstance.getReplyID()).getLines();

        for (int i = 0; i < DialogueSetting.DIALOGUE_WORDING_CANDIDATES; i++)
            candidateShares[i] = compose(dialogueExchangeInstance, lines, i);

        DialogueMathUtility.softmax(
                candidateShares, DialogueSetting.DIALOGUE_WORDING_CANDIDATES,
                DialogueSetting.DIALOGUE_WORDING_TEMPERATURE);

        int chosen = DialogueMathUtility.pick(
                candidateShares, DialogueSetting.DIALOGUE_WORDING_CANDIDATES, dialogueExchangeInstance.roll());

        saidStringBuilder.append(candidateTexts[chosen]);
        dialogueExchangeInstance.getLineKeys().addAll(candidateLineKeys[chosen]);
        dialogueExchangeInstance.getWordIDs().addAll(candidateWordIDs[chosen]);
        dialogueExchangeInstance.setSaidHash(DialogueFeatureUtility.hashName(saidStringBuilder));
    }

    private float compose(
            DialogueExchangeInstance dialogueExchangeInstance,
            DialogueLineStruct[] lines,
            int candidate) {

        StringBuilder textStringBuilder = candidateTexts[candidate];

        textStringBuilder.setLength(0);
        candidateLineKeys[candidate].clear();
        candidateWordIDs[candidate].clear();
        seedScratch.clear();

        expand(dialogueExchangeInstance, lines, candidate, 0);
        DialogueTextUtility.polish(textStringBuilder);

        for (int i = 0; i < candidateWordIDs[candidate].size(); i++)
            seedScratch.add(wordManager.getWordHandleFromWordID(candidateWordIDs[candidate].getInt(i)).getSeed());

        int featureCount = raiseFeatures(
                candidateLineKeys[candidate],
                seedScratch,
                textStringBuilder,
                dialogueManager.resolveMoodSeed(dialogueExchangeInstance.getDecided().getDominantMoodID()),
                dialogueExchangeInstance.getDecided().getAffinityBand(),
                replyManager.getReplyHandleFromReplyID(dialogueExchangeInstance.getReplyID()).getSeed(),
                featureScratch);
        float score = dialogueManager.getWordingWeights().score(featureScratch, featureCount, 0)
                * toScale(featureCount);

        return DialogueFeatureUtility.hashName(textStringBuilder) == dialogueExchangeInstance.getSaidHash()
                ? score - DialogueSetting.DIALOGUE_REPEAT_PENALTY
                : score;
    }

    // Expand \\

    private void expand(
            DialogueExchangeInstance dialogueExchangeInstance,
            DialogueLineStruct[] lines,
            int candidate,
            int depth) {

        DialogueLineStruct dialogueLineStruct = drawLine(dialogueExchangeInstance, lines);

        if (dialogueLineStruct == null)
            return;

        StringBuilder textStringBuilder = candidateTexts[candidate];

        candidateLineKeys[candidate].add(dialogueLineStruct.getKey());

        for (int i = 0; i < dialogueLineStruct.getSegmentCount(); i++)
            switch (dialogueLineStruct.getKind(i)) {
                case LITERAL -> textStringBuilder.append(dialogueLineStruct.getText(i));
                case PHRASE -> expandDeeper(
                        dialogueExchangeInstance,
                        phraseManager.getPhraseHandleFromPhraseID((short) dialogueLineStruct.getReference(i))
                        .getLines(),
                        candidate,
                        depth);
                case TOPIC -> expandDeeper(
                        dialogueExchangeInstance,
                        topicManager.getTopicHandleFromTopicID(dialogueExchangeInstance.getTopicID()).getLines(),
                        candidate,
                        depth);
                case WORD -> appendWord(dialogueExchangeInstance, dialogueLineStruct.getTagIDs(i), candidate);
                case VALUE -> appendValue(
                        dialogueExchangeInstance, dialogueExchangeInstance.getDecided(),
                        DialogueValue.VALUES[dialogueLineStruct.getReference(i)], textStringBuilder);
            }
    }

    private void expandDeeper(
            DialogueExchangeInstance dialogueExchangeInstance,
            DialogueLineStruct[] lines,
            int candidate,
            int depth) {
        if (depth < DialogueSetting.DIALOGUE_EXPANSION_DEPTH_MAX)
            expand(dialogueExchangeInstance, lines, candidate, depth + 1);
    }

    private DialogueLineStruct drawLine(DialogueExchangeInstance dialogueExchangeInstance, DialogueLineStruct[] lines) {

        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getDecided();
        DialogueWeightStruct dialogueWeightStruct = dialogueManager.getWordingWeights();
        int moodSeed = dialogueManager.resolveMoodSeed(dialogueProfileStruct.getDominantMoodID());
        int band = dialogueProfileStruct.getAffinityBand();

        choiceScratch.clear();
        weightScratch.clear();

        for (int i = 0; i < lines.length; i++) {

            if (!lines[i].matches(dialogueProfileStruct, dialogueExchangeInstance.getTopicState()))
                continue;

            int key = lines[i].getKey();
            float learned =
                    dialogueWeightStruct.score(DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_LINE, key), 0)
                    + dialogueWeightStruct
                            .score(DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_LINE, key, moodSeed), 0)
                    + dialogueWeightStruct
                            .score(DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_LINE, key, band), 0);

            choiceScratch.add(i);
            weightScratch.add(lines[i].getWeight() * (float) Math.exp(learned));
        }

        return choiceScratch.isEmpty() ? null : lines[choiceScratch.getInt(drawChoice(dialogueExchangeInstance))];
    }

    private void appendWord(DialogueExchangeInstance dialogueExchangeInstance, int[] tagIDs, int candidate) {

        IntArrayList wordIDs = wordManager.getWordIDsFromTagID(tagIDs[0]);
        DialogueWeightStruct dialogueWeightStruct = dialogueManager.getWordingWeights();

        choiceScratch.clear();
        weightScratch.clear();

        for (int i = 0; i < wordIDs.size(); i++) {

            WordHandle wordHandle = wordManager.getWordHandleFromWordID(wordIDs.getInt(i));

            if (!carriesTags(wordHandle, tagIDs)
                    || !wordHandle.getCondition()
                            .matches(dialogueExchangeInstance.getDecided(), dialogueExchangeInstance.getTopicState()))
                continue;

            choiceScratch.add(wordIDs.getInt(i));
            weightScratch.add((float) Math.exp(dialogueWeightStruct.score(
                    DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_DRAW, wordHandle.getSeed()), 0)));
        }

        if (choiceScratch.isEmpty())
            return;

        int wordID = choiceScratch.getInt(drawChoice(dialogueExchangeInstance));

        candidateWordIDs[candidate].add(wordID);
        candidateTexts[candidate].append(wordManager.getWordHandleFromWordID(wordID).getWordName());
    }

    private boolean carriesTags(WordHandle wordHandle, int[] tagIDs) {

        int[] carried = wordHandle.getTagIDs();

        for (int i = 1; i < tagIDs.length; i++) {

            boolean found = false;

            for (int j = 0; j < carried.length && !found; j++)
                found = carried[j] == tagIDs[i];

            if (!found)
                return false;
        }

        return true;
    }

    private int drawChoice(DialogueExchangeInstance dialogueExchangeInstance) {
        return drawChoice(dialogueExchangeInstance.roll());
    }

    private int drawChoice(float draw) {

        float total = 0f;

        for (int i = 0; i < weightScratch.size(); i++)
            total += weightScratch.getFloat(i);

        float roll = draw * total;

        for (int i = 0; i < weightScratch.size() - 1; i++) {

            roll -= weightScratch.getFloat(i);

            if (roll < 0f)
                return i;
        }

        return weightScratch.size() - 1;
    }

    void appendValue(
            DialogueExchangeInstance dialogueExchangeInstance,
            DialogueProfileStruct dialogueProfileStruct,
            DialogueValue value,
            StringBuilder textStringBuilder) {
        switch (value) {
            case SUBJECT ->
                    textStringBuilder
                    .append(wordManager.getWordHandleFromWordID(dialogueExchangeInstance.getSubjectWordID())
                    .getWordName());
            case GIVEN -> {
                if (dialogueExchangeInstance.hasGiven())
                    textStringBuilder.append(dialogueExchangeInstance.getGiven());
                else
                    DialogueTextUtility.appendCapitalised(textStringBuilder, dialogueProfileStruct.getSpeakerName());
            }
            case PLAYER, NAME, TITLE -> appendBeingValue(dialogueProfileStruct, value, textStringBuilder);
            default -> textStringBuilder.append(dialogueExchangeInstance.getMatters().getWords(value));
        }
    }

    private void appendBeingValue(
            DialogueProfileStruct dialogueProfileStruct,
            DialogueValue value,
            StringBuilder textStringBuilder) {
        switch (value) {
            case PLAYER ->
                    DialogueTextUtility.appendCapitalised(textStringBuilder, dialogueProfileStruct.getSpeakerName());
            case NAME -> DialogueTextUtility.appendCapitalised(textStringBuilder, dialogueProfileStruct.getName());
            case TITLE -> textStringBuilder.append(dialogueProfileStruct.getTitle());
            default -> {
            }
        }
    }

    // Nickname \\

    boolean nickname(DialogueProfileStruct dialogueProfileStruct, long seed, StringBuilder textStringBuilder) {

        if (!phraseManager.hasPhrase(DialogueSetting.DIALOGUE_PHRASE_NICKNAME))
            return false;

        DialogueLineStruct[] lines = phraseManager.getPhraseHandleFromPhraseName(
                DialogueSetting.DIALOGUE_PHRASE_NICKNAME).getLines();

        choiceScratch.clear();
        weightScratch.clear();

        for (int i = 0; i < lines.length; i++)
            if (lines[i].matches(dialogueProfileStruct, DialogueTopicState.NONE)) {
                choiceScratch.add(i);
                weightScratch.add(lines[i].getWeight());
            }

        if (choiceScratch.isEmpty())
            return false;

        DialogueLineStruct dialogueLineStruct = lines[choiceScratch.getInt(drawChoice(BiomeFieldUtility.hash01(seed)))];

        for (int i = 0; i < dialogueLineStruct.getSegmentCount(); i++)
            switch (dialogueLineStruct.getKind(i)) {
                case LITERAL -> textStringBuilder.append(dialogueLineStruct.getText(i));
                case WORD ->
                        appendSteadyWord(dialogueProfileStruct, dialogueLineStruct.getTagIDs(i), seed + 1 + i,
                        textStringBuilder);
                case VALUE ->
                        appendBeingValue(dialogueProfileStruct,
                        DialogueValue.VALUES[dialogueLineStruct.getReference(i)], textStringBuilder);
                default -> {
                }
            }

        DialogueTextUtility.tidy(textStringBuilder);

        return textStringBuilder.length() > 0;
    }

    private void appendSteadyWord(
            DialogueProfileStruct dialogueProfileStruct,
            int[] tagIDs,
            long seed,
            StringBuilder textStringBuilder) {

        IntArrayList wordIDs = wordManager.getWordIDsFromTagID(tagIDs[0]);

        choiceScratch.clear();

        for (int i = 0; i < wordIDs.size(); i++) {

            WordHandle wordHandle = wordManager.getWordHandleFromWordID(wordIDs.getInt(i));

            if (carriesTags(wordHandle, tagIDs)
                    && wordHandle.getCondition().matches(dialogueProfileStruct, DialogueTopicState.NONE))
                choiceScratch.add(wordIDs.getInt(i));
        }

        if (choiceScratch.isEmpty())
            return;

        textStringBuilder.append(wordManager.getWordHandleFromWordID(choiceScratch.getInt(Math.min(
                choiceScratch.size() - 1,
                (int) (BiomeFieldUtility.hash01(seed) * choiceScratch.size())))).getWordName());
    }

    // Features \\

    int raiseFeatures(
            IntArrayList lineKeys,
            IntArrayList wordSeeds,
            CharSequence text,
            int moodSeed,
            int affinityBand,
            int replySeed,
            int[] features) {

        int count = 0;

        for (int i =
                0; i < lineKeys.size()
                && count + DialogueSetting.DIALOGUE_WORDING_LINE_FEATURES <= features.length; i++) {

            int key = lineKeys.getInt(i);

            features[count++] = DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_LINE, key);
            features[count++] = DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_LINE, key, moodSeed);
            features[count++] = DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_LINE, key, affinityBand);
        }

        for (int i =
                0; i < wordSeeds.size()
                && count + DialogueSetting.DIALOGUE_WORDING_DRAW_FEATURES <= features.length; i++) {

            int seed = wordSeeds.getInt(i);

            features[count++] = DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_DRAW, seed);
            features[count++] = DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_DRAW, seed, replySeed);
        }

        int previous = 0;
        int start = DialogueTextUtility.findWordStart(text, 0);

        while (start < text.length() && count < features.length) {

            int end = DialogueTextUtility.findWordEnd(text, start);
            int hash = DialogueTextUtility.hashWord(text, start, end);

            features[count++] = DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_BIGRAM, previous, hash);
            previous = hash;
            start = DialogueTextUtility.findWordStart(text, end);
        }

        return count;
    }

    float toScale(int featureCount) {
        return 1f / (float) Math.sqrt(Math.max(1, featureCount));
    }
}

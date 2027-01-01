package application.bootstrap.dialoguepipeline.dialoguemanager;

import java.util.Arrays;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueProfileStruct;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.lesson.LessonStruct;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.trait.TraitHandle;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.util.DialogueArpgUtility;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

class DialogueLearnBranch extends BranchPackage {

    /*
     * Teaches the three dialogue models, for DialogueManager. train() builds them from nothing, the same way on every
     * machine: the understanding model learns every intent's examples and every lesson that says what a sentence meant,
     * passed over a fixed number of times in a fixed shuffle, and the response and wording models are then taught every
     * lesson in the order it was recorded. learn() teaches one new lesson at once, so a verdict shows in the very next
     * turn. record() turns a judged exchange into the lesson both read. A lesson is replayed through the same reading,
     * weighing and feature code a live turn runs, on the being as the lesson recorded it, and any name it holds that
     * the content has since lost is passed over. The understanding model moves toward the true intent by its error on
     * each example; the response model moves the chosen reply's share up or down by the verdict, or straight toward the
     * better reply when one was named; the wording model raises or lowers every feature of the wording that was judged.
     */

    // Internal
    private DialogueManager dialogueManager;
    private DialogueUnderstandBranch dialogueUnderstandBranch;
    private DialogueRespondBranch dialogueRespondBranch;
    private DialogueWordingBranch dialogueWordingBranch;
    private IntentManager intentManager;
    private ReplyManager replyManager;
    private TraitManager traitManager;
    private MoodManager moodManager;
    private RelationManager relationManager;
    private ProfessionManager professionManager;
    private WordManager wordManager;
    private TopicManager topicManager;

    // Scratch
    private DialogueExchangeInstance lessonDialogueExchangeInstance;
    private float[] amountScratch;
    private IntArrayList keyScratch;
    private IntArrayList seedScratch;
    private int[] featureScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.keyScratch = new IntArrayList();
        this.seedScratch = new IntArrayList();
        this.featureScratch = new int[DialogueSetting.DIALOGUE_WORDING_FEATURE_CAPACITY];
    }

    @Override
    protected void get() {

        // Internal
        this.dialogueManager = get(DialogueManager.class);
        this.dialogueUnderstandBranch = get(DialogueUnderstandBranch.class);
        this.dialogueRespondBranch = get(DialogueRespondBranch.class);
        this.dialogueWordingBranch = get(DialogueWordingBranch.class);
        this.intentManager = get(IntentManager.class);
        this.replyManager = get(ReplyManager.class);
        this.traitManager = get(TraitManager.class);
        this.moodManager = get(MoodManager.class);
        this.relationManager = get(RelationManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.wordManager = get(WordManager.class);
        this.topicManager = get(TopicManager.class);
    }

    @Override
    protected void awake() {

        // Scratch
        this.lessonDialogueExchangeInstance = dialogueManager.createExchange();
        this.amountScratch = new float[intentManager.getIntentIDCount()];

        train();
    }

    // Train \\

    void train() {

        ObjectArrayList<LessonStruct> lessons = dialogueManager.getLessons();

        dialogueManager.getUnderstandingWeights().clear();
        dialogueManager.getResponseWeights().clear();
        dialogueManager.getWordingWeights().clear();

        trainUnderstanding(lessons);

        for (int i = 0; i < lessons.size(); i++) {
            restore(lessons.get(i));
            teachResponse(lessons.get(i));
            teachWording(lessons.get(i));
        }
    }

    private void trainUnderstanding(ObjectArrayList<LessonStruct> lessons) {

        ObjectArrayList<int[]> examples = new ObjectArrayList<>();
        ShortArrayList labels = new ShortArrayList();

        for (short intentID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                intentID < intentManager.getIntentIDCount(); intentID++) {

            String[] sentences = intentManager.getIntentHandleFromIntentID(intentID).getExamples();

            for (int i = 0; i < sentences.length; i++)
                addExample(examples, labels, sentences[i], intentID);
        }

        for (int i = 0; i < lessons.size(); i++)
            if (teachesUnderstanding(lessons.get(i)))
                addExample(
                        examples, labels, lessons.get(i).getHeard(),
                        intentManager.getIntentIDFromIntentName(lessons.get(i).getIntentName()));

        int[] order = new int[examples.size()];

        for (int i = 0; i < order.length; i++)
            order[i] = i;

        lessonDialogueExchangeInstance.begin(DialogueSetting.DIALOGUE_ROLL_SEED);

        for (int pass = 0; pass < DialogueSetting.DIALOGUE_UNDERSTANDING_PASSES; pass++) {

            shuffle(order);

            for (int i = 0; i < order.length; i++) {
                int[] features = examples.get(order[i]);

                stepUnderstanding(features, features.length, labels.getShort(order[i]));
            }
        }
    }

    private void addExample(ObjectArrayList<int[]> examples, ShortArrayList labels, String sentence, short intentID) {

        read(sentence);
        examples
                .add(Arrays
                .copyOf(lessonDialogueExchangeInstance.getHeardFeatures(),
                lessonDialogueExchangeInstance.getHeardFeatureCount()));
        labels.add(intentID);
    }

    private void shuffle(int[] order) {
        for (int i = order.length - 1; i > 0; i--) {

            int other = (int) (lessonDialogueExchangeInstance.roll() * (i + 1));
            int held = order[i];

            order[i] = order[other];
            order[other] = held;
        }
    }

    private boolean teachesUnderstanding(LessonStruct lessonStruct) {
        return lessonStruct.getUnderstanding() > 0f
                && intentManager.hasIntent(lessonStruct.getIntentName())
                && !lessonStruct.getIntentName().equals(DialogueSetting.DIALOGUE_INTENT_CONFUSED);
    }

    // Learn \\

    void learn(LessonStruct lessonStruct) {

        if (teachesUnderstanding(lessonStruct)) {

            short intentID = intentManager.getIntentIDFromIntentName(lessonStruct.getIntentName());

            read(lessonStruct.getHeard());

            for (int i = 0; i < DialogueSetting.DIALOGUE_UNDERSTANDING_STEPS; i++)
                stepUnderstanding(
                        lessonDialogueExchangeInstance.getHeardFeatures(),
                        lessonDialogueExchangeInstance.getHeardFeatureCount(), intentID);
        }

        restore(lessonStruct);
        teachResponse(lessonStruct);
        teachWording(lessonStruct);
    }

    // Understanding \\

    private void read(String sentence) {

        lessonDialogueExchangeInstance.beginTurn();
        lessonDialogueExchangeInstance.getHeard().setLength(0);
        lessonDialogueExchangeInstance.getHeard().append(sentence);
        dialogueUnderstandBranch.read(lessonDialogueExchangeInstance);
    }

    private void stepUnderstanding(int[] features, int featureCount, short intentID) {

        float[] shares = dialogueUnderstandBranch.weigh(features, featureCount);
        float rate = DialogueSetting.DIALOGUE_UNDERSTANDING_RATE * dialogueUnderstandBranch.toScale(featureCount);

        for (int i = 0; i < amountScratch.length; i++)
            amountScratch[i] = rate * ((i == intentID ? 1f : 0f) - shares[i]);

        dialogueManager.getUnderstandingWeights().shift(features, featureCount, amountScratch);
    }

    // Restore \\

    private void restore(LessonStruct lessonStruct) {

        DialogueProfileStruct dialogueProfileStruct = lessonDialogueExchangeInstance.getDecided();
        String[] traitNames = lessonStruct.getTraitNames();
        String[] moodNames = lessonStruct.getMoodNames();

        read(lessonStruct.getHeard());
        dialogueProfileStruct.clear();
        dialogueProfileStruct.setAffinity(lessonStruct.getAffinity());
        dialogueProfileStruct.setMorality(lessonStruct.getMorality());
        dialogueProfileStruct.setMatters(DialogueArpgUtility.readMatters(lessonStruct.getMatterNames()));

        for (int i = 0; i < traitNames.length; i++) {

            if (!traitManager.hasTrait(traitNames[i]))
                continue;

            TraitHandle traitHandle = traitManager.getTraitHandleFromTraitName(traitNames[i]);

            dialogueProfileStruct.addTrait(traitHandle.getTraitID(), traitHandle.isWordless());
        }

        for (int i = 0; i < moodNames.length; i++)
            if (moodManager.hasMood(moodNames[i]))
                dialogueProfileStruct
                        .setMoodLevel(moodManager.getMoodIDFromMoodName(moodNames[i]), lessonStruct.getMoodLevels()[i]);

        if (relationManager.hasRelation(lessonStruct.getRelationName()))
            dialogueProfileStruct
                    .setRelationID(relationManager.getRelationIDFromRelationName(lessonStruct.getRelationName()));

        if (professionManager.hasProfession(lessonStruct.getProfessionName()))
            dialogueProfileStruct
                    .setProfessionID(professionManager
                    .getProfessionIDFromProfessionName(lessonStruct.getProfessionName()));
    }

    // Response \\

    private void teachResponse(LessonStruct lessonStruct) {

        boolean corrected = replyManager.hasReply(lessonStruct.getBetterReplyName());

        if ((lessonStruct.getResponse() == 0f && !corrected) || !intentManager.hasIntent(lessonStruct.getIntentName()))
            return;

        lessonDialogueExchangeInstance
                .setUnderstanding(intentManager.getIntentIDFromIntentName(lessonStruct.getIntentName()), 1f);
        dialogueRespondBranch.weigh(lessonDialogueExchangeInstance);

        int better = corrected
                ? lessonDialogueExchangeInstance
                        .findCandidate(replyManager.getReplyIDFromReplyName(lessonStruct.getBetterReplyName()))
                : EngineSetting.INDEX_NOT_FOUND;
        int given = replyManager.hasReply(lessonStruct.getReplyName())
                ? lessonDialogueExchangeInstance
                        .findCandidate(replyManager.getReplyIDFromReplyName(lessonStruct.getReplyName()))
                : EngineSetting.INDEX_NOT_FOUND;
        int target = better != EngineSetting.INDEX_NOT_FOUND ? better : given;
        float worth = better != EngineSetting.INDEX_NOT_FOUND ? 1f : lessonStruct.getResponse();

        if (target == EngineSetting.INDEX_NOT_FOUND || worth == 0f)
            return;

        float rate = DialogueSetting.DIALOGUE_RESPONSE_RATE * worth
                * dialogueRespondBranch.toScale(lessonDialogueExchangeInstance.getResponseFeatureCount());

        for (int i = 0; i < lessonDialogueExchangeInstance.getCandidateCount(); i++)
            dialogueManager.getResponseWeights().shift(
                    lessonDialogueExchangeInstance.getResponseFeatures(),
                    lessonDialogueExchangeInstance.getResponseFeatureCount(),
                    lessonDialogueExchangeInstance.getCandidateIDs()[i],
                    rate * ((i == target ? 1f : 0f) - lessonDialogueExchangeInstance.getCandidateShares()[i]));
    }

    // Wording \\

    private void teachWording(LessonStruct lessonStruct) {

        if (lessonStruct.getWording() == 0f)
            return;

        DialogueProfileStruct dialogueProfileStruct = lessonDialogueExchangeInstance.getDecided();
        String[] wordNames = lessonStruct.getWordNames();

        keyScratch.clear();
        seedScratch.clear();
        keyScratch.addElements(0, lessonStruct.getLineKeys());

        for (int i = 0; i < wordNames.length; i++)
            seedScratch.add(DialogueFeatureUtility.hashName(wordNames[i]));

        int featureCount = dialogueWordingBranch.raiseFeatures(
                keyScratch,
                seedScratch,
                lessonStruct.getSaid(),
                dialogueManager.resolveMoodSeed(dialogueProfileStruct.getDominantMoodID()),
                dialogueProfileStruct.getAffinityBand(),
                DialogueFeatureUtility.hashName(lessonStruct.getReplyName()),
                featureScratch);

        dialogueManager.getWordingWeights().shift(
                featureScratch,
                featureCount,
                0,
                DialogueSetting.DIALOGUE_WORDING_RATE * lessonStruct.getWording()
                        * dialogueWordingBranch.toScale(featureCount));
    }

    // Record \\

    LessonStruct record(
            DialogueExchangeInstance dialogueExchangeInstance,
            String verdictName,
            float understanding,
            float response,
            float wording,
            short intentID,
            short betterReplyID) {

        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getDecided();
        String[] traitNames = new String[dialogueProfileStruct.getTraitCount()];
        ObjectArrayList<String> moodNames = new ObjectArrayList<>();
        IntArrayList wordIDs = dialogueExchangeInstance.getWordIDs();
        String[] wordNames = new String[wordIDs.size()];
        boolean worded = dialogueExchangeInstance.isWorded();

        for (int i = 0; i < traitNames.length; i++)
            traitNames[i] = traitManager.getTraitHandleFromTraitID(dialogueProfileStruct.getTraitID(i)).getTraitName();

        for (short moodID =
                EngineSetting.REGISTRY_RESERVED_ID + 1; moodID < dialogueProfileStruct.getMoodIDCount(); moodID++)
            if (dialogueProfileStruct.getMoodLevel(moodID) > 0f)
                moodNames.add(moodManager.getMoodHandleFromMoodID(moodID).getMoodName());

        float[] moodLevels = new float[moodNames.size()];

        for (int i = 0; i < moodLevels.length; i++)
            moodLevels[i] = dialogueProfileStruct.getMoodLevel(moodManager.getMoodIDFromMoodName(moodNames.get(i)));

        for (int i = 0; i < wordNames.length; i++)
            wordNames[i] = wordManager.getWordHandleFromWordID(wordIDs.getInt(i)).getWordName();

        return new LessonStruct(
                dialogueExchangeInstance.getTalkName(),
                dialogueExchangeInstance.getTurnCount(),
                dialogueExchangeInstance.getTopicID() == EngineSetting.REGISTRY_RESERVED_ID
                        ? DialogueSetting.DIALOGUE_TEXT_NONE
                        : topicManager.getTopicHandleFromTopicID(dialogueExchangeInstance.getTopicID()).getTopicName(),
                dialogueProfileStruct.getName(),
                dialogueExchangeInstance.getHeard().toString(),
                intentManager.getIntentHandleFromIntentID(intentID).getIntentName(),
                traitNames,
                moodNames.toArray(new String[0]),
                moodLevels,
                dialogueProfileStruct.getAffinity(),
                dialogueProfileStruct.getMorality(),
                dialogueProfileStruct.getRelationID() == EngineSetting.REGISTRY_RESERVED_ID
                        ? DialogueSetting.DIALOGUE_TEXT_NONE
                        : relationManager.getRelationHandleFromRelationID(dialogueProfileStruct.getRelationID())
                                .getRelationName(),
                dialogueProfileStruct.getProfessionID() == EngineSetting.REGISTRY_RESERVED_ID
                        ? DialogueSetting.DIALOGUE_TEXT_NONE
                        : professionManager.getProfessionHandleFromProfessionID(dialogueProfileStruct.getProfessionID())
                                .getProfessionName(),
                nameMatters(dialogueProfileStruct.getMatters()),
                dialogueExchangeInstance.hasReply()
                        ? replyManager.getReplyHandleFromReplyID(dialogueExchangeInstance.getReplyID()).getReplyName()
                        : DialogueSetting.DIALOGUE_TEXT_NONE,
                (worded ? dialogueExchangeInstance.getBuilt() : dialogueExchangeInstance.getSaid()).toString(),
                dialogueExchangeInstance.getLineKeys().toIntArray(),
                wordNames,
                worded ? dialogueExchangeInstance.getCard() : DialogueSetting.DIALOGUE_TEXT_NONE,
                dialogueExchangeInstance.getBrief(),
                worded ? dialogueExchangeInstance.getSaid().toString() : DialogueSetting.DIALOGUE_TEXT_NONE,
                verdictName,
                understanding,
                response,
                wording,
                betterReplyID == EngineSetting.REGISTRY_RESERVED_ID
                        ? DialogueSetting.DIALOGUE_TEXT_NONE
                        : replyManager.getReplyHandleFromReplyID(betterReplyID).getReplyName(),
                true);
    }

    private String[] nameMatters(long matters) {

        String[] matterNames = new String[Long.bitCount(matters)];
        int count = 0;

        for (int i = 0; i < DialogueMatter.VALUES.length; i++)
            if ((matters & DialogueMatter.VALUES[i].toMask()) != 0)
                matterNames[count++] = ArpgUtility.toEnumName(DialogueMatter.VALUES[i]);

        return matterNames;
    }
}

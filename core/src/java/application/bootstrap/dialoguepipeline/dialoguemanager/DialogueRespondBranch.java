package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueProfileStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueStandingStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueTopicState;
import application.bootstrap.dialoguepipeline.intent.IntentHandle;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.reply.ReplyHandle;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.trait.TraitHandle;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.util.DialogueMathUtility;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class DialogueRespondBranch extends BranchPackage {

    /*
     * Chooses what a being answers with, for DialogueManager. respond() first lets what was meant land: the intent
     * moves the being's regard for the speaker and its moods, more for harsher or kinder words and by as much as its
     * traits allow. The being as it then stands is what the choice is made on. When the speaker gave one of the answers
     * standing open in the talk, its reply is given and nothing is weighed. weigh() gathers the replies the intent can
     * be answered with that the being may give, falling back on the confused intent's when none is open and never one
     * barred on the turn unless every one is, raises a feature for everything about the being and the turn — alone and
     * paired with the intent — and gives each reply a share from what its leans say of the being plus what the response
     * model has learned. One reply is drawn by those shares, and it moves the being's regard and moods in turn.
     * LearnBranch calls weigh() on a lesson's being to teach the model, so a turn is weighed one way live and
     * relearned.
     */

    // Internal
    private DialogueManager dialogueManager;
    private IntentManager intentManager;
    private ReplyManager replyManager;
    private TopicManager topicManager;
    private TraitManager traitManager;
    private RelationManager relationManager;
    private ProfessionManager professionManager;
    private DialogueStandingBranch dialogueStandingBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.dialogueManager = get(DialogueManager.class);
        this.intentManager = get(IntentManager.class);
        this.replyManager = get(ReplyManager.class);
        this.topicManager = get(TopicManager.class);
        this.traitManager = get(TraitManager.class);
        this.relationManager = get(RelationManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.dialogueStandingBranch = get(DialogueStandingBranch.class);
    }

    // Respond \\

    void respond(DialogueExchangeInstance dialogueExchangeInstance) {

        IntentHandle intentHandle = intentManager.getIntentHandleFromIntentID(dialogueExchangeInstance.getIntentID());
        float tone = dialogueExchangeInstance.getTone();

        move(
                dialogueExchangeInstance,
                intentHandle.getAffinity() * (1f + Math.abs(tone)) + tone * DialogueSetting.DIALOGUE_TONE_AFFINITY,
                intentHandle.getMoodShifts());
        dialogueExchangeInstance.getDecided().copy(dialogueExchangeInstance.getProfile());

        DialogueStandingStruct dialogueStandingStruct = dialogueStandingBranch.find(dialogueExchangeInstance);

        if (dialogueStandingStruct != null) {
            dialogueExchangeInstance.giveStanding(dialogueStandingStruct);
            give(dialogueExchangeInstance, dialogueStandingStruct.getReplyID());
            return;
        }

        weigh(dialogueExchangeInstance);

        if (dialogueExchangeInstance.getCandidateCount() == 0)
            return;

        int chosen = DialogueMathUtility.pick(
                dialogueExchangeInstance.getCandidateShares(), dialogueExchangeInstance.getCandidateCount(),
                dialogueExchangeInstance.roll());

        give(dialogueExchangeInstance, dialogueExchangeInstance.getCandidateIDs()[chosen]);
    }

    void give(DialogueExchangeInstance dialogueExchangeInstance, short replyID) {

        ReplyHandle replyHandle = replyManager.getReplyHandleFromReplyID(replyID);

        dialogueExchangeInstance.setReply(replyHandle.getReplyID(), replyHandle.getAction());
        move(dialogueExchangeInstance, replyHandle.getAffinity(), replyHandle.getMoodShifts());
    }

    // Move \\

    private void move(
            DialogueExchangeInstance dialogueExchangeInstance,
            float affinity,
            ValueMapStruct moodShiftsValueMapStruct) {

        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getProfile();
        float scale = 1f;

        for (int i = 0; i < dialogueProfileStruct.getTraitCount(); i++) {

            TraitHandle traitHandle = traitManager.getTraitHandleFromTraitID(dialogueProfileStruct.getTraitID(i));

            scale *= affinity > 0f ? traitHandle.getAffinityGain() : traitHandle.getAffinityLoss();
        }

        dialogueExchangeInstance.addAffinityShift(dialogueProfileStruct.shiftAffinity(affinity * scale));

        for (int i = 0; i < moodShiftsValueMapStruct.size(); i++)
            dialogueProfileStruct.shiftMood(
                    moodShiftsValueMapStruct.getID(i),
                    moodShiftsValueMapStruct.getValue(i)
                    * (1f + resolveMoodLean(dialogueProfileStruct, moodShiftsValueMapStruct.getID(i))));
    }

    private float resolveMoodLean(DialogueProfileStruct dialogueProfileStruct, short moodID) {

        float lean = 0f;

        for (int i = 0; i < dialogueProfileStruct.getTraitCount(); i++)
            lean += traitManager.getTraitHandleFromTraitID(dialogueProfileStruct.getTraitID(i)).getMoodLeans()
                    .find(moodID, 0f);

        return lean;
    }

    // Weigh \\

    void weigh(DialogueExchangeInstance dialogueExchangeInstance) {

        resolveTopicState(dialogueExchangeInstance);
        gatherOpen(dialogueExchangeInstance);

        if (dialogueExchangeInstance.getCandidateCount() == 0 && dialogueExchangeInstance.hasBarred()) {
            dialogueExchangeInstance.unbarReplies();
            gatherOpen(dialogueExchangeInstance);
        }

        raiseFeatures(dialogueExchangeInstance);
        shareCandidates(dialogueExchangeInstance);
    }

    short drawTopic(DialogueExchangeInstance dialogueExchangeInstance) {

        int known = 0;

        for (short topicID = 1; topicID < topicManager.getTopicIDCount(); topicID++)
            if (isKnown(dialogueExchangeInstance, topicID))
                known++;

        int drawn = (int) (dialogueExchangeInstance.roll() * known);

        for (short topicID = 1; topicID < topicManager.getTopicIDCount(); topicID++)
            if (isKnown(dialogueExchangeInstance, topicID) && drawn-- == 0)
                return topicID;

        return EngineSetting.REGISTRY_RESERVED_ID;
    }

    private boolean isKnown(DialogueExchangeInstance dialogueExchangeInstance, short topicID) {
        return topicManager.getTopicHandleFromTopicID(topicID).getCondition()
                .permits(dialogueExchangeInstance.getProfile(), DialogueTopicState.KNOWN);
    }

    private void resolveTopicState(DialogueExchangeInstance dialogueExchangeInstance) {

        if (dialogueExchangeInstance.getTopicID() == EngineSetting.REGISTRY_RESERVED_ID) {
            dialogueExchangeInstance.setTopicState(DialogueTopicState.NONE);
            return;
        }

        boolean known = topicManager.getTopicHandleFromTopicID(dialogueExchangeInstance.getTopicID()).getCondition()
                .permits(dialogueExchangeInstance.getDecided(), DialogueTopicState.KNOWN);

        dialogueExchangeInstance.setTopicState(known ? DialogueTopicState.KNOWN : DialogueTopicState.UNKNOWN);
    }

    private void gatherOpen(DialogueExchangeInstance dialogueExchangeInstance) {

        gatherCandidates(dialogueExchangeInstance, dialogueExchangeInstance.getIntentID());

        if (dialogueExchangeInstance.getCandidateCount() == 0)
            gatherCandidates(dialogueExchangeInstance, intentManager.getConfusedIntentID());
    }

    private void gatherCandidates(DialogueExchangeInstance dialogueExchangeInstance, short intentID) {

        short[] replyIDs = intentManager.getIntentHandleFromIntentID(intentID).getReplyIDs();

        dialogueExchangeInstance.clearCandidates();

        for (int i = 0; i < replyIDs.length; i++)
            if (!dialogueExchangeInstance.isBarred(replyIDs[i])
                    && replyManager.getReplyHandleFromReplyID(replyIDs[i]).getCondition()
                            .permits(dialogueExchangeInstance.getDecided(), dialogueExchangeInstance.getTopicState()))
                dialogueExchangeInstance.addCandidate(replyIDs[i]);
    }

    private void raiseFeatures(DialogueExchangeInstance dialogueExchangeInstance) {

        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getDecided();
        int intentSeed = intentManager.getIntentHandleFromIntentID(dialogueExchangeInstance.getIntentID()).getSeed();
        short moodID = dialogueProfileStruct.getDominantMoodID();

        dialogueExchangeInstance.clearResponseFeatures();
        raise(dialogueExchangeInstance, intentSeed, DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_BIAS, 0));

        for (int i = 0; i < dialogueProfileStruct.getTraitCount(); i++)
            raise(dialogueExchangeInstance, intentSeed, DialogueFeatureUtility.mix(
                    DialogueSetting.DIALOGUE_SALT_TRAIT,
                    traitManager.getTraitHandleFromTraitID(dialogueProfileStruct.getTraitID(i)).getSeed()));

        raise(dialogueExchangeInstance, intentSeed, DialogueFeatureUtility.mix(
                DialogueSetting.DIALOGUE_SALT_MOOD, dialogueManager.resolveMoodSeed(moodID)));
        raise(dialogueExchangeInstance, intentSeed, DialogueFeatureUtility.mix(
                DialogueSetting.DIALOGUE_SALT_AFFINITY, dialogueProfileStruct.getAffinityBand()));
        raise(dialogueExchangeInstance, intentSeed, DialogueFeatureUtility.mix(
                DialogueSetting.DIALOGUE_SALT_MORALITY, dialogueProfileStruct.getMoralityBand()));
        raise(dialogueExchangeInstance, intentSeed, DialogueFeatureUtility.mix(
                DialogueSetting.DIALOGUE_SALT_RELATION, resolveRelationSeed(dialogueProfileStruct.getRelationID())));
        raise(dialogueExchangeInstance, intentSeed, DialogueFeatureUtility.mix(
                DialogueSetting.DIALOGUE_SALT_PROFESSION,
                resolveProfessionSeed(dialogueProfileStruct.getProfessionID())));
        raise(dialogueExchangeInstance, intentSeed, DialogueFeatureUtility.mix(
                DialogueSetting.DIALOGUE_SALT_TOPIC, dialogueExchangeInstance.getTopicState().ordinal()));
        raise(dialogueExchangeInstance, intentSeed, DialogueFeatureUtility.mix(
                DialogueSetting.DIALOGUE_SALT_TONE, dialogueExchangeInstance.getToneBand()));
    }

    private void raise(DialogueExchangeInstance dialogueExchangeInstance, int intentSeed, int feature) {

        dialogueExchangeInstance.addResponseFeature(feature);
        dialogueExchangeInstance.addResponseFeature(
                DialogueFeatureUtility.mix(DialogueSetting.DIALOGUE_SALT_INTENT, intentSeed, feature));
    }

    private int resolveRelationSeed(short relationID) {
        return relationID == EngineSetting.REGISTRY_RESERVED_ID
                ? 0
                : relationManager.getRelationHandleFromRelationID(relationID).getSeed();
    }

    private int resolveProfessionSeed(short professionID) {
        return professionID == EngineSetting.REGISTRY_RESERVED_ID
                ? 0
                : DialogueFeatureUtility.hashName(
                        professionManager.getProfessionHandleFromProfessionID(professionID).getProfessionName());
    }

    private void shareCandidates(DialogueExchangeInstance dialogueExchangeInstance) {

        short[] candidateIDs = dialogueExchangeInstance.getCandidateIDs();
        float[] shares = dialogueExchangeInstance.getCandidateShares();
        float scale = toScale(dialogueExchangeInstance.getResponseFeatureCount());

        for (int i = 0; i < dialogueExchangeInstance.getCandidateCount(); i++)
            shares[i] = replyManager.getReplyHandleFromReplyID(candidateIDs[i]).getLean()
                    .resolve(dialogueExchangeInstance.getDecided(), dialogueExchangeInstance.getTone())
                    + dialogueManager.getResponseWeights().score(
                            dialogueExchangeInstance.getResponseFeatures(),
                            dialogueExchangeInstance.getResponseFeatureCount(), candidateIDs[i])
                            * scale;

        if (dialogueExchangeInstance.getCandidateCount() > 0)
            DialogueMathUtility.softmax(
                    shares,
                    dialogueExchangeInstance.getCandidateCount(),
                    DialogueSetting.DIALOGUE_RESPONSE_TEMPERATURE);
    }

    float toScale(int featureCount) {
        return 1f / (float) Math.sqrt(Math.max(1, featureCount));
    }
}

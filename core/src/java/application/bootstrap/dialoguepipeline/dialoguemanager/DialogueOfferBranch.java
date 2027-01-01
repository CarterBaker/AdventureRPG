package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueOfferStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueProfileStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueStandingStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueTopicState;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.quickreply.QuickReplyLineStruct;
import application.bootstrap.dialoguepipeline.quickreplymanager.QuickReplyManager;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class DialogueOfferBranch extends BranchPackage {

    /*
     * Chooses the quick replies a talk offers its speaker, for DialogueManager. Every line the player's settings leave
     * on is weighed against the talk as it stands: before anything is said only a line for the opening is offered,
     * after a turn a line following the intent just meant or one for any turn, and a line naming topics only while the
     * talk is on one of them, never one naming the subject before a topic was raised, nor one naming the being before
     * it gave the speaker its name. The answers standing open in the talk come before every other line, in their own
     * order. The being must be one the line's condition permits — its regard, relation, nature, mood and trade — so a
     * beast is only offered lines written for beasts. A line is worth its weight, more for meeting the occasion and the
     * topic, and a little shuffled by the being's name and its last words, so the offer changes from being to being and
     * turn to turn; the best are kept, and their values of the talk are filled in as the wording fills a reply's.
     */

    // Internal
    private QuickReplyManager quickReplyManager;
    private DialogueWordingBranch dialogueWordingBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.quickReplyManager = get(QuickReplyManager.class);
        this.dialogueWordingBranch = get(DialogueWordingBranch.class);
    }

    // Offer \\

    void offer(DialogueExchangeInstance dialogueExchangeInstance, DialogueOfferStruct dialogueOfferStruct) {

        ObjectArrayList<QuickReplyLineStruct> lines = quickReplyManager.getLines();
        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getProfile();
        DialogueTopicState topicState = dialogueExchangeInstance.getTopicState();
        boolean named = (dialogueProfileStruct.getMatters() & DialogueMatter.NAMED.toMask()) != 0;
        int shuffle = DialogueFeatureUtility.mix(
                DialogueSetting.QUICK_REPLY_SALT,
                dialogueExchangeInstance.getSaidHash(),
                DialogueFeatureUtility.hashName(dialogueProfileStruct.getName()));

        dialogueOfferStruct.clear();
        considerStandings(dialogueExchangeInstance, lines.size(), dialogueOfferStruct);

        for (int i = 0; i < lines.size(); i++) {

            QuickReplyLineStruct quickReplyLineStruct = lines.get(i);

            if (!quickReplyLineStruct.isOn()
                    || (quickReplyLineStruct.isSubjectNamed() && topicState == DialogueTopicState.NONE)
                    || (quickReplyLineStruct.isBeingNamed() && !named)
                    || !quickReplyLineStruct.getCondition().permits(dialogueProfileStruct, topicState))
                continue;

            float fit = resolveFit(
                    quickReplyLineStruct, dialogueExchangeInstance.getIntentID(),
                    dialogueExchangeInstance.getTopicID());

            if (fit >= 0f)
                dialogueOfferStruct.consider(
                        i, fit + quickReplyLineStruct.getWeight()
                        + resolveShuffle(shuffle, quickReplyLineStruct.getSeed()));
        }

        for (int place = 0; place < dialogueOfferStruct.getCount(); place++)
            fill(resolveLine(dialogueExchangeInstance, lines, dialogueOfferStruct.getLineIndex(place)),
                    dialogueExchangeInstance, dialogueOfferStruct.getText(place));
    }

    private static void considerStandings(
            DialogueExchangeInstance dialogueExchangeInstance,
            int lineCount,
            DialogueOfferStruct dialogueOfferStruct) {

        ObjectArrayList<DialogueStandingStruct> standings = dialogueExchangeInstance.getStandings();

        for (int i = 0; i < standings.size(); i++)
            if (standings.get(i).isOffered())
                dialogueOfferStruct.consider(lineCount + i, DialogueSetting.QUICK_REPLY_STANDING_FIT - i);
    }

    private static String resolveLine(
            DialogueExchangeInstance dialogueExchangeInstance,
            ObjectArrayList<QuickReplyLineStruct> lines,
            int lineIndex) {
        return lineIndex < lines.size()
                ? lines.get(lineIndex).getText()
                : dialogueExchangeInstance.getStandings().get(lineIndex - lines.size()).getOffered();
    }

    private float resolveFit(QuickReplyLineStruct quickReplyLineStruct, short intentID, short topicID) {

        boolean opening = intentID == EngineSetting.REGISTRY_RESERVED_ID;
        short[] afterIntentIDs = quickReplyLineStruct.getAfterIntentIDs();
        short[] topicIDs = quickReplyLineStruct.getTopicIDs();
        boolean after = contains(afterIntentIDs, intentID);
        boolean onTopic = contains(topicIDs, topicID);

        if (opening ? !quickReplyLineStruct.isOpening()
                : !after && (afterIntentIDs.length > 0 || quickReplyLineStruct.isOpening()))
            return -1f;

        if (topicIDs.length > 0 && !onTopic)
            return -1f;

        return (opening || after ? DialogueSetting.QUICK_REPLY_OCCASION_FIT : 0f)
                + (onTopic ? DialogueSetting.QUICK_REPLY_TOPIC_FIT : 0f);
    }

    private float resolveShuffle(int shuffle, int seed) {
        return (DialogueFeatureUtility.mix(shuffle, seed) >>> DialogueSetting.QUICK_REPLY_SHUFFLE_SHIFT)
                * DialogueSetting.DIALOGUE_ROLL_SCALE * DialogueSetting.QUICK_REPLY_SHUFFLE;
    }

    private boolean contains(short[] ids, short id) {

        for (int i = 0; i < ids.length; i++)
            if (ids[i] == id)
                return true;

        return false;
    }

    // Words \\

    void fill(
            String text,
            DialogueExchangeInstance dialogueExchangeInstance,
            StringBuilder filledStringBuilder) {

        filledStringBuilder.setLength(0);

        for (int i = 0; i < text.length(); i++) {

            DialogueValue value = text.charAt(i) == DialogueSetting.DIALOGUE_LINE_VALUE_OPEN
                    ? DialogueTextUtility.readValue(text, i)
                    : null;

            if (value == null) {
                filledStringBuilder.append(text.charAt(i));
                continue;
            }

            dialogueWordingBranch.appendValue(
                    dialogueExchangeInstance, dialogueExchangeInstance.getProfile(), value, filledStringBuilder);
            i = text.indexOf(DialogueSetting.DIALOGUE_LINE_VALUE_CLOSE, i);
        }
    }
}

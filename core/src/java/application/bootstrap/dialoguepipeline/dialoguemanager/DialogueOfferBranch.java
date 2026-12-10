package application.bootstrap.dialoguepipeline.dialoguemanager;

import application.bootstrap.dialoguepipeline.quickreply.QuickReplyLineStruct;
import application.bootstrap.dialoguepipeline.quickreplymanager.QuickReplyManager;
import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.util.DialogueOfferStruct;
import application.bootstrap.dialoguepipeline.util.DialogueProfileStruct;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.dialoguepipeline.util.DialogueTopicState;
import application.bootstrap.dialoguepipeline.util.DialogueValue;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class DialogueOfferBranch extends BranchPackage {

    /*
     * Chooses the quick replies a talk offers its speaker, for
     * DialogueManager. Every line the player's settings leave on is weighed
     * against the talk as it stands: before anything is said only a line
     * for the opening is offered, after a turn a line following the intent
     * just meant or one for any turn, and a line naming topics only while
     * the talk is on one of them, never one naming the subject before a topic
     * was raised. The being must be one the line's condition permits — its
     * regard, relation, nature, mood and trade — so a beast is only offered
     * lines written for beasts. A line is worth its weight, more for meeting
     * the occasion and the topic, and a little shuffled by the being's name
     * and its last words, so the offer changes from being to being and turn
     * to turn; the best are kept, and
     * their values of the talk are filled in as the wording fills a reply's.
     */

    // Internal
    private QuickReplyManager quickReplyManager;
    private DialogueWordingBranch dialogueWordingBranch;

    // Base \\

    @Override
    protected void get() {

        // Internal
        this.quickReplyManager = get(QuickReplyManager.class);
        this.dialogueWordingBranch = get(DialogueWordingBranch.class);
    }

    // Offer \\

    void offer(DialogueExchangeStruct exchange, DialogueOfferStruct offer) {

        ObjectArrayList<QuickReplyLineStruct> lines = quickReplyManager.getLines();
        DialogueProfileStruct profile = exchange.getProfile();
        DialogueTopicState topicState = exchange.getTopicState();
        int shuffle = DialogueFeatureUtility.mix(
                EngineSetting.QUICK_REPLY_SALT,
                exchange.getSaidHash(),
                DialogueFeatureUtility.hashName(profile.getName()));

        offer.clear();

        for (int i = 0; i < lines.size(); i++) {

            QuickReplyLineStruct line = lines.get(i);

            if (!line.isOn() || (line.isSubjectNamed() && topicState == DialogueTopicState.NONE)
                    || !line.getCondition().permits(profile, topicState))
                continue;

            float fit = resolveFit(line, exchange.getIntentID(), exchange.getTopicID());

            if (fit >= 0f)
                offer.consider(i, fit + line.getWeight() + resolveShuffle(shuffle, line.getSeed()));
        }

        for (int place = 0; place < offer.getCount(); place++)
            fill(lines.get(offer.getLineIndex(place)).getText(), exchange, offer.getText(place));
    }

    // What meeting the talk's occasion and topic adds to a line, below zero for a line the talk does not suit
    private float resolveFit(QuickReplyLineStruct line, short intentID, short topicID) {

        boolean opening = intentID == EngineSetting.REGISTRY_RESERVED_ID;
        short[] afterIntentIDs = line.getAfterIntentIDs();
        short[] topicIDs = line.getTopicIDs();
        boolean after = contains(afterIntentIDs, intentID);
        boolean onTopic = contains(topicIDs, topicID);

        if (opening ? !line.isOpening() : !after && (afterIntentIDs.length > 0 || line.isOpening()))
            return -1f;

        if (topicIDs.length > 0 && !onTopic)
            return -1f;

        return (opening || after ? EngineSetting.QUICK_REPLY_OCCASION_FIT : 0f)
                + (onTopic ? EngineSetting.QUICK_REPLY_TOPIC_FIT : 0f);
    }

    // A worth from none up to the shuffle, the same for a line until the talk says something new
    private float resolveShuffle(int shuffle, int seed) {
        return (DialogueFeatureUtility.mix(shuffle, seed) >>> EngineSetting.QUICK_REPLY_SHUFFLE_SHIFT)
                * EngineSetting.DIALOGUE_ROLL_SCALE * EngineSetting.QUICK_REPLY_SHUFFLE;
    }

    private boolean contains(short[] ids, short id) {

        for (int i = 0; i < ids.length; i++)
            if (ids[i] == id)
                return true;

        return false;
    }

    // Words \\

    // The line's words as they would be said, every value of the talk it names filled in from the being
    private void fill(String text, DialogueExchangeStruct exchange, StringBuilder filled) {

        filled.setLength(0);

        for (int i = 0; i < text.length(); i++) {

            DialogueValue value = text.charAt(i) == EngineSetting.DIALOGUE_LINE_VALUE_OPEN
                    ? DialogueTextUtility.readValue(text, i)
                    : null;

            if (value == null) {
                filled.append(text.charAt(i));
                continue;
            }

            dialogueWordingBranch.appendValue(exchange.getProfile(), exchange.getSubjectWordID(), value, filled);
            i = text.indexOf(EngineSetting.DIALOGUE_LINE_VALUE_CLOSE, i);
        }
    }
}

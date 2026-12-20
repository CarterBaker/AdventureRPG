package application.bootstrap.dialoguepipeline.quickreply;

import application.bootstrap.dialoguepipeline.dialogue.DialogueConditionStruct;
import engine.root.DataPackage;

public class QuickReplyData extends DataPackage {

    /*
     * Immutable quick reply loaded from ARPG: one line a talk may offer its speaker to say instead of typing it, as
     * written. It is offered on its occasions — the opening of a talk, or after the intents it follows, any turn when
     * it names none — and on its topics when it names any, to beings its condition permits, ranked by its weight. The
     * name is the stable key a player's settings know it by, the seed the stable number of that name. Owned by
     * QuickReplyHandle for the engine lifetime.
     */

    // Identity
    private final String quickReplyName;
    private final short quickReplyID;
    private final int seed;

    // Words
    private final String text;

    // Occasion
    private final String occasion;
    private final boolean opening;
    private final short[] afterIntentIDs;
    private final short[] topicIDs;

    // Choice
    private final float weight;
    private final DialogueConditionStruct conditionDialogueConditionStruct;

    // Constructor \\

    public QuickReplyData(
            String quickReplyName,
            short quickReplyID,
            int seed,
            String text,
            String occasion,
            boolean opening,
            short[] afterIntentIDs,
            short[] topicIDs,
            float weight,
            DialogueConditionStruct dialogueConditionStruct) {

        // Identity
        this.quickReplyName = quickReplyName;
        this.quickReplyID = quickReplyID;
        this.seed = seed;

        // Words
        this.text = text;

        // Occasion
        this.occasion = occasion;
        this.opening = opening;
        this.afterIntentIDs = afterIntentIDs;
        this.topicIDs = topicIDs;

        // Choice
        this.weight = weight;
        this.conditionDialogueConditionStruct = dialogueConditionStruct;
    }

    // Accessible \\

    public String getQuickReplyName() {
        return quickReplyName;
    }

    public short getQuickReplyID() {
        return quickReplyID;
    }

    public int getSeed() {
        return seed;
    }

    public String getText() {
        return text;
    }

    public String getOccasion() {
        return occasion;
    }

    public boolean isOpening() {
        return opening;
    }

    public short[] getAfterIntentIDs() {
        return afterIntentIDs;
    }

    public short[] getTopicIDs() {
        return topicIDs;
    }

    public float getWeight() {
        return weight;
    }

    public DialogueConditionStruct getCondition() {
        return conditionDialogueConditionStruct;
    }
}

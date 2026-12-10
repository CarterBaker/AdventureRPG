package application.bootstrap.dialoguepipeline.quickreply;

import application.bootstrap.dialoguepipeline.util.DialogueConditionStruct;
import engine.root.HandlePackage;

public class QuickReplyHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded quick reply definition. Registered and
     * owned by QuickReplyManager. Delegates all accessors through
     * QuickReplyData.
     */

    // Internal
    private QuickReplyData quickReplyData;

    // Constructor \\

    public void constructor(QuickReplyData quickReplyData) {

        // Internal
        this.quickReplyData = quickReplyData;
    }

    // Accessible \\

    public QuickReplyData getQuickReplyData() {
        return quickReplyData;
    }

    public String getQuickReplyName() {
        return quickReplyData.getQuickReplyName();
    }

    public short getQuickReplyID() {
        return quickReplyData.getQuickReplyID();
    }

    public int getSeed() {
        return quickReplyData.getSeed();
    }

    public String getText() {
        return quickReplyData.getText();
    }

    public String getOccasion() {
        return quickReplyData.getOccasion();
    }

    public boolean isOpening() {
        return quickReplyData.isOpening();
    }

    public short[] getAfterIntentIDs() {
        return quickReplyData.getAfterIntentIDs();
    }

    public short[] getTopicIDs() {
        return quickReplyData.getTopicIDs();
    }

    public float getWeight() {
        return quickReplyData.getWeight();
    }

    public DialogueConditionStruct getCondition() {
        return quickReplyData.getCondition();
    }
}

package application.bootstrap.dialoguepipeline.intent;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.HandlePackage;

public class IntentHandle extends HandlePackage {

    /*
     * Persistent reference to an loaded intent definition. Registered and owned by IntentManager. Delegates all
     * accessors through IntentData.
     */

    // Internal
    private IntentData intentData;

    // Constructor \\

    public void constructor(IntentData intentData) {

        // Internal
        this.intentData = intentData;
    }

    // Accessible \\

    public String getIntentName() {
        return intentData.getIntentName();
    }

    public short getIntentID() {
        return intentData.getIntentID();
    }

    public int getSeed() {
        return intentData.getSeed();
    }

    public String getDescription() {
        return intentData.getDescription();
    }

    public boolean isEvent() {
        return intentData.isEvent();
    }

    public boolean isNaming() {
        return intentData.isNaming();
    }

    public boolean isGrave() {
        return intentData.getSigns().length > 0;
    }

    public String[] getExamples() {
        return intentData.getExamples();
    }

    public String[] getSigns() {
        return intentData.getSigns();
    }

    public float getAffinity() {
        return intentData.getAffinity();
    }

    public ValueMapStruct getMoodShifts() {
        return intentData.getMoodShifts();
    }

    public short getDeedID() {
        return intentData.getDeedID();
    }

    public short[] getReplyIDs() {
        return intentData.getReplyIDs();
    }
}

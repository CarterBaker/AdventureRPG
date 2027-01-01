package application.bootstrap.dialoguepipeline.intent;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.DataPackage;

public class IntentData extends DataPackage {

    /*
     * Immutable intent loaded from ARPG: one thing a speaker can mean. It carries the example sentences the
     * understanding model first learns it from, how being told it moves the listener's regard for the speaker and its
     * moods, and the replies it can be answered with. An event intent is never heard from words: it is what a being
     * makes of something that happens to it — being seen, struck or listened in on — and is handed to a turn directly.
     * A naming intent is one whose speaker gives a name for itself, which the turn takes from what was said and its
     * replies may call it by. A grave intent is one never to be missed: it has signs, words that settle it wherever
     * they are said. Saying some things to a living being is a deed of its own, practice for whoever says them. The
     * seed is the stable number of its name the dialogue models weigh it by. Owned by IntentHandle for the engine
     * lifetime.
     */

    // Identity
    private final String intentName;
    private final short intentID;
    private final int seed;

    // Display
    private final String description;

    // Kind
    private final boolean event;
    private final boolean naming;

    // Training
    private final String[] examples;
    private final String[] signs;

    // Effect
    private final float affinity;
    private final ValueMapStruct moodShiftValueMapStruct;
    private final short deedID;

    // Replies
    private final short[] replyIDs;

    // Constructor \\

    public IntentData(
            String intentName,
            short intentID,
            int seed,
            String description,
            boolean event,
            boolean naming,
            String[] examples,
            String[] signs,
            float affinity,
            ValueMapStruct moodShiftsValueMapStruct,
            short deedID,
            short[] replyIDs) {

        // Identity
        this.intentName = intentName;
        this.intentID = intentID;
        this.seed = seed;

        // Display
        this.description = description;

        // Kind
        this.event = event;
        this.naming = naming;

        // Training
        this.examples = examples;
        this.signs = signs;

        // Effect
        this.affinity = affinity;
        this.moodShiftValueMapStruct = moodShiftsValueMapStruct;
        this.deedID = deedID;

        // Replies
        this.replyIDs = replyIDs;
    }

    // Accessible \\

    public String getIntentName() {
        return intentName;
    }

    public short getIntentID() {
        return intentID;
    }

    public int getSeed() {
        return seed;
    }

    public String getDescription() {
        return description;
    }

    public boolean isEvent() {
        return event;
    }

    public boolean isNaming() {
        return naming;
    }

    public String[] getExamples() {
        return examples;
    }

    public String[] getSigns() {
        return signs;
    }

    public float getAffinity() {
        return affinity;
    }

    public ValueMapStruct getMoodShifts() {
        return moodShiftValueMapStruct;
    }

    public short getDeedID() {
        return deedID;
    }

    public short[] getReplyIDs() {
        return replyIDs;
    }
}

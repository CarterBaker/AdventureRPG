package application.bootstrap.dialoguepipeline.topic;

import application.bootstrap.dialoguepipeline.dialogue.DialogueConditionStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueLineStruct;
import engine.root.DataPackage;

public class TopicData extends DataPackage {

    /*
     * Immutable topic loaded from ARPG: a subject a being can be asked about, the dictionary words that raise it, who
     * knows enough to speak of it, what they can say, and whether it is private — shady dealings, courting, coarse talk
     * — so beings who speak of it mind being listened in on. The seed is the stable number of its name the dialogue
     * models weigh it by. Owned by TopicHandle for the engine lifetime.
     */

    // Identity
    private final String topicName;
    private final short topicID;
    private final int seed;

    // Display
    private final String displayName;

    // Privacy
    private final boolean secret;

    // Speech
    private final int[] wordIDs;
    private final DialogueConditionStruct conditionDialogueConditionStruct;
    private final DialogueLineStruct[] lines;

    // Constructor \\

    public TopicData(
            String topicName,
            short topicID,
            int seed,
            String displayName,
            boolean secret,
            int[] wordIDs,
            DialogueConditionStruct dialogueConditionStruct,
            DialogueLineStruct[] lines) {

        // Identity
        this.topicName = topicName;
        this.topicID = topicID;
        this.seed = seed;

        // Display
        this.displayName = displayName;

        // Privacy
        this.secret = secret;

        // Speech
        this.wordIDs = wordIDs;
        this.conditionDialogueConditionStruct = dialogueConditionStruct;
        this.lines = lines;
    }

    // Accessible \\

    public String getTopicName() {
        return topicName;
    }

    public short getTopicID() {
        return topicID;
    }

    public int getSeed() {
        return seed;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isPrivate() {
        return secret;
    }

    public int[] getWordIDs() {
        return wordIDs;
    }

    public DialogueConditionStruct getCondition() {
        return conditionDialogueConditionStruct;
    }

    public DialogueLineStruct[] getLines() {
        return lines;
    }
}

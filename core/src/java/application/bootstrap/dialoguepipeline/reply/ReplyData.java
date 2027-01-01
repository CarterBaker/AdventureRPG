package application.bootstrap.dialoguepipeline.reply;

import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.dialogue.DialogueConditionStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueLeanStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueLineStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueVoice;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.DataPackage;

public class ReplyData extends DataPackage {

    /*
     * Immutable reply loaded from ARPG: one thing a being can answer with. It carries who may give it, who it comes
     * naturally to before training has a say, every way it can be worded, how giving it moves the replier's regard for
     * the speaker and its moods, and what it does in the world. The seed is the stable number of its name the dialogue
     * models weigh it by. Owned by ReplyHandle for the engine lifetime.
     */

    // Identity
    private final String replyName;
    private final short replyID;
    private final int seed;

    // Display
    private final String description;
    private final DialogueVoice voice;

    // Choice
    private final DialogueConditionStruct conditionDialogueConditionStruct;
    private final DialogueLeanStruct leanDialogueLeanStruct;

    // Speech
    private final DialogueLineStruct[] lines;

    // Effect
    private final float affinity;
    private final ValueMapStruct moodShiftValueMapStruct;
    private final DialogueAction action;

    // Constructor \\

    public ReplyData(
            String replyName,
            short replyID,
            int seed,
            String description,
            DialogueVoice voice,
            DialogueConditionStruct dialogueConditionStruct,
            DialogueLeanStruct dialogueLeanStruct,
            DialogueLineStruct[] lines,
            float affinity,
            ValueMapStruct moodShiftsValueMapStruct,
            DialogueAction action) {

        // Identity
        this.replyName = replyName;
        this.replyID = replyID;
        this.seed = seed;

        // Display
        this.description = description;
        this.voice = voice;

        // Choice
        this.conditionDialogueConditionStruct = dialogueConditionStruct;
        this.leanDialogueLeanStruct = dialogueLeanStruct;

        // Speech
        this.lines = lines;

        // Effect
        this.affinity = affinity;
        this.moodShiftValueMapStruct = moodShiftsValueMapStruct;
        this.action = action;
    }

    // Accessible \\

    public String getReplyName() {
        return replyName;
    }

    public short getReplyID() {
        return replyID;
    }

    public int getSeed() {
        return seed;
    }

    public String getDescription() {
        return description;
    }

    public DialogueVoice getVoice() {
        return voice;
    }

    public DialogueConditionStruct getCondition() {
        return conditionDialogueConditionStruct;
    }

    public DialogueLeanStruct getLean() {
        return leanDialogueLeanStruct;
    }

    public DialogueLineStruct[] getLines() {
        return lines;
    }

    public float getAffinity() {
        return affinity;
    }

    public ValueMapStruct getMoodShifts() {
        return moodShiftValueMapStruct;
    }

    public DialogueAction getAction() {
        return action;
    }
}

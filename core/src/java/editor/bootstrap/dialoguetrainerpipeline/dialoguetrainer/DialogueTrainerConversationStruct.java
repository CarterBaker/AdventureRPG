package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DialogueTrainerConversationStruct extends StructPackage {

    /*
     * One trained talk as the Dialogue Trainer lists it: the name its lessons
     * share, the topic it is filed under — the first a turn of it raised —
     * the being talked to, and its turns in order.
     */

    // Identity
    private final String talkName;

    // Talk
    private String topicName;
    private String beingName;
    private final ObjectArrayList<DialogueTrainerTurnStruct> turns;

    // Constructor \\

    public DialogueTrainerConversationStruct(String talkName, String topicName, String beingName) {

        // Identity
        this.talkName = talkName;

        // Talk
        this.topicName = topicName;
        this.beingName = beingName;
        this.turns = new ObjectArrayList<>();
    }

    // Management \\

    public void fileUnder(String topicName) {
        if (this.topicName.isEmpty())
            this.topicName = topicName;
    }

    public void nameBeing(String beingName) {
        if (this.beingName.isEmpty())
            this.beingName = beingName;
    }

    public DialogueTrainerTurnStruct resolveTurn(String key, int turn, String heard) {

        for (int i = turns.size() - 1; i >= 0; i--)
            if (turns.get(i).getTurn() == turn && turns.get(i).getHeard().equals(heard))
                return turns.get(i);

        DialogueTrainerTurnStruct addedDialogueTrainerTurnStruct = new DialogueTrainerTurnStruct(key, turn, heard);

        turns.add(addedDialogueTrainerTurnStruct);

        return addedDialogueTrainerTurnStruct;
    }

    // Accessible \\

    public String getTalkName() {
        return talkName;
    }

    public String getTopicName() {
        return topicName;
    }

    public String getBeingName() {
        return beingName;
    }

    public ObjectArrayList<DialogueTrainerTurnStruct> getTurns() {
        return turns;
    }
}

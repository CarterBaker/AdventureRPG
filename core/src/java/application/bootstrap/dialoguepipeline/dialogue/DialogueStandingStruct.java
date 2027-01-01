package application.bootstrap.dialoguepipeline.dialogue;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import engine.root.StructPackage;

public class DialogueStandingStruct extends StructPackage {

    /*
     * One answer standing open to the speaker while a being waits to hear something: the lines that say it, the first
     * of them the one offered, the intents that mean it however they are put, and the reply the being gives to it.
     * Whoever brings a being to wait for an answer adds these to the talk, and the talk hands back the one the speaker
     * gave.
     */

    // Heard
    private final String[] lines;
    private final short[] intentIDs;

    // Reply
    private final short replyID;

    // Constructor \\

    public DialogueStandingStruct(String[] lines, short[] intentIDs, short replyID) {

        // Heard
        this.lines = lines;
        this.intentIDs = intentIDs;

        // Reply
        this.replyID = replyID;
    }

    // Accessible \\

    public boolean isMeantBy(short intentID) {

        for (int i = 0; i < intentIDs.length; i++)
            if (intentIDs[i] == intentID)
                return true;

        return false;
    }

    public boolean isOffered() {
        return lines.length > 0;
    }

    public String getOffered() {
        return isOffered() ? lines[0] : DialogueSetting.DIALOGUE_TEXT_NONE;
    }

    public String[] getLines() {
        return lines;
    }

    public short getReplyID() {
        return replyID;
    }
}

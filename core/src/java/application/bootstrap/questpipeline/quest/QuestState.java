package application.bootstrap.questpipeline.quest;

public enum QuestState {

    /*
     * How far something a player was asked for has come: OPEN while it is still wanted, MET once whoever it was about
     * has fallen but the one who asked has yet to hear of it, DONE once it was seen to and thanked for, and LATE once
     * somebody else had seen to it first.
     */

    OPEN,
    MET,
    DONE,
    LATE;

    // Accessible \\

    public boolean isClosed() {
        return this == DONE || this == LATE;
    }
}

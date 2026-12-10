package application.bootstrap.dialoguepipeline.util;

public enum DialogueAction {

    /*
     * What a reply does in the world besides being said, named by a reply's
     * "action". NONE only speaks, LEAVE ends the talk, ATTACK turns the one
     * replying on whoever spoke, FLEE sends it running from them, and RENAME
     * has it call whoever spoke by the name they gave.
     */

    NONE,
    LEAVE,
    ATTACK,
    FLEE,
    RENAME;

    // Values
    public static final DialogueAction[] VALUES = values();
}

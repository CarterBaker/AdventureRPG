package application.bootstrap.dialoguepipeline.util;

public enum DialogueValue {

    /*
     * What a line may take from the talk itself, written in angle brackets.
     * PLAYER is the name of whoever spoke, NAME the name of the one replying,
     * TITLE the title its profession gives it, and SUBJECT the dictionary
     * word that raised the topic.
     */

    PLAYER,
    NAME,
    TITLE,
    SUBJECT;

    // Values
    public static final DialogueValue[] VALUES = values();

    // Utility \\

    // The value the text between the indices names, case ignored, none when it names none
    public static DialogueValue find(String text, int start, int end) {

        for (int i = 0; i < VALUES.length; i++) {

            String name = VALUES[i].name();

            if (name.length() == end - start && text.regionMatches(true, start, name, 0, name.length()))
                return VALUES[i];
        }

        return null;
    }
}

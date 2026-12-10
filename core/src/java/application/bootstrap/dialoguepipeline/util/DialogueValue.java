package application.bootstrap.dialoguepipeline.util;

public enum DialogueValue {

    /*
     * What a line may take from the talk itself, written in angle brackets.
     * PLAYER is what the one replying calls whoever spoke — a nickname, a
     * name they asked to be called by, or their own name — NAME the name of
     * the one replying,
     * TITLE the title its profession gives it, SUBJECT the dictionary word
     * that raised the topic, and GIVEN the name whoever spoke gave for
     * themselves, their own name when they gave none.
     */

    PLAYER,
    NAME,
    TITLE,
    SUBJECT,
    GIVEN;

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

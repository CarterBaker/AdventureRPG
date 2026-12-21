package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer;

import application.bootstrap.dialoguepipeline.lesson.LessonStruct;
import engine.root.StructPackage;

public class DialogueTrainerAnswerStruct extends StructPackage {

    /*
     * One answer a being gave to a line in a trained talk: the key the Layers
     * tab knows it by, what was said, the reply it came from and what the
     * line was understood to mean, and the verdict passed on it, with
     * whether that verdict turned it down. A judged answer carries the
     * lesson it was kept as; the answer still waiting for its verdict
     * carries none, and its verdict is empty.
     */

    // Identity
    private final String key;

    // Answer
    private final String said;
    private final String replyName;
    private final String intentName;

    // Verdict
    private final String verdictName;
    private final boolean rejected;
    private final LessonStruct lessonStruct;

    // Constructor \\

    public DialogueTrainerAnswerStruct(
            String key,
            String said,
            String replyName,
            String intentName,
            String verdictName,
            boolean rejected,
            LessonStruct lessonStruct) {

        // Identity
        this.key = key;

        // Answer
        this.said = said;
        this.replyName = replyName;
        this.intentName = intentName;

        // Verdict
        this.verdictName = verdictName;
        this.rejected = rejected;
        this.lessonStruct = lessonStruct;
    }

    // Accessible \\

    public String getKey() {
        return key;
    }

    public String getSaid() {
        return said;
    }

    public String getReplyName() {
        return replyName;
    }

    public String getIntentName() {
        return intentName;
    }

    public String getVerdictName() {
        return verdictName;
    }

    public boolean isRejected() {
        return rejected;
    }

    public boolean isAwaiting() {
        return lessonStruct == null;
    }

    public LessonStruct getLesson() {
        return lessonStruct;
    }
}

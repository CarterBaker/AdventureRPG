package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DialogueTrainerTurnStruct extends StructPackage {

    /*
     * One turn of a trained talk: the key the Layers tab knows it by, its
     * place in the talk, the line said to the being, and every answer the
     * being gave to it in the order given, those turned down first and the
     * one that stood, or the one still waiting, last.
     */

    // Identity
    private final String key;
    private final int turn;

    // Turn
    private final String heard;
    private final ObjectArrayList<DialogueTrainerAnswerStruct> answers;

    // Constructor \\

    public DialogueTrainerTurnStruct(String key, int turn, String heard) {

        // Identity
        this.key = key;
        this.turn = turn;

        // Turn
        this.heard = heard;
        this.answers = new ObjectArrayList<>();
    }

    // Management \\

    public void addAnswer(DialogueTrainerAnswerStruct dialogueTrainerAnswerStruct) {
        answers.add(dialogueTrainerAnswerStruct);
    }

    // Accessible \\

    public String getKey() {
        return key;
    }

    public int getTurn() {
        return turn;
    }

    public String getHeard() {
        return heard;
    }

    public ObjectArrayList<DialogueTrainerAnswerStruct> getAnswers() {
        return answers;
    }
}

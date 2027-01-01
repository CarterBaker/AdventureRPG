package application.bootstrap.languagepipeline.language;

import engine.root.StructPackage;

public class LanguageLessonStruct extends StructPackage {

    /*
     * One talk a language model learns from: the card saying who it speaks as, and the turns in the order they were
     * held, laid out for it exactly as a talk in the game is.
     */

    // Talk
    private final String card;
    private final LanguageLessonTurnStruct[] turns;

    // Constructor \\

    public LanguageLessonStruct(String card, LanguageLessonTurnStruct[] turns) {

        // Talk
        this.card = card;
        this.turns = turns;
    }

    // Accessible \\

    public String getCard() {
        return card;
    }

    public LanguageLessonTurnStruct[] getTurns() {
        return turns;
    }
}

package application.bootstrap.languagepipeline.language;

import engine.root.StructPackage;

public class LanguageLessonTurnStruct extends StructPackage {

    /*
     * One turn of a talk a language model learns from: the line heard, the name it comes under, what the model was told
     * to say and what was said. A turn taught only for its meaning has nothing told and nothing said.
     */

    // Turn
    private final String heard;
    private final String name;
    private final String brief;
    private final String spoken;

    // Constructor \\

    public LanguageLessonTurnStruct(String heard, String name, String brief, String spoken) {

        // Turn
        this.heard = heard;
        this.name = name;
        this.brief = brief;
        this.spoken = spoken;
    }

    // Accessible \\

    public String getHeard() {
        return heard;
    }

    public String getName() {
        return name;
    }

    public String getBrief() {
        return brief;
    }

    public String getSpoken() {
        return spoken;
    }

    public boolean isSpoken() {
        return !spoken.isEmpty();
    }
}

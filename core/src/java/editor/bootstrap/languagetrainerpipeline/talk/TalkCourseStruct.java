package editor.bootstrap.languagetrainerpipeline.talk;

import application.bootstrap.languagepipeline.language.LanguageLessonStruct;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TalkCourseStruct extends StructPackage {

    /*
     * Everything one training of the language model draws from: the talks it is taught, those marked to be and those
     * judged in the Dialogue Trainer, and the talks it knows, which are only rehearsed.
     */

    // Talks
    private final ObjectArrayList<LanguageLessonStruct> taughtTalks;
    private final ObjectArrayList<LanguageLessonStruct> knownTalks;

    // Constructor \\

    public TalkCourseStruct() {

        // Talks
        this.taughtTalks = new ObjectArrayList<>();
        this.knownTalks = new ObjectArrayList<>();
    }

    // Accessible \\

    public ObjectArrayList<LanguageLessonStruct> getTaughtTalks() {
        return taughtTalks;
    }

    public ObjectArrayList<LanguageLessonStruct> getKnownTalks() {
        return knownTalks;
    }
}

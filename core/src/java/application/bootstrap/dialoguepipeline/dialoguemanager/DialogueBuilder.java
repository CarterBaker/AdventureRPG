package application.bootstrap.dialoguepipeline.dialoguemanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.lesson.LessonStruct;
import application.bootstrap.dialoguepipeline.util.DialogueArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class DialogueBuilder extends BuilderPackage {

    /*
     * Parses lesson ARPG files into LessonStructs. Each file lists its lessons under a "lessons" array, each one judged
     * turn exactly as LessonStruct.toArpg() writes it: the "talk" it was judged in, its "turn", the "topic" raised and
     * the "being" judged, what was "heard" and the "intent" it meant, the listener's "traits", "moods", "affinity",
     * "morality", "relation", "profession" and "matters", the "reply" given, what was "said", the "lines" and "words"
     * it was built from, for a turn a language model worded the "card" and "brief" it was given and what was "spoken",
     * the "verdict" and what it is worth to "understanding", "response" and "wording", and the "better" reply when one
     * was named. Names are kept as written and resolved only when a lesson is learned, so a lesson naming content since
     * removed loads all the same. Bootstrap-only.
     */

    // Build \\

    ObjectArrayList<LessonStruct> build(File arpgFile, boolean recorded) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct lessonArray = ArpgUtility.validateArray(rootArpg, DialogueSetting.DIALOGUE_KEY_LESSONS);
        ObjectArrayList<LessonStruct> lessons = new ObjectArrayList<>();

        for (int i = 0; i < lessonArray.size(); i++)
            lessons.add(parseLesson(lessonArray.get(i).getAsObject(), recorded));

        return lessons;
    }

    // Parse \\

    private LessonStruct parseLesson(ArpgObjectStruct lessonArpg, boolean recorded) {

        ArpgObjectStruct moodsArpg = ArpgUtility.hasObject(lessonArpg, DialogueSetting.DIALOGUE_KEY_MOODS)
                ? lessonArpg.getAsObject(DialogueSetting.DIALOGUE_KEY_MOODS)
                : new ArpgObjectStruct();
        String[] moodNames = moodsArpg.keySet().toArray(new String[0]);
        float[] moodLevels = new float[moodNames.length];

        for (int i = 0; i < moodNames.length; i++)
            moodLevels[i] = moodsArpg.get(moodNames[i]).getAsFloat();

        return new LessonStruct(
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_TALK, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility.getInt(lessonArpg, DialogueSetting.DIALOGUE_KEY_TURN, 0),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_TOPIC, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_BEING, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility.validateString(lessonArpg, DialogueSetting.DIALOGUE_KEY_HEARD),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_INTENT, DialogueSetting.DIALOGUE_TEXT_NONE),
                DialogueArpgUtility.parseStrings(lessonArpg, DialogueSetting.DIALOGUE_KEY_TRAITS),
                moodNames,
                moodLevels,
                ArpgUtility.getFloat(lessonArpg, DialogueSetting.DIALOGUE_KEY_AFFINITY, 0f),
                ArpgUtility.getFloat(lessonArpg, DialogueSetting.DIALOGUE_KEY_MORALITY, 0f),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_RELATION, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_PROFESSION, DialogueSetting.DIALOGUE_TEXT_NONE),
                DialogueArpgUtility.parseStrings(lessonArpg, DialogueSetting.DIALOGUE_KEY_MATTERS),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_REPLY, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_SAID, DialogueSetting.DIALOGUE_TEXT_NONE),
                parseKeys(lessonArpg),
                DialogueArpgUtility.parseStrings(lessonArpg, DialogueSetting.DIALOGUE_KEY_WORDS),
                ArpgUtility.getString(lessonArpg, DialogueSetting.LESSON_KEY_CARD, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility.getString(lessonArpg, DialogueSetting.LESSON_KEY_BRIEF, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.LESSON_KEY_SPOKEN, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_VERDICT, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility.getFloat(lessonArpg, DialogueSetting.DIALOGUE_KEY_UNDERSTANDING, 0f),
                ArpgUtility.getFloat(lessonArpg, DialogueSetting.DIALOGUE_KEY_RESPONSE, 0f),
                ArpgUtility.getFloat(lessonArpg, DialogueSetting.DIALOGUE_KEY_WORDING, 0f),
                ArpgUtility
                .getString(lessonArpg, DialogueSetting.DIALOGUE_KEY_BETTER, DialogueSetting.DIALOGUE_TEXT_NONE),
                recorded);
    }

    private int[] parseKeys(ArpgObjectStruct lessonArpg) {

        if (!ArpgUtility.hasArray(lessonArpg, DialogueSetting.DIALOGUE_KEY_LINES))
            return new int[0];

        ArpgArrayStruct keysArpg = lessonArpg.getAsArray(DialogueSetting.DIALOGUE_KEY_LINES);
        int[] keys = new int[keysArpg.size()];

        for (int i = 0; i < keys.length; i++)
            keys[i] = keysArpg.get(i).getAsInt();

        return keys;
    }
}

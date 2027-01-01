package application.bootstrap.dialoguepipeline.lesson;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import engine.root.StructPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;

public class LessonStruct extends StructPackage {

    /*
     * One judged turn of a talk, kept so the dialogue models can be taught it again from nothing: what was heard and
     * what it truly meant, the being that heard it as it stood when it chose its reply, the reply it gave and how it
     * worded it, the verdict passed on the turn and what that verdict is worth to each model, and the reply that should
     * have been given when the trainer named one, and where it stands among the talks: the talk it was judged in, which
     * turn of it, the topic raised and the name of the being. Everything is held by name or by a line's stable key,
     * never by ID, so a lesson outlives any change to the content; a name the content no longer holds is simply not
     * learned from. A turn a language model worded also keeps, letter for letter, what the model was told the being is
     * and was asked to say, and the words that were spoken in the end, its own or the trainer's: the model is trained
     * again on those that stood. A lesson the trainer recorded is saved to the trainer's file; one loaded from any
     * other file is only ever read.
     */

    // Talk
    private final String talkName;
    private final int turn;
    private final String topicName;
    private final String beingName;

    // Heard
    private final String heard;
    private final String intentName;

    // Listener
    private final String[] traitNames;
    private final String[] moodNames;
    private final float[] moodLevels;
    private final float affinity;
    private final float morality;
    private final String relationName;
    private final String professionName;
    private final String[] matterNames;

    // Answer
    private final String replyName;
    private final String said;
    private final int[] lineKeys;
    private final String[] wordNames;
    private final String card;
    private final String brief;
    private final String spoken;

    // Verdict
    private final String verdictName;
    private final float understanding;
    private final float response;
    private final float wording;
    private final String betterReplyName;

    // Source
    private final boolean recorded;

    // Constructor \\

    public LessonStruct(
            String talkName,
            int turn,
            String topicName,
            String beingName,
            String heard,
            String intentName,
            String[] traitNames,
            String[] moodNames,
            float[] moodLevels,
            float affinity,
            float morality,
            String relationName,
            String professionName,
            String[] matterNames,
            String replyName,
            String said,
            int[] lineKeys,
            String[] wordNames,
            String card,
            String brief,
            String spoken,
            String verdictName,
            float understanding,
            float response,
            float wording,
            String betterReplyName,
            boolean recorded) {

        // Talk
        this.talkName = talkName;
        this.turn = turn;
        this.topicName = topicName;
        this.beingName = beingName;

        // Heard
        this.heard = heard;
        this.intentName = intentName;

        // Listener
        this.traitNames = traitNames;
        this.moodNames = moodNames;
        this.moodLevels = moodLevels;
        this.affinity = affinity;
        this.morality = morality;
        this.relationName = relationName;
        this.professionName = professionName;
        this.matterNames = matterNames;

        // Answer
        this.replyName = replyName;
        this.said = said;
        this.lineKeys = lineKeys;
        this.wordNames = wordNames;
        this.card = card;
        this.brief = brief;
        this.spoken = spoken;

        // Verdict
        this.verdictName = verdictName;
        this.understanding = understanding;
        this.response = response;
        this.wording = wording;
        this.betterReplyName = betterReplyName;

        // Source
        this.recorded = recorded;
    }

    // Write \\

    public ArpgObjectStruct toArpg() {

        ArpgObjectStruct lessonArpg = new ArpgObjectStruct();
        ArpgObjectStruct moodsArpg = new ArpgObjectStruct();

        for (int i = 0; i < moodNames.length; i++)
            moodsArpg.addProperty(moodNames[i], moodLevels[i]);

        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_TALK, talkName);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_TURN, (long) turn);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_TOPIC, topicName);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_BEING, beingName);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_HEARD, heard);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_INTENT, intentName);
        lessonArpg.add(DialogueSetting.LESSON_KEY_TRAITS, toArray(traitNames));
        lessonArpg.add(DialogueSetting.LESSON_KEY_MOODS, moodsArpg);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_AFFINITY, affinity);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_MORALITY, morality);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_RELATION, relationName);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_PROFESSION, professionName);
        lessonArpg.add(DialogueSetting.LESSON_KEY_MATTERS, toArray(matterNames));
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_REPLY, replyName);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_SAID, said);
        lessonArpg.add(DialogueSetting.LESSON_KEY_LINES, toArray(lineKeys));
        lessonArpg.add(DialogueSetting.LESSON_KEY_WORDS, toArray(wordNames));
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_CARD, card);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_BRIEF, brief);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_SPOKEN, spoken);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_VERDICT, verdictName);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_UNDERSTANDING, understanding);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_RESPONSE, response);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_WORDING, wording);
        lessonArpg.addProperty(DialogueSetting.LESSON_KEY_BETTER, betterReplyName);

        return lessonArpg;
    }

    private ArpgArrayStruct toArray(String[] values) {

        ArpgArrayStruct arrayArpg = new ArpgArrayStruct();

        for (int i = 0; i < values.length; i++)
            arrayArpg.add(values[i]);

        return arrayArpg;
    }

    private ArpgArrayStruct toArray(int[] values) {

        ArpgArrayStruct arrayArpg = new ArpgArrayStruct();

        for (int i = 0; i < values.length; i++)
            arrayArpg.add((long) values[i]);

        return arrayArpg;
    }

    // Accessible \\

    public String getTalkName() {
        return talkName;
    }

    public int getTurn() {
        return turn;
    }

    public String getTopicName() {
        return topicName;
    }

    public String getBeingName() {
        return beingName;
    }

    public String getHeard() {
        return heard;
    }

    public String getIntentName() {
        return intentName;
    }

    public String[] getTraitNames() {
        return traitNames;
    }

    public String[] getMoodNames() {
        return moodNames;
    }

    public float[] getMoodLevels() {
        return moodLevels;
    }

    public float getAffinity() {
        return affinity;
    }

    public float getMorality() {
        return morality;
    }

    public String getRelationName() {
        return relationName;
    }

    public String getProfessionName() {
        return professionName;
    }

    public String[] getMatterNames() {
        return matterNames;
    }

    public String getReplyName() {
        return replyName;
    }

    public String getSaid() {
        return said;
    }

    public boolean isWorded() {
        return !spoken.isEmpty();
    }

    public String getAnswer() {
        return isWorded() ? spoken : said;
    }

    public String getCard() {
        return card;
    }

    public String getBrief() {
        return brief;
    }

    public String getSpoken() {
        return spoken;
    }

    public int[] getLineKeys() {
        return lineKeys;
    }

    public String[] getWordNames() {
        return wordNames;
    }

    public String getVerdictName() {
        return verdictName;
    }

    public float getUnderstanding() {
        return understanding;
    }

    public float getResponse() {
        return response;
    }

    public float getWording() {
        return wording;
    }

    public String getBetterReplyName() {
        return betterReplyName;
    }

    public boolean isRecorded() {
        return recorded;
    }
}

package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.lesson.LessonStruct;
import application.bootstrap.dialoguepipeline.verdictmanager.VerdictManager;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerAnswerStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerConversationStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerTurnStruct;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class DialogueTrainerConversationBranch extends BranchPackage {

    /*
     * Gathers the trained talks from the lessons, for DialogueTrainerManager.
     * gather() walks every lesson the dialogue models know, in the order they
     * were judged, and files each under the talk it was judged in, the turn of
     * that talk and the line said: each lesson is one answer, turned down when
     * its verdict rejects. Lessons kept before talks were named share one talk
     * of their own. Every talk is filed under the first topic a turn of it
     * raised. Talks are listed newest first, so the talk in hand heads its
     * topic.
     */

    // Internal
    private DialogueManager dialogueManager;
    private VerdictManager verdictManager;

    // Scratch
    private Object2ObjectOpenHashMap<String, DialogueTrainerConversationStruct> talkName2Conversation;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.talkName2Conversation = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {
        this.dialogueManager = get(DialogueManager.class);
        this.verdictManager = get(VerdictManager.class);
    }

    // Gather \\

    // Every talk the lessons hold, newest first
    void gather(ObjectArrayList<DialogueTrainerConversationStruct> conversations) {

        conversations.clear();
        talkName2Conversation.clear();

        for (int i = 0; i < dialogueManager.getLessonCount(); i++)
            file(dialogueManager.getLesson(i), conversations);

        for (int low = 0, high = conversations.size() - 1; low < high; low++, high--)
            conversations.set(high, conversations.set(low, conversations.get(high)));
    }

    private void file(LessonStruct lesson, ObjectArrayList<DialogueTrainerConversationStruct> conversations) {

        DialogueTrainerConversationStruct conversation = talkName2Conversation.get(lesson.getTalkName());

        if (conversation == null) {

            conversation = new DialogueTrainerConversationStruct(
                    lesson.getTalkName(), DialogueSetting.DIALOGUE_TEXT_NONE, DialogueSetting.DIALOGUE_TEXT_NONE);
            talkName2Conversation.put(lesson.getTalkName(), conversation);
            conversations.add(conversation);
        }

        conversation.fileUnder(lesson.getTopicName());
        conversation.nameBeing(lesson.getBeingName());

        DialogueTrainerTurnStruct turn = conversation.resolveTurn(
                toTurnKey(lesson.getTalkName(), conversation.getTurns().size()),
                lesson.getTurn(),
                lesson.getHeard());

        turn.addAnswer(new DialogueTrainerAnswerStruct(
                toAnswerKey(turn.getKey(), turn.getAnswers().size()),
                lesson.getSaid(),
                lesson.getReplyName(),
                lesson.getIntentName(),
                lesson.getVerdictName(),
                isRejecting(lesson.getVerdictName()),
                lesson));
    }

    private boolean isRejecting(String verdictName) {
        return verdictManager.hasVerdict(verdictName)
                && verdictManager.getVerdictHandleFromVerdictName(verdictName).isRejecting();
    }

    // Keys \\

    // A turn's key in the Layers tab, stable while its talk's lessons stand
    String toTurnKey(String talkName, int turnIndex) {
        return talkName + EditorSetting.DIALOGUE_TRAINER_KEY_SEPARATOR + turnIndex;
    }

    String toAnswerKey(String turnKey, int answerIndex) {
        return turnKey + EditorSetting.DIALOGUE_TRAINER_KEY_SEPARATOR + answerIndex;
    }
}

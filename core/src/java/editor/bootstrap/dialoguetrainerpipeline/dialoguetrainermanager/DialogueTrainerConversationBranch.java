package editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.lesson.LessonStruct;
import application.bootstrap.dialoguepipeline.verdictmanager.VerdictManager;
import editor.bootstrap.dialoguetrainerpipeline.DialogueTrainerSetting;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerAnswerStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerConversationStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerTurnStruct;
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

    // Internal \\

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

    void gather(ObjectArrayList<DialogueTrainerConversationStruct> conversations) {

        conversations.clear();
        talkName2Conversation.clear();

        for (int i = 0; i < dialogueManager.getLessonCount(); i++)
            file(dialogueManager.getLesson(i), conversations);

        for (int low = 0, high = conversations.size() - 1; low < high; low++, high--)
            conversations.set(high, conversations.set(low, conversations.get(high)));
    }

    private void file(LessonStruct lessonStruct, ObjectArrayList<DialogueTrainerConversationStruct> conversations) {

        DialogueTrainerConversationStruct dialogueTrainerConversationStruct =
                talkName2Conversation.get(lessonStruct.getTalkName());

        if (dialogueTrainerConversationStruct == null) {

            dialogueTrainerConversationStruct = new DialogueTrainerConversationStruct(
                    lessonStruct.getTalkName(), DialogueSetting.DIALOGUE_TEXT_NONE, DialogueSetting.DIALOGUE_TEXT_NONE);
            talkName2Conversation.put(lessonStruct.getTalkName(), dialogueTrainerConversationStruct);
            conversations.add(dialogueTrainerConversationStruct);
        }

        dialogueTrainerConversationStruct.fileUnder(lessonStruct.getTopicName());
        dialogueTrainerConversationStruct.nameBeing(lessonStruct.getBeingName());

        DialogueTrainerTurnStruct dialogueTrainerTurnStruct = dialogueTrainerConversationStruct.resolveTurn(
                toTurnKey(lessonStruct.getTalkName(), dialogueTrainerConversationStruct.getTurns().size()),
                lessonStruct.getTurn(),
                lessonStruct.getHeard());

        dialogueTrainerTurnStruct.addAnswer(new DialogueTrainerAnswerStruct(
                toAnswerKey(dialogueTrainerTurnStruct.getKey(), dialogueTrainerTurnStruct.getAnswers().size()),
                lessonStruct.getAnswer(),
                lessonStruct.getReplyName(),
                lessonStruct.getIntentName(),
                lessonStruct.getVerdictName(),
                isRejecting(lessonStruct.getVerdictName()),
                lessonStruct));
    }

    private boolean isRejecting(String verdictName) {
        return verdictManager.hasVerdict(verdictName)
                && verdictManager.getVerdictHandleFromVerdictName(verdictName).isRejecting();
    }

    // Keys \\

    String toTurnKey(String talkName, int turnIndex) {
        return talkName + DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_SEPARATOR + turnIndex;
    }

    String toAnswerKey(String turnKey, int answerIndex) {
        return turnKey + DialogueTrainerSetting.DIALOGUE_TRAINER_KEY_SEPARATOR + answerIndex;
    }
}

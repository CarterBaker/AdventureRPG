package editor.bootstrap.languagetrainerpipeline.languagetrainermanager;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.lesson.LessonStruct;
import application.bootstrap.languagepipeline.language.LanguageLessonStruct;
import application.bootstrap.languagepipeline.language.LanguageLessonTurnStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerAnswerStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerConversationStruct;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainer.DialogueTrainerTurnStruct;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LanguageTrainerLessonBranch extends BranchPackage {

    /*
     * Turns the talks held in the Dialogue Trainer into lessons for the language model, for LanguageTrainerManager:
     * each talk one lesson, each turn of it the last answer that was let stand. A talk where no worded answer stood
     * teaches nothing.
     */

    // Gather \\

    ObjectArrayList<LanguageLessonStruct> gather(ObjectArrayList<DialogueTrainerConversationStruct> conversations) {

        ObjectArrayList<LanguageLessonStruct> lessons = new ObjectArrayList<>(conversations.size());

        for (int i = 0; i < conversations.size(); i++) {

            LanguageLessonStruct languageLessonStruct = toLesson(conversations.get(i));

            if (languageLessonStruct != null)
                lessons.add(languageLessonStruct);
        }

        return lessons;
    }

    private LanguageLessonStruct toLesson(DialogueTrainerConversationStruct dialogueTrainerConversationStruct) {

        ObjectArrayList<DialogueTrainerTurnStruct> turns = dialogueTrainerConversationStruct.getTurns();
        ObjectArrayList<LanguageLessonTurnStruct> lessonTurns = new ObjectArrayList<>();
        String card = DialogueSetting.DIALOGUE_TEXT_NONE;

        for (int i = 0; i < turns.size(); i++) {

            LessonStruct lessonStruct = findStanding(turns.get(i));

            if (lessonStruct == null)
                continue;

            card = lessonStruct.getCard();
            lessonTurns.add(new LanguageLessonTurnStruct(
                    lessonStruct.getHeard(), lessonStruct.getIntentName(), lessonStruct.getBrief(),
                    lessonStruct.getSpoken()));
        }

        return lessonTurns.isEmpty()
                ? null
                : new LanguageLessonStruct(card, lessonTurns.toArray(new LanguageLessonTurnStruct[0]));
    }

    private LessonStruct findStanding(DialogueTrainerTurnStruct dialogueTrainerTurnStruct) {

        ObjectArrayList<DialogueTrainerAnswerStruct> answers = dialogueTrainerTurnStruct.getAnswers();

        for (int i = answers.size() - 1; i >= 0; i--) {

            DialogueTrainerAnswerStruct dialogueTrainerAnswerStruct = answers.get(i);

            if (!dialogueTrainerAnswerStruct.isAwaiting() && !dialogueTrainerAnswerStruct.isRejected()
                    && dialogueTrainerAnswerStruct.getLesson().isWorded())
                return dialogueTrainerAnswerStruct.getLesson();
        }

        return null;
    }
}

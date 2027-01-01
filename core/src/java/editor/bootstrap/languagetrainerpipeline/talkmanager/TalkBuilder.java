package editor.bootstrap.languagetrainerpipeline.talkmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.languagepipeline.language.LanguageLessonStruct;
import application.bootstrap.languagepipeline.language.LanguageLessonTurnStruct;
import editor.bootstrap.languagetrainerpipeline.LanguageTrainerSetting;
import editor.bootstrap.languagetrainerpipeline.talk.TalkCourseStruct;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class TalkBuilder extends BuilderPackage {

    /*
     * Turns a file of training talks into what the language model learns from: each talk who the being is and its
     * turns, each turn what the player says and what it means, and, where an answer goes with it, how things stand,
     * what the being is doing, what it knows, the plain line it was given and the words it says it in. A talk marked to
     * be taught is learned at every training; the rest the model knows already and only rehearses.
     */

    // Build \\

    void build(File arpgFile, TalkCourseStruct talkCourseStruct) {

        ArpgArrayStruct talkArray =
                ArpgUtility.validateArray(ArpgUtility.loadObject(arpgFile), LanguageTrainerSetting.TALK_KEY_TALKS);

        for (int i = 0; i < talkArray.size(); i++) {

            ArpgObjectStruct talkArpg = talkArray.get(i).getAsObject();
            LanguageLessonStruct languageLessonStruct = buildTalk(talkArpg);

            if (ArpgUtility.getBoolean(talkArpg, LanguageTrainerSetting.TALK_KEY_TEACH, false))
                talkCourseStruct.getTaughtTalks().add(languageLessonStruct);
            else
                talkCourseStruct.getKnownTalks().add(languageLessonStruct);
        }
    }

    private LanguageLessonStruct buildTalk(ArpgObjectStruct talkArpg) {

        ArpgArrayStruct turnArray = ArpgUtility.validateArray(talkArpg, LanguageTrainerSetting.TALK_KEY_TURNS);
        LanguageLessonTurnStruct[] turns = new LanguageLessonTurnStruct[turnArray.size()];

        for (int i = 0; i < turns.length; i++)
            turns[i] = buildTurn(turnArray.get(i).getAsObject());

        return new LanguageLessonStruct(
                ArpgUtility.validateString(talkArpg, LanguageTrainerSetting.TALK_KEY_CARD), turns);
    }

    private LanguageLessonTurnStruct buildTurn(ArpgObjectStruct turnArpg) {

        String said = read(turnArpg, LanguageTrainerSetting.TALK_KEY_SAID);

        return new LanguageLessonTurnStruct(
                ArpgUtility.validateString(turnArpg, LanguageTrainerSetting.TALK_KEY_HEARD),
                ArpgUtility.validateString(turnArpg, LanguageTrainerSetting.TALK_KEY_MEANS),
                said.isEmpty() ? DialogueSetting.DIALOGUE_TEXT_NONE : buildBrief(turnArpg),
                said);
    }

    private String buildBrief(ArpgObjectStruct turnArpg) {

        String doing = read(turnArpg, LanguageTrainerSetting.TALK_KEY_DOING);
        String known = read(turnArpg, LanguageTrainerSetting.TALK_KEY_KNOWN);
        String line = read(turnArpg, LanguageTrainerSetting.TALK_KEY_LINE);

        return DialogueSetting.DIALOGUE_BRIEF_OPENING
                + ArpgUtility.validateString(turnArpg, LanguageTrainerSetting.TALK_KEY_STATE)
                + DialogueSetting.DIALOGUE_BRIEF_CLOSING
                + (doing.isEmpty() ? DialogueSetting.DIALOGUE_TEXT_NONE : ' ' + doing)
                + (known.isEmpty() ? DialogueSetting.DIALOGUE_TEXT_NONE
                : DialogueSetting.DIALOGUE_BRIEF_KNOWN + known)
                + (line.isEmpty() ? DialogueSetting.DIALOGUE_TEXT_NONE
                : DialogueSetting.DIALOGUE_BRIEF_TOLD + line);
    }

    // Utility \\

    private String read(ArpgObjectStruct turnArpg, String key) {
        return ArpgUtility.getString(turnArpg, key, DialogueSetting.DIALOGUE_TEXT_NONE);
    }
}

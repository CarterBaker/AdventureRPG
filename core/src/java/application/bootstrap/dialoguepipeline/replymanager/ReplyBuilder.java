package application.bootstrap.dialoguepipeline.replymanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.dialogue.DialogueLeanStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueResolverStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueVoice;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.phrasemanager.PhraseManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.reply.ReplyData;
import application.bootstrap.dialoguepipeline.reply.ReplyHandle;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.util.DialogueArpgUtility;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.socialclassmanager.SocialClassManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ReplyBuilder extends BuilderPackage {

    /*
     * Parses reply ARPG files and builds ReplyHandle instances. Each file lists its replies under a "replies" array,
     * each named by its "name" field: its "description", the "voice" it is said in, under "when" who may give it,
     * under "leans" who it comes naturally to — a "weight" of its own, one for each trait under "traits", each mood
     * under "moods" and each relation under "relations", and one each for "affinity", "morality" and "tone" — the
     * "lines" it can be worded as, the "affinity" giving it moves the replier's regard for the speaker by, the "moods"
     * it shifts in the replier, and the "action" it takes in the world. What another kind of file has a being say is
     * read the same way, under the name and with the action it is given. Bootstrap-only.
     */

    // Internal
    private ReplyManager replyManager;
    private PhraseManager phraseManager;
    private DialogueResolverStruct dialogueResolverStruct;

    // Internal \\

    @Override
    protected void get() {

        this.replyManager = get(ReplyManager.class);
        this.phraseManager = get(PhraseManager.class);
        this.dialogueResolverStruct = new DialogueResolverStruct(
                get(WordManager.class),
                get(TraitManager.class),
                get(MoodManager.class),
                get(RelationManager.class),
                get(ProfessionManager.class),
                get(SocialClassManager.class));
    }

    // Build \\

    ObjectArrayList<ReplyHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct replyArray = ArpgUtility.validateArray(rootArpg, DialogueSetting.REPLY_KEY_REPLIES);
        ObjectArrayList<ReplyHandle> replies = new ObjectArrayList<>();

        for (int i = 0; i < replyArray.size(); i++)
            replies.add(parseReply(replyArray.get(i).getAsObject(), arpgFile));

        return replies;
    }

    ReplyHandle build(ArpgObjectStruct replyArpg, String replyName, DialogueAction action, String owner) {

        int seed = DialogueFeatureUtility.hashName(replyName);
        float affinity = ArpgUtility.getFloat(replyArpg, DialogueSetting.REPLY_KEY_AFFINITY, 0f);

        if (Math.abs(affinity) > ProgressionSetting.AFFINITY_MAX)
            throwException(owner + " moves affinity by " + affinity + " — regard runs from -"
                    + ProgressionSetting.AFFINITY_MAX + " to " + ProgressionSetting.AFFINITY_MAX + ".");

        ReplyData replyData = new ReplyData(
                replyName,
                replyManager.registerReplyName(replyName),
                seed,
                ArpgUtility
                .getString(replyArpg, DialogueSetting.REPLY_KEY_DESCRIPTION, DialogueSetting.DIALOGUE_TEXT_NONE),
                ArpgUtility.getEnum(
                        replyArpg, DialogueSetting.REPLY_KEY_VOICE, DialogueVoice.class, DialogueVoice.TOLD),
                DialogueArpgUtility.parseCondition(replyArpg, dialogueResolverStruct, owner),
                parseLean(replyArpg, owner),
                DialogueArpgUtility.parseLines(
                        replyArpg, seed, dialogueResolverStruct, phraseManager::getPhraseIDFromPhraseName, owner),
                affinity,
                ProgressionArpgUtility
                .parseValueMap(replyArpg, DialogueSetting.REPLY_KEY_MOODS, dialogueResolverStruct::resolveMood, owner),
                action);

        ReplyHandle replyHandle = create(ReplyHandle.class);

        replyHandle.constructor(replyData);

        return replyHandle;
    }

    // Parse \\

    private ReplyHandle parseReply(ArpgObjectStruct replyArpg, File arpgFile) {

        String replyName = ArpgUtility.validateString(replyArpg, DialogueSetting.REPLY_KEY_NAME);

        return build(
                replyArpg, replyName,
                ArpgUtility.getEnum(
                        replyArpg, DialogueSetting.REPLY_KEY_ACTION, DialogueAction.class, DialogueAction.NONE),
                "Reply '" + replyName + "' in " + arpgFile.getPath());
    }

    private DialogueLeanStruct parseLean(ArpgObjectStruct replyArpg, String owner) {

        if (!ArpgUtility.hasObject(replyArpg, DialogueSetting.REPLY_KEY_LEANS))
            return DialogueLeanStruct.NONE;

        ArpgObjectStruct leanArpg = replyArpg.getAsObject(DialogueSetting.REPLY_KEY_LEANS);

        return new DialogueLeanStruct(
                ArpgUtility.getFloat(leanArpg, DialogueSetting.REPLY_KEY_WEIGHT, 0f),
                ProgressionArpgUtility
                .parseValueMap(leanArpg, DialogueSetting.REPLY_KEY_TRAITS, dialogueResolverStruct::resolveTrait, owner),
                ProgressionArpgUtility
                .parseValueMap(leanArpg, DialogueSetting.REPLY_KEY_MOODS, dialogueResolverStruct::resolveMood, owner),
                ProgressionArpgUtility
                .parseValueMap(leanArpg, DialogueSetting.REPLY_KEY_RELATIONS, dialogueResolverStruct::resolveRelation,
                owner),
                ArpgUtility.getFloat(leanArpg, DialogueSetting.REPLY_KEY_AFFINITY, 0f),
                ArpgUtility.getFloat(leanArpg, DialogueSetting.REPLY_KEY_MORALITY, 0f),
                ArpgUtility.getFloat(leanArpg, DialogueSetting.REPLY_KEY_TONE, 0f));
    }
}

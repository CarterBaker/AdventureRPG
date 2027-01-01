package application.bootstrap.dialoguepipeline.topicmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueResolverStruct;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.phrasemanager.PhraseManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.topic.TopicData;
import application.bootstrap.dialoguepipeline.topic.TopicHandle;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.util.DialogueArpgUtility;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.socialclassmanager.SocialClassManager;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TopicBuilder extends BuilderPackage {

    /*
     * Parses topic ARPG files and builds TopicHandle instances. Each file lists its topics under a "topics" array, each
     * named by its "name" field: the "display_name" it is shown by, the dictionary "words" that raise it, under "when"
     * who knows enough to speak of it, the "lines" they can say, and whether it is "private". Every word and phrase is
     * resolved here, so a topic naming an unknown one fails at boot. Bootstrap-only.
     */

    // Internal
    private TopicManager topicManager;
    private WordManager wordManager;
    private PhraseManager phraseManager;
    private DialogueResolverStruct dialogueResolverStruct;

    // Internal \\

    @Override
    protected void get() {

        this.topicManager = get(TopicManager.class);
        this.wordManager = get(WordManager.class);
        this.phraseManager = get(PhraseManager.class);
        this.dialogueResolverStruct = new DialogueResolverStruct(
                wordManager,
                get(TraitManager.class),
                get(MoodManager.class),
                get(RelationManager.class),
                get(ProfessionManager.class),
                get(SocialClassManager.class));
    }

    // Build \\

    ObjectArrayList<TopicHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct topicArray = ArpgUtility.validateArray(rootArpg, DialogueSetting.TOPIC_KEY_TOPICS);
        ObjectArrayList<TopicHandle> topics = new ObjectArrayList<>();

        for (int i = 0; i < topicArray.size(); i++)
            topics.add(parseTopic(topicArray.get(i).getAsObject(), arpgFile));

        return topics;
    }

    // Parse \\

    private TopicHandle parseTopic(ArpgObjectStruct topicArpg, File arpgFile) {

        String topicName = ArpgUtility.validateString(topicArpg, DialogueSetting.TOPIC_KEY_NAME);
        String owner = "Topic '" + topicName + "' in " + arpgFile.getPath();
        String[] wordNames = DialogueArpgUtility.parseStrings(topicArpg, DialogueSetting.TOPIC_KEY_WORDS);
        int[] wordIDs = new int[wordNames.length];
        int seed = DialogueFeatureUtility.hashName(topicName);

        if (wordNames.length == 0)
            throwException(owner + " needs at least one dictionary word under \"words\" to raise it.");

        for (int i = 0; i < wordIDs.length; i++)
            wordIDs[i] = wordManager.getWordIDFromWordName(wordNames[i]);

        TopicData topicData = new TopicData(
                topicName,
                topicManager.registerTopicName(topicName),
                seed,
                ArpgUtility.getString(topicArpg, DialogueSetting.TOPIC_KEY_DISPLAY_NAME, topicName),
                ArpgUtility.getBoolean(topicArpg, DialogueSetting.TOPIC_KEY_PRIVATE, false),
                wordIDs,
                DialogueArpgUtility.parseCondition(topicArpg, dialogueResolverStruct, owner),
                DialogueArpgUtility.parseLines(
                        topicArpg, seed, dialogueResolverStruct, phraseManager::getPhraseIDFromPhraseName, owner));

        TopicHandle topicHandle = create(TopicHandle.class);

        topicHandle.constructor(topicData);

        return topicHandle;
    }
}

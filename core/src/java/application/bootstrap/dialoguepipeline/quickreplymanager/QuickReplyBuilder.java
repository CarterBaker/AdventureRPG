package application.bootstrap.dialoguepipeline.quickreplymanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.quickreply.QuickReplyData;
import application.bootstrap.dialoguepipeline.quickreply.QuickReplyHandle;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.util.DialogueArpgUtility;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.dialoguepipeline.util.DialogueResolverStruct;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.dialoguepipeline.wordmanager.WordManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class QuickReplyBuilder extends BuilderPackage {

    /*
     * Parses quick reply ARPG files and builds QuickReplyHandle instances.
     * Each file lists its lines under a "quick_replies" array, each named by
     * its "name" field: the "text" said, at most QUICK_REPLY_LENGTH_MAX long
     * and naming only values of the talk in angle brackets, the occasions it
     * comes "after" — "opening" for a talk's first words, or the intents it
     * follows; any turn when it names none — the "topics" it suits, its
     * "weight" and under "when" who it may be said to. Every name is
     * resolved here, so a line naming an unknown intent, topic or value fails
     * at boot. Bootstrap-only.
     */

    // Internal
    private QuickReplyManager quickReplyManager;
    private IntentManager intentManager;
    private TopicManager topicManager;
    private DialogueResolverStruct resolver;

    // Base \\

    @Override
    protected void get() {

        this.quickReplyManager = get(QuickReplyManager.class);
        this.intentManager = get(IntentManager.class);
        this.topicManager = get(TopicManager.class);
        this.resolver = new DialogueResolverStruct(
                get(WordManager.class),
                get(TraitManager.class),
                get(MoodManager.class),
                get(RelationManager.class),
                get(ProfessionManager.class));
    }

    // Build \\

    ObjectArrayList<QuickReplyHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct quickReplyArray = ArpgUtility.validateArray(rootArpg, "quick_replies");
        ObjectArrayList<QuickReplyHandle> quickReplies = new ObjectArrayList<>();

        for (int i = 0; i < quickReplyArray.size(); i++)
            quickReplies.add(parseQuickReply(quickReplyArray.get(i).getAsObject(), arpgFile));

        return quickReplies;
    }

    // Parse \\

    private QuickReplyHandle parseQuickReply(ArpgObjectStruct quickReplyArpg, File arpgFile) {

        String quickReplyName = ArpgUtility.validateString(quickReplyArpg, "name");
        String owner = "Quick reply '" + quickReplyName + "' in " + arpgFile.getPath();
        String text = ArpgUtility.validateString(quickReplyArpg, "text");
        String[] afterNames = DialogueArpgUtility.parseStrings(quickReplyArpg, "after");
        float weight = ArpgUtility.getFloat(quickReplyArpg, "weight", EngineSetting.DIALOGUE_LINE_WEIGHT_DEFAULT);

        if (quickReplyName.startsWith(EngineSetting.QUICK_REPLY_OWN_PREFIX))
            throwException(owner + " is named as a player's own line — no quick reply's name may begin with \""
                    + EngineSetting.QUICK_REPLY_OWN_PREFIX + "\".");

        if (weight <= 0f)
            throwException(owner + " has a \"weight\" of " + weight + " — a weight must be above 0.");

        validateText(text, owner);

        QuickReplyData quickReplyData = new QuickReplyData(
                quickReplyName,
                quickReplyManager.registerQuickReplyName(quickReplyName),
                DialogueFeatureUtility.hashName(quickReplyName),
                text,
                afterNames.length > 0 ? afterNames[0] : EngineSetting.QUICK_REPLY_OCCASION_ANY,
                isOpening(afterNames),
                parseIntents(afterNames, owner),
                parseTopics(DialogueArpgUtility.parseStrings(quickReplyArpg, "topics")),
                weight,
                DialogueArpgUtility.parseCondition(quickReplyArpg, resolver, owner));

        QuickReplyHandle quickReplyHandle = create(QuickReplyHandle.class);
        quickReplyHandle.constructor(quickReplyData);

        return quickReplyHandle;
    }

    // Words of the length a quick reply may run, every angle bracket naming a value of the talk
    private void validateText(String text, String owner) {

        if (text.isBlank() || text.length() > EngineSetting.QUICK_REPLY_LENGTH_MAX)
            throwException(owner + " says \"" + text + "\" — a quick reply's \"text\" runs from 1 to "
                    + EngineSetting.QUICK_REPLY_LENGTH_MAX + " characters.");

        int open = text.indexOf(EngineSetting.DIALOGUE_LINE_VALUE_OPEN);

        while (open != EngineSetting.INDEX_NOT_FOUND) {

            if (DialogueTextUtility.readValue(text, open) == null)
                throwException(owner + " writes an angle bracket in \"" + text
                        + "\" that names no value of the talk (player, name, title or subject).");

            open = text.indexOf(EngineSetting.DIALOGUE_LINE_VALUE_OPEN, open + 1);
        }
    }

    // Occasions \\

    private boolean isOpening(String[] afterNames) {

        for (int i = 0; i < afterNames.length; i++)
            if (afterNames[i].equals(EngineSetting.QUICK_REPLY_OCCASION_OPENING))
                return true;

        return false;
    }

    // The intents the line follows, every occasion but the opening; an event is never heard from a speaker, so a
    // line never follows one
    private short[] parseIntents(String[] afterNames, String owner) {

        int count = 0;

        for (int i = 0; i < afterNames.length; i++)
            count += afterNames[i].equals(EngineSetting.QUICK_REPLY_OCCASION_OPENING) ? 0 : 1;

        short[] intentIDs = new short[count];
        int index = 0;

        for (int i = 0; i < afterNames.length; i++) {

            if (afterNames[i].equals(EngineSetting.QUICK_REPLY_OCCASION_OPENING))
                continue;

            short intentID = intentManager.getIntentIDFromIntentName(afterNames[i]);

            if (intentManager.getIntentHandleFromIntentID(intentID).isEvent())
                throwException(owner + " comes after the event intent '" + afterNames[i]
                        + "' — a speaker never says an event, so nothing follows one.");

            intentIDs[index++] = intentID;
        }

        return intentIDs;
    }

    private short[] parseTopics(String[] topicNames) {

        short[] topicIDs = new short[topicNames.length];

        for (int i = 0; i < topicIDs.length; i++)
            topicIDs[i] = topicManager.getTopicIDFromTopicName(topicNames[i]);

        return topicIDs;
    }
}

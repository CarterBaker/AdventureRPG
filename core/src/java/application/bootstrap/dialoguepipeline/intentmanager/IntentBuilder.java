package application.bootstrap.dialoguepipeline.intentmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.intent.IntentData;
import application.bootstrap.dialoguepipeline.intent.IntentHandle;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.util.DialogueArpgUtility;
import application.bootstrap.dialoguepipeline.util.DialogueFeatureUtility;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class IntentBuilder extends BuilderPackage {

    /*
     * Parses intent ARPG files and builds IntentHandle instances. Each file lists its intents under an "intents" array,
     * each named by its "name" field: its "description", the "examples" of how it is said that the understanding model
     * first learns it from, the "affinity" being told it moves the listener's regard for the speaker by, the "moods" it
     * shifts in the listener, the "deed" saying it to a living being is, and the "replies" it can be answered with. An
     * "event" intent is never heard from words, so it takes no examples, and a "naming" one is said giving a name, so
     * it is never an event. The "signs" are words that settle a grave intent wherever they are said, small letters
     * without apostrophes. Every intent needs a reply, and every one but an event and the intent the engine falls back
     * on when it cannot tell what was meant needs an example. Bootstrap-only.
     */

    // Internal
    private IntentManager intentManager;
    private ReplyManager replyManager;
    private MoodManager moodManager;
    private DeedManager deedManager;

    // Internal \\

    @Override
    protected void get() {

        this.intentManager = get(IntentManager.class);
        this.replyManager = get(ReplyManager.class);
        this.moodManager = get(MoodManager.class);
        this.deedManager = get(DeedManager.class);
    }

    // Build \\

    ObjectArrayList<IntentHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct intentArray = ArpgUtility.validateArray(rootArpg, DialogueSetting.INTENT_KEY_INTENTS);
        ObjectArrayList<IntentHandle> intents = new ObjectArrayList<>();

        for (int i = 0; i < intentArray.size(); i++)
            intents.add(parseIntent(intentArray.get(i).getAsObject(), arpgFile));

        return intents;
    }

    // Parse \\

    private IntentHandle parseIntent(ArpgObjectStruct intentArpg, File arpgFile) {

        String intentName = ArpgUtility.validateString(intentArpg, DialogueSetting.INTENT_KEY_NAME);
        String owner = "Intent '" + intentName + "' in " + arpgFile.getPath();
        String[] examples = DialogueArpgUtility.parseStrings(intentArpg, DialogueSetting.INTENT_KEY_EXAMPLES);
        short[] replyIDs = ProgressionArpgUtility.parseNames(
                intentArpg, DialogueSetting.INTENT_KEY_REPLIES, replyManager::getReplyIDFromReplyName);
        float affinity = ArpgUtility.getFloat(intentArpg, DialogueSetting.INTENT_KEY_AFFINITY, 0f);
        boolean event = ArpgUtility.getBoolean(intentArpg, DialogueSetting.INTENT_KEY_EVENT, false);
        boolean naming = ArpgUtility.getBoolean(intentArpg, DialogueSetting.INTENT_KEY_NAMING, false);
        String deedName = ArpgUtility.getString(
                intentArpg, DialogueSetting.INTENT_KEY_DEED, DialogueSetting.DIALOGUE_TEXT_NONE);

        if (examples.length == 0 && !event && !intentName.equals(DialogueSetting.DIALOGUE_INTENT_CONFUSED))
            throwException(owner + " needs at least one example under \"examples\" to be learned from.");

        if (examples.length > 0 && event)
            throwException(owner + " is an event, never heard from words, and takes no \"examples\".");

        if (naming && event)
            throwException(owner + " is an event, never said in words, so it cannot be \"naming\".");

        if (replyIDs.length == 0)
            throwException(owner + " needs at least one reply under \"replies\".");

        if (Math.abs(affinity) > ProgressionSetting.AFFINITY_MAX)
            throwException(owner + " moves affinity by " + affinity + " — regard runs from -"
                    + ProgressionSetting.AFFINITY_MAX + " to " + ProgressionSetting.AFFINITY_MAX + ".");

        IntentData intentData = new IntentData(
                intentName,
                intentManager.registerIntentName(intentName),
                DialogueFeatureUtility.hashName(intentName),
                ArpgUtility
                .getString(intentArpg, DialogueSetting.INTENT_KEY_DESCRIPTION, DialogueSetting.DIALOGUE_TEXT_NONE),
                event,
                naming,
                examples,
                DialogueArpgUtility.parseStrings(intentArpg, DialogueSetting.INTENT_KEY_SIGNS),
                affinity,
                ProgressionArpgUtility
                .parseValueMap(intentArpg, DialogueSetting.INTENT_KEY_MOODS, moodManager::getMoodIDFromMoodName, owner),
                deedName.isEmpty() ? EngineSetting.REGISTRY_RESERVED_ID : deedManager.getDeedIDFromDeedName(deedName),
                replyIDs);

        IntentHandle intentHandle = create(IntentHandle.class);

        intentHandle.constructor(intentData);

        return intentHandle;
    }
}

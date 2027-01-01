package application.bootstrap.dialoguepipeline.dialoguemanager;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueProfileStruct;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.scenario.ScenarioHandle;
import application.bootstrap.dialoguepipeline.scenariomanager.ScenarioManager;
import application.bootstrap.dialoguepipeline.trait.TraitHandle;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.verdict.VerdictHandle;
import application.bootstrap.dialoguepipeline.verdictmanager.VerdictManager;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.loremanager.LoreManager;
import application.bootstrap.progressionpipeline.profession.ProfessionHandle;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class TrainerTalkSystem extends SystemPackage {

    /*
     * Holds the trainer's practice talks over the console. Each line typed is
     * said to the being of the scenario in hand through DialogueManager, and
     * its answer is printed with how the line was understood, the reply
     * chosen and how the being's regard moved. A line opening with a slash is
     * a command: a verdict's name judges the last answer and teaches it at
     * once, meant and better correct what was understood and what was
     * answered, why shows how the last turn was weighed, undo takes the last
     * lesson back, scenario starts a talk with another being, and save and
     * quit write the lessons. It reads one line a frame, waiting on the
     * console, and closes the engine when the trainer quits or the console
     * ends.
     */

    // Internal
    private DialogueManager dialogueManager;
    private IntentManager intentManager;
    private ReplyManager replyManager;
    private TraitManager traitManager;
    private MoodManager moodManager;
    private ProfessionManager professionManager;
    private VerdictManager verdictManager;
    private ScenarioManager scenarioManager;
    private LoreManager loreManager;

    // Console
    private PrintStream console;
    private BufferedReader input;

    // Talk
    private DialogueExchangeInstance dialogueExchangeInstance;
    private LoreHearerStruct loreHearerStruct;
    private long identity;
    private short scenarioID;
    private boolean answered;

    // Internal \\

    @Override
    protected void create() {
        this.loreHearerStruct = new LoreHearerStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.dialogueManager = get(DialogueManager.class);
        this.intentManager = get(IntentManager.class);
        this.replyManager = get(ReplyManager.class);
        this.traitManager = get(TraitManager.class);
        this.moodManager = get(MoodManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.verdictManager = get(VerdictManager.class);
        this.scenarioManager = get(ScenarioManager.class);
        this.loreManager = get(LoreManager.class);
    }

    @Override
    protected void update() {

        if (dialogueExchangeInstance == null)
            open();

        console.print(DialogueSetting.TRAINER_TEXT_PROMPT);
        console.flush();

        String line = readLine();

        if (line == null) {
            quit();
            return;
        }

        line = line.trim();

        if (line.startsWith(DialogueSetting.TRAINER_COMMAND_PREFIX))
            command(line.substring(DialogueSetting.TRAINER_COMMAND_PREFIX.length()));
        else if (!line.isEmpty())
            say(line);
    }

    private void open() {

        this.dialogueExchangeInstance = dialogueManager.createExchange();

        console.print(DialogueSetting.TRAINER_TEXT_HELP);
        begin((short) (EngineSetting.REGISTRY_RESERVED_ID + 1));
    }

    private String readLine() {
        try {
            return input.readLine();
        } catch (IOException exception) {
            return null;
        }
    }

    // Talk \\

    private void begin(short scenarioID) {

        ScenarioHandle scenarioHandle = scenarioManager.getScenarioHandleFromScenarioID(scenarioID);
        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getProfile();
        short[] traitIDs = scenarioHandle.getTraitIDs();
        ValueMapStruct moodLevelsValueMapStruct = scenarioHandle.getMoodLevels();
        short professionID = scenarioHandle.getProfessionID();

        this.identity = System.nanoTime();
        this.scenarioID = scenarioID;
        this.answered = false;

        dialogueExchangeInstance.begin(identity);
        dialogueProfileStruct.clear();
        dialogueProfileStruct.setName(scenarioHandle.getListenerName());
        dialogueProfileStruct.setSpeakerName(scenarioHandle.getSpeakerName());
        dialogueProfileStruct.setProfessionID(professionID);
        dialogueProfileStruct.setAffinity(scenarioHandle.getAffinity());
        dialogueProfileStruct.setMorality(scenarioHandle.getMorality());
        dialogueProfileStruct.setRelationID(scenarioHandle.getRelationID());

        if (professionID != EngineSetting.REGISTRY_RESERVED_ID) {

            ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionID(professionID);

            dialogueProfileStruct.setTitle(professionHandle.getDisplayName());
            dialogueProfileStruct.setSocialClassID(professionHandle.getSocialClassID());
        }

        for (int i = 0; i < traitIDs.length; i++) {

            TraitHandle traitHandle = traitManager.getTraitHandleFromTraitID(traitIDs[i]);

            dialogueProfileStruct.addTrait(traitHandle.getTraitID(), traitHandle.isWordless());
        }

        for (int i = 0; i < moodLevelsValueMapStruct.size(); i++)
            dialogueProfileStruct.setMoodLevel(moodLevelsValueMapStruct.getID(i), moodLevelsValueMapStruct.getValue(i));

        console.printf(
                DialogueSetting.TRAINER_TEXT_SCENARIO_FORMAT,
                scenarioHandle.getDisplayName(),
                scenarioHandle.getDescription());
    }

    private void say(String line) {

        DialogueProfileStruct dialogueProfileStruct = dialogueExchangeInstance.getProfile();

        dialogueExchangeInstance.getHeard().setLength(0);
        dialogueExchangeInstance.getHeard()
                .append(line, 0, Math.min(line.length(), DialogueSetting.DIALOGUE_HEARD_MAX_LENGTH));
        dialogueExchangeInstance.getMatters().clear();
        loreHearerStruct.set(
                identity, dialogueProfileStruct.getProfessionID(), dialogueProfileStruct.getAffinity(), null);
        loreManager.brief(dialogueExchangeInstance, loreHearerStruct);
        dialogueProfileStruct.setMatters(dialogueExchangeInstance.getMatters().getMask());
        dialogueManager.converse(dialogueExchangeInstance);
        this.answered = true;

        console.printf(
                DialogueSetting.TRAINER_TEXT_SAID_FORMAT,
                dialogueExchangeInstance.getSaid().length() > 0
                        ? dialogueExchangeInstance.getSaid()
                        : DialogueSetting.TRAINER_TEXT_SAID_NOTHING);
        console.printf(
                DialogueSetting.TRAINER_TEXT_TURN_FORMAT,
                intentManager.getIntentHandleFromIntentID(dialogueExchangeInstance.getIntentID()).getIntentName(),
                dialogueExchangeInstance.getConfidence() * DialogueSetting.TRAINER_PERCENT,
                resolveReplyName(dialogueExchangeInstance.getReplyID()),
                dialogueExchangeInstance.getAffinityShift(),
                dialogueProfileStruct.getAffinity(),
                resolveMoodName(dialogueProfileStruct.getDominantMoodID()));
    }

    private String resolveReplyName(short replyID) {
        return replyID == EngineSetting.REGISTRY_RESERVED_ID
                ? DialogueSetting.TRAINER_TEXT_SAID_NOTHING
                : replyManager.getReplyHandleFromReplyID(replyID).getReplyName();
    }

    private String resolveMoodName(short moodID) {
        return moodID == EngineSetting.REGISTRY_RESERVED_ID
                ? DialogueSetting.DIALOGUE_MOOD_CALM
                : moodManager.getMoodHandleFromMoodID(moodID).getMoodName();
    }

    // Commands \\

    private void command(String line) {

        int space = line.indexOf(' ');
        String name = space == EngineSetting.INDEX_NOT_FOUND ? line : line.substring(0, space);
        String argument = space == EngineSetting.INDEX_NOT_FOUND ? DialogueSetting.DIALOGUE_TEXT_NONE
                : line.substring(space + 1).trim();

        switch (name) {
            case DialogueSetting.TRAINER_COMMAND_HELP -> console.print(DialogueSetting.TRAINER_TEXT_HELP);
            case DialogueSetting.TRAINER_COMMAND_SCENARIOS -> listScenarios();
            case DialogueSetting.TRAINER_COMMAND_VERDICTS -> listVerdicts();
            case DialogueSetting.TRAINER_COMMAND_INTENTS -> listIntents();
            case DialogueSetting.TRAINER_COMMAND_REPLIES -> listReplies();
            case DialogueSetting.TRAINER_COMMAND_SCENARIO -> chooseScenario(argument);
            case DialogueSetting.TRAINER_COMMAND_RESET -> begin(scenarioID);
            case DialogueSetting.TRAINER_COMMAND_WHY -> explain();
            case DialogueSetting.TRAINER_COMMAND_MEANT -> correctIntent(argument);
            case DialogueSetting.TRAINER_COMMAND_BETTER -> correctReply(argument);
            case DialogueSetting.TRAINER_COMMAND_UNDO -> console.println(dialogueManager.forgetLesson()
                    ? DialogueSetting.TRAINER_TEXT_FORGOTTEN
                    : DialogueSetting.TRAINER_TEXT_NOTHING_TO_FORGET);
            case DialogueSetting.TRAINER_COMMAND_SAVE -> save();
            case DialogueSetting.TRAINER_COMMAND_QUIT -> quit();
            default -> judge(name);
        }
    }

    private void chooseScenario(String scenarioName) {

        if (!scenarioManager.hasScenario(scenarioName)) {
            console.printf(
                    DialogueSetting.TRAINER_TEXT_UNKNOWN_FORMAT,
                    DialogueSetting.TRAINER_TEXT_UNKNOWN_SCENARIO,
                    scenarioName);
            return;
        }

        begin(scenarioManager.getScenarioIDFromScenarioName(scenarioName));
    }

    // Verdicts \\

    private void judge(String verdictName) {

        if (!verdictManager.hasVerdict(verdictName)) {
            console.printf(
                    DialogueSetting.TRAINER_TEXT_UNKNOWN_FORMAT,
                    DialogueSetting.TRAINER_TEXT_UNKNOWN_COMMAND,
                    verdictName);
            return;
        }

        VerdictHandle verdictHandle = verdictManager.getVerdictHandleFromVerdictName(verdictName);

        learn(
                verdictName,
                verdictHandle.getUnderstanding(),
                verdictHandle.getResponse(),
                verdictHandle.getWording(),
                dialogueExchangeInstance.getIntentID(),
                EngineSetting.REGISTRY_RESERVED_ID);
    }

    private void correctIntent(String intentName) {

        if (!intentManager.hasIntent(intentName)) {
            console.printf(
                    DialogueSetting.TRAINER_TEXT_UNKNOWN_FORMAT,
                    DialogueSetting.TRAINER_TEXT_UNKNOWN_INTENT,
                    intentName);
            return;
        }

        learn(
                DialogueSetting.TRAINER_VERDICT_MEANT,
                DialogueSetting.TRAINER_VERDICT_WORTH_FULL,
                DialogueSetting.TRAINER_VERDICT_WORTH_NONE,
                DialogueSetting.TRAINER_VERDICT_WORTH_NONE,
                intentManager.getIntentIDFromIntentName(intentName),
                EngineSetting.REGISTRY_RESERVED_ID);
    }

    private void correctReply(String replyName) {

        if (!replyManager.hasReply(replyName)) {
            console.printf(
                    DialogueSetting.TRAINER_TEXT_UNKNOWN_FORMAT,
                    DialogueSetting.TRAINER_TEXT_UNKNOWN_REPLY,
                    replyName);
            return;
        }

        learn(
                DialogueSetting.TRAINER_VERDICT_BETTER,
                DialogueSetting.TRAINER_VERDICT_WORTH_NONE,
                DialogueSetting.TRAINER_VERDICT_WORTH_NONE,
                DialogueSetting.TRAINER_VERDICT_WORTH_NONE,
                dialogueExchangeInstance.getIntentID(),
                replyManager.getReplyIDFromReplyName(replyName));
    }

    private void learn(
            String verdictName,
            float understanding,
            float response,
            float wording,
            short intentID,
            short betterReplyID) {

        if (!answered) {
            console.println(DialogueSetting.TRAINER_TEXT_NOTHING_TO_JUDGE);
            return;
        }

        dialogueManager.judge(
                dialogueExchangeInstance, verdictName, understanding, response, wording, intentID, betterReplyID);
        console.printf(DialogueSetting.TRAINER_TEXT_LEARNED_FORMAT, verdictName, dialogueManager.getLessonCount());
    }

    private void explain() {

        if (!answered) {
            console.println(DialogueSetting.TRAINER_TEXT_NOTHING_TO_JUDGE);
            return;
        }

        for (int i = 0; i < dialogueExchangeInstance.getCandidateCount(); i++)
            console.printf(
                    DialogueSetting.TRAINER_TEXT_WHY_FORMAT,
                    resolveReplyName(dialogueExchangeInstance.getCandidateIDs()[i]),
                    dialogueExchangeInstance.getCandidateShares()[i] * DialogueSetting.TRAINER_PERCENT);
    }

    // Lists \\

    private void listScenarios() {
        for (short id = EngineSetting.REGISTRY_RESERVED_ID + 1; id < scenarioManager.getScenarioIDCount(); id++) {

            ScenarioHandle scenarioHandle = scenarioManager.getScenarioHandleFromScenarioID(id);

            console.printf(
                    DialogueSetting.TRAINER_TEXT_ENTRY_FORMAT,
                    scenarioHandle.getScenarioName(),
                    scenarioHandle.getDescription());
        }
    }

    private void listVerdicts() {
        for (short id = EngineSetting.REGISTRY_RESERVED_ID + 1; id < verdictManager.getVerdictIDCount(); id++) {

            VerdictHandle verdictHandle = verdictManager.getVerdictHandleFromVerdictID(id);

            console.printf(
                    DialogueSetting.TRAINER_TEXT_ENTRY_FORMAT,
                    DialogueSetting.TRAINER_COMMAND_PREFIX + verdictHandle.getVerdictName(),
                    verdictHandle.getDescription());
        }
    }

    private void listIntents() {
        for (short id = EngineSetting.REGISTRY_RESERVED_ID + 1; id < intentManager.getIntentIDCount(); id++)
            console.printf(
                    DialogueSetting.TRAINER_TEXT_ENTRY_FORMAT,
                    intentManager.getIntentHandleFromIntentID(id).getIntentName(),
                    intentManager.getIntentHandleFromIntentID(id).getDescription());
    }

    private void listReplies() {
        for (short id = EngineSetting.REGISTRY_RESERVED_ID + 1; id < replyManager.getReplyIDCount(); id++)
            console.printf(
                    DialogueSetting.TRAINER_TEXT_ENTRY_FORMAT,
                    replyManager.getReplyHandleFromReplyID(id).getReplyName(),
                    replyManager.getReplyHandleFromReplyID(id).getDescription());
    }

    // Save \\

    private void save() {
        if (dialogueManager.saveLessons())
            console.printf(DialogueSetting.TRAINER_TEXT_SAVED_FORMAT, dialogueManager.getLessonCount());
        else
            console.println(DialogueSetting.TRAINER_TEXT_SAVE_FAILED);
    }

    private void quit() {

        save();
        internal.windowPlatform.exit();
    }

    // Accessible \\

    public void bindConsole(PrintStream console, BufferedReader input) {

        this.console = console;
        this.input = input;
    }
}

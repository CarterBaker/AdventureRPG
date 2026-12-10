package application.bootstrap.entitypipeline.npcmanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcSpeechStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcSpeechBranch extends BranchPackage {

    /*
     * What residents say aloud for NpcManager, over their heads rather than in
     * a talk. say() hangs a line over a being for NPC_SPEECH_SECONDS in one of
     * NPC_SPEECH_MAX reused slots: the being's own when it is already saying
     * something, else a free one, else the one nearest its end. bark() holds
     * a turn on an event intent through DialogueManager.react(), so what a
     * resident calls out is chosen and worded by the same models as talk.
     * Every NPC_BARK_CHECK_SECONDS each calm resident free of talk whose
     * greeting has come due may greet the nearest player it sees within
     * NPC_BARK_REACH_BLOCKS, and cry() lets a struck resident cry out at
     * whatever struck it, each then waiting its own while before it does so
     * again.
     */

    // Internal
    private NpcTableStruct residents;
    private DialogueManager dialogueManager;
    private IntentManager intentManager;
    private NpcManager npcManager;
    private NpcPerceptionBranch npcPerceptionBranch;

    // Speech
    private NpcSpeechStruct[] speeches;
    private DialogueExchangeStruct exchange;
    private float checkSeconds;

    // Base \\

    @Override
    protected void create() {

        // Speech
        this.speeches = new NpcSpeechStruct[EngineSetting.NPC_SPEECH_MAX];

        for (int i = 0; i < speeches.length; i++)
            speeches[i] = new NpcSpeechStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.residents = get(NpcManager.class).getResidents();
        this.dialogueManager = get(DialogueManager.class);
        this.intentManager = get(IntentManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
    }

    @Override
    protected void awake() {

        // Speech
        this.exchange = dialogueManager.createExchange();
    }

    // Update \\

    void advance(float deltaTime) {

        for (int i = 0; i < speeches.length; i++)
            speeches[i].advance(deltaTime);

        for (int i = 0; i < residents.getCount(); i++)
            residents.advanceSpeech(residents.get(i), deltaTime);

        this.checkSeconds -= deltaTime;

        if (checkSeconds > 0f)
            return;

        this.checkSeconds = EngineSetting.NPC_BARK_CHECK_SECONDS;

        for (int i = 0; i < residents.getCount(); i++)
            greet(residents.get(i));
    }

    // A calm resident free of talk whose greeting is due may greet the nearest player it sees within reach
    private void greet(int resident) {

        if (!residents.isBarkDue(resident) || residents.isFallen(resident) || residents.isTalking(resident)
                || !residents.getMind(resident).isPeaceful()
                || ThreadLocalRandom.current().nextFloat() >= EngineSetting.NPC_BARK_CHANCE)
            return;

        EntityInstance player = npcPerceptionBranch.findPlayer(resident, EngineSetting.NPC_BARK_REACH_BLOCKS);

        if (player == null)
            return;

        residents.setBarkSeconds(resident, EngineSetting.NPC_BARK_COOLDOWN_SECONDS);
        bark(resident, player, intentManager.getNoticedIntentID());
    }

    // Speech \\

    // A struck resident cries out at whatever struck it, unless it cried out a moment ago
    void cry(int resident, EntityInstance source) {

        if (!residents.isCryDue(resident))
            return;

        residents.setCrySeconds(resident, EngineSetting.NPC_STRUCK_BARK_COOLDOWN_SECONDS);
        bark(resident, source, intentManager.getStruckIntentID());
    }

    // The resident's answer to an event worded and hung over its head; the exchange holds the turn until the next
    DialogueExchangeStruct bark(int resident, EntityInstance other, short intentID) {

        exchange.begin(ThreadLocalRandom.current().nextLong());
        dialogueManager.react(
                exchange, residents.getEntityInstance(resident), other, intentID, EngineSetting.REGISTRY_RESERVED_ID);
        say(residents.getEntityInstance(resident), exchange.getSaid());

        return exchange;
    }

    // A line hung over a being's head: in its own slot when it is already speaking, else a free one, else the one
    // nearest its end
    void say(EntityInstance speaker, CharSequence line) {

        NpcSpeechStruct chosen = speeches[0];

        for (int i = 0; i < speeches.length; i++) {

            NpcSpeechStruct speech = speeches[i];

            if (speech.getSpeaker() == speaker) {
                chosen = speech;
                break;
            }

            if (speech.getSeconds() < chosen.getSeconds())
                chosen = speech;
        }

        chosen.say(speaker, line, EngineSetting.NPC_SPEECH_SECONDS);
    }

    // A being leaving the world stops saying whatever it was saying
    void silence(EntityInstance speaker) {

        for (int i = 0; i < speeches.length; i++)
            if (speeches[i].getSpeaker() == speaker)
                speeches[i].silence();
    }

    // Accessible \\

    NpcSpeechStruct[] getSpeeches() {
        return speeches;
    }
}

package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcSpeechStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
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
     * In every window of NPC_BARK_CHECK_SECONDS of game time each calm
     * resident free of talk whose greeting has come due may greet the nearest
     * player it sees within NPC_BARK_REACH_BLOCKS: its draw for the window, by
     * the two identities, falls under NPC_BARK_CHANCE times its sociability,
     * raised by how well it thinks of the player and lowered by how ill. cry()
     * lets a struck resident cry out at whatever struck it, each then waiting
     * its own while before it does so again. Every line's rolls are drawn
     * from the two beings, the intent and the window, so the same being says
     * the same thing at the same time whenever watched.
     */

    // Internal
    private NpcTableStruct residents;
    private DialogueManager dialogueManager;
    private IntentManager intentManager;
    private NpcManager npcManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcLifeBranch npcLifeBranch;
    private ProgressionManager progressionManager;

    // Speech
    private NpcSpeechStruct[] speeches;
    private DialogueExchangeStruct exchange;
    private long checkWindow;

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
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    @Override
    protected void awake() {

        // Speech
        this.exchange = dialogueManager.createExchange();
        this.checkWindow = Long.MIN_VALUE;
    }

    // Update \\

    void advance(float deltaTime) {

        for (int i = 0; i < speeches.length; i++)
            speeches[i].advance(deltaTime);

        for (int i = 0; i < residents.getCount(); i++)
            residents.advanceSpeech(residents.get(i), deltaTime);

        long window = npcLifeBranch.resolveWindow(EngineSetting.NPC_BARK_CHECK_SECONDS);

        if (window == checkWindow)
            return;

        this.checkWindow = window;

        for (int i = 0; i < residents.getCount(); i++)
            greet(residents.get(i), window);
    }

    // A calm resident free of talk whose greeting is due may greet the nearest player it sees within reach, as its
    // nature and its regard for the player have it
    private void greet(int resident, long window) {

        if (!residents.isBarkDue(resident) || residents.isFallen(resident) || residents.isTalking(resident)
                || !residents.getMind(resident).isPeaceful())
            return;

        EntityInstance player = npcPerceptionBranch.findPlayer(resident, EngineSetting.NPC_BARK_REACH_BLOCKS);

        if (player == null || !isMinded(resident, player, window))
            return;

        residents.setBarkSeconds(resident, EngineSetting.NPC_BARK_COOLDOWN_SECONDS);
        bark(resident, player, intentManager.getNoticedIntentID());
    }

    // True when a resident's draw for a window falls under the chance its nature and its regard for a player make
    // of greeting it
    private boolean isMinded(int resident, EntityInstance player, long window) {

        EntityInstance entity = residents.getEntityInstance(resident);
        float regard = progressionManager.getOpinion(entity, player) / EngineSetting.AFFINITY_MAX;
        float chance = EngineSetting.NPC_BARK_CHANCE * dialogueManager.resolveSociability(entity)
                * Math.max(0f, 1f + regard * EngineSetting.NPC_GREET_REGARD_SHARE);

        return npcLifeBranch.drawAt(
                entity.getConductHandle().getIdentity() ^ player.getConductHandle().getIdentity(),
                EngineSetting.NPC_GREET_SALT,
                window) < chance;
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

        exchange.begin((residents.getEntityInstance(resident).getConductHandle().getIdentity()
                ^ other.getConductHandle().getIdentity() ^ (intentID * EngineSetting.NPC_SPEECH_SALT))
                + npcLifeBranch.resolveWindow(EngineSetting.NPC_BARK_CHECK_SECONDS) * EngineSetting.NPC_WINDOW_MIX);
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

package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcSpeechStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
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
    private NpcTableStruct npcTableStruct;
    private DialogueManager dialogueManager;
    private IntentManager intentManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcLifeBranch npcLifeBranch;
    private NpcManager npcManager;
    private ProgressionManager progressionManager;

    // Speech
    private NpcSpeechStruct[] speeches;
    private DialogueExchangeInstance dialogueExchangeInstance;
    private long checkWindow;

    // Internal \\

    @Override
    protected void create() {

        // Speech
        this.speeches = new NpcSpeechStruct[EntitySetting.NPC_SPEECH_MAX];

        for (int i = 0; i < speeches.length; i++)
            speeches[i] = new NpcSpeechStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.dialogueManager = get(DialogueManager.class);
        this.intentManager = get(IntentManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcManager = get(NpcManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    @Override
    protected void awake() {

        // Speech
        this.dialogueExchangeInstance = dialogueManager.createExchange();
        this.checkWindow = Long.MIN_VALUE;
    }

    // Update \\

    void advance(float deltaTime) {

        for (int i = 0; i < speeches.length; i++)
            speeches[i].advance(deltaTime);

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            npcTableStruct.advanceSpeech(npcTableStruct.get(i), deltaTime);

        long window = npcLifeBranch.resolveWindow(EntitySetting.NPC_BARK_CHECK_SECONDS);

        if (window == checkWindow)
            return;

        this.checkWindow = window;

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            greet(npcTableStruct.get(i), window);
    }

    private void greet(int resident, long window) {

        if (!npcTableStruct.isBarkDue(resident) || npcTableStruct.isFallen(resident)
                || !npcTableStruct.isPlaced(resident)
                || npcTableStruct.isTalking(resident)
                || !npcTableStruct.getMind(resident).isPeaceful())
            return;

        EntityInstance entityInstance = npcPerceptionBranch.findPlayer(resident, EntitySetting.NPC_BARK_REACH_BLOCKS);

        if (entityInstance == null || !isMinded(resident, entityInstance, window))
            return;

        npcTableStruct.setBarkSeconds(resident, EntitySetting.NPC_BARK_COOLDOWN_SECONDS);
        bark(resident, entityInstance, intentManager.getNoticedIntentID());
    }

    private boolean isMinded(int resident, EntityInstance playerEntityInstance, long window) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        float regard =
                progressionManager.getOpinion(entityInstance, playerEntityInstance) / ProgressionSetting.AFFINITY_MAX;
        float chance = EntitySetting.NPC_BARK_CHANCE * dialogueManager.resolveSociability(entityInstance)
                * Math.max(0f, 1f + regard * EntitySetting.NPC_GREET_REGARD_SHARE);

        return npcLifeBranch.drawAt(
                entityInstance.getConductHandle().getIdentity() ^ playerEntityInstance.getConductHandle().getIdentity(),
                EntitySetting.NPC_GREET_SALT,
                window) < chance;
    }

    // Speech \\

    void cry(int resident, EntityInstance entityInstance) {

        if (!npcTableStruct.isCryDue(resident))
            return;

        npcTableStruct.setCrySeconds(resident, EntitySetting.NPC_STRUCK_BARK_COOLDOWN_SECONDS);
        bark(resident, entityInstance, intentManager.getStruckIntentID());
    }

    DialogueExchangeInstance bark(int resident, EntityInstance entityInstance, short intentID) {

        dialogueExchangeInstance.begin((npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity()
                ^ entityInstance.getConductHandle().getIdentity() ^ (intentID * EntitySetting.NPC_SPEECH_SALT))
                + npcLifeBranch.resolveWindow(EntitySetting.NPC_BARK_CHECK_SECONDS) * EntitySetting.NPC_WINDOW_MIX);
        npcManager.brief(resident, entityInstance, dialogueExchangeInstance);
        dialogueManager.react(
                dialogueExchangeInstance, npcTableStruct.getEntityInstance(resident), entityInstance, intentID,
                EngineSetting.REGISTRY_RESERVED_ID);
        say(npcTableStruct.getEntityInstance(resident), dialogueExchangeInstance.getSaid());

        return dialogueExchangeInstance;
    }

    void say(EntityInstance entityInstance, CharSequence line) {

        NpcSpeechStruct chosenNpcSpeechStruct = speeches[0];

        for (int i = 0; i < speeches.length; i++) {

            NpcSpeechStruct npcSpeechStruct = speeches[i];

            if (npcSpeechStruct.getSpeaker() == entityInstance) {
                chosenNpcSpeechStruct = npcSpeechStruct;
                break;
            }

            if (npcSpeechStruct.getSeconds() < chosenNpcSpeechStruct.getSeconds())
                chosenNpcSpeechStruct = npcSpeechStruct;
        }

        chosenNpcSpeechStruct.say(entityInstance, line, EntitySetting.NPC_SPEECH_SECONDS);
    }

    void silence(EntityInstance entityInstance) {
        for (int i = 0; i < speeches.length; i++)
            if (speeches[i].getSpeaker() == entityInstance)
                speeches[i].silence();
    }

    // Accessible \\

    NpcSpeechStruct[] getSpeeches() {
        return speeches;
    }
}

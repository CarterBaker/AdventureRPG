package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcChatStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcChatBranch extends BranchPackage {

    /*
     * Talk between residents for NpcManager, held exactly as the player's talk is: the same turns, the same models, the
     * same regard moved, so nothing cares whether a player or a resident speaks — except that it takes neither off its
     * day. In every window of NPC_CHAT_WINDOW_SECONDS of game time each calm resident standing where its day has it,
     * awake and free of talk, whose draw for the window, by its identity, falls under NPC_CHAT_START_CHANCE times its
     * sociability falls into a chat with the nearest such resident within NPC_CHAT_REACH_BLOCKS, the lowest draw first,
     * while one of NPC_CHAT_MAX slots is free, the talk's rolls drawn from the two identities and the window, so the
     * same two chat alike whenever watched. The first opens on a topic it knows through the chat event intent, and from
     * then on each answers the other's last line every NPC_CHAT_LINE_SECONDS, every line hung over the speaker's head,
     * until a reply ends it or it has run NPC_CHAT_TURNS_MAX lines; a reply that would turn one on the other, or set it
     * running, only ends it. Each looks at the other through attend() while its hands and body are free, and the talk
     * goes on as they walk until their days take them NPC_CHAT_LEAVE_BLOCKS apart. A chat ends as soon as either falls,
     * stops being calm or is taken up by a player. After each line the speaker may catch a player listening in within
     * earshot, once a chat, at NPC_CHAT_NOTICE_CHANCE drawn from the talk and the line: it answers the overheard event
     * intent, the harder one while the topic is private, and its reply is acted on toward the listener as any reply is.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private DialogueManager dialogueManager;
    private IntentManager intentManager;
    private TopicManager topicManager;
    private NpcManager npcManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcSteerBranch npcSteerBranch;
    private NpcSpeechBranch npcSpeechBranch;
    private NpcLandBranch npcLandBranch;
    private NpcLifeBranch npcLifeBranch;

    // Chats
    private NpcChatStruct[] chats;
    private long startWindow;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.dialogueManager = get(DialogueManager.class);
        this.intentManager = get(IntentManager.class);
        this.topicManager = get(TopicManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcSpeechBranch = get(NpcSpeechBranch.class);
        this.npcLandBranch = get(NpcLandBranch.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
    }

    @Override
    protected void awake() {

        // Chats
        this.chats = new NpcChatStruct[EntitySetting.NPC_CHAT_MAX];
        this.startWindow = Long.MIN_VALUE;

        for (int i = 0; i < chats.length; i++)
            chats[i] = new NpcChatStruct(dialogueManager.createExchange());
    }

    // Update \\

    void advance(float deltaTime) {

        long window = npcLifeBranch.resolveWindow(EntitySetting.NPC_CHAT_WINDOW_SECONDS);

        if (window != startWindow) {
            this.startWindow = window;
            tryStart(window);
        }

        for (int i = 0; i < chats.length; i++)
            if (chats[i].isActive())
                advance(chats[i], deltaTime);
    }

    private void advance(NpcChatStruct npcChatStruct, float deltaTime) {

        if (!isHeld(npcChatStruct)) {
            end(npcChatStruct);
            return;
        }

        npcChatStruct.advance(deltaTime);

        if (npcChatStruct.isLineDue())
            answer(npcChatStruct);
    }

    // Start \\

    private void tryStart(long window) {

        float started = -1f;

        for (NpcChatStruct npcChatStruct = findFreeChat(); npcChatStruct != null; npcChatStruct = findFreeChat()) {

            int first = findOpener(window, started);

            if (first == EntitySetting.NPC_TABLE_SLOT_NONE)
                return;

            int second = findCompanion(first);

            started = drawStart(first, window);

            if (second != EntitySetting.NPC_TABLE_SLOT_NONE)
                begin(npcChatStruct, first, second, window);
        }
    }

    private int findOpener(long window, float started) {

        int opener = EntitySetting.NPC_TABLE_SLOT_NONE;
        float lowest = Float.POSITIVE_INFINITY;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);
            float draw = drawStart(resident, window);

            if (draw <= started || draw >= lowest || !isFree(resident)
                    || draw >= EntitySetting.NPC_CHAT_START_CHANCE * dialogueManager.resolveSociability(
                            npcTableStruct.getEntityInstance(resident)))
                continue;

            opener = resident;
            lowest = draw;
        }

        return opener;
    }

    private float drawStart(int resident, long window) {
        return npcLifeBranch.drawAt(
                npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity(),
                EntitySetting.NPC_CHAT_START_SALT, window);
    }

    private int findCompanion(int first) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(first);
        int nearest = EntitySetting.NPC_TABLE_SLOT_NONE;
        float nearestDistance = EntitySetting.NPC_CHAT_REACH_BLOCKS * EntitySetting.NPC_CHAT_REACH_BLOCKS;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int other = npcTableStruct.get(i);

            if (other == first || !isFree(other)
                    || npcTableStruct.getEntityInstance(other).getWorldHandle() != entityInstance.getWorldHandle())
                continue;

            float distance = npcPerceptionBranch.resolveDistanceSquared(first, npcTableStruct.getEntityInstance(other));

            if (distance > nearestDistance)
                continue;

            nearest = other;
            nearestDistance = distance;
        }

        return nearest;
    }

    private NpcChatStruct findFreeChat() {

        for (int i = 0; i < chats.length; i++)
            if (!chats[i].isActive())
                return chats[i];

        return null;
    }

    private void begin(NpcChatStruct npcChatStruct, int first, int second, long window) {

        DialogueExchangeInstance dialogueExchangeInstance = npcChatStruct.getExchange();

        npcChatStruct.begin(first, second, (npcTableStruct.getEntityInstance(first).getConductHandle().getIdentity()
                ^ npcTableStruct.getEntityInstance(second).getConductHandle().getIdentity())
                + window * EntitySetting.NPC_WINDOW_MIX);
        npcTableStruct.setChat(first, npcChatStruct);
        npcTableStruct.setChat(second, npcChatStruct);

        dialogueExchangeInstance.getMatters().clear();
        npcLandBranch.brief(first, dialogueExchangeInstance.getMatters());
        npcChatStruct.setTopicID(dialogueManager.drawTopic(
                dialogueExchangeInstance, npcTableStruct.getEntityInstance(first),
                npcTableStruct.getEntityInstance(second)));
        dialogueManager.react(
                dialogueExchangeInstance,
                npcTableStruct.getEntityInstance(first),
                npcTableStruct.getEntityInstance(second),
                intentManager.getChatIntentID(),
                npcChatStruct.getTopicID());
        record(npcChatStruct, first);

        if (act(first, npcTableStruct.getEntityInstance(second), dialogueExchangeInstance))
            end(npcChatStruct);
    }

    // Turns \\

    private void answer(NpcChatStruct npcChatStruct) {

        int speaker = npcChatStruct.getNextSpeaker();
        int heardFrom = npcChatStruct.getSaidBy();
        DialogueExchangeInstance dialogueExchangeInstance = npcChatStruct.getExchange();

        EntityInstance speakerEntityInstance = npcTableStruct.getEntityInstance(speaker);
        EntityInstance heardFromEntityInstance = npcTableStruct.getEntityInstance(heardFrom);

        dialogueExchangeInstance.getHeard().setLength(0);
        dialogueExchangeInstance.getHeard().append(npcChatStruct.getSaid());
        dialogueManager.converse(dialogueExchangeInstance, speakerEntityInstance, heardFromEntityInstance);
        npcManager.overhear(
                heardFromEntityInstance, speakerEntityInstance, dialogueExchangeInstance.getAffinityShift());
        followTopic(npcChatStruct);
        record(npcChatStruct, speaker);

        if (act(speaker, heardFromEntityInstance, dialogueExchangeInstance)
                || npcChatStruct.getTurns() >= EntitySetting.NPC_CHAT_TURNS_MAX) {
            end(npcChatStruct);
            return;
        }

        notice(npcChatStruct, speaker);
    }

    private boolean act(
            int speaker,
            EntityInstance entityInstance,
            DialogueExchangeInstance dialogueExchangeInstance) {
        return dialogueExchangeInstance.getAction() == DialogueAction.ATTACK
                || dialogueExchangeInstance.getAction() == DialogueAction.FLEE
                || npcManager.act(speaker, entityInstance, dialogueExchangeInstance);
    }

    private void notice(NpcChatStruct npcChatStruct, int speaker) {

        if (npcChatStruct.isNoticed() || npcLifeBranch.drawAt(
                npcChatStruct.getExchange().getSeed(), EntitySetting.NPC_CHAT_NOTICE_SALT, npcChatStruct.getTurns())
                >= EntitySetting.NPC_CHAT_NOTICE_CHANCE)
            return;

        EntityInstance entityInstance = npcPerceptionBranch.findPlayer(speaker, EntitySetting.NPC_EARSHOT_BLOCKS);

        if (entityInstance == null)
            return;

        DialogueExchangeInstance dialogueExchangeInstance = npcChatStruct.getExchange();

        npcChatStruct.setNoticed();
        dialogueManager.react(
                dialogueExchangeInstance,
                npcTableStruct.getEntityInstance(speaker),
                entityInstance,
                intentManager.getOverheardIntentID(isPrivate(npcChatStruct)),
                npcChatStruct.getTopicID());
        record(npcChatStruct, speaker);

        if (npcManager.act(speaker, entityInstance, dialogueExchangeInstance))
            end(npcChatStruct);
    }

    private void followTopic(NpcChatStruct npcChatStruct) {

        short topicID = npcChatStruct.getExchange().getTopicID();

        if (topicID != EngineSetting.REGISTRY_RESERVED_ID)
            npcChatStruct.setTopicID(topicID);
    }

    private boolean isPrivate(NpcChatStruct npcChatStruct) {
        return npcChatStruct.getTopicID() != EngineSetting.REGISTRY_RESERVED_ID
                && topicManager.getTopicHandleFromTopicID(npcChatStruct.getTopicID()).isPrivate();
    }

    private void record(NpcChatStruct npcChatStruct, int speaker) {

        npcChatStruct.record(speaker, npcChatStruct.getExchange().getSaid(), EntitySetting.NPC_CHAT_LINE_SECONDS);
        npcSpeechBranch.say(npcTableStruct.getEntityInstance(speaker), npcChatStruct.getSaid());
    }

    // End \\

    void end(NpcChatStruct npcChatStruct) {

        npcTableStruct.setChat(npcChatStruct.getFirst(), null);
        npcTableStruct.setChat(npcChatStruct.getSecond(), null);
        npcChatStruct.end();
    }

    // Standing \\

    private boolean isHeld(NpcChatStruct npcChatStruct) {

        int first = npcChatStruct.getFirst();
        int second = npcChatStruct.getSecond();
        float leave = EntitySetting.NPC_CHAT_LEAVE_BLOCKS;

        return isAttending(first) && isAttending(second) && npcPerceptionBranch.resolveDistanceSquared(
                first, npcTableStruct.getEntityInstance(second)) <= leave * leave;
    }

    private boolean isAttending(int resident) {
        return !npcTableStruct.isFallen(resident) && npcTableStruct.isPlaced(resident)
                && npcTableStruct.getMind(resident) == NpcMind.CALM && !npcTableStruct.isTalking(resident);
    }

    private boolean isFree(int resident) {
        return isAttending(resident) && npcTableStruct.getChat(resident) == null
                && npcTableStruct.getJourney(resident).isSettled() && !npcPerceptionBranch.isAsleep(resident);
    }

    // Attend \\

    boolean attend(int resident) {

        NpcChatStruct npcChatStruct = npcTableStruct.getChat(resident);

        if (npcChatStruct == null || npcTableStruct.getHeldClip(resident) != null)
            return false;

        npcSteerBranch.face(
                npcTableStruct.getEntityInstance(resident), npcTableStruct.getEntityInstance(
                        npcChatStruct.getFirst() == resident ? npcChatStruct.getSecond() : npcChatStruct.getFirst()));

        return true;
    }
}

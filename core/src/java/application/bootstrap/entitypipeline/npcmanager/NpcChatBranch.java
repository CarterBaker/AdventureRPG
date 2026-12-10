package application.bootstrap.entitypipeline.npcmanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcChatStruct;
import application.bootstrap.entitypipeline.npc.NpcInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcChatBranch extends BranchPackage {

    /*
     * Talk between residents for NpcManager, held exactly as the player's talk
     * is: the same turns, the same models, the same regard moved, so nothing
     * cares whether a player or a resident speaks. Every
     * NPC_CHAT_START_SECONDS, at NPC_CHAT_START_CHANCE, a resident drawn at
     * random that is calm and free of talk falls into a chat with the nearest
     * such resident within NPC_CHAT_REACH_BLOCKS, while one of NPC_CHAT_MAX
     * slots is free: each attends to the other, the first opens on a topic it
     * knows through the chat event intent, and from then on each answers the
     * other's last line every NPC_CHAT_LINE_SECONDS, every line hung over the
     * speaker's head, until a reply ends it — leaving, turning on the other or
     * running — or it has run NPC_CHAT_TURNS_MAX lines. A chat ends as soon as
     * either falls, stops being calm or is taken up by anyone else. After each
     * line the speaker may catch a player listening in within earshot, once a
     * chat, at NPC_CHAT_NOTICE_CHANCE: it answers the overheard event intent,
     * the harder one while the topic is private, and its reply is acted on
     * toward the listener as any reply is.
     */

    // Internal
    private DialogueManager dialogueManager;
    private IntentManager intentManager;
    private TopicManager topicManager;
    private NpcManager npcManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcSpeechBranch npcSpeechBranch;

    // Chats
    private NpcChatStruct[] chats;
    private float startSeconds;

    // Base \\

    @Override
    protected void get() {

        // Internal
        this.dialogueManager = get(DialogueManager.class);
        this.intentManager = get(IntentManager.class);
        this.topicManager = get(TopicManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcSpeechBranch = get(NpcSpeechBranch.class);
    }

    @Override
    protected void awake() {

        // Chats
        this.chats = new NpcChatStruct[EngineSetting.NPC_CHAT_MAX];
        this.startSeconds = EngineSetting.NPC_CHAT_START_SECONDS;

        for (int i = 0; i < chats.length; i++)
            chats[i] = new NpcChatStruct(dialogueManager.createExchange());
    }

    // Update \\

    void advance(float deltaTime) {

        this.startSeconds -= deltaTime;

        if (startSeconds <= 0f) {
            this.startSeconds = EngineSetting.NPC_CHAT_START_SECONDS;
            tryStart();
        }

        for (int i = 0; i < chats.length; i++)
            if (chats[i].isActive())
                advance(chats[i], deltaTime);
    }

    private void advance(NpcChatStruct chat, float deltaTime) {

        if (!isHeld(chat)) {
            end(chat);
            return;
        }

        chat.advance(deltaTime);

        if (chat.isLineDue())
            answer(chat);
    }

    // Start \\

    private void tryStart() {

        ObjectArrayList<NpcInstance> residents = npcManager.getResidents();
        ThreadLocalRandom random = ThreadLocalRandom.current();

        if (residents.size() < 2 || random.nextFloat() >= EngineSetting.NPC_CHAT_START_CHANCE)
            return;

        NpcInstance first = residents.get(random.nextInt(residents.size()));
        NpcChatStruct chat = findFreeChat();

        if (chat == null || !isFree(first))
            return;

        NpcInstance second = findCompanion(first);

        if (second != null)
            begin(chat, first, second);
    }

    // The nearest other resident free to talk within chatting reach of the first
    private NpcInstance findCompanion(NpcInstance first) {

        ObjectArrayList<NpcInstance> residents = npcManager.getResidents();
        EntityInstance entity = first.getEntityInstance();
        NpcInstance nearest = null;
        float nearestDistance = EngineSetting.NPC_CHAT_REACH_BLOCKS * EngineSetting.NPC_CHAT_REACH_BLOCKS;

        for (int i = 0; i < residents.size(); i++) {

            NpcInstance other = residents.get(i);

            if (other == first || !isFree(other)
                    || other.getEntityInstance().getWorldHandle() != entity.getWorldHandle())
                continue;

            float distance = npcPerceptionBranch.resolveDistanceSquared(first, other.getEntityInstance());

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

    // The two attend to each other, and the first opens on a topic it knows
    private void begin(NpcChatStruct chat, NpcInstance first, NpcInstance second) {

        DialogueExchangeStruct exchange = chat.getExchange();

        chat.begin(first, second, ThreadLocalRandom.current().nextLong());
        first.setChat(chat);
        second.setChat(chat);
        npcManager.beginTalk(first, second.getEntityInstance());
        npcManager.beginTalk(second, first.getEntityInstance());

        chat.setTopicID(dialogueManager.drawTopic(exchange, first.getEntityInstance(), second.getEntityInstance()));
        dialogueManager.react(
                exchange,
                first.getEntityInstance(),
                second.getEntityInstance(),
                intentManager.getChatIntentID(),
                chat.getTopicID());
        record(chat, first);

        if (npcManager.act(first, second.getEntityInstance(), exchange.getAction()))
            end(chat);
    }

    // Turns \\

    // The one who did not speak last answers the line it heard, and may then catch a player listening in
    private void answer(NpcChatStruct chat) {

        NpcInstance speaker = chat.getNextSpeaker();
        NpcInstance heardFrom = chat.getSaidBy();
        DialogueExchangeStruct exchange = chat.getExchange();

        exchange.getHeard().setLength(0);
        exchange.getHeard().append(chat.getSaid());
        dialogueManager.converse(exchange, speaker.getEntityInstance(), heardFrom.getEntityInstance());
        npcManager.overhear(heardFrom.getEntityInstance(), speaker.getEntityInstance(), exchange.getAffinityShift());
        followTopic(chat);
        record(chat, speaker);

        if (npcManager.act(speaker, heardFrom.getEntityInstance(), exchange.getAction())
                || chat.getTurns() >= EngineSetting.NPC_CHAT_TURNS_MAX) {
            end(chat);
            return;
        }

        notice(chat, speaker);
    }

    // The speaker may catch a player listening in, once a chat, and answers being overheard
    private void notice(NpcChatStruct chat, NpcInstance speaker) {

        if (chat.isNoticed() || ThreadLocalRandom.current().nextFloat() >= EngineSetting.NPC_CHAT_NOTICE_CHANCE)
            return;

        EntityInstance listener = npcPerceptionBranch.findPlayer(speaker, EngineSetting.NPC_EARSHOT_BLOCKS);

        if (listener == null)
            return;

        DialogueExchangeStruct exchange = chat.getExchange();

        chat.setNoticed();
        dialogueManager.react(
                exchange,
                speaker.getEntityInstance(),
                listener,
                intentManager.getOverheardIntentID(isPrivate(chat)),
                chat.getTopicID());
        record(chat, speaker);

        if (npcManager.act(speaker, listener, exchange.getAction()))
            end(chat);
    }

    // A turn that raised a topic carries the chat onto it
    private void followTopic(NpcChatStruct chat) {

        short topicID = chat.getExchange().getTopicID();

        if (topicID != EngineSetting.REGISTRY_RESERVED_ID)
            chat.setTopicID(topicID);
    }

    private boolean isPrivate(NpcChatStruct chat) {
        return chat.getTopicID() != EngineSetting.REGISTRY_RESERVED_ID
                && topicManager.getTopicHandleFromTopicID(chat.getTopicID()).isPrivate();
    }

    // What the exchange just worded is the chat's line and hangs over the speaker's head
    private void record(NpcChatStruct chat, NpcInstance speaker) {
        chat.record(speaker, chat.getExchange().getSaid(), EngineSetting.NPC_CHAT_LINE_SECONDS);
        npcSpeechBranch.say(speaker.getEntityInstance(), chat.getSaid());
    }

    // End \\

    // The chat is over: each stops attending to the other, unless something else has taken it up since
    void end(NpcChatStruct chat) {

        release(chat.getFirst(), chat.getSecond());
        release(chat.getSecond(), chat.getFirst());
        chat.end();
    }

    private void release(NpcInstance resident, NpcInstance other) {

        resident.setChat(null);

        if (resident.getTalker() == other.getEntityInstance())
            npcManager.endTalk(resident);
    }

    // Standing \\

    // True while both still stand, calm, attending to each other
    private boolean isHeld(NpcChatStruct chat) {
        return isAttending(chat.getFirst(), chat.getSecond()) && isAttending(chat.getSecond(), chat.getFirst());
    }

    private boolean isAttending(NpcInstance resident, NpcInstance other) {
        return !resident.isFallen() && resident.getMind().isPeaceful()
                && resident.getTalker() == other.getEntityInstance();
    }

    // True while the resident stands calm with no one to talk to
    private boolean isFree(NpcInstance resident) {
        return !resident.isFallen() && resident.getMind().isPeaceful() && !resident.isTalking()
                && resident.getChat() == null;
    }
}

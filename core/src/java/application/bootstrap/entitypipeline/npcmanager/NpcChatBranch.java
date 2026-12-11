package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.topicmanager.TopicManager;
import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcChatStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcChatBranch extends BranchPackage {

    /*
     * Talk between residents for NpcManager, held exactly as the player's talk
     * is: the same turns, the same models, the same regard moved, so nothing
     * cares whether a player or a resident speaks. In every window of
     * NPC_CHAT_WINDOW_SECONDS of game time each calm resident free of talk
     * whose draw for the window, by its identity, falls under
     * NPC_CHAT_START_CHANCE times its sociability falls into a chat with the
     * nearest such resident within NPC_CHAT_REACH_BLOCKS, while one of
     * NPC_CHAT_MAX slots is free, the talk's rolls drawn from the two
     * identities and the window, so the same two chat alike whenever watched:
     * each attends to the other, the first opens on a topic it knows through
     * the chat event intent, and from then on each answers the other's last
     * line every NPC_CHAT_LINE_SECONDS, every line hung over the speaker's
     * head, until a reply ends it — leaving, turning on the other or running —
     * or it has run NPC_CHAT_TURNS_MAX lines. A chat ends as soon as either
     * falls, stops being calm or is taken up by anyone else. After each line
     * the speaker may catch a player listening in within earshot, once a chat,
     * at NPC_CHAT_NOTICE_CHANCE drawn from the talk and the line: it answers
     * the overheard event intent, the harder one while the topic is private,
     * and its reply is acted on toward the listener as any reply is.
     */

    // Internal
    private NpcTableStruct residents;
    private DialogueManager dialogueManager;
    private IntentManager intentManager;
    private TopicManager topicManager;
    private NpcManager npcManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcSpeechBranch npcSpeechBranch;
    private NpcLifeBranch npcLifeBranch;

    // Chats
    private NpcChatStruct[] chats;
    private long startWindow;

    // Base \\

    @Override
    protected void get() {

        // Internal
        this.residents = get(NpcManager.class).getResidents();
        this.dialogueManager = get(DialogueManager.class);
        this.intentManager = get(IntentManager.class);
        this.topicManager = get(TopicManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcSpeechBranch = get(NpcSpeechBranch.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
    }

    @Override
    protected void awake() {

        // Chats
        this.chats = new NpcChatStruct[EngineSetting.NPC_CHAT_MAX];
        this.startWindow = Long.MIN_VALUE;

        for (int i = 0; i < chats.length; i++)
            chats[i] = new NpcChatStruct(dialogueManager.createExchange());
    }

    // Update \\

    void advance(float deltaTime) {

        long window = npcLifeBranch.resolveWindow(EngineSetting.NPC_CHAT_WINDOW_SECONDS);

        if (window != startWindow) {
            this.startWindow = window;
            tryStart(window);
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

    // Every resident whose draw for the window says it speaks up opens a chat with the nearest free one, while a
    // slot is free
    private void tryStart(long window) {

        for (int i = 0; i < residents.getCount(); i++) {

            int first = residents.get(i);

            if (!isFree(first) || !isMinded(first, window))
                continue;

            NpcChatStruct chat = findFreeChat();

            if (chat == null)
                return;

            int second = findCompanion(first);

            if (second != NpcTableStruct.NONE)
                begin(chat, first, second, window);
        }
    }

    // True when a resident's draw for a window falls under the chance its sociability makes of opening a chat
    private boolean isMinded(int resident, long window) {

        EntityInstance entity = residents.getEntityInstance(resident);

        return npcLifeBranch.drawAt(
                entity.getConductHandle().getIdentity(), EngineSetting.NPC_CHAT_START_SALT, window)
                < EngineSetting.NPC_CHAT_START_CHANCE * dialogueManager.resolveSociability(entity);
    }

    // The nearest other resident free to talk within chatting reach of the first
    private int findCompanion(int first) {

        EntityInstance entity = residents.getEntityInstance(first);
        int nearest = NpcTableStruct.NONE;
        float nearestDistance = EngineSetting.NPC_CHAT_REACH_BLOCKS * EngineSetting.NPC_CHAT_REACH_BLOCKS;

        for (int i = 0; i < residents.getCount(); i++) {

            int other = residents.get(i);

            if (other == first || !isFree(other)
                    || residents.getEntityInstance(other).getWorldHandle() != entity.getWorldHandle())
                continue;

            float distance = npcPerceptionBranch.resolveDistanceSquared(first, residents.getEntityInstance(other));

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

    // The two attend to each other, and the first opens on a topic it knows, the talk's rolls drawn from the two and
    // the window
    private void begin(NpcChatStruct chat, int first, int second, long window) {

        DialogueExchangeStruct exchange = chat.getExchange();

        chat.begin(first, second, (residents.getEntityInstance(first).getConductHandle().getIdentity()
                ^ residents.getEntityInstance(second).getConductHandle().getIdentity())
                + window * EngineSetting.NPC_WINDOW_MIX);
        residents.setChat(first, chat);
        residents.setChat(second, chat);
        npcManager.beginTalk(first, residents.getEntityInstance(second));
        npcManager.beginTalk(second, residents.getEntityInstance(first));

        chat.setTopicID(dialogueManager.drawTopic(
                exchange, residents.getEntityInstance(first), residents.getEntityInstance(second)));
        dialogueManager.react(
                exchange,
                residents.getEntityInstance(first),
                residents.getEntityInstance(second),
                intentManager.getChatIntentID(),
                chat.getTopicID());
        record(chat, first);

        if (npcManager.act(first, residents.getEntityInstance(second), exchange))
            end(chat);
    }

    // Turns \\

    // The one who did not speak last answers the line it heard, and may then catch a player listening in
    private void answer(NpcChatStruct chat) {

        int speaker = chat.getNextSpeaker();
        int heardFrom = chat.getSaidBy();
        DialogueExchangeStruct exchange = chat.getExchange();

        EntityInstance speakerEntity = residents.getEntityInstance(speaker);
        EntityInstance heardFromEntity = residents.getEntityInstance(heardFrom);

        exchange.getHeard().setLength(0);
        exchange.getHeard().append(chat.getSaid());
        dialogueManager.converse(exchange, speakerEntity, heardFromEntity);
        npcManager.overhear(heardFromEntity, speakerEntity, exchange.getAffinityShift());
        followTopic(chat);
        record(chat, speaker);

        if (npcManager.act(speaker, heardFromEntity, exchange)
                || chat.getTurns() >= EngineSetting.NPC_CHAT_TURNS_MAX) {
            end(chat);
            return;
        }

        notice(chat, speaker);
    }

    // The speaker may catch a player listening in, once a chat, and answers being overheard
    private void notice(NpcChatStruct chat, int speaker) {

        if (chat.isNoticed() || npcLifeBranch.drawAt(
                chat.getExchange().getSeed(), EngineSetting.NPC_CHAT_NOTICE_SALT, chat.getTurns())
                >= EngineSetting.NPC_CHAT_NOTICE_CHANCE)
            return;

        EntityInstance listener = npcPerceptionBranch.findPlayer(speaker, EngineSetting.NPC_EARSHOT_BLOCKS);

        if (listener == null)
            return;

        DialogueExchangeStruct exchange = chat.getExchange();

        chat.setNoticed();
        dialogueManager.react(
                exchange,
                residents.getEntityInstance(speaker),
                listener,
                intentManager.getOverheardIntentID(isPrivate(chat)),
                chat.getTopicID());
        record(chat, speaker);

        if (npcManager.act(speaker, listener, exchange))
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
    private void record(NpcChatStruct chat, int speaker) {
        chat.record(speaker, chat.getExchange().getSaid(), EngineSetting.NPC_CHAT_LINE_SECONDS);
        npcSpeechBranch.say(residents.getEntityInstance(speaker), chat.getSaid());
    }

    // End \\

    // The chat is over: each stops attending to the other, unless something else has taken it up since
    void end(NpcChatStruct chat) {

        release(chat.getFirst(), chat.getSecond());
        release(chat.getSecond(), chat.getFirst());
        chat.end();
    }

    private void release(int resident, int other) {

        residents.setChat(resident, null);

        if (residents.getTalker(resident) == residents.getEntityInstance(other))
            npcManager.endTalk(resident);
    }

    // Standing \\

    // True while both still stand, calm, attending to each other
    private boolean isHeld(NpcChatStruct chat) {
        return isAttending(chat.getFirst(), chat.getSecond()) && isAttending(chat.getSecond(), chat.getFirst());
    }

    private boolean isAttending(int resident, int other) {
        return !residents.isFallen(resident) && residents.getMind(resident).isPeaceful()
                && residents.getTalker(resident) == residents.getEntityInstance(other);
    }

    // True while the resident stands calm with no one to talk to
    private boolean isFree(int resident) {
        return !residents.isFallen(resident) && residents.getMind(resident).isPeaceful()
                && !residents.isTalking(resident) && residents.getChat(resident) == null;
    }
}

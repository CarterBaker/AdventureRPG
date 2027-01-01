package application.bootstrap.menupipeline.menueventsmanager.menus.dialogue;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueOfferStruct;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcChatStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.shop.ShopBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.textentry.TextEntryInstance;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;
import engine.input.InputListener;
import engine.input.Keys;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;

public class DialogueBranch extends BranchPackage implements InputListener {

    /*
     * Holds this context's talk between its player and a resident, shown on a wooden board holding two papers: the
     * upper one what the resident says, the lower one what the player says, each under its speaker's name and nothing
     * earlier — what was said before must be remembered. The activate binding opens it on a calm resident the player
     * faces within reach, which then stands and attends to the player. Faced while it chats with another resident, the
     * player listens in instead: the upper paper holds the line last said and the lower the line it answered, each
     * under its speaker's name, and the resident may catch the player at it. The player types what it says on the lower
     * paper, at a caret it may move about its line (TextEntryInstance), from the first key pressed after the one that
     * opened the talk, which may still be held, and Enter says it, breaking into any chat it listened to:
     * DialogueManager holds the turn, the resident's answer is shown on the upper paper, and residents in earshot hear
     * how it moved the resident's regard. When a language model speaks for the resident the line is first listened to
     * (thinking) and the answer appears once it is whole (speaking), what it does in the world settled the moment it is
     * chosen and nothing more said until it is whole. Until the player types again the lower paper keeps what it said
     * in fainter ink, or says what to do when nothing has been said. A keeper asked for its goods opens their list in
     * the talk's place, through ShopBranch, the board coming back once the list is closed, and what stands between the
     * two is written into the talk afresh before every turn. A reply that ends the talk — the resident leaving, turning
     * on the player or running — is acted on at once through NpcManager.act() and its words linger a moment before the
     * menu closes, as they do when a chat listened to ends; the pause binding closes it sooner, and it closes by itself
     * if the resident falls, leaves the world or stops being calm. Typed characters are read from whichever OS window
     * this context lives in. Instead of typing, the player may flip the lower paper — by its button or the talk
     * bindings — to the quick replies DialogueManager offers for the talk as it stands, two columns of the best lines,
     * move among them with the talk bindings and say one with the say binding or a click: saying a line is typing it,
     * and the paper flips back to show the answer. Typing anything flips it back as well. The editor's Dialogue Trainer
     * holds a trained talk here (beginTrainedTalk): opened on a resident it names, put in a situation drawn by chance,
     * closed only by the trainer or the talk's own end, each line said waits until the trainer says it (sayPending) or
     * hands it back for typing (returnPending), and each answer waits for its verdict — accepted, it is acted on and
     * heard by those in earshot as any answer is (acceptAnswer); turned down, the resident answers the same line again
     * (answerAgain). While an answer the model worded waits, what the trainer types is how the resident should have
     * said it, and it says that instead (rewordAnswer).
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private PlayerManager playerManager;
    private NpcManager npcManager;
    private NpcTableStruct residentsNpcTableStruct;
    private DialogueManager dialogueManager;
    private ShopBranch shopBranch;

    // Talk
    private DialogueExchangeInstance dialogueExchangeInstance;
    private int partner;
    private EntityInstance partnerEntityInstance;
    private MenuInstance talkMenuInstance;
    private boolean closeArmed;
    private boolean ended;
    private float endSeconds;
    private boolean thinking;
    private boolean speaking;

    // Listening
    private NpcChatStruct listenedNpcChatStruct;
    private int listenedRevision;

    // Quick Replies
    private DialogueOfferStruct dialogueOfferStruct;
    private boolean listing;
    private int marked;
    private MenuColorStruct markedMenuColorStruct;

    // Training
    private boolean trained;
    private boolean linePending;
    private boolean awaiting;
    private int answerRevision;

    // Typing
    private Input textInput;
    private boolean typingArmed;
    private TextEntryInstance typedTextEntryInstance;
    private StringBuilder lineScratchStringBuilder;
    private MenuColorStruct promptMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Quick Replies
        this.dialogueOfferStruct = new DialogueOfferStruct();
        this.markedMenuColorStruct = new MenuColorStruct(MenuSetting.DIALOGUE_REPLY_MARKED_COLOR);

        // Typing
        this.typedTextEntryInstance = create(TextEntryInstance.class);
        typedTextEntryInstance.constructor(MenuSetting.DIALOGUE_TYPED_MAX_LENGTH);
        this.lineScratchStringBuilder = new StringBuilder();
        this.promptMenuColorStruct = new MenuColorStruct(MenuSetting.DIALOGUE_PROMPT_COLOR);
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
        this.npcManager = get(NpcManager.class);
        this.residentsNpcTableStruct = npcManager.getResidents();
        this.dialogueManager = get(DialogueManager.class);
        this.shopBranch = get(ShopBranch.class);
    }

    @Override
    protected void awake() {

        // Talk
        this.dialogueExchangeInstance = dialogueManager.createExchange();
        this.partner = EntitySetting.NPC_TABLE_SLOT_NONE;
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        bindTextInput(windowInstance);

        if (talkMenuInstance == null) {

            if (inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance))
                openMenu(windowInstance, findPartner(windowInstance));

            return;
        }

        boolean pausePressed = inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance) && closeArmed;

        if (shopBranch.isOpen() && isPartnerPresent()) {

            if (pausePressed)
                shopBranch.closeMenu();

            return;
        }

        talkMenuInstance.show();

        if ((pausePressed && !trained) || !isPartnerPresent() || isEndOver()) {
            closeMenu();
            return;
        }

        if (listenedNpcChatStruct != null)
            followChat();

        if (thinking && !dialogueManager.isListening(dialogueExchangeInstance))
            finishAnswer();

        if (speaking)
            followSpeech();

        if (!ended && listing)
            updateListing(windowInstance);
        else if (!ended)
            updateTyping(windowInstance);

        this.closeArmed = true;
    }

    @Override
    protected void dispose() {

        releaseTextInput();

        if (partner != EntitySetting.NPC_TABLE_SLOT_NONE && listenedNpcChatStruct == null)
            npcManager.endTalk(partner);
    }

    // Partner \\

    public int findPartner(WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();

        if (talkMenuInstance != null || !playerManager.isPlayingForWindow(windowID)
                || windowInstance.getMenuListHandle().isInputLocked())
            return EntitySetting.NPC_TABLE_SLOT_NONE;

        EntityInstance facedEntityInstance =
                playerManager.findFacedEntityForWindow(windowID, MenuSetting.DIALOGUE_REACH_BLOCKS);
        int resident =
                facedEntityInstance != null
                        ? npcManager.findResident(facedEntityInstance)
                        : EntitySetting.NPC_TABLE_SLOT_NONE;

        return resident != EntitySetting.NPC_TABLE_SLOT_NONE && !residentsNpcTableStruct.isFallen(resident)
                && npcManager.isApproachable(resident)
                ? resident
                : EntitySetting.NPC_TABLE_SLOT_NONE;
    }

    private boolean isPartnerPresent() {
        return npcManager.findResident(partnerEntityInstance) == partner
                && !residentsNpcTableStruct.isFallen(partner)
                && (ended || npcManager.isApproachable(partner));
    }

    // Open / Close \\

    private void openMenu(WindowInstance windowInstance, int resident) {

        if (resident == EntitySetting.NPC_TABLE_SLOT_NONE)
            return;

        this.partner = resident;
        this.partnerEntityInstance = residentsNpcTableStruct.getEntityInstance(resident);
        this.listenedNpcChatStruct = residentsNpcTableStruct.getChat(resident);
        this.listenedRevision = EngineSetting.INDEX_NOT_FOUND;
        this.talkMenuInstance = menuManager.openMenu(MenuSetting.MENU_DIALOGUE, windowInstance);
        this.closeArmed = false;
        this.typingArmed = false;
        this.ended = false;
        this.listing = false;

        typedTextEntryInstance.clear();
        dialogueExchangeInstance.begin(ThreadLocalRandom.current().nextLong());

        if (listenedNpcChatStruct == null)
            npcManager.beginTalk(resident, playerManager.getPlayerForWindow(windowInstance.getWindowID()));

        refreshOffer();

        dialogueManager.openVoice(
                dialogueExchangeInstance, partnerEntityInstance,
                playerManager.getPlayerForWindow(windowInstance.getWindowID()));

        if (listenedNpcChatStruct != null) {
            followChat();
            return;
        }

        if (!trained)
            openEncounter(playerManager.getPlayerForWindow(windowInstance.getWindowID()));

        showSaid(resident, dialogueExchangeInstance.getSaid());
        refreshHeard();
    }

    private void openEncounter(EntityInstance playerEntityInstance) {
        if (npcManager.openEncounter(partner, playerEntityInstance, dialogueExchangeInstance))
            refreshOffer();
    }

    public void closeMenu() {

        if (talkMenuInstance == null)
            return;

        if (listenedNpcChatStruct == null)
            npcManager.endTalk(partner);

        shopBranch.closeMenu();
        dialogueManager.closeVoice(dialogueExchangeInstance);
        this.thinking = false;
        this.speaking = false;
        this.partner = EntitySetting.NPC_TABLE_SLOT_NONE;

        if (trained)
            npcManager.endSituation();

        this.partnerEntityInstance = null;
        this.listenedNpcChatStruct = null;
        this.trained = false;
        this.linePending = false;
        this.awaiting = false;
        this.talkMenuInstance = menuManager.closeMenu(talkMenuInstance);
    }

    public boolean isOpen() {
        return talkMenuInstance != null;
    }

    // Training \\

    public boolean beginTrainedTalk(WindowInstance windowInstance, int resident) {

        if (talkMenuInstance != null || resident == EntitySetting.NPC_TABLE_SLOT_NONE
                || !playerManager.isPlayingForWindow(windowInstance.getWindowID()))
            return false;

        if (residentsNpcTableStruct.getChat(resident) != null)
            npcManager.endChat(residentsNpcTableStruct.getChat(resident));

        this.trained = true;
        npcManager.beginSituation(resident, playerManager.getPlayerForWindow(windowInstance.getWindowID()));
        openMenu(windowInstance, resident);

        return true;
    }

    public void sayPending(CharSequence line) {

        if (!linePending || ended)
            return;

        this.linePending = false;
        answer(line);
    }

    public void returnPending() {

        if (!linePending)
            return;

        this.linePending = false;
        typedTextEntryInstance.set(dialogueExchangeInstance.getHeard());
        dialogueExchangeInstance.getHeard().setLength(0);
        refreshHeard();
    }

    public void acceptAnswer() {

        if (!awaiting)
            return;

        this.awaiting = false;
        settle();
    }

    public void answerAgain() {

        if (!awaiting || ended)
            return;

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(talkMenuInstance.getWindowID());

        this.awaiting = false;
        npcManager.brief(partner, playerEntityInstance, dialogueExchangeInstance);
        dialogueManager.answerAgain(dialogueExchangeInstance, partnerEntityInstance, playerEntityInstance);
        voiceAnswer();
    }

    public void typeText(CharSequence text) {

        if (talkMenuInstance == null || ended)
            return;

        for (int i = 0; i < text.length(); i++)
            typedTextEntryInstance.type(text.charAt(i));

        this.listing = false;
        refreshHeard();
    }

    public boolean isTrained() {
        return trained;
    }

    public boolean isLinePending() {
        return linePending;
    }

    public boolean isAwaiting() {
        return awaiting;
    }

    public int getAnswerRevision() {
        return answerRevision;
    }

    public DialogueExchangeInstance getExchange() {
        return dialogueExchangeInstance;
    }

    // Listening \\

    private void followChat() {

        if (residentsNpcTableStruct.getChat(partner) != listenedNpcChatStruct) {

            if (!ended)
                end();

            return;
        }

        if (listenedNpcChatStruct.getRevision() == listenedRevision)
            return;

        this.listenedRevision = listenedNpcChatStruct.getRevision();
        showSaid(listenedNpcChatStruct.getSaidBy(), listenedNpcChatStruct.getSaid());
        refreshHeard();
    }

    private void breakIn(EntityInstance playerEntityInstance) {

        if (listenedNpcChatStruct == null)
            return;

        if (residentsNpcTableStruct.getChat(partner) == listenedNpcChatStruct)
            npcManager.endChat(listenedNpcChatStruct);

        this.listenedNpcChatStruct = null;
        npcManager.beginTalk(partner, playerEntityInstance);
    }

    // Typing \\

    private void updateTyping(WindowInstance windowInstance) {

        if (textInput.isKeyClicked(Keys.ENTER) || textInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            say();
            return;
        }

        if (inputManager.bindingClicked(KeyBindings.TALK_DOWN, windowInstance)) {
            showReplies();
            return;
        }

        if (!linePending && typedTextEntryInstance.edit(textInput))
            refreshHeard();
    }

    @Override
    public void onKeyDown(int key) {
        this.typingArmed = talkMenuInstance != null;
    }

    @Override
    public void onChar(char character) {

        if (talkMenuInstance == null || ended || !typingArmed || linePending || shopBranch.isOpen()
                || !typedTextEntryInstance.type(character))
            return;

        this.listing = false;
        refreshHeard();
    }

    private void bindTextInput(WindowInstance windowInstance) {

        Input rawInput = inputManager.getRawInput(windowInstance);

        if (rawInput == textInput)
            return;

        releaseTextInput();
        this.textInput = rawInput;

        if (textInput != null)
            textInput.addListener(this);
    }

    private void releaseTextInput() {

        if (textInput == null)
            return;

        textInput.removeListener(this);
        this.textInput = null;
    }

    // Quick Replies \\

    private void refreshOffer() {

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(talkMenuInstance.getWindowID());

        npcManager.brief(partner, playerEntityInstance, dialogueExchangeInstance);
        dialogueManager.offer(
                dialogueExchangeInstance, partnerEntityInstance, playerEntityInstance, dialogueOfferStruct);
    }

    public void flipReplies(WindowInstance windowInstance) {

        if (talkMenuInstance == null || talkMenuInstance.getWindow() != windowInstance || ended)
            return;

        if (listing)
            showTyping();
        else
            showReplies();
    }

    // A line clicked is said
    public void pickReply(String place, WindowInstance windowInstance) {

        if (talkMenuInstance == null || talkMenuInstance.getWindow() != windowInstance || ended)
            return;

        sayReply(Integer.parseInt(place));
    }

    private void showReplies() {

        if (dialogueOfferStruct.getCount() == 0)
            return;

        this.listing = true;
        this.marked = 0;
        refreshHeard();
    }

    private void showTyping() {

        this.listing = false;
        refreshHeard();
    }

    private void updateListing(WindowInstance windowInstance) {
        if (inputManager.bindingClicked(KeyBindings.TALK_SAY, windowInstance))
            sayReply(marked);
        else if (inputManager.bindingClicked(KeyBindings.TALK_UP, windowInstance))
            moveMark(-1, 0);
        else if (inputManager.bindingClicked(KeyBindings.TALK_DOWN, windowInstance))
            moveMark(1, 0);
        else if (inputManager.bindingClicked(KeyBindings.TALK_LEFT, windowInstance))
            moveMark(0, -1);
        else if (inputManager.bindingClicked(KeyBindings.TALK_RIGHT, windowInstance))
            moveMark(0, 1);
        else if (textInput.isKeyClicked(Keys.BACKSPACE))
            showTyping();
    }

    private void moveMark(int rowStep, int columnStep) {

        int row = marked % MenuSetting.DIALOGUE_REPLY_ROWS + rowStep;
        int place = marked + rowStep + columnStep * MenuSetting.DIALOGUE_REPLY_ROWS;

        if (row < 0) {
            showTyping();
            return;
        }

        if (row >= MenuSetting.DIALOGUE_REPLY_ROWS || place < 0 || place >= dialogueOfferStruct.getCount())
            return;

        this.marked = place;
        refreshReplies();
    }

    private void sayReply(int place) {

        if (place >= dialogueOfferStruct.getCount() || awaiting)
            return;

        this.listing = false;
        typedTextEntryInstance.set(dialogueOfferStruct.getText(place));
        say();
    }

    private void refreshReplies() {

        menuManager.ejectAll(talkMenuInstance, MenuSetting.ENTRY_DIALOGUE_REPLIES);
        menuManager.ejectAll(talkMenuInstance, MenuSetting.ENTRY_DIALOGUE_REPLIES + 1);

        if (!listing)
            return;

        for (int place = 0; place < dialogueOfferStruct.getCount(); place++)
            injectReply(place);
    }

    private void injectReply(int place) {
        menuManager.inject(
                talkMenuInstance,
                MenuSetting.ENTRY_DIALOGUE_REPLIES + place / MenuSetting.DIALOGUE_REPLY_ROWS,
                MenuSetting.MENU_DIALOGUE_REPLY_ROW,
                row -> {
                    ElementInstance labelElementInstance =
                            row.findChildById(MenuSetting.ELEMENT_DIALOGUE_REPLY_LABEL);

                    row.setActionArgOverride(Integer.toString(place));
                    labelElementInstance.setFontText(dialogueOfferStruct.getText(place).toString());

                    if (place == marked)
                        labelElementInstance.setColorOverride(markedMenuColorStruct);
                });
    }

    // Say \\

    private void say() {

        if (typedTextEntryInstance.isEmpty() || linePending || thinking || speaking)
            return;

        if (awaiting) {
            rewordAnswer();
            return;
        }

        if (!trained) {
            answer(typedTextEntryInstance.getText());
            return;
        }

        dialogueExchangeInstance.getHeard().setLength(0);
        dialogueExchangeInstance.getHeard().append(typedTextEntryInstance.getText());
        typedTextEntryInstance.clear();
        this.linePending = true;
        refreshHeard();
    }

    private void answer(CharSequence line) {

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(talkMenuInstance.getWindowID());

        lineScratchStringBuilder.setLength(0);
        lineScratchStringBuilder.append(line);
        breakIn(playerEntityInstance);
        dialogueExchangeInstance.getHeard().setLength(0);
        dialogueExchangeInstance.getHeard().append(lineScratchStringBuilder);
        typedTextEntryInstance.clear();

        if (dialogueManager.listen(dialogueExchangeInstance)) {
            this.thinking = true;
            showSaid(partner, MenuSetting.DIALOGUE_THINKING);
            refreshHeard();
            return;
        }

        finishAnswer();
    }

    private void finishAnswer() {

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(talkMenuInstance.getWindowID());

        this.thinking = false;
        npcManager.brief(partner, playerEntityInstance, dialogueExchangeInstance);
        dialogueManager.converse(dialogueExchangeInstance, partnerEntityInstance, playerEntityInstance);
        voiceAnswer();

        if (!trained)
            settle();
    }

    private void voiceAnswer() {

        this.speaking = dialogueManager.speak(dialogueExchangeInstance);

        refreshOffer();
        refreshHeard();

        if (speaking)
            showSaid(partner, MenuSetting.DIALOGUE_THINKING);
        else
            showAnswer();
    }

    private void followSpeech() {

        this.speaking = dialogueManager.followSpeech(dialogueExchangeInstance);

        if (!speaking)
            showAnswer();
    }

    private void showAnswer() {

        showSaid(partner, dialogueExchangeInstance.getSaid());

        if (!trained)
            return;

        this.awaiting = true;
        this.answerRevision++;
    }

    private void rewordAnswer() {

        if (!dialogueManager.reword(dialogueExchangeInstance, typedTextEntryInstance.getText().toString()))
            return;

        typedTextEntryInstance.clear();
        refreshHeard();
        showAnswer();
    }

    private void settle() {

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(talkMenuInstance.getWindowID());

        npcManager.overhear(playerEntityInstance, partnerEntityInstance, dialogueExchangeInstance.getAffinityShift());

        if (npcManager.act(partner, playerEntityInstance, dialogueExchangeInstance)) {
            end();
            return;
        }

        if (dialogueExchangeInstance.getAction() == DialogueAction.NONE)
            return;

        refreshOffer();

        if (!speaking)
            setText(MenuSetting.ENTRY_DIALOGUE_SAID_NAME, resolveName(partner));

        if (dialogueExchangeInstance.getAction() != DialogueAction.BROWSE)
            return;

        shopBranch.openMenu(talkMenuInstance.getWindow(), npcManager.findShop(partner));
        talkMenuInstance.hide();
    }

    private void end() {

        if (listenedNpcChatStruct == null)
            npcManager.endTalk(partner);

        this.ended = true;
        this.endSeconds = MenuSetting.DIALOGUE_END_SECONDS;
        showTyping();
    }

    private boolean isEndOver() {

        if (!ended || speaking)
            return false;

        this.endSeconds -= internal.getDeltaTime();

        return endSeconds <= 0f;
    }

    // Papers \\

    private void showSaid(int speaker, CharSequence said) {

        setText(MenuSetting.ENTRY_DIALOGUE_SAID_NAME, resolveName(speaker));
        setText(MenuSetting.ENTRY_DIALOGUE_SAID, said.toString());
    }

    private void refreshHeard() {

        boolean typed = !typedTextEntryInstance.isEmpty();
        boolean answered = listenedNpcChatStruct != null && !typed && !listing;
        boolean typing = !listing && !answered && !linePending && !ended;
        ElementInstance heardElementInstance = talkMenuInstance.getEntryPoint(MenuSetting.ENTRY_DIALOGUE_HEARD);

        setText(MenuSetting.ENTRY_DIALOGUE_FLIP_LABEL,
                listing ? MenuSetting.DIALOGUE_FLIP_TO_TYPING : MenuSetting.DIALOGUE_FLIP_TO_REPLIES);
        setText(MenuSetting.ENTRY_DIALOGUE_HEARD_NAME, resolveHeardName(typed, answered));
        refreshReplies();

        if (typing)
            heardElementInstance.setCaret(typedTextEntryInstance.getCaret());
        else
            heardElementInstance.clearCaret();

        heardElementInstance.setColorOverride(typing && !typed ? promptMenuColorStruct : null);
        heardElementInstance.setFontText(resolveHeard(typed, answered, typing).toString());
    }

    private String resolveHeardName(boolean typed, boolean answered) {

        if (answered)
            return resolveName(listenedNpcChatStruct.getAnsweredBy());

        return typed || listing || dialogueExchangeInstance.getHeard().isEmpty()
                ? MenuSetting.DIALOGUE_PLAYER_NAME
                : MenuSetting.DIALOGUE_PLAYER_SAID;
    }

    private CharSequence resolveHeard(boolean typed, boolean answered, boolean typing) {

        if (listing)
            return DialogueSetting.DIALOGUE_TEXT_NONE;

        if (typed)
            return typedTextEntryInstance.getText();

        if (answered)
            return listenedNpcChatStruct.getAnswered();

        return typing && dialogueExchangeInstance.getHeard().isEmpty()
                ? MenuSetting.DIALOGUE_PROMPT
                : dialogueExchangeInstance.getHeard();
    }

    private String resolveName(int speaker) {
        return speaker != EntitySetting.NPC_TABLE_SLOT_NONE
                ? npcManager.resolveCalled(speaker, playerManager.getPlayerForWindow(talkMenuInstance.getWindowID()))
                : DialogueSetting.DIALOGUE_TEXT_NONE;
    }

    private void setText(int entryPoint, String text) {
        talkMenuInstance.getEntryPoint(entryPoint).setFontText(text);
    }
}

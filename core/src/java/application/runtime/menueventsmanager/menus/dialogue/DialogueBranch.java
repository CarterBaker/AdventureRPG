package application.runtime.menueventsmanager.menus.dialogue;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueOfferStruct;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcChatStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.RuntimeSetting;
import application.runtime.menueventsmanager.util.SpeechLineUtility;
import engine.input.Input;
import engine.input.InputListener;
import engine.input.Keys;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;

public class DialogueBranch extends BranchPackage implements InputListener {

    /*
     * Holds this context's talk between its player and a resident, shown on a
     * wooden board holding two papers: the upper one what the resident says,
     * the lower one what the player says, each under its speaker's name and
     * nothing earlier — what was said before must be remembered. The
     * activate binding opens it on a calm resident the player faces within
     * reach, which then stands and attends to the player. Faced while it
     * chats with another resident, the player listens in instead: the upper
     * paper holds the line last said and the lower the line it answered,
     * each under its speaker's name, and the resident may catch the player at
     * it. The player types what it says — every character the font can draw,
     * Backspace taking the last one back — on the lower paper, and Enter says
     * it, breaking into any chat it listened to: DialogueManager holds the
     * turn, the resident's answer is shown on the upper paper, and residents
     * in earshot hear how it moved the resident's regard. A reply that ends
     * the talk — the resident leaving, turning on the player or running — is
     * acted on at once through NpcManager.act() and its words linger a moment
     * before the menu closes, as they do when a chat listened to ends; the
     * pause binding closes it sooner, and it closes by itself if the resident
     * falls, leaves the world or stops being calm. Typed characters are read
     * from whichever OS window this context lives in. Instead of typing, the
     * player may flip the lower paper — by its tab or the talk bindings — to
     * the quick replies DialogueManager offers for the talk as it stands, two
     * columns of the best lines, move among them with the talk bindings and
     * say one with the say binding or a click: saying a line is typing it,
     * and the paper flips back to show the answer. Typing anything flips it
     * back as well. The editor's Dialogue Trainer holds a trained talk here
     * (beginTrainedTalk): opened on a resident it names, closed only by the
     * trainer or the talk's own end, each line said waits until the trainer
     * says it (sayPending) or hands it back for typing (returnPending), and
     * each answer waits for its verdict — accepted, it is acted on and heard
     * by those in earshot as any answer is (acceptAnswer); turned down, the
     * resident answers the same line again (answerAgain). No line is said
     * while an answer waits.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private PlayerManager playerManager;
    private NpcManager npcManager;
    private NpcTableStruct residents;
    private DialogueManager dialogueManager;

    // Talk
    private DialogueExchangeInstance exchange;
    private int partner;
    private EntityInstance partnerEntity;
    private MenuInstance talkMenu;
    private boolean closeArmed;
    private boolean ended;
    private float endSeconds;

    // Listening — the chat listened in on and the line of it last shown
    private NpcChatStruct listened;
    private int listenedRevision;

    // Quick Replies — the lines offered, whether the lower paper lists them, and the one marked
    private DialogueOfferStruct offer;
    private boolean listing;
    private int marked;
    private MenuColorStruct markedColor;

    // Training — whether the talk is held for the trainer, a line said waiting to be said, an answer waiting for its
    // verdict, and how many answers have been given
    private boolean trained;
    private boolean linePending;
    private boolean awaiting;
    private int answerRevision;

    // Typing
    private Input textInput;
    private StringBuilder typed;
    private StringBuilder lineScratch;
    private float caretElapsed;
    private boolean caretShown;

    // Base \\

    @Override
    protected void create() {

        // Quick Replies
        this.offer = new DialogueOfferStruct();
        this.markedColor = new MenuColorStruct(RuntimeSetting.DIALOGUE_REPLY_MARKED_COLOR);

        // Typing
        this.typed = new StringBuilder();
        this.lineScratch = new StringBuilder();
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
        this.npcManager = get(NpcManager.class);
        this.residents = npcManager.getResidents();
        this.dialogueManager = get(DialogueManager.class);
    }

    @Override
    protected void awake() {

        // Talk
        this.exchange = dialogueManager.createExchange();
        this.partner = EntitySetting.NPC_TABLE_SLOT_NONE;
    }

    @Override
    protected void update() {

        WindowInstance window = context.getWindow();

        bindTextInput(window);

        if (talkMenu == null) {

            if (inputManager.bindingClicked(KeyBindings.ACTIVATE, window))
                openMenu(window, findPartner(window));

            return;
        }

        boolean closePressed = inputManager.bindingClicked(KeyBindings.PAUSE, window) && closeArmed && !trained;

        if (closePressed || !isPartnerPresent() || isEndOver()) {
            closeMenu();
            return;
        }

        if (listened != null)
            followChat();

        if (!ended && listing)
            updateListing(window);
        else if (!ended)
            updateTyping(window);

        this.closeArmed = talkMenu.isVisible();
    }

    @Override
    protected void dispose() {

        releaseTextInput();

        if (partner != EntitySetting.NPC_TABLE_SLOT_NONE && listened == null)
            npcManager.endTalk(partner);
    }

    // Partner \\

    // The calm resident the window's player faces within reach of a word, none when it faces no such one or a
    // menu already holds its input
    public int findPartner(WindowInstance window) {

        int windowID = window.getWindowID();

        if (talkMenu != null || !playerManager.isPlayingForWindow(windowID)
                || window.getMenuListHandle().isInputLocked())
            return EntitySetting.NPC_TABLE_SLOT_NONE;

        EntityInstance faced = playerManager.findFacedEntityForWindow(windowID, RuntimeSetting.DIALOGUE_REACH_BLOCKS);
        int resident = faced != null ? npcManager.findResident(faced) : EntitySetting.NPC_TABLE_SLOT_NONE;

        return resident != EntitySetting.NPC_TABLE_SLOT_NONE && !residents.isFallen(resident)
                && residents.getMind(resident).isPeaceful() ? resident : EntitySetting.NPC_TABLE_SLOT_NONE;
    }

    // True while the resident is still in the world and, until the talk has ended, still at peace
    private boolean isPartnerPresent() {
        return npcManager.findResident(partnerEntity) == partner
                && !residents.isFallen(partner)
                && (ended || residents.getMind(partner).isPeaceful());
    }

    // Open / Close \\

    // A resident chatting with another is listened in on; any other is talked to
    private void openMenu(WindowInstance window, int resident) {

        if (resident == EntitySetting.NPC_TABLE_SLOT_NONE)
            return;

        this.partner = resident;
        this.partnerEntity = residents.getEntityInstance(resident);
        this.listened = residents.getChat(resident);
        this.listenedRevision = EngineSetting.INDEX_NOT_FOUND;
        this.talkMenu = menuManager.openMenu(RuntimeSetting.MENU_DIALOGUE, window);
        this.closeArmed = false;
        this.ended = false;
        this.listing = false;
        this.caretElapsed = 0f;
        this.caretShown = true;

        typed.setLength(0);
        exchange.begin(ThreadLocalRandom.current().nextLong());

        if (listened == null)
            npcManager.beginTalk(resident, playerManager.getPlayerForWindow(window.getWindowID()));

        refreshOffer();

        if (listened == null) {
            showSaid(resident, DialogueSetting.DIALOGUE_TEXT_NONE);
            refreshHeard();
            return;
        }

        followChat();
    }

    public void closeMenu() {

        if (talkMenu == null)
            return;

        if (listened == null)
            npcManager.endTalk(partner);

        this.partner = EntitySetting.NPC_TABLE_SLOT_NONE;
        this.partnerEntity = null;
        this.listened = null;
        this.trained = false;
        this.linePending = false;
        this.awaiting = false;
        this.talkMenu = menuManager.closeMenu(talkMenu);
    }

    public boolean isOpen() {
        return talkMenu != null;
    }

    // Training \\

    // A trained talk opened on the resident, broken out of any chat it holds — false when a talk is already open or
    // there is no one to talk to
    public boolean beginTrainedTalk(WindowInstance window, int resident) {

        if (talkMenu != null || resident == EntitySetting.NPC_TABLE_SLOT_NONE || !playerManager.isPlayingForWindow(window.getWindowID()))
            return false;

        if (residents.getChat(resident) != null)
            npcManager.endChat(residents.getChat(resident));

        openMenu(window, resident);
        this.trained = true;

        return true;
    }

    // The line waiting is said, as the trainer leaves it
    public void sayPending(CharSequence line) {

        if (!linePending || ended)
            return;

        this.linePending = false;
        answer(line);
    }

    // The line waiting is handed back to be typed again
    public void returnPending() {

        if (!linePending)
            return;

        this.linePending = false;
        typed.setLength(0);
        typed.append(exchange.getHeard());
        exchange.getHeard().setLength(0);
        refreshHeard();
    }

    // The answer waiting stands: it is acted on and heard by those in earshot
    public void acceptAnswer() {

        if (!awaiting)
            return;

        this.awaiting = false;
        settle();
    }

    // The answer waiting is turned down: the resident, put back as it stood, answers the same line again
    public void answerAgain() {

        if (!awaiting || ended)
            return;

        dialogueManager.answerAgain(
                exchange,
                partnerEntity,
                playerManager.getPlayerForWindow(talkMenu.getWindowID()));
        this.answerRevision++;
        refreshOffer();
        showSaid(partner, exchange.getSaid());
        refreshHeard();
    }

    // Words laid into the line being typed, as far as it may run and the font draws
    public void typeText(CharSequence text) {

        if (talkMenu == null || ended)
            return;

        for (int i = 0; i < text.length(); i++)
            if (typed.length() < RuntimeSetting.DIALOGUE_TYPED_MAX_LENGTH
                    && MenuSetting.FONT_DEFAULT_CHARSET.indexOf(text.charAt(i)) != EngineSetting.INDEX_NOT_FOUND)
                typed.append(text.charAt(i));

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
        return exchange;
    }

    // The resident talked with, by its slot, EntitySetting.NPC_TABLE_SLOT_NONE while no talk is open
    public int getPartner() {
        return partner;
    }

    // Listening \\

    // The chat's newest line on the upper paper and the line it answered on the lower, until the player types; a
    // chat that has ended lingers like a talk that has
    private void followChat() {

        if (residents.getChat(partner) != listened) {

            if (!ended)
                end();

            return;
        }

        if (listened.getRevision() == listenedRevision)
            return;

        this.listenedRevision = listened.getRevision();
        showSaid(listened.getSaidBy(), listened.getSaid());
        refreshHeard();
    }

    // The player breaks into the chat it listened to, and the resident it faces turns to the player
    private void breakIn(EntityInstance player) {

        if (listened == null)
            return;

        if (residents.getChat(partner) == listened)
            npcManager.endChat(listened);

        this.listened = null;
        npcManager.beginTalk(partner, player);
    }

    // Typing \\

    private void updateTyping(WindowInstance window) {

        Input rawInput = textInput;

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            say();
            return;
        }

        if (inputManager.bindingClicked(KeyBindings.TALK_DOWN, window)) {
            showReplies();
            return;
        }

        if (rawInput.isKeyClicked(Keys.BACKSPACE) && typed.length() > 0) {
            typed.deleteCharAt(typed.length() - 1);
            refreshHeard();
        }

        this.caretElapsed += internal.getDeltaTime();
        boolean shown = (int) (caretElapsed / RuntimeSetting.DIALOGUE_CARET_BLINK_SECONDS) % 2 == 0;

        if (shown == caretShown)
            return;

        this.caretShown = shown;
        refreshHeard();
    }

    @Override
    public void onChar(char character) {

        if (talkMenu == null || ended || !closeArmed || linePending
                || typed.length() >= RuntimeSetting.DIALOGUE_TYPED_MAX_LENGTH
                || MenuSetting.FONT_DEFAULT_CHARSET.indexOf(character) == EngineSetting.INDEX_NOT_FOUND)
            return;

        this.listing = false;
        typed.append(character);
        this.caretElapsed = 0f;
        this.caretShown = true;
        refreshHeard();
    }

    private void bindTextInput(WindowInstance window) {

        Input rawInput = inputManager.getRawInput(window);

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

    // The lines the player may say next, offered for the talk as it now stands
    private void refreshOffer() {
        dialogueManager.offer(
                exchange,
                partnerEntity,
                playerManager.getPlayerForWindow(talkMenu.getWindowID()),
                offer);
    }

    // The tab flips the lower paper between typing and the quick replies
    public void flipReplies(WindowInstance window) {

        if (talkMenu == null || talkMenu.getWindow() != window || ended)
            return;

        if (listing)
            showTyping();
        else
            showReplies();
    }

    // A line clicked is said
    public void pickReply(String place, WindowInstance window) {

        if (talkMenu == null || talkMenu.getWindow() != window || ended)
            return;

        sayReply(Integer.parseInt(place));
    }

    private void showReplies() {

        if (offer.getCount() == 0)
            return;

        this.listing = true;
        this.marked = 0;
        refreshHeard();
    }

    private void showTyping() {
        this.listing = false;
        refreshHeard();
    }

    // The talk bindings move the mark over the columns, up past the first row back to typing; the say binding says
    // the line marked, and Backspace goes back to typing
    private void updateListing(WindowInstance window) {

        if (inputManager.bindingClicked(KeyBindings.TALK_SAY, window))
            sayReply(marked);
        else if (inputManager.bindingClicked(KeyBindings.TALK_UP, window))
            moveMark(-1, 0);
        else if (inputManager.bindingClicked(KeyBindings.TALK_DOWN, window))
            moveMark(1, 0);
        else if (inputManager.bindingClicked(KeyBindings.TALK_LEFT, window))
            moveMark(0, -1);
        else if (inputManager.bindingClicked(KeyBindings.TALK_RIGHT, window))
            moveMark(0, 1);
        else if (textInput.isKeyClicked(Keys.BACKSPACE))
            showTyping();
    }

    // The mark moved by rows and columns, held where no line lies; a column fills from the top before the next
    private void moveMark(int rowStep, int columnStep) {

        int row = marked % RuntimeSetting.DIALOGUE_REPLY_ROWS + rowStep;
        int place = marked + rowStep + columnStep * RuntimeSetting.DIALOGUE_REPLY_ROWS;

        if (row < 0) {
            showTyping();
            return;
        }

        if (row >= RuntimeSetting.DIALOGUE_REPLY_ROWS || place < 0 || place >= offer.getCount())
            return;

        this.marked = place;
        refreshReplies();
    }

    // Saying a line is typing it: its words are said, and the paper flips back to show the answer
    private void sayReply(int place) {

        if (place >= offer.getCount())
            return;

        this.listing = false;
        typed.setLength(0);
        typed.append(offer.getText(place));
        say();
    }

    // Each line offered on a row of its column, the one marked in the marked colour
    private void refreshReplies() {

        menuManager.ejectAll(talkMenu, RuntimeSetting.ENTRY_DIALOGUE_REPLIES);
        menuManager.ejectAll(talkMenu, RuntimeSetting.ENTRY_DIALOGUE_REPLIES + 1);

        if (!listing)
            return;

        for (int place = 0; place < offer.getCount(); place++)
            injectReply(place);
    }

    private void injectReply(int place) {
        menuManager.inject(
                talkMenu,
                RuntimeSetting.ENTRY_DIALOGUE_REPLIES + place / RuntimeSetting.DIALOGUE_REPLY_ROWS,
                RuntimeSetting.MENU_DIALOGUE_REPLY_ROW,
                row -> {
                    ElementInstance label = row.findChildById(RuntimeSetting.ELEMENT_DIALOGUE_REPLY_LABEL);
                    row.setActionArgOverride(Integer.toString(place));
                    label.setFontText(offer.getText(place).toString());

                    if (place == marked)
                        label.setColorOverride(markedColor);
                });
    }

    // Say \\

    // What was typed is said to the resident; in a trained talk it waits for the trainer, and nothing is said while
    // an answer waits for its verdict
    private void say() {

        if (typed.length() == 0 || linePending || awaiting)
            return;

        if (!trained) {
            answer(typed);
            return;
        }

        exchange.getHeard().setLength(0);
        exchange.getHeard().append(typed);
        typed.setLength(0);
        this.linePending = true;
        refreshHeard();
    }

    // The line is said to the resident and its answer shown; in a trained talk it waits for its verdict, otherwise
    // it stands at once
    private void answer(CharSequence line) {

        EntityInstance player = playerManager.getPlayerForWindow(talkMenu.getWindowID());

        lineScratch.setLength(0);
        lineScratch.append(line);
        breakIn(player);
        exchange.getHeard().setLength(0);
        exchange.getHeard().append(lineScratch);
        dialogueManager.converse(exchange, partnerEntity, player);
        this.answerRevision++;

        typed.setLength(0);
        refreshOffer();
        showSaid(partner, exchange.getSaid());
        refreshHeard();

        if (trained)
            this.awaiting = true;
        else
            settle();
    }

    // The answer stands: those in earshot hear how it moved the resident's regard, and it is acted on
    private void settle() {

        EntityInstance player = playerManager.getPlayerForWindow(talkMenu.getWindowID());

        npcManager.overhear(player, partnerEntity, exchange.getAffinityShift());

        if (npcManager.act(partner, player, exchange))
            end();
    }

    // The talk is over: the resident stops attending, and its last words linger before the menu closes
    private void end() {

        if (listened == null)
            npcManager.endTalk(partner);

        this.ended = true;
        this.endSeconds = RuntimeSetting.DIALOGUE_END_SECONDS;
        showTyping();
    }

    private boolean isEndOver() {

        if (!ended)
            return false;

        this.endSeconds -= internal.getDeltaTime();

        return endSeconds <= 0f;
    }

    // Papers \\

    // The upper paper: what a resident says, under its name
    private void showSaid(int speaker, CharSequence said) {
        setText(RuntimeSetting.ENTRY_DIALOGUE_SAID_NAME, resolveName(speaker));
        SpeechLineUtility.showLines(
                talkMenu,
                RuntimeSetting.ENTRY_DIALOGUE_SAID,
                RuntimeSetting.DIALOGUE_SAID_LINES,
                RuntimeSetting.DIALOGUE_LINE_LENGTH,
                said);
    }

    // The lower paper: the quick replies while it lists them, under the player's name; else what the player is
    // typing under its own name, or before it types while listening in, the line the newest answered under its
    // speaker's name, or else what the player last said
    private void refreshHeard() {

        boolean answered = listened != null && typed.length() == 0 && !listing;

        lineScratch.setLength(0);

        if (!listing)
            lineScratch.append(answered ? listened.getAnswered() : typed.length() > 0 ? typed : exchange.getHeard());

        if (caretShown && !ended && !answered && !listing)
            lineScratch.append(RuntimeSetting.DIALOGUE_CARET);

        setText(RuntimeSetting.ENTRY_DIALOGUE_FLIP_LABEL,
                listing ? RuntimeSetting.DIALOGUE_FLIP_TO_TYPING : RuntimeSetting.DIALOGUE_FLIP_TO_REPLIES);
        setText(RuntimeSetting.ENTRY_DIALOGUE_HEARD_NAME,
                answered ? resolveName(listened.getAnsweredBy()) : RuntimeSetting.DIALOGUE_PLAYER_NAME);
        refreshReplies();
        SpeechLineUtility.showLines(
                talkMenu,
                RuntimeSetting.ENTRY_DIALOGUE_HEARD,
                RuntimeSetting.DIALOGUE_HEARD_LINES,
                RuntimeSetting.DIALOGUE_LINE_LENGTH,
                lineScratch);
    }

    private String resolveName(int speaker) {
        return speaker != EntitySetting.NPC_TABLE_SLOT_NONE
                ? residents.getEntityInstance(speaker).getDispositionHandle().getName()
                : DialogueSetting.DIALOGUE_TEXT_NONE;
    }

    private void setText(int entryPoint, String text) {
        talkMenu.getEntryPoint(entryPoint).setFontText(text);
    }
}

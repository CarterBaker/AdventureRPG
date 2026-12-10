package application.runtime.menueventsmanager.menus.dialogue;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcChatStruct;
import application.bootstrap.entitypipeline.npc.NpcInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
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
     * from whichever OS window this context lives in.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private PlayerManager playerManager;
    private NpcManager npcManager;
    private DialogueManager dialogueManager;

    // Talk
    private DialogueExchangeStruct exchange;
    private NpcInstance partner;
    private MenuInstance talkMenu;
    private boolean closeArmed;
    private boolean ended;
    private float endSeconds;

    // Listening — the chat listened in on and the line of it last shown
    private NpcChatStruct listened;
    private int listenedRevision;

    // Typing
    private Input textInput;
    private StringBuilder typed;
    private StringBuilder lineScratch;
    private float caretElapsed;
    private boolean caretShown;

    // Base \\

    @Override
    protected void create() {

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
        this.dialogueManager = get(DialogueManager.class);
    }

    @Override
    protected void awake() {

        // Talk
        this.exchange = dialogueManager.createExchange();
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

        boolean closePressed = inputManager.bindingClicked(KeyBindings.PAUSE, window) && closeArmed;

        if (closePressed || !isPartnerPresent() || isEndOver()) {
            closeMenu();
            return;
        }

        if (listened != null)
            followChat();

        if (!ended)
            updateTyping();

        this.closeArmed = talkMenu.isVisible();
    }

    @Override
    protected void dispose() {

        releaseTextInput();

        if (partner != null && listened == null)
            npcManager.endTalk(partner);
    }

    // Partner \\

    // The calm resident the window's player faces within reach of a word, none when it faces no such one or a
    // menu already holds its input
    public NpcInstance findPartner(WindowInstance window) {

        int windowID = window.getWindowID();

        if (talkMenu != null || !playerManager.isPlayingForWindow(windowID)
                || window.getMenuListHandle().isInputLocked())
            return null;

        EntityInstance faced = playerManager.findFacedEntityForWindow(windowID, RuntimeSetting.DIALOGUE_REACH_BLOCKS);
        NpcInstance resident = faced != null ? npcManager.findResident(faced) : null;

        return resident != null && !resident.isFallen() && resident.getMind().isPeaceful() ? resident : null;
    }

    // True while the resident is still in the world and, until the talk has ended, still at peace
    private boolean isPartnerPresent() {
        return npcManager.findResident(partner.getEntityInstance()) == partner
                && !partner.isFallen()
                && (ended || partner.getMind().isPeaceful());
    }

    // Open / Close \\

    // A resident chatting with another is listened in on; any other is talked to
    private void openMenu(WindowInstance window, NpcInstance resident) {

        if (resident == null)
            return;

        this.partner = resident;
        this.listened = resident.getChat();
        this.listenedRevision = EngineSetting.INDEX_NOT_FOUND;
        this.talkMenu = menuManager.openMenu(RuntimeSetting.MENU_DIALOGUE, window);
        this.closeArmed = false;
        this.ended = false;
        this.caretElapsed = 0f;
        this.caretShown = true;

        typed.setLength(0);
        exchange.begin(ThreadLocalRandom.current().nextLong());

        if (listened == null) {
            npcManager.beginTalk(resident, playerManager.getPlayerForWindow(window.getWindowID()));
            showSaid(resident, EngineSetting.DIALOGUE_TEXT_NONE);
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

        this.partner = null;
        this.listened = null;
        this.talkMenu = menuManager.closeMenu(talkMenu);
    }

    public boolean isOpen() {
        return talkMenu != null;
    }

    // Listening \\

    // The chat's newest line on the upper paper and the line it answered on the lower, until the player types; a
    // chat that has ended lingers like a talk that has
    private void followChat() {

        if (partner.getChat() != listened) {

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

        if (partner.getChat() == listened)
            npcManager.endChat(listened);

        this.listened = null;
        npcManager.beginTalk(partner, player);
    }

    // Typing \\

    private void updateTyping() {

        Input rawInput = textInput;

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            say();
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

        if (talkMenu == null || ended || !closeArmed || typed.length() >= RuntimeSetting.DIALOGUE_TYPED_MAX_LENGTH
                || EngineSetting.FONT_DEFAULT_CHARSET.indexOf(character) == EngineSetting.INDEX_NOT_FOUND)
            return;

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

    // Say \\

    // What was typed is said to the resident, its answer is shown and acted on, and those in earshot hear it
    private void say() {

        if (typed.length() == 0)
            return;

        EntityInstance player = playerManager.getPlayerForWindow(talkMenu.getWindowID());
        EntityInstance listener = partner.getEntityInstance();

        breakIn(player);
        exchange.getHeard().setLength(0);
        exchange.getHeard().append(typed);
        dialogueManager.converse(exchange, listener, player);
        npcManager.overhear(player, listener, exchange.getAffinityShift());

        typed.setLength(0);
        showSaid(partner, exchange.getSaid());
        refreshHeard();

        if (npcManager.act(partner, player, exchange.getAction()))
            end();
    }

    // The talk is over: the resident stops attending, and its last words linger before the menu closes
    private void end() {

        if (listened == null)
            npcManager.endTalk(partner);

        this.ended = true;
        this.endSeconds = RuntimeSetting.DIALOGUE_END_SECONDS;
    }

    private boolean isEndOver() {

        if (!ended)
            return false;

        this.endSeconds -= internal.getDeltaTime();

        return endSeconds <= 0f;
    }

    // Papers \\

    // The upper paper: what a resident says, under its name
    private void showSaid(NpcInstance speaker, CharSequence said) {
        setText(RuntimeSetting.ENTRY_DIALOGUE_SAID_NAME, resolveName(speaker));
        SpeechLineUtility.showLines(
                talkMenu,
                RuntimeSetting.ENTRY_DIALOGUE_SAID,
                RuntimeSetting.DIALOGUE_SAID_LINES,
                RuntimeSetting.DIALOGUE_LINE_LENGTH,
                said);
    }

    // The lower paper: what the player is typing under its own name, or before it types while listening in, the
    // line the newest answered under its speaker's name, or else what the player last said
    private void refreshHeard() {

        boolean answered = listened != null && typed.length() == 0;

        lineScratch.setLength(0);
        lineScratch.append(answered ? listened.getAnswered() : typed.length() > 0 ? typed : exchange.getHeard());

        if (caretShown && !ended && !answered)
            lineScratch.append(RuntimeSetting.DIALOGUE_CARET);

        setText(RuntimeSetting.ENTRY_DIALOGUE_HEARD_NAME,
                answered ? resolveName(listened.getAnsweredBy()) : RuntimeSetting.DIALOGUE_PLAYER_NAME);
        SpeechLineUtility.showLines(
                talkMenu,
                RuntimeSetting.ENTRY_DIALOGUE_HEARD,
                RuntimeSetting.DIALOGUE_HEARD_LINES,
                RuntimeSetting.DIALOGUE_LINE_LENGTH,
                lineScratch);
    }

    private String resolveName(NpcInstance speaker) {
        return speaker != null
                ? speaker.getEntityInstance().getDispositionHandle().getName()
                : EngineSetting.DIALOGUE_TEXT_NONE;
    }

    private void setText(int entryPoint, String text) {
        talkMenu.getEntryPoint(entryPoint).setFontText(text);
    }
}

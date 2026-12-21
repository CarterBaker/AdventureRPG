package application.bootstrap.musicpipeline.instrumentmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.music.SongbookBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.performance.PerformanceInstance;
import application.bootstrap.musicpipeline.util.NoteUtility;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.InputNameUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;

public class InstrumentSystem extends SystemPackage {

    /*
     * Play mode in this window. With an instrument in the main hand, the play
     * instrument binding takes it up through the window's PerformanceInstance,
     * unless the player's race has no clips for it, which a notice says. While
     * it plays, PlayerManager holds the player still and out of play, so no
     * other binding reaches the world, and this system reads its own: the
     * note keys sound while held, the octave and loudness bindings step, the
     * songbook binding opens SongbookBranch's menu, which the songbook or
     * leave binding closes again, and the leave or play instrument binding
     * puts the instrument down. The bindings that opened it are
     * ignored the frame it opens. Another menu taking the window, the
     * instrument leaving the hand or the player going leaves play mode too,
     * and leaving stops any song. A small panel names the instrument, the
     * octave the keys reach and their loudness, rewritten only when one
     * changes.
     */

    // Internal
    private PlayerManager playerManager;
    private InputManager inputManager;
    private MenuManager menuManager;
    private SongbookBranch songbookBranch;

    // Performance
    private PerformanceInstance performanceInstance;
    private short instrumentID;

    // Menus
    private MenuInstance playingMenuInstance;
    private MenuInstance noticeMenuInstance;
    private float noticeCountdown;

    // Labels
    private int shownOctavePitch;
    private int shownVelocity;
    private boolean shownSong;

    // Internal \\

    @Override
    protected void create() {

        // Performance
        this.performanceInstance = create(PerformanceInstance.class);
        this.instrumentID = MusicSetting.INSTRUMENT_NONE;
    }

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.inputManager = get(InputManager.class);
        this.menuManager = get(MenuManager.class);
        this.songbookBranch = get(SongbookBranch.class);
    }

    @Override
    protected void dispose() {
        leave();
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        updateNotice();

        if (!performanceInstance.isPerforming()) {

            if (inputManager.bindingClicked(KeyBindings.PLAY_INSTRUMENT, windowInstance)
                    && playerManager.isPlayingForWindow(windowInstance.getWindowID()))
                enter(windowInstance);

            return;
        }

        if (!isStillPlayable(windowInstance)) {
            leave();
            return;
        }

        if (songbookBranch.isOpen())
            updateSongbook(windowInstance);
        else if (updateBindings(windowInstance))
            return;

        performanceInstance.update(internal.getDeltaTime());
        refreshLabels();
    }

    private boolean updateBindings(WindowInstance windowInstance) {

        if (inputManager.bindingClicked(KeyBindings.LEAVE_INSTRUMENT, windowInstance)
                || inputManager.bindingClicked(KeyBindings.PLAY_INSTRUMENT, windowInstance)) {
            leave();
            return true;
        }

        if (inputManager.bindingClicked(KeyBindings.SONGBOOK, windowInstance)) {
            performanceInstance.releaseKeys();
            songbookBranch.openMenu(performanceInstance, windowInstance);
            return false;
        }

        for (int key = 0; key < KeyBindings.NOTES.length; key++)
            updateKey(key, inputManager.bindingHeld(KeyBindings.NOTES[key], windowInstance));

        if (inputManager.bindingClicked(KeyBindings.OCTAVE_DOWN, windowInstance))
            performanceInstance.stepOctave(-1);

        if (inputManager.bindingClicked(KeyBindings.OCTAVE_UP, windowInstance))
            performanceInstance.stepOctave(1);

        if (inputManager.bindingClicked(KeyBindings.SOFTER, windowInstance))
            performanceInstance.stepVelocity(-1);

        if (inputManager.bindingClicked(KeyBindings.LOUDER, windowInstance))
            performanceInstance.stepVelocity(1);

        return false;
    }

    private void updateSongbook(WindowInstance windowInstance) {
        if (inputManager.bindingClicked(KeyBindings.LEAVE_INSTRUMENT, windowInstance)
                || inputManager.bindingClicked(KeyBindings.SONGBOOK, windowInstance))
            songbookBranch.closeMenu();
    }

    private void updateKey(int key, boolean held) {

        if (held == performanceInstance.isPressed(key))
            return;

        if (held)
            performanceInstance.press(key);
        else
            performanceInstance.release(key);
    }

    // Enter / Leave \\

    private void enter(WindowInstance windowInstance) {

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowInstance.getWindowID());
        short heldInstrumentID = resolveHeldInstrument(playerEntityInstance);

        if (heldInstrumentID == MusicSetting.INSTRUMENT_NONE)
            return;

        if (!performanceInstance.begin(playerEntityInstance, heldInstrumentID)) {
            showNotice(MusicSetting.PLAYING_NOTICE_RACE, windowInstance);
            return;
        }

        this.instrumentID = heldInstrumentID;
        playerManager.setPerformingForWindow(windowInstance.getWindowID(), true);
        this.playingMenuInstance = menuManager.openMenu(MusicSetting.MENU_PLAYING, windowInstance);
        playingMenuInstance.getEntryPoint(MusicSetting.ENTRY_PLAYING_TITLE)
                .setFontText(performanceInstance.getInstrumentHandle().getDisplayName());
        this.shownOctavePitch = EngineSetting.INDEX_NOT_FOUND;
    }

    private void leave() {

        if (!performanceInstance.isPerforming())
            return;

        WindowInstance windowInstance = context.getWindow();

        songbookBranch.closeMenu();
        performanceInstance.end();
        playerManager.setPerformingForWindow(windowInstance.getWindowID(), false);
        this.playingMenuInstance = menuManager.closeMenu(playingMenuInstance);
        this.instrumentID = MusicSetting.INSTRUMENT_NONE;
    }

    private boolean isStillPlayable(WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();

        if (!playerManager.hasPlayerForWindow(windowID))
            return false;

        if (!songbookBranch.isOpen() && windowInstance.getMenuListHandle().isInputLocked())
            return false;

        return resolveHeldInstrument(playerManager.getPlayerForWindow(windowID)) == instrumentID;
    }

    private short resolveHeldInstrument(EntityInstance playerEntityInstance) {

        ItemInstance heldItemInstance = playerEntityInstance.getInventoryHandle().getMainHand();

        return heldItemInstance != null && heldItemInstance.getItemDefinitionHandle().hasInstrument()
                ? heldItemInstance.getItemDefinitionHandle().getInstrumentID()
                : MusicSetting.INSTRUMENT_NONE;
    }

    // Notice \\

    private void showNotice(String text, WindowInstance windowInstance) {

        if (noticeMenuInstance == null)
            this.noticeMenuInstance = menuManager.openMenu(MusicSetting.MENU_PLAYING_NOTICE, windowInstance);

        noticeMenuInstance.getEntryPoint(MusicSetting.ENTRY_PLAYING_NOTICE).setFontText(text);
        this.noticeCountdown = MusicSetting.PLAYING_NOTICE_SECONDS;
    }

    private void updateNotice() {

        if (noticeMenuInstance == null)
            return;

        this.noticeCountdown -= internal.getDeltaTime();

        if (noticeCountdown <= 0f)
            this.noticeMenuInstance = menuManager.closeMenu(noticeMenuInstance);
    }

    // Labels \\

    private void refreshLabels() {

        int octavePitch = performanceInstance.getBaseOctavePitch();
        int velocity = performanceInstance.getVelocity();
        boolean song = performanceInstance.isSongPlaying();

        if (octavePitch == shownOctavePitch && velocity == shownVelocity && song == shownSong)
            return;

        this.shownOctavePitch = octavePitch;
        this.shownVelocity = velocity;
        this.shownSong = song;

        playingMenuInstance.getEntryPoint(MusicSetting.ENTRY_PLAYING_DETAIL).setFontText(String.format(
                MusicSetting.PLAYING_DETAIL_FORMAT,
                NoteUtility.toNoteName(octavePitch),
                NoteUtility.toNoteName(octavePitch + MusicSetting.NOTE_SEMITONES_PER_OCTAVE),
                velocity));
        playingMenuInstance.getEntryPoint(MusicSetting.ENTRY_PLAYING_HINT).setFontText(String.format(
                song ? MusicSetting.PLAYING_SONG_FORMAT : MusicSetting.PLAYING_HINT_FORMAT,
                InputNameUtility.getName(KeyBindings.SONGBOOK),
                InputNameUtility.getName(KeyBindings.LEAVE_INSTRUMENT)));
    }
}

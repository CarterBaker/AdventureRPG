package application.bootstrap.musicpipeline.songmanager;

import java.util.SplittableRandom;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.soundpipeline.soundcue.SoundLoopInstance;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.soundpipeline.soundmanager.SoundListenerSystem;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class MusicSoundSystem extends SystemPackage {

    /*
     * Plays this window's music. At the main menu — no player yet, the world
     * seen from one of its cameras, or a character being made — the menu's
     * theme is held as a loop. In the world a piece is played now and
     * then — the day's while the sun is up, the night's once it is down —
     * each followed by a silence of a random length before the next, so the
     * music comes and goes rather than running on. Only the window that is
     * heard plays music, unless it is pinned quiet; one that stops being
     * heard lets its theme fade and stops its piece, and starts again after a
     * short silence.
     */

    // Internal
    private SoundManager soundManager;
    private SoundCueManager soundCueManager;
    private PlayerManager playerManager;
    private WorldSystem worldSystem;
    private SoundListenerSystem soundListenerSystem;

    // Menu
    private SoundLoopInstance menuThemeSoundLoopInstance;

    // Pieces
    private int dayCueID;
    private int nightCueID;
    private int pieceVoice;
    private float silenceSeconds;
    private SplittableRandom random;

    // Internal \\

    @Override
    protected void create() {

        // Pieces
        this.pieceVoice = EngineSetting.INDEX_NOT_FOUND;
        this.silenceSeconds = MusicSetting.SOUND_MUSIC_FIRST_GAP_SECONDS;
        this.random = new SplittableRandom(MusicSetting.SOUND_MUSIC_RANDOM_SEED);
    }

    @Override
    protected void get() {

        this.soundManager = get(SoundManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.playerManager = get(PlayerManager.class);
        this.worldSystem = get(WorldSystem.class);
        this.soundListenerSystem = get(SoundListenerSystem.class);
    }

    @Override
    protected void awake() {

        // Menu
        this.menuThemeSoundLoopInstance = create(SoundLoopInstance.class);
        menuThemeSoundLoopInstance.constructor(
                soundCueManager.getCueIDFromCueName(MusicSetting.SOUND_CUE_MUSIC_MENU));

        // Pieces
        this.dayCueID = soundCueManager.getCueIDFromCueName(MusicSetting.SOUND_CUE_MUSIC_DAY);
        this.nightCueID = soundCueManager.getCueIDFromCueName(MusicSetting.SOUND_CUE_MUSIC_NIGHT);
    }

    @Override
    protected void dispose() {

        menuThemeSoundLoopInstance.stop();
        stopPiece();
    }

    // Update \\

    @Override
    protected void update() {

        int windowID = context.getWindow().getWindowID();
        boolean heard = soundListenerSystem.isAmbientHere();
        boolean inWorld = playerManager.hasPlayerForWindow(windowID)
                && !playerManager.isMenuViewForWindow(windowID)
                && !playerManager.isCharacterPreview(windowID);

        menuThemeSoundLoopInstance.hold(heard && !inWorld ? 1f : 0f);

        if (heard && inWorld)
            playPieces();
        else
            stopPiece();
    }

    private void playPieces() {

        if (soundManager.isVoicePlaying(pieceVoice) || soundManager.isVoicePaused(pieceVoice))
            return;

        this.silenceSeconds -= internal.getDeltaTime();

        if (silenceSeconds > 0f)
            return;

        this.pieceVoice = soundCueManager.playCue(isDay() ? dayCueID : nightCueID);
        this.silenceSeconds = MusicSetting.SOUND_MUSIC_GAP_SECONDS_MIN + (float) random.nextDouble()
                * (MusicSetting.SOUND_MUSIC_GAP_SECONDS_MAX - MusicSetting.SOUND_MUSIC_GAP_SECONDS_MIN);
    }

    private void stopPiece() {

        soundManager.stopVoice(pieceVoice);
        this.pieceVoice = EngineSetting.INDEX_NOT_FOUND;
        this.silenceSeconds = MusicSetting.SOUND_MUSIC_FIRST_GAP_SECONDS;
    }

    private boolean isDay() {

        GridInstance gridInstance = worldSystem.getGridInstance();

        return gridInstance == null || gridInstance.getClockInstance().getSolarElevation() > 0.0;
    }
}

package application.bootstrap.musicpipeline.performance;

import java.util.Arrays;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityActionHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.notesetmanager.NoteSetManager;
import application.bootstrap.musicpipeline.samplermanager.SamplerManager;
import application.bootstrap.musicpipeline.song.SongPlaybackInstance;
import application.bootstrap.musicpipeline.util.NoteUtility;
import engine.root.EngineSetting;
import engine.root.InstancePackage;

public class PerformanceInstance extends InstancePackage {

    /*
     * An entity playing the instrument it holds, for the system that drives it and calls update every frame. begin
     * takes up an instrument the entity's rig has clips for, asks for its samples and raises the PLAY stance with the
     * instrument's hold clip; while any note sounds the play clip loops instead, staying a moment past the last so
     * quick notes do not flicker between the two. Keys play the thirteen notes from the octave's C to the next, moved
     * into the instrument's range by octaves, as placed notes heard from where the entity stands; the octave and the
     * velocity step up and down. A song part plays through one reused SongPlaybackInstance on the instrument, fitted to
     * its range and placed at the entity. A stance cut short by a blow is raised again once the hands are free. end
     * lets every note go, stops the song and lowers the stance. Nothing allocates once begun.
     */

    // Internal
    private InstrumentManager instrumentManager;
    private NoteSetManager noteSetManager;
    private SamplerManager samplerManager;

    // Performer
    private EntityInstance entityEntityInstance;
    private InstrumentHandle instrumentHandle;
    private AnimationClipHandle holdAnimationClipHandle;
    private AnimationClipHandle playAnimationClipHandle;
    private AnimationClipHandle shownAnimationClipHandle;
    private float sinceSounding;

    // Keys
    private int[] keyNotes;
    private int baseOctavePitch;
    private int velocity;

    // Song
    private SongPlaybackInstance songPlaybackInstance;

    // Internal \\

    @Override
    protected void create() {

        // Keys
        this.keyNotes = new int[MusicSetting.PERFORMANCE_KEY_COUNT];
        Arrays.fill(keyNotes, EngineSetting.INDEX_NOT_FOUND);

        // Song
        this.songPlaybackInstance = create(SongPlaybackInstance.class);
    }

    @Override
    protected void get() {

        this.instrumentManager = get(InstrumentManager.class);
        this.noteSetManager = get(NoteSetManager.class);
        this.samplerManager = get(SamplerManager.class);
    }

    // Playback \\

    public boolean canPlay(EntityInstance entityInstance, short instrumentID) {
        return instrumentManager.getInstrumentHandleFromInstrumentID(instrumentID).hasRig(resolveRig(entityInstance));
    }

    public boolean begin(EntityInstance entityInstance, short instrumentID) {

        if (!canPlay(entityInstance, instrumentID))
            return false;

        end();

        InstrumentHandle instrumentHandle = instrumentManager.getInstrumentHandleFromInstrumentID(instrumentID);
        RigHandle rigHandle = resolveRig(entityInstance);

        this.entityEntityInstance = entityInstance;
        this.instrumentHandle = instrumentHandle;
        this.holdAnimationClipHandle = instrumentHandle.getHoldClip(rigHandle);
        this.playAnimationClipHandle = instrumentHandle.getPlayClip(rigHandle);
        this.shownAnimationClipHandle = null;
        this.sinceSounding = MusicSetting.PERFORMANCE_PLAY_LINGER_SECONDS;
        this.baseOctavePitch = resolveCentreOctave(instrumentHandle);
        this.velocity = MusicSetting.PERFORMANCE_VELOCITY_DEFAULT;

        noteSetManager.prepare(instrumentHandle.getNoteSetID());
        songPlaybackInstance.setPlace(entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct());
        animate();

        return true;
    }

    public void end() {

        if (entityEntityInstance == null)
            return;

        releaseKeys();
        songPlaybackInstance.stop();
        songPlaybackInstance.setPlace(null, null);

        EntityActionHandle entityActionHandle = entityEntityInstance.getEntityActionHandle();

        if (entityActionHandle.getAction() == EntityAction.PLAY)
            entityActionHandle.release();

        this.entityEntityInstance = null;
        this.instrumentHandle = null;
        this.shownAnimationClipHandle = null;
    }

    // Keys \\

    public void press(int key) {

        if (entityEntityInstance == null)
            return;

        release(key);
        keyNotes[key] = samplerManager.noteOnAt(
                instrumentHandle.getInstrumentID(),
                resolveKeyPitch(key),
                velocity,
                entityEntityInstance.getWorldHandle(),
                entityEntityInstance.getWorldPositionStruct());
    }

    public boolean isPressed(int key) {
        return keyNotes[key] != EngineSetting.INDEX_NOT_FOUND;
    }

    public void release(int key) {

        if (keyNotes[key] == EngineSetting.INDEX_NOT_FOUND)
            return;

        samplerManager.noteOff(keyNotes[key]);
        keyNotes[key] = EngineSetting.INDEX_NOT_FOUND;
    }

    public void releaseKeys() {
        for (int key = 0; key < keyNotes.length; key++)
            release(key);
    }

    public void stepOctave(int direction) {

        if (entityEntityInstance == null)
            return;

        int octave = MusicSetting.NOTE_SEMITONES_PER_OCTAVE;

        releaseKeys();
        this.baseOctavePitch = Math.clamp(
                baseOctavePitch + direction * octave,
                Math.floorDiv(instrumentHandle.getLow(), octave) * octave,
                Math.floorDiv(instrumentHandle.getHigh(), octave) * octave);
    }

    public void stepVelocity(int direction) {
        this.velocity = Math.clamp(
                velocity + direction * MusicSetting.PERFORMANCE_VELOCITY_STEP,
                MusicSetting.NOTE_VELOCITY_MIN,
                MusicSetting.NOTE_VELOCITY_MAX);
    }

    private int resolveKeyPitch(int key) {
        return NoteUtility.fitToRange(baseOctavePitch + key, instrumentHandle.getLow(), instrumentHandle.getHigh());
    }

    private int resolveCentreOctave(InstrumentHandle instrumentHandle) {

        int octave = MusicSetting.NOTE_SEMITONES_PER_OCTAVE;
        int centre =
                (instrumentHandle.getLow() + instrumentHandle.getHigh()) / EngineSetting.HALVES_PER_WHOLE
                - MusicSetting.PERFORMANCE_KEY_CENTRE;

        return Math.round((float) centre / octave) * octave;
    }

    // Song \\

    public void playSong(short songID, int lane) {
        if (entityEntityInstance != null)
            songPlaybackInstance.play(songID, instrumentHandle.getInstrumentID(), lane);
    }

    public boolean playUserSong(String songName, int lane) {
        return entityEntityInstance != null
                && songPlaybackInstance.playUserSong(songName, instrumentHandle.getInstrumentID(), lane);
    }

    public void stopSong() {
        songPlaybackInstance.stop();
    }

    // Update \\

    public void update(float deltaTime) {

        if (entityEntityInstance == null)
            return;

        songPlaybackInstance.update(deltaTime);
        this.sinceSounding = isSounding() ? 0f : sinceSounding + deltaTime;
        animate();
    }

    private void animate() {

        EntityActionHandle entityActionHandle = entityEntityInstance.getEntityActionHandle();
        AnimationClipHandle animationClipHandle =
                sinceSounding < MusicSetting.PERFORMANCE_PLAY_LINGER_SECONDS ? playAnimationClipHandle
                : holdAnimationClipHandle;
        boolean playing = entityActionHandle.getAction() == EntityAction.PLAY;

        if (playing && animationClipHandle == shownAnimationClipHandle || !playing && entityActionHandle.isActing())
            return;

        entityActionHandle
                .holdMove(EntityAction.PLAY, CombatDirection.NEUTRAL, CombatSetting.WEAPON_NONE, animationClipHandle,
                animationClipHandle.getDuration());
        this.shownAnimationClipHandle = animationClipHandle;
    }

    private boolean isSounding() {

        for (int key = 0; key < keyNotes.length; key++)
            if (keyNotes[key] != EngineSetting.INDEX_NOT_FOUND)
                return true;

        return songPlaybackInstance.getHeldCount() > 0;
    }

    // Utility \\

    private RigHandle resolveRig(EntityInstance entityInstance) {
        return entityInstance.getRaceData().getRigHandle();
    }

    // Accessible \\

    public boolean isPerforming() {
        return entityEntityInstance != null;
    }

    public InstrumentHandle getInstrumentHandle() {
        return instrumentHandle;
    }

    public boolean isSongPlaying() {
        return songPlaybackInstance.isPlaying();
    }

    public int getBaseOctavePitch() {
        return baseOctavePitch;
    }

    public int getVelocity() {
        return velocity;
    }
}

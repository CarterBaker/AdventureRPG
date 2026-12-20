package application.bootstrap.musicpipeline.song;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.notesetmanager.NoteSetManager;
import application.bootstrap.musicpipeline.samplermanager.SamplerManager;
import application.bootstrap.musicpipeline.songmanager.SongManager;
import application.bootstrap.musicpipeline.util.NoteUtility;
import application.bootstrap.musicpipeline.util.SongFlattenUtility;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SongPlaybackInstance extends InstancePackage {

    /*
     * Plays one song, as a sequencer plays an arrangement, for the system that owns it and calls update every frame.
     * play lays the song out flat once — one lane of it or all, nested songs opened in place with their offset and
     * transpose — resolves every instrument once, an override standing in for each when given, and asks for their
     * samples; the clock starts once they have all landed. Each update turns the seconds played into a tick through the
     * song's tempo map and walks every clip's packed notes from the last tick to it, letting go the notes whose end has
     * passed and sounding those whose start has, through SamplerManager at the volume their clips and lanes give them;
     * a sound clip plays its sound through SoundManager from as far in as the clip starts and stops where it ends. A
     * player's song is held by name while it plays and let go when it stops or ends. A song can instead follow a clock
     * its owner drives, as the recorder's timeline does: follow lays it out the same way and followTo walks it to the
     * tick the owner's clock has reached, from the first tick it is given: every note begun before it and still held
     * there is struck at once, as a sequencer chases notes, and every note already ended is passed over, so it plays
     * from wherever the clock stands; every note it sounds is scaled by the volume it follows at. Played on an override
     * instrument, the song is moved by the whole octaves that centre its notes in the instrument's range and any note
     * still outside is moved into it by octaves, so every note sounds. Placed at someone's position, its notes are
     * heard from there and fade with distance. Every cursor and held note is kept on the instance, so playing allocates
     * nothing once a song of its size has been played.
     */

    // Internal
    private SongManager songManager;
    private SamplerManager samplerManager;
    private SoundManager soundManager;
    private InstrumentManager instrumentManager;
    private NoteSetManager noteSetManager;

    // Song
    private SongHandle songHandle;
    private SongTempoStruct songTempoStruct;
    private int length;

    // Layout
    private ObjectArrayList<SongCursorStruct> cursors;
    private int cursorCount;

    // Held
    private int[] heldNotes;
    private int[] heldEndTicks;
    private int heldCount;

    // Fit
    private boolean fitting;
    private int fitShift;
    private int fitLow;
    private int fitHigh;

    // Place
    private WorldHandle placeWorldHandle;
    private WorldPositionStruct placeWorldPositionStruct;

    // Clock
    private boolean playing;
    private boolean ready;
    private double secondsPlayed;
    private int lastTick;
    private float volume;

    // Internal \\

    @Override
    protected void create() {

        // Layout
        this.cursors = new ObjectArrayList<>();

        // Held
        this.heldNotes = new int[MusicSetting.SONG_PLAYBACK_HELD_NOTE_COUNT];
        this.heldEndTicks = new int[MusicSetting.SONG_PLAYBACK_HELD_NOTE_COUNT];

        // Clock
        this.lastTick = MusicSetting.SONG_PLAYBACK_START_TICK;
        this.volume = MusicSetting.SAMPLER_NOTE_FULL_VOLUME;
    }

    @Override
    protected void get() {

        this.songManager = get(SongManager.class);
        this.samplerManager = get(SamplerManager.class);
        this.soundManager = get(SoundManager.class);
        this.instrumentManager = get(InstrumentManager.class);
        this.noteSetManager = get(NoteSetManager.class);
    }

    // Play \\

    public void play(short songID, short instrumentOverride, int lane) {
        start(songManager.getSongHandleFromSongID(songID), instrumentOverride, lane);
    }

    public boolean playUserSong(String songName, short instrumentOverride, int lane) {

        SongHandle userSongHandle = songManager.loadUserSong(songName);

        if (userSongHandle == null) {
            stop();
            return false;
        }

        start(userSongHandle, instrumentOverride, lane);

        return true;
    }

    private void start(SongHandle songHandle, short instrumentOverride, int lane) {
        lay(songHandle, songHandle.getSongData(), instrumentOverride, lane, MusicSetting.SAMPLER_NOTE_FULL_VOLUME);
    }

    private void lay(SongHandle songHandle, SongData songData, short instrumentOverride, int lane, float volume) {

        stop();

        this.songHandle = songHandle;
        this.songTempoStruct = songData.getTempo();
        this.length = songData.getLength();
        this.cursorCount = SongFlattenUtility.flatten(songData, lane, cursors);

        for (int i = 0; i < cursorCount; i++)
            resolve(cursors.get(i), instrumentOverride);

        fit(instrumentOverride);
        this.playing = true;
        this.ready = false;
        this.secondsPlayed = 0.0;
        this.lastTick = MusicSetting.SONG_PLAYBACK_START_TICK;
        this.volume = volume;
    }

    private void fit(short instrumentOverride) {

        this.fitting = instrumentOverride != MusicSetting.INSTRUMENT_NONE;

        if (!fitting)
            return;

        InstrumentHandle instrumentHandle = instrumentManager.getInstrumentHandleFromInstrumentID(instrumentOverride);
        int lowest = MusicSetting.NOTE_PITCH_MAX;
        int highest = MusicSetting.NOTE_PITCH_MIN;

        for (int i = 0; i < cursorCount; i++) {

            SongCursorStruct songCursorStruct = cursors.get(i);

            if (songCursorStruct.getKind() != SongClipKind.NOTES)
                continue;

            for (int note = 0; note < songCursorStruct.getClip().getNoteCount(); note++) {

                if (!songCursorStruct.playsNote(note))
                    continue;

                lowest = Math.min(lowest, songCursorStruct.getNotePitch(note));
                highest = Math.max(highest, songCursorStruct.getNotePitch(note));
            }
        }

        this.fitLow = instrumentHandle.getLow();
        this.fitHigh = instrumentHandle.getHigh();
        this.fitShift = lowest <= highest ? NoteUtility.resolveOctaveShift(lowest, highest, fitLow, fitHigh) : 0;
    }

    // Place \\

    public void setPlace(WorldHandle worldHandle, WorldPositionStruct placeWorldPositionStruct) {

        this.placeWorldHandle = worldHandle;
        this.placeWorldPositionStruct = placeWorldPositionStruct;
    }

    // Follow \\

    public void follow(SongData songData, float volume) {
        lay(null, songData, MusicSetting.INSTRUMENT_NONE, MusicSetting.SONG_LANE_ALL, volume);
    }

    public void setVolume(float volume) {
        this.volume = volume;
    }

    public void followTo(double tick) {

        if (!playing || !isReady())
            return;

        int at = (int) tick;

        if (lastTick == MusicSetting.SONG_PLAYBACK_START_TICK)
            skipTo(at);

        letGoNotes(at);

        for (int i = 0; i < cursorCount; i++)
            walk(cursors.get(i), at);

        this.lastTick = at;
    }

    private void skipTo(int tick) {

        for (int i = 0; i < cursorCount; i++) {

            SongCursorStruct songCursorStruct = cursors.get(i);

            if (songCursorStruct.getKind() != SongClipKind.NOTES)
                continue;

            int next = findFirstNote(songCursorStruct, tick);

            chaseNotes(songCursorStruct, next, tick);
            songCursorStruct.setNextNote(next);
        }

        this.lastTick = tick - 1;
    }

    private void chaseNotes(SongCursorStruct songCursorStruct, int next, int tick) {
        for (int note = findFirstNote(songCursorStruct, songCursorStruct.getWindowStart()); note < next; note++)
            if (songCursorStruct.playsNote(note) && songCursorStruct.getNoteEndTick(note) > tick)
                playNote(songCursorStruct, note);
    }

    private void resolve(SongCursorStruct songCursorStruct, short instrumentOverride) {

        if (songCursorStruct.getKind() == SongClipKind.SOUND) {
            songCursorStruct.setSoundID(soundManager.findSoundID(songCursorStruct.getClip().getSoundName()));
            return;
        }

        if (instrumentOverride != MusicSetting.INSTRUMENT_NONE)
            songCursorStruct.setInstrumentID(instrumentOverride);

        noteSetManager.prepare(resolveNoteSetID(songCursorStruct));
        songCursorStruct.setNextNote(findFirstNote(songCursorStruct, songCursorStruct.getWindowStart()));
    }

    private int findFirstNote(SongCursorStruct songCursorStruct, int tick) {

        int from = Math.max(tick, songCursorStruct.getWindowStart());
        int note = 0;

        while (note < songCursorStruct.getClip().getNoteCount() && songCursorStruct.getNoteTick(note) < from)
            note++;

        return note;
    }

    // Stop \\

    public void stop() {

        for (int i = 0; i < heldCount; i++)
            samplerManager.noteOff(heldNotes[i]);

        for (int i = 0; i < cursorCount; i++)
            stopSound(cursors.get(i));

        if (songHandle != null && songHandle.isUserSong())
            songManager.releaseUserSong(songHandle);

        this.heldCount = 0;
        this.cursorCount = 0;
        this.songHandle = null;
        this.playing = false;
    }

    // Update \\

    public void update(float deltaTime) {

        if (!playing || !isReady())
            return;

        if (lastTick != MusicSetting.SONG_PLAYBACK_START_TICK)
            this.secondsPlayed += deltaTime;

        int tick = (int) songTempoStruct.toTicks(secondsPlayed);

        letGoNotes(tick);

        for (int i = 0; i < cursorCount; i++)
            walk(cursors.get(i), tick);

        this.lastTick = tick;

        if (tick >= length && heldCount == 0)
            stop();
    }

    private boolean isReady() {

        if (ready)
            return true;

        for (int i = 0; i < cursorCount; i++) {

            SongCursorStruct songCursorStruct = cursors.get(i);

            if (songCursorStruct.getKind() == SongClipKind.NOTES
                    && !noteSetManager.isReady(resolveNoteSetID(songCursorStruct)))
                return false;
        }

        this.ready = true;

        return true;
    }

    private void walk(SongCursorStruct songCursorStruct, int tick) {

        if (songCursorStruct.getKind() == SongClipKind.SOUND) {
            walkSound(songCursorStruct, tick);
            return;
        }

        SongClipStruct songClipStruct = songCursorStruct.getClip();
        int note = songCursorStruct.getNextNote();

        for (; note < songClipStruct.getNoteCount() && songCursorStruct.getNoteTick(note) <= tick; note++)
            if (songCursorStruct.playsNote(note))
                playNote(songCursorStruct, note);

        songCursorStruct.setNextNote(note);
    }

    private void playNote(SongCursorStruct songCursorStruct, int note) {

        short instrumentID = songCursorStruct.getInstrumentID();
        int pitch = resolvePitch(songCursorStruct.getNotePitch(note));
        int velocity = songCursorStruct.getClip().getNoteVelocity(note);
        float gain = songCursorStruct.getGain() * volume;
        int noteHandle = placeWorldPositionStruct != null
                ? samplerManager
                        .noteOnAt(instrumentID, pitch, velocity, gain, placeWorldHandle, placeWorldPositionStruct)
                : samplerManager.noteOn(instrumentID, pitch, velocity, gain);

        if (noteHandle != EngineSetting.INDEX_NOT_FOUND)
            hold(noteHandle, songCursorStruct.getNoteEndTick(note));
    }

    private void walkSound(SongCursorStruct songCursorStruct, int tick) {

        int windowStart = songCursorStruct.getWindowStart();

        if (songCursorStruct.getSoundID() != EngineSetting.INDEX_NOT_FOUND && windowStart > lastTick
                && windowStart <= tick)
            songCursorStruct.setVoice(soundManager.playSound(
                    songCursorStruct.getSoundID(),
                    songCursorStruct.getGain() * volume,
                    NoteUtility.toPitchRatio(songCursorStruct.getTranspose(), 0, 0f),
                    (float) (songTempoStruct.toSeconds(windowStart)
                    - songTempoStruct.toSeconds(songCursorStruct.toSongTick(0)))));

        if (songCursorStruct.getWindowEnd() <= tick)
            stopSound(songCursorStruct);
    }

    private void stopSound(SongCursorStruct songCursorStruct) {

        if (songCursorStruct.getVoice() == EngineSetting.INDEX_NOT_FOUND)
            return;

        soundManager.stopVoice(songCursorStruct.getVoice());
        songCursorStruct.setVoice(EngineSetting.INDEX_NOT_FOUND);
    }

    // Held \\

    private void hold(int noteHandle, int endTick) {

        if (heldCount == heldNotes.length)
            letGo(findSoonestEnd());

        heldNotes[heldCount] = noteHandle;
        heldEndTicks[heldCount] = endTick;
        heldCount++;
    }

    private void letGoNotes(int tick) {
        for (int i = heldCount - 1; i >= 0; i--)
            if (heldEndTicks[i] <= tick)
                letGo(i);
    }

    private void letGo(int held) {

        samplerManager.noteOff(heldNotes[held]);
        heldCount--;
        heldNotes[held] = heldNotes[heldCount];
        heldEndTicks[held] = heldEndTicks[heldCount];
    }

    private int findSoonestEnd() {

        int soonest = 0;

        for (int i = 1; i < heldCount; i++)
            if (heldEndTicks[i] < heldEndTicks[soonest])
                soonest = i;

        return soonest;
    }

    // Utility \\

    private int resolvePitch(int pitch) {
        return fitting ? NoteUtility.fitToRange(pitch + fitShift, fitLow, fitHigh) : pitch;
    }

    private short resolveNoteSetID(SongCursorStruct songCursorStruct) {
        return instrumentManager.getInstrumentHandleFromInstrumentID(songCursorStruct.getInstrumentID()).getNoteSetID();
    }

    // Accessible \\

    public boolean isPlaying() {
        return playing;
    }

    public int getHeldCount() {
        return heldCount;
    }

    public int getHeldNote(int held) {
        return heldNotes[held];
    }
}

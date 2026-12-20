package application.bootstrap.musicpipeline.samplermanager;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.noteset.NoteEnvelopeStruct;
import application.bootstrap.musicpipeline.noteset.NoteRegionStruct;
import application.bootstrap.musicpipeline.noteset.NoteSetHandle;
import application.bootstrap.musicpipeline.notesetmanager.NoteSetManager;
import application.bootstrap.musicpipeline.sampler.SamplerNoteStruct;
import application.bootstrap.musicpipeline.util.NoteEnvelopeUtility;
import application.bootstrap.musicpipeline.util.NoteUtility;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class SamplerManager extends ManagerPackage {

    /*
     * Plays instruments note by note, as a sampler plays an SFZ instrument: noteOn(instrument, pitch, velocity) finds
     * the region the pitch plays at that velocity on its note set's next round robin turn, plays its sample through one
     * of SoundManager's voices pitched from the sample's root and hands back a note handle, and noteOff lets it go;
     * noteOnAt places it in the world. A note's gain is its region's volume times its velocity's share times its
     * instrument's volume times the volume it was played at times its envelope, worked out each frame. A pitch played
     * again lets the note already sounding it go; an instrument holding as many notes as its polyphony lets its oldest
     * go; with every slot sounding, the oldest note let go is cut, else the oldest of all. An instrument whose samples
     * have not loaded asks for them and plays nothing until they land. Notes live in a fixed array sized once, so
     * playing allocates nothing.
     */

    // Internal
    private SoundManager soundManager;
    private InstrumentManager instrumentManager;
    private NoteSetManager noteSetManager;

    // Notes
    private SamplerNoteStruct[] notes;
    private long nextSerial;

    // Round Robin
    private IntArrayList noteSetID2RoundRobinTurn;

    // Internal \\

    @Override
    protected void create() {

        // Notes
        this.notes = new SamplerNoteStruct[MusicSetting.SAMPLER_NOTE_COUNT];

        for (int i = 0; i < notes.length; i++)
            notes[i] = new SamplerNoteStruct(i);

        // Round Robin
        this.noteSetID2RoundRobinTurn = new IntArrayList();
    }

    @Override
    protected void get() {

        this.soundManager = get(SoundManager.class);
        this.instrumentManager = get(InstrumentManager.class);
        this.noteSetManager = get(NoteSetManager.class);
    }

    // Note On \\

    public int noteOn(short instrumentID, int pitch, int velocity) {
        return noteOn(instrumentID, pitch, velocity, MusicSetting.SAMPLER_NOTE_FULL_VOLUME);
    }

    public int noteOn(short instrumentID, int pitch, int velocity, float volume) {
        return start(instrumentID, pitch, velocity, volume, null, 0L, 0f, 0f, 0f);
    }

    public int noteOnAt(
            short instrumentID,
            int pitch,
            int velocity,
            WorldHandle worldHandle,
            WorldPositionStruct placeWorldPositionStruct) {
        return noteOnAt(instrumentID, pitch, velocity, MusicSetting.SAMPLER_NOTE_FULL_VOLUME, worldHandle,
                placeWorldPositionStruct);
    }

    public int noteOnAt(
            short instrumentID,
            int pitch,
            int velocity,
            float volume,
            WorldHandle worldHandle,
            WorldPositionStruct placeWorldPositionStruct) {

        Vector3 position = placeWorldPositionStruct.getPosition();

        return start(instrumentID, pitch, velocity, volume, worldHandle,
                placeWorldPositionStruct.getChunkCoordinate(), position.x, position.y, position.z);
    }

    // The one way a note begins
    private int start(
            short instrumentID,
            int pitch,
            int velocity,
            float volume,
            WorldHandle worldHandle,
            long chunkCoordinate,
            float x,
            float y,
            float z) {

        InstrumentHandle instrumentHandle = instrumentManager.getInstrumentHandleFromInstrumentID(instrumentID);
        short noteSetID = instrumentHandle.getNoteSetID();

        if (!instrumentHandle.plays(pitch) || velocity < MusicSetting.NOTE_VELOCITY_MIN
                || velocity > MusicSetting.NOTE_VELOCITY_MAX)
            return EngineSetting.INDEX_NOT_FOUND;

        if (!noteSetManager.isReady(noteSetID)) {
            noteSetManager.prepare(noteSetID);
            return EngineSetting.INDEX_NOT_FOUND;
        }

        NoteSetHandle noteSetHandle = instrumentHandle.getNoteSetHandle();
        NoteRegionStruct noteRegionStruct = noteSetHandle.findRegion(pitch, velocity, nextRoundRobinTurn(noteSetID));

        if (noteRegionStruct == null)
            return EngineSetting.INDEX_NOT_FOUND;

        letGoPitch(instrumentHandle, pitch);
        holdPolyphony(instrumentHandle);

        float baseGain = noteRegionStruct.getGain()
                * NoteUtility.toVelocityGain(velocity, noteSetHandle.getVelocityTracking())
                * instrumentHandle.getVolume()
                * volume;
        float gain = baseGain * NoteEnvelopeUtility.gainAt(noteSetHandle.getEnvelope(), 0f);
        float ratio = NoteUtility.toPitchRatio(pitch, noteRegionStruct.getRoot(), noteRegionStruct.getTune());
        SamplerNoteStruct samplerNoteStruct = acquire();
        int voice = worldHandle != null
                ? soundManager
                        .playSoundAt(noteRegionStruct.getSoundID(), gain, ratio, 0f, worldHandle, chunkCoordinate, x, y,
                        z)
                : soundManager.playSound(noteRegionStruct.getSoundID(), gain, ratio, 0f);

        if (voice == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        soundManager.setVoiceLooping(voice, noteRegionStruct.getLoopMode().loopsHeld());

        return samplerNoteStruct
                .begin(instrumentHandle, noteSetHandle, noteRegionStruct, pitch, voice, baseGain, gain, nextSerial++);
    }

    private int nextRoundRobinTurn(short noteSetID) {

        while (noteSetID2RoundRobinTurn.size() <= noteSetID)
            noteSetID2RoundRobinTurn.add(0);

        int turn = noteSetID2RoundRobinTurn.getInt(noteSetID);

        noteSetID2RoundRobinTurn.set(noteSetID, (turn + 1) & MusicSetting.SAMPLER_ROUND_ROBIN_MASK);

        return turn;
    }

    private void letGoPitch(InstrumentHandle instrumentHandle, int pitch) {
        for (int i = 0; i < notes.length; i++) {

            SamplerNoteStruct samplerNoteStruct = notes[i];

            if (samplerNoteStruct.isHeld() && samplerNoteStruct.getInstrumentHandle() == instrumentHandle
                    && samplerNoteStruct.getPitch() == pitch)
                letGo(samplerNoteStruct);
        }
    }

    private void holdPolyphony(InstrumentHandle instrumentHandle) {

        SamplerNoteStruct oldestSamplerNoteStruct = null;
        int held = 0;

        for (int i = 0; i < notes.length; i++) {

            SamplerNoteStruct samplerNoteStruct = notes[i];

            if (!samplerNoteStruct.isHeld() || samplerNoteStruct.getInstrumentHandle() != instrumentHandle)
                continue;

            held++;

            if (oldestSamplerNoteStruct == null || samplerNoteStruct.getSerial() < oldestSamplerNoteStruct.getSerial())
                oldestSamplerNoteStruct = samplerNoteStruct;
        }

        if (held >= instrumentHandle.getPolyphony())
            letGo(oldestSamplerNoteStruct);
    }

    private SamplerNoteStruct acquire() {

        SamplerNoteStruct oldestLetGoSamplerNoteStruct = null;
        SamplerNoteStruct oldestSamplerNoteStruct = null;

        for (int i = 0; i < notes.length; i++) {

            SamplerNoteStruct samplerNoteStruct = notes[i];

            if (!samplerNoteStruct.isActive())
                return samplerNoteStruct;

            if (oldestSamplerNoteStruct == null || samplerNoteStruct.getSerial() < oldestSamplerNoteStruct.getSerial())
                oldestSamplerNoteStruct = samplerNoteStruct;

            if (!samplerNoteStruct.isHeld()
                    && (oldestLetGoSamplerNoteStruct == null
                    || samplerNoteStruct.getSerial() < oldestLetGoSamplerNoteStruct.getSerial()))
                oldestLetGoSamplerNoteStruct = samplerNoteStruct;
        }

        SamplerNoteStruct takenSamplerNoteStruct =
                oldestLetGoSamplerNoteStruct != null ? oldestLetGoSamplerNoteStruct : oldestSamplerNoteStruct;

        cut(takenSamplerNoteStruct);

        return takenSamplerNoteStruct;
    }

    // Note Off \\

    public void noteOff(int noteHandle) {

        SamplerNoteStruct samplerNoteStruct = resolve(noteHandle);

        if (samplerNoteStruct != null && samplerNoteStruct.isHeld())
            letGo(samplerNoteStruct);
    }

    private void letGo(SamplerNoteStruct samplerNoteStruct) {

        NoteRegionStruct noteRegionStruct = samplerNoteStruct.getRegion();
        float level =
                NoteEnvelopeUtility
                .gainAt(samplerNoteStruct.getNoteSetHandle().getEnvelope(), samplerNoteStruct.getSecondsSinceOn());

        samplerNoteStruct.letGo(noteRegionStruct.getLoopMode().releases(), level);

        if (!noteRegionStruct.getLoopMode().loopsReleased())
            soundManager.setVoiceLooping(samplerNoteStruct.getVoice(), false);
    }

    public void stopAll() {
        for (int i = 0; i < notes.length; i++)
            if (notes[i].isActive())
                cut(notes[i]);
    }

    private void cut(SamplerNoteStruct samplerNoteStruct) {

        soundManager.stopVoice(samplerNoteStruct.getVoice());
        samplerNoteStruct.end();
    }

    // Update \\

    @Override
    protected void update() {

        float deltaTime = internal.getDeltaTime();

        for (int i = 0; i < notes.length; i++) {

            SamplerNoteStruct samplerNoteStruct = notes[i];

            if (!samplerNoteStruct.isActive())
                continue;

            if (!soundManager.isVoicePlaying(samplerNoteStruct.getVoice())) {
                samplerNoteStruct.end();
                continue;
            }

            samplerNoteStruct.advance(deltaTime);

            NoteEnvelopeStruct noteEnvelopeStruct = samplerNoteStruct.getNoteSetHandle().getEnvelope();

            if (samplerNoteStruct.isFading()
                    && NoteEnvelopeUtility.isReleased(noteEnvelopeStruct, samplerNoteStruct.getSecondsSinceRelease())) {
                cut(samplerNoteStruct);
                continue;
            }

            float gain = samplerNoteStruct.getBaseGain() * (samplerNoteStruct.isFading()
                    ? NoteEnvelopeUtility.releaseGainAt(noteEnvelopeStruct, samplerNoteStruct.getLevelAtRelease(),
                            samplerNoteStruct.getSecondsSinceRelease())
                    : NoteEnvelopeUtility.gainAt(noteEnvelopeStruct, samplerNoteStruct.getSecondsSinceOn()));

            if (gain == samplerNoteStruct.getGain())
                continue;

            samplerNoteStruct.setGain(gain);
            soundManager.setVoiceVolume(samplerNoteStruct.getVoice(), gain);
        }
    }

    public int getNoteVoice(int noteHandle) {

        SamplerNoteStruct samplerNoteStruct = resolve(noteHandle);

        return samplerNoteStruct != null ? samplerNoteStruct.getVoice() : EngineSetting.INDEX_NOT_FOUND;
    }

    // Utility \\

    private SamplerNoteStruct resolve(int noteHandle) {

        int slot = noteHandle & MusicSetting.SAMPLER_NOTE_SLOT_MASK;

        if (noteHandle < 0 || slot >= notes.length || !notes[slot].answers(noteHandle))
            return null;

        return notes[slot];
    }
}

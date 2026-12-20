package application.bootstrap.musicpipeline.instrumentmanager;

import java.util.Arrays;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InstrumentManager extends ManagerPackage {

    /*
     * Owns the instrument palette for the engine lifetime, with IDs assigned in registration order. An instrument is a
     * thing that plays notes — the note set it plays from, the pitches it reaches, how many notes it holds at once and
     * how every rig that can play it holds and plays it — and an item names the one it is played as, as it names the
     * weapon it is wielded with. Instruments load on demand, when an item, a song or a tool first names one, at
     * bootstrap or while the game runs. INSTRUMENT_NONE (0) is the reserved sentinel for an item that names none.
     * Auto-triggers an on-demand load via InstrumentLoader on a name-based cache miss. A MIDI file names instruments by
     * General MIDI program, and its channel 10 by percussion, and an editor's note library by the note set picked; the
     * first lookup by any of them loads every instrument and indexes them once, the first in order of name winning a
     * program or a note set two instruments share.
     */

    // Palette
    private Object2IntOpenHashMap<String> instrumentName2InstrumentID;
    private ObjectArrayList<InstrumentHandle> instrumentID2InstrumentHandle;
    private short[] midiProgram2InstrumentID;
    private short percussionInstrumentID;
    private Object2IntOpenHashMap<String> noteSetName2InstrumentID;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.instrumentName2InstrumentID = RegistryUtility.createNameIndex();
        this.instrumentID2InstrumentHandle = RegistryUtility.createPalette();
        create(InstrumentLoader.class);
    }

    // Management \\

    short registerInstrumentName(String instrumentName) {
        return (short) RegistryUtility.registerID(
                instrumentName2InstrumentID, instrumentID2InstrumentHandle, instrumentName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addInstrument(InstrumentHandle instrumentHandle) {
        instrumentID2InstrumentHandle.set(instrumentHandle.getInstrumentID(), instrumentHandle);
    }

    // MIDI \\

    public short getInstrumentIDFromMidiProgram(int midiProgram) {

        indexInstruments();

        return midiProgram2InstrumentID[midiProgram];
    }

    public short getPercussionInstrumentID() {

        indexInstruments();

        return percussionInstrumentID;
    }

    public short getInstrumentIDFromNoteSetName(String noteSetName) {

        indexInstruments();

        return (short) noteSetName2InstrumentID.getInt(noteSetName);
    }

    private void indexInstruments() {

        if (midiProgram2InstrumentID != null)
            return;

        ((InstrumentLoader) internalLoader).requestEvery();

        ObjectArrayList<String> instrumentNames = new ObjectArrayList<>(instrumentName2InstrumentID.keySet());

        instrumentNames.sort(null);

        this.midiProgram2InstrumentID = new short[MusicSetting.INSTRUMENT_MIDI_PROGRAM_MAX + 1];
        this.percussionInstrumentID = MusicSetting.INSTRUMENT_NONE;
        Arrays.fill(midiProgram2InstrumentID, MusicSetting.INSTRUMENT_NONE);
        this.noteSetName2InstrumentID = new Object2IntOpenHashMap<>();
        noteSetName2InstrumentID.defaultReturnValue(MusicSetting.INSTRUMENT_NONE);

        for (int i = 0; i < instrumentNames.size(); i++) {

            InstrumentHandle instrumentHandle = getInstrumentHandleFromInstrumentName(instrumentNames.get(i));
            int midiProgram = instrumentHandle.getMidiProgram();

            if (midiProgram != MusicSetting.INSTRUMENT_MIDI_PROGRAM_NONE
                    && midiProgram2InstrumentID[midiProgram] == MusicSetting.INSTRUMENT_NONE)
                midiProgram2InstrumentID[midiProgram] = instrumentHandle.getInstrumentID();

            if (instrumentHandle.isPercussion() && percussionInstrumentID == MusicSetting.INSTRUMENT_NONE)
                this.percussionInstrumentID = instrumentHandle.getInstrumentID();

            noteSetName2InstrumentID
                    .putIfAbsent(instrumentHandle.getNoteSetHandle().getNoteSetName(),
                    instrumentHandle.getInstrumentID());
        }
    }

    // Accessible \\

    public boolean hasInstrument(String instrumentName) {
        return RegistryUtility.getHandle(
                instrumentName2InstrumentID, instrumentID2InstrumentHandle, instrumentName) != null;
    }

    public short getInstrumentIDFromInstrumentName(String instrumentName) {

        if (!hasInstrument(instrumentName))
            ((InstrumentLoader) internalLoader).request(instrumentName);

        if (!hasInstrument(instrumentName))
            throwException("Instrument could not be loaded: \"" + instrumentName + "\"");

        return (short) instrumentName2InstrumentID.getInt(instrumentName);
    }

    public InstrumentHandle getInstrumentHandleFromInstrumentID(short instrumentID) {

        InstrumentHandle instrumentHandle = RegistryUtility.getHandle(instrumentID2InstrumentHandle, instrumentID);

        if (instrumentHandle == null)
            throwException("Instrument ID not found: " + instrumentID);

        return instrumentHandle;
    }

    public InstrumentHandle getInstrumentHandleFromInstrumentName(String instrumentName) {
        return getInstrumentHandleFromInstrumentID(getInstrumentIDFromInstrumentName(instrumentName));
    }

    public void collectInstrumentNames(ObjectArrayList<String> instrumentNames) {
        ((InstrumentLoader) internalLoader).collectNames(instrumentNames);
    }
}

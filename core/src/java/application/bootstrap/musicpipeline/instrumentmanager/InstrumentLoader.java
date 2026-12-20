package application.bootstrap.musicpipeline.instrumentmanager;

import java.io.File;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class InstrumentLoader extends LoaderPackage {

    /*
     * Scans the instrument ARPG directory and remembers every file by name, queueing none: an instrument loads only
     * when something names it — an item while the items load, a song, a tool — so the loader persists for the engine
     * lifetime. A lookup over every instrument, as a MIDI file's programs need, loads all of them at once.
     */

    // Internal
    private File root;
    private InstrumentManager instrumentManager;
    private InstrumentBuilder internalInstrumentBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> instrumentName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(MusicSetting.INSTRUMENT_PATH);
        this.instrumentName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Instrument ARPG directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            instrumentName2File.put(FileUtility.getPathWithFileNameWithoutExtension(root, file), file);
    }

    @Override
    protected void create() {
        this.internalInstrumentBuilder = create(InstrumentBuilder.class);
    }

    @Override
    protected void get() {
        this.instrumentManager = get(InstrumentManager.class);
    }

    @Override
    protected boolean persists() {
        return true;
    }

    // Load \\

    @Override
    protected void load(File file) {

        String instrumentName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        InstrumentHandle instrumentHandle = internalInstrumentBuilder.build(file, instrumentName);

        if (instrumentHandle == null)
            throwException("Failed to build instrument from: " + file.getAbsolutePath());

        instrumentManager.addInstrument(instrumentHandle);
    }

    // On-Demand \\

    void request(String instrumentName) {

        File file = instrumentName2File.get(instrumentName);

        if (file == null)
            throwException("On-demand instrument load failed — not found in scan registry: \""
                    + instrumentName + "\"");

        request(file);
    }

    void requestEvery() {

        ObjectArrayList<String> instrumentNames = new ObjectArrayList<>(instrumentName2File.keySet());

        instrumentNames.sort(null);

        for (int i = 0; i < instrumentNames.size(); i++)
            if (!instrumentManager.hasInstrument(instrumentNames.get(i)))
                request(instrumentName2File.get(instrumentNames.get(i)));
    }

    void collectNames(ObjectArrayList<String> instrumentNames) {

        instrumentNames.addAll(instrumentName2File.keySet());
        instrumentNames.sort(null);
    }
}

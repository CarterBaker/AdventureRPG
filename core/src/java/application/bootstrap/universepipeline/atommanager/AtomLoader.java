package application.bootstrap.universepipeline.atommanager;

import java.io.File;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.atom.AtomHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AtomLoader extends LoaderPackage {

    /*
     * Scans the atom ARPG directory and loads every atom into AtomManager.
     * Each atom's name is mapped to its file during scan, so a name asked for
     * before the bootstrap batch reaches it loads its file on demand.
     */

    // Internal
    private File root;
    private AtomManager atomManager;
    private AtomBuilder atomBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> atomName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.ATOM_PATH);
        this.atomName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Atom directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            mapNames(file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.atomBuilder = create(AtomBuilder.class);
    }

    @Override
    protected void get() {
        this.atomManager = get(AtomManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<AtomHandle> atomHandles = atomBuilder.build(file);

        for (int i = 0; i < atomHandles.size(); i++)
            atomManager.addAtomHandle(atomHandles.get(i));
    }

    // On-Demand \\

    void request(String atomName) {

        File file = atomName2File.get(atomName);

        if (file == null)
            throwException("On-demand atom load failed — no file found for: \"" + atomName + "\"");

        request(file);
    }

    // Scan \\

    private void mapNames(File file) {

        ArpgArrayStruct atomArray = ArpgUtility.validateArray(ArpgUtility.loadObject(file),
                UniverseSetting.ATOM_KEY_ATOMS);

        for (int i = 0; i < atomArray.size(); i++) {
            ArpgObjectStruct atomArpg = atomArray.get(i).getAsObject();

            atomName2File.put(ArpgUtility.validateString(atomArpg,
                    UniverseSetting.ATOM_KEY_NAME), file);
        }
    }
}

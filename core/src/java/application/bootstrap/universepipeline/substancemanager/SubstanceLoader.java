package application.bootstrap.universepipeline.substancemanager;

import java.io.File;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.substance.SubstanceHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SubstanceLoader extends LoaderPackage {

    /*
     * Scans the substance ARPG directory and loads every substance into
     * SubstanceManager. Each substance's name is mapped to its file during scan,
     * so a name asked for before the bootstrap batch reaches it loads its file
     * on demand.
     */

    // Internal
    private File root;
    private SubstanceManager substanceManager;
    private SubstanceBuilder substanceBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> substanceName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.SUBSTANCE_PATH);
        this.substanceName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Substance directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            mapNames(file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.substanceBuilder = create(SubstanceBuilder.class);
    }

    @Override
    protected void get() {
        this.substanceManager = get(SubstanceManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<SubstanceHandle> substanceHandles = substanceBuilder.build(file);

        for (int i = 0; i < substanceHandles.size(); i++)
            substanceManager.addSubstanceHandle(substanceHandles.get(i));
    }

    // On-Demand \\

    void request(String substanceName) {

        File file = substanceName2File.get(substanceName);

        if (file == null)
            throwException("On-demand substance load failed — no file found for: \"" + substanceName + "\"");

        request(file);
    }

    // Scan \\

    private void mapNames(File file) {

        ArpgArrayStruct substanceArray = ArpgUtility.validateArray(ArpgUtility.loadObject(file),
                UniverseSetting.SUBSTANCE_KEY_SUBSTANCES);

        for (int i = 0; i < substanceArray.size(); i++) {
            ArpgObjectStruct substanceArpg = substanceArray.get(i).getAsObject();

            substanceName2File.put(ArpgUtility.validateString(substanceArpg,
                    UniverseSetting.SUBSTANCE_KEY_NAME), file);
        }
    }
}

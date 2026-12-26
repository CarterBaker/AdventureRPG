package application.bootstrap.lawpipeline.crimemanager;

import java.io.File;

import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.lawpipeline.crime.CrimeHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CrimeLoader extends LoaderPackage {

    /*
     * Scans the crime ARPG directory and loads every kind of crime into CrimeManager. Each crime's name is mapped to
     * its file during scan, so a name asked for before the bootstrap batch reaches it loads its file on demand.
     */

    // Internal
    private File root;
    private CrimeManager crimeManager;
    private CrimeBuilder crimeBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> crimeName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.CRIME_PATH);
        this.crimeName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Crime directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            mapNames(file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.crimeBuilder = create(CrimeBuilder.class);
    }

    @Override
    protected void get() {
        this.crimeManager = get(CrimeManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<CrimeHandle> crimes = crimeBuilder.build(file);

        for (int i = 0; i < crimes.size(); i++)
            crimeManager.addCrimeHandle(crimes.get(i));
    }

    // On-Demand \\

    void request(String crimeName) {

        File file = crimeName2File.get(crimeName);

        if (file == null)
            throwException("On-demand crime load failed — no file found for: \"" + crimeName + "\"");

        request(file);
    }

    // Scan \\

    private void mapNames(File file) {

        ArpgArrayStruct crimeArray = ArpgUtility.validateArray(ArpgUtility.loadObject(file),
                LawSetting.CRIME_KEY_CRIMES);

        for (int i = 0; i < crimeArray.size(); i++) {
            ArpgObjectStruct crimeArpg = crimeArray.get(i).getAsObject();

            crimeName2File.put(ArpgUtility.validateString(crimeArpg, LawSetting.CRIME_KEY_NAME), file);
        }
    }
}

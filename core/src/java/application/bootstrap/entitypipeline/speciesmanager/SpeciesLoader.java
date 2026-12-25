package application.bootstrap.entitypipeline.speciesmanager;

import java.io.File;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.species.SpeciesHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SpeciesLoader extends LoaderPackage {

    /*
     * Scans the species ARPG directory and loads every species into
     * SpeciesManager. Each name is mapped to its file during scan, so a race
     * that asks for one before the bootstrap batch reaches it loads its file
     * on demand.
     */

    // Internal
    private File root;
    private SpeciesManager speciesManager;
    private SpeciesBuilder speciesBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> speciesName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.SPECIES_PATH);
        this.speciesName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Species directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            mapNames(file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.speciesBuilder = create(SpeciesBuilder.class);
    }

    @Override
    protected void get() {
        this.speciesManager = get(SpeciesManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<SpeciesHandle> speciesHandles = speciesBuilder.build(file);

        for (int i = 0; i < speciesHandles.size(); i++)
            speciesManager.addSpeciesHandle(speciesHandles.get(i));
    }

    // On-Demand \\

    void request(String speciesName) {

        File file = speciesName2File.get(speciesName);

        if (file == null)
            throwException("On-demand species load failed — no file found for: \"" + speciesName + "\"");

        request(file);
    }

    // Scan \\

    private void mapNames(File file) {

        ArpgArrayStruct speciesArray = ArpgUtility.validateArray(ArpgUtility.loadObject(file),
                EntitySetting.SPECIES_KEY_SPECIES);

        for (int i = 0; i < speciesArray.size(); i++) {
            ArpgObjectStruct speciesArpg = speciesArray.get(i).getAsObject();

            speciesName2File.put(ArpgUtility.validateString(speciesArpg,
                    EntitySetting.SPECIES_KEY_NAME), file);
        }
    }
}

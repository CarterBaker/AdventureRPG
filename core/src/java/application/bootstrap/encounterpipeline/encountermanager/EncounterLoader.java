package application.bootstrap.encounterpipeline.encountermanager;

import java.io.File;

import application.bootstrap.encounterpipeline.encounter.EncounterHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class EncounterLoader extends LoaderPackage {

    /*
     * Scans the encounter ARPG directory and loads every encounter into EncounterManager, one to a file, named by its
     * path below the directory.
     */

    // Internal
    private File root;
    private EncounterManager encounterManager;
    private EncounterBuilder encounterBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.ENCOUNTER_PATH);

        FileUtility.verifyDirectory(root, "Encounter directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.encounterBuilder = create(EncounterBuilder.class);
    }

    @Override
    protected void get() {
        this.encounterManager = get(EncounterManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        EncounterHandle encounterHandle = encounterBuilder.build(
                file, FileUtility.getPathWithFileNameWithoutExtension(root, file));

        encounterManager.addEncounterHandle(encounterHandle);
    }
}

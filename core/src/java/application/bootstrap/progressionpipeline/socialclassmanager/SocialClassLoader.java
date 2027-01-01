package application.bootstrap.progressionpipeline.socialclassmanager;

import java.io.File;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.socialclass.SocialClassHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SocialClassLoader extends LoaderPackage {

    /*
     * Scans the social class ARPG directory and loads every class of people into SocialClassManager. Each class's name
     * is mapped to its file during scan, so a name asked for before the bootstrap batch reaches it loads its file on
     * demand.
     */

    // Internal
    private File root;
    private SocialClassManager socialClassManager;
    private SocialClassBuilder socialClassBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> socialClassName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.SOCIAL_CLASS_PATH);
        this.socialClassName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Social class directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            mapNames(file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.socialClassBuilder = create(SocialClassBuilder.class);
    }

    @Override
    protected void get() {
        this.socialClassManager = get(SocialClassManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<SocialClassHandle> socialClasses = socialClassBuilder.build(file);

        for (int i = 0; i < socialClasses.size(); i++)
            socialClassManager.addSocialClassHandle(socialClasses.get(i));
    }

    // On-Demand \\

    void request(String socialClassName) {

        File file = socialClassName2File.get(socialClassName);

        if (file == null)
            throwException("On-demand social class load failed — no file found for: \"" + socialClassName + "\"");

        request(file);
    }

    // Scan \\

    private void mapNames(File file) {

        ArpgArrayStruct socialClassArray = ArpgUtility.validateArray(ArpgUtility.loadObject(file),
                ProgressionSetting.SOCIAL_CLASS_KEY_CLASSES);

        for (int i = 0; i < socialClassArray.size(); i++) {
            ArpgObjectStruct socialClassArpg = socialClassArray.get(i).getAsObject();

            socialClassName2File.put(
                    ArpgUtility.validateString(socialClassArpg, ProgressionSetting.SOCIAL_CLASS_KEY_NAME), file);
        }
    }
}

package application.bootstrap.languagepipeline.languagemanager;

import java.io.File;

import application.bootstrap.languagepipeline.LanguageSetting;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class LanguageLoader extends LoaderPackage {

    /*
     * Scans the language directory and loads every language model described there into LanguageManager. Each model is
     * named for its file during scan, so one asked for before the bootstrap batch reaches it is loaded on demand.
     */

    // Internal
    private File root;
    private LanguageManager languageManager;
    private LanguageBuilder internalLanguageBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> languageName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(LanguageSetting.LANGUAGE_PATH);
        this.languageName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Language directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            languageName2File.put(FileUtility.getPathWithFileNameWithoutExtension(root, file), file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.internalLanguageBuilder = create(LanguageBuilder.class);
    }

    @Override
    protected void get() {
        this.languageManager = get(LanguageManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {
        languageManager.addLanguageHandle(internalLanguageBuilder.build(
                file, FileUtility.getPathWithFileNameWithoutExtension(root, file)));
    }

    // On-Demand \\

    void request(String languageName) {

        File file = languageName2File.get(languageName);

        if (file == null)
            throwException("On-demand language load failed — no file found for: \"" + languageName + "\"");

        request(file);
    }
}

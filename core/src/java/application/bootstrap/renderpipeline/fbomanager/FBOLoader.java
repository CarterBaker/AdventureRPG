package application.bootstrap.renderpipeline.fbomanager;

import java.io.File;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOData;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class FBOLoader extends LoaderPackage {

    /*
     * Finds every framebuffer file under the FBO catalogue, indexing each FBO it names by the file that holds it and
     * keeping the file's parsed tree until its load hands it to FBOBuilder, so no file is read twice. Its loads fill
     * FBOManager at bootstrap and on request.
     */

    // Internal
    private File root;
    private FBOBuilder fboBuilder;
    private FBOManager fboManager;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> fboName2File;
    private Object2ObjectOpenHashMap<File, ArpgObjectStruct> file2Arpg;

    // Internal \\

    @Override
    protected void create() {
        this.fboBuilder = create(FBOBuilder.class);
    }

    @Override
    protected void get() {
        this.fboManager = get(FBOManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.FBO_CATALOG_PATH);
        this.fboName2File = new Object2ObjectOpenHashMap<>();
        this.file2Arpg = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "FBO directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
            ArpgArrayStruct fbosArpg = ArpgUtility.validateArray(arpg, RenderSetting.FBO_KEY_ENTRIES);

            for (int i = 0; i < fbosArpg.size(); i++)
                fboName2File.put(ArpgUtility.validateString(
                        fbosArpg.get(i).getAsObject(), RenderSetting.FBO_KEY_NAME), file);

            file2Arpg.put(file, arpg);

            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<FBOData> dataList = fboBuilder.buildData(file2Arpg.remove(file));

        for (int i = 0; i < dataList.size(); i++)
            fboManager.addFboData(dataList.get(i));
    }

    // On-Demand \\

    void request(String fboName) {

        File file = fboName2File.get(fboName);

        if (file == null)
            throwException("On-demand FBO load failed — not found in scan registry: \"" + fboName + "\"");

        request(file);
    }
}
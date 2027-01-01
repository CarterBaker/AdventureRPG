package application.bootstrap.lorepipeline.aspectmanager;

import java.io.File;

import application.bootstrap.lorepipeline.aspect.AspectHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AspectLoader extends LoaderPackage {

    /*
     * Scans the aspect ARPG directory and loads every aspect into AspectManager at bootstrap.
     */

    // Internal
    private File root;
    private AspectManager aspectManager;
    private AspectBuilder aspectBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.ASPECT_PATH);

        FileUtility.verifyDirectory(root, "Aspect directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.aspectBuilder = create(AspectBuilder.class);
    }

    @Override
    protected void get() {
        this.aspectManager = get(AspectManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<AspectHandle> aspects = aspectBuilder.build(file);

        for (int i = 0; i < aspects.size(); i++)
            aspectManager.addAspectHandle(aspects.get(i));
    }
}

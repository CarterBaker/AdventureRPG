package application.bootstrap.craftingpipeline.buildmaterialmanager;

import java.io.File;

import application.bootstrap.craftingpipeline.CraftingSetting;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class BuildMaterialLoader extends LoaderPackage {

    /*
     * Scans the build material ARPG directory and loads every material into BuildMaterialManager, one to a file, named
     * by its path below the directory. BuildMaterialManager requests every one in its awake(), before any ship is
     * compiled.
     */

    // Internal
    private File root;
    private BuildMaterialManager buildMaterialManager;
    private BuildMaterialBuilder internalBuildMaterialBuilder;

    // Internal \\

    @Override
    protected void create() {
        this.internalBuildMaterialBuilder = create(BuildMaterialBuilder.class);
    }

    @Override
    protected void get() {
        this.buildMaterialManager = get(BuildMaterialManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(CraftingSetting.BUILD_MATERIAL_PATH);

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String materialName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

        buildMaterialManager.addMaterialHandle(internalBuildMaterialBuilder.build(file, materialName));
    }
}

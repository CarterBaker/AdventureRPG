package application.bootstrap.shipwrightpipeline.shipmaterialmanager;

import java.io.File;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class ShipMaterialLoader extends LoaderPackage {

    /*
     * Scans the ship material ARPG directory and loads every material into ShipMaterialManager, one to a file, named by
     * its path below the directory. ShipMaterialManager requests every one in its awake(), before any ship is compiled.
     */

    // Internal
    private File root;
    private ShipMaterialManager shipMaterialManager;
    private ShipMaterialBuilder internalShipMaterialBuilder;

    // Internal \\

    @Override
    protected void create() {
        this.internalShipMaterialBuilder = create(ShipMaterialBuilder.class);
    }

    @Override
    protected void get() {
        this.shipMaterialManager = get(ShipMaterialManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(ShipwrightSetting.SHIP_MATERIAL_PATH);

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String materialName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

        shipMaterialManager.addMaterialHandle(internalShipMaterialBuilder.build(file, materialName));
    }
}

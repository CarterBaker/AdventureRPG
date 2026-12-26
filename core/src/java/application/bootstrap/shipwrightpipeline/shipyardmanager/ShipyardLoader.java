package application.bootstrap.shipwrightpipeline.shipyardmanager;

import java.io.File;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class ShipyardLoader extends LoaderPackage {

    /*
     * Scans the shipyard ARPG directory and loads the order each category of vehicle is built in into ShipyardManager,
     * one category to a file. ShipyardManager requests every one in its awake().
     */

    // Internal
    private File root;
    private ShipyardManager shipyardManager;
    private ShipyardBuilder internalShipyardBuilder;

    // Internal \\

    @Override
    protected void create() {
        this.internalShipyardBuilder = create(ShipyardBuilder.class);
    }

    @Override
    protected void get() {
        this.shipyardManager = get(ShipyardManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(ShipwrightSetting.SHIPYARD_PATH);

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    // Load \\

    @Override
    protected void load(File file) {
        shipyardManager.addShipyard(internalShipyardBuilder.build(file));
    }
}

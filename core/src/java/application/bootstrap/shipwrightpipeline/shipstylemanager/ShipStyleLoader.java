package application.bootstrap.shipwrightpipeline.shipstylemanager;

import java.io.File;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class ShipStyleLoader extends LoaderPackage {

    /*
     * Scans the ship style ARPG directory and loads every style into ShipStyleManager, one style per file, named by its
     * path below the directory. ShipStyleManager requests every one in its awake(), before any ship is compiled. The
     * directory is optional, so a game may keep no style of its own.
     */

    // Internal
    private File root;
    private ShipStyleManager shipStyleManager;
    private ShipStyleBuilder internalShipStyleBuilder;

    // Internal \\

    @Override
    protected void create() {
        this.internalShipStyleBuilder = create(ShipStyleBuilder.class);
    }

    @Override
    protected void get() {
        this.shipStyleManager = get(ShipStyleManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(ShipwrightSetting.SHIP_STYLE_PATH);

        if (!root.isDirectory())
            return;

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String styleName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

        shipStyleManager.addStyleHandle(internalShipStyleBuilder.build(file, styleName));
    }
}

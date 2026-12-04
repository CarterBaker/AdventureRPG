package application.bootstrap.shipwrightpipeline.shipstylemanager;

import java.io.File;

import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleHandle;
import application.bootstrap.shipwrightpipeline.util.ShipStyleArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgUtility;

class ShipStyleBuilder extends BuilderPackage {

    /*
     * Parses one ship style ARPG file into a ShipStyleData through
     * ShipStyleArpgUtility, the one reader of style files, and hands it to
     * ShipStyleManager, which wraps it and warns when it paints too many
     * materials.
     */

    // Internal
    private ShipStyleManager shipStyleManager;

    // Base \\

    @Override
    protected void get() {
        this.shipStyleManager = get(ShipStyleManager.class);
    }

    // Build \\

    ShipStyleHandle build(File file, String styleName) {

        int styleID = shipStyleManager.registerStyleName(styleName);

        return shipStyleManager.wrapStyle(ShipStyleArpgUtility.parse(ArpgUtility.loadObject(file), styleName,
                styleID));
    }
}

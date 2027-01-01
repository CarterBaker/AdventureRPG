package application.bootstrap.worldpipeline.layoutmanager;

import java.io.File;

import application.bootstrap.worldpipeline.layout.LayoutData;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import engine.root.BuilderPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class LayoutBuilder extends BuilderPackage {

    /*
     * Parses one layout ARPG file into a LayoutData through LayoutArpgUtility, the one definition of the format, under
     * the ID LayoutManager assigns its name, and wraps it in a LayoutHandle. Every value is validated at load, so a
     * malformed layout fails at boot.
     */

    // Internal
    private LayoutManager layoutManager;

    // Internal \\

    @Override
    protected void get() {
        this.layoutManager = get(LayoutManager.class);
    }

    // Build \\

    LayoutHandle build(File file, String layoutName) {

        short layoutID = layoutManager.registerLayoutName(layoutName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        LayoutData layoutData;

        try {
            layoutData = LayoutArpgUtility.parse(layoutName, layoutID, arpg);
        } catch (InternalException e) {
            return throwException(e.getMessage(), e.getCause());
        }

        layoutManager.validateNaming(layoutData);

        LayoutHandle layoutHandle = create(LayoutHandle.class);

        layoutHandle.constructor(layoutData);

        return layoutHandle;
    }
}

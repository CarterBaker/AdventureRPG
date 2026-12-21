package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesManager;
import editor.runtime.shipwright.ShipwrightContext;
import engine.root.BranchPackage;

public class ShipwrightPaletteBranch extends BranchPackage {

    /*
     * Menu event handler for the Palette tab's rows while it shows the
     * drafting table's catalogue. A row carries its option's entry in the
     * tab open, and pressing it takes that option into the hand of the table
     * the palette shows, as its catalogue tile would.
     */

    // Internal
    private PropertiesManager propertiesManager;

    // Internal \\

    @Override
    protected void get() {
        this.propertiesManager = get(PropertiesManager.class);
    }

    // Palette \\

    public void selectRow(String key) {
        if (propertiesManager.getPalette() instanceof ShipwrightContext shipwrightContext)
            shipwrightContext.choosePaletteRow(key);
    }
}

package application.bootstrap.shipwrightpipeline.shipstylemanager;

import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleData;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleHandle;
import application.bootstrap.shipwrightpipeline.util.ShipStyleArpgUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShipStyleManager extends ManagerPackage {

    /*
     * Owns the ship style palette: every style a ship can be dressed in at
     * the drafting table, each the material every piece of the ship is
     * painted with. Every style in the assets is loaded in awake(), before
     * the drafting table compiles any ship. A style saved again while the
     * game runs, as the editor saves one, takes the place of the one of its
     * name through applyStyle(), and the revision moves so every table
     * dressing a ship in it dresses it again. A style that paints more
     * different materials than SHIP_STYLE_MATERIAL_WARNING is reported in the
     * console, as every material a ship is painted with is another texture
     * kept resident wherever it sails. Style IDs are assigned in registration
     * order.
     */

    // Palette
    private Object2IntOpenHashMap<String> styleName2StyleID;
    private ObjectArrayList<ShipStyleHandle> styleID2StyleHandle;

    // Revision — counted up whenever a style changes while the game runs
    private int revision;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.styleName2StyleID = RegistryUtility.createNameIndex();
        this.styleID2StyleHandle = RegistryUtility.createPalette();

        create(ShipStyleLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    int registerStyleName(String styleName) {
        return RegistryUtility.registerID(
                styleName2StyleID, styleID2StyleHandle, styleName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addStyleHandle(ShipStyleHandle shipStyleHandle) {

        int styleID = shipStyleHandle.getStyleID();

        if (styleID2StyleHandle.get(styleID) != null)
            throwException("Duplicate ship style name: '" + shipStyleHandle.getStyleName()
                    + "' was registered more than once");

        styleID2StyleHandle.set(styleID, shipStyleHandle);
    }

    // A style's data wrapped as its handle, reported when it paints too many materials
    ShipStyleHandle wrapStyle(ShipStyleData shipStyleData) {

        int materials = ShipStyleArpgUtility.countMaterials(shipStyleData);

        if (materials > EngineSetting.SHIP_STYLE_MATERIAL_WARNING)
            errorLog("Ship style '" + shipStyleData.getStyleName() + "' paints " + materials
                    + " different materials, over the " + EngineSetting.SHIP_STYLE_MATERIAL_WARNING
                    + " a ship should keep resident; share materials between its slots");

        ShipStyleHandle shipStyleHandle = create(ShipStyleHandle.class);
        shipStyleHandle.constructor(shipStyleData);

        return shipStyleHandle;
    }

    // A style built afresh from its content as it was saved, taking the place of any of its name
    public void applyStyle(String styleName, ArpgObjectStruct styleArpg) {

        int styleID = registerStyleName(styleName);

        styleID2StyleHandle.set(styleID, wrapStyle(ShipStyleArpgUtility.parse(styleArpg, styleName, styleID)));
        revision++;
    }

    // Accessible \\

    // The style of a name, null when none is kept
    public ShipStyleHandle findStyle(String styleName) {
        return RegistryUtility.getHandle(styleName2StyleID, styleID2StyleHandle, styleName);
    }

    // How many styles the palette holds, every ID from 1 up to it
    public int getStyleCount() {
        return styleID2StyleHandle.size() - 1;
    }

    // The style at a place in the palette from 0, in registration order
    public ShipStyleHandle getStyle(int styleIndex) {
        return styleID2StyleHandle.get(styleIndex + 1);
    }

    public int getRevision() {
        return revision;
    }
}

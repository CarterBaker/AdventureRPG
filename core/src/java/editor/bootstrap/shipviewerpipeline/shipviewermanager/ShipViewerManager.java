package editor.bootstrap.shipviewerpipeline.shipviewermanager;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import application.bootstrap.shipwrightpipeline.shipstylemanager.ShipStyleManager;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightSessionInstance;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightManager;
import engine.root.ManagerPackage;

public class ShipViewerManager extends ManagerPackage {

    /*
     * Owns the ship the Ship Viewer shows: the vehicle last selected under
     * Vehicles in the hierarchy, or the ship on the Shipwright's table as it
     * is being drawn, whichever was chosen last. A vehicle is chosen by its
     * name, looked up in the palette by each viewer; the table by its
     * session, built afresh by each viewer whenever its sheet rests. A table
     * closing lets its session go, and the viewers fall back to the vehicle.
     * A ship style saved in the editor dresses ships in it at once: the style
     * is applied to the game's palette and the ship on the table is compiled
     * again in it. The revision moves when the choice or a style does.
     */

    // Internal
    private InfoManager infoManager;
    private ShipStyleManager shipStyleManager;
    private ShipwrightManager shipwrightManager;

    // Choice
    private String vehicleName;
    private ShipwrightSessionInstance shipwrightSessionInstance;
    private int revision;

    // Internal \\

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.shipStyleManager = get(ShipStyleManager.class);
        this.shipwrightManager = get(ShipwrightManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_VEHICLES, entry -> choose(entry.getEntryName()));
        infoManager.addSaveListener(InfoSetting.INFO_SCHEMA_SHIP_STYLES, this::applyStyle);
    }

    private void applyStyle(InfoEntryStruct infoEntryStruct) {

        shipStyleManager.applyStyle(infoEntryStruct.getEntryName(), infoEntryStruct.getArpg());

        if (shipwrightSessionInstance != null)
            shipwrightManager.redress(shipwrightSessionInstance);

        this.revision++;
    }

    // Management \\

    public void choose(String chosenName) {

        if (shipwrightSessionInstance == null && chosenName.equals(vehicleName))
            return;

        this.vehicleName = chosenName;
        this.shipwrightSessionInstance = null;
        this.revision++;
    }

    public void chooseSession(ShipwrightSessionInstance chosenShipwrightSessionInstance) {

        if (chosenShipwrightSessionInstance == shipwrightSessionInstance)
            return;

        this.shipwrightSessionInstance = chosenShipwrightSessionInstance;
        this.revision++;
    }

    public void releaseSession(ShipwrightSessionInstance releasedShipwrightSessionInstance) {

        if (releasedShipwrightSessionInstance == null || releasedShipwrightSessionInstance != shipwrightSessionInstance)
            return;

        this.shipwrightSessionInstance = null;
        this.revision++;
    }

    // Accessible \\

    public String getVehicleName() {
        return vehicleName;
    }

    public ShipwrightSessionInstance getSession() {
        return shipwrightSessionInstance;
    }

    public int getRevision() {
        return revision;
    }
}

package editor.bootstrap.shipviewerpipeline.shipviewermanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.shipviewerpipeline.ShipViewerSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class ShipViewerMenuSystem extends SystemPackage {

    /*
     * Opens the Ship Viewer's menu over the viewport: the status line names
     * the ship shown, whether it is the one on the Shipwright's table, and
     * how many parts it is built of, or why none is shown; the deck label
     * says which decks the cutaway leaves; both are rewritten only when what
     * is shown changes. The axis gizmo is every viewport's own
     * (ViewGizmoSystem).
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private ShipViewerSystem shipViewerSystem;

    // Menus
    private MenuInstance menuInstance;

    // Status
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.shipViewerSystem = get(ShipViewerSystem.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(ShipViewerSetting.MENU_VIEWER, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = shipViewerSystem.getRevision();

        if (revision == shownRevision)
            return;

        shownRevision = revision;

        setLabel(ShipViewerSetting.ENTRY_STATUS, ShipViewerSetting.STATUS_PREFIX + describeShip());
        setLabel(ShipViewerSetting.ENTRY_DECK, describeDeck());
    }

    private String describeShip() {

        String vehicleName = shipViewerSystem.getVehicleName();

        if (shipViewerSystem.isShown())
            return shipViewerSystem.getDisplayName()
                    + (shipViewerSystem.isDraft()
                            ? ShipViewerSetting.STATUS_SEPARATOR + ShipViewerSetting.STATUS_DRAFT
                            : "")
                    + ShipViewerSetting.STATUS_SEPARATOR
                    + shipViewerSystem.getPartCount()
                    + ShipViewerSetting.STATUS_PARTS;

        return vehicleName == null
                ? ShipViewerSetting.STATUS_NONE
                : vehicleName + ShipViewerSetting.STATUS_UNREGISTERED;
    }

    private String describeDeck() {

        if (shipViewerSystem.getDeck() == ShipViewerSetting.DECK_ALL)
            return ShipViewerSetting.DECK_TEXT_ALL;

        return String.format(ShipViewerSetting.DECK_TEXT_FORMAT,
                shipViewerSystem.getDeck() + 1, shipViewerSystem.getDeckCount());
    }

    // Utility \\

    private void setLabel(int entryPoint, String value) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance != null)
            elementInstance.setFontText(value);
    }
}

package editor.bootstrap.shipviewerpipeline;

public class ShipViewerSetting {

    /*
     * Every constant the ship viewer pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Render Order
    public static final int DEPTH_SHIP = 0;

    // Cutaway
    public static final float CUTAWAY_EPSILON = 0.01f;
    public static final int DECK_ALL = -1;

    // Menus
    public static final String MENU_VIEWER = "editor/ShipViewer/Viewer";
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_DECK = 1;

    // Text
    public static final String STATUS_PREFIX = "Ship Viewer  |  ";
    public static final String STATUS_NONE =
            "No ship chosen — select one in the hierarchy or open the Shipwright";
    public static final String STATUS_UNREGISTERED = " is not built — save it at the Shipwright";
    public static final String STATUS_SEPARATOR = "  ·  ";
    public static final String STATUS_PARTS = " parts";
    public static final String STATUS_DRAFT = "on the table";
    public static final String STATUS_UNNAMED = "Unnamed ship";
    public static final String DECK_TEXT_ALL = "All decks";
    public static final String DECK_TEXT_FORMAT = "Deck %d of %d";
}

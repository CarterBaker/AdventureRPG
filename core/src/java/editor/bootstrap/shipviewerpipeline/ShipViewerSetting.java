package editor.bootstrap.shipviewerpipeline;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;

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

    // Shipwright Context
    public static final FileMenuTableStruct FILE_MENU_SHIPWRIGHT = new FileMenuTableStruct(
            "application.bootstrap.menupipeline.menueventsmanager.menus.shipwright.ShipwrightBranch")
            .with(FileMenuAction.NEW, "newShip")
            .with(FileMenuAction.SAVE, "saveShip")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");
    public static final String SHIPWRIGHT_LAYER_TITLE = "Decks";
    public static final String SHIPWRIGHT_PALETTE_ROW_ENTRY = "entry:";
    public static final int SHIPWRIGHT_PALETTE_REVISION_SPAN = 4096;
    public static final CharacterViewTemplateStruct SHIPWRIGHT_PALETTE_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/ShipwrightPalette/shipwright_palette_header_row",
            "editor/ShipwrightPalette/shipwright_palette_item_row",
            "editor/ShipwrightPalette/shipwright_palette_item_row_selected",
            null,
            null,
            null,
            null,
            null,
            "shipwright_palette_row_label",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    // Ship Design Context
    public static final FileMenuTableStruct FILE_MENU_SHIP_DESIGNS = new FileMenuTableStruct(
            "application.bootstrap.menupipeline.menueventsmanager.menus.shipdesign.ShipDesignBranch")
            .with(FileMenuAction.NEW, "newDesign")
            .with(FileMenuAction.OPEN, "openDesignList")
            .with(FileMenuAction.SAVE, "saveDesign")
            .with(FileMenuAction.DELETE, "deleteDesign")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");

    // Ship Viewer Context
    public static final String VIEW_CAMERA_SHARE_SHIP = "ship";

    // Ship Design Tab System
    public static final String SHIP_DESIGN_USER_DIRECTORY = "Designs";
}

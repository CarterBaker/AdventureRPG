package application.bootstrap.shipwrightpipeline.shipwright;

import java.util.Arrays;

import application.bootstrap.craftingpipeline.drafting.DraftSessionInstance;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import engine.root.EngineSetting;

public class ShipwrightSessionInstance extends DraftSessionInstance<ShipBlueprintStruct> {

    /*
     * One ship drafting table in use, on the shared drafting core (the
     * storage, crafter, blueprint, history, stroke, cursor, status, name and
     * sheet): it holds the catalogue's tab open, the option each tab last
     * held, the tool in hand and what it works on — the deck picked, whether
     * the deck, waist or roof tool works both sides or one, the wall, half
     * wall, railing or lip painted, which opening, cover or gun platform is
     * set down, whether a climb is a stair, a ladder or a boarding ladder,
     * the mast picked, the furniture item and the quarter turn something is
     * set down at, and a design picked from the styles until the table has
     * asked whether it goes on the sails or the flag — and whatever stands
     * under the cursor, worked out again whenever either changes. The
     * blueprint compiles into this session's own layout whenever it changes,
     * and is surveyed once it has rested, and the sheet and the top and side
     * views are drawn into its own pixels: the sheet whenever anything shown
     * changes, the views whenever it compiles, each with a revision its
     * viewer uploads by; the cursor is laid over the sheet as it is drawn on
     * screen.
     */

    // Tool — the tab open, the entry each tab last held by the tab's ordinal, and the tool in hand
    private ShipwrightTab tab;
    private int[] tabEntries;
    private ShipwrightTool tool;
    private int deck;
    private int sideOption;
    private ShipWall wall;
    private ShipOpening opening;
    private ShipClimb climb;
    private int mastIndex;
    private int itemIndex;
    private int spin;

    // Design — the option of the styles the design in hand is listed as, INDEX_NOT_FOUND for none, and whether the
    // table has still to ask where it is laid
    private int designOption;
    private boolean designQuestion;

    // Inspect — whatever stands under the cursor
    private ShipPickStruct hover;

    // Compile
    private ShipLayoutStruct layout;
    private ShipSurveyStruct survey;

    // Survey — due once the blueprint has rested since it last compiled
    private boolean surveyDue;
    private float surveyCountdown;
    private int surveyRevision;

    // Views — RGBA texels, rows from the bottom up
    private byte[] sidePixels;
    private byte[] topPixels;
    private int sideWidth;
    private int sideHeight;
    private int topWidth;
    private int topHeight;
    private int viewRevision;

    // Internal \\

    @Override
    protected void create() {

        super.create();

        // Compile
        this.layout = new ShipLayoutStruct(new ShipOctantGridStruct());
        this.survey = new ShipSurveyStruct();

        // Inspect
        this.hover = new ShipPickStruct();

        // Tool
        this.tabEntries = new int[ShipwrightTab.VALUES.length];

        // Sheet
        createSheet(EngineSetting.SHIPWRIGHT_SHEET_TEXELS_X, EngineSetting.SHIPWRIGHT_SHEET_TEXELS_Y);

        // Views
        this.sidePixels = new byte[EngineSetting.SHIPWRIGHT_SIDE_TEXELS_X * EngineSetting.SHIPWRIGHT_SIDE_TEXELS_Y
                * EngineSetting.COLOR_CHANNEL_COUNT];
        this.topPixels = new byte[EngineSetting.SHIPWRIGHT_TOP_TEXELS_X * EngineSetting.SHIPWRIGHT_TOP_TEXELS_Y
                * EngineSetting.COLOR_CHANNEL_COUNT];
    }

    // Constructor \\

    public void constructor(DraftStorage storage, ShipBlueprintStruct blueprint) {

        // Storage
        setStorage(storage);

        // Tool
        Arrays.fill(tabEntries, EngineSetting.INDEX_NOT_FOUND);
        this.tab = ShipwrightTab.HULL;
        this.tool = ShipwrightTool.DECK;
        this.sideOption = EngineSetting.SHIPWRIGHT_OPTION_MIRRORED;
        this.wall = ShipWall.FULL;
        this.opening = ShipOpening.DOOR;
        this.climb = ShipClimb.STAIR;
        this.itemIndex = 0;
        this.spin = 0;

        // Cursor
        moveCursor(
                EngineSetting.SHIP_AFT_MARGIN + EngineSetting.SHIP_SHEET_LENGTH / 2,
                EngineSetting.SHIP_SHEET_HALF_BREADTH);

        load(blueprint, EngineSetting.SHIP_NAME_NONE);
    }

    // Blueprint \\

    // Puts a blueprint on the sheet, forgetting the one before and all its history, back on the bottom deck
    @Override
    public void load(ShipBlueprintStruct blueprint, String savedName) {

        this.deck = 0;
        this.mastIndex = EngineSetting.INDEX_NOT_FOUND;
        this.designOption = EngineSetting.INDEX_NOT_FOUND;
        this.designQuestion = false;
        super.load(blueprint, savedName);
    }

    // Tool \\

    // Takes up a tool, its tab open
    public void setTool(ShipwrightTab tab, ShipwrightTool tool) {
        this.tab = tab;
        this.tool = tool;
        markChanged();
    }

    public void setTab(ShipwrightTab tab) {
        this.tab = tab;
        markChanged();
    }

    // Keeps the entry a tab held, to take up again when the tab is opened
    public void setTabEntry(ShipwrightTab tab, int entry) {
        tabEntries[tab.ordinal()] = entry;
    }

    public void setDeck(int deck) {
        this.deck = deck;
        markChanged();
    }

    // Whether the deck, waist and roof tools work both sides of the centre line or one alone
    public void setSideOption(int sideOption) {
        this.sideOption = sideOption;
        markChanged();
    }

    public void setWall(ShipWall wall) {
        this.wall = wall;
        markChanged();
    }

    public void setOpening(ShipOpening opening) {
        this.opening = opening;
        markChanged();
    }

    public void setClimb(ShipClimb climb) {
        this.climb = climb;
        markChanged();
    }

    public void setMastIndex(int mastIndex) {
        this.mastIndex = mastIndex;
        markChanged();
    }

    public void setItemIndex(int itemIndex) {
        this.itemIndex = itemIndex;
        markChanged();
    }

    public void setSpin(int spin) {
        this.spin = spin;
        markChanged();
    }

    // Takes a design into the hand, still to be asked whether it goes on the sails or the flag
    public void holdDesign(int designOption) {
        this.designOption = designOption;
        this.designQuestion = true;
        markChanged();
    }

    // Puts the design in hand down, as a style taken up does
    public void dropDesign() {
        this.designOption = EngineSetting.INDEX_NOT_FOUND;
        this.designQuestion = false;
        markChanged();
    }

    // True once for a design taken into the hand, the question where it is laid then asked
    public boolean takeDesignQuestion() {

        boolean asking = designQuestion;
        this.designQuestion = false;

        return asking;
    }

    // Survey \\

    public void scheduleSurvey(float delay) {
        this.surveyDue = true;
        this.surveyCountdown = delay;
    }

    // Counts the rest down, true once a survey is due and the blueprint has rested long enough
    public boolean tickSurvey(float deltaTime) {

        if (!surveyDue)
            return false;

        surveyCountdown -= deltaTime;

        return surveyCountdown <= 0f;
    }

    // The survey made, its revision moved on for whatever builds from the rested sheet
    public void clearSurvey() {
        this.surveyDue = false;
        this.surveyRevision++;
    }

    // Counted up whenever the sheet is surveyed after resting
    public int getSurveyRevision() {
        return surveyRevision;
    }

    public boolean isSurveyDue() {
        return surveyDue;
    }

    // Draw \\

    public void setViewSizes(int sideWidth, int sideHeight, int topWidth, int topHeight) {
        this.sideWidth = sideWidth;
        this.sideHeight = sideHeight;
        this.topWidth = topWidth;
        this.topHeight = topHeight;
        viewRevision++;
    }

    // Accessible \\

    public ShipwrightTab getTab() {
        return tab;
    }

    // The entry a tab last held, INDEX_NOT_FOUND before it held any
    public int getTabEntry(ShipwrightTab tab) {
        return tabEntries[tab.ordinal()];
    }

    public ShipwrightTool getTool() {
        return tool;
    }

    // The deck every tool works on, always one of the blueprint's
    public int getDeck() {
        return Math.min(deck, getBlueprint().getDeckCount() - 1);
    }

    // SHIPWRIGHT_OPTION_MIRRORED or SHIPWRIGHT_OPTION_ONE_SIDE, for the deck, waist and roof tools
    public int getSideOption() {
        return sideOption;
    }

    // True while the tool in hand draws every stroke on both sides of the centre line at once
    public boolean isMirroring() {
        return tool.isSided() && sideOption == EngineSetting.SHIPWRIGHT_OPTION_MIRRORED;
    }

    // The wall the walls tool paints: full or half height, or a railing
    public ShipWall getWall() {
        return wall;
    }

    public ShipOpening getOpening() {
        return opening;
    }

    public ShipClimb getClimb() {
        return climb;
    }

    public int getMastIndex() {
        return mastIndex;
    }

    public boolean hasMastPicked() {
        return mastIndex >= 0 && mastIndex < getBlueprint().getMasts().size();
    }

    // The furniture item picked: the helm, the capstan, then every furnishing table in the drafting table's list
    public int getItemIndex() {
        return itemIndex;
    }

    public boolean hasDesign() {
        return designOption != EngineSetting.INDEX_NOT_FOUND;
    }

    public int getDesignOption() {
        return designOption;
    }

    public int getSpin() {
        return spin;
    }

    public ShipPickStruct getHover() {
        return hover;
    }

    public ShipLayoutStruct getLayout() {
        return layout;
    }

    public ShipSurveyStruct getSurvey() {
        return survey;
    }

    public byte[] getSidePixels() {
        return sidePixels;
    }

    public byte[] getTopPixels() {
        return topPixels;
    }

    public int getSideWidth() {
        return sideWidth;
    }

    public int getSideHeight() {
        return sideHeight;
    }

    public int getTopWidth() {
        return topWidth;
    }

    public int getTopHeight() {
        return topHeight;
    }

    public int getViewRevision() {
        return viewRevision;
    }
}

package application.bootstrap.shipwrightpipeline.shipwright;

import java.util.Arrays;

import application.bootstrap.craftingpipeline.drafting.DraftSessionInstance;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import engine.root.EngineSetting;

public class ShipwrightSessionInstance extends DraftSessionInstance<ShipBlueprintStruct> {

    /*
     * One ship drafting table in use, on the shared drafting core (the storage, crafter, blueprint, history, stroke,
     * cursor, status, name and sheet): it holds the catalogue's tab open, the option each tab last held, the tool in
     * hand and what it works on — the deck picked, whether the deck, waist or roof tool works both sides or one, the
     * wall, half wall, railing or lip painted, which opening, cover or gun platform is set down, whether a climb is a
     * stair, a ladder or a boarding ladder, the mast picked, the furniture item and the quarter turn something is set
     * down at, and a design picked from the styles until the table has asked whether it goes on the sails or the flag —
     * and whatever stands under the cursor, worked out again whenever either changes. The blueprint compiles into this
     * session's own layout whenever it changes, and is surveyed once it has rested, and the sheet and the top and side
     * views are drawn into its own pixels: the sheet whenever anything shown changes, the views whenever it compiles,
     * each with a revision its viewer uploads by; the cursor is laid over the sheet as it is drawn on screen.
     */

    // Tab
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

    // Design
    private int designOption;
    private boolean designQuestion;

    // Hover
    private ShipPickStruct hoverShipPickStruct;

    // Compile
    private ShipLayoutStruct shipLayoutStruct;
    private ShipSurveyStruct shipSurveyStruct;

    // Survey
    private boolean surveyDue;
    private float surveyCountdown;
    private int surveyRevision;

    // Views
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
        this.shipLayoutStruct = new ShipLayoutStruct(new ShipOctantGridStruct());
        this.shipSurveyStruct = new ShipSurveyStruct();

        // Inspect
        this.hoverShipPickStruct = new ShipPickStruct();

        // Tool
        this.tabEntries = new int[ShipwrightTab.VALUES.length];

        // Sheet
        createSheet(ShipwrightSetting.SHIPWRIGHT_SHEET_TEXELS_X, ShipwrightSetting.SHIPWRIGHT_SHEET_TEXELS_Y);

        // Views
        this.sidePixels = new byte[ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_X
                * ShipwrightSetting.SHIPWRIGHT_SIDE_TEXELS_Y
                * EngineSetting.COLOR_CHANNEL_COUNT];
        this.topPixels = new byte[ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_X * ShipwrightSetting.SHIPWRIGHT_TOP_TEXELS_Y
                * EngineSetting.COLOR_CHANNEL_COUNT];
    }

    // Constructor \\

    public void constructor(DraftStorage storage, ShipBlueprintStruct shipBlueprintStruct) {

        // Storage
        setStorage(storage);

        // Tool
        Arrays.fill(tabEntries, EngineSetting.INDEX_NOT_FOUND);
        this.tab = ShipwrightTab.HULL;
        this.tool = ShipwrightTool.DECK;
        this.sideOption = ShipwrightSetting.SHIPWRIGHT_OPTION_MIRRORED;
        this.wall = ShipWall.FULL;
        this.opening = ShipOpening.DOOR;
        this.climb = ShipClimb.STAIR;
        this.itemIndex = 0;
        this.spin = 0;

        // Cursor
        moveCursor(
                ShipwrightSetting.SHIP_AFT_MARGIN
                + ShipwrightSetting.SHIP_SHEET_LENGTH / EngineSetting.HALVES_PER_WHOLE,
                ShipwrightSetting.SHIP_SHEET_HALF_BREADTH);

        load(shipBlueprintStruct, ShipwrightSetting.SHIP_NAME_NONE);
    }

    // Blueprint \\

    @Override
    public void load(ShipBlueprintStruct shipBlueprintStruct, String savedName) {

        this.deck = 0;
        this.mastIndex = EngineSetting.INDEX_NOT_FOUND;
        this.designOption = EngineSetting.INDEX_NOT_FOUND;
        this.designQuestion = false;
        super.load(shipBlueprintStruct, savedName);
    }

    // Tool \\

    public void setTool(ShipwrightTab tab, ShipwrightTool tool) {

        this.tab = tab;
        this.tool = tool;
        markChanged();
    }

    public void setTab(ShipwrightTab tab) {

        this.tab = tab;
        markChanged();
    }

    public void setTabEntry(ShipwrightTab tab, int entry) {
        tabEntries[tab.ordinal()] = entry;
    }

    public void setDeck(int deck) {

        this.deck = deck;
        markChanged();
    }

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

    public void holdDesign(int designOption) {

        this.designOption = designOption;
        this.designQuestion = true;
        markChanged();
    }

    public void dropDesign() {

        this.designOption = EngineSetting.INDEX_NOT_FOUND;
        this.designQuestion = false;
        markChanged();
    }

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

    public boolean tickSurvey(float deltaTime) {

        if (!surveyDue)
            return false;

        surveyCountdown -= deltaTime;

        return surveyCountdown <= 0f;
    }

    public void clearSurvey() {

        this.surveyDue = false;
        this.surveyRevision++;
    }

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

    public int getTabEntry(ShipwrightTab tab) {
        return tabEntries[tab.ordinal()];
    }

    public ShipwrightTool getTool() {
        return tool;
    }

    public int getDeck() {
        return Math.min(deck, getBlueprint().getDeckCount() - 1);
    }

    public int getSideOption() {
        return sideOption;
    }

    public boolean isMirroring() {
        return tool.isSided() && sideOption == ShipwrightSetting.SHIPWRIGHT_OPTION_MIRRORED;
    }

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
        return hoverShipPickStruct;
    }

    public ShipLayoutStruct getLayout() {
        return shipLayoutStruct;
    }

    public ShipSurveyStruct getSurvey() {
        return shipSurveyStruct;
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

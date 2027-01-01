package application.bootstrap.worldpipeline.constructdraft;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftSessionInstance;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructRoofKind;
import engine.root.EngineSetting;

public class ConstructDraftSessionInstance extends DraftSessionInstance<ConstructBlueprintStruct> {

    /*
     * One structure drafting table in use, on the shared drafting core (the
     * storage, crafter, blueprint, history, stroke, cursor, status, name and
     * sheet). It holds the tool in hand and what it works on — the storey
     * drawn, the kind, pitch and turn of the roof painted, the quarter turn a
     * stair or furniture is set down at, how worn wear leaves a cell,
     * the furniture and the filling picked — the cell a painted stroke last laid, so a drag lays
     * every cell between without a click ever drawing a line, and the
     * sheet's extent and view: the extent always holds what is drawn with a
     * clear border around it, and the view shows all of it, or, zoomed in,
     * the part around the cursor, down to a single room.
     */

    // Tool
    private ConstructDraftTool tool;
    private int storey;
    private ConstructRoofKind roofKind;
    private float roofPitch;
    private int spin;
    private int wear;
    private int furnitureIndex;
    private int fillingIndex;

    // Stroke
    private int lastCell;
    private ConstructDraftRoofStruct strokeConstructDraftRoofStruct;

    // Sheet
    private int extentU;
    private int extentV;
    private int zoom;
    private int viewSpan;
    private int viewLeft;
    private int viewBottom;

    // Internal \\

    @Override
    protected void create() {

        super.create();

        // Sheet
        createSheet(WorldSetting.CONSTRUCT_DRAFT_SHEET_TEXELS, WorldSetting.CONSTRUCT_DRAFT_SHEET_TEXELS);
    }

    // Constructor \\

    public void constructor(DraftStorage storage, ConstructBlueprintStruct constructBlueprintStruct) {

        // Storage
        setStorage(storage);

        // Tool
        this.tool = ConstructDraftTool.FLOOR;
        this.roofKind = ConstructRoofKind.GABLE;
        this.roofPitch = WorldSetting.CONSTRUCT_DRAWING_DEFAULT_PITCH;
        this.wear = WorldSetting.CONSTRUCT_DRAFT_DEFAULT_WEAR;

        // Cursor
        moveCursor(
                WorldSetting.CONSTRUCT_DRAFT_MIN_SHEET_CELLS / EngineSetting.HALVES_PER_WHOLE,
                WorldSetting.CONSTRUCT_DRAFT_MIN_SHEET_CELLS / EngineSetting.HALVES_PER_WHOLE);

        load(constructBlueprintStruct, CraftingSetting.DRAFTING_NAME_NONE);
    }

    // Blueprint \\

    @Override
    public void load(ConstructBlueprintStruct constructBlueprintStruct, String savedName) {

        this.storey = 0;
        this.zoom = 0;
        this.lastCell = EngineSetting.INDEX_NOT_FOUND;
        this.strokeConstructDraftRoofStruct = null;
        super.load(constructBlueprintStruct, savedName);
    }

    // Tool \\

    public void setTool(ConstructDraftTool tool) {

        this.tool = tool;
        markChanged();
    }

    public void setStorey(int storey) {

        this.storey = storey;
        markChanged();
    }

    public void setRoofKind(ConstructRoofKind roofKind) {

        this.roofKind = roofKind;
        markChanged();
    }

    public void setRoofPitch(float roofPitch) {

        this.roofPitch = roofPitch;
        markChanged();
    }

    public void setSpin(int spin) {

        this.spin = spin;
        markChanged();
    }

    public void setWear(int wear) {

        this.wear = wear;
        markChanged();
    }

    public void setFurnitureIndex(int furnitureIndex) {

        this.furnitureIndex = furnitureIndex;
        markChanged();
    }

    public void setFillingIndex(int fillingIndex) {

        this.fillingIndex = fillingIndex;
        markChanged();
    }

    // Stroke \\

    public void setLastCell(int lastCell) {
        this.lastCell = lastCell;
    }

    public void setStrokeRoof(ConstructDraftRoofStruct strokeConstructDraftRoofStruct) {
        this.strokeConstructDraftRoofStruct = strokeConstructDraftRoofStruct;
    }

    // Sheet \\

    public void setExtent(int extentU, int extentV) {

        this.extentU = extentU;
        this.extentV = extentV;
        markChanged();
    }

    public void setZoom(int zoom) {

        this.zoom = zoom;
        markChanged();
    }

    public void setView(int viewLeft, int viewBottom, int viewSpan) {

        this.viewLeft = viewLeft;
        this.viewBottom = viewBottom;
        this.viewSpan = viewSpan;
    }

    // Accessible \\

    public ConstructDraftTool getTool() {
        return tool;
    }

    public int getStorey() {
        return Math.min(storey, getBlueprint().getStoreyCount() - 1);
    }

    public ConstructDraftStoreyStruct getDrawnStorey() {
        return getBlueprint().getStorey(getStorey());
    }

    public ConstructRoofKind getRoofKind() {
        return roofKind;
    }

    public float getRoofPitch() {
        return roofPitch;
    }

    public int getSpin() {
        return spin;
    }

    public int getWear() {
        return wear;
    }

    public int getFurnitureIndex() {
        return furnitureIndex;
    }

    public int getFillingIndex() {
        return fillingIndex;
    }

    public int getLastCell() {
        return lastCell;
    }

    public ConstructDraftRoofStruct getStrokeRoof() {
        return strokeConstructDraftRoofStruct;
    }

    public int getExtentU() {
        return extentU;
    }

    public int getExtentV() {
        return extentV;
    }

    public int getZoom() {
        return zoom;
    }

    public int getViewSpan() {
        return viewSpan;
    }

    public int getViewLeft() {
        return viewLeft;
    }

    public int getViewBottom() {
        return viewBottom;
    }
}

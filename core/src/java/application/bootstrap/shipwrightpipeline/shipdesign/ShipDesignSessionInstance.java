package application.bootstrap.shipwrightpipeline.shipdesign;

import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import engine.root.EngineSetting;
import engine.root.InstancePackage;

public class ShipDesignSessionInstance extends InstancePackage {

    /*
     * One easel in use: where the designs painted at it are kept (the game's own at the editor's easel, the player's
     * saves at one in the game), the design on it, a layered image held at the design size, the name it was last saved
     * under (none until saved) and the name typed for it, the tool in hand, the colour chosen from the design palette
     * by its index and the brush's size, the cursor on the canvas, rows top first, and the stroke under way with the
     * revision its document stood at as it began. Every change to any of it moves the revision on, which the easel's
     * labels and lists are rewritten by; a name being typed is kept apart until it is confirmed.
     */

    // Storage
    private DraftStorage storage;

    // Design
    private ImageLayeredInstance layeredImageLayeredInstance;
    private String savedName;
    private String designName;

    // Tool
    private ShipDesignTool tool;
    private int colorIndex;
    private int brushSize;

    // Cursor
    private int cursorX;
    private int cursorY;

    // Stroke
    private ImageDocumentInstance strokeImageDocumentInstance;
    private int strokeRevision;

    // Status
    private String status;
    private int revision;

    // Naming
    private boolean naming;
    private StringBuilder nameBufferStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Tool
        this.tool = ShipDesignTool.BRUSH;
        this.brushSize = ShipwrightSetting.SHIP_DESIGN_BRUSH_SIZE_DEFAULT;

        // Cursor
        this.cursorX = ShipwrightSetting.SHIP_DESIGN_SIZE / EngineSetting.HALVES_PER_WHOLE;
        this.cursorY = ShipwrightSetting.SHIP_DESIGN_SIZE / EngineSetting.HALVES_PER_WHOLE;

        // Status
        this.status = ShipwrightSetting.SHIP_PROBLEM_NONE;

        // Naming
        this.nameBufferStringBuilder = new StringBuilder();
    }

    // Constructor \\

    public void constructor(DraftStorage storage) {

        // Storage
        this.storage = storage;
    }

    // Design \\

    public void load(ImageLayeredInstance imageLayeredInstance, String savedName) {

        this.layeredImageLayeredInstance = imageLayeredInstance;
        this.savedName = savedName;
        this.designName = savedName;
        this.strokeImageDocumentInstance = null;
        this.naming = false;
        markChanged();
    }

    public void markSaved(String savedName) {

        this.savedName = savedName;
        this.designName = savedName;
        markChanged();
    }

    public void markChanged() {
        revision++;
    }

    // Tool \\

    public void setTool(ShipDesignTool tool) {

        this.tool = tool;
        markChanged();
    }

    public void setColorIndex(int colorIndex) {

        this.colorIndex = colorIndex;
        markChanged();
    }

    public void setBrushSize(int brushSize) {

        this.brushSize = brushSize;
        markChanged();
    }

    // Cursor \\

    public boolean moveCursor(int x, int y) {

        if (x == cursorX && y == cursorY)
            return false;

        this.cursorX = x;
        this.cursorY = y;
        markChanged();

        return true;
    }

    // Stroke \\

    public void beginStroke(ImageDocumentInstance strokeImageDocumentInstance) {

        this.strokeImageDocumentInstance = strokeImageDocumentInstance;
        this.strokeRevision = strokeImageDocumentInstance.getRevision();
    }

    public void endStroke() {
        this.strokeImageDocumentInstance = null;
    }

    // Status \\

    public void setStatus(String status) {

        this.status = status;
        markChanged();
    }

    // Naming \\

    public void beginNaming() {

        this.naming = true;
        nameBufferStringBuilder.setLength(0);
        nameBufferStringBuilder.append(designName);
        markChanged();
    }

    public void endNaming() {

        this.naming = false;
        markChanged();
    }

    public void setDesignName(String designName) {

        this.designName = designName;
        this.naming = false;
        markChanged();
    }

    // Accessible \\

    public DraftStorage getStorage() {
        return storage;
    }

    public ImageLayeredInstance getLayered() {
        return layeredImageLayeredInstance;
    }

    public String getSavedName() {
        return savedName;
    }

    public boolean isSaved() {
        return !savedName.isEmpty();
    }

    public String getDesignName() {
        return designName;
    }

    public boolean isDirty() {
        return layeredImageLayeredInstance.isDirty() || !designName.equals(savedName);
    }

    public ShipDesignTool getTool() {
        return tool;
    }

    public int getColorIndex() {
        return colorIndex;
    }

    public int getBrushSize() {
        return brushSize;
    }

    public int getCursorX() {
        return cursorX;
    }

    public int getCursorY() {
        return cursorY;
    }

    public boolean isStroking() {
        return strokeImageDocumentInstance != null;
    }

    public ImageDocumentInstance getStrokeDocument() {
        return strokeImageDocumentInstance;
    }

    public int getStrokeRevision() {
        return strokeRevision;
    }

    public String getStatus() {
        return status;
    }

    public int getRevision() {
        return revision;
    }

    public boolean isNaming() {
        return naming;
    }

    public StringBuilder getNameBuffer() {
        return nameBufferStringBuilder;
    }
}

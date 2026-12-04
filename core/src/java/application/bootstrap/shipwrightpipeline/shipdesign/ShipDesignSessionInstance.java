package application.bootstrap.shipwrightpipeline.shipdesign;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightStorage;
import engine.root.EngineSetting;
import engine.root.InstancePackage;

public class ShipDesignSessionInstance extends InstancePackage {

    /*
     * One easel in use: where the designs painted at it are kept (the game's
     * own at the editor's easel, the player's saves at one in the game), the
     * design on it, a layered image held at the design size, the name it was last saved under (none until saved) and the name
     * typed for it, the tool in hand, the colour chosen from the design
     * palette by its index and the brush's size, the cursor on the canvas,
     * rows top first, and the stroke under way with the revision its
     * document stood at as it began. Every change to any of it moves the
     * revision on, which the easel's labels and lists are rewritten by; a
     * name being typed is kept apart until it is confirmed.
     */

    // Storage
    private ShipwrightStorage storage;

    // Design
    private ImageLayeredInstance layered;
    private String savedName;
    private String designName;

    // Tool
    private ShipDesignTool tool;
    private int colorIndex;
    private int brushSize;

    // Cursor — the texel of the canvas the pointer or the movement bindings last put it on, rows top first
    private int cursorX;
    private int cursorY;

    // Stroke — the document a stroke under way paints and its revision as it began, null for none
    private ImageDocumentInstance strokeDocument;
    private int strokeRevision;

    // Status
    private String status;
    private int revision;

    // Naming
    private boolean naming;
    private StringBuilder nameBuffer;

    // Internal \\

    @Override
    protected void create() {

        // Tool
        this.tool = ShipDesignTool.BRUSH;
        this.brushSize = EngineSetting.SHIP_DESIGN_BRUSH_SIZE_DEFAULT;

        // Cursor
        this.cursorX = EngineSetting.SHIP_DESIGN_SIZE / 2;
        this.cursorY = EngineSetting.SHIP_DESIGN_SIZE / 2;

        // Status
        this.status = EngineSetting.SHIP_PROBLEM_NONE;

        // Naming
        this.nameBuffer = new StringBuilder();
    }

    // Constructor \\

    public void constructor(ShipwrightStorage storage) {

        // Storage
        this.storage = storage;
    }

    // Design \\

    // Puts a design on the easel, the one before let go by its owner first
    public void load(ImageLayeredInstance layered, String savedName) {
        this.layered = layered;
        this.savedName = savedName;
        this.designName = savedName;
        this.strokeDocument = null;
        this.naming = false;
        markChanged();
    }

    public void markSaved(String savedName) {
        this.savedName = savedName;
        this.designName = savedName;
        markChanged();
    }

    // Every change to the design, or to what is shown of it, moves the revision on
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

    // Moves the cursor onto a texel of the canvas, true when it moved
    public boolean moveCursor(int x, int y) {

        if (x == cursorX && y == cursorY)
            return false;

        this.cursorX = x;
        this.cursorY = y;
        markChanged();

        return true;
    }

    // Stroke \\

    public void beginStroke(ImageDocumentInstance strokeDocument) {
        this.strokeDocument = strokeDocument;
        this.strokeRevision = strokeDocument.getRevision();
    }

    public void endStroke() {
        this.strokeDocument = null;
    }

    // Status \\

    public void setStatus(String status) {
        this.status = status;
        markChanged();
    }

    // Naming \\

    public void beginNaming() {
        this.naming = true;
        nameBuffer.setLength(0);
        nameBuffer.append(designName);
        markChanged();
    }

    public void endNaming() {
        this.naming = false;
        markChanged();
    }

    // The name typed kept as the name the design saves under
    public void setDesignName(String designName) {
        this.designName = designName;
        this.naming = false;
        markChanged();
    }

    // Accessible \\

    public ShipwrightStorage getStorage() {
        return storage;
    }

    public ImageLayeredInstance getLayered() {
        return layered;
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

    // Whether anything painted, layered or named has not yet been saved
    public boolean isDirty() {
        return layered.isDirty() || !designName.equals(savedName);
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
        return strokeDocument != null;
    }

    public ImageDocumentInstance getStrokeDocument() {
        return strokeDocument;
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
        return nameBuffer;
    }
}

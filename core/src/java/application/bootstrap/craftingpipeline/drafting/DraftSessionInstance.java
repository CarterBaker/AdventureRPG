package application.bootstrap.craftingpipeline.drafting;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public abstract class DraftSessionInstance<B extends DraftBlueprintStruct<B>> extends InstancePackage {

    /*
     * The shared core of one drafting table in use, whatever it builds: where
     * what is drawn at it is kept, the being working it in the game (none at the editor's table), whose
     * unlocks decide what it may set down, the blueprint on the sheet and the
     * name it was last saved under, the history every change is undone and
     * redone through, the stroke under way, the cursor on the sheet's grid,
     * why the thing in hand could not be set down under it, the status line,
     * the name being typed kept apart from the blueprint until confirmed, and
     * the sheet's own pixels with the size drawn into them. Every change to
     * the blueprint, or to what is shown of it, moves the revision on. Each
     * table's session extends it with its own tools.
     */

    // Storage
    private DraftStorage storage;

    // Crafter
    private EntityInstance crafterEntityInstance;

    // Blueprint
    private B blueprint;
    private String savedName;
    private boolean dirty;
    private int revision;

    // History
    private ObjectArrayList<B> undoStack;
    private ObjectArrayList<B> redoStack;

    // Stroke
    private B strokeSnapshot;
    private boolean strokeErasing;
    private boolean strokeChanged;
    private int strokeU;
    private int strokeV;
    private int strokeSteps;
    private boolean strokeBuildProblem;

    // Cursor
    private int cursorU;
    private int cursorV;

    // Inspect
    private String placementProblem;

    // Status
    private String status;

    // Naming
    private boolean naming;
    private StringBuilder stringBuilder;

    // Sheet
    private byte[] sheetPixels;
    private int sheetWidth;
    private int sheetHeight;

    // Internal \\

    @Override
    protected void create() {

        // History
        this.undoStack = new ObjectArrayList<>();
        this.redoStack = new ObjectArrayList<>();

        // Inspect
        this.placementProblem = EngineSetting.DRAFTING_PROBLEM_NONE;

        // Status
        this.status = EngineSetting.DRAFTING_STATUS_NONE;

        // Naming
        this.stringBuilder = new StringBuilder();
    }

    protected void createSheet(int texelsX, int texelsY) {
        this.sheetPixels = new byte[texelsX * texelsY * EngineSetting.COLOR_CHANNEL_COUNT];
    }

    protected void setStorage(DraftStorage storage) {
        this.storage = storage;
    }

    // Blueprint \\

    public void load(B blueprint, String savedName) {

        this.blueprint = blueprint;
        this.savedName = savedName;
        this.dirty = false;
        this.strokeSnapshot = null;
        this.naming = false;
        undoStack.clear();
        redoStack.clear();
        markChanged();
    }

    public void markSaved(String savedName) {

        this.savedName = savedName;
        this.dirty = false;
    }

    public void markChanged() {
        revision++;
    }

    public void markDirty() {

        this.dirty = true;
        markChanged();
    }

    // History \\

    public void pushUndo(B snapshot) {

        undoStack.add(snapshot);
        redoStack.clear();

        if (undoStack.size() > EngineSetting.DRAFTING_UNDO_DEPTH)
            undoStack.remove(0);
    }

    public boolean undo() {
        return restore(undoStack, redoStack);
    }

    public boolean redo() {
        return restore(redoStack, undoStack);
    }

    private boolean restore(ObjectArrayList<B> from, ObjectArrayList<B> to) {

        if (from.isEmpty())
            return false;

        to.add(blueprint.copy());
        blueprint.set(from.remove(from.size() - 1));
        markDirty();

        return true;
    }

    public void discardLast() {

        if (undoStack.isEmpty())
            return;

        blueprint.set(undoStack.remove(undoStack.size() - 1));
        markChanged();
    }

    // Stroke \\

    public void beginStroke(boolean erasing, boolean buildProblem) {

        this.strokeSnapshot = blueprint.copy();
        this.strokeBuildProblem = buildProblem;
        this.strokeErasing = erasing;
        this.strokeChanged = false;
        this.strokeU = EngineSetting.INDEX_NOT_FOUND;
        this.strokeV = EngineSetting.INDEX_NOT_FOUND;
        this.strokeSteps = 0;
    }

    public boolean moveStroke(int u, int v) {

        if (u == strokeU && v == strokeV)
            return false;

        this.strokeU = u;
        this.strokeV = v;
        strokeSteps++;

        return true;
    }

    public boolean isStrokeStart() {
        return strokeSteps == 1;
    }

    public void markStrokeChanged() {

        this.strokeChanged = true;
        markChanged();
    }

    public boolean isStrokeChanged() {
        return strokeChanged;
    }

    public boolean isStroking() {
        return strokeSnapshot != null;
    }

    public boolean hadStrokeBuildProblem() {
        return strokeBuildProblem;
    }

    public boolean isStrokeErasing() {
        return strokeErasing;
    }

    public B endStroke() {

        B snapshot = strokeSnapshot;

        this.strokeSnapshot = null;

        return snapshot;
    }

    // Cursor \\

    public boolean moveCursor(int u, int v) {

        if (u == cursorU && v == cursorV)
            return false;

        this.cursorU = u;
        this.cursorV = v;
        markChanged();

        return true;
    }

    // Inspect \\

    public void setPlacementProblem(String placementProblem) {
        this.placementProblem = placementProblem;
    }

    // Status \\

    public void setStatus(String status) {

        this.status = status;
        markChanged();
    }

    // Naming \\

    public void beginNaming() {

        this.naming = true;
        stringBuilder.setLength(0);
        stringBuilder.append(blueprint.getDisplayName());
        markChanged();
    }

    public void endNaming() {

        this.naming = false;
        markChanged();
    }

    // Draw \\

    public void setSheetSize(int sheetWidth, int sheetHeight) {

        this.sheetWidth = sheetWidth;
        this.sheetHeight = sheetHeight;
    }

    // Accessible \\

    public DraftStorage getStorage() {
        return storage;
    }

    public EntityInstance getCrafter() {
        return crafterEntityInstance;
    }

    public void setCrafter(EntityInstance crafterEntityInstance) {
        this.crafterEntityInstance = crafterEntityInstance;
    }

    public B getBlueprint() {
        return blueprint;
    }

    public String getSavedName() {
        return savedName;
    }

    public boolean isSaved() {
        return !savedName.isEmpty();
    }

    public boolean isDirty() {
        return dirty;
    }

    public int getRevision() {
        return revision;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public int getCursorU() {
        return cursorU;
    }

    public int getCursorV() {
        return cursorV;
    }

    public String getPlacementProblem() {
        return placementProblem;
    }

    public String getStatus() {
        return status;
    }

    public boolean isNaming() {
        return naming;
    }

    public StringBuilder getNameBuffer() {
        return stringBuilder;
    }

    public byte[] getSheetPixels() {
        return sheetPixels;
    }

    public int getSheetWidth() {
        return sheetWidth;
    }

    public int getSheetHeight() {
        return sheetHeight;
    }
}

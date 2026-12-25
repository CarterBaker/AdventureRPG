package editor.bootstrap.charactereditorpipeline.charactermesh;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterMeshDocumentInstance extends InstancePackage {

    /*
     * One rigged mesh file open in the character editor: the registered
     * mesh it rebuilds in place, the file's own fields as last read or
     * written, the mesh being edited, its vertex selection with how much of
     * each vertex it holds (a whole vertex 1, one the brush's soft edge
     * took in less, every vertex outside it held whole so it joins whole)
     * and its active vertex, the face corners selected in the UV Editor
     * (cleared whenever the faces are renumbered), the vertices hidden out
     * of the way (never drawn, picked, reached or selected, their faces
     * left out of the preview, kept through edits that keep the vertex
     * count, and every one shown again when an undo or a revert renumbers
     * the mesh), how far each vertex is masked out of the sculpting strokes
     * (cleared with them), the vertex each mirrors across x, its undo history, and
     * the shape key being sculpted with the base positions it was lifted
     * from. The revision moves on every change of geometry or
     * selection so viewports know to redraw; dirty marks changes not yet
     * saved.
     */

    // Identity
    private String meshName;
    private MeshHandle meshHandle;
    private ArpgObjectStruct sourceArpg;

    // Mesh
    private RiggedMeshStruct riggedMeshStruct;

    // Selection
    private BooleanArrayList selection;
    private FloatArrayList selectionWeights;
    private int activeVertex;

    // UV Selection
    private BooleanArrayList cornerSelection;

    // Hidden
    private BooleanArrayList hidden;
    private int hiddenCount;

    // Mask
    private FloatArrayList mask;
    private boolean masked;

    // Mirror
    private IntArrayList mirrorVertices;
    private boolean mirrorStale;

    // Shape
    private int editShape;
    private FloatArrayList shapeBase;

    // History
    private ObjectArrayList<CharacterMeshHistoryStruct> undoSteps;
    private ObjectArrayList<CharacterMeshHistoryStruct> redoSteps;
    private CharacterMeshHistoryStruct openStepCharacterMeshHistoryStruct;

    // State
    private boolean dirty;
    private int revision;

    // Constructor \\

    public void constructor(MeshHandle meshHandle, ArpgObjectStruct sourceArpg, RiggedMeshStruct riggedMeshStruct) {

        // Identity
        this.meshName = meshHandle.getMeshName();
        this.meshHandle = meshHandle;

        // Selection
        this.selection = new BooleanArrayList();
        this.selectionWeights = new FloatArrayList();

        // UV Selection
        this.cornerSelection = new BooleanArrayList();

        // Hidden
        this.hidden = new BooleanArrayList();

        // Mask
        this.mask = new FloatArrayList();

        // Mirror
        this.mirrorVertices = new IntArrayList();

        // Shape
        this.shapeBase = new FloatArrayList();

        // History
        this.undoSteps = new ObjectArrayList<>();
        this.redoSteps = new ObjectArrayList<>();

        replace(sourceArpg, riggedMeshStruct);
    }

    // Management \\

    public void replace(ArpgObjectStruct sourceArpg, RiggedMeshStruct riggedMeshStruct) {

        this.sourceArpg = sourceArpg;
        this.riggedMeshStruct = riggedMeshStruct;
        this.activeVertex = EngineSetting.INDEX_NOT_FOUND;
        this.mirrorStale = true;
        this.dirty = false;
        this.editShape = EngineSetting.INDEX_NOT_FOUND;
        this.revision++;

        shapeBase.clear();
        selection.clear();
        selectionWeights.clear();
        cornerSelection.clear();
        hidden.clear();
        mask.clear();
        syncSelection();
    }

    public void markSaved(ArpgObjectStruct sourceArpg) {

        this.sourceArpg = sourceArpg;
        this.dirty = false;
        this.revision++;
    }

    public void markEdited() {

        this.dirty = true;
        this.mirrorStale = true;
        this.revision++;
    }

    public void restore(CharacterMeshHistoryStruct stepCharacterMeshHistoryStruct) {

        int vertexCount = riggedMeshStruct.getVertexCount();

        riggedMeshStruct.set(stepCharacterMeshHistoryStruct.getMesh());

        if (riggedMeshStruct.getVertexCount() != vertexCount)
            hidden.clear();

        selection.clear();
        selection.addAll(stepCharacterMeshHistoryStruct.getSelection());
        selectionWeights.clear();
        selectionWeights.addAll(stepCharacterMeshHistoryStruct.getSelectionWeights());
        mask.clear();
        mask.addAll(stepCharacterMeshHistoryStruct.getMask());
        cornerSelection.clear();
        syncSelection();

        this.dirty = stepCharacterMeshHistoryStruct.isDirty();
        this.mirrorStale = true;
        this.revision++;
    }

    public void markSelectionChanged() {
        this.revision++;
    }

    public void syncSelection() {

        int vertexCount = riggedMeshStruct.getVertexCount();

        selection.size(vertexCount);
        selectionWeights.size(vertexCount);
        hidden.size(vertexCount);
        this.hiddenCount = 0;

        for (int i = 0; i < vertexCount; i++) {

            if (!selection.getBoolean(i))
                selectionWeights.set(i, 1f);

            if (hidden.getBoolean(i))
                hiddenCount++;
        }

        if (activeVertex >= vertexCount)
            this.activeVertex = EngineSetting.INDEX_NOT_FOUND;

        syncMask(vertexCount);
        syncCornerSelection();
    }

    private void syncMask(int vertexCount) {

        if (mask.size() != vertexCount) {
            mask.clear();
            mask.size(vertexCount);
        }

        resolveMasked();
    }

    private void resolveMasked() {

        this.masked = false;

        for (int i = 0; i < mask.size() && !masked; i++)
            this.masked = mask.getFloat(i) > 0f;
    }

    private void syncCornerSelection() {

        int cornerCount = riggedMeshStruct.getFaceCount() * RenderSetting.QUAD_VERTEX_COUNT;

        if (cornerSelection.size() == cornerCount)
            return;

        cornerSelection.clear();
        cornerSelection.size(cornerCount);
    }

    public void setCornerSelected(int faceIndex, int corner, boolean selected) {
        cornerSelection.set(faceIndex * RenderSetting.QUAD_VERTEX_COUNT + corner, selected);
    }

    public void clearCornerSelection() {
        for (int i = 0; i < cornerSelection.size(); i++)
            cornerSelection.set(i, false);
    }

    public void setActiveVertex(int activeVertex) {
        this.activeVertex = activeVertex;
    }

    public void setHidden(int vertexIndex, boolean hide) {

        if (hidden.getBoolean(vertexIndex) == hide)
            return;

        hidden.set(vertexIndex, hide);
        hiddenCount += hide ? 1 : -1;

        if (hide)
            selection.set(vertexIndex, false);
    }

    public void setMask(int vertexIndex, float share) {
        mask.set(vertexIndex, share);
    }

    public void markMaskChanged() {

        resolveMasked();
        this.revision++;
    }

    public void markHiddenRemapped() {

        syncSelection();
        this.revision++;
    }

    public void setOpenStep(CharacterMeshHistoryStruct openStepCharacterMeshHistoryStruct) {
        this.openStepCharacterMeshHistoryStruct = openStepCharacterMeshHistoryStruct;
    }

    public void markMirrorResolved() {
        this.mirrorStale = false;
    }

    public void setEditShape(int editShape) {

        this.editShape = editShape;
        this.revision++;
    }

    // Accessible \\

    public String getMeshName() {
        return meshName;
    }

    public MeshHandle getMeshHandle() {
        return meshHandle;
    }

    public ArpgObjectStruct getSourceArpg() {
        return sourceArpg;
    }

    public RiggedMeshStruct getMesh() {
        return riggedMeshStruct;
    }

    public BooleanArrayList getSelection() {
        return selection;
    }

    public boolean isSelected(int vertexIndex) {
        return selection.getBoolean(vertexIndex);
    }

    public boolean isCornerSelected(int faceIndex, int corner) {
        return cornerSelection.getBoolean(faceIndex * RenderSetting.QUAD_VERTEX_COUNT + corner);
    }

    public FloatArrayList getSelectionWeights() {
        return selectionWeights;
    }

    public float getSelectionWeight(int vertexIndex) {
        return selection.getBoolean(vertexIndex) ? selectionWeights.getFloat(vertexIndex) : 0f;
    }

    public int getActiveVertex() {
        return activeVertex;
    }

    public BooleanArrayList getHidden() {
        return hidden;
    }

    public boolean isHidden(int vertexIndex) {
        return hidden.getBoolean(vertexIndex);
    }

    public boolean hasHidden() {
        return hiddenCount > 0;
    }

    public int getHiddenCount() {
        return hiddenCount;
    }

    public boolean isFaceHidden(int faceIndex) {

        if (hiddenCount == 0)
            return false;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (hidden.getBoolean(riggedMeshStruct.getFaceVertex(faceIndex, c)))
                return true;

        return false;
    }

    public FloatArrayList getMask() {
        return mask;
    }

    public float getMask(int vertexIndex) {
        return mask.getFloat(vertexIndex);
    }

    public boolean isMasked() {
        return masked;
    }

    public IntArrayList getMirrorVertices() {
        return mirrorVertices;
    }

    public boolean isMirrorStale() {
        return mirrorStale;
    }

    public ObjectArrayList<CharacterMeshHistoryStruct> getUndoSteps() {
        return undoSteps;
    }

    public ObjectArrayList<CharacterMeshHistoryStruct> getRedoSteps() {
        return redoSteps;
    }

    public CharacterMeshHistoryStruct getOpenStep() {
        return openStepCharacterMeshHistoryStruct;
    }

    public boolean hasOpenStep() {
        return openStepCharacterMeshHistoryStruct != null;
    }

    public int getEditShape() {
        return editShape;
    }

    public boolean isEditingShape() {
        return editShape != EngineSetting.INDEX_NOT_FOUND;
    }

    public FloatArrayList getShapeBase() {
        return shapeBase;
    }

    public boolean isDirty() {
        return dirty;
    }

    public int getRevision() {
        return revision;
    }
}

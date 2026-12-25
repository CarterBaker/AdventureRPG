package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class CharacterMaskBranch extends BranchPackage {

    /*
     * Paints the mask that holds a character's vertices out of its sculpting
     * strokes, as Blender's Mask brush does: a stroke masks what it covers,
     * an inverted one frees it, and a smoothing one softens the mask's edge
     * by drawing each vertex toward its neighbours across the faces they
     * share. While mirroring every stroke is made to the twin across the
     * body too. Inverting and clearing act on the whole mesh, and each of
     * them, like each stroke, is one undo step. The mask is working state:
     * it is never saved with the mesh.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterSelectionBranch characterSelectionBranch;

    // Stroke
    private boolean stroking;
    private boolean smoothing;

    // Scratch
    private FloatArrayList neighbourSums;
    private IntArrayList neighbourCounts;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.neighbourSums = new FloatArrayList();
        this.neighbourCounts = new IntArrayList();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
    }

    // Stroke \\

    void beginStroke(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean smoothing) {

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        this.stroking = true;
        this.smoothing = smoothing;
    }

    void stroke(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            IntArrayList vertices,
            FloatArrayList strengths,
            boolean inverted) {

        IntArrayList mirrorVertices =
                characterEditorManager.isMirror()
                        ? characterSelectionBranch.resolveMirror(characterMeshDocumentInstance)
                        : null;

        if (smoothing)
            sumNeighbours(characterMeshDocumentInstance);

        for (int i = 0; i < vertices.size(); i++) {

            int vertexIndex = vertices.getInt(i);
            float share = resolveShare(
                    characterMeshDocumentInstance, vertexIndex, strengths.getFloat(i), inverted);

            characterMeshDocumentInstance.setMask(vertexIndex, share);

            if (mirrorVertices != null && mirrorVertices.getInt(vertexIndex) != EngineSetting.INDEX_NOT_FOUND)
                characterMeshDocumentInstance.setMask(mirrorVertices.getInt(vertexIndex), share);
        }

        characterMeshDocumentInstance.markMaskChanged();
    }

    private float resolveShare(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int vertexIndex,
            float strength,
            boolean inverted) {

        float share = characterMeshDocumentInstance.getMask(vertexIndex);

        if (!smoothing)
            return Math.clamp(share + (inverted ? -strength : strength), 0f, 1f);

        int count = neighbourCounts.getInt(vertexIndex);

        return count > 0
                ? share + (neighbourSums.getFloat(vertexIndex) / count - share) * strength
                        * CharacterEditorSetting.CHARACTER_MASK_SMOOTH_RATE
                : share;
    }

    private void sumNeighbours(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        neighbourSums.clear();
        neighbourSums.size(riggedMeshStruct.getVertexCount());
        neighbourCounts.clear();
        neighbourCounts.size(riggedMeshStruct.getVertexCount());

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int a = riggedMeshStruct.getFaceVertex(f, c);
                int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                addNeighbour(a, characterMeshDocumentInstance.getMask(b));
                addNeighbour(b, characterMeshDocumentInstance.getMask(a));
            }
    }

    private void addNeighbour(int vertexIndex, float share) {

        neighbourSums.set(vertexIndex, neighbourSums.getFloat(vertexIndex) + share);
        neighbourCounts.set(vertexIndex, neighbourCounts.getInt(vertexIndex) + 1);
    }

    void endStroke(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        this.stroking = false;
        characterHistoryBranch.commit(characterMeshDocumentInstance);
    }

    // Whole Mask \\

    void invert(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int i = 0; i < characterMeshDocumentInstance.getMask().size(); i++)
            characterMeshDocumentInstance.setMask(i, 1f - characterMeshDocumentInstance.getMask(i));

        finish(characterMeshDocumentInstance);
    }

    void clear(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (!characterMeshDocumentInstance.isMasked())
            return;

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int i = 0; i < characterMeshDocumentInstance.getMask().size(); i++)
            characterMeshDocumentInstance.setMask(i, 0f);

        finish(characterMeshDocumentInstance);
    }

    private void finish(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        characterMeshDocumentInstance.markMaskChanged();
        characterHistoryBranch.commit(characterMeshDocumentInstance);
    }

    // Accessible \\

    boolean isStroking() {
        return stroking;
    }
}

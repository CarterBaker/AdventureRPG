package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSelection;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterRegionStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

class CharacterSelectionBranch extends BranchPackage {

    /*
     * Owns which vertices of a character mesh are selected, and how much of
     * each: picked ones replacing, adding to, taking from or flipping the
     * selection, all or none, the inverse, everything joined to the
     * selection by faces, the selection grown or shrunk by one ring of faces,
     * the edge loop running through an edge, as Blender walks one across
     * quads, each selected vertex's mirror, and every vertex a bone weighs
     * on, each taken whole. A brush stroke selects as much of
     * each vertex as the tip covers it, the most any stamp gave, and taking
     * away leaves no more than the tip left uncovered; the transforms and
     * weight edits then act on each vertex as far as it is selected. Also
     * finds the vertex each one mirrors onto across x — the one at its
     * position with x negated on the editor's decimal grid, itself on the
     * centre plane, and for a vertex with no such twin the nearest one
     * likewise left alone across x within the mirror reach, so a mesh not
     * modelled exactly symmetric still mirrors every edit — again whenever
     * the geometry has changed. Hides the selected or the unselected
     * vertices out of the way and reveals them again, as a modelling tool
     * hides geometry to reach into tight spaces, and a whole region at once
     * by its eye in the Layers tab; a hidden vertex never stays selected.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;

    // Stroke
    private CharacterEditorSelection strokeSelection;

    // Scratch
    private BooleanArrayList ringScratch;
    private IntArrayList loopScratch;
    private IntArrayList vertexFaceStarts;
    private IntArrayList vertexFaces;

    // Scratch
    private Long2IntOpenHashMap position2Vertex;
    private IntArrayList positionNext;
    private Long2IntOpenHashMap position2Count;
    private Long2IntOpenHashMap cell2Vertex;
    private IntArrayList cellNext;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.ringScratch = new BooleanArrayList();
        this.loopScratch = new IntArrayList();
        this.vertexFaceStarts = new IntArrayList();
        this.vertexFaces = new IntArrayList();
        this.position2Vertex = new Long2IntOpenHashMap();
        this.position2Vertex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.positionNext = new IntArrayList();
        this.position2Count = new Long2IntOpenHashMap();
        this.cell2Vertex = new Long2IntOpenHashMap();
        this.cell2Vertex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.cellNext = new IntArrayList();
    }

    @Override
    protected void get() {
        this.characterEditorManager = get(CharacterEditorManager.class);
    }

    // Picking \\

    void select(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int vertexIndex,
            CharacterEditorSelection mode) {

        if (mode == CharacterEditorSelection.REPLACE)
            setAll(characterMeshDocumentInstance, false);

        if (vertexIndex != EngineSetting.INDEX_NOT_FOUND) {
            apply(characterMeshDocumentInstance, vertexIndex, mode);
            characterMeshDocumentInstance.setActiveVertex(vertexIndex);
        }

        changed(characterMeshDocumentInstance);
    }

    void select(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            IntArrayList vertices,
            CharacterEditorSelection mode) {

        if (mode == CharacterEditorSelection.REPLACE)
            setAll(characterMeshDocumentInstance, false);

        for (int i = 0; i < vertices.size(); i++)
            apply(characterMeshDocumentInstance, vertices.getInt(i), mode);

        changed(characterMeshDocumentInstance);
    }

    private void apply(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int vertexIndex,
            CharacterEditorSelection mode) {

        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();

        selection.set(vertexIndex, switch (mode) {
            case REPLACE, ADD -> true;
            case SUBTRACT -> false;
            case TOGGLE -> !selection.getBoolean(vertexIndex);
        });
        characterMeshDocumentInstance.getSelectionWeights().set(vertexIndex, 1f);
    }

    // Stroke \\

    void beginStroke(CharacterMeshDocumentInstance characterMeshDocumentInstance, CharacterEditorSelection mode) {

        this.strokeSelection = mode == CharacterEditorSelection.SUBTRACT
                ? CharacterEditorSelection.SUBTRACT
                : CharacterEditorSelection.ADD;

        if (mode != CharacterEditorSelection.REPLACE)
            return;

        setAll(characterMeshDocumentInstance, false);
        changed(characterMeshDocumentInstance);
    }

    void stroke(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            IntArrayList vertices,
            FloatArrayList strengths) {

        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        FloatArrayList weights = characterMeshDocumentInstance.getSelectionWeights();
        boolean adding = strokeSelection == CharacterEditorSelection.ADD;

        for (int i = 0; i < vertices.size(); i++) {

            int vertexIndex = vertices.getInt(i);
            float strength = strengths.getFloat(i);
            float weight = characterMeshDocumentInstance.getSelectionWeight(vertexIndex);
            float next = adding ? Math.max(weight, strength) : Math.min(weight, 1f - strength);

            selection.set(vertexIndex, next > 0f);
            weights.set(vertexIndex, next > 0f ? next : 1f);
        }

        characterMeshDocumentInstance.markSelectionChanged();
    }

    void endStroke() {

        this.strokeSelection = null;
        characterEditorManager.notifyChanged();
    }

    boolean isStroking() {
        return strokeSelection != null;
    }

    // Whole \\

    void selectAll(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean selected) {

        setAll(characterMeshDocumentInstance, selected);
        changed(characterMeshDocumentInstance);
    }

    void invert(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();

        for (int i = 0; i < selection.size(); i++)
            selection.set(i, !selection.getBoolean(i));

        setWhole(characterMeshDocumentInstance);
        changed(characterMeshDocumentInstance);
    }

    private void setAll(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean selected) {

        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();

        for (int i = 0; i < selection.size(); i++)
            selection.set(i, selected);

        setWhole(characterMeshDocumentInstance);
    }

    private void setWhole(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        FloatArrayList weights = characterMeshDocumentInstance.getSelectionWeights();

        for (int i = 0; i < weights.size(); i++)
            weights.set(i, 1f);
    }

    // Grow \\

    void selectLinked(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        boolean grew = true;

        while (grew) {

            grew = false;

            for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
                if (touchesSelection(riggedMeshStruct, f, selection))
                    grew |= selectFace(riggedMeshStruct, f, selection);
        }

        changed(characterMeshDocumentInstance);
    }

    void growRing(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean grow) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();

        ringScratch.size(selection.size());

        for (int i = 0; i < selection.size(); i++)
            ringScratch.set(i, selection.getBoolean(i));

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (grow
                    ? !touchesSelection(riggedMeshStruct, f, ringScratch)
                    : !touchesUnselected(riggedMeshStruct, f, ringScratch))
                continue;

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                selection.set(riggedMeshStruct.getFaceVertex(f, c), grow);
        }

        setWhole(characterMeshDocumentInstance);
        changed(characterMeshDocumentInstance);
    }

    private boolean touchesUnselected(RiggedMeshStruct riggedMeshStruct, int faceIndex, BooleanArrayList selection) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (!selection.getBoolean(riggedMeshStruct.getFaceVertex(faceIndex, c)))
                return true;

        return false;
    }

    private boolean touchesSelection(RiggedMeshStruct riggedMeshStruct, int faceIndex, BooleanArrayList selection) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (selection.getBoolean(riggedMeshStruct.getFaceVertex(faceIndex, c)))
                return true;

        return false;
    }

    private boolean selectFace(RiggedMeshStruct riggedMeshStruct, int faceIndex, BooleanArrayList selection) {

        boolean grew = false;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, c);

            if (!selection.getBoolean(vertexIndex)) {
                selection.set(vertexIndex, true);
                grew = true;
            }
        }

        return grew;
    }

    // Loop \\

    void selectLoop(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int vertexA,
            int vertexB,
            CharacterEditorSelection mode) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        indexVertexFaces(riggedMeshStruct);
        loopScratch.clear();
        loopScratch.add(vertexA);
        loopScratch.add(vertexB);
        walkLoop(riggedMeshStruct, vertexA, vertexB);
        walkLoop(riggedMeshStruct, vertexB, vertexA);
        select(characterMeshDocumentInstance, loopScratch, mode);
    }

    private void walkLoop(RiggedMeshStruct riggedMeshStruct, int from, int at) {

        int previous = from;
        int current = at;

        while (true) {

            int next = resolveLoopNext(riggedMeshStruct, previous, current);

            if (next == EngineSetting.INDEX_NOT_FOUND || loopScratch.contains(next))
                return;

            loopScratch.add(next);
            previous = current;
            current = next;
        }
    }

    private int resolveLoopNext(RiggedMeshStruct riggedMeshStruct, int previous, int vertex) {

        int start = vertexFaceStarts.getInt(vertex);
        int end = vertexFaceStarts.getInt(vertex + 1);

        if (end - start != CharacterEditorSetting.CHARACTER_LOOP_VALENCE)
            return EngineSetting.INDEX_NOT_FOUND;

        int found = EngineSetting.INDEX_NOT_FOUND;

        for (int i = start; i < end; i++) {

            int face = vertexFaces.getInt(i);
            int corners = riggedMeshStruct.getFaceCornerCount(face);

            if (corners != CharacterEditorSetting.CHARACTER_LOOP_VALENCE)
                return EngineSetting.INDEX_NOT_FOUND;

            if (holdsVertex(riggedMeshStruct, face, previous))
                continue;

            int corner = findCorner(riggedMeshStruct, face, vertex);

            for (int side = -1; side <= 1; side += EngineSetting.SIGN_STEP) {

                int neighbour = riggedMeshStruct.getFaceVertex(face, Math.floorMod(corner + side, corners));

                if (!sharesFaceWith(riggedMeshStruct, vertex, neighbour, previous))
                    found = neighbour;
            }
        }

        return found;
    }

    private boolean sharesFaceWith(RiggedMeshStruct riggedMeshStruct, int vertex, int a, int b) {

        for (int i = vertexFaceStarts.getInt(vertex); i < vertexFaceStarts.getInt(vertex + 1); i++) {

            int face = vertexFaces.getInt(i);

            if (holdsVertex(riggedMeshStruct, face, a) && holdsVertex(riggedMeshStruct, face, b))
                return true;
        }

        return false;
    }

    private boolean holdsVertex(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex) {
        return findCorner(riggedMeshStruct, faceIndex, vertexIndex) != EngineSetting.INDEX_NOT_FOUND;
    }

    private int findCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (riggedMeshStruct.getFaceVertex(faceIndex, c) == vertexIndex)
                return c;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void indexVertexFaces(RiggedMeshStruct riggedMeshStruct) {

        int vertexCount = riggedMeshStruct.getVertexCount();

        vertexFaceStarts.size(vertexCount + 1);

        for (int v = 0; v <= vertexCount; v++)
            vertexFaceStarts.set(v, 0);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                vertexFaceStarts.set(riggedMeshStruct.getFaceVertex(f, c) + 1,
                        vertexFaceStarts.getInt(riggedMeshStruct.getFaceVertex(f, c) + 1) + 1);

        for (int v = 0; v < vertexCount; v++)
            vertexFaceStarts.set(v + 1, vertexFaceStarts.getInt(v + 1) + vertexFaceStarts.getInt(v));

        vertexFaces.size(vertexFaceStarts.getInt(vertexCount));

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int vertex = riggedMeshStruct.getFaceVertex(f, c);
                int slot = vertexFaceStarts.getInt(vertex);

                vertexFaces.set(slot, f);
                vertexFaceStarts.set(vertex, slot + 1);
            }

        for (int v = vertexCount; v > 0; v--)
            vertexFaceStarts.set(v, vertexFaceStarts.getInt(v - 1));

        vertexFaceStarts.set(0, 0);
    }

    // Mirror Selection \\

    void selectMirror(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        extendMirror(characterMeshDocumentInstance);
        changed(characterMeshDocumentInstance);
    }

    void extendMirror(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        IntArrayList mirrorVertices = resolveMirror(characterMeshDocumentInstance);
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        FloatArrayList weights = characterMeshDocumentInstance.getSelectionWeights();

        for (int i = 0; i < selection.size(); i++) {

            int mirror = mirrorVertices.getInt(i);

            if (!selection.getBoolean(i) || mirror == EngineSetting.INDEX_NOT_FOUND)
                continue;

            weights.set(
                    mirror, Math.max(characterMeshDocumentInstance.getSelectionWeight(mirror), weights.getFloat(i)));
            selection.set(mirror, true);
        }
    }

    void selectBone(CharacterMeshDocumentInstance characterMeshDocumentInstance, int boneIndex) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();

        for (int i = 0; i < riggedMeshStruct.getVertexCount(); i++)
            selection.set(
                    i,
                    riggedMeshStruct.getBoneWeight(
                            i, boneIndex) >= CharacterEditorSetting.CHARACTER_MESH_BONE_SELECT_WEIGHT);

        setWhole(characterMeshDocumentInstance);
        changed(characterMeshDocumentInstance);
    }

    private void changed(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        boolean whole = characterEditorManager.getRegion().isWhole();

        if (!whole || characterMeshDocumentInstance.hasHidden())
            for (int i = 0; i < selection.size(); i++)
                if (selection.getBoolean(i)
                        && (
                                characterMeshDocumentInstance.isHidden(i)
                                        || !whole
                                                && !characterEditorManager.isInRegion(
                                                        characterMeshDocumentInstance, i)))
                    selection.set(i, false);

        characterMeshDocumentInstance.markSelectionChanged();
        characterEditorManager.notifyChanged();
    }

    // Hide \\

    boolean hide(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean selected) {

        int vertexCount = characterMeshDocumentInstance.getMesh().getVertexCount();
        int hiding = 0;

        for (int i = 0; i < vertexCount; i++)
            if (!characterMeshDocumentInstance.isHidden(i) && characterMeshDocumentInstance.isSelected(i) == selected)
                hiding++;

        if (hiding == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_HIDE_NONE);
            return false;
        }

        if (characterMeshDocumentInstance.getHiddenCount() + hiding >= vertexCount) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_HIDE_ALL);
            return false;
        }

        for (int i = 0; i < vertexCount; i++)
            if (!characterMeshDocumentInstance.isHidden(i) && characterMeshDocumentInstance.isSelected(i) == selected)
                characterMeshDocumentInstance.setHidden(i, true);

        changed(characterMeshDocumentInstance);

        return true;
    }

    boolean isRegionHidden(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct) {

        boolean holds = false;

        for (int i = 0; i < characterMeshDocumentInstance.getMesh().getVertexCount(); i++) {

            if (!characterEditorManager.isInRegion(characterMeshDocumentInstance, characterRegionStruct, i))
                continue;

            if (!characterMeshDocumentInstance.isHidden(i))
                return false;

            holds = true;
        }

        return holds;
    }

    boolean setRegionHidden(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct,
            boolean hidden) {

        int vertexCount = characterMeshDocumentInstance.getMesh().getVertexCount();
        int changing = 0;

        for (int i = 0; i < vertexCount; i++)
            if (characterMeshDocumentInstance.isHidden(i) != hidden
                    && characterEditorManager.isInRegion(characterMeshDocumentInstance, characterRegionStruct, i))
                changing++;

        if (changing == 0)
            return false;

        if (hidden && characterMeshDocumentInstance.getHiddenCount() + changing >= vertexCount) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_HIDE_ALL);
            return false;
        }

        for (int i = 0; i < vertexCount; i++)
            if (characterMeshDocumentInstance.isHidden(i) != hidden
                    && characterEditorManager.isInRegion(characterMeshDocumentInstance, characterRegionStruct, i))
                characterMeshDocumentInstance.setHidden(i, hidden);

        changed(characterMeshDocumentInstance);

        return true;
    }

    boolean setCarriedHidden(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            RigHandle rigHandle,
            int boneIndex) {

        int vertexCount = characterMeshDocumentInstance.getMesh().getVertexCount();
        int hiding = 0;
        int changing = 0;

        for (int i = 0; i < vertexCount; i++) {

            int carrier = resolveCarrier(characterMeshDocumentInstance, i);

            if (carrier == EngineSetting.INDEX_NOT_FOUND || !isUnder(rigHandle, carrier, boneIndex))
                continue;

            boolean hidden = characterEditorManager.isBoneHidden(rigHandle, carrier);

            if (characterMeshDocumentInstance.isHidden(i) != hidden) {
                changing++;
                hiding += hidden ? 1 : -1;
            }
        }

        if (changing == 0)
            return false;

        if (characterMeshDocumentInstance.getHiddenCount() + hiding >= vertexCount) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_HIDE_ALL);
            return false;
        }

        for (int i = 0; i < vertexCount; i++) {

            int carrier = resolveCarrier(characterMeshDocumentInstance, i);

            if (carrier != EngineSetting.INDEX_NOT_FOUND && isUnder(rigHandle, carrier, boneIndex))
                characterMeshDocumentInstance.setHidden(i, characterEditorManager.isBoneHidden(rigHandle, carrier));
        }

        changed(characterMeshDocumentInstance);

        return true;
    }

    private int resolveCarrier(CharacterMeshDocumentInstance characterMeshDocumentInstance, int vertexIndex) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int carrier = EngineSetting.INDEX_NOT_FOUND;
        float heaviest = 0f;

        for (int i = 0; i < riggedMeshStruct.getInfluenceCount(vertexIndex); i++) {

            float weight = riggedMeshStruct.getInfluenceWeight(vertexIndex, i);

            if (weight > heaviest) {
                heaviest = weight;
                carrier = riggedMeshStruct.getInfluenceBone(vertexIndex, i);
            }
        }

        return carrier;
    }

    private boolean isUnder(RigHandle rigHandle, int boneIndex, int ancestorIndex) {

        for (int bone = boneIndex; bone != EngineSetting.INDEX_NOT_FOUND;
                bone = rigHandle.getBone(bone).getParentIndex())
            if (bone == ancestorIndex)
                return true;

        return false;
    }

    boolean reveal(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (!characterMeshDocumentInstance.hasHidden())
            return false;

        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();

        setAll(characterMeshDocumentInstance, false);

        for (int i = 0; i < selection.size(); i++)
            if (characterMeshDocumentInstance.isHidden(i)) {
                characterMeshDocumentInstance.setHidden(i, false);
                selection.set(i, true);
            }

        changed(characterMeshDocumentInstance);

        return true;
    }

    // Mirror \\

    IntArrayList resolveMirror(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        IntArrayList mirrorVertices = characterMeshDocumentInstance.getMirrorVertices();

        if (!characterMeshDocumentInstance.isMirrorStale())
            return mirrorVertices;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int vertexCount = riggedMeshStruct.getVertexCount();

        position2Vertex.clear();
        position2Count.clear();
        positionNext.clear();
        positionNext.size(vertexCount);
        mirrorVertices.clear();

        for (int i = vertexCount - 1; i >= 0; i--)
            positionNext.set(
                    i,
                    position2Vertex.put(
                            CharacterMeshUtility.toPositionKey(
                                    riggedMeshStruct.getX(i), riggedMeshStruct.getY(i), riggedMeshStruct.getZ(i)),
                            i));

        for (int i = 0; i < vertexCount; i++) {

            int rank = position2Count.addTo(
                    CharacterMeshUtility.toPositionKey(
                            riggedMeshStruct.getX(i), riggedMeshStruct.getY(i), riggedMeshStruct.getZ(i)),
                    1);
            int twin = position2Vertex.get(
                    CharacterMeshUtility.toPositionKey(
                            -riggedMeshStruct.getX(i), riggedMeshStruct.getY(i), riggedMeshStruct.getZ(i)));

            for (int r = 0; r < rank && twin != EngineSetting.INDEX_NOT_FOUND; r++)
                twin = positionNext.getInt(twin);

            mirrorVertices.add(twin);
        }

        pairNearest(riggedMeshStruct, mirrorVertices);
        characterMeshDocumentInstance.markMirrorResolved();

        return mirrorVertices;
    }

    private void pairNearest(RiggedMeshStruct riggedMeshStruct, IntArrayList mirrorVertices) {

        float reach = CharacterEditorSetting.CHARACTER_MESH_MIRROR_REACH;
        float tolerance = CharacterEditorSetting.CHARACTER_MESH_CENTER_TOLERANCE;

        cell2Vertex.clear();
        cellNext.clear();
        cellNext.size(riggedMeshStruct.getVertexCount());

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            if (mirrorVertices.getInt(v) == EngineSetting.INDEX_NOT_FOUND && riggedMeshStruct.getX(v) < -tolerance)
                cellNext.set(
                        v,
                        cell2Vertex.put(
                                CharacterMeshUtility.toCellKey(
                                        riggedMeshStruct.getX(v), riggedMeshStruct.getY(v), riggedMeshStruct.getZ(v),
                                        reach),
                                v));

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {

            if (mirrorVertices.getInt(v) != EngineSetting.INDEX_NOT_FOUND || riggedMeshStruct.getX(v) <= tolerance)
                continue;

            int twin = findNearestUnpaired(
                    riggedMeshStruct, mirrorVertices, -riggedMeshStruct.getX(v), riggedMeshStruct.getY(v),
                    riggedMeshStruct.getZ(v), reach);

            if (twin == EngineSetting.INDEX_NOT_FOUND)
                continue;

            mirrorVertices.set(v, twin);
            mirrorVertices.set(twin, v);
        }

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            if (mirrorVertices.getInt(v) == EngineSetting.INDEX_NOT_FOUND
                    && Math.abs(riggedMeshStruct.getX(v)) <= tolerance)
                mirrorVertices.set(v, v);
    }

    private int findNearestUnpaired(
            RiggedMeshStruct riggedMeshStruct,
            IntArrayList mirrorVertices,
            float x,
            float y,
            float z,
            float reach) {

        int cellX = (int) Math.floor(x / reach);
        int cellY = (int) Math.floor(y / reach);
        int cellZ = (int) Math.floor(z / reach);
        float nearest = reach * reach;
        int found = EngineSetting.INDEX_NOT_FOUND;

        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++)
                for (int dz = -1; dz <= 1; dz++)
                    for (int v = cell2Vertex.get(CharacterMeshUtility.packCell(cellX + dx, cellY + dy, cellZ + dz));
                            v != EngineSetting.INDEX_NOT_FOUND;
                            v = cellNext.getInt(v)) {

                        if (mirrorVertices.getInt(v) != EngineSetting.INDEX_NOT_FOUND)
                            continue;

                        float ex = riggedMeshStruct.getX(v) - x;
                        float ey = riggedMeshStruct.getY(v) - y;
                        float ez = riggedMeshStruct.getZ(v) - z;
                        float distance = ex * ex + ey * ey + ez * ez;

                        if (distance <= nearest) {
                            nearest = distance;
                            found = v;
                        }
                    }

        return found;
    }

    // Measure \\

    int getSelectedCount(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        int count = 0;

        for (int i = 0; i < selection.size(); i++)
            if (selection.getBoolean(i))
                count++;

        return count;
    }

    boolean resolveCenter(CharacterMeshDocumentInstance characterMeshDocumentInstance, Vector3 center) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        float total = 0f;

        center.set(0f, 0f, 0f);

        for (int i = 0; i < selection.size(); i++) {

            float weight = characterMeshDocumentInstance.getSelectionWeight(i);

            if (weight <= 0f)
                continue;

            center.add(
                    riggedMeshStruct.getX(i) * weight, riggedMeshStruct.getY(i) * weight,
                    riggedMeshStruct.getZ(i) * weight);
            total += weight;
        }

        if (total <= 0f)
            return false;

        center.divide(total);

        return true;
    }

    boolean resolveBounds(CharacterMeshDocumentInstance characterMeshDocumentInstance, Vector3 min, Vector3 max) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        boolean found = false;

        for (int i = 0; i < selection.size(); i++) {

            if (!selection.getBoolean(i))
                continue;

            float x = riggedMeshStruct.getX(i);
            float y = riggedMeshStruct.getY(i);
            float z = riggedMeshStruct.getZ(i);

            if (!found) {
                min.set(x, y, z);
                max.set(x, y, z);
                found = true;
                continue;
            }

            min.set(Math.min(min.x, x), Math.min(min.y, y), Math.min(min.z, z));
            max.set(Math.max(max.x, x), Math.max(max.y, y), Math.max(max.z, z));
        }

        return found;
    }
}

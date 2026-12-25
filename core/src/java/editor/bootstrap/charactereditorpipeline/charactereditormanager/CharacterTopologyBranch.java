package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.util.PackedNormalUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterStampStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.ints.IntComparator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

class CharacterTopologyBranch extends BranchPackage {

    /*
     * The topology brush: more faces where it strokes, or fewer with the
     * stroke inverted, the mesh kept all quads either way, evened toward the
     * Detail size as Blender's dynamic topology evens its edges: a plain
     * stroke splits only the faces it covers that are larger than Detail by
     * half again, an inverted one merges only those smaller than three
     * quarters of it, so a stroke leaves faces near Detail alone and strokes
     * over an area settle it at that size instead of changing it on and on.
     * A stroke opens one undo step and gathers how far the brush covers each
     * vertex; once a frame the faces it covers are changed and the part
     * shown again.
     * Refining follows Schneiders' 3-refinement, as adaptive all-quad meshing
     * does: each covered face splits into nine on a lattice of thirds, and
     * every face beside one is split by the transition template its refined
     * edges call for (one edge, two meeting at a corner, two opposite), a
     * face left with three or four refined edges joining the refined set
     * until none is, so no edge is left with a hanging vertex. Reducing
     * follows quad-mesh simplification (Tarini et al.): the smallest covered
     * faces collapse across the diagonal that leaves the vertices about them
     * nearest four faces each (the shorter on a tie) into its middle, refused
     * where the collapse would pinch the surface, fold a face, or cross an
     * open edge or a UV seam, and a vertex left between just two faces that
     * share both its edges is dissolved with them. New vertices take their
     * position, weights, masks and shape-key deltas blended from the corners
     * they lie between, every face its UVs interpolated across its own
     * corners, its texture and its zone; a refined seam stays a seam. With
     * mirror on, the brush covers each vertex's twin as well. Faces made by a
     * stroke are not refined again by it, and the vertices a collapse leaves
     * unused go when the stroke ends. Reducing walks the faces about each
     * vertex through an adjacency made once a frame, never the whole mesh,
     * and the vertices locked on open edges and seams are found once a stroke
     * until a refine adds more.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterSculptBranch characterSculptBranch;
    private CharacterWeightBranch characterWeightBranch;
    private MeshManager meshManager;

    // Stroke
    private CharacterMeshDocumentInstance strokeCharacterMeshDocumentInstance;
    private FloatArrayList coverage;
    private BooleanArrayList freshFaces;
    private boolean pending;
    private boolean inverted;
    private boolean changed;
    private float detail;

    // Faces
    private BooleanArrayList faceFlags;
    private IntArrayList faceMasks;
    private LongOpenHashSet splitEdges;
    private Long2IntOpenHashMap edge2Point;

    // Lattice
    private int[] latticeVertices;
    private int[] corners;
    private float[] cornerUVs;
    private int[] cornerPins;

    // Blend
    private IntArrayList blendVertices;
    private FloatArrayList blendShares;
    private float[] maskScratch;

    // Reduce
    private IntArrayList candidates;
    private FloatArrayList faceAreas;
    private IntComparator areaOrder;
    private IntArrayList ringA;
    private IntArrayList ringB;
    private IntOpenHashSet linkVertices;
    private BooleanArrayList lockedVertices;
    private boolean lockedStale;
    private Long2IntOpenHashMap edgeCounts;

    // Adjacency
    private IntArrayList vertex2FirstEntry;
    private IntArrayList entryFaces;
    private IntArrayList entryNext;

    // Scratch
    private Vector3 merged;
    private Vector3 before;
    private Vector3 after;
    private Vector3 diagonalA;
    private Vector3 diagonalB;
    private Vector3[] quadCorners;

    // Internal \\

    @Override
    protected void create() {

        int lattice = CharacterEditorSetting.CHARACTER_TOPOLOGY_LATTICE + 1;

        // Stroke
        this.coverage = new FloatArrayList();
        this.freshFaces = new BooleanArrayList();

        // Faces
        this.faceFlags = new BooleanArrayList();
        this.faceMasks = new IntArrayList();
        this.splitEdges = new LongOpenHashSet();
        this.edge2Point = new Long2IntOpenHashMap();
        edge2Point.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        // Lattice
        this.latticeVertices = new int[lattice * lattice];
        this.corners = new int[RenderSetting.QUAD_VERTEX_COUNT];
        this.cornerUVs = new float[RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.VECTOR2_COMPONENT_COUNT];
        this.cornerPins = new int[RenderSetting.QUAD_VERTEX_COUNT];

        // Blend
        this.blendVertices = new IntArrayList();
        this.blendShares = new FloatArrayList();
        this.maskScratch = new float[GeometrySetting.RIGGED_MESH_MASK_CHANNELS.length];

        // Reduce
        this.candidates = new IntArrayList();
        this.faceAreas = new FloatArrayList();
        this.areaOrder = (first, second) -> Float.compare(faceAreas.getFloat(first), faceAreas.getFloat(second));
        this.ringA = new IntArrayList();
        this.ringB = new IntArrayList();
        this.linkVertices = new IntOpenHashSet();
        this.lockedVertices = new BooleanArrayList();
        this.edgeCounts = new Long2IntOpenHashMap();

        // Adjacency
        this.vertex2FirstEntry = new IntArrayList();
        this.entryFaces = new IntArrayList();
        this.entryNext = new IntArrayList();

        // Scratch
        this.merged = new Vector3();
        this.before = new Vector3();
        this.after = new Vector3();
        this.diagonalA = new Vector3();
        this.diagonalB = new Vector3();
        this.quadCorners = new Vector3[RenderSetting.QUAD_VERTEX_COUNT];

        for (int c = 0; c < quadCorners.length; c++)
            quadCorners[c] = new Vector3();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
        this.characterSculptBranch = get(CharacterSculptBranch.class);
        this.characterWeightBranch = get(CharacterWeightBranch.class);
        this.meshManager = get(MeshManager.class);
    }

    // Stroke \\

    void beginStroke(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (characterMeshDocumentInstance.isEditingShape()) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_TOPOLOGY_SHAPE);
            return;
        }

        this.strokeCharacterMeshDocumentInstance = characterMeshDocumentInstance;
        this.pending = false;
        this.changed = false;
        this.lockedStale = true;

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        coverage.clear();
        coverage.size(characterMeshDocumentInstance.getMesh().getVertexCount());
        freshFaces.clear();
        freshFaces.size(characterMeshDocumentInstance.getMesh().getFaceCount());
    }

    boolean isStroking() {
        return strokeCharacterMeshDocumentInstance != null;
    }

    void stroke(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            IntArrayList vertices,
            FloatArrayList strengths,
            CharacterStampStruct characterStampStruct) {

        if (characterMeshDocumentInstance != strokeCharacterMeshDocumentInstance)
            return;

        IntArrayList mirrors = characterEditorManager.isMirror()
                ? characterSelectionBranch.resolveMirror(characterMeshDocumentInstance)
                : null;

        coverage.size(characterMeshDocumentInstance.getMesh().getVertexCount());

        for (int i = 0; i < vertices.size(); i++) {

            int vertexIndex = vertices.getInt(i);
            float strength = strengths.getFloat(i);

            cover(vertexIndex, strength);

            if (mirrors != null && vertexIndex < mirrors.size())
                cover(mirrors.getInt(vertexIndex), strength);
        }

        this.inverted = characterStampStruct.isInverted();
        this.pending = true;
    }

    private void cover(int vertexIndex, float strength) {
        if (vertexIndex != EngineSetting.INDEX_NOT_FOUND && strength > coverage.getFloat(vertexIndex))
            coverage.set(vertexIndex, strength);
    }

    boolean apply() {

        if (!pending || strokeCharacterMeshDocumentInstance == null)
            return false;

        CharacterMeshDocumentInstance characterMeshDocumentInstance = strokeCharacterMeshDocumentInstance;
        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        this.pending = false;
        this.detail = characterEditorManager.getTopologyDetail();
        collectCovered(riggedMeshStruct);
        coverage.clear();
        coverage.size(riggedMeshStruct.getVertexCount());

        if (candidates.isEmpty())
            return false;

        boolean applied = inverted ? reduce(characterMeshDocumentInstance) : refine(characterMeshDocumentInstance);

        if (applied) {
            this.changed = true;
            characterMeshDocumentInstance.syncSelection();
        }

        return applied;
    }

    void endStroke(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (characterMeshDocumentInstance == strokeCharacterMeshDocumentInstance
                && characterMeshDocumentInstance.hasOpenStep()) {

            if (changed) {
                characterSculptBranch.removeOrphans(characterMeshDocumentInstance);
                characterMeshBranch.finishEdit(characterMeshDocumentInstance);
            } else
                characterHistoryBranch.cancel(characterMeshDocumentInstance);
        }

        this.strokeCharacterMeshDocumentInstance = null;
        this.pending = false;
        coverage.clear();
        freshFaces.clear();
    }

    private void collectCovered(RiggedMeshStruct riggedMeshStruct) {

        candidates.clear();
        freshFaces.size(riggedMeshStruct.getFaceCount());

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (freshFaces.getBoolean(f) || riggedMeshStruct.isTriangle(f))
                continue;

            float total = 0f;
            boolean whole = true;

            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT && whole; c++) {

                float covered = coverage.getFloat(riggedMeshStruct.getFaceVertex(f, c));

                whole = covered > 0f;
                total += covered;
            }

            if (whole
                    && total >= CharacterEditorSetting.CHARACTER_TOPOLOGY_FACE_COVERAGE
                            * RenderSetting.QUAD_VERTEX_COUNT
                    && isOffDetail(riggedMeshStruct, f))
                candidates.add(f);
        }
    }

    private boolean isOffDetail(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        resolveFaceNormal(
                riggedMeshStruct, faceIndex, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND, before);

        float size = (float) Math.sqrt(before.length());

        return inverted
                ? size < detail * CharacterEditorSetting.CHARACTER_TOPOLOGY_MERGE_BELOW
                : size > detail * CharacterEditorSetting.CHARACTER_TOPOLOGY_SPLIT_ABOVE;
    }

    // Refine \\

    private boolean refine(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int faceCount = riggedMeshStruct.getFaceCount();

        faceFlags.clear();
        faceFlags.size(faceCount);

        for (int i = 0; i < candidates.size(); i++)
            faceFlags.set(candidates.getInt(i), true);

        closeRefinement(riggedMeshStruct);

        if (touchesTriangle(riggedMeshStruct)) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_TRIANGLE);
            return false;
        }

        if (!meshManager.fitsRiggedMeshLimit(faceCount + countAddedFaces(faceCount))) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_MESH_LIMIT);
            return false;
        }

        cutEdges(riggedMeshStruct);

        for (int f = 0; f < faceCount; f++)
            if (faceMasks.getInt(f) != 0)
                layFace(riggedMeshStruct, f);

        this.lockedStale = true;

        return true;
    }

    private void closeRefinement(RiggedMeshStruct riggedMeshStruct) {

        int faceCount = riggedMeshStruct.getFaceCount();
        boolean grown = true;

        faceMasks.clear();
        faceMasks.size(faceCount);

        while (grown) {

            grown = false;
            collectSplitEdges(riggedMeshStruct);

            for (int f = 0; f < faceCount; f++) {

                int mask = resolveMask(riggedMeshStruct, f);

                faceMasks.set(f, mask);

                if (!faceFlags.getBoolean(f)
                        && Integer.bitCount(mask) > CharacterEditorSetting.CHARACTER_TOPOLOGY_GROW_SPLIT_EDGES) {
                    faceFlags.set(f, true);
                    grown = true;
                }
            }
        }
    }

    private boolean touchesTriangle(RiggedMeshStruct riggedMeshStruct) {

        for (int f = 0; f < faceMasks.size(); f++)
            if (faceMasks.getInt(f) != 0 && riggedMeshStruct.isTriangle(f))
                return true;

        return false;
    }

    private void collectSplitEdges(RiggedMeshStruct riggedMeshStruct) {

        splitEdges.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (faceFlags.getBoolean(f))
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                    splitEdges.add(RiggedMeshStruct.toEdgeKey(
                            riggedMeshStruct.getFaceVertex(f, c),
                            riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c))));
    }

    private int resolveMask(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        if (faceFlags.getBoolean(faceIndex))
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MASK_FULL;

        int mask = 0;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (splitEdges.contains(RiggedMeshStruct.toEdgeKey(
                    riggedMeshStruct.getFaceVertex(faceIndex, c),
                    riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, c)))))
                mask |= 1 << c;

        return mask;
    }

    private int countAddedFaces(int faceCount) {

        int added = 0;

        for (int f = 0; f < faceCount; f++) {

            int mask = faceMasks.getInt(f);

            if (mask != 0)
                added += resolveTemplate(
                        mask).length / (RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.VECTOR2_COMPONENT_COUNT)
                        - 1;
        }

        return added;
    }

    private void cutEdges(RiggedMeshStruct riggedMeshStruct) {

        edge2Point.clear();

        for (LongIterator iterator = splitEdges.iterator(); iterator.hasNext();) {

            long edgeKey = iterator.nextLong();
            int low = RiggedMeshStruct.getSeamVertex(edgeKey, 0);
            int high = RiggedMeshStruct.getSeamVertex(edgeKey, 1);
            int first = addBetween(riggedMeshStruct, low, high, 1f / CharacterEditorSetting.CHARACTER_TOPOLOGY_LATTICE);
            int second =
                    addBetween(riggedMeshStruct, high, low, 1f / CharacterEditorSetting.CHARACTER_TOPOLOGY_LATTICE);

            edge2Point.put(edgeKey, first);

            if (!riggedMeshStruct.isSeam(low, high))
                continue;

            riggedMeshStruct.setSeam(low, high, false);
            riggedMeshStruct.setSeam(low, first, true);
            riggedMeshStruct.setSeam(first, second, true);
            riggedMeshStruct.setSeam(second, high, true);
        }
    }

    int addBetween(RiggedMeshStruct riggedMeshStruct, int from, int to, float share) {

        blendVertices.clear();
        blendShares.clear();
        blendVertices.add(from);
        blendShares.add(1f - share);
        blendVertices.add(to);
        blendShares.add(share);

        int vertexIndex = riggedMeshStruct.addVertex(0f, 0f, 0f);

        blendVertex(riggedMeshStruct, vertexIndex);

        return vertexIndex;
    }

    int addAverage(RiggedMeshStruct riggedMeshStruct, IntArrayList vertices) {

        int vertexIndex = riggedMeshStruct.addVertex(0f, 0f, 0f);

        average(riggedMeshStruct, vertices, vertexIndex);

        return vertexIndex;
    }

    void average(RiggedMeshStruct riggedMeshStruct, IntArrayList vertices, int targetVertex) {

        blendVertices.clear();
        blendShares.clear();

        for (int i = 0; i < vertices.size(); i++) {
            blendVertices.add(vertices.getInt(i));
            blendShares.add(1f / vertices.size());
        }

        blendVertex(riggedMeshStruct, targetVertex);
    }

    private void layFace(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        int mask = faceMasks.getInt(faceIndex);
        int turn = resolveTurn(mask);
        int[] template = resolveTemplate(mask);
        int texture = riggedMeshStruct.getFaceTexture(faceIndex);
        int pins = riggedMeshStruct.getFacePins(faceIndex);

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

            int source = (c + turn) % RenderSetting.QUAD_VERTEX_COUNT;

            corners[c] = riggedMeshStruct.getFaceVertex(faceIndex, source);
            cornerUVs[c * EngineSetting.VECTOR2_COMPONENT_COUNT] = riggedMeshStruct.getFaceU(faceIndex, source);
            cornerUVs[c * EngineSetting.VECTOR2_COMPONENT_COUNT + 1] = riggedMeshStruct.getFaceV(faceIndex, source);
            cornerPins[c] = (pins >> source) & 1;
        }

        for (int i = 0; i < latticeVertices.length; i++)
            latticeVertices[i] = EngineSetting.INDEX_NOT_FOUND;

        int quadFloats = RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.VECTOR2_COMPONENT_COUNT;

        for (int q = 0; q < template.length / quadFloats; q++) {

            int target = q == 0 ? faceIndex : riggedMeshStruct.duplicateFace(faceIndex);

            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

                int x = template[q * quadFloats + c * EngineSetting.VECTOR2_COMPONENT_COUNT];
                int y = template[q * quadFloats + c * EngineSetting.VECTOR2_COMPONENT_COUNT + 1];

                riggedMeshStruct.setFaceVertex(target, c, resolveLatticeVertex(riggedMeshStruct, x, y));
                writeLatticeUV(riggedMeshStruct, target, c, x, y);
            }

            riggedMeshStruct.setFaceTexture(target, texture);
            riggedMeshStruct.setFacePins(target, resolveLatticePins(template, q));
            markFresh(target);
        }
    }

    private int resolveTurn(int mask) {

        for (int turn = 0; turn < RenderSetting.QUAD_VERTEX_COUNT; turn++)
            if (isTemplateMask(rotateMask(mask, turn)))
                return turn;

        return throwException("No topology template for refined edges " + Integer.toBinaryString(mask));
    }

    private int[] resolveTemplate(int mask) {

        int turned = rotateMask(mask, resolveTurn(mask));

        if (turned == CharacterEditorSetting.CHARACTER_TOPOLOGY_MASK_FULL)
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_TEMPLATE_FULL;

        if (turned == CharacterEditorSetting.CHARACTER_TOPOLOGY_MASK_SIDE)
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_TEMPLATE_SIDE;

        if (turned == CharacterEditorSetting.CHARACTER_TOPOLOGY_MASK_CORNER)
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_TEMPLATE_CORNER;

        return CharacterEditorSetting.CHARACTER_TOPOLOGY_TEMPLATE_STRIP;
    }

    private boolean isTemplateMask(int mask) {
        return mask == CharacterEditorSetting.CHARACTER_TOPOLOGY_MASK_FULL
                || mask == CharacterEditorSetting.CHARACTER_TOPOLOGY_MASK_SIDE
                || mask == CharacterEditorSetting.CHARACTER_TOPOLOGY_MASK_CORNER
                || mask == CharacterEditorSetting.CHARACTER_TOPOLOGY_MASK_STRIP;
    }

    private int rotateMask(int mask, int turn) {

        int rotated = 0;

        for (int e = 0; e < RenderSetting.QUAD_VERTEX_COUNT; e++)
            if ((mask & (1 << ((e + turn) % RenderSetting.QUAD_VERTEX_COUNT))) != 0)
                rotated |= 1 << e;

        return rotated;
    }

    private int resolveLatticeVertex(RiggedMeshStruct riggedMeshStruct, int x, int y) {

        int last = CharacterEditorSetting.CHARACTER_TOPOLOGY_LATTICE;
        int slot = y * (last + 1) + x;

        if (latticeVertices[slot] != EngineSetting.INDEX_NOT_FOUND)
            return latticeVertices[slot];

        int vertexIndex;

        if (y == 0)
            vertexIndex = x == 0 ? corners[0] : x == last ? corners[1] : findEdgePoint(corners[0], corners[1], x);
        else if (x == last)
            vertexIndex =
                    y == last
                            ? corners[GeometrySetting.QUAD_CORNER_THIRD]
                            : findEdgePoint(
                                    corners[GeometrySetting.QUAD_CORNER_SECOND],
                                    corners[GeometrySetting.QUAD_CORNER_THIRD], y);
        else if (y == last)
            vertexIndex =
                    x == 0
                            ? corners[GeometrySetting.QUAD_CORNER_FOURTH]
                            : findEdgePoint(
                                    corners[GeometrySetting.QUAD_CORNER_THIRD],
                                    corners[GeometrySetting.QUAD_CORNER_FOURTH], last - x);
        else if (x == 0)
            vertexIndex = findEdgePoint(
                    corners[GeometrySetting.QUAD_CORNER_FOURTH], corners[GeometrySetting.QUAD_CORNER_FIRST],
                    last - y);
        else
            vertexIndex = addWithin(riggedMeshStruct, (float) x / last, (float) y / last);

        latticeVertices[slot] = vertexIndex;

        return vertexIndex;
    }

    private int findEdgePoint(int from, int to, int thirds) {

        int first = edge2Point.get(RiggedMeshStruct.toEdgeKey(from, to));

        if (first == EngineSetting.INDEX_NOT_FOUND)
            throwException("Topology template reached an edge that was not refined");

        return first + (from < to ? thirds - 1 : CharacterEditorSetting.CHARACTER_TOPOLOGY_LATTICE - 1 - thirds);
    }

    private int addWithin(RiggedMeshStruct riggedMeshStruct, float s, float t) {

        blendVertices.clear();
        blendShares.clear();

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {
            blendVertices.add(corners[c]);
            blendShares.add(resolveBilinear(c, s, t));
        }

        int vertexIndex = riggedMeshStruct.addVertex(0f, 0f, 0f);

        blendVertex(riggedMeshStruct, vertexIndex);

        return vertexIndex;
    }

    private float resolveBilinear(int corner, float s, float t) {
        return switch (corner) {
            case GeometrySetting.QUAD_CORNER_FIRST -> (1f - s) * (1f - t);
            case GeometrySetting.QUAD_CORNER_SECOND -> s * (1f - t);
            case GeometrySetting.QUAD_CORNER_THIRD -> s * t;
            default -> (1f - s) * t;
        };
    }

    private void writeLatticeUV(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner, int x, int y) {

        float s = (float) x / CharacterEditorSetting.CHARACTER_TOPOLOGY_LATTICE;
        float t = (float) y / CharacterEditorSetting.CHARACTER_TOPOLOGY_LATTICE;
        float u = 0f;
        float v = 0f;

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

            float share = resolveBilinear(c, s, t);

            u += cornerUVs[c * EngineSetting.VECTOR2_COMPONENT_COUNT] * share;
            v += cornerUVs[c * EngineSetting.VECTOR2_COMPONENT_COUNT + 1] * share;
        }

        riggedMeshStruct.setFaceUV(faceIndex, corner, CharacterViewUtility.round(u), CharacterViewUtility.round(v));
    }

    private int resolveLatticePins(int[] template, int quad) {

        int last = CharacterEditorSetting.CHARACTER_TOPOLOGY_LATTICE;
        int quadFloats = RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.VECTOR2_COMPONENT_COUNT;
        int pins = 0;

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

            int x = template[quad * quadFloats + c * EngineSetting.VECTOR2_COMPONENT_COUNT];
            int y = template[quad * quadFloats + c * EngineSetting.VECTOR2_COMPONENT_COUNT + 1];
            int source =
                    x == 0
                            ? (
                                    y == 0
                                            ? GeometrySetting.QUAD_CORNER_FIRST
                                            : y == last
                                            ? GeometrySetting.QUAD_CORNER_FOURTH
                                            : EngineSetting.INDEX_NOT_FOUND)
                            : x == last
                            ? (
                                    y == 0
                                            ? GeometrySetting.QUAD_CORNER_SECOND
                                            : y == last
                                            ? GeometrySetting.QUAD_CORNER_THIRD
                                            : EngineSetting.INDEX_NOT_FOUND)
                            : EngineSetting.INDEX_NOT_FOUND;

            if (source != EngineSetting.INDEX_NOT_FOUND && cornerPins[source] != 0)
                pins |= 1 << c;
        }

        return pins;
    }

    private void markFresh(int faceIndex) {

        if (faceIndex >= freshFaces.size())
            freshFaces.size(faceIndex + 1);

        freshFaces.set(faceIndex, true);
    }

    // Reduce \\

    private boolean reduce(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        IntArrayList mirrors = characterEditorManager.isMirror()
                ? characterSelectionBranch.resolveMirror(characterMeshDocumentInstance)
                : null;
        int target = Math.min(
                CharacterEditorSetting.CHARACTER_TOPOLOGY_REDUCE_MAX,
                Math.max(1, Math.round(candidates.size() * CharacterEditorSetting.CHARACTER_TOPOLOGY_REDUCE_SHARE)));
        int collapsed = 0;

        faceFlags.clear();
        faceFlags.size(riggedMeshStruct.getFaceCount());
        resolveLockedVertices(riggedMeshStruct);
        buildAdjacency(riggedMeshStruct);
        resolveAreas(riggedMeshStruct);
        IntArrays.quickSort(candidates.elements(), 0, candidates.size(), areaOrder);

        for (int i = 0; i < candidates.size() && collapsed < target; i++) {

            int faceIndex = candidates.getInt(i);

            if (faceFlags.getBoolean(faceIndex))
                continue;

            int diagonal = resolveBestDiagonal(riggedMeshStruct, faceIndex);

            if (!collapseDiagonal(riggedMeshStruct, faceIndex, diagonal)) {

                diagonal = 1 - diagonal;

                if (!collapseDiagonal(riggedMeshStruct, faceIndex, diagonal))
                    continue;
            }

            collapsed++;

            if (mirrors != null)
                collapseTwin(riggedMeshStruct, mirrors, faceIndex, diagonal);
        }

        if (collapsed == 0)
            return false;

        removeFlaggedFaces(riggedMeshStruct);

        return true;
    }

    private void resolveLockedVertices(RiggedMeshStruct riggedMeshStruct) {

        if (!lockedStale && lockedVertices.size() == riggedMeshStruct.getVertexCount())
            return;

        this.lockedStale = false;
        lockedVertices.clear();
        lockedVertices.size(riggedMeshStruct.getVertexCount());
        edgeCounts.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                edgeCounts.addTo(RiggedMeshStruct.toEdgeKey(
                        riggedMeshStruct.getFaceVertex(f, c),
                        riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c))), 1);

        for (Long2IntOpenHashMap.Entry entry : edgeCounts.long2IntEntrySet())
            if (entry.getIntValue() == 1)
                lockEdge(entry.getLongKey());

        long[] seams = riggedMeshStruct.getSortedSeams();

        for (int i = 0; i < seams.length; i++)
            lockEdge(seams[i]);
    }

    private void lockEdge(long edgeKey) {

        lockedVertices.set(RiggedMeshStruct.getSeamVertex(edgeKey, 0), true);
        lockedVertices.set(RiggedMeshStruct.getSeamVertex(edgeKey, 1), true);
    }

    private void resolveAreas(RiggedMeshStruct riggedMeshStruct) {

        faceAreas.clear();
        faceAreas.size(riggedMeshStruct.getFaceCount());

        for (int i = 0; i < candidates.size(); i++) {

            int faceIndex = candidates.getInt(i);

            resolveFaceNormal(
                    riggedMeshStruct, faceIndex, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND, before);
            faceAreas.set(faceIndex, before.length());
        }
    }

    private int resolveBestDiagonal(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        int first = resolveValenceCost(riggedMeshStruct, faceIndex, 0);
        int second = resolveValenceCost(riggedMeshStruct, faceIndex, 1);

        if (first != second)
            return first < second ? 0 : 1;

        float firstDiagonal = resolveDistanceSquared(
                riggedMeshStruct,
                riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FIRST),
                riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD));
        float secondDiagonal = resolveDistanceSquared(
                riggedMeshStruct,
                riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_SECOND),
                riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH));

        return firstDiagonal <= secondDiagonal ? 0 : 1;
    }

    private int resolveValenceCost(RiggedMeshStruct riggedMeshStruct, int faceIndex, int diagonal) {

        int regular = RenderSetting.QUAD_VERTEX_COUNT;
        int merged =
                countFaces(riggedMeshStruct, riggedMeshStruct.getFaceVertex(faceIndex, diagonal))
                        + countFaces(
                                riggedMeshStruct,
                                riggedMeshStruct.getFaceVertex(
                                        faceIndex, diagonal + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP))
                        - CharacterEditorSetting.CHARACTER_TOPOLOGY_COLLAPSE_SHARED_FACES;

        return Math.abs(merged - regular)
                + resolveSideCost(
                        countFaces(riggedMeshStruct, riggedMeshStruct.getFaceVertex(faceIndex, diagonal + 1)) - 1)
                + resolveSideCost(
                        countFaces(
                                riggedMeshStruct,
                                riggedMeshStruct.getFaceVertex(
                                        faceIndex,
                                        (diagonal + CharacterEditorSetting.QUAD_PREVIOUS_CORNER_STEP)
                                                % RenderSetting.QUAD_VERTEX_COUNT))
                                - 1);
    }

    private int resolveSideCost(int faces) {
        return faces == CharacterEditorSetting.CHARACTER_TOPOLOGY_DOUBLET_FACES
                ? 0
                : Math.abs(faces - RenderSetting.QUAD_VERTEX_COUNT);
    }

    private int countFaces(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        collectRing(riggedMeshStruct, vertexIndex, EngineSetting.INDEX_NOT_FOUND, ringA);

        return ringA.size();
    }

    private float resolveDistanceSquared(RiggedMeshStruct riggedMeshStruct, int a, int b) {

        float dx = riggedMeshStruct.getX(a) - riggedMeshStruct.getX(b);
        float dy = riggedMeshStruct.getY(a) - riggedMeshStruct.getY(b);
        float dz = riggedMeshStruct.getZ(a) - riggedMeshStruct.getZ(b);

        return dx * dx + dy * dy + dz * dz;
    }

    private void collapseTwin(RiggedMeshStruct riggedMeshStruct, IntArrayList mirrors, int faceIndex, int diagonal) {

        int twinKeep = findTwin(mirrors, riggedMeshStruct.getFaceVertex(faceIndex, diagonal));
        int twinDrop = findTwin(
                mirrors,
                riggedMeshStruct.getFaceVertex(
                        faceIndex, diagonal + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP));

        if (twinKeep == EngineSetting.INDEX_NOT_FOUND || twinDrop == EngineSetting.INDEX_NOT_FOUND
                || riggedMeshStruct.usesVertex(faceIndex, twinKeep) || riggedMeshStruct.usesVertex(faceIndex, twinDrop))
            return;

        collectRing(riggedMeshStruct, twinKeep, EngineSetting.INDEX_NOT_FOUND, ringA);

        for (int i = 0; i < ringA.size(); i++) {

            int f = ringA.getInt(i);
            int corner = findCorner(riggedMeshStruct, f, twinKeep);

            if (riggedMeshStruct.getFaceVertex(
                    f, (corner + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT)
                    != twinDrop)
                continue;

            collapseDiagonal(riggedMeshStruct, f, corner);
            return;
        }
    }

    private int findTwin(IntArrayList mirrors, int vertexIndex) {
        return vertexIndex < mirrors.size() ? mirrors.getInt(vertexIndex) : EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean collapseDiagonal(RiggedMeshStruct riggedMeshStruct, int faceIndex, int keepCorner) {

        int keep = riggedMeshStruct.getFaceVertex(faceIndex, keepCorner);
        int drop = riggedMeshStruct.getFaceVertex(
                faceIndex,
                (keepCorner + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT);
        int sideA = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, keepCorner));
        int sideB = riggedMeshStruct.getFaceVertex(
                faceIndex,
                (keepCorner + CharacterEditorSetting.QUAD_PREVIOUS_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT);

        if (keep == drop || lockedVertices.getBoolean(keep) || lockedVertices.getBoolean(drop))
            return false;

        collectRing(riggedMeshStruct, keep, faceIndex, ringA);
        collectRing(riggedMeshStruct, drop, faceIndex, ringB);

        if (!isLinkClear(riggedMeshStruct, keep, drop, sideA, sideB))
            return false;

        merged.set(
                (riggedMeshStruct.getX(keep) + riggedMeshStruct.getX(drop)) * EngineSetting.HALF,
                (riggedMeshStruct.getY(keep) + riggedMeshStruct.getY(drop)) * EngineSetting.HALF,
                (riggedMeshStruct.getZ(keep) + riggedMeshStruct.getZ(drop)) * EngineSetting.HALF);

        if (folds(riggedMeshStruct, ringA, keep, drop) || folds(riggedMeshStruct, ringB, keep, drop))
            return false;

        shiftRingUVs(riggedMeshStruct, faceIndex, keep, drop);

        blendVertices.clear();
        blendShares.clear();
        blendVertices.add(keep);
        blendShares.add(EngineSetting.HALF);
        blendVertices.add(drop);
        blendShares.add(EngineSetting.HALF);
        blendVertex(riggedMeshStruct, keep);

        for (int i = 0; i < ringB.size(); i++) {
            replaceCorner(riggedMeshStruct, ringB.getInt(i), drop, keep);
            addEntry(keep, ringB.getInt(i));
        }

        faceFlags.set(faceIndex, true);
        dissolveDoublet(riggedMeshStruct, sideA);
        dissolveDoublet(riggedMeshStruct, sideB);

        return true;
    }

    private void collectRing(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int skippedFace, IntArrayList ring) {

        ring.clear();

        for (int e = vertex2FirstEntry.getInt(vertexIndex);
                e != EngineSetting.INDEX_NOT_FOUND;
                e = entryNext.getInt(e)) {

            int f = entryFaces.getInt(e);

            if (f != skippedFace && !faceFlags.getBoolean(f) && riggedMeshStruct.usesVertex(f, vertexIndex)
                    && !ring.contains(f))
                ring.add(f);
        }

        IntArrays.quickSort(ring.elements(), 0, ring.size());
    }

    private void buildAdjacency(RiggedMeshStruct riggedMeshStruct) {

        vertex2FirstEntry.clear();
        vertex2FirstEntry.size(riggedMeshStruct.getVertexCount());
        entryFaces.clear();
        entryNext.clear();

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            vertex2FirstEntry.set(v, EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                addEntry(riggedMeshStruct.getFaceVertex(f, c), f);
    }

    private void addEntry(int vertexIndex, int faceIndex) {

        entryNext.add(vertex2FirstEntry.getInt(vertexIndex));
        entryFaces.add(faceIndex);
        vertex2FirstEntry.set(vertexIndex, entryFaces.size() - 1);
    }

    private boolean isLinkClear(RiggedMeshStruct riggedMeshStruct, int keep, int drop, int sideA, int sideB) {

        linkVertices.clear();

        for (int i = 0; i < ringA.size(); i++) {

            int faceIndex = ringA.getInt(i);

            if (riggedMeshStruct.usesVertex(faceIndex, drop))
                return false;

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
                linkVertices.add(riggedMeshStruct.getFaceVertex(faceIndex, c));
        }

        for (int i = 0; i < ringB.size(); i++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(ringB.getInt(i)); c++) {

                int vertexIndex = riggedMeshStruct.getFaceVertex(ringB.getInt(i), c);

                if (vertexIndex != drop && vertexIndex != sideA && vertexIndex != sideB
                        && vertexIndex != keep && linkVertices.contains(vertexIndex))
                    return false;
            }

        return true;
    }

    private boolean folds(RiggedMeshStruct riggedMeshStruct, IntArrayList ring, int keep, int drop) {

        for (int i = 0; i < ring.size(); i++) {

            int faceIndex = ring.getInt(i);

            resolveFaceNormal(
                    riggedMeshStruct, faceIndex, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND, before);
            resolveFaceNormal(riggedMeshStruct, faceIndex, keep, drop, after);

            if (isFolded(before, after))
                return true;
        }

        return false;
    }

    private boolean isFolded(Vector3 original, Vector3 changed) {

        float originalLength = original.length();
        float changedLength = changed.length();

        return changedLength <= 0f
                || changedLength < originalLength * CharacterEditorSetting.CHARACTER_TOPOLOGY_AREA_SHARE_MIN
                || original.dot(changed)
                        <= CharacterEditorSetting.CHARACTER_TOPOLOGY_FLIP_COSINE * originalLength * changedLength;
    }

    private void resolveFaceNormal(RiggedMeshStruct riggedMeshStruct, int faceIndex, int keep, int drop, Vector3 out) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            resolveCorner(riggedMeshStruct, riggedMeshStruct.getFaceVertex(faceIndex, c), keep, drop, quadCorners[c]);

        resolveQuadNormal(out);
    }

    private void resolveCorner(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int keep, int drop, Vector3 out) {
        if (vertexIndex == keep || vertexIndex == drop)
            out.set(merged);
        else
            out.set(
                    riggedMeshStruct.getX(vertexIndex), riggedMeshStruct.getY(vertexIndex),
                    riggedMeshStruct.getZ(vertexIndex));
    }

    private void resolveQuadNormal(Vector3 out) {

        diagonalA.set(quadCorners[GeometrySetting.QUAD_CORNER_THIRD])
                .subtract(quadCorners[GeometrySetting.QUAD_CORNER_FIRST]);
        diagonalB.set(quadCorners[GeometrySetting.QUAD_CORNER_FOURTH])
                .subtract(quadCorners[GeometrySetting.QUAD_CORNER_SECOND]);

        out.set(
                diagonalA.y * diagonalB.z - diagonalA.z * diagonalB.y,
                diagonalA.z * diagonalB.x - diagonalA.x * diagonalB.z,
                diagonalA.x * diagonalB.y - diagonalA.y * diagonalB.x).multiply(EngineSetting.HALF);
    }

    private void shiftRingUVs(RiggedMeshStruct riggedMeshStruct, int faceIndex, int keep, int drop) {

        int keepCorner = findCorner(riggedMeshStruct, faceIndex, keep);
        int dropCorner = findCorner(riggedMeshStruct, faceIndex, drop);
        float du = (
                riggedMeshStruct.getFaceU(faceIndex, dropCorner)
                        - riggedMeshStruct.getFaceU(faceIndex, keepCorner)) * EngineSetting.HALF;
        float dv = (
                riggedMeshStruct.getFaceV(faceIndex, dropCorner)
                        - riggedMeshStruct.getFaceV(faceIndex, keepCorner)) * EngineSetting.HALF;

        shiftCornerUVs(riggedMeshStruct, ringA, keep, du, dv);
        shiftCornerUVs(riggedMeshStruct, ringB, drop, -du, -dv);
    }

    private void shiftCornerUVs(
            RiggedMeshStruct riggedMeshStruct,
            IntArrayList ring,
            int vertexIndex,
            float du,
            float dv) {
        for (int i = 0; i < ring.size(); i++) {

            int faceIndex = ring.getInt(i);

            if (!riggedMeshStruct.hasAuthoredUVs(faceIndex))
                continue;

            int corner = findCorner(riggedMeshStruct, faceIndex, vertexIndex);

            riggedMeshStruct.setFaceUV(
                    faceIndex,
                    corner,
                    CharacterViewUtility.round(riggedMeshStruct.getFaceU(faceIndex, corner) + du),
                    CharacterViewUtility.round(riggedMeshStruct.getFaceV(faceIndex, corner) + dv));
        }
    }

    private int findCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (riggedMeshStruct.getFaceVertex(faceIndex, c) == vertexIndex)
                return c;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void replaceCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int from, int to) {

        int corner = findCorner(riggedMeshStruct, faceIndex, from);

        if (corner != EngineSetting.INDEX_NOT_FOUND)
            riggedMeshStruct.setFaceVertex(faceIndex, corner, to);
    }

    private void dissolveDoublet(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        if (lockedVertices.getBoolean(vertexIndex))
            return;

        collectRing(riggedMeshStruct, vertexIndex, EngineSetting.INDEX_NOT_FOUND, ringA);

        if (ringA.size() != CharacterEditorSetting.CHARACTER_TOPOLOGY_DOUBLET_FACES)
            return;

        int first = ringA.getInt(0);
        int second = ringA.getInt(1);
        int at = findCorner(riggedMeshStruct, first, vertexIndex);
        int next = riggedMeshStruct.getFaceVertex(first, riggedMeshStruct.getNextCorner(first, at));
        int far = riggedMeshStruct.getFaceVertex(
                first,
                (at + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT);
        int previous = riggedMeshStruct.getFaceVertex(
                first,
                (at + CharacterEditorSetting.QUAD_PREVIOUS_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT);
        int otherAt = findCorner(riggedMeshStruct, second, vertexIndex);

        if (riggedMeshStruct.getFaceVertex(second, riggedMeshStruct.getNextCorner(second, otherAt)) != previous
                || riggedMeshStruct.getFaceVertex(
                        second,
                        (otherAt + CharacterEditorSetting.QUAD_PREVIOUS_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT)
                        != next)
            return;

        int opposite = (otherAt + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT;
        int oppositeVertex = riggedMeshStruct.getFaceVertex(second, opposite);

        if (foldsJoin(riggedMeshStruct, first, second, next, far, previous, oppositeVertex))
            return;

        float oppositeU = riggedMeshStruct.getFaceU(second, opposite);
        float oppositeV = riggedMeshStruct.getFaceV(second, opposite);

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(first); c++) {

            int source = (at + 1 + c) % RenderSetting.QUAD_VERTEX_COUNT;

            cornerUVs[c * EngineSetting.VECTOR2_COMPONENT_COUNT] = riggedMeshStruct.getFaceU(first, source);
            cornerUVs[c * EngineSetting.VECTOR2_COMPONENT_COUNT + 1] = riggedMeshStruct.getFaceV(first, source);
        }

        riggedMeshStruct.setFaceVertex(first, 0, next);
        riggedMeshStruct.setFaceVertex(first, 1, far);
        riggedMeshStruct.setFaceVertex(first, GeometrySetting.QUAD_CORNER_THIRD, previous);
        riggedMeshStruct.setFaceVertex(first, GeometrySetting.QUAD_CORNER_FOURTH, oppositeVertex);
        addEntry(oppositeVertex, first);

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT - 1; c++)
            riggedMeshStruct.setFaceUV(
                    first, c, cornerUVs[c * EngineSetting.VECTOR2_COMPONENT_COUNT],
                    cornerUVs[c * EngineSetting.VECTOR2_COMPONENT_COUNT + 1]);

        riggedMeshStruct.setFaceUV(first, RenderSetting.QUAD_VERTEX_COUNT - 1, oppositeU, oppositeV);
        riggedMeshStruct.setFacePins(first, 0);
        faceFlags.set(second, true);
    }

    private boolean foldsJoin(
            RiggedMeshStruct riggedMeshStruct,
            int first,
            int second,
            int a,
            int b,
            int c,
            int d) {

        resolveFaceNormal(
                riggedMeshStruct, first, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND, before);
        resolveFaceNormal(
                riggedMeshStruct, second, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND, after);
        before.add(after);
        resolveCorner(
                riggedMeshStruct, a, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND, quadCorners[0]);
        resolveCorner(
                riggedMeshStruct, b, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND, quadCorners[1]);
        resolveCorner(
                riggedMeshStruct, c, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                quadCorners[GeometrySetting.QUAD_CORNER_THIRD]);
        resolveCorner(
                riggedMeshStruct, d, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                quadCorners[GeometrySetting.QUAD_CORNER_FOURTH]);
        resolveQuadNormal(after);

        return isFolded(before, after);
    }

    private void removeFlaggedFaces(RiggedMeshStruct riggedMeshStruct) {

        int kept = 0;

        freshFaces.size(faceFlags.size());

        for (int f = 0; f < faceFlags.size(); f++)
            if (!faceFlags.getBoolean(f))
                freshFaces.set(kept++, freshFaces.getBoolean(f));

        freshFaces.size(kept);
        riggedMeshStruct.removeFaces(faceFlags);
    }

    // Blend \\

    private void blendVertex(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        double x = 0.0;
        double y = 0.0;
        double z = 0.0;

        for (int ch = 0; ch < maskScratch.length; ch++)
            maskScratch[ch] = 0f;

        for (int i = 0; i < blendVertices.size(); i++) {

            int source = blendVertices.getInt(i);
            float share = blendShares.getFloat(i);

            x += (double) riggedMeshStruct.getX(source) * share;
            y += (double) riggedMeshStruct.getY(source) * share;
            z += (double) riggedMeshStruct.getZ(source) * share;

            for (int ch = 0; ch < maskScratch.length; ch++)
                maskScratch[ch] += riggedMeshStruct.getMask(source, ch) * share;
        }

        blendNormal(riggedMeshStruct, vertexIndex);
        blendMorphs(riggedMeshStruct, vertexIndex);
        characterWeightBranch.blend(riggedMeshStruct, blendVertices, blendShares, vertexIndex);
        CharacterMeshUtility.setRoundedPosition(riggedMeshStruct, vertexIndex, (float) x, (float) y, (float) z);

        for (int ch = 0; ch < maskScratch.length; ch++)
            riggedMeshStruct.setMask(vertexIndex, ch, maskScratch[ch]);
    }

    private void blendNormal(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        float x = 0f;
        float y = 0f;
        float z = 0f;
        boolean authored = riggedMeshStruct.hasNormals();

        for (int i = 0; i < blendVertices.size() && authored; i++) {

            int normal = riggedMeshStruct.getNormal(blendVertices.getInt(i));
            float share = blendShares.getFloat(i);

            x += PackedNormalUtility.getAxis(normal, EngineSetting.AXIS_X) * share;
            y += PackedNormalUtility.getAxis(normal, EngineSetting.AXIS_Y) * share;
            z += PackedNormalUtility.getAxis(normal, EngineSetting.AXIS_Z) * share;
            authored = normal != 0;
        }

        riggedMeshStruct.setNormal(vertexIndex, authored ? PackedNormalUtility.pack(x, y, z) : 0);
    }

    private void blendMorphs(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {
        for (int m = 0; m < riggedMeshStruct.getMorphCount(); m++) {

            float dx = 0f;
            float dy = 0f;
            float dz = 0f;
            boolean carried = false;

            for (int i = 0; i < blendVertices.size(); i++) {

                int entry = riggedMeshStruct.findMorphEntry(m, blendVertices.getInt(i));

                if (entry == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                float share = blendShares.getFloat(i);

                dx += riggedMeshStruct.getMorphDelta(m, entry, 0) * share;
                dy += riggedMeshStruct.getMorphDelta(m, entry, 1) * share;
                dz += riggedMeshStruct.getMorphDelta(m, entry, EngineSetting.AXIS_Z) * share;
                carried = true;
            }

            if (carried || riggedMeshStruct.findMorphEntry(m, vertexIndex) != EngineSetting.INDEX_NOT_FOUND)
                riggedMeshStruct.setMorphDelta(m, vertexIndex, dx, dy, dz);
        }
    }
}

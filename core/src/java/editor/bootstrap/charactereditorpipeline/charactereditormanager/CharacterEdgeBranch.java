package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSelection;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

class CharacterEdgeBranch extends BranchPackage {

    /*
     * The Topology tab's edge tools and clean-up, the retopology toolset of
     * Blender's and Maya's modelling kits over the editor's quads (a triangle
     * is a quad with its last corner doubled). Flip Edge is Maya's Spin Edge
     * (Blender's Rotate Edge): the two faces beside the edge clicked are one
     * polygon, and the edge between them turns one corner round it either
     * way, so a "/" becomes a "\" and two quads stay two quads. Loop Cut is
     * Blender's Loop Cut and Maya's Insert Edge Loop: the ring of quads
     * across the edge clicked, walked through each quad's opposite edge
     * until it closes, meets an open edge or a triangle, is cut across every
     * edge it crosses, once at the share slid to or several times evenly,
     * the rungs it would cut handed out beforehand for a preview. Dissolve Loop is Maya's Delete Edge
     * Loop: the edge loop through the edge clicked, walked straight on
     * through every vertex four faces meet at, is taken away and its
     * vertices with it, the faces either side joined in pairs, so the mesh
     * stays all quads; a loop must close or run to open edges, since a pole
     * would leave a face of more than four corners. Each honours Mirror,
     * making the same edit to the twin edge across the body wound the other
     * way. Clean-up merges vertices standing within the merge distance,
     * turns faces over, deletes faces with no area or fewer than three
     * corners, and selects what breaks a quad flow: poles (inner vertices
     * not four faces meet at), triangles and non-manifold edges (open, or
     * shared by more than two faces). New vertices blend position, weights,
     * masks and shape-key deltas from the ends of the edge they cut; faces
     * keep their texture and zone and carry their UVs; a cut seam stays a
     * seam, and a seam edge is never flipped or dissolved, since its faces
     * lie in different islands. Every edit is one undo step. The faces about
     * each edge are found once an edit, never per face.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterSculptBranch characterSculptBranch;
    private CharacterTopologyBranch characterTopologyBranch;

    // Adjacency
    private Long2IntOpenHashMap edgeCounts;
    private Long2LongOpenHashMap edgeFaces;
    private IntArrayList vertexFaceCounts;
    private BooleanArrayList boundaryVertices;

    // Polygon
    private IntArrayList cycleA;
    private IntArrayList cycleB;
    private IntArrayList cornersA;
    private IntArrayList cornersB;
    private IntArrayList polygon;
    private IntArrayList polygonFaces;
    private IntArrayList polygonCorners;

    // Flip
    private int flipFaceA;
    private int flipFaceB;
    private int flipFrom;
    private int flipTo;

    // Ring and Loop
    private IntArrayList ringFaces;
    private IntArrayList ringCorners;
    private IntOpenHashSet ringFaceSet;
    private int ringFloor;
    private boolean ringOverlap;
    private Long2IntOpenHashMap edge2Middle;
    private Long2IntOpenHashMap edge2Left;
    private IntArrayList ringRungs;
    private float cutShare;
    private int cutCount;
    private LongArrayList loopEdges;
    private LongOpenHashSet loopEdgeSet;
    private IntOpenHashSet loopFaceSet;
    private int loopFloor;

    // Merge
    private Long2IntOpenHashMap cell2Vertex;
    private IntArrayList cellNext;
    private IntArrayList vertexRemap;

    // Stats
    private CharacterMeshDocumentInstance statsCharacterMeshDocumentInstance;
    private int statsRevision;
    private int statsQuads;
    private int statsTriangles;
    private int statsPoles;

    // Scratch
    private BooleanArrayList faceFlags;
    private IntArrayList vertexList;
    private FloatArrayList cornerUVs;
    private int[] quadScratch;
    private float[] quadUVScratch;
    private Vector3 normal;

    // Internal \\

    @Override
    protected void create() {

        // Adjacency
        this.edgeCounts = new Long2IntOpenHashMap();
        this.edgeFaces = new Long2LongOpenHashMap();
        this.vertexFaceCounts = new IntArrayList();
        this.boundaryVertices = new BooleanArrayList();

        // Polygon
        this.cycleA = new IntArrayList();
        this.cycleB = new IntArrayList();
        this.cornersA = new IntArrayList();
        this.cornersB = new IntArrayList();
        this.polygon = new IntArrayList();
        this.polygonFaces = new IntArrayList();
        this.polygonCorners = new IntArrayList();

        // Ring and Loop
        this.ringFaces = new IntArrayList();
        this.ringCorners = new IntArrayList();
        this.ringFaceSet = new IntOpenHashSet();
        this.edge2Middle = new Long2IntOpenHashMap();
        edge2Middle.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.edge2Left = new Long2IntOpenHashMap();
        edge2Left.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.ringRungs = new IntArrayList();
        this.loopEdges = new LongArrayList();
        this.loopEdgeSet = new LongOpenHashSet();
        this.loopFaceSet = new IntOpenHashSet();

        // Merge
        this.cell2Vertex = new Long2IntOpenHashMap();
        cell2Vertex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.cellNext = new IntArrayList();
        this.vertexRemap = new IntArrayList();

        // Stats
        this.statsRevision = EngineSetting.INDEX_NOT_FOUND;

        // Scratch
        this.faceFlags = new BooleanArrayList();
        this.vertexList = new IntArrayList();
        this.cornerUVs = new FloatArrayList();
        this.quadScratch = new int[RenderSetting.QUAD_VERTEX_COUNT];
        this.quadUVScratch = new float[RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.VECTOR2_COMPONENT_COUNT];
        this.normal = new Vector3();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
        this.characterSculptBranch = get(CharacterSculptBranch.class);
        this.characterTopologyBranch = get(CharacterTopologyBranch.class);
    }

    // Flip Edge \\

    void flip(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int faceIndex,
            int corner,
            boolean backward) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int a = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, corner));

        buildEdgeFaces(riggedMeshStruct);

        String refusal = checkFlip(riggedMeshStruct, a, b, backward);

        if (refusal != null) {
            characterEditorManager.setStatusMessage(refusal);
            return;
        }

        int faceA = flipFaceA;
        int faceB = flipFaceB;
        int twinA = EngineSetting.INDEX_NOT_FOUND;
        int twinB = EngineSetting.INDEX_NOT_FOUND;
        IntArrayList mirrors = characterEditorManager.getMirrorVertices();

        if (mirrors != null && a < mirrors.size() && b < mirrors.size()) {
            twinA = mirrors.getInt(b);
            twinB = mirrors.getInt(a);
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        layFlip(riggedMeshStruct);

        if (isSeparateEdge(a, b, twinA, twinB, faceA, faceB)) {

            buildEdgeFaces(riggedMeshStruct);

            if (checkFlip(riggedMeshStruct, twinA, twinB, !backward) == null)
                layFlip(riggedMeshStruct);
        }

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_FLIPPED);
    }

    private boolean isSeparateEdge(int a, int b, int twinA, int twinB, int faceA, int faceB) {

        if (twinA == EngineSetting.INDEX_NOT_FOUND || twinB == EngineSetting.INDEX_NOT_FOUND || twinA == twinB)
            return false;

        if (RiggedMeshStruct.toEdgeKey(a, b) == RiggedMeshStruct.toEdgeKey(twinA, twinB))
            return false;

        long key = RiggedMeshStruct.toEdgeKey(twinA, twinB);

        if (edgeCounts.get(key) != CharacterEditorSetting.MANIFOLD_EDGE_FACE_COUNT)
            return false;

        long packed = edgeFaces.get(key);
        int first = unpackFirst(packed);
        int second = unpackSecond(packed);

        return first != faceA && first != faceB && second != faceA && second != faceB;
    }

    private String checkFlip(RiggedMeshStruct riggedMeshStruct, int a, int b, boolean backward) {

        long key = RiggedMeshStruct.toEdgeKey(a, b);

        if (a == b || edgeCounts.get(key) != CharacterEditorSetting.MANIFOLD_EDGE_FACE_COUNT)
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_OPEN_EDGE;

        if (riggedMeshStruct.isSeam(a, b))
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_SEAM;

        int faceA = findWindingFace(riggedMeshStruct, key, a, b);
        int faceB = findWindingFace(riggedMeshStruct, key, b, a);

        if (faceA == EngineSetting.INDEX_NOT_FOUND || faceB == EngineSetting.INDEX_NOT_FOUND)
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_WINDING;

        collectCycle(riggedMeshStruct, faceA, cycleA, cornersA);
        collectCycle(riggedMeshStruct, faceB, cycleB, cornersB);
        rotateTo(cycleA, cornersA, a);
        rotateTo(cycleB, cornersB, b);

        polygon.clear();
        polygonFaces.clear();
        polygonCorners.clear();
        addPolygonCorner(a, faceA, cornersA.getInt(0));

        for (int i = CharacterEditorSetting.CHARACTER_TOPOLOGY_SHARED_EDGE_CORNERS; i < cycleB.size(); i++)
            addPolygonCorner(cycleB.getInt(i), faceB, cornersB.getInt(i));

        addPolygonCorner(b, faceA, cornersA.getInt(1));

        for (int i = CharacterEditorSetting.CHARACTER_TOPOLOGY_SHARED_EDGE_CORNERS; i < cycleA.size(); i++)
            addPolygonCorner(cycleA.getInt(i), faceA, cornersA.getInt(i));

        int count = polygon.size();
        int shift = backward ? -1 : 1;
        int from = Math.floorMod(shift, count);
        int to = Math.floorMod(cycleB.size() - 1 + shift, count);
        int fromVertex = polygon.getInt(from);
        int toVertex = polygon.getInt(to);

        if (fromVertex == toVertex || edgeCounts.containsKey(RiggedMeshStruct.toEdgeKey(fromVertex, toVertex)))
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_JOINED;

        this.flipFaceA = faceA;
        this.flipFaceB = faceB;
        this.flipFrom = from;
        this.flipTo = to;

        return null;
    }

    private void addPolygonCorner(int vertexIndex, int faceIndex, int corner) {

        polygon.add(vertexIndex);
        polygonFaces.add(faceIndex);
        polygonCorners.add(corner);
    }

    private void layFlip(RiggedMeshStruct riggedMeshStruct) {

        boolean authored = riggedMeshStruct.hasAuthoredUVs(flipFaceA) || riggedMeshStruct.hasAuthoredUVs(flipFaceB);

        layPolygonFace(riggedMeshStruct, flipFaceA, flipFrom, flipTo, authored);
        layPolygonFace(riggedMeshStruct, flipFaceB, flipTo, flipFrom, authored);
    }

    private void layPolygonFace(RiggedMeshStruct riggedMeshStruct, int faceIndex, int from, int to, boolean authored) {

        int count = polygon.size();
        int corners = Math.floorMod(to - from, count) + 1;

        vertexList.clear();
        cornerUVs.clear();

        for (int i = 0; i < corners; i++) {

            int place = (from + i) % count;
            int sourceFace = polygonFaces.getInt(place);
            int sourceCorner = polygonCorners.getInt(place);

            vertexList.add(polygon.getInt(place));
            cornerUVs.add(riggedMeshStruct.getFaceU(sourceFace, sourceCorner));
            cornerUVs.add(riggedMeshStruct.getFaceV(sourceFace, sourceCorner));
        }

        writeFace(riggedMeshStruct, faceIndex, vertexList, cornerUVs, authored);
    }

    // Loop Cut \\

    boolean resolveCut(CharacterMeshDocumentInstance characterMeshDocumentInstance, int faceIndex, int corner) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        ringRungs.clear();

        if (countDistinct(riggedMeshStruct, faceIndex) != RenderSetting.QUAD_VERTEX_COUNT)
            return false;

        buildEdgeFaces(riggedMeshStruct);
        ringFaces.clear();
        ringCorners.clear();
        ringFaceSet.clear();
        edge2Left.clear();
        this.ringFloor = 0;
        layRung(riggedMeshStruct.getFaceVertex(faceIndex, corner),
                riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, corner)));
        collectRing(riggedMeshStruct, faceIndex, corner);
        addTwinRing(riggedMeshStruct, faceIndex, corner);

        for (int i = 0; i < ringFaces.size(); i++)
            addRungs(riggedMeshStruct, ringFaces.getInt(i), ringCorners.getInt(i));

        return true;
    }

    private void layRung(int left, int right) {
        edge2Left.put(RiggedMeshStruct.toEdgeKey(left, right), left);
    }

    private void addRungs(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {

        int first = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int second = riggedMeshStruct.getFaceVertex(
                faceIndex, (corner + GeometrySetting.QUAD_CORNER_SECOND) % RenderSetting.QUAD_VERTEX_COUNT);
        int third = riggedMeshStruct.getFaceVertex(
                faceIndex, (corner + GeometrySetting.QUAD_CORNER_THIRD) % RenderSetting.QUAD_VERTEX_COUNT);
        int fourth = riggedMeshStruct.getFaceVertex(
                faceIndex, (corner + GeometrySetting.QUAD_CORNER_FOURTH) % RenderSetting.QUAD_VERTEX_COUNT);
        int nearLeft = edge2Left.get(RiggedMeshStruct.toEdgeKey(first, second));
        int farLeft = edge2Left.get(RiggedMeshStruct.toEdgeKey(third, fourth));
        boolean straight =
                nearLeft != EngineSetting.INDEX_NOT_FOUND ? nearLeft == first : farLeft == fourth;

        if (nearLeft == EngineSetting.INDEX_NOT_FOUND)
            layRung(straight ? first : second, straight ? second : first);

        if (farLeft == EngineSetting.INDEX_NOT_FOUND)
            layRung(straight ? fourth : third, straight ? third : fourth);

        ringRungs.add(straight ? first : second);
        ringRungs.add(straight ? second : first);
        ringRungs.add(straight ? fourth : third);
        ringRungs.add(straight ? third : fourth);
    }

    IntArrayList getRingRungs() {
        return ringRungs;
    }

    void cutLoop(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int faceIndex,
            int corner,
            float share,
            int cuts) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (!resolveCut(characterMeshDocumentInstance, faceIndex, corner)) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_RING_TRIANGLE);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        edge2Middle.clear();
        vertexList.clear();
        this.cutShare = share;
        this.cutCount = cuts;

        int faceCount = ringFaces.size();

        for (int i = 0; i < faceCount; i++)
            cutRingFace(riggedMeshStruct, ringFaces.getInt(i), ringCorners.getInt(i));

        characterMeshDocumentInstance.syncSelection();
        characterSelectionBranch.select(characterMeshDocumentInstance, vertexList, CharacterEditorSelection.REPLACE);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(faceCount + CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_CUT);
    }

    void selectRing(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int faceIndex,
            int corner,
            CharacterEditorSelection selection) {
        if (resolveCut(characterMeshDocumentInstance, faceIndex, corner))
            characterSelectionBranch.select(characterMeshDocumentInstance, ringRungs, selection);
    }

    private void addTwinRing(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {

        IntArrayList mirrors = characterEditorManager.getMirrorVertices();

        if (mirrors == null)
            return;

        int a = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, corner));

        if (a >= mirrors.size() || b >= mirrors.size())
            return;

        int twinA = mirrors.getInt(a);
        int twinB = mirrors.getInt(b);

        if (twinA == EngineSetting.INDEX_NOT_FOUND || twinB == EngineSetting.INDEX_NOT_FOUND || twinA == twinB)
            return;

        long key = RiggedMeshStruct.toEdgeKey(twinA, twinB);

        if (!edgeCounts.containsKey(key))
            return;

        int twinFace = unpackFirst(edgeFaces.get(key));
        int twinCorner = findEdgeCorner(riggedMeshStruct, twinFace, twinA, twinB);

        if (ringFaceSet.contains(twinFace) || twinCorner == EngineSetting.INDEX_NOT_FOUND
                || countDistinct(riggedMeshStruct, twinFace) != RenderSetting.QUAD_VERTEX_COUNT)
            return;

        layRung(twinA, twinB);

        int kept = ringFaces.size();

        this.ringFloor = kept;
        this.ringOverlap = false;
        collectRing(riggedMeshStruct, twinFace, twinCorner);

        if (!ringOverlap)
            return;

        ringFaces.size(kept);
        ringCorners.size(kept);
    }

    private void collectRing(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {

        addRingFace(faceIndex, corner);
        walkRing(
                riggedMeshStruct, faceIndex,
                (corner + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT);
        walkRing(riggedMeshStruct, faceIndex, corner);
    }

    private void walkRing(RiggedMeshStruct riggedMeshStruct, int faceIndex, int exitCorner) {

        int face = faceIndex;
        int exit = exitCorner;

        while (true) {

            int x = riggedMeshStruct.getFaceVertex(face, exit);
            int y = riggedMeshStruct.getFaceVertex(face, riggedMeshStruct.getNextCorner(face, exit));
            int next = findOtherFace(RiggedMeshStruct.toEdgeKey(x, y), face);

            if (next != EngineSetting.INDEX_NOT_FOUND && ringFaceSet.contains(next)) {
                this.ringOverlap |= ringFaces.indexOf(next) < ringFloor;
                return;
            }

            if (next == EngineSetting.INDEX_NOT_FOUND
                    || countDistinct(riggedMeshStruct, next) != RenderSetting.QUAD_VERTEX_COUNT)
                return;

            int entry = findEdgeCorner(riggedMeshStruct, next, x, y);

            if (entry == EngineSetting.INDEX_NOT_FOUND)
                return;

            addRingFace(next, entry);
            face = next;
            exit = (entry + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT;
        }
    }

    private void addRingFace(int faceIndex, int corner) {

        ringFaces.add(faceIndex);
        ringCorners.add(corner);
        ringFaceSet.add(faceIndex);
    }

    private void cutRingFace(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {

        boolean authored = riggedMeshStruct.hasAuthoredUVs(faceIndex);

        for (int i = 0; i < RenderSetting.QUAD_VERTEX_COUNT; i++) {

            int source = (corner + i) % RenderSetting.QUAD_VERTEX_COUNT;

            quadScratch[i] = riggedMeshStruct.getFaceVertex(faceIndex, source);
            quadUVScratch[i * EngineSetting.VECTOR2_COMPONENT_COUNT] = riggedMeshStruct.getFaceU(faceIndex, source);
            quadUVScratch[i * EngineSetting.VECTOR2_COMPONENT_COUNT + 1] = riggedMeshStruct.getFaceV(faceIndex, source);
        }

        int first = quadScratch[GeometrySetting.QUAD_CORNER_FIRST];
        int second = quadScratch[GeometrySetting.QUAD_CORNER_SECOND];
        int third = quadScratch[GeometrySetting.QUAD_CORNER_THIRD];
        int fourth = quadScratch[GeometrySetting.QUAD_CORNER_FOURTH];
        boolean straight = edge2Left.get(RiggedMeshStruct.toEdgeKey(first, second)) == first;
        int nearCuts = resolveCuts(riggedMeshStruct, first, second);
        int farCuts = resolveCuts(riggedMeshStruct, fourth, third);
        int nearFrom = first;
        int farFrom = fourth;
        float fromShare = 0f;

        for (int i = 0; i <= cutCount; i++) {

            boolean last = i == cutCount;
            int cut = straight ? i : cutCount - 1 - i;
            int nearTo = last ? second : nearCuts + cut;
            int farTo = last ? third : farCuts + cut;
            float toShare = last ? 1f : straight ? resolveCutShare(cut) : 1f - resolveCutShare(cut);
            int target = i == 0 ? faceIndex : riggedMeshStruct.duplicateFace(faceIndex);

            riggedMeshStruct.setFaceVertex(target, GeometrySetting.QUAD_CORNER_FIRST, nearFrom);
            riggedMeshStruct.setFaceVertex(target, GeometrySetting.QUAD_CORNER_SECOND, nearTo);
            riggedMeshStruct.setFaceVertex(target, GeometrySetting.QUAD_CORNER_THIRD, farTo);
            riggedMeshStruct.setFaceVertex(target, GeometrySetting.QUAD_CORNER_FOURTH, farFrom);
            riggedMeshStruct.setFacePins(target, 0);

            if (authored) {
                writeCutUV(riggedMeshStruct, target, GeometrySetting.QUAD_CORNER_FIRST, fromShare, true);
                writeCutUV(riggedMeshStruct, target, GeometrySetting.QUAD_CORNER_SECOND, toShare, true);
                writeCutUV(riggedMeshStruct, target, GeometrySetting.QUAD_CORNER_THIRD, toShare, false);
                writeCutUV(riggedMeshStruct, target, GeometrySetting.QUAD_CORNER_FOURTH, fromShare, false);
            }

            nearFrom = nearTo;
            farFrom = farTo;
            fromShare = toShare;
        }
    }

    private void writeCutUV(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner, float share, boolean near) {

        int from = (near ? GeometrySetting.QUAD_CORNER_FIRST : GeometrySetting.QUAD_CORNER_FOURTH)
                * EngineSetting.VECTOR2_COMPONENT_COUNT;
        int to = (near ? GeometrySetting.QUAD_CORNER_SECOND : GeometrySetting.QUAD_CORNER_THIRD)
                * EngineSetting.VECTOR2_COMPONENT_COUNT;

        riggedMeshStruct.setFaceUV(
                faceIndex,
                corner,
                quadUVScratch[from] + (quadUVScratch[to] - quadUVScratch[from]) * share,
                quadUVScratch[from + 1] + (quadUVScratch[to + 1] - quadUVScratch[from + 1]) * share);
    }

    float resolveCutShare(int cut, int cuts, float share) {
        return cuts == 1 ? share : (cut + 1f) / (cuts + 1f);
    }

    private float resolveCutShare(int cut) {
        return resolveCutShare(cut, cutCount, cutShare);
    }

    private int resolveCuts(RiggedMeshStruct riggedMeshStruct, int a, int b) {

        long key = RiggedMeshStruct.toEdgeKey(a, b);
        int cuts = edge2Middle.get(key);

        if (cuts != EngineSetting.INDEX_NOT_FOUND)
            return cuts;

        int left = edge2Left.get(key);
        int right = left == a ? b : a;
        boolean seam = riggedMeshStruct.isSeam(a, b);
        int previous = left;

        cuts = riggedMeshStruct.getVertexCount();
        edge2Middle.put(key, cuts);

        if (seam)
            riggedMeshStruct.setSeam(a, b, false);

        for (int i = 0; i < cutCount; i++) {

            int middle = characterTopologyBranch.addBetween(riggedMeshStruct, left, right, resolveCutShare(i));

            vertexList.add(middle);

            if (seam)
                riggedMeshStruct.setSeam(previous, middle, true);

            previous = middle;
        }

        if (seam)
            riggedMeshStruct.setSeam(previous, right, true);

        return cuts;
    }

    // Dissolve Loop \\

    void dissolveLoop(CharacterMeshDocumentInstance characterMeshDocumentInstance, int faceIndex, int corner) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int a = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, corner));

        buildEdgeFaces(riggedMeshStruct);
        buildVertexFaces(riggedMeshStruct);
        loopEdges.clear();
        loopEdgeSet.clear();
        loopFaceSet.clear();
        this.loopFloor = 0;

        String refusal = collectLoop(riggedMeshStruct, a, b);

        if (refusal != null) {
            characterEditorManager.setStatusMessage(refusal);
            return;
        }

        addTwinLoop(riggedMeshStruct, a, b);
        characterHistoryBranch.begin(characterMeshDocumentInstance);
        faceFlags.clear();
        faceFlags.size(riggedMeshStruct.getFaceCount());

        for (int i = 0; i < loopEdges.size(); i++)
            joinAcross(riggedMeshStruct, loopEdges.getLong(i));

        int dissolved = loopEdges.size();

        riggedMeshStruct.removeFaces(faceFlags);
        characterSculptBranch.removeOrphans(characterMeshDocumentInstance);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(
                    dissolved + CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_DISSOLVED);
    }

    private void addTwinLoop(RiggedMeshStruct riggedMeshStruct, int a, int b) {

        IntArrayList mirrors = characterEditorManager.getMirrorVertices();

        if (mirrors == null || a >= mirrors.size() || b >= mirrors.size())
            return;

        int twinA = mirrors.getInt(b);
        int twinB = mirrors.getInt(a);

        if (twinA == EngineSetting.INDEX_NOT_FOUND || twinB == EngineSetting.INDEX_NOT_FOUND || twinA == twinB
                || loopEdgeSet.contains(RiggedMeshStruct.toEdgeKey(twinA, twinB)))
            return;

        int kept = loopEdges.size();
        IntOpenHashSet faces = new IntOpenHashSet(loopFaceSet);

        this.loopFloor = kept;

        if (collectLoop(riggedMeshStruct, twinA, twinB) == null) {

            boolean overlaps = false;

            for (int i = kept; i < loopEdges.size() && !overlaps; i++) {

                long packed = edgeFaces.get(loopEdges.getLong(i));

                overlaps = faces.contains(unpackFirst(packed)) || faces.contains(unpackSecond(packed));
            }

            if (!overlaps)
                return;
        }

        loopEdges.size(kept);
    }

    private String collectLoop(RiggedMeshStruct riggedMeshStruct, int a, int b) {

        String refusal = addLoopEdge(riggedMeshStruct, a, b);

        if (refusal != null)
            return refusal;

        int forward = walkLoop(riggedMeshStruct, a, b);

        if (forward == CharacterEditorSetting.CHARACTER_TOPOLOGY_LOOP_CLOSED)
            return null;

        if (forward == CharacterEditorSetting.CHARACTER_TOPOLOGY_LOOP_POLE)
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_POLE;

        return walkLoop(riggedMeshStruct, b, a) == CharacterEditorSetting.CHARACTER_TOPOLOGY_LOOP_POLE
                ? CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_POLE
                : null;
    }

    private int walkLoop(RiggedMeshStruct riggedMeshStruct, int from, int to) {

        int previous = from;
        int current = to;

        while (true) {

            if (vertexFaceCounts.getInt(current) == CharacterEditorSetting.CHARACTER_TOPOLOGY_BOUNDARY_REGULAR_FACES
                    && boundaryVertices.getBoolean(current))
                return CharacterEditorSetting.CHARACTER_TOPOLOGY_LOOP_OPEN;

            int next = findStraightOn(riggedMeshStruct, previous, current);

            if (next == EngineSetting.INDEX_NOT_FOUND)
                return CharacterEditorSetting.CHARACTER_TOPOLOGY_LOOP_POLE;

            long nextKey = RiggedMeshStruct.toEdgeKey(current, next);

            if (loopEdgeSet.contains(nextKey))
                return loopEdges.indexOf(nextKey) >= loopFloor
                        ? CharacterEditorSetting.CHARACTER_TOPOLOGY_LOOP_CLOSED
                        : CharacterEditorSetting.CHARACTER_TOPOLOGY_LOOP_POLE;

            if (addLoopEdge(riggedMeshStruct, current, next) != null)
                return CharacterEditorSetting.CHARACTER_TOPOLOGY_LOOP_POLE;

            previous = current;
            current = next;
        }
    }

    private int findStraightOn(RiggedMeshStruct riggedMeshStruct, int previous, int current) {

        if (vertexFaceCounts.getInt(current) != RenderSetting.QUAD_VERTEX_COUNT || boundaryVertices.getBoolean(current))
            return EngineSetting.INDEX_NOT_FOUND;

        long packed = edgeFaces.get(RiggedMeshStruct.toEdgeKey(previous, current));
        int first = unpackFirst(packed);
        int second = unpackSecond(packed);
        int sideA = findNeighbour(riggedMeshStruct, first, current, previous);
        int sideB = findNeighbour(riggedMeshStruct, second, current, previous);

        if (sideA == EngineSetting.INDEX_NOT_FOUND || sideB == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        int third = findOtherFace(RiggedMeshStruct.toEdgeKey(current, sideA), first);
        int fourth = findOtherFace(RiggedMeshStruct.toEdgeKey(current, sideB), second);

        if (third == EngineSetting.INDEX_NOT_FOUND || fourth == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        int onA = findNeighbour(riggedMeshStruct, third, current, sideA);
        int onB = findNeighbour(riggedMeshStruct, fourth, current, sideB);

        return onA == onB ? onA : EngineSetting.INDEX_NOT_FOUND;
    }

    private String addLoopEdge(RiggedMeshStruct riggedMeshStruct, int a, int b) {

        long key = RiggedMeshStruct.toEdgeKey(a, b);

        if (a == b || edgeCounts.get(key) != CharacterEditorSetting.MANIFOLD_EDGE_FACE_COUNT)
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_OPEN_EDGE;

        if (riggedMeshStruct.isSeam(a, b))
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_SEAM;

        long packed = edgeFaces.get(key);
        int first = unpackFirst(packed);
        int second = unpackSecond(packed);

        if (countDistinct(riggedMeshStruct, first) != RenderSetting.QUAD_VERTEX_COUNT
                || countDistinct(riggedMeshStruct, second) != RenderSetting.QUAD_VERTEX_COUNT)
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_POLE;

        if (findWindingFace(riggedMeshStruct, key, a, b) == EngineSetting.INDEX_NOT_FOUND
                || findWindingFace(riggedMeshStruct, key, b, a) == EngineSetting.INDEX_NOT_FOUND)
            return CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_WINDING;

        loopEdges.add(key);
        loopEdgeSet.add(key);
        loopFaceSet.add(first);
        loopFaceSet.add(second);

        return null;
    }

    private void joinAcross(RiggedMeshStruct riggedMeshStruct, long edgeKey) {

        int a = RiggedMeshStruct.getSeamVertex(edgeKey, 0);
        int b = RiggedMeshStruct.getSeamVertex(edgeKey, 1);
        int kept = findWindingFace(riggedMeshStruct, edgeKey, a, b);
        int removed = findWindingFace(riggedMeshStruct, edgeKey, b, a);
        int farA = findNeighbour(riggedMeshStruct, removed, a, b);
        int farB = findNeighbour(riggedMeshStruct, removed, b, a);
        int keptA = findCorner(riggedMeshStruct, kept, a);
        int keptB = findCorner(riggedMeshStruct, kept, b);
        int removedA = findCorner(riggedMeshStruct, removed, farA);
        int removedB = findCorner(riggedMeshStruct, removed, farB);
        boolean authored = riggedMeshStruct.hasAuthoredUVs(kept) || riggedMeshStruct.hasAuthoredUVs(removed);
        float uA = riggedMeshStruct.getFaceU(removed, removedA);
        float vA = riggedMeshStruct.getFaceV(removed, removedA);
        float uB = riggedMeshStruct.getFaceU(removed, removedB);
        float vB = riggedMeshStruct.getFaceV(removed, removedB);

        riggedMeshStruct.setFaceVertex(kept, keptA, farA);
        riggedMeshStruct.setFaceVertex(kept, keptB, farB);
        riggedMeshStruct.setFacePins(kept, 0);
        faceFlags.set(removed, true);

        if (!authored)
            return;

        riggedMeshStruct.setFaceUV(kept, keptA, uA, vA);
        riggedMeshStruct.setFaceUV(kept, keptB, uB, vB);
    }

    // Clean Up \\

    void mergeByDistance(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        boolean selectedOnly = characterSelectionBranch.getSelectedCount(characterMeshDocumentInstance) > 0;
        float reach = CharacterEditorSetting.CHARACTER_TOPOLOGY_MERGE_DISTANCE;
        int vertexCount = riggedMeshStruct.getVertexCount();
        int merged = 0;

        cell2Vertex.clear();
        cellNext.clear();
        cellNext.size(vertexCount);
        vertexRemap.clear();
        vertexRemap.size(vertexCount);

        for (int v = 0; v < vertexCount; v++) {

            vertexRemap.set(v, v);

            if (selectedOnly && !characterMeshDocumentInstance.isSelected(v)
                    || characterMeshDocumentInstance.isHidden(v))
                continue;

            int near = findNearVertex(riggedMeshStruct, v, reach);

            if (near != EngineSetting.INDEX_NOT_FOUND) {
                vertexRemap.set(v, vertexRemap.getInt(near));
                merged++;
                continue;
            }

            long cell = CharacterMeshUtility.toCellKey(
                    riggedMeshStruct.getX(v), riggedMeshStruct.getY(v), riggedMeshStruct.getZ(v), reach);

            cellNext.set(v, cell2Vertex.put(cell, v));
        }

        if (merged == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_MERGED_NONE);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        carrySeams(riggedMeshStruct);
        faceFlags.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                riggedMeshStruct.setFaceVertex(f, c, vertexRemap.getInt(riggedMeshStruct.getFaceVertex(f, c)));

            faceFlags.add(countDistinct(riggedMeshStruct, f) < RenderSetting.QUAD_VERTEX_COUNT - 1);
        }

        riggedMeshStruct.removeFaces(faceFlags);
        characterSculptBranch.removeOrphans(characterMeshDocumentInstance);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(merged + CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_MERGED);
    }

    private int findNearVertex(RiggedMeshStruct riggedMeshStruct, int vertexIndex, float reach) {

        float x = riggedMeshStruct.getX(vertexIndex);
        float y = riggedMeshStruct.getY(vertexIndex);
        float z = riggedMeshStruct.getZ(vertexIndex);
        int cellX = (int) Math.floor(x / reach);
        int cellY = (int) Math.floor(y / reach);
        int cellZ = (int) Math.floor(z / reach);
        float reachSquared = reach * reach;

        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++)
                for (int dz = -1; dz <= 1; dz++)
                    for (int v = cell2Vertex.get(CharacterMeshUtility.packCell(cellX + dx, cellY + dy, cellZ + dz));
                            v != EngineSetting.INDEX_NOT_FOUND;
                            v = cellNext.getInt(v))
                        if (CharacterMeshUtility.distanceSquared(riggedMeshStruct, v, vertexIndex) <= reachSquared)
                            return v;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void carrySeams(RiggedMeshStruct riggedMeshStruct) {

        long[] seams = riggedMeshStruct.getSortedSeams();

        for (int i = 0; i < seams.length; i++) {

            int a = RiggedMeshStruct.getSeamVertex(seams[i], 0);
            int b = RiggedMeshStruct.getSeamVertex(seams[i], 1);
            int mergedA = vertexRemap.getInt(a);
            int mergedB = vertexRemap.getInt(b);

            if ((mergedA != a || mergedB != b) && mergedA != mergedB)
                riggedMeshStruct.setSeam(mergedA, mergedB, true);
        }
    }

    void flipFaces(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        int flipped = 0;

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, characterMeshDocumentInstance.getSelection()))
                flipped++;

        if (flipped == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_FACES);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, characterMeshDocumentInstance.getSelection()))
                reverseFace(riggedMeshStruct, f);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(
                    flipped + CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_FACES_FLIPPED);
    }

    // Triangulate \\

    void triangulate(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        int faceCount = riggedMeshStruct.getFaceCount();
        int split = 0;

        for (int f = 0; f < faceCount; f++)
            if (!riggedMeshStruct.isTriangle(f)
                    && CharacterMeshUtility.isFaceSelected(
                            riggedMeshStruct, f, characterMeshDocumentInstance.getSelection()))
                split++;

        if (split == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_TRIANGULATE_NONE);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int f = 0; f < faceCount; f++)
            if (!riggedMeshStruct.isTriangle(f)
                    && CharacterMeshUtility.isFaceSelected(
                            riggedMeshStruct, f, characterMeshDocumentInstance.getSelection()))
                splitQuad(riggedMeshStruct, f);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(
                    split + CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_TRIANGULATED);
    }

    private void splitQuad(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        int lead = resolveDiagonalLength(
                riggedMeshStruct, faceIndex, 0) <= resolveDiagonalLength(riggedMeshStruct, faceIndex, 1)
                ? 0
                : 1;
        int copy = riggedMeshStruct.duplicateFace(faceIndex);

        riggedMeshStruct.setTriangle(
                faceIndex, lead, lead + 1, lead + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP);
        riggedMeshStruct.setTriangle(
                copy, lead + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP,
                (lead + CharacterEditorSetting.QUAD_PREVIOUS_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT, lead);
    }

    private float resolveDiagonalLength(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {

        int a = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int b = riggedMeshStruct.getFaceVertex(faceIndex, corner + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP);
        float dx = riggedMeshStruct.getX(b) - riggedMeshStruct.getX(a);
        float dy = riggedMeshStruct.getY(b) - riggedMeshStruct.getY(a);
        float dz = riggedMeshStruct.getZ(b) - riggedMeshStruct.getZ(a);

        return dx * dx + dy * dy + dz * dz;
    }

    void joinTriangles(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        int faceCount = riggedMeshStruct.getFaceCount();
        int joined = 0;

        buildEdgeFaces(riggedMeshStruct);
        faceFlags.clear();
        faceFlags.size(faceCount);
        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int f = 0; f < faceCount; f++) {

            if (faceFlags.getBoolean(f) || !isSelectedTriangle(characterMeshDocumentInstance, f))
                continue;

            for (int c = 0; c < RenderSetting.TRIANGLE_VERTEX_COUNT; c++) {

                int partner = findJoinPartner(characterMeshDocumentInstance, f, c);

                if (partner == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                joinPair(riggedMeshStruct, f, c, partner);
                faceFlags.set(partner, true);
                joined++;
                break;
            }
        }

        if (joined == 0) {
            characterHistoryBranch.cancel(characterMeshDocumentInstance);
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_JOIN_NONE);
            return;
        }

        riggedMeshStruct.removeFaces(faceFlags);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(
                    joined + CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_JOINED_TRIANGLES);
    }

    private boolean isSelectedTriangle(CharacterMeshDocumentInstance characterMeshDocumentInstance, int faceIndex) {
        return characterMeshDocumentInstance.getMesh().isTriangle(faceIndex)
                && CharacterMeshUtility.isFaceSelected(
                        characterMeshDocumentInstance.getMesh(), faceIndex,
                        characterMeshDocumentInstance.getSelection());
    }

    private int findJoinPartner(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int faceIndex,
            int corner) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int a = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, corner));
        long faces = edgeFaces.get(RiggedMeshStruct.toEdgeKey(a, b));

        if (edgeCounts.get(RiggedMeshStruct.toEdgeKey(a, b)) != CharacterEditorSetting.MANIFOLD_EDGE_FACE_COUNT)
            return EngineSetting.INDEX_NOT_FOUND;

        int first = unpackFirst(faces);
        int other = first == faceIndex ? unpackSecond(faces) : first;

        if (faceFlags.getBoolean(other) || !isSelectedTriangle(characterMeshDocumentInstance, other)
                || riggedMeshStruct.getFaceTexture(other) != riggedMeshStruct.getFaceTexture(faceIndex)
                || riggedMeshStruct.getFaceZone(other) != riggedMeshStruct.getFaceZone(faceIndex))
            return EngineSetting.INDEX_NOT_FOUND;

        return other;
    }

    private void joinPair(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner, int partner) {

        int q = riggedMeshStruct.getNextCorner(faceIndex, corner);
        int s = riggedMeshStruct.getNextCorner(faceIndex, q);
        int r = EngineSetting.INDEX_NOT_FOUND;

        for (int c = 0; c < RenderSetting.TRIANGLE_VERTEX_COUNT; c++)
            if (!riggedMeshStruct.usesVertex(faceIndex, riggedMeshStruct.getFaceVertex(partner, c)))
                r = c;

        int[] vertices = {
                riggedMeshStruct.getFaceVertex(faceIndex, corner), riggedMeshStruct.getFaceVertex(partner, r),
                riggedMeshStruct.getFaceVertex(faceIndex, q), riggedMeshStruct.getFaceVertex(faceIndex, s) };
        float[] uvs = {
                riggedMeshStruct.getFaceU(faceIndex, corner), riggedMeshStruct.getFaceV(faceIndex, corner),
                riggedMeshStruct.getFaceU(partner, r), riggedMeshStruct.getFaceV(partner, r),
                riggedMeshStruct.getFaceU(faceIndex, q), riggedMeshStruct.getFaceV(faceIndex, q),
                riggedMeshStruct.getFaceU(faceIndex, s), riggedMeshStruct.getFaceV(faceIndex, s) };
        boolean[] pins = {
                riggedMeshStruct.isCornerPinned(faceIndex, corner), riggedMeshStruct.isCornerPinned(partner, r),
                riggedMeshStruct.isCornerPinned(faceIndex, q), riggedMeshStruct.isCornerPinned(faceIndex, s) };
        boolean authored = riggedMeshStruct.hasAuthoredUVs(faceIndex) || riggedMeshStruct.hasAuthoredUVs(partner);

        riggedMeshStruct.setFaceCornerCount(faceIndex, RenderSetting.QUAD_VERTEX_COUNT);

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

            riggedMeshStruct.setFaceVertex(faceIndex, c, vertices[c]);
            riggedMeshStruct.setCornerPinned(faceIndex, c, pins[c]);

            if (authored)
                riggedMeshStruct.setFaceUV(
                        faceIndex, c, uvs[c * EngineSetting.VECTOR2_COMPONENT_COUNT],
                        uvs[c * EngineSetting.VECTOR2_COMPONENT_COUNT + 1]);
        }
    }

    private void reverseFace(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        int pins = riggedMeshStruct.getFacePins(faceIndex);
        int reversedPins = 0;
        boolean authored = riggedMeshStruct.hasAuthoredUVs(faceIndex);

        collectCycle(riggedMeshStruct, faceIndex, cycleA, cornersA);
        vertexList.clear();
        cornerUVs.clear();

        for (int i = 0; i < cycleA.size(); i++) {

            int place = Math.floorMod(-i, cycleA.size());
            int corner = cornersA.getInt(place);

            vertexList.add(cycleA.getInt(place));
            cornerUVs.add(riggedMeshStruct.getFaceU(faceIndex, corner));
            cornerUVs.add(riggedMeshStruct.getFaceV(faceIndex, corner));

            if ((pins & 1 << corner) != 0)
                reversedPins |= 1 << i;
        }

        writeFace(riggedMeshStruct, faceIndex, vertexList, cornerUVs, authored);
        riggedMeshStruct.setFacePins(faceIndex, reversedPins);
    }

    void deleteDegenerate(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int removed = 0;

        faceFlags.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            boolean degenerate =
                    countDistinct(riggedMeshStruct, f) < RenderSetting.QUAD_VERTEX_COUNT - 1
                            || !hasArea(riggedMeshStruct, f);

            faceFlags.add(degenerate);

            if (degenerate)
                removed++;
        }

        if (removed == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_DEGENERATE_NONE);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        riggedMeshStruct.removeFaces(faceFlags);
        characterSculptBranch.removeOrphans(characterMeshDocumentInstance);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(
                    removed + CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_DEGENERATE);
    }

    private boolean hasArea(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        normal.set(0f, 0f, 0f);

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int a = riggedMeshStruct.getFaceVertex(faceIndex, c);
            int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, c));

            CharacterMeshUtility.addNewellEdge(riggedMeshStruct, a, b, normal);
        }

        return normal.lengthSquared() > CharacterEditorSetting.CHARACTER_TOPOLOGY_AREA_EPSILON;
    }

    void selectPoles(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        buildEdgeFaces(riggedMeshStruct);
        buildVertexFaces(riggedMeshStruct);
        vertexList.clear();

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            if (isPole(v))
                vertexList.add(v);

        selectFound(characterMeshDocumentInstance);
    }

    void selectTriangles(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        vertexList.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (countDistinct(riggedMeshStruct, f) == RenderSetting.QUAD_VERTEX_COUNT - 1)
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                    vertexList.add(riggedMeshStruct.getFaceVertex(f, c));

        selectFound(characterMeshDocumentInstance);
    }

    void selectNonManifold(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        buildEdgeFaces(riggedMeshStruct);
        vertexList.clear();

        for (Long2IntMap.Entry entry : edgeCounts.long2IntEntrySet())
            if (entry.getIntValue() != CharacterEditorSetting.MANIFOLD_EDGE_FACE_COUNT) {
                vertexList.add(RiggedMeshStruct.getSeamVertex(entry.getLongKey(), 0));
                vertexList.add(RiggedMeshStruct.getSeamVertex(entry.getLongKey(), 1));
            }

        selectFound(characterMeshDocumentInstance);
    }

    private void selectFound(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        characterSelectionBranch.select(characterMeshDocumentInstance, vertexList, CharacterEditorSelection.REPLACE);
        characterEditorManager.setStatusMessage(characterSelectionBranch.getSelectedCount(characterMeshDocumentInstance)
                + CharacterEditorSetting.CHARACTER_TOPOLOGY_MESSAGE_SELECTED);
    }

    private boolean isPole(int vertexIndex) {

        int faces = vertexFaceCounts.getInt(vertexIndex);

        return faces > 0 && faces != RenderSetting.QUAD_VERTEX_COUNT && !boundaryVertices.getBoolean(vertexIndex);
    }

    // Stats \\

    String getStatsText(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (characterMeshDocumentInstance != statsCharacterMeshDocumentInstance
                || characterMeshDocumentInstance.getRevision() != statsRevision) {
            countStats(characterMeshDocumentInstance.getMesh());
            this.statsCharacterMeshDocumentInstance = characterMeshDocumentInstance;
            this.statsRevision = characterMeshDocumentInstance.getRevision();
        }

        return statsQuads + CharacterEditorSetting.CHARACTER_TOPOLOGY_LABEL_QUADS
                + CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR
                + statsTriangles + CharacterEditorSetting.CHARACTER_TOPOLOGY_LABEL_TRIANGLES
                + CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR
                + statsPoles + CharacterEditorSetting.CHARACTER_TOPOLOGY_LABEL_POLES;
    }

    private void countStats(RiggedMeshStruct riggedMeshStruct) {

        this.statsQuads = 0;
        this.statsTriangles = 0;
        this.statsPoles = 0;

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            int distinct = countDistinct(riggedMeshStruct, f);

            if (distinct == RenderSetting.QUAD_VERTEX_COUNT)
                statsQuads++;
            else if (distinct == RenderSetting.QUAD_VERTEX_COUNT - 1)
                statsTriangles++;
        }

        buildEdgeFaces(riggedMeshStruct);
        buildVertexFaces(riggedMeshStruct);

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            if (isPole(v))
                statsPoles++;
    }

    // Adjacency \\

    private void buildEdgeFaces(RiggedMeshStruct riggedMeshStruct) {

        edgeCounts.clear();
        edgeFaces.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            collectCycle(riggedMeshStruct, f, cycleA, cornersA);

            if (cycleA.size() < RenderSetting.QUAD_VERTEX_COUNT - 1)
                continue;

            for (int i = 0; i < cycleA.size(); i++) {

                long key = RiggedMeshStruct.toEdgeKey(cycleA.getInt(i), cycleA.getInt((i + 1) % cycleA.size()));
                int before = edgeCounts.addTo(key, 1);

                if (before == 0)
                    edgeFaces.put(key, packFaces(f, EngineSetting.INDEX_NOT_FOUND));
                else if (before == 1)
                    edgeFaces.put(key, packFaces(unpackFirst(edgeFaces.get(key)), f));
            }
        }
    }

    private void buildVertexFaces(RiggedMeshStruct riggedMeshStruct) {

        vertexFaceCounts.clear();
        vertexFaceCounts.size(riggedMeshStruct.getVertexCount());
        boundaryVertices.clear();
        boundaryVertices.size(riggedMeshStruct.getVertexCount());

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            collectCycle(riggedMeshStruct, f, cycleA, cornersA);

            for (int i = 0; i < cycleA.size(); i++) {

                int vertexIndex = cycleA.getInt(i);

                vertexFaceCounts.set(vertexIndex, vertexFaceCounts.getInt(vertexIndex) + 1);
            }
        }

        for (Long2IntMap.Entry entry : edgeCounts.long2IntEntrySet())
            if (entry.getIntValue() == 1) {
                boundaryVertices.set(RiggedMeshStruct.getSeamVertex(entry.getLongKey(), 0), true);
                boundaryVertices.set(RiggedMeshStruct.getSeamVertex(entry.getLongKey(), 1), true);
            }
    }

    private static long packFaces(int first, int second) {
        return (long) first << Integer.SIZE | second & CharacterEditorSetting.CHARACTER_TOPOLOGY_FACE_MASK;
    }

    private static int unpackFirst(long packed) {
        return (int) (packed >> Integer.SIZE);
    }

    private static int unpackSecond(long packed) {
        return (int) packed;
    }

    private int findOtherFace(long edgeKey, int faceIndex) {

        if (edgeCounts.get(edgeKey) != CharacterEditorSetting.MANIFOLD_EDGE_FACE_COUNT)
            return EngineSetting.INDEX_NOT_FOUND;

        long packed = edgeFaces.get(edgeKey);
        int first = unpackFirst(packed);

        return first == faceIndex ? unpackSecond(packed) : first;
    }

    private int findWindingFace(RiggedMeshStruct riggedMeshStruct, long edgeKey, int a, int b) {

        long packed = edgeFaces.get(edgeKey);
        int first = unpackFirst(packed);
        int second = unpackSecond(packed);

        if (runs(riggedMeshStruct, first, a, b))
            return first;

        return second != EngineSetting.INDEX_NOT_FOUND && runs(riggedMeshStruct, second, a, b)
                ? second
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean runs(RiggedMeshStruct riggedMeshStruct, int faceIndex, int a, int b) {

        collectCycle(riggedMeshStruct, faceIndex, cycleB, cornersB);

        int at = cycleB.indexOf(a);

        return at != EngineSetting.INDEX_NOT_FOUND && cycleB.getInt((at + 1) % cycleB.size()) == b;
    }

    private int findEdgeCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int x, int y) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int from = riggedMeshStruct.getFaceVertex(faceIndex, c);
            int to = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, c));

            if (from == x && to == y || from == y && to == x)
                return c;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int findNeighbour(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex, int other) {

        collectCycle(riggedMeshStruct, faceIndex, cycleB, cornersB);

        int at = cycleB.indexOf(vertexIndex);

        if (at == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        int before = cycleB.getInt(Math.floorMod(at - 1, cycleB.size()));
        int after = cycleB.getInt((at + 1) % cycleB.size());

        if (before == other)
            return after;

        return after == other ? before : EngineSetting.INDEX_NOT_FOUND;
    }

    private int findCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (riggedMeshStruct.getFaceVertex(faceIndex, c) == vertexIndex)
                return c;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Faces \\

    private void collectCycle(
            RiggedMeshStruct riggedMeshStruct,
            int faceIndex,
            IntArrayList vertices,
            IntArrayList corners) {

        vertices.clear();
        corners.clear();

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, c);

            if (vertices.contains(vertexIndex))
                continue;

            vertices.add(vertexIndex);
            corners.add(c);
        }
    }

    private int countDistinct(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        collectCycle(riggedMeshStruct, faceIndex, cycleB, cornersB);

        return cycleB.size();
    }

    private void rotateTo(IntArrayList vertices, IntArrayList corners, int vertexIndex) {

        int at = vertices.indexOf(vertexIndex);

        for (int i = 0; i < at; i++) {
            vertices.add(vertices.removeInt(0));
            corners.add(corners.removeInt(0));
        }
    }

    private void writeFace(
            RiggedMeshStruct riggedMeshStruct,
            int faceIndex,
            IntArrayList vertices,
            FloatArrayList uvs,
            boolean authored) {

        riggedMeshStruct.setFaceCornerCount(faceIndex, RenderSetting.QUAD_VERTEX_COUNT);

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

            int place = Math.min(c, vertices.size() - 1);

            riggedMeshStruct.setFaceVertex(faceIndex, c, vertices.getInt(place));

            if (authored)
                riggedMeshStruct.setFaceUV(
                        faceIndex, c, uvs.getFloat(place * EngineSetting.VECTOR2_COMPONENT_COUNT),
                        uvs.getFloat(place * EngineSetting.VECTOR2_COMPONENT_COUNT + 1));
        }

        riggedMeshStruct.setFacePins(faceIndex, 0);
    }
}

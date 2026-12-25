package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorTransform;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;

class CharacterReshapeBranch extends BranchPackage {

    /*
     * The mesh edits dragged to an amount, as Blender's are: Inset draws a
     * ring of new faces inside the selected ones, their rims moved evenly
     * inward by the amount; Bevel flattens every selected edge into a face,
     * each side of it moved away by the amount along the faces beside it, a
     * vertex three or more of them meet at closed with a cap, and an edge
     * that ends among other faces either cut across or drawn to a point; and
     * Edge Slide moves the selected loop along the edges that cross it,
     * toward one side or the other as a share of their length. While one is
     * held the mesh is put back as it stood and the edit made again at the
     * new amount, so what the view shows is what letting go keeps, texture
     * coordinates included. With mirror on the selection's mirror is taken
     * along. Each is one undo step.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterSelectionBranch characterSelectionBranch;

    // Reshape
    private CharacterMeshDocumentInstance reshapeCharacterMeshDocumentInstance;
    private CharacterEditorTransform reshapeCharacterEditorTransform;

    // Rims
    private Long2IntOpenHashMap edge2Count;
    private FloatArrayList inwardSums;
    private IntArrayList inwardCounts;
    private IntArrayList vertexRemap;

    // Bevel
    private Long2IntOpenHashMap edge2FaceA;
    private Long2IntOpenHashMap edge2FaceB;
    private LongArrayList bevelEdges;
    private IntArrayList faceStarts;
    private IntArrayList vertexFaces;
    private IntArrayList bevelCounts;
    private IntArrayList cornerVertices;
    private IntArrayList sideLinks;
    private IntArrayList sideVertices;
    private IntArrayList capVertices;
    private IntArrayList capFroms;
    private IntArrayList capTos;
    private FloatArrayList movedPositions;
    private IntArrayList movedVertices;
    private LongArrayList seamEdges;

    // Slide
    private IntArrayList slideVertices;
    private IntArrayList leftRails;
    private IntArrayList rightRails;
    private IntArrayList slideQueue;
    private BooleanArrayList slideFlags;

    // Scratch
    private Vector3 normal;
    private Vector3 edge;
    private Vector3 inward;
    private Vector3 firstBevel;
    private Vector3 secondBevel;
    private Vector3 offset;
    private Vector3 rail;
    private float[] cornerUVs;

    // Internal \\

    @Override
    protected void create() {

        // Rims
        this.edge2Count = new Long2IntOpenHashMap();
        this.inwardSums = new FloatArrayList();
        this.inwardCounts = new IntArrayList();
        this.vertexRemap = new IntArrayList();

        // Bevel
        this.edge2FaceA = new Long2IntOpenHashMap();
        edge2FaceA.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.edge2FaceB = new Long2IntOpenHashMap();
        edge2FaceB.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.bevelEdges = new LongArrayList();
        this.faceStarts = new IntArrayList();
        this.vertexFaces = new IntArrayList();
        this.bevelCounts = new IntArrayList();
        this.cornerVertices = new IntArrayList();
        this.sideLinks = new IntArrayList();
        this.sideVertices = new IntArrayList();
        this.capVertices = new IntArrayList();
        this.capFroms = new IntArrayList();
        this.capTos = new IntArrayList();
        this.movedPositions = new FloatArrayList();
        this.movedVertices = new IntArrayList();
        this.seamEdges = new LongArrayList();

        // Slide
        this.slideVertices = new IntArrayList();
        this.leftRails = new IntArrayList();
        this.rightRails = new IntArrayList();
        this.slideQueue = new IntArrayList();
        this.slideFlags = new BooleanArrayList();

        // Scratch
        this.normal = new Vector3();
        this.edge = new Vector3();
        this.inward = new Vector3();
        this.firstBevel = new Vector3();
        this.secondBevel = new Vector3();
        this.offset = new Vector3();
        this.rail = new Vector3();
        this.cornerUVs = new float[RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.VECTOR2_COMPONENT_COUNT];
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
    }

    // Reshape \\

    boolean begin(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterEditorTransform characterEditorTransform) {

        if (characterMeshDocumentInstance.isEditingShape()
                && characterEditorTransform != CharacterEditorTransform.SLIDE) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_TOPOLOGY_SHAPE);
            return false;
        }

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        indexFaces(characterMeshDocumentInstance.getMesh());

        if (characterEditorTransform == CharacterEditorTransform.SLIDE)
            collectRails(characterMeshDocumentInstance);

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        this.reshapeCharacterMeshDocumentInstance = characterMeshDocumentInstance;
        this.reshapeCharacterEditorTransform = characterEditorTransform;

        if (reshape(0f))
            return true;

        cancel();
        characterEditorManager.setStatusMessage(switch (characterEditorTransform) {
            case INSET -> CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_FACES;
            case BEVEL -> CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_BEVEL;
            default -> CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_SLIDE;
        });

        return false;
    }

    boolean reshape(float amount) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = reshapeCharacterMeshDocumentInstance;
        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        characterMeshDocumentInstance.restore(characterMeshDocumentInstance.getOpenStep());

        boolean changed = switch (reshapeCharacterEditorTransform) {
            case INSET -> inset(characterMeshDocumentInstance, Math.max(0f, amount));
            case BEVEL -> bevel(characterMeshDocumentInstance, Math.max(0f, amount));
            default -> slide(riggedMeshStruct, amount);
        };

        riggedMeshStruct.settleTriangles();
        characterMeshDocumentInstance.syncSelection();
        characterMeshBranch.preview(characterMeshDocumentInstance);

        return changed;
    }

    void confirm() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = reshapeCharacterMeshDocumentInstance;

        this.reshapeCharacterMeshDocumentInstance = null;
        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    void cancel() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = reshapeCharacterMeshDocumentInstance;

        this.reshapeCharacterMeshDocumentInstance = null;
        characterHistoryBranch.cancel(characterMeshDocumentInstance);
        characterMeshBranch.upload(characterMeshDocumentInstance);
        characterEditorManager.notifyChanged();
    }

    // Inset \\

    private boolean inset(CharacterMeshDocumentInstance characterMeshDocumentInstance, float amount) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        int vertexCount = riggedMeshStruct.getVertexCount();
        int faceCount = riggedMeshStruct.getFaceCount();
        boolean found = false;

        edge2Count.clear();
        clear(inwardSums, vertexCount * EngineSetting.AXIS_COUNT);
        clear(inwardCounts, vertexCount);
        vertexRemap.clear();

        for (int v = 0; v < vertexCount; v++)
            vertexRemap.add(EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < faceCount; f++)
            if (CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, selection)) {

                found = true;

                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                    edge2Count.addTo(toEdgeKey(riggedMeshStruct, f, c), 1);
            }

        if (!found)
            return false;

        for (int f = 0; f < faceCount; f++)
            if (CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, selection))
                addInwards(riggedMeshStruct, f);

        for (int v = 0; v < vertexCount; v++)
            if (inwardCounts.getInt(v) > 0)
                vertexRemap.set(v, riggedMeshStruct.duplicateVertex(v));

        for (int f = 0; f < faceCount; f++)
            if (CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, selection))
                insetFace(riggedMeshStruct, f, amount);

        for (int v = 0; v < vertexCount; v++)
            if (vertexRemap.getInt(v) != EngineSetting.INDEX_NOT_FOUND) {
                resolveInset(v, amount);
                CharacterMeshUtility.setRoundedPosition(
                        riggedMeshStruct,
                        vertexRemap.getInt(v),
                        riggedMeshStruct.getX(v) + offset.x,
                        riggedMeshStruct.getY(v) + offset.y,
                        riggedMeshStruct.getZ(v) + offset.z);
            }

        characterMeshDocumentInstance.syncSelection();

        for (int v = 0; v < vertexCount; v++)
            if (vertexRemap.getInt(v) != EngineSetting.INDEX_NOT_FOUND) {
                selection.set(v, false);
                selection.set(vertexRemap.getInt(v), true);
            }

        return true;
    }

    private void addInwards(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        CharacterMeshUtility.resolveFaceNormal(riggedMeshStruct, faceIndex, normal);

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int a = riggedMeshStruct.getFaceVertex(faceIndex, c);
            int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, c));

            if (a == b || edge2Count.get(RiggedMeshStruct.toEdgeKey(a, b)) != 1)
                continue;

            resolveDirection(riggedMeshStruct, a, b, edge);
            inward.set(
                    normal.y * edge.z - normal.z * edge.y,
                    normal.z * edge.x - normal.x * edge.z,
                    normal.x * edge.y - normal.y * edge.x);
            addInward(a);
            addInward(b);
        }
    }

    private void addInward(int vertexIndex) {

        int base = vertexIndex * EngineSetting.AXIS_COUNT;

        inwardSums.set(base, inwardSums.getFloat(base) + inward.x);
        inwardSums.set(base + EngineSetting.AXIS_Y, inwardSums.getFloat(base + EngineSetting.AXIS_Y) + inward.y);
        inwardSums.set(base + EngineSetting.AXIS_Z, inwardSums.getFloat(base + EngineSetting.AXIS_Z) + inward.z);
        inwardCounts.set(vertexIndex, inwardCounts.getInt(vertexIndex) + 1);
    }

    private void resolveInset(int vertexIndex, float amount) {

        int base = vertexIndex * EngineSetting.AXIS_COUNT;

        offset.set(
                inwardSums.getFloat(base),
                inwardSums.getFloat(base + EngineSetting.AXIS_Y),
                inwardSums.getFloat(base + EngineSetting.AXIS_Z));

        float lengthSquared = Math.max(
                CharacterEditorSetting.CHARACTER_RESHAPE_SHARP_LIMIT, offset.lengthSquared());

        offset.multiply(amount * inwardCounts.getInt(vertexIndex) / lengthSquared);
    }

    private void insetFace(RiggedMeshStruct riggedMeshStruct, int faceIndex, float amount) {

        boolean authored = riggedMeshStruct.hasAuthoredUVs(faceIndex);
        int corners = riggedMeshStruct.getFaceCornerCount(faceIndex);

        for (int c = 0; c < corners; c++) {

            int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, c);

            offset.set(0f, 0f, 0f);

            if (vertexRemap.getInt(vertexIndex) != EngineSetting.INDEX_NOT_FOUND)
                resolveInset(vertexIndex, amount);

            if (authored)
                resolveCornerUV(riggedMeshStruct, faceIndex, c);
        }

        for (int c = 0; c < corners; c++) {

            int next = riggedMeshStruct.getNextCorner(faceIndex, c);
            int a = riggedMeshStruct.getFaceVertex(faceIndex, c);
            int b = riggedMeshStruct.getFaceVertex(faceIndex, next);

            if (a == b || edge2Count.get(RiggedMeshStruct.toEdgeKey(a, b)) != 1)
                continue;

            int added = riggedMeshStruct.addFace(
                    a, b, vertexRemap.getInt(b), vertexRemap.getInt(a), riggedMeshStruct.getFaceTexture(faceIndex));

            riggedMeshStruct.copyFaceKind(faceIndex, added);

            if (!authored)
                continue;

            copyUV(riggedMeshStruct, faceIndex, c, added, GeometrySetting.QUAD_CORNER_FIRST);
            copyUV(riggedMeshStruct, faceIndex, next, added, GeometrySetting.QUAD_CORNER_SECOND);
            writeCornerUV(riggedMeshStruct, next, added, GeometrySetting.QUAD_CORNER_THIRD);
            writeCornerUV(riggedMeshStruct, c, added, GeometrySetting.QUAD_CORNER_FOURTH);
        }

        for (int c = 0; c < corners; c++) {

            int remapped = vertexRemap.getInt(riggedMeshStruct.getFaceVertex(faceIndex, c));

            if (remapped == EngineSetting.INDEX_NOT_FOUND)
                continue;

            riggedMeshStruct.setFaceVertex(faceIndex, c, remapped);

            if (authored)
                writeCornerUV(riggedMeshStruct, c, faceIndex, c);
        }
    }

    // Bevel \\

    private boolean bevel(CharacterMeshDocumentInstance characterMeshDocumentInstance, float amount) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int faceCount = riggedMeshStruct.getFaceCount();
        int vertexCount = riggedMeshStruct.getVertexCount();

        collectBevelEdges(characterMeshDocumentInstance);

        if (bevelEdges.isEmpty())
            return false;

        cornerVertices.clear();

        for (int f = 0; f < faceCount; f++)
            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
                cornerVertices.add(riggedMeshStruct.getFaceVertex(f, c));

        movedVertices.clear();
        movedPositions.clear();
        capVertices.clear();
        capFroms.clear();
        capTos.clear();

        for (int v = 0; v < vertexCount; v++)
            if (bevelCounts.getInt(v) > 0)
                splitVertex(riggedMeshStruct, v, amount);

        for (int i = 0; i < bevelEdges.size(); i++)
            addBevelFace(riggedMeshStruct, bevelEdges.getLong(i));

        for (int v = 0; v < vertexCount; v++)
            if (bevelCounts.getInt(v) >= CharacterEditorSetting.CHARACTER_BEVEL_CAP_EDGES)
                addCap(riggedMeshStruct, v);

        moveFaces(riggedMeshStruct, faceCount);

        for (int i = 0; i < movedVertices.size(); i++)
            CharacterMeshUtility.setRoundedPosition(
                    riggedMeshStruct,
                    movedVertices.getInt(i),
                    movedPositions.getFloat(i * EngineSetting.AXIS_COUNT),
                    movedPositions.getFloat(i * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y),
                    movedPositions.getFloat(i * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z));

        characterMeshDocumentInstance.syncSelection();

        for (int i = 0; i < movedVertices.size(); i++)
            characterMeshDocumentInstance.getSelection().set(movedVertices.getInt(i), true);

        return !movedVertices.isEmpty();
    }

    private void collectBevelEdges(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        bevelEdges.clear();
        clear(bevelCounts, riggedMeshStruct.getVertexCount());

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int a = riggedMeshStruct.getFaceVertex(f, c);
                int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));
                long edgeKey = RiggedMeshStruct.toEdgeKey(a, b);

                if (a == b || edge2FaceA.get(edgeKey) != f || !characterMeshDocumentInstance.isSelected(a)
                        || !characterMeshDocumentInstance.isSelected(b) || !isInnerEdge(edgeKey))
                    continue;

                bevelEdges.add(edgeKey);
                bevelCounts.set(a, bevelCounts.getInt(a) + 1);
                bevelCounts.set(b, bevelCounts.getInt(b) + 1);
            }
    }

    private boolean isInnerEdge(long edgeKey) {
        return edge2FaceB.get(edgeKey) >= 0;
    }

    private boolean isBevelEdge(int a, int b) {
        return bevelCounts.getInt(a) > 0 && bevelCounts.getInt(b) > 0
                && isInnerEdge(RiggedMeshStruct.toEdgeKey(a, b));
    }

    private void splitVertex(RiggedMeshStruct riggedMeshStruct, int vertexIndex, float amount) {

        int start = faceStarts.getInt(vertexIndex);
        int faces = faceStarts.getInt(vertexIndex + 1) - start;
        int sides = linkSides(riggedMeshStruct, vertexIndex, start, faces);

        if (sides == 1) {
            if (faces == CharacterEditorSetting.CHARACTER_BEVEL_END_FACES)
                cutEnd(riggedMeshStruct, vertexIndex, start, amount);

            return;
        }

        boolean reused = false;

        sideVertices.clear();

        for (int i = 0; i < faces; i++)
            sideVertices.add(EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < faces; i++) {

            int root = findSide(i);

            if (sideVertices.getInt(root) == EngineSetting.INDEX_NOT_FOUND) {
                sideVertices.set(root, reused ? riggedMeshStruct.duplicateVertex(vertexIndex) : vertexIndex);
                reused = true;
                resolveSideOffset(riggedMeshStruct, vertexIndex, start, faces, root, amount);
                holdMoved(riggedMeshStruct, vertexIndex, sideVertices.getInt(root));
            }

            setCorner(riggedMeshStruct, vertexFaces.getInt(start + i), vertexIndex, sideVertices.getInt(root));
        }
    }

    private int linkSides(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int start, int faces) {

        int sides = faces;

        sideLinks.clear();

        for (int i = 0; i < faces; i++)
            sideLinks.add(i);

        for (int i = 0; i < faces; i++)
            for (int j = i + 1; j < faces; j++)
                if (findSide(i) != findSide(j) && sharesPlainEdge(
                        riggedMeshStruct, vertexIndex, vertexFaces.getInt(start + i), vertexFaces.getInt(start + j))) {
                    sideLinks.set(findSide(j), findSide(i));
                    sides--;
                }

        return sides;
    }

    private int findSide(int index) {

        int side = index;

        while (sideLinks.getInt(side) != side)
            side = sideLinks.getInt(side);

        return side;
    }

    private boolean sharesPlainEdge(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int faceA, int faceB) {

        int previous = getNeighbour(riggedMeshStruct, faceA, vertexIndex, false);
        int next = getNeighbour(riggedMeshStruct, faceA, vertexIndex, true);

        return holdsPlainEdge(riggedMeshStruct, faceB, vertexIndex, previous)
                || holdsPlainEdge(riggedMeshStruct, faceB, vertexIndex, next);
    }

    private boolean holdsPlainEdge(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex, int neighbour) {
        return !isBevelEdge(vertexIndex, neighbour)
                && (getNeighbour(riggedMeshStruct, faceIndex, vertexIndex, false) == neighbour
                || getNeighbour(riggedMeshStruct, faceIndex, vertexIndex, true) == neighbour);
    }

    private void resolveSideOffset(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            int start,
            int faces,
            int side,
            float amount) {

        int bevels = 0;
        float nearest = Float.MAX_VALUE;

        rail.set(0f, 0f, 0f);

        for (int i = 0; i < faces; i++) {

            if (findSide(i) != side)
                continue;

            for (int end = 0; end < EngineSetting.POINTS_PER_SEGMENT; end++) {

                int neighbour = getNeighbour(
                        riggedMeshStruct, vertexFaces.getInt(start + i), vertexIndex, end == 1);

                resolveDirection(riggedMeshStruct, vertexIndex, neighbour, edge);

                if (!isBevelEdge(vertexIndex, neighbour)) {
                    rail.add(edge);
                    nearest = Math.min(nearest, resolveLength(riggedMeshStruct, vertexIndex, neighbour));
                } else if (bevels++ == 0)
                    firstBevel.set(edge);
                else
                    secondBevel.set(edge);
            }
        }

        if (rail.lengthSquared() <= CharacterEditorSetting.CHARACTER_RESHAPE_EPSILON) {
            offset.set(firstBevel).add(secondBevel).multiply(amount / resolveSine(firstBevel, secondBevel));
            return;
        }

        rail.normalize();

        float sine = resolveSine(rail, firstBevel);

        if (bevels > 1)
            sine = Math.min(sine, resolveSine(rail, secondBevel));

        offset.set(rail).multiply(
                Math.min(amount / sine, nearest * CharacterEditorSetting.CHARACTER_RESHAPE_REACH_LIMIT));
    }

    private float resolveSine(Vector3 first, Vector3 second) {

        float cosine = first.x * second.x + first.y * second.y + first.z * second.z;

        return Math.max(
                CharacterEditorSetting.CHARACTER_RESHAPE_SINE_MIN,
                (float) Math.sqrt(Math.max(0f, 1f - cosine * cosine)));
    }

    private void cutEnd(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int start, float amount) {

        int open = findOpenFace(riggedMeshStruct, vertexIndex, start);

        if (open == EngineSetting.INDEX_NOT_FOUND)
            return;

        int previous = getNeighbour(riggedMeshStruct, open, vertexIndex, false);
        int next = getNeighbour(riggedMeshStruct, open, vertexIndex, true);
        int added = riggedMeshStruct.duplicateVertex(vertexIndex);

        for (int i = 0; i < CharacterEditorSetting.CHARACTER_BEVEL_END_FACES; i++) {

            int face = vertexFaces.getInt(start + i);

            if (face != open && holdsPlainEdge(riggedMeshStruct, face, vertexIndex, next))
                setCorner(riggedMeshStruct, face, vertexIndex, added);
        }

        holdEnd(riggedMeshStruct, vertexIndex, previous, vertexIndex, amount);
        holdEnd(riggedMeshStruct, vertexIndex, next, added, amount);

        int triangle = riggedMeshStruct.addTriangle(
                vertexIndex, added, next, riggedMeshStruct.getFaceTexture(open));

        riggedMeshStruct.copyFaceKind(open, triangle);

        if (!riggedMeshStruct.hasAuthoredUVs(open))
            return;

        int corner = findCorner(riggedMeshStruct, open, vertexIndex);

        copyUV(riggedMeshStruct, open, corner, triangle, GeometrySetting.QUAD_CORNER_FIRST);
        copyUV(riggedMeshStruct, open, corner, triangle, GeometrySetting.QUAD_CORNER_SECOND);
        copyUV(
                riggedMeshStruct, open, riggedMeshStruct.getNextCorner(open, corner), triangle,
                GeometrySetting.QUAD_CORNER_THIRD);
    }

    private int findOpenFace(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int start) {

        for (int i = 0; i < CharacterEditorSetting.CHARACTER_BEVEL_END_FACES; i++) {

            int face = vertexFaces.getInt(start + i);

            if (!isBevelEdge(vertexIndex, getNeighbour(riggedMeshStruct, face, vertexIndex, false))
                    && !isBevelEdge(vertexIndex, getNeighbour(riggedMeshStruct, face, vertexIndex, true)))
                return face;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void holdEnd(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            int neighbour,
            int movedVertex,
            float amount) {

        resolveDirection(riggedMeshStruct, vertexIndex, neighbour, offset);
        offset.multiply(Math.min(
                amount,
                resolveLength(riggedMeshStruct, vertexIndex, neighbour)
                        * CharacterEditorSetting.CHARACTER_RESHAPE_REACH_LIMIT));
        holdMoved(riggedMeshStruct, vertexIndex, movedVertex);
    }

    private void holdMoved(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int movedVertex) {

        movedVertices.add(movedVertex);
        movedPositions.add(riggedMeshStruct.getX(vertexIndex) + offset.x);
        movedPositions.add(riggedMeshStruct.getY(vertexIndex) + offset.y);
        movedPositions.add(riggedMeshStruct.getZ(vertexIndex) + offset.z);
    }

    private void setCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex, int movedVertex) {
        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
            if (riggedMeshStruct.getFaceVertex(faceIndex, c) == vertexIndex)
                cornerVertices.set(faceIndex * RenderSetting.QUAD_VERTEX_COUNT + c, movedVertex);
    }

    private void addBevelFace(RiggedMeshStruct riggedMeshStruct, long edgeKey) {

        int faceA = edge2FaceA.get(edgeKey);
        int faceB = edge2FaceB.get(edgeKey);
        int cornerA = findEdgeCorner(riggedMeshStruct, faceA, edgeKey);
        int nextA = riggedMeshStruct.getNextCorner(faceA, cornerA);
        int from = riggedMeshStruct.getFaceVertex(faceA, cornerA);
        int to = riggedMeshStruct.getFaceVertex(faceA, nextA);
        int cornerB = findCorner(riggedMeshStruct, faceB, from);
        int nextB = findCorner(riggedMeshStruct, faceB, to);
        int nearFrom = getMovedCorner(faceA, cornerA);
        int nearTo = getMovedCorner(faceA, nextA);
        int farFrom = getMovedCorner(faceB, cornerB);
        int farTo = getMovedCorner(faceB, nextB);

        linkCap(from, farFrom, nearFrom);
        linkCap(to, nearTo, farTo);

        if (nearFrom == farFrom && nearTo == farTo)
            return;

        int texture = riggedMeshStruct.getFaceTexture(faceA);
        int added =
                nearFrom == farFrom ? riggedMeshStruct.addTriangle(nearTo, nearFrom, farTo, texture)
                : nearTo == farTo ? riggedMeshStruct.addTriangle(nearTo, nearFrom, farFrom, texture)
                : riggedMeshStruct.addFace(nearTo, nearFrom, farFrom, farTo, texture);

        riggedMeshStruct.copyFaceKind(faceA, added);

        if (riggedMeshStruct.hasAuthoredUVs(faceA))
            writeBevelUVs(riggedMeshStruct, added, faceA, cornerA, nextA);
    }

    private void writeBevelUVs(RiggedMeshStruct riggedMeshStruct, int added, int faceA, int cornerA, int nextA) {

        copyUV(riggedMeshStruct, faceA, nextA, added, GeometrySetting.QUAD_CORNER_FIRST);
        copyUV(riggedMeshStruct, faceA, cornerA, added, GeometrySetting.QUAD_CORNER_SECOND);

        for (int c = GeometrySetting.QUAD_CORNER_THIRD; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

            int movedVertex = riggedMeshStruct.getFaceVertex(added, c);
            boolean atFrom = isMovedFrom(movedVertex, riggedMeshStruct.getFaceVertex(faceA, cornerA));

            copyUV(riggedMeshStruct, faceA, atFrom ? cornerA : nextA, added, c);
        }
    }

    private boolean isMovedFrom(int movedVertex, int vertexIndex) {

        if (movedVertex == vertexIndex)
            return true;

        for (int i = faceStarts.getInt(vertexIndex); i < faceStarts.getInt(vertexIndex + 1); i++)
            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
                if (getMovedCorner(vertexFaces.getInt(i), c) == movedVertex)
                    return true;

        return false;
    }

    private void linkCap(int vertexIndex, int from, int to) {

        capVertices.add(vertexIndex);
        capFroms.add(from);
        capTos.add(to);
    }

    private int findCapNext(int vertexIndex, int from) {

        for (int i = 0; i < capVertices.size(); i++)
            if (capVertices.getInt(i) == vertexIndex && capFroms.getInt(i) == from)
                return capTos.getInt(i);

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void addCap(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        int first = getMovedCorner(
                vertexFaces.getInt(faceStarts.getInt(vertexIndex)),
                findCorner(riggedMeshStruct, vertexFaces.getInt(faceStarts.getInt(vertexIndex)), vertexIndex));
        int second = findCapNext(vertexIndex, first);
        int texture = riggedMeshStruct.getFaceTexture(vertexFaces.getInt(faceStarts.getInt(vertexIndex)));

        while (second != EngineSetting.INDEX_NOT_FOUND) {

            int third = findCapNext(vertexIndex, second);

            if (third == EngineSetting.INDEX_NOT_FOUND || third == first)
                return;

            int fourth = findCapNext(vertexIndex, third);
            boolean closes = fourth == EngineSetting.INDEX_NOT_FOUND || fourth == first;
            int added = closes
                    ? riggedMeshStruct.addTriangle(first, second, third, texture)
                    : riggedMeshStruct.addFace(first, second, third, fourth, texture);

            riggedMeshStruct.setFaceZone(
                    added, riggedMeshStruct.getFaceZone(vertexFaces.getInt(faceStarts.getInt(vertexIndex))));

            if (closes)
                return;

            second = fourth;
        }
    }

    private void moveFaces(RiggedMeshStruct riggedMeshStruct, int faceCount) {

        collectSeams(riggedMeshStruct, faceCount);

        for (int f = 0; f < faceCount; f++) {

            boolean authored = riggedMeshStruct.hasAuthoredUVs(f);
            int corners = riggedMeshStruct.getFaceCornerCount(f);
            boolean moved = false;

            for (int c = 0; c < corners; c++) {

                int movedIndex = findMoved(riggedMeshStruct, f, c);

                moved |= movedIndex != EngineSetting.INDEX_NOT_FOUND;
                resolveMovedOffset(riggedMeshStruct, f, c, movedIndex);

                if (authored)
                    resolveCornerUV(riggedMeshStruct, f, c);
            }

            if (!moved)
                continue;

            for (int c = 0; c < corners; c++) {

                riggedMeshStruct.setFaceVertex(f, c, getMovedCorner(f, c));

                if (authored)
                    writeCornerUV(riggedMeshStruct, c, f, c);
            }
        }

        for (int i = 0; i < seamEdges.size(); i++)
            riggedMeshStruct.setSeam(
                    RiggedMeshStruct.getSeamVertex(seamEdges.getLong(i), 0),
                    RiggedMeshStruct.getSeamVertex(seamEdges.getLong(i), 1), true);
    }

    private void collectSeams(RiggedMeshStruct riggedMeshStruct, int faceCount) {

        seamEdges.clear();

        if (riggedMeshStruct.getSeamCount() == 0)
            return;

        for (int f = 0; f < faceCount; f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int next = riggedMeshStruct.getNextCorner(f, c);
                int a = riggedMeshStruct.getFaceVertex(f, c);
                int b = riggedMeshStruct.getFaceVertex(f, next);

                if (riggedMeshStruct.isSeam(a, b))
                    seamEdges.add(RiggedMeshStruct.toEdgeKey(getMovedCorner(f, c), getMovedCorner(f, next)));
            }

        for (int i = 0; i < bevelEdges.size(); i++)
            riggedMeshStruct.setSeam(
                    RiggedMeshStruct.getSeamVertex(bevelEdges.getLong(i), 0),
                    RiggedMeshStruct.getSeamVertex(bevelEdges.getLong(i), 1), false);
    }

    private int findMoved(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {
        return bevelCounts.getInt(riggedMeshStruct.getFaceVertex(faceIndex, corner)) > 0
                ? movedVertices.indexOf(getMovedCorner(faceIndex, corner))
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private void resolveMovedOffset(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner, int movedIndex) {

        offset.set(0f, 0f, 0f);

        if (movedIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int base = movedIndex * EngineSetting.AXIS_COUNT;

        offset.set(
                movedPositions.getFloat(base) - riggedMeshStruct.getX(vertexIndex),
                movedPositions.getFloat(base + EngineSetting.AXIS_Y) - riggedMeshStruct.getY(vertexIndex),
                movedPositions.getFloat(base + EngineSetting.AXIS_Z) - riggedMeshStruct.getZ(vertexIndex));
    }

    private int getMovedCorner(int faceIndex, int corner) {
        return cornerVertices.getInt(faceIndex * RenderSetting.QUAD_VERTEX_COUNT + corner);
    }

    // Slide \\

    private void collectRails(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        IntArrayList mirrorVertices = characterEditorManager.getMirrorVertices();

        slideVertices.clear();
        leftRails.clear();
        rightRails.clear();
        slideFlags.clear();
        slideFlags.size(riggedMeshStruct.getVertexCount());

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {

            if (!characterMeshDocumentInstance.isSelected(v) || slideFlags.getBoolean(v))
                continue;

            int next = findLoopNeighbour(characterMeshDocumentInstance, v);

            if (next == EngineSetting.INDEX_NOT_FOUND)
                continue;

            walkRails(characterMeshDocumentInstance, v, next);

            if (mirrorVertices == null)
                continue;

            int twin = mirrorVertices.getInt(v);
            int twinNext = mirrorVertices.getInt(next);

            if (twin != EngineSetting.INDEX_NOT_FOUND && twinNext != EngineSetting.INDEX_NOT_FOUND
                    && !slideFlags.getBoolean(twin) && !slideFlags.getBoolean(twinNext))
                walkRails(characterMeshDocumentInstance, twinNext, twin);
        }
    }

    private int findLoopNeighbour(CharacterMeshDocumentInstance characterMeshDocumentInstance, int vertexIndex) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        for (int i = faceStarts.getInt(vertexIndex); i < faceStarts.getInt(vertexIndex + 1); i++) {

            int next = getNeighbour(riggedMeshStruct, vertexFaces.getInt(i), vertexIndex, true);

            if (next != vertexIndex && characterMeshDocumentInstance.isSelected(next))
                return next;

            int previous = getNeighbour(riggedMeshStruct, vertexFaces.getInt(i), vertexIndex, false);

            if (previous != vertexIndex && characterMeshDocumentInstance.isSelected(previous))
                return previous;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void walkRails(CharacterMeshDocumentInstance characterMeshDocumentInstance, int from, int to) {

        slideQueue.clear();
        slideQueue.add(from);
        slideQueue.add(to);

        while (!slideQueue.isEmpty()) {

            int end = slideQueue.popInt();
            int start = slideQueue.popInt();

            addRails(characterMeshDocumentInstance, start, start, end);
            addRails(characterMeshDocumentInstance, end, start, end);
            queueNext(characterMeshDocumentInstance, end, start, true);
            queueNext(characterMeshDocumentInstance, start, end, false);
        }
    }

    private void queueNext(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int vertexIndex,
            int from,
            boolean forward) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        for (int i = faceStarts.getInt(vertexIndex); i < faceStarts.getInt(vertexIndex + 1); i++)
            for (int end = 0; end < EngineSetting.POINTS_PER_SEGMENT; end++) {

                int next = getNeighbour(riggedMeshStruct, vertexFaces.getInt(i), vertexIndex, end == 1);

                if (next == from || next == vertexIndex || slideFlags.getBoolean(next)
                        || !characterMeshDocumentInstance.isSelected(next))
                    continue;

                slideFlags.set(next, true);
                slideQueue.add(forward ? vertexIndex : next);
                slideQueue.add(forward ? next : vertexIndex);
            }
    }

    private void addRails(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int vertexIndex,
            int from,
            int to) {

        slideFlags.set(vertexIndex, true);

        if (slideVertices.contains(vertexIndex))
            return;

        long edgeKey = RiggedMeshStruct.toEdgeKey(from, to);
        int left = findRail(characterMeshDocumentInstance, vertexIndex, edge2FaceA.get(edgeKey), from, to);
        int right = findRail(characterMeshDocumentInstance, vertexIndex, edge2FaceB.get(edgeKey), from, to);
        boolean straight = runs(characterMeshDocumentInstance.getMesh(), edge2FaceA.get(edgeKey), from, to);

        slideVertices.add(vertexIndex);
        leftRails.add(straight ? left : right);
        rightRails.add(straight ? right : left);
    }

    private int findRail(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int vertexIndex,
            int faceIndex,
            int from,
            int to) {

        if (faceIndex < 0)
            return EngineSetting.INDEX_NOT_FOUND;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int previous = getNeighbour(riggedMeshStruct, faceIndex, vertexIndex, false);
        int next = getNeighbour(riggedMeshStruct, faceIndex, vertexIndex, true);
        int other = vertexIndex == from ? to : from;
        int found = previous == other ? next : previous;

        return found != vertexIndex && !characterMeshDocumentInstance.isSelected(found)
                ? found
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean slide(RiggedMeshStruct riggedMeshStruct, float amount) {

        boolean slides = false;

        movedVertices.clear();
        movedPositions.clear();

        for (int i = 0; i < slideVertices.size(); i++) {

            int vertexIndex = slideVertices.getInt(i);
            int target = amount > 0f ? leftRails.getInt(i) : rightRails.getInt(i);
            int other = amount > 0f ? rightRails.getInt(i) : leftRails.getInt(i);

            slides |= target != EngineSetting.INDEX_NOT_FOUND || other != EngineSetting.INDEX_NOT_FOUND;

            if (target == EngineSetting.INDEX_NOT_FOUND)
                continue;

            float share = Math.min(Math.abs(amount), 1f);

            slideUVs(riggedMeshStruct, vertexIndex, target, other, share);
            resolveOffset(riggedMeshStruct, vertexIndex, target, rail);
            offset.set(rail).multiply(share);
            holdMoved(riggedMeshStruct, vertexIndex, vertexIndex);
        }

        for (int i = 0; i < movedVertices.size(); i++)
            CharacterMeshUtility.setRoundedPosition(
                    riggedMeshStruct,
                    movedVertices.getInt(i),
                    movedPositions.getFloat(i * EngineSetting.AXIS_COUNT),
                    movedPositions.getFloat(i * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y),
                    movedPositions.getFloat(i * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z));

        return slides;
    }

    private void slideUVs(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int target, int other, float share) {

        float back = other != EngineSetting.INDEX_NOT_FOUND
                ? -share * resolveLength(riggedMeshStruct, vertexIndex, target)
                        / Math.max(
                                CharacterEditorSetting.CHARACTER_RESHAPE_EPSILON,
                                resolveLength(riggedMeshStruct, vertexIndex, other))
                : 0f;

        for (int i = faceStarts.getInt(vertexIndex); i < faceStarts.getInt(vertexIndex + 1); i++) {

            int face = vertexFaces.getInt(i);

            if (!riggedMeshStruct.hasAuthoredUVs(face))
                continue;

            int corner = findCorner(riggedMeshStruct, face, vertexIndex);
            int toward = findCorner(riggedMeshStruct, face, target);
            int away = other != EngineSetting.INDEX_NOT_FOUND
                    ? findCorner(riggedMeshStruct, face, other)
                    : EngineSetting.INDEX_NOT_FOUND;

            if (toward != EngineSetting.INDEX_NOT_FOUND)
                shiftUV(riggedMeshStruct, face, corner, toward, share);
            else if (away != EngineSetting.INDEX_NOT_FOUND)
                shiftUV(riggedMeshStruct, face, corner, away, back);
        }
    }

    private void shiftUV(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner, int toward, float share) {

        float u = riggedMeshStruct.getFaceU(faceIndex, corner);
        float v = riggedMeshStruct.getFaceV(faceIndex, corner);

        riggedMeshStruct.setFaceUV(
                faceIndex,
                corner,
                u + (riggedMeshStruct.getFaceU(faceIndex, toward) - u) * share,
                v + (riggedMeshStruct.getFaceV(faceIndex, toward) - v) * share);
    }

    // Faces \\

    private void indexFaces(RiggedMeshStruct riggedMeshStruct) {

        int vertexCount = riggedMeshStruct.getVertexCount();

        edge2FaceA.clear();
        edge2FaceB.clear();
        clear(faceStarts, vertexCount + 1);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int vertexIndex = riggedMeshStruct.getFaceVertex(f, c);

                faceStarts.set(vertexIndex + 1, faceStarts.getInt(vertexIndex + 1) + 1);
                addEdgeFace(toEdgeKey(riggedMeshStruct, f, c), f);
            }

        for (int v = 0; v < vertexCount; v++)
            faceStarts.set(v + 1, faceStarts.getInt(v + 1) + faceStarts.getInt(v));

        clear(vertexFaces, faceStarts.getInt(vertexCount));
        clear(inwardCounts, vertexCount);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int vertexIndex = riggedMeshStruct.getFaceVertex(f, c);
                int filled = inwardCounts.getInt(vertexIndex);

                vertexFaces.set(faceStarts.getInt(vertexIndex) + filled, f);
                inwardCounts.set(vertexIndex, filled + 1);
            }
    }

    private void addEdgeFace(long edgeKey, int faceIndex) {
        if (!edge2FaceA.containsKey(edgeKey))
            edge2FaceA.put(edgeKey, faceIndex);
        else
            edge2FaceB.put(
                    edgeKey,
                    edge2FaceB.containsKey(edgeKey) ? CharacterEditorSetting.CHARACTER_RESHAPE_CROWDED : faceIndex);
    }

    private long toEdgeKey(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {
        return RiggedMeshStruct.toEdgeKey(
                riggedMeshStruct.getFaceVertex(faceIndex, corner),
                riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, corner)));
    }

    private int findCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (riggedMeshStruct.getFaceVertex(faceIndex, c) == vertexIndex)
                return c;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int findEdgeCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, long edgeKey) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (toEdgeKey(riggedMeshStruct, faceIndex, c) == edgeKey)
                return c;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int getNeighbour(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex, boolean next) {

        int corners = riggedMeshStruct.getFaceCornerCount(faceIndex);
        int corner = findCorner(riggedMeshStruct, faceIndex, vertexIndex);

        return riggedMeshStruct.getFaceVertex(
                faceIndex, next ? (corner + 1) % corners : (corner + corners - 1) % corners);
    }

    private boolean runs(RiggedMeshStruct riggedMeshStruct, int faceIndex, int from, int to) {
        return getNeighbour(riggedMeshStruct, faceIndex, from, true) == to;
    }

    // Texture Coordinates \\

    private void resolveCornerUV(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {

        int corners = riggedMeshStruct.getFaceCornerCount(faceIndex);
        int next = (corner + 1) % corners;
        int previous = (corner + corners - 1) % corners;
        int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, corner);

        resolveOffset(riggedMeshStruct, vertexIndex, riggedMeshStruct.getFaceVertex(faceIndex, next), edge);
        resolveOffset(riggedMeshStruct, vertexIndex, riggedMeshStruct.getFaceVertex(faceIndex, previous), rail);

        float ee = edge.lengthSquared();
        float rr = rail.lengthSquared();
        float er = edge.x * rail.x + edge.y * rail.y + edge.z * rail.z;
        float eo = edge.x * offset.x + edge.y * offset.y + edge.z * offset.z;
        float ro = rail.x * offset.x + rail.y * offset.y + rail.z * offset.z;
        float determinant = ee * rr - er * er;
        float alongNext = determinant > 0f ? (eo * rr - ro * er) / determinant : 0f;
        float alongPrevious = determinant > 0f ? (ro * ee - eo * er) / determinant : 0f;
        float u = riggedMeshStruct.getFaceU(faceIndex, corner);
        float v = riggedMeshStruct.getFaceV(faceIndex, corner);

        cornerUVs[corner * EngineSetting.VECTOR2_COMPONENT_COUNT] = u
                + (riggedMeshStruct.getFaceU(faceIndex, next) - u) * alongNext
                + (riggedMeshStruct.getFaceU(faceIndex, previous) - u) * alongPrevious;
        cornerUVs[corner * EngineSetting.VECTOR2_COMPONENT_COUNT + 1] = v
                + (riggedMeshStruct.getFaceV(faceIndex, next) - v) * alongNext
                + (riggedMeshStruct.getFaceV(faceIndex, previous) - v) * alongPrevious;
    }

    private void writeCornerUV(RiggedMeshStruct riggedMeshStruct, int fromCorner, int faceIndex, int corner) {
        riggedMeshStruct.setFaceUV(
                faceIndex,
                corner,
                cornerUVs[fromCorner * EngineSetting.VECTOR2_COMPONENT_COUNT],
                cornerUVs[fromCorner * EngineSetting.VECTOR2_COMPONENT_COUNT + 1]);
    }

    private void copyUV(RiggedMeshStruct riggedMeshStruct, int fromFace, int fromCorner, int faceIndex, int corner) {
        riggedMeshStruct.setFaceUV(
                faceIndex,
                corner,
                riggedMeshStruct.getFaceU(fromFace, fromCorner),
                riggedMeshStruct.getFaceV(fromFace, fromCorner));
    }

    // Utility \\

    private void resolveDirection(RiggedMeshStruct riggedMeshStruct, int from, int to, Vector3 out) {

        resolveOffset(riggedMeshStruct, from, to, out);

        if (out.lengthSquared() > 0f)
            out.normalize();
    }

    private void resolveOffset(RiggedMeshStruct riggedMeshStruct, int from, int to, Vector3 out) {
        out.set(
                riggedMeshStruct.getX(to) - riggedMeshStruct.getX(from),
                riggedMeshStruct.getY(to) - riggedMeshStruct.getY(from),
                riggedMeshStruct.getZ(to) - riggedMeshStruct.getZ(from));
    }

    private float resolveLength(RiggedMeshStruct riggedMeshStruct, int from, int to) {

        float dx = riggedMeshStruct.getX(to) - riggedMeshStruct.getX(from);
        float dy = riggedMeshStruct.getY(to) - riggedMeshStruct.getY(from);
        float dz = riggedMeshStruct.getZ(to) - riggedMeshStruct.getZ(from);

        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private void clear(IntArrayList list, int size) {

        list.clear();
        list.size(size);
    }

    private void clear(FloatArrayList list, int size) {

        list.clear();
        list.size(size);
    }

    // Accessible \\

    boolean isReshaping() {
        return reshapeCharacterMeshDocumentInstance != null;
    }

    IntArrayList getSlideVertices() {
        return slideVertices;
    }

    int getRail(int index, boolean left) {
        return left ? leftRails.getInt(index) : rightRails.getInt(index);
    }
}

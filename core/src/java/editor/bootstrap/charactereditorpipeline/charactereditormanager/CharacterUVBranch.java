package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSelection;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorTransform;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterUnwrapUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.toolpipeline.tool.TypedNumberStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterUVBranch extends BranchPackage {

    /*
     * Every UV edit of the part open, as Blender's UV Editing workspace makes them. The faces the UV Editor shows are
     * those whose four vertices are selected, or the whole part's when none is; its own selection is of face corners, a
     * pick taking every corner of the same vertex at the same place. Seams are marked on the edges between selected
     * vertices, or found from the UV islands already laid. Unwrap lays each island of the faces shown, cut apart by the
     * seams, flat by least squares conformal mapping, then evens their scale and packs them into the tile. Pack,
     * Average Scale, Stitch (an island carried onto its neighbour across the seam and its corners welded there), Pin,
     * Unpin and the flips work on the islands or corners selected; the Move, Rotate and Scale tools drag the selected
     * corners about their centre. Every change to the mesh is one undo step of the part's history; selecting is not.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterMeshBranch characterMeshBranch;

    // Scratch
    private IntArrayList faceScratch;
    private IntArrayList cornerScratch;
    private float pivotU;
    private float pivotV;

    // Transform
    private CharacterMeshDocumentInstance transformCharacterMeshDocumentInstance;
    private IntArrayList transformCorners;
    private FloatArrayList transformStart;
    private float transformPivotU;
    private float transformPivotV;
    private float grabU;
    private float grabV;
    private CharacterEditorTransform transform;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.faceScratch = new IntArrayList();
        this.cornerScratch = new IntArrayList();

        // Transform
        this.transformCorners = new IntArrayList();
        this.transformStart = new FloatArrayList();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
    }

    // Keys \\

    boolean handles(String keyName) {
        return switch (keyName) {
            case CharacterEditorSetting.UV_KEY_MARK_SEAM,
                    CharacterEditorSetting.UV_KEY_CLEAR_SEAM,
                    CharacterEditorSetting.UV_KEY_SEAMS_FROM_ISLANDS,
                    CharacterEditorSetting.UV_KEY_UNWRAP,
                    CharacterEditorSetting.UV_KEY_PACK,
                    CharacterEditorSetting.UV_KEY_AVERAGE_SCALE,
                    CharacterEditorSetting.UV_KEY_STITCH,
                    CharacterEditorSetting.UV_KEY_PIN,
                    CharacterEditorSetting.UV_KEY_UNPIN,
                    CharacterEditorSetting.UV_KEY_FLIP_U,
                    CharacterEditorSetting.UV_KEY_FLIP_V,
                    CharacterEditorSetting.UV_KEY_SELECT_ALL,
                    CharacterEditorSetting.UV_KEY_DESELECT_ALL,
                    CharacterEditorSetting.UV_KEY_INVERT,
                    CharacterEditorSetting.UV_KEY_SELECT_LINKED,
                    CharacterEditorSetting.UV_KEY_CENTER -> true;
            default -> false;
        };
    }

    void act(String key) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || isTransforming())
            return;

        switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.UV_KEY_MARK_SEAM -> markSeams(characterMeshDocumentInstance, true);
            case CharacterEditorSetting.UV_KEY_CLEAR_SEAM -> markSeams(characterMeshDocumentInstance, false);
            case CharacterEditorSetting.UV_KEY_SEAMS_FROM_ISLANDS -> seamsFromIslands(characterMeshDocumentInstance);
            case CharacterEditorSetting.UV_KEY_UNWRAP -> unwrap(characterMeshDocumentInstance);
            case CharacterEditorSetting.UV_KEY_PACK -> pack(characterMeshDocumentInstance);
            case CharacterEditorSetting.UV_KEY_AVERAGE_SCALE -> averageScale(characterMeshDocumentInstance);
            case CharacterEditorSetting.UV_KEY_STITCH -> stitch(characterMeshDocumentInstance);
            case CharacterEditorSetting.UV_KEY_PIN -> pin(characterMeshDocumentInstance, true);
            case CharacterEditorSetting.UV_KEY_UNPIN -> pin(characterMeshDocumentInstance, false);
            case CharacterEditorSetting.UV_KEY_FLIP_U -> flip(characterMeshDocumentInstance, 0);
            case CharacterEditorSetting.UV_KEY_FLIP_V -> flip(characterMeshDocumentInstance, 1);
            case CharacterEditorSetting.UV_KEY_SELECT_ALL -> selectAll(characterMeshDocumentInstance, false);
            case CharacterEditorSetting.UV_KEY_DESELECT_ALL -> clearSelection(characterMeshDocumentInstance);
            case CharacterEditorSetting.UV_KEY_INVERT -> selectAll(characterMeshDocumentInstance, true);
            case CharacterEditorSetting.UV_KEY_SELECT_LINKED -> selectLinked(characterMeshDocumentInstance);
            default -> {
            }
        }
    }

    // Properties \\

    void buildPropertyRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || !resolveCenter(characterMeshDocumentInstance)) {
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.UV_MESSAGE_NO_CORNERS));
            return;
        }

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.UV_HEADER_SELECTED + cornerScratch.size()));

        for (int axis = 0; axis < CharacterEditorSetting.UV_CENTER_LABELS.length; axis++) {

            String key = CharacterViewUtility.toKey(CharacterEditorSetting.UV_KEY_CENTER, axis);

            rows.add(
                    CharacterViewRowStruct.number(
                            key, CharacterEditorSetting.UV_CENTER_LABELS[axis], getValueText(key)));
        }
    }

    String getValueText(String key) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || !resolveCenter(characterMeshDocumentInstance))
            return "";

        return CharacterViewUtility.formatNumber(CharacterViewUtility.getKeyIndex(key) == 0 ? pivotU : pivotV);
    }

    boolean isValueValid(String key, String text) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        return characterMeshDocumentInstance != null && !isTransforming() && CharacterViewUtility.isNumber(text)
                && resolveCenter(characterMeshDocumentInstance);
    }

    void setValue(String key, String text) {
        if (isValueValid(key, text))
            moveCenter(CharacterViewUtility.getKeyIndex(key), CharacterViewUtility.parseNumber(text));
    }

    void step(String key, int direction) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        if (characterMeshDocumentInstance == null || isTransforming() || !resolveCenter(characterMeshDocumentInstance))
            return;

        int axis = CharacterViewUtility.getKeyIndex(key);

        moveCenter(axis, (axis == 0 ? pivotU : pivotV) + direction * CharacterEditorSetting.UV_CENTER_STEP);
    }

    private void moveCenter(int axis, float value) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();
        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        float offset = value - (axis == 0 ? pivotU : pivotV);

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int i = 0; i < cornerScratch.size(); i++) {

            int corner = cornerScratch.getInt(i);

            setUV(riggedMeshStruct, corner, getU(riggedMeshStruct, corner) + (axis == 0 ? offset : 0f),
                    getV(riggedMeshStruct, corner) + (axis == 1 ? offset : 0f));
        }

        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private boolean resolveCenter(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectSelectedCorners(characterMeshDocumentInstance, cornerScratch);

        if (cornerScratch.isEmpty())
            return false;

        this.pivotU = 0f;
        this.pivotV = 0f;

        for (int i = 0; i < cornerScratch.size(); i++) {
            pivotU += getU(riggedMeshStruct, cornerScratch.getInt(i));
            pivotV += getV(riggedMeshStruct, cornerScratch.getInt(i));
        }

        this.pivotU /= cornerScratch.size();
        this.pivotV /= cornerScratch.size();

        return true;
    }

    // Faces \\

    void collectShownFaces(CharacterMeshDocumentInstance characterMeshDocumentInstance, IntArrayList faces) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        boolean whole = !hasMeshSelection(characterMeshDocumentInstance);

        faces.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (isShown(characterMeshDocumentInstance, f, whole))
                faces.add(f);
    }

    private void collectWorkedFaces(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            IntArrayList faces) {

        collectShownFaces(characterMeshDocumentInstance, faces);

        if (hasMeshSelection(characterMeshDocumentInstance))
            return;

        int worked = 0;

        for (int i = 0; i < faces.size(); i++)
            if (isAnyCornerSelected(characterMeshDocumentInstance, faces.getInt(i)))
                faces.set(worked++, faces.getInt(i));

        faces.size(worked);
    }

    private boolean isAnyCornerSelected(CharacterMeshDocumentInstance characterMeshDocumentInstance, int faceIndex) {

        for (int c = 0; c < characterMeshDocumentInstance.getMesh().getFaceCornerCount(faceIndex); c++)
            if (characterMeshDocumentInstance.isCornerSelected(faceIndex, c))
                return true;

        return false;
    }

    private boolean hasMeshSelection(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        return characterMeshDocumentInstance.getSelection().contains(true);
    }

    private boolean isShown(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int faceIndex,
            boolean whole) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, c);

            if (!whole && !characterMeshDocumentInstance.isSelected(vertexIndex)
                    || characterMeshDocumentInstance.isHidden(vertexIndex))
                return false;
        }

        return true;
    }

    // Seams \\

    private void markSeams(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean seam) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int changed = 0;

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int vertexA = riggedMeshStruct.getFaceVertex(f, c);
                int vertexB = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                if (!isEdgeSelected(characterMeshDocumentInstance, vertexA, vertexB)
                        || riggedMeshStruct.isSeam(vertexA, vertexB) == seam)
                    continue;

                riggedMeshStruct.setSeam(vertexA, vertexB, seam);
                changed++;
            }

        finish(
                characterMeshDocumentInstance, changed, CharacterEditorSetting.UV_MESSAGE_NO_EDGES,
                seam
                        ? CharacterEditorSetting.UV_MESSAGE_SEAMS_MARKED
                        : CharacterEditorSetting.UV_MESSAGE_SEAMS_CLEARED);
    }

    private boolean isEdgeSelected(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int vertexA,
            int vertexB) {
        return characterMeshDocumentInstance.isSelected(vertexA) && characterMeshDocumentInstance.isSelected(vertexB)
                && !characterMeshDocumentInstance.isHidden(vertexA) && !characterMeshDocumentInstance.isHidden(vertexB);
    }

    private void seamsFromIslands(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectShownFaces(characterMeshDocumentInstance, faceScratch);

        int[] islands = new int[faceScratch.size()];
        Long2IntOpenHashMap edge2Face = new Long2IntOpenHashMap();
        int changed = 0;

        resolveIslands(riggedMeshStruct, faceScratch, true, islands);
        edge2Face.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int i = 0; i < faceScratch.size(); i++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceScratch.getInt(i)); c++) {

                int vertexA = riggedMeshStruct.getFaceVertex(faceScratch.getInt(i), c);
                int vertexB = riggedMeshStruct.getFaceVertex(
                        faceScratch.getInt(i), riggedMeshStruct.getNextCorner(faceScratch.getInt(i), c));
                long edgeKey = RiggedMeshStruct.toEdgeKey(vertexA, vertexB);
                int other = edge2Face.putIfAbsent(edgeKey, i);

                if (other == EngineSetting.INDEX_NOT_FOUND || islands[other] == islands[i]
                        || riggedMeshStruct.isSeam(vertexA, vertexB))
                    continue;

                riggedMeshStruct.setSeam(vertexA, vertexB, true);
                changed++;
            }

        finish(
                characterMeshDocumentInstance, changed, CharacterEditorSetting.UV_MESSAGE_NO_ISLAND_EDGES,
                CharacterEditorSetting.UV_MESSAGE_SEAMS_MARKED);
    }

    // Unwrap \\

    private void unwrap(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectWorkedFaces(characterMeshDocumentInstance, faceScratch);

        if (faceScratch.isEmpty()) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.UV_MESSAGE_NO_FACES);
            return;
        }

        int[] islands = new int[faceScratch.size()];
        ObjectArrayList<IntArrayList> islandFaces = groupIslands(
                faceScratch, islands, resolveIslands(riggedMeshStruct, faceScratch, false, islands));
        int failed = 0;

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int i = 0; i < islandFaces.size(); i++)
            if (!CharacterUnwrapUtility.unwrap(riggedMeshStruct, islandFaces.get(i)))
                failed++;

        averageIslands(riggedMeshStruct, islandFaces);
        packIslands(riggedMeshStruct, islandFaces);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(failed == 0
                    ? CharacterEditorSetting.UV_MESSAGE_UNWRAPPED + islandFaces.size()
                    : CharacterEditorSetting.UV_MESSAGE_UNWRAP_FAILED + failed);
    }

    // Islands \\

    int resolveIslands(RiggedMeshStruct riggedMeshStruct, IntArrayList faces, boolean byUV, int[] islands) {

        Long2IntOpenHashMap edge2Corner = new Long2IntOpenHashMap();
        int[] parents = new int[faces.size()];

        edge2Corner.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < parents.length; i++)
            parents[i] = i;

        for (int i = 0; i < faces.size(); i++) {

            int faceIndex = faces.getInt(i);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

                int next = riggedMeshStruct.getNextCorner(faceIndex, c);
                int vertexA = riggedMeshStruct.getFaceVertex(faceIndex, c);
                int vertexB = riggedMeshStruct.getFaceVertex(faceIndex, next);
                int other = edge2Corner.putIfAbsent(
                        RiggedMeshStruct.toEdgeKey(vertexA, vertexB), i * RenderSetting.QUAD_VERTEX_COUNT + c);

                if (other == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                int otherLocal = other / RenderSetting.QUAD_VERTEX_COUNT;
                boolean joined = byUV
                        ? meetsInUV(riggedMeshStruct, faceIndex, faces.getInt(otherLocal), vertexA, vertexB)
                        : !riggedMeshStruct.isSeam(vertexA, vertexB);

                if (joined)
                    union(parents, i, otherLocal);
            }
        }

        int[] root2Island = new int[faces.size()];
        int islandCount = 0;

        Arrays.fill(root2Island, EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < faces.size(); i++) {

            int root = find(parents, i);

            if (root2Island[root] == EngineSetting.INDEX_NOT_FOUND)
                root2Island[root] = islandCount++;

            islands[i] = root2Island[root];
        }

        return islandCount;
    }

    private boolean meetsInUV(RiggedMeshStruct riggedMeshStruct, int faceA, int faceB, int vertexA, int vertexB) {
        return sameUV(
                riggedMeshStruct, faceA, findCorner(riggedMeshStruct, faceA, vertexA), faceB,
                findCorner(riggedMeshStruct, faceB, vertexA))
                && sameUV(
                        riggedMeshStruct, faceA, findCorner(riggedMeshStruct, faceA, vertexB), faceB,
                        findCorner(riggedMeshStruct, faceB, vertexB));
    }

    private boolean sameUV(RiggedMeshStruct riggedMeshStruct, int faceA, int cornerA, int faceB, int cornerB) {
        return Math.abs(riggedMeshStruct.getFaceU(faceA, cornerA) - riggedMeshStruct.getFaceU(faceB, cornerB))
                <= CharacterEditorSetting.UV_WELD_EPSILON
                && Math.abs(riggedMeshStruct.getFaceV(faceA, cornerA) - riggedMeshStruct.getFaceV(faceB, cornerB))
                        <= CharacterEditorSetting.UV_WELD_EPSILON;
    }

    private int findCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (riggedMeshStruct.getFaceVertex(faceIndex, c) == vertexIndex)
                return c;

        return 0;
    }

    private int find(int[] parents, int i) {

        while (parents[i] != i) {
            parents[i] = parents[parents[i]];
            i = parents[i];
        }

        return i;
    }

    private void union(int[] parents, int a, int b) {
        parents[find(parents, a)] = find(parents, b);
    }

    ObjectArrayList<IntArrayList> groupIslands(IntArrayList faces, int[] islands, int islandCount) {

        ObjectArrayList<IntArrayList> islandFaces = new ObjectArrayList<>(islandCount);

        for (int i = 0; i < islandCount; i++)
            islandFaces.add(new IntArrayList());

        for (int i = 0; i < faces.size(); i++)
            islandFaces.get(islands[i]).add(faces.getInt(i));

        return islandFaces;
    }

    private ObjectArrayList<IntArrayList> resolveSelectedIslands(
            CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectShownFaces(characterMeshDocumentInstance, faceScratch);

        int[] islands = new int[faceScratch.size()];
        int islandCount = resolveIslands(riggedMeshStruct, faceScratch, true, islands);
        boolean[] selected = new boolean[islandCount];

        for (int i = 0; i < faceScratch.size(); i++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceScratch.getInt(i)); c++)
                selected[islands[i]] |= characterMeshDocumentInstance.isCornerSelected(faceScratch.getInt(i), c);

        ObjectArrayList<IntArrayList> islandFaces = groupIslands(faceScratch, islands, islandCount);

        for (int i = islandCount - 1; i >= 0; i--)
            if (!selected[i])
                islandFaces.remove(i);

        return islandFaces;
    }

    // Pack \\

    private void pack(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        ObjectArrayList<IntArrayList> islandFaces = resolveSelectedIslands(characterMeshDocumentInstance);

        if (islandFaces.isEmpty()) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.UV_MESSAGE_NO_CORNERS);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        packIslands(characterMeshDocumentInstance.getMesh(), islandFaces);
        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private void packIslands(RiggedMeshStruct riggedMeshStruct, ObjectArrayList<IntArrayList> islandFaces) {

        int count = islandFaces.size();
        float[] bounds = new float[count * CharacterEditorSetting.UV_BOUNDS_FLOATS];

        for (int i = 0; i < count; i++)
            resolveBounds(riggedMeshStruct, islandFaces.get(i), bounds, i * CharacterEditorSetting.UV_BOUNDS_FLOATS);

        float[] placed = new float[count * EngineSetting.VECTOR2_COMPONENT_COUNT];
        float extent = shelve(bounds, placed, 0f);
        float padding = extent * CharacterEditorSetting.UV_PACK_MARGIN;

        extent = shelve(bounds, placed, padding) + padding;

        if (extent <= CharacterEditorSetting.UV_UNWRAP_EPSILON)
            return;

        float scale = 1f / extent;

        for (int i = 0; i < count; i++)
            transformIsland(
                    riggedMeshStruct,
                    islandFaces.get(i),
                    bounds[i * CharacterEditorSetting.UV_BOUNDS_FLOATS + CharacterEditorSetting.UV_BOUNDS_MIN_U],
                    bounds[i * CharacterEditorSetting.UV_BOUNDS_FLOATS + CharacterEditorSetting.UV_BOUNDS_MIN_V],
                    placed[i * EngineSetting.VECTOR2_COMPONENT_COUNT],
                    placed[i * EngineSetting.VECTOR2_COMPONENT_COUNT + 1],
                    scale);
    }

    private float shelve(float[] bounds, float[] placed, float padding) {

        int count = placed.length / EngineSetting.VECTOR2_COMPONENT_COUNT;
        int[] order = new int[count];
        float area = 0f;
        float widest = 0f;

        for (int i = 0; i < count; i++) {
            order[i] = i;
            area += (width(bounds, i) + padding) * (height(bounds, i) + padding);
            widest = Math.max(widest, width(bounds, i) + padding);
        }

        IntArrays.quickSort(order, (a, b) -> Float.compare(height(bounds, b), height(bounds, a)));

        float shelfWidth = Math.max(widest, (float) Math.sqrt(area) * CharacterEditorSetting.UV_PACK_SHELF_WIDTH);
        float x = padding;
        float y = padding;
        float shelfHeight = 0f;
        float usedWidth = 0f;

        for (int i = 0; i < count; i++) {

            int island = order[i];
            float w = width(bounds, island) + padding;
            float h = height(bounds, island) + padding;

            if (x > padding && x + w > shelfWidth + padding) {
                y += shelfHeight;
                x = padding;
                shelfHeight = 0f;
            }

            placed[island * EngineSetting.VECTOR2_COMPONENT_COUNT] = x;
            placed[island * EngineSetting.VECTOR2_COMPONENT_COUNT + 1] = y;
            x += w;
            shelfHeight = Math.max(shelfHeight, h);
            usedWidth = Math.max(usedWidth, x);
        }

        return Math.max(usedWidth, y + shelfHeight);
    }

    private float width(float[] bounds, int island) {
        return bounds[island * CharacterEditorSetting.UV_BOUNDS_FLOATS + CharacterEditorSetting.UV_BOUNDS_MAX_U]
                - bounds[island * CharacterEditorSetting.UV_BOUNDS_FLOATS + CharacterEditorSetting.UV_BOUNDS_MIN_U];
    }

    private float height(float[] bounds, int island) {
        return bounds[island * CharacterEditorSetting.UV_BOUNDS_FLOATS + CharacterEditorSetting.UV_BOUNDS_MAX_V]
                - bounds[island * CharacterEditorSetting.UV_BOUNDS_FLOATS + CharacterEditorSetting.UV_BOUNDS_MIN_V];
    }

    private void transformIsland(
            RiggedMeshStruct riggedMeshStruct,
            IntArrayList faces,
            float fromU,
            float fromV,
            float toU,
            float toV,
            float scale) {
        for (int i = 0; i < faces.size(); i++) {

            int faceIndex = faces.getInt(i);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
                riggedMeshStruct.setFaceUV(
                        faceIndex,
                        c,
                        (riggedMeshStruct.getFaceU(faceIndex, c) - fromU + toU) * scale,
                        (riggedMeshStruct.getFaceV(faceIndex, c) - fromV + toV) * scale);
        }
    }

    private void resolveBounds(RiggedMeshStruct riggedMeshStruct, IntArrayList faces, float[] bounds, int base) {

        bounds[base + CharacterEditorSetting.UV_BOUNDS_MIN_U] = Float.MAX_VALUE;
        bounds[base + CharacterEditorSetting.UV_BOUNDS_MIN_V] = Float.MAX_VALUE;
        bounds[base + CharacterEditorSetting.UV_BOUNDS_MAX_U] = -Float.MAX_VALUE;
        bounds[base + CharacterEditorSetting.UV_BOUNDS_MAX_V] = -Float.MAX_VALUE;

        for (int i = 0; i < faces.size(); i++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faces.getInt(i)); c++) {

                float u = riggedMeshStruct.getFaceU(faces.getInt(i), c);
                float v = riggedMeshStruct.getFaceV(faces.getInt(i), c);

                bounds[base + CharacterEditorSetting.UV_BOUNDS_MIN_U] =
                        Math.min(bounds[base + CharacterEditorSetting.UV_BOUNDS_MIN_U], u);
                bounds[base + CharacterEditorSetting.UV_BOUNDS_MIN_V] =
                        Math.min(bounds[base + CharacterEditorSetting.UV_BOUNDS_MIN_V], v);
                bounds[base + CharacterEditorSetting.UV_BOUNDS_MAX_U] =
                        Math.max(bounds[base + CharacterEditorSetting.UV_BOUNDS_MAX_U], u);
                bounds[base + CharacterEditorSetting.UV_BOUNDS_MAX_V] =
                        Math.max(bounds[base + CharacterEditorSetting.UV_BOUNDS_MAX_V], v);
            }
    }

    // Average Scale \\

    private void averageScale(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        ObjectArrayList<IntArrayList> islandFaces = resolveSelectedIslands(characterMeshDocumentInstance);

        if (islandFaces.isEmpty()) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.UV_MESSAGE_NO_CORNERS);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        averageIslands(characterMeshDocumentInstance.getMesh(), islandFaces);
        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private void averageIslands(RiggedMeshStruct riggedMeshStruct, ObjectArrayList<IntArrayList> islandFaces) {

        int count = islandFaces.size();
        double[] surfaceAreas = new double[count];
        double[] uvAreas = new double[count];
        double surfaceTotal = 0.0;
        double uvTotal = 0.0;

        for (int i = 0; i < count; i++) {

            IntArrayList faces = islandFaces.get(i);

            for (int f = 0; f < faces.size(); f++) {
                surfaceAreas[i] += resolveSurfaceArea(riggedMeshStruct, faces.getInt(f));
                uvAreas[i] += Math.abs(resolveUVArea(riggedMeshStruct, faces.getInt(f)));
            }

            surfaceTotal += surfaceAreas[i];
            uvTotal += uvAreas[i];
        }

        if (surfaceTotal <= CharacterEditorSetting.UV_UNWRAP_EPSILON
                || uvTotal <= CharacterEditorSetting.UV_UNWRAP_EPSILON)
            return;

        float[] bounds = new float[CharacterEditorSetting.UV_BOUNDS_FLOATS];

        for (int i = 0; i < count; i++) {

            if (uvAreas[i] <= CharacterEditorSetting.UV_UNWRAP_EPSILON)
                continue;

            float scale = (float) Math.sqrt(surfaceAreas[i] * uvTotal / surfaceTotal / uvAreas[i]);

            resolveBounds(riggedMeshStruct, islandFaces.get(i), bounds, 0);
            scaleIsland(
                    riggedMeshStruct, islandFaces.get(i),
                    (bounds[CharacterEditorSetting.UV_BOUNDS_MIN_U] + bounds[CharacterEditorSetting.UV_BOUNDS_MAX_U])
                            * EngineSetting.HALF,
                    (bounds[CharacterEditorSetting.UV_BOUNDS_MIN_V] + bounds[CharacterEditorSetting.UV_BOUNDS_MAX_V])
                            * EngineSetting.HALF,
                    scale);
        }
    }

    private void scaleIsland(
            RiggedMeshStruct riggedMeshStruct,
            IntArrayList faces,
            float centerU,
            float centerV,
            float scale) {
        for (int i = 0; i < faces.size(); i++) {

            int faceIndex = faces.getInt(i);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
                riggedMeshStruct.setFaceUV(
                        faceIndex,
                        c,
                        centerU + (riggedMeshStruct.getFaceU(faceIndex, c) - centerU) * scale,
                        centerV + (riggedMeshStruct.getFaceV(faceIndex, c) - centerV) * scale);
        }
    }

    private double resolveSurfaceArea(RiggedMeshStruct riggedMeshStruct, int faceIndex) {
        return resolveTriangleArea(
                riggedMeshStruct, riggedMeshStruct.getFaceVertex(faceIndex, 0),
                riggedMeshStruct.getFaceVertex(faceIndex, 1),
                riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD))
                + resolveTriangleArea(
                        riggedMeshStruct, riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FIRST),
                        riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD),
                        riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH));
    }

    private double resolveTriangleArea(RiggedMeshStruct riggedMeshStruct, int a, int b, int c) {

        double abx = riggedMeshStruct.getX(b) - riggedMeshStruct.getX(a);
        double aby = riggedMeshStruct.getY(b) - riggedMeshStruct.getY(a);
        double abz = riggedMeshStruct.getZ(b) - riggedMeshStruct.getZ(a);
        double acx = riggedMeshStruct.getX(c) - riggedMeshStruct.getX(a);
        double acy = riggedMeshStruct.getY(c) - riggedMeshStruct.getY(a);
        double acz = riggedMeshStruct.getZ(c) - riggedMeshStruct.getZ(a);
        double nx = aby * acz - abz * acy;
        double ny = abz * acx - abx * acz;
        double nz = abx * acy - aby * acx;

        return Math.sqrt(nx * nx + ny * ny + nz * nz) * EngineSetting.HALF_DOUBLE;
    }

    private double resolveUVArea(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        double area = 0.0;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int next = riggedMeshStruct.getNextCorner(faceIndex, c);

            area += riggedMeshStruct.getFaceU(faceIndex, c) * riggedMeshStruct.getFaceV(faceIndex, next)
                    - riggedMeshStruct.getFaceU(faceIndex, next) * riggedMeshStruct.getFaceV(faceIndex, c);
        }

        return area * EngineSetting.HALF_DOUBLE;
    }

    // Stitch \\

    private void stitch(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectShownFaces(characterMeshDocumentInstance, faceScratch);

        int[] islands = new int[faceScratch.size()];
        int islandCount = resolveIslands(riggedMeshStruct, faceScratch, true, islands);
        ObjectArrayList<IntArrayList> islandFaces = groupIslands(faceScratch, islands, islandCount);
        int stitched = 0;

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int island = 0; island < islandCount; island++)
            if (stitchIsland(characterMeshDocumentInstance, islandFaces.get(island), islands, island))
                stitched++;

        finish(
                characterMeshDocumentInstance, stitched, CharacterEditorSetting.UV_MESSAGE_NO_STITCH,
                CharacterEditorSetting.UV_MESSAGE_STITCHED);
    }

    private boolean stitchIsland(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            IntArrayList faces,
            int[] islands,
            int island) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        FloatArrayList pairs = new FloatArrayList();

        cornerScratch.clear();

        for (int i = 0; i < faces.size(); i++) {

            int faceIndex = faces.getInt(i);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

                if (!characterMeshDocumentInstance.isCornerSelected(faceIndex, c))
                    continue;

                int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, c);
                float targetU = 0f;
                float targetV = 0f;
                int targets = 0;

                for (int k = 0; k < faceScratch.size(); k++) {

                    if (islands[k] == island || !riggedMeshStruct.usesVertex(faceScratch.getInt(k), vertexIndex))
                        continue;

                    int corner = findCorner(riggedMeshStruct, faceScratch.getInt(k), vertexIndex);

                    targetU += riggedMeshStruct.getFaceU(faceScratch.getInt(k), corner);
                    targetV += riggedMeshStruct.getFaceV(faceScratch.getInt(k), corner);
                    targets++;
                }

                if (targets == 0)
                    continue;

                pairs.add(riggedMeshStruct.getFaceU(faceIndex, c));
                pairs.add(riggedMeshStruct.getFaceV(faceIndex, c));
                pairs.add(targetU / targets);
                pairs.add(targetV / targets);
                cornerScratch.add(faceIndex * RenderSetting.QUAD_VERTEX_COUNT + c);
            }
        }

        if (cornerScratch.isEmpty())
            return false;

        layOnto(riggedMeshStruct, faces, pairs);

        for (int i = 0; i < cornerScratch.size(); i++) {

            int corner = cornerScratch.getInt(i);

            riggedMeshStruct.setFaceUV(
                    corner / RenderSetting.QUAD_VERTEX_COUNT, corner % RenderSetting.QUAD_VERTEX_COUNT,
                    pairs.getFloat(i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_TARGET_U),
                    pairs.getFloat(
                            i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_TARGET_V));
        }

        return true;
    }

    private void layOnto(RiggedMeshStruct riggedMeshStruct, IntArrayList faces, FloatArrayList pairs) {

        int count = pairs.size() / CharacterEditorSetting.UV_PAIR_FLOATS;
        double sourceU = 0.0;
        double sourceV = 0.0;
        double targetU = 0.0;
        double targetV = 0.0;

        for (int i = 0; i < count; i++) {
            sourceU += pairs.getFloat(
                    i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_SOURCE_U);
            sourceV += pairs.getFloat(
                    i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_SOURCE_V);
            targetU += pairs.getFloat(
                    i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_TARGET_U);
            targetV += pairs.getFloat(
                    i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_TARGET_V);
        }

        sourceU /= count;
        sourceV /= count;
        targetU /= count;
        targetV /= count;

        double real = 0.0;
        double imaginary = 0.0;
        double norm = 0.0;

        for (int i = 0; i < count; i++) {

            double su =
                    pairs.getFloat(i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_SOURCE_U)
                            - sourceU;
            double sv =
                    pairs.getFloat(i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_SOURCE_V)
                            - sourceV;
            double tu =
                    pairs.getFloat(i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_TARGET_U)
                            - targetU;
            double tv =
                    pairs.getFloat(i * CharacterEditorSetting.UV_PAIR_FLOATS + CharacterEditorSetting.UV_PAIR_TARGET_V)
                            - targetV;

            real += su * tu + sv * tv;
            imaginary += su * tv - sv * tu;
            norm += su * su + sv * sv;
        }

        double a = norm > CharacterEditorSetting.UV_UNWRAP_EPSILON ? real / norm : 1.0;
        double b = norm > CharacterEditorSetting.UV_UNWRAP_EPSILON ? imaginary / norm : 0.0;

        for (int i = 0; i < faces.size(); i++) {

            int faceIndex = faces.getInt(i);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

                double u = riggedMeshStruct.getFaceU(faceIndex, c) - sourceU;
                double v = riggedMeshStruct.getFaceV(faceIndex, c) - sourceV;

                riggedMeshStruct.setFaceUV(
                        faceIndex, c, (float) (a * u - b * v + targetU), (float) (b * u + a * v + targetV));
            }
        }
    }

    // Pins and Flips \\

    private void pin(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean pinned) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectSelectedCorners(characterMeshDocumentInstance, cornerScratch);
        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int i = 0; i < cornerScratch.size(); i++) {

            int corner = cornerScratch.getInt(i);

            riggedMeshStruct.setCornerPinned(
                    corner / RenderSetting.QUAD_VERTEX_COUNT, corner % RenderSetting.QUAD_VERTEX_COUNT, pinned);
        }

        finish(characterMeshDocumentInstance, cornerScratch.size(), CharacterEditorSetting.UV_MESSAGE_NO_CORNERS,
                pinned ? CharacterEditorSetting.UV_MESSAGE_PINNED : CharacterEditorSetting.UV_MESSAGE_UNPINNED);
    }

    private void flip(CharacterMeshDocumentInstance characterMeshDocumentInstance, int axis) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (!resolveCenter(characterMeshDocumentInstance)) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.UV_MESSAGE_NO_CORNERS);
            return;
        }

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int i = 0; i < cornerScratch.size(); i++) {

            int corner = cornerScratch.getInt(i);
            float u = getU(riggedMeshStruct, corner);
            float v = getV(riggedMeshStruct, corner);

            setUV(riggedMeshStruct, corner, axis == 0 ? CharacterEditorSetting.UV_MIRROR_FACTOR * pivotU - u : u,
                    axis == 1 ? CharacterEditorSetting.UV_MIRROR_FACTOR * pivotV - v : v);
        }

        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    // Selection \\

    void collectSelectedCorners(CharacterMeshDocumentInstance characterMeshDocumentInstance, IntArrayList corners) {

        collectShownFaces(characterMeshDocumentInstance, faceScratch);
        corners.clear();

        for (int i = 0; i < faceScratch.size(); i++)
            for (int c = 0; c < characterMeshDocumentInstance.getMesh().getFaceCornerCount(faceScratch.getInt(i)); c++)
                if (characterMeshDocumentInstance.isCornerSelected(faceScratch.getInt(i), c))
                    corners.add(faceScratch.getInt(i) * RenderSetting.QUAD_VERTEX_COUNT + c);
    }

    void pick(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int faceIndex,
            int corner,
            CharacterEditorSelection mode) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int vertexIndex = faceIndex != EngineSetting.INDEX_NOT_FOUND
                ? riggedMeshStruct.getFaceVertex(faceIndex, corner)
                : EngineSetting.INDEX_NOT_FOUND;

        collectShownFaces(characterMeshDocumentInstance, faceScratch);

        if (mode == CharacterEditorSelection.REPLACE)
            characterMeshDocumentInstance.clearCornerSelection();

        if (vertexIndex != EngineSetting.INDEX_NOT_FOUND)
            for (int i = 0; i < faceScratch.size(); i++) {

                int shown = faceScratch.getInt(i);

                if (!riggedMeshStruct.usesVertex(shown, vertexIndex))
                    continue;

                int shownCorner = findCorner(riggedMeshStruct, shown, vertexIndex);

                if (sameUV(riggedMeshStruct, shown, shownCorner, faceIndex, corner))
                    apply(characterMeshDocumentInstance, shown, shownCorner, mode);
            }

        selectionChanged(characterMeshDocumentInstance);
    }

    void box(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            float minU,
            float minV,
            float maxU,
            float maxV,
            CharacterEditorSelection mode) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectShownFaces(characterMeshDocumentInstance, faceScratch);

        if (mode == CharacterEditorSelection.REPLACE)
            characterMeshDocumentInstance.clearCornerSelection();

        for (int i = 0; i < faceScratch.size(); i++) {

            int faceIndex = faceScratch.getInt(i);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

                float u = riggedMeshStruct.getFaceU(faceIndex, c);
                float v = riggedMeshStruct.getFaceV(faceIndex, c);

                if (u >= minU && u <= maxU && v >= minV && v <= maxV)
                    apply(characterMeshDocumentInstance, faceIndex, c, mode);
            }
        }

        selectionChanged(characterMeshDocumentInstance);
    }

    private void apply(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int faceIndex,
            int corner,
            CharacterEditorSelection mode) {
        characterMeshDocumentInstance.setCornerSelected(faceIndex, corner, switch (mode) {
            case REPLACE, ADD -> true;
            case SUBTRACT -> false;
            case TOGGLE -> !characterMeshDocumentInstance.isCornerSelected(faceIndex, corner);
        });
    }

    private void selectAll(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean inverted) {

        collectShownFaces(characterMeshDocumentInstance, faceScratch);

        for (int i = 0; i < faceScratch.size(); i++)
            for (int c = 0; c < characterMeshDocumentInstance.getMesh().getFaceCornerCount(faceScratch.getInt(i)); c++)
                apply(
                        characterMeshDocumentInstance, faceScratch.getInt(i), c,
                        inverted ? CharacterEditorSelection.TOGGLE : CharacterEditorSelection.ADD);

        selectionChanged(characterMeshDocumentInstance);
    }

    void clearSelection(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        characterMeshDocumentInstance.clearCornerSelection();
        selectionChanged(characterMeshDocumentInstance);
    }

    boolean resolveSelectionBounds(CharacterMeshDocumentInstance characterMeshDocumentInstance, Vector4 out) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectSelectedCorners(characterMeshDocumentInstance, cornerScratch);
        out.set(Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE);

        for (int i = 0; i < cornerScratch.size(); i++) {

            float u = getU(riggedMeshStruct, cornerScratch.getInt(i));
            float v = getV(riggedMeshStruct, cornerScratch.getInt(i));

            out.set(Math.min(out.x, u), Math.min(out.y, v), Math.max(out.z, u), Math.max(out.w, v));
        }

        return !cornerScratch.isEmpty();
    }

    private void selectLinked(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        ObjectArrayList<IntArrayList> islandFaces = resolveSelectedIslands(characterMeshDocumentInstance);

        for (int i = 0; i < islandFaces.size(); i++) {

            IntArrayList faces = islandFaces.get(i);

            for (int f = 0; f < faces.size(); f++)
                for (int c = 0; c < characterMeshDocumentInstance.getMesh().getFaceCornerCount(faces.getInt(f)); c++)
                    characterMeshDocumentInstance.setCornerSelected(faces.getInt(f), c, true);
        }

        selectionChanged(characterMeshDocumentInstance);
    }

    private void selectionChanged(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        characterMeshDocumentInstance.markSelectionChanged();
        characterEditorManager.notifyChanged();
    }

    // Transform \\

    boolean beginTransform(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterEditorTransform requested,
            float u,
            float v) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        collectSelectedCorners(characterMeshDocumentInstance, transformCorners);

        if (transformCorners.isEmpty())
            return false;

        transformStart.clear();
        this.transformPivotU = 0f;
        this.transformPivotV = 0f;

        for (int i = 0; i < transformCorners.size(); i++) {

            float cornerU = getU(riggedMeshStruct, transformCorners.getInt(i));
            float cornerV = getV(riggedMeshStruct, transformCorners.getInt(i));

            transformStart.add(cornerU);
            transformStart.add(cornerV);
            transformPivotU += cornerU;
            transformPivotV += cornerV;
        }

        this.transformPivotU /= transformCorners.size();
        this.transformPivotV /= transformCorners.size();
        this.grabU = u;
        this.grabV = v;
        this.transform = requested;
        this.transformCharacterMeshDocumentInstance = characterMeshDocumentInstance;
        characterHistoryBranch.begin(characterMeshDocumentInstance);

        return true;
    }

    void updateTransform(float u, float v, int axis, boolean snap, TypedNumberStruct typedNumberStruct) {

        if (!isTransforming())
            return;

        switch (transform) {
            case ROTATE -> updateRotate(u, v, snap, typedNumberStruct);
            case SCALE -> updateScale(u, v, axis, snap, typedNumberStruct);
            default -> updateGrab(u, v, axis, snap, typedNumberStruct);
        }

        characterMeshBranch.preview(transformCharacterMeshDocumentInstance);
    }

    private void updateGrab(float u, float v, int axis, boolean snap, TypedNumberStruct typedNumberStruct) {

        float moveU = axis == 1 ? 0f : snapValue(u - grabU, CharacterEditorSetting.UV_SNAP_MOVE, snap);
        float moveV = axis == 0 ? 0f : snapValue(v - grabV, CharacterEditorSetting.UV_SNAP_MOVE, snap);

        if (typedNumberStruct.hasValue()) {
            moveU = axis == 1 ? 0f : typedNumberStruct.getValue();
            moveV = axis == 1 ? typedNumberStruct.getValue() : 0f;
        }

        characterEditorManager.showTransformAmount(
                transform, axis, axis == 0 ? moveU : axis == 1 ? moveV : (float) Math.hypot(moveU, moveV),
                CharacterEditorSetting.UV_UNIT_TILES);
        placeCorners(1f, 0f, 1f, 1f, moveU, moveV);
    }

    private void updateRotate(float u, float v, boolean snap, TypedNumberStruct typedNumberStruct) {

        double degrees = Math.toDegrees(
                Math.atan2(v - transformPivotV, u - transformPivotU)
                        - Math.atan2(grabV - transformPivotV, grabU - transformPivotU));
        float turned = typedNumberStruct.hasValue()
                ? typedNumberStruct.getValue()
                : snapValue(
                        (float) Math.IEEEremainder(degrees, EngineSetting.DEGREES_PER_FULL_ROTATION),
                        CharacterEditorSetting.CHARACTER_VIEW_SNAP_DEGREES, snap);
        double angle = Math.toRadians(turned);

        characterEditorManager.showTransformAmount(
                transform, EngineSetting.INDEX_NOT_FOUND, turned, CharacterEditorSetting.CHARACTER_VIEW_UNIT_DEGREES);
        placeCorners((float) Math.cos(angle), (float) Math.sin(angle), 1f, 1f, 0f, 0f);
    }

    private void updateScale(float u, float v, int axis, boolean snap, TypedNumberStruct typedNumberStruct) {

        double start = Math.hypot(grabU - transformPivotU, grabV - transformPivotV);
        float factor = start > CharacterEditorSetting.UV_UNWRAP_EPSILON
                ? (float) (Math.hypot(u - transformPivotU, v - transformPivotV) / start)
                : 1f;

        factor = typedNumberStruct.hasValue()
                ? typedNumberStruct.getValue()
                : snapValue(factor, CharacterEditorSetting.CHARACTER_VIEW_SNAP_SCALE, snap);

        characterEditorManager.showTransformAmount(
                transform, axis, factor, CharacterEditorSetting.CHARACTER_VIEW_UNIT_TIMES);
        placeCorners(1f, 0f, axis == 1 ? 1f : factor, axis == 0 ? 1f : factor, 0f, 0f);
    }

    private float snapValue(float value, float step, boolean snap) {
        return snap ? Math.round(value / step) * step : value;
    }

    private void placeCorners(float cos, float sin, float scaleU, float scaleV, float moveU, float moveV) {

        RiggedMeshStruct riggedMeshStruct = transformCharacterMeshDocumentInstance.getMesh();

        for (int i = 0; i < transformCorners.size(); i++) {

            float du = (transformStart.getFloat(i * EngineSetting.VECTOR2_COMPONENT_COUNT) - transformPivotU) * scaleU;
            float dv = (transformStart.getFloat(i * EngineSetting.VECTOR2_COMPONENT_COUNT + 1) - transformPivotV)
                    * scaleV;

            setUV(
                    riggedMeshStruct, transformCorners.getInt(i), transformPivotU + du * cos - dv * sin + moveU,
                    transformPivotV + du * sin + dv * cos + moveV);
        }
    }

    void endTransform() {

        if (!isTransforming())
            return;

        CharacterMeshDocumentInstance characterMeshDocumentInstance = transformCharacterMeshDocumentInstance;

        this.transformCharacterMeshDocumentInstance = null;
        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    void cancelTransform() {

        if (!isTransforming())
            return;

        CharacterMeshDocumentInstance characterMeshDocumentInstance = transformCharacterMeshDocumentInstance;

        this.transformCharacterMeshDocumentInstance = null;
        characterHistoryBranch.cancel(characterMeshDocumentInstance);
        characterMeshBranch.upload(characterMeshDocumentInstance);
        characterEditorManager.notifyChanged();
    }

    boolean isTransforming() {
        return transformCharacterMeshDocumentInstance != null;
    }

    // Utility \\

    private void finish(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int changed,
            String nothing,
            String done) {

        if (changed == 0) {
            characterHistoryBranch.cancel(characterMeshDocumentInstance);
            characterEditorManager.setStatusMessage(nothing);
            return;
        }

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(done + changed);
    }

    private float getU(RiggedMeshStruct riggedMeshStruct, int corner) {
        return riggedMeshStruct.getFaceU(
                corner / RenderSetting.QUAD_VERTEX_COUNT, corner % RenderSetting.QUAD_VERTEX_COUNT);
    }

    private float getV(RiggedMeshStruct riggedMeshStruct, int corner) {
        return riggedMeshStruct.getFaceV(
                corner / RenderSetting.QUAD_VERTEX_COUNT, corner % RenderSetting.QUAD_VERTEX_COUNT);
    }

    private void setUV(RiggedMeshStruct riggedMeshStruct, int corner, float u, float v) {
        riggedMeshStruct.setFaceUV(
                corner / RenderSetting.QUAD_VERTEX_COUNT, corner % RenderSetting.QUAD_VERTEX_COUNT, u, v);
    }
}

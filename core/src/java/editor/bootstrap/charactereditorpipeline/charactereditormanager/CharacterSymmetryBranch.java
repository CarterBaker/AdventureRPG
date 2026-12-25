package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.util.PackedNormalUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrays;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterSymmetryBranch extends BranchPackage {

    /*
     * Symmetrize, as Blender's and Maya's do: the mesh is cut along the centre plane, the side given up is removed
     * and the side kept is mirrored across x and welded on the plane, so every vertex has an exact twin and every
     * face a mirrored twin, whatever the two sides held before. A face crossing the plane along two edges is cut
     * where they cross it; one crossing it any other way first has its corners on the side it holds fewer of laid on
     * the plane. Twins take their side's weights with each sided bone swapped for its twin (by name, or by its
     * mirrored joint for an unsided chain such as hair), so the rig and every clip stay as they are; sided shape keys
     * swap with their twins and the rest mirror; masks, seams, pins, textures and zones carry over; vertices on the
     * plane take the even blend of their own weights and deltas and their mirror's. UV islands stay whole: one
     * crossing the plane is made symmetric about its own centre line, and one on the kept side is mirrored into the
     * place its twin held on the side removed (the layout that fits it best, separate or shared), so painted maps
     * keep their layout. One undo step.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterSculptBranch characterSculptBranch;
    private CharacterTopologyBranch characterTopologyBranch;
    private CharacterWeightBranch characterWeightBranch;
    private CharacterUVBranch characterUVBranch;

    // Sides
    private float sign;
    private int originalVertexCount;
    private int twinStart;
    private IntArrayList originalTwins;
    private IntArrayList twins;
    private int[] twinBones;
    private BooleanArrayList unmatchedBones;
    private int unmatchedCount;

    // Cut
    private Long2IntOpenHashMap edge2Cut;
    private int cutCount;
    private int laidCount;

    // Faces
    private BooleanArrayList faceFlags;
    private IntArrayList faceIslands;
    private IntArrayList faceTwins;
    private IntArrayList faceScratch;

    // Islands
    private BooleanArrayList islandKept;
    private BooleanArrayList islandRemoved;
    private int overlapCount;
    private float axisNU;
    private float axisNV;
    private float axisOffset;
    private float axisGlide;
    private float shiftU;
    private float shiftV;

    // Removed Corners
    private IntArrayList vertex2FirstCorner;
    private IntArrayList cornerNext;
    private IntArrayList cornerFaces;
    private IntArrayList cornerIslands;
    private IntArrayList cornerTextures;
    private FloatArrayList cornerUVs;

    // Fit
    private Int2IntOpenHashMap island2Votes;
    private FloatArrayList pairUVs;
    private FloatArrayList fitV;

    // Morphs
    private Int2IntOpenHashMap vertex2EntryA;
    private Int2IntOpenHashMap vertex2EntryB;
    private IntArrayList centreVertices;
    private IntOpenHashSet centreSet;

    // Internal \\

    @Override
    protected void create() {

        // Sides
        this.originalTwins = new IntArrayList();
        this.twins = new IntArrayList();
        this.twinBones = new int[0];
        this.unmatchedBones = new BooleanArrayList();

        // Cut
        this.edge2Cut = new Long2IntOpenHashMap();
        this.edge2Cut.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        // Faces
        this.faceFlags = new BooleanArrayList();
        this.faceIslands = new IntArrayList();
        this.faceTwins = new IntArrayList();
        this.faceScratch = new IntArrayList();

        // Islands
        this.islandKept = new BooleanArrayList();
        this.islandRemoved = new BooleanArrayList();

        // Removed Corners
        this.vertex2FirstCorner = new IntArrayList();
        this.cornerNext = new IntArrayList();
        this.cornerFaces = new IntArrayList();
        this.cornerIslands = new IntArrayList();
        this.cornerTextures = new IntArrayList();
        this.cornerUVs = new FloatArrayList();

        // Fit
        this.island2Votes = new Int2IntOpenHashMap();
        this.pairUVs = new FloatArrayList();
        this.fitV = new FloatArrayList();

        // Morphs
        this.vertex2EntryA = new Int2IntOpenHashMap();
        this.vertex2EntryA.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.vertex2EntryB = new Int2IntOpenHashMap();
        this.vertex2EntryB.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.centreVertices = new IntArrayList();
        this.centreSet = new IntOpenHashSet();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
        this.characterSculptBranch = get(CharacterSculptBranch.class);
        this.characterTopologyBranch = get(CharacterTopologyBranch.class);
        this.characterWeightBranch = get(CharacterWeightBranch.class);
        this.characterUVBranch = get(CharacterUVBranch.class);
    }

    // Symmetrize \\

    void symmetrize(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean positiveToNegative) {

        if (characterMeshDocumentInstance.isEditingShape()) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_TOPOLOGY_SHAPE);
            return;
        }

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        this.sign = positiveToNegative ? 1f : -1f;
        this.originalVertexCount = riggedMeshStruct.getVertexCount();
        this.cutCount = 0;
        this.laidCount = 0;
        this.overlapCount = 0;
        this.unmatchedCount = 0;

        originalTwins.clear();
        originalTwins.addAll(characterSelectionBranch.resolveMirror(characterMeshDocumentInstance));
        characterHistoryBranch.begin(characterMeshDocumentInstance);

        layOnCentre(riggedMeshStruct);
        resolveIslands(riggedMeshStruct);
        recordRemovedCorners(riggedMeshStruct);
        cutAcross(riggedMeshStruct);
        removeSide(riggedMeshStruct);

        int faceCount = riggedMeshStruct.getFaceCount();

        addTwinVertices(riggedMeshStruct);
        mirrorMorphs(riggedMeshStruct);
        addTwinFaces(riggedMeshStruct, faceCount);
        mirrorSeams(riggedMeshStruct);
        mirrorUVs(riggedMeshStruct, faceCount);
        characterSculptBranch.removeOrphans(characterMeshDocumentInstance);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(describe(characterMeshDocumentInstance));
    }

    // Sides \\

    private int classify(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        float x = riggedMeshStruct.getX(vertexIndex) * sign;

        if (x > CharacterEditorSetting.CHARACTER_MESH_CENTER_TOLERANCE)
            return CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT;

        if (x < -CharacterEditorSetting.CHARACTER_MESH_CENTER_TOLERANCE)
            return CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED;

        return CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_CENTRE;
    }

    private void layOnCentre(RiggedMeshStruct riggedMeshStruct) {
        for (int i = 0; i < riggedMeshStruct.getVertexCount(); i++)
            if (classify(riggedMeshStruct, i) == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_CENTRE
                    && riggedMeshStruct.getX(i) != 0f)
                riggedMeshStruct.setPosition(i, 0f, riggedMeshStruct.getY(i), riggedMeshStruct.getZ(i));
    }

    private int countSide(RiggedMeshStruct riggedMeshStruct, int faceIndex, int side) {

        int count = 0;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (classify(riggedMeshStruct, riggedMeshStruct.getFaceVertex(faceIndex, c)) == side)
                count++;

        return count;
    }

    // Islands \\

    private void resolveIslands(RiggedMeshStruct riggedMeshStruct) {

        int faceCount = riggedMeshStruct.getFaceCount();
        int[] islands = new int[faceCount];

        fillFaces(faceCount);

        int islandCount = characterUVBranch.resolveIslands(riggedMeshStruct, faceScratch, true, islands);

        faceIslands.clear();
        faceIslands.addElements(0, islands);
        islandKept.clear();
        islandKept.size(islandCount);
        islandRemoved.clear();
        islandRemoved.size(islandCount);

        for (int f = 0; f < faceCount; f++) {

            int island = islands[f];

            if (countSide(riggedMeshStruct, f, CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT) > 0)
                islandKept.set(island, true);

            if (countSide(riggedMeshStruct, f, CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED) > 0)
                islandRemoved.set(island, true);
        }
    }

    private void fillFaces(int faceCount) {

        faceScratch.clear();

        for (int f = 0; f < faceCount; f++)
            faceScratch.add(f);
    }

    private void recordRemovedCorners(RiggedMeshStruct riggedMeshStruct) {

        vertex2FirstCorner.clear();
        vertex2FirstCorner.size(originalVertexCount);
        cornerNext.clear();
        cornerFaces.clear();
        cornerIslands.clear();
        cornerTextures.clear();
        cornerUVs.clear();

        for (int i = 0; i < originalVertexCount; i++)
            vertex2FirstCorner.set(i, EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (!riggedMeshStruct.hasAuthoredUVs(f))
                continue;

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int vertex = riggedMeshStruct.getFaceVertex(f, c);

                if (classify(riggedMeshStruct, vertex) != CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED)
                    continue;

                cornerNext.add(vertex2FirstCorner.getInt(vertex));
                vertex2FirstCorner.set(vertex, cornerIslands.size());
                cornerFaces.add(f);
                cornerIslands.add(faceIslands.getInt(f));
                cornerTextures.add(riggedMeshStruct.getFaceTexture(f));
                cornerUVs.add(riggedMeshStruct.getFaceU(f, c));
                cornerUVs.add(riggedMeshStruct.getFaceV(f, c));
            }
        }
    }

    // Cut \\

    private void cutAcross(RiggedMeshStruct riggedMeshStruct) {

        edge2Cut.clear();

        boolean crossing = true;

        while (crossing) {

            crossing = false;

            for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

                int kept = countSide(riggedMeshStruct, f, CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT);
                int removed = countSide(riggedMeshStruct, f, CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED);

                if (kept == 0 || removed == 0)
                    continue;

                riggedMeshStruct.setFaceCornerCount(f, RenderSetting.QUAD_VERTEX_COUNT);

                int lead = findCutLead(riggedMeshStruct, f);

                if (lead != EngineSetting.INDEX_NOT_FOUND)
                    cutFace(riggedMeshStruct, f, lead);
                else
                    layMinority(riggedMeshStruct, f, kept, removed);

                crossing = true;
            }
        }
    }

    private int findCutLead(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
            if (sideAt(riggedMeshStruct, faceIndex, c) == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT
                    && sideAt(riggedMeshStruct, faceIndex, c + 1) == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT
                    && sideAt(riggedMeshStruct, faceIndex, c + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP)
                            == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED
                    && sideAt(riggedMeshStruct, faceIndex, c + CharacterEditorSetting.QUAD_PREVIOUS_CORNER_STEP)
                            == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED)
                return c;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int sideAt(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {
        return classify(
                riggedMeshStruct, riggedMeshStruct.getFaceVertex(faceIndex, corner % RenderSetting.QUAD_VERTEX_COUNT));
    }

    private void cutFace(RiggedMeshStruct riggedMeshStruct, int faceIndex, int lead) {

        int c1 = (lead + 1) % RenderSetting.QUAD_VERTEX_COUNT;
        int c2 = (lead + CharacterEditorSetting.QUAD_OPPOSITE_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT;
        int c3 = (lead + CharacterEditorSetting.QUAD_PREVIOUS_CORNER_STEP) % RenderSetting.QUAD_VERTEX_COUNT;
        int v0 = riggedMeshStruct.getFaceVertex(faceIndex, lead);
        int v1 = riggedMeshStruct.getFaceVertex(faceIndex, c1);
        int v2 = riggedMeshStruct.getFaceVertex(faceIndex, c2);
        int v3 = riggedMeshStruct.getFaceVertex(faceIndex, c3);
        float share1 = resolveCrossShare(riggedMeshStruct, v1, v2);
        float share0 = resolveCrossShare(riggedMeshStruct, v0, v3);
        boolean seam1 = riggedMeshStruct.isSeam(v1, v2);
        boolean seam0 = riggedMeshStruct.isSeam(v0, v3);
        int cut1 = resolveCut(riggedMeshStruct, v1, v2, share1);
        int cut0 = resolveCut(riggedMeshStruct, v0, v3, share0);

        if (riggedMeshStruct.hasAuthoredUVs(faceIndex)) {

            float u2 = lerp(riggedMeshStruct.getFaceU(faceIndex, c1), riggedMeshStruct.getFaceU(faceIndex, c2), share1);
            float uv2 =
                    lerp(riggedMeshStruct.getFaceV(faceIndex, c1), riggedMeshStruct.getFaceV(faceIndex, c2), share1);
            float u3 =
                    lerp(riggedMeshStruct.getFaceU(faceIndex, lead), riggedMeshStruct.getFaceU(faceIndex, c3), share0);
            float uv3 =
                    lerp(riggedMeshStruct.getFaceV(faceIndex, lead), riggedMeshStruct.getFaceV(faceIndex, c3), share0);

            riggedMeshStruct.setFaceUV(faceIndex, c2, u2, uv2);
            riggedMeshStruct.setFaceUV(faceIndex, c3, u3, uv3);
        }

        if (seam1)
            riggedMeshStruct.setSeam(v1, cut1, true);

        if (seam0)
            riggedMeshStruct.setSeam(v0, cut0, true);

        riggedMeshStruct.setFaceVertex(faceIndex, c2, cut1);
        riggedMeshStruct.setFaceVertex(faceIndex, c3, cut0);
        riggedMeshStruct.setCornerPinned(faceIndex, c2, false);
        riggedMeshStruct.setCornerPinned(faceIndex, c3, false);
    }

    private float resolveCrossShare(RiggedMeshStruct riggedMeshStruct, int kept, int removed) {

        float from = riggedMeshStruct.getX(kept);

        return from / (from - riggedMeshStruct.getX(removed));
    }

    private int resolveCut(RiggedMeshStruct riggedMeshStruct, int kept, int removed, float share) {

        long edgeKey = RiggedMeshStruct.toEdgeKey(kept, removed);
        int cut = edge2Cut.get(edgeKey);

        if (cut != EngineSetting.INDEX_NOT_FOUND)
            return cut;

        cut = characterTopologyBranch.addBetween(riggedMeshStruct, kept, removed, share);
        riggedMeshStruct.setPosition(cut, 0f, riggedMeshStruct.getY(cut), riggedMeshStruct.getZ(cut));
        edge2Cut.put(edgeKey, cut);
        cutCount++;

        return cut;
    }

    private void layMinority(RiggedMeshStruct riggedMeshStruct, int faceIndex, int kept, int removed) {

        int side =
                kept < removed
                        ? CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT
                        : removed < kept
                        ? CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED
                        : resolveNearerSide(riggedMeshStruct, faceIndex);

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int vertex = riggedMeshStruct.getFaceVertex(faceIndex, c);

            if (classify(riggedMeshStruct, vertex) != side)
                continue;

            riggedMeshStruct.setPosition(vertex, 0f, riggedMeshStruct.getY(vertex), riggedMeshStruct.getZ(vertex));
            laidCount++;
        }
    }

    private int resolveNearerSide(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        float kept = 0f;
        float removed = 0f;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int vertex = riggedMeshStruct.getFaceVertex(faceIndex, c);
            int side = classify(riggedMeshStruct, vertex);

            if (side == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT)
                kept += Math.abs(riggedMeshStruct.getX(vertex));
            else if (side == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED)
                removed += Math.abs(riggedMeshStruct.getX(vertex));
        }

        return kept <= removed
                ? CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT
                : CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED;
    }

    private void removeSide(RiggedMeshStruct riggedMeshStruct) {

        int faceCount = riggedMeshStruct.getFaceCount();
        int kept = 0;

        faceFlags.clear();
        faceFlags.size(faceCount);

        for (int f = 0; f < faceCount; f++) {

            boolean removed =
                    countSide(riggedMeshStruct, f, CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED) > 0;

            faceFlags.set(f, removed);

            if (!removed)
                faceIslands.set(kept++, faceIslands.getInt(f));
        }

        faceIslands.size(kept);
        riggedMeshStruct.removeFaces(faceFlags);
    }

    // Vertices \\

    private void addTwinVertices(RiggedMeshStruct riggedMeshStruct) {

        int vertexCount = riggedMeshStruct.getVertexCount();
        int[] mirrorBones = resolveTwinBones(riggedMeshStruct.getRigHandle());

        this.twinStart = vertexCount;
        twins.clear();
        twins.size(vertexCount);

        for (int i = 0; i < vertexCount; i++) {

            int side = classify(riggedMeshStruct, i);

            if (side == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_REMOVED) {
                twins.set(i, EngineSetting.INDEX_NOT_FOUND);
                continue;
            }

            if (side == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_CENTRE) {
                twins.set(i, i);
                characterWeightBranch.symmetrizeWeights(riggedMeshStruct, i, mirrorBones);
                continue;
            }

            int twin = riggedMeshStruct.duplicateVertex(i);

            noteUnmatched(riggedMeshStruct, i);
            riggedMeshStruct.setPosition(
                    twin, -riggedMeshStruct.getX(i), riggedMeshStruct.getY(i), riggedMeshStruct.getZ(i));
            riggedMeshStruct.setNormal(twin, PackedNormalUtility.mirror(riggedMeshStruct.getNormal(i)));
            characterWeightBranch.copyMirrored(riggedMeshStruct, i, twin, mirrorBones);
            twins.set(i, twin);
        }
    }

    private void noteUnmatched(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {
        for (int i = 0; i < riggedMeshStruct.getInfluenceCount(vertexIndex); i++) {

            int bone = riggedMeshStruct.getInfluenceBone(vertexIndex, i);

            if (twinBones[bone] == bone && !unmatchedBones.getBoolean(bone)
                    && Math.abs(riggedMeshStruct.getRigHandle().getBindWorldMatrix(bone).getM03())
                            > CharacterEditorSetting.CHARACTER_MESH_CENTER_TOLERANCE) {
                unmatchedBones.set(bone, true);
                unmatchedCount++;
            }
        }
    }

    private int[] resolveTwinBones(RigHandle rigHandle) {

        int[] named = characterWeightBranch.resolveMirrorBones(rigHandle);
        int boneCount = named.length;
        float reach = CharacterEditorSetting.CHARACTER_SYMMETRY_BONE_REACH
                * CharacterEditorSetting.CHARACTER_SYMMETRY_BONE_REACH;

        if (twinBones.length < boneCount)
            this.twinBones = new int[boneCount];

        System.arraycopy(named, 0, twinBones, 0, boneCount);
        unmatchedBones.clear();
        unmatchedBones.size(boneCount);

        for (int i = 0; i < boneCount; i++) {

            float x = rigHandle.getBindWorldMatrix(i).getM03();

            if (named[i] != i || Math.abs(x) <= CharacterEditorSetting.CHARACTER_MESH_CENTER_TOLERANCE)
                continue;

            float y = rigHandle.getBindWorldMatrix(i).getM13();
            float z = rigHandle.getBindWorldMatrix(i).getM23();
            float nearest = reach;

            for (int j = 0; j < boneCount; j++) {

                if (j == i || named[j] != j)
                    continue;

                float dx = rigHandle.getBindWorldMatrix(j).getM03() + x;
                float dy = rigHandle.getBindWorldMatrix(j).getM13() - y;
                float dz = rigHandle.getBindWorldMatrix(j).getM23() - z;
                float distance = dx * dx + dy * dy + dz * dz;

                if (distance <= nearest) {
                    nearest = distance;
                    twinBones[i] = j;
                }
            }
        }

        return twinBones;
    }

    // Morphs \\

    private void mirrorMorphs(RiggedMeshStruct riggedMeshStruct) {

        int morphCount = riggedMeshStruct.getMorphCount();

        for (int m = 0; m < morphCount; m++) {

            int twin = resolveTwinMorph(riggedMeshStruct, m);

            if (twin >= m)
                blendCentre(riggedMeshStruct, m, twin);
        }

        for (int m = 0; m < morphCount; m++) {

            int source = resolveTwinMorph(riggedMeshStruct, m);
            int entryCount = riggedMeshStruct.getMorphEntryCount(source);

            for (int e = 0; e < entryCount; e++) {

                int vertex = riggedMeshStruct.getMorphVertex(source, e);

                if (vertex >= twinStart
                        || classify(riggedMeshStruct, vertex) != CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT)
                    continue;

                riggedMeshStruct.addMorphDelta(
                        m,
                        twins.getInt(vertex),
                        -riggedMeshStruct.getMorphDelta(source, e, 0),
                        riggedMeshStruct.getMorphDelta(source, e, 1),
                        riggedMeshStruct.getMorphDelta(source, e, EngineSetting.AXIS_Z));
            }
        }
    }

    private int resolveTwinMorph(RiggedMeshStruct riggedMeshStruct, int morphIndex) {

        int twin = riggedMeshStruct.getMorphIndex(
                CharacterMeshUtility.toMirrorBoneName(riggedMeshStruct.getMorphName(morphIndex)));

        return twin != EngineSetting.INDEX_NOT_FOUND ? twin : morphIndex;
    }

    private void blendCentre(RiggedMeshStruct riggedMeshStruct, int morphA, int morphB) {

        centreVertices.clear();
        centreSet.clear();
        collectCentre(riggedMeshStruct, morphA, vertex2EntryA);
        collectCentre(riggedMeshStruct, morphB, vertex2EntryB);

        float half = CharacterEditorSetting.CHARACTER_SYMMETRY_HALF;

        for (int i = 0; i < centreVertices.size(); i++) {

            int vertex = centreVertices.getInt(i);
            int entryA = vertex2EntryA.get(vertex);
            int entryB = vertex2EntryB.get(vertex);
            float ax = readDelta(riggedMeshStruct, morphA, entryA, EngineSetting.AXIS_X);
            float ay = readDelta(riggedMeshStruct, morphA, entryA, EngineSetting.AXIS_Y);
            float az = readDelta(riggedMeshStruct, morphA, entryA, EngineSetting.AXIS_Z);
            float bx = readDelta(riggedMeshStruct, morphB, entryB, EngineSetting.AXIS_X);
            float by = readDelta(riggedMeshStruct, morphB, entryB, EngineSetting.AXIS_Y);
            float bz = readDelta(riggedMeshStruct, morphB, entryB, EngineSetting.AXIS_Z);
            float x = (ax - bx) * half;
            float y = (ay + by) * half;
            float z = (az + bz) * half;

            writeDelta(riggedMeshStruct, morphA, vertex, entryA, x, y, z);

            if (morphB != morphA)
                writeDelta(riggedMeshStruct, morphB, vertex, entryB, -x, y, z);
        }
    }

    private void collectCentre(RiggedMeshStruct riggedMeshStruct, int morphIndex, Int2IntOpenHashMap vertex2Entry) {

        vertex2Entry.clear();

        for (int e = 0; e < riggedMeshStruct.getMorphEntryCount(morphIndex); e++) {

            int vertex = riggedMeshStruct.getMorphVertex(morphIndex, e);

            if (vertex >= twinStart
                    || classify(riggedMeshStruct, vertex) != CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_CENTRE)
                continue;

            vertex2Entry.put(vertex, e);

            if (centreSet.add(vertex))
                centreVertices.add(vertex);
        }
    }

    private float readDelta(RiggedMeshStruct riggedMeshStruct, int morphIndex, int entry, int axis) {
        return entry != EngineSetting.INDEX_NOT_FOUND ? riggedMeshStruct.getMorphDelta(morphIndex, entry, axis) : 0f;
    }

    private void writeDelta(
            RiggedMeshStruct riggedMeshStruct,
            int morphIndex,
            int vertex,
            int entry,
            float x,
            float y,
            float z) {
        if (entry != EngineSetting.INDEX_NOT_FOUND)
            riggedMeshStruct.setMorphEntryDelta(morphIndex, entry, x, y, z);
        else
            riggedMeshStruct.addMorphDelta(morphIndex, vertex, x, y, z);
    }

    // Faces \\

    private void addTwinFaces(RiggedMeshStruct riggedMeshStruct, int faceCount) {

        faceTwins.clear();
        faceTwins.size(faceCount);

        for (int f = 0; f < faceCount; f++) {

            if (countSide(
                    riggedMeshStruct, f,
                    CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_CENTRE) == riggedMeshStruct.getFaceCornerCount(f)) {
                faceTwins.set(f, EngineSetting.INDEX_NOT_FOUND);
                continue;
            }

            int twin = riggedMeshStruct.addFace(
                    twinCorner(riggedMeshStruct, f, GeometrySetting.QUAD_CORNER_FIRST),
                    twinCorner(riggedMeshStruct, f, GeometrySetting.QUAD_CORNER_SECOND),
                    twinCorner(riggedMeshStruct, f, GeometrySetting.QUAD_CORNER_THIRD),
                    twinCorner(riggedMeshStruct, f, GeometrySetting.QUAD_CORNER_FOURTH),
                    riggedMeshStruct.getFaceTexture(f));

            riggedMeshStruct.copyFaceKind(f, twin);
            riggedMeshStruct.setFaceStamp(
                    twin, CharacterMeshUtility.resolveTwinStamp(riggedMeshStruct, riggedMeshStruct.getFaceStamp(f)));

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(twin); c++)
                riggedMeshStruct.setCornerPinned(twin, c, riggedMeshStruct.isCornerPinned(f, toSourceCorner(c)));

            faceTwins.set(f, twin);
        }
    }

    private int twinCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {
        return twins.getInt(riggedMeshStruct.getFaceVertex(faceIndex, toSourceCorner(corner)));
    }

    private int toSourceCorner(int corner) {
        return (RenderSetting.QUAD_VERTEX_COUNT - corner) % RenderSetting.QUAD_VERTEX_COUNT;
    }

    private void mirrorSeams(RiggedMeshStruct riggedMeshStruct) {

        long[] seams = riggedMeshStruct.getSortedSeams();

        for (int i = 0; i < seams.length; i++) {

            int a = RiggedMeshStruct.getSeamVertex(seams[i], 0);
            int b = RiggedMeshStruct.getSeamVertex(seams[i], 1);

            if (a >= twinStart || b >= twinStart)
                continue;

            int twinA = twins.getInt(a);
            int twinB = twins.getInt(b);

            if (twinA != EngineSetting.INDEX_NOT_FOUND && twinB != EngineSetting.INDEX_NOT_FOUND
                    && (twinA != a || twinB != b))
                riggedMeshStruct.setSeam(twinA, twinB, true);
        }
    }

    // UVs \\

    private void mirrorUVs(RiggedMeshStruct riggedMeshStruct, int faceCount) {

        fillFaces(faceCount);

        ObjectArrayList<IntArrayList> islands = characterUVBranch.groupIslands(
                faceScratch,
                faceIslands.elements(),
                islandKept.size());

        for (int i = 0; i < islands.size(); i++) {

            IntArrayList faces = islands.get(i);

            if (faces.isEmpty())
                continue;

            boolean crossing = islandKept.getBoolean(i) && islandRemoved.getBoolean(i);

            collectPairs(riggedMeshStruct, faces, crossing ? i : resolveTwinIsland(riggedMeshStruct, faces));

            if (crossing && !pairUVs.isEmpty())
                reflectAcrossAxis(riggedMeshStruct, faces);
            else
                placeMirrored(riggedMeshStruct, faces);
        }
    }

    private int resolveTwinIsland(RiggedMeshStruct riggedMeshStruct, IntArrayList faces) {

        island2Votes.clear();

        int best = EngineSetting.INDEX_NOT_FOUND;
        int bestVotes = 0;

        for (int i = 0; i < faces.size(); i++) {

            int record = resolveTwinRecord(riggedMeshStruct, faces.getInt(i));

            if (record == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int island = cornerIslands.getInt(record);
            int votes = island2Votes.addTo(island, 1) + 1;

            if (votes > bestVotes || votes == bestVotes && island < best) {
                best = island;
                bestVotes = votes;
            }
        }

        return best;
    }

    private int resolveTwinRecord(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        int lead = EngineSetting.INDEX_NOT_FOUND;

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT && lead == EngineSetting.INDEX_NOT_FOUND; c++)
            if (resolveFirstCorner(riggedMeshStruct, faceIndex, c) != EngineSetting.INDEX_NOT_FOUND)
                lead = c;

        if (lead == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        for (int r = resolveFirstCorner(riggedMeshStruct, faceIndex, lead); r != EngineSetting.INDEX_NOT_FOUND;
                r = cornerNext.getInt(r))
            if (cornerTextures.getInt(r) == riggedMeshStruct.getFaceTexture(faceIndex)
                    && standsOnTwins(riggedMeshStruct, faceIndex, cornerFaces.getInt(r)))
                return r;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean standsOnTwins(RiggedMeshStruct riggedMeshStruct, int faceIndex, int oldFace) {

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
            if (resolveFirstCorner(riggedMeshStruct, faceIndex, c) != EngineSetting.INDEX_NOT_FOUND
                    && findRecord(riggedMeshStruct, faceIndex, c, oldFace) == EngineSetting.INDEX_NOT_FOUND)
                return false;

        return true;
    }

    private int findRecord(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner, int oldFace) {

        for (int r = resolveFirstCorner(riggedMeshStruct, faceIndex, corner); r != EngineSetting.INDEX_NOT_FOUND;
                r = cornerNext.getInt(r))
            if (cornerFaces.getInt(r) == oldFace)
                return r;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int resolveFirstCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {

        if (!riggedMeshStruct.hasAuthoredUVs(faceIndex))
            return EngineSetting.INDEX_NOT_FOUND;

        int vertex = riggedMeshStruct.getFaceVertex(faceIndex, corner);

        if (vertex >= originalVertexCount
                || classify(riggedMeshStruct, vertex) != CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_KEPT)
            return EngineSetting.INDEX_NOT_FOUND;

        int old = originalTwins.getInt(vertex);

        return old != EngineSetting.INDEX_NOT_FOUND && old < originalVertexCount
                ? vertex2FirstCorner.getInt(old)
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private void collectPairs(RiggedMeshStruct riggedMeshStruct, IntArrayList faces, int island) {

        pairUVs.clear();

        if (island == EngineSetting.INDEX_NOT_FOUND)
            return;

        for (int i = 0; i < faces.size(); i++) {

            int face = faces.getInt(i);
            int record = resolveTwinRecord(riggedMeshStruct, face);

            if (record == EngineSetting.INDEX_NOT_FOUND || cornerIslands.getInt(record) != island)
                continue;

            int oldFace = cornerFaces.getInt(record);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(face); c++) {

                int corner = findRecord(riggedMeshStruct, face, c, oldFace);

                if (corner == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                pairUVs.add(riggedMeshStruct.getFaceU(face, c));
                pairUVs.add(riggedMeshStruct.getFaceV(face, c));
                pairUVs.add(cornerUVs.getFloat(corner * EngineSetting.VECTOR2_COMPONENT_COUNT));
                pairUVs.add(cornerUVs.getFloat(corner * EngineSetting.VECTOR2_COMPONENT_COUNT + 1));
            }
        }
    }

    private void fitReflection(boolean glide) {

        int count = pairUVs.size() / CharacterEditorSetting.UV_PAIR_FLOATS;
        float meanU = 0f;
        float meanV = 0f;

        for (int p = 0; p < pairUVs.size(); p += CharacterEditorSetting.UV_PAIR_FLOATS) {
            meanU += pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_U)
                    - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_U);
            meanV += pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_V)
                    - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_V);
        }

        meanU /= count;
        meanV /= count;

        float uu = 0f;
        float vv = 0f;
        float uv = 0f;

        for (int p = 0; p < pairUVs.size(); p += CharacterEditorSetting.UV_PAIR_FLOATS) {

            float du =
                    pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_U)
                            - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_U) - meanU;
            float dv =
                    pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_V)
                            - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_V) - meanV;

            uu += du * du;
            vv += dv * dv;
            uv += du * dv;
        }

        float spread = CharacterEditorSetting.CHARACTER_SYMMETRY_AXIS_SPREAD_MIN;
        float angle = uu + vv > spread * spread * count
                ? (float) Math.atan2(CharacterEditorSetting.CHARACTER_SYMMETRY_DOUBLE_ANGLE * uv, uu - vv)
                        * CharacterEditorSetting.CHARACTER_SYMMETRY_HALF
                : 0f;

        this.axisNU = (float) Math.cos(angle);
        this.axisNV = (float) Math.sin(angle);

        fitV.clear();

        for (int p = 0; p < pairUVs.size(); p += CharacterEditorSetting.UV_PAIR_FLOATS)
            fitV.add(((pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_U)
                    + pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_U)) * axisNU
                    + (pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_V)
                            + pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_V)) * axisNV)
                    * CharacterEditorSetting.CHARACTER_SYMMETRY_HALF);

        this.axisOffset = median(fitV);
        this.axisGlide = 0f;

        if (!glide)
            return;

        fitV.clear();

        for (int p = 0; p < pairUVs.size(); p += CharacterEditorSetting.UV_PAIR_FLOATS)
            fitV.add((pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_V)
                    - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_V)) * axisNU
                    - (pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_U)
                            - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_U)) * axisNV);

        this.axisGlide = median(fitV);
    }

    private float acrossAxis(float u, float v) {
        return u * axisNU + v * axisNV - axisOffset;
    }

    private float reflectU(float u, float v) {
        return u - CharacterEditorSetting.UV_MIRROR_FACTOR * acrossAxis(u, v) * axisNU - axisGlide * axisNV;
    }

    private float reflectV(float u, float v) {
        return v - CharacterEditorSetting.UV_MIRROR_FACTOR * acrossAxis(u, v) * axisNV + axisGlide * axisNU;
    }

    private void reflectAcrossAxis(RiggedMeshStruct riggedMeshStruct, IntArrayList faces) {

        fitReflection(false);

        for (int i = 0; i < faces.size(); i++) {

            int face = faces.getInt(i);

            if (!riggedMeshStruct.hasAuthoredUVs(face))
                continue;

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(face); c++) {

                float u = riggedMeshStruct.getFaceU(face, c);
                float v = riggedMeshStruct.getFaceV(face, c);
                float across = acrossAxis(u, v);

                if (classify(
                        riggedMeshStruct,
                        riggedMeshStruct.getFaceVertex(
                                face, c)) == CharacterEditorSetting.CHARACTER_SYMMETRY_SIDE_CENTRE
                        && Math.abs(across) <= CharacterEditorSetting.CHARACTER_SYMMETRY_AXIS_WELD)
                    riggedMeshStruct.setFaceUV(face, c, u - across * axisNU, v - across * axisNV);
            }
        }

        layTwinUVs(riggedMeshStruct, faces, true);
    }

    private void placeMirrored(RiggedMeshStruct riggedMeshStruct, IntArrayList faces) {

        if (pairUVs.isEmpty()) {

            this.axisNU = 1f;
            this.axisNV = 0f;
            this.axisOffset = resolveSpanU(riggedMeshStruct, faces) * CharacterEditorSetting.CHARACTER_SYMMETRY_HALF;
            this.axisGlide = 0f;
            overlapCount++;
            layTwinUVs(riggedMeshStruct, faces, true);
            return;
        }

        fitReflection(true);
        fitShift();
        layTwinUVs(riggedMeshStruct, faces, resolveDeviation(true) <= resolveDeviation(false));
    }

    private void fitShift() {

        fitV.clear();

        for (int p = 0; p < pairUVs.size(); p += CharacterEditorSetting.UV_PAIR_FLOATS)
            fitV.add(
                    pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_U)
                            - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_U));

        this.shiftU = median(fitV);

        fitV.clear();

        for (int p = 0; p < pairUVs.size(); p += CharacterEditorSetting.UV_PAIR_FLOATS)
            fitV.add(
                    pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_V)
                            - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_V));

        this.shiftV = median(fitV);
    }

    private float resolveDeviation(boolean reflect) {

        float total = 0f;

        for (int p = 0; p < pairUVs.size(); p += CharacterEditorSetting.UV_PAIR_FLOATS) {

            float u = pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_U);
            float v = pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_SOURCE_V);

            total += Math.abs(
                    (reflect ? reflectU(u, v) : u + shiftU)
                            - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_U))
                    + Math.abs(
                            (reflect ? reflectV(u, v) : v + shiftV)
                                    - pairUVs.getFloat(p + CharacterEditorSetting.UV_PAIR_TARGET_V));
        }

        return total;
    }

    private void layTwinUVs(RiggedMeshStruct riggedMeshStruct, IntArrayList faces, boolean reflect) {
        for (int i = 0; i < faces.size(); i++) {

            int face = faces.getInt(i);
            int twin = faceTwins.getInt(face);

            if (twin == EngineSetting.INDEX_NOT_FOUND || !riggedMeshStruct.hasAuthoredUVs(face))
                continue;

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faces.getInt(i)); c++) {

                int source = toSourceCorner(c);
                float u = riggedMeshStruct.getFaceU(face, source);
                float v = riggedMeshStruct.getFaceV(face, source);

                riggedMeshStruct.setFaceUV(
                        twin,
                        c,
                        reflect ? reflectU(u, v) : u + shiftU,
                        reflect ? reflectV(u, v) : v + shiftV);
            }
        }
    }

    private float resolveSpanU(RiggedMeshStruct riggedMeshStruct, IntArrayList faces) {

        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;

        for (int i = 0; i < faces.size(); i++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faces.getInt(i)); c++) {

                float u = riggedMeshStruct.getFaceU(faces.getInt(i), c);

                min = Math.min(min, u);
                max = Math.max(max, u);
            }

        return min + max;
    }

    private float median(FloatArrayList values) {

        FloatArrays.quickSort(values.elements(), 0, values.size());

        return values.getFloat(values.size() / EngineSetting.HALVES_PER_WHOLE);
    }

    // Utility \\

    private float lerp(float from, float to, float share) {
        return from + (to - from) * share;
    }

    private String describe(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        StringBuilder messageStringBuilder =
                new StringBuilder(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SYMMETRIZED)
                .append(characterMeshDocumentInstance.getMeshName())
                .append(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SYMMETRY_SEPARATOR)
                .append(characterMeshDocumentInstance.getMesh().getFaceCount())
                .append(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SYMMETRY_FACES).append(cutCount)
                .append(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SYMMETRY_CUT).append(laidCount)
                .append(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SYMMETRY_LAID);

        if (overlapCount > 0)
            messageStringBuilder.append(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SYMMETRY_OVERLAP_START)
                    .append(overlapCount)
                    .append(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SYMMETRY_OVERLAP);

        if (unmatchedCount > 0)
            messageStringBuilder.append(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SYMMETRY_OVERLAP_START)
                    .append(unmatchedCount)
                    .append(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_SYMMETRY_UNMATCHED);

        return messageStringBuilder.toString();
    }
}

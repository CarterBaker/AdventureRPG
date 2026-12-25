package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

class CharacterBridgeBranch extends BranchPackage {

    /*
     * Bridge Edges, as Blender's is: the open edges between selected
     * vertices are walked into rims, whole loops or open runs, and two rims
     * facing one another are joined by a band of new faces. Faces selected
     * whole are cut out first, so two patches can be joined straight away.
     * Each rim is taken with the nearest one that is not its own mirror, the
     * loops are turned so their vertices lie closest, and where one has more
     * vertices than the other the band makes up the difference in triangles.
     * The new faces take the texture and zone of the face beside them. With
     * mirror on the selection's mirror is bridged as well. It is one undo
     * step.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterSculptBranch characterSculptBranch;

    // Rims
    private Long2IntOpenHashMap edge2Count;
    private Int2IntOpenHashMap rimVertex2Next;
    private Int2IntOpenHashMap rimVertex2Face;
    private BooleanArrayList reachedFlags;
    private IntArrayList rimVertices;
    private IntArrayList rimStarts;
    private BooleanArrayList rimClosed;
    private BooleanArrayList rimJoined;

    // Scratch
    private Vector3 center;
    private Vector3 otherCenter;

    // Internal \\

    @Override
    protected void create() {

        // Rims
        this.edge2Count = new Long2IntOpenHashMap();
        this.rimVertex2Next = new Int2IntOpenHashMap();
        rimVertex2Next.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.rimVertex2Face = new Int2IntOpenHashMap();
        this.reachedFlags = new BooleanArrayList();
        this.rimVertices = new IntArrayList();
        this.rimStarts = new IntArrayList();
        this.rimClosed = new BooleanArrayList();
        this.rimJoined = new BooleanArrayList();

        // Scratch
        this.center = new Vector3();
        this.otherCenter = new Vector3();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
        this.characterSculptBranch = get(CharacterSculptBranch.class);
    }

    // Bridge \\

    void bridge(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (characterMeshDocumentInstance.isEditingShape()) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_TOPOLOGY_SHAPE);
            return;
        }

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        characterSculptBranch.removeSelectedFaces(characterMeshDocumentInstance);

        if (collectRims(characterMeshDocumentInstance) && joinRims(characterMeshDocumentInstance)) {
            characterMeshBranch.finishEdit(characterMeshDocumentInstance);
            return;
        }

        characterHistoryBranch.cancel(characterMeshDocumentInstance);
        characterMeshBranch.upload(characterMeshDocumentInstance);
        characterEditorManager.notifyChanged();
        characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_BRIDGE);
    }

    // Rims \\

    private boolean collectRims(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();

        edge2Count.clear();
        rimVertex2Next.clear();
        rimVertex2Face.clear();
        reachedFlags.clear();
        rimVertices.clear();
        rimStarts.clear();
        rimClosed.clear();
        rimJoined.clear();

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            reachedFlags.add(false);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                edge2Count.addTo(
                        RiggedMeshStruct.toEdgeKey(
                                riggedMeshStruct.getFaceVertex(f, c),
                                riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c))),
                        1);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int a = riggedMeshStruct.getFaceVertex(f, c);
                int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                if (a == b || !selection.getBoolean(a) || !selection.getBoolean(b)
                        || edge2Count.get(RiggedMeshStruct.toEdgeKey(a, b)) != 1)
                    continue;

                if (rimVertex2Next.containsKey(a))
                    return false;

                rimVertex2Next.put(a, b);
                rimVertex2Face.put(a, f);
                reachedFlags.set(b, true);
            }

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            if (rimVertex2Next.containsKey(v) && !reachedFlags.getBoolean(v))
                walkRim(v);

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            if (rimVertex2Next.containsKey(v))
                walkRim(v);

        rimStarts.add(rimVertices.size());

        return rimClosed.size() > 1;
    }

    private void walkRim(int start) {

        int vertexIndex = start;

        rimStarts.add(rimVertices.size());

        while (vertexIndex != EngineSetting.INDEX_NOT_FOUND) {

            int next = rimVertex2Next.remove(vertexIndex);

            rimVertices.add(vertexIndex);

            if (next == start) {
                rimClosed.add(true);
                rimJoined.add(false);
                return;
            }

            vertexIndex = next;
        }

        rimClosed.add(false);
        rimJoined.add(false);
    }

    // Join \\

    private boolean joinRims(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        boolean joined = false;

        for (int rim = 0; rim < rimClosed.size(); rim++) {

            if (rimJoined.getBoolean(rim))
                continue;

            int partner = findPartner(characterMeshDocumentInstance, rim);

            if (partner == EngineSetting.INDEX_NOT_FOUND)
                continue;

            rimJoined.set(rim, true);
            rimJoined.set(partner, true);
            joinRim(characterMeshDocumentInstance.getMesh(), rim, partner);
            joined = true;
        }

        return joined;
    }

    private int findPartner(CharacterMeshDocumentInstance characterMeshDocumentInstance, int rim) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int nearest = EngineSetting.INDEX_NOT_FOUND;
        float nearestDistance = Float.MAX_VALUE;

        resolveCenter(riggedMeshStruct, rim, center);

        for (int other = rim + 1; other < rimClosed.size(); other++) {

            if (rimJoined.getBoolean(other) || rimClosed.getBoolean(other) != rimClosed.getBoolean(rim)
                    || rimClosed.size() > CharacterEditorSetting.CHARACTER_BRIDGE_PAIR
                    && isMirrorRim(characterMeshDocumentInstance, rim, other))
                continue;

            resolveCenter(riggedMeshStruct, other, otherCenter);

            float distance = CharacterMeshUtility.distanceSquared(center, otherCenter);

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = other;
            }
        }

        return nearest;
    }

    private boolean isMirrorRim(CharacterMeshDocumentInstance characterMeshDocumentInstance, int rim, int other) {

        if (!characterEditorManager.isMirror())
            return false;

        int twin = characterSelectionBranch.resolveMirror(characterMeshDocumentInstance).getInt(
                rimVertices.getInt(rimStarts.getInt(rim)));

        for (int i = rimStarts.getInt(other); i < rimStarts.getInt(other + 1); i++)
            if (rimVertices.getInt(i) == twin)
                return true;

        return false;
    }

    private void joinRim(RiggedMeshStruct riggedMeshStruct, int rim, int partner) {

        int offset = rimClosed.getBoolean(rim) ? resolveOffset(riggedMeshStruct, rim, partner) : 0;
        int edges = getEdgeCount(rim);
        int partnerEdges = getEdgeCount(partner);
        int face = rimVertex2Face.get(getRimVertex(rim, 0));
        int i = 0;
        int j = 0;

        while (i < edges || j < partnerEdges) {

            int ahead = (i + 1) * partnerEdges - (j + 1) * edges;
            boolean level = Math.abs(ahead) * CharacterEditorSetting.CHARACTER_BRIDGE_PAIR < Math.max(
                    edges, partnerEdges);
            boolean stepRim = i < edges && (level || ahead < 0 || j >= partnerEdges);
            boolean stepPartner = j < partnerEdges && (level || ahead >= 0 || i >= edges);
            int from = getRimVertex(rim, i);
            int to = getRimVertex(rim, i + 1);
            int partnerFrom = getFacingVertex(partner, offset + j);
            int partnerTo = getFacingVertex(partner, offset + j + 1);

            if (stepRim)
                face = rimVertex2Face.get(from);

            int added = stepRim
                    ? riggedMeshStruct.addFace(
                    to, from, partnerFrom, stepPartner ? partnerTo : partnerFrom,
                    riggedMeshStruct.getFaceTexture(face))
                    : riggedMeshStruct.addFace(
                    from, partnerFrom, partnerTo, partnerTo, riggedMeshStruct.getFaceTexture(face));

            riggedMeshStruct.copyFaceKind(face, added);
            i += stepRim ? 1 : 0;
            j += stepPartner ? 1 : 0;
        }
    }

    private int resolveOffset(RiggedMeshStruct riggedMeshStruct, int rim, int partner) {

        int edges = getEdgeCount(rim);
        int partnerEdges = getEdgeCount(partner);
        int closest = 0;
        float closestDistance = Float.MAX_VALUE;

        for (int offset = 0; offset < partnerEdges; offset++) {

            float distance = 0f;

            for (int i = 0; i < edges && distance < closestDistance; i++)
                distance += CharacterMeshUtility.distanceSquared(
                        riggedMeshStruct,
                        getRimVertex(rim, i),
                        getFacingVertex(partner, offset + i * partnerEdges / edges));

            if (distance < closestDistance) {
                closestDistance = distance;
                closest = offset;
            }
        }

        return closest;
    }

    // Utility \\

    private void resolveCenter(RiggedMeshStruct riggedMeshStruct, int rim, Vector3 out) {

        int count = getVertexCount(rim);

        out.set(0f, 0f, 0f);

        for (int i = 0; i < count; i++) {

            int vertexIndex = getRimVertex(rim, i);

            out.add(
                    riggedMeshStruct.getX(vertexIndex),
                    riggedMeshStruct.getY(vertexIndex),
                    riggedMeshStruct.getZ(vertexIndex));
        }

        out.multiply(1f / count);
    }

    private int getVertexCount(int rim) {
        return rimStarts.getInt(rim + 1) - rimStarts.getInt(rim);
    }

    private int getEdgeCount(int rim) {
        return rimClosed.getBoolean(rim) ? getVertexCount(rim) : getVertexCount(rim) - 1;
    }

    private int getRimVertex(int rim, int step) {
        return rimVertices.getInt(rimStarts.getInt(rim) + step % getVertexCount(rim));
    }

    private int getFacingVertex(int rim, int step) {

        int count = getVertexCount(rim);

        return rimVertices.getInt(rimStarts.getInt(rim) + count - 1 - step % count);
    }
}

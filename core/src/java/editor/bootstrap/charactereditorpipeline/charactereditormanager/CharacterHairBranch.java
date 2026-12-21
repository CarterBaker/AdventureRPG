package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.mesh.MeshZone;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rig.RigSpringChainStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterHairCardStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterHairLockStruct;
import editor.runtime.characterview.util.CharacterPoseUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterHairBranch extends BranchPackage {

    /*
     * Finds the cards and the locks of a hair mesh from its raw UVs, the way a
     * groom is rigged for spring bones, for the rig tools to lay chains on and
     * the weight tools to weigh onto them. A card is a run of hair faces
     * joined corner to corner whose v runs from root to tip; its line is read
     * row by row, each row's vertices averaged where they stand at one v. A
     * card at least the lock length long is long hair: cards rooted together
     * and hanging alike, matched point for point along their length, are one
     * lock, whose chain follows the line they share in as many segments as
     * its length takes. Shorter hair is left to the shader. A card weighs
     * onto the hair chain whose joints lie nearest its own line, read along
     * both by distance from the root, so a shorter style rides the upper
     * joints of the chains a longer one laid. Run only when asked, never per
     * frame.
     */

    // Search
    private int[] parent;
    private Vector3 sampleScratch;
    private Vector3 chainScratch;

    // Internal \\

    @Override
    protected void create() {

        // Search
        this.sampleScratch = new Vector3();
        this.chainScratch = new Vector3();
    }

    // Cards \\

    void detectCards(RiggedMeshStruct riggedMeshStruct, ObjectArrayList<CharacterHairCardStruct> cards) {

        cards.clear();
        this.parent = new int[riggedMeshStruct.getVertexCount()];

        for (int v = 0; v < parent.length; v++)
            parent[v] = v;

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (isCardFace(riggedMeshStruct, f))
                for (int c = 1; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                    union(riggedMeshStruct.getFaceVertex(f, 0), riggedMeshStruct.getFaceVertex(f, c));

        int[] group2Card = new int[parent.length];
        ObjectArrayList<IntArrayList> groups = new ObjectArrayList<>();

        Arrays.fill(group2Card, EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (!isCardFace(riggedMeshStruct, f))
                continue;

            int root = find(riggedMeshStruct.getFaceVertex(f, 0));

            if (group2Card[root] == EngineSetting.INDEX_NOT_FOUND) {
                group2Card[root] = groups.size();
                groups.add(new IntArrayList());
            }

            groups.get(group2Card[root]).add(f);
        }

        for (int g = 0; g < groups.size(); g++) {

            CharacterHairCardStruct characterHairCardStruct = buildCard(riggedMeshStruct, groups.get(g));

            if (characterHairCardStruct != null)
                cards.add(characterHairCardStruct);
        }

        this.parent = null;
    }

    private boolean isCardFace(RiggedMeshStruct riggedMeshStruct, int faceIndex) {
        return riggedMeshStruct.getFaceZone(faceIndex) == MeshZone.HAIR && riggedMeshStruct.hasAuthoredUVs(faceIndex);
    }

    private CharacterHairCardStruct buildCard(RiggedMeshStruct riggedMeshStruct, IntArrayList faces) {

        int cornerCount = faces.size() * RenderSetting.QUAD_VERTEX_COUNT;
        int[] cornerVertices = new int[cornerCount];
        float[] cornerVs = new float[cornerCount];
        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;

        for (int i = 0; i < faces.size(); i++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faces.getInt(i)); c++) {

                int corner = i * RenderSetting.QUAD_VERTEX_COUNT + c;

                cornerVertices[corner] = riggedMeshStruct.getFaceVertex(faces.getInt(i), c);
                cornerVs[corner] = riggedMeshStruct.getFaceStrand(faces.getInt(i), c);
                low = Math.min(low, cornerVs[corner]);
                high = Math.max(high, cornerVs[corner]);
            }

        if (high - low < CharacterEditorSetting.CHARACTER_HAIR_CARD_MIN_SPAN)
            return null;

        int[] order = new int[cornerCount];

        for (int i = 0; i < cornerCount; i++)
            order[i] = i;

        IntArrays.quickSort(order, (a, b) -> Float.compare(cornerVs[a], cornerVs[b]));

        ObjectArrayList<Vector3> points = new ObjectArrayList<>();
        FloatArrayList rowVs = new FloatArrayList();
        IntArrayList vertices = new IntArrayList();
        FloatArrayList vertexVs = new FloatArrayList();
        IntArrayList row = new IntArrayList();
        float rowV = cornerVs[order[0]];

        for (int i = 0; i <= cornerCount; i++) {

            if (i == cornerCount || cornerVs[order[i]] - rowV > CharacterEditorSetting.CHARACTER_HAIR_ROW_GAP) {

                points.add(centroid(riggedMeshStruct, row));
                rowVs.add(rowV);
                row.clear();

                if (i == cornerCount)
                    break;

                rowV = cornerVs[order[i]];
            }

            int vertex = cornerVertices[order[i]];

            if (!row.contains(vertex))
                row.add(vertex);

            int known = vertices.indexOf(vertex);

            if (known == EngineSetting.INDEX_NOT_FOUND) {
                vertices.add(vertex);
                vertexVs.add(cornerVs[order[i]]);
            } else {
                vertexVs.set(known, Math.max(vertexVs.getFloat(known), cornerVs[order[i]]));
            }
        }

        return new CharacterHairCardStruct(points, rowVs, vertices, vertexVs);
    }

    private Vector3 centroid(RiggedMeshStruct riggedMeshStruct, IntArrayList members) {

        Vector3 centre = new Vector3();

        for (int i = 0; i < members.size(); i++) {
            int v = members.getInt(i);

            centre.add(riggedMeshStruct.getX(v), riggedMeshStruct.getY(v), riggedMeshStruct.getZ(v));
        }

        return centre.divide(members.size());
    }

    private void union(int a, int b) {
        parent[find(a)] = find(b);
    }

    private int find(int vertex) {

        int root = vertex;

        while (parent[root] != root)
            root = parent[root];

        while (parent[vertex] != root) {
            int next = parent[vertex];

            parent[vertex] = root;
            vertex = next;
        }

        return root;
    }

    // Locks \\

    void detectLocks(RiggedMeshStruct riggedMeshStruct, ObjectArrayList<CharacterHairLockStruct> locks) {

        locks.clear();

        ObjectArrayList<CharacterHairCardStruct> cards = new ObjectArrayList<>();
        ObjectArrayList<CharacterHairCardStruct> seeds = new ObjectArrayList<>();
        ObjectArrayList<ObjectArrayList<CharacterHairCardStruct>> groups = new ObjectArrayList<>();

        detectCards(riggedMeshStruct, cards);
        cards.removeIf(card -> card.getLength() < CharacterEditorSetting.CHARACTER_HAIR_LOCK_MIN_LENGTH);
        cards.sort((a, b) -> Float.compare(b.getLength(), a.getLength()));

        for (int c = 0; c < cards.size(); c++) {

            CharacterHairCardStruct characterHairCardStruct = cards.get(c);
            int nearest = EngineSetting.INDEX_NOT_FOUND;
            float best = CharacterEditorSetting.CHARACTER_HAIR_LOCK_RADIUS;

            for (int g = 0; g < seeds.size(); g++) {

                float gap = measureGap(characterHairCardStruct, seeds.get(g));

                if (gap <= best) {
                    best = gap;
                    nearest = g;
                }
            }

            if (nearest == EngineSetting.INDEX_NOT_FOUND) {
                seeds.add(characterHairCardStruct);
                groups.add(new ObjectArrayList<>());
                nearest = groups.size() - 1;
            }

            groups.get(nearest).add(characterHairCardStruct);
        }

        for (int g = 0; g < groups.size(); g++)
            locks.add(buildLock(groups.get(g)));
    }

    private float measureGap(
            CharacterHairCardStruct aCharacterHairCardStruct,
            CharacterHairCardStruct bCharacterHairCardStruct) {

        int samples = CharacterEditorSetting.CHARACTER_HAIR_LOCK_SAMPLES;
        float gap = 0f;

        for (int s = 0; s < samples; s++) {

            float share = s / (samples - 1f);

            aCharacterHairCardStruct.sampleAt(aCharacterHairCardStruct.getLength() * share, sampleScratch);
            bCharacterHairCardStruct.sampleAt(bCharacterHairCardStruct.getLength() * share, chainScratch);
            gap += distance(sampleScratch, chainScratch);
        }

        return gap / samples;
    }

    private CharacterHairLockStruct buildLock(ObjectArrayList<CharacterHairCardStruct> cards) {

        float length = 0f;

        for (int i = 0; i < cards.size(); i++)
            length += cards.get(i).getLength();

        length /= cards.size();

        int segments = Math.clamp(
                Math.round(length / CharacterEditorSetting.CHARACTER_HAIR_LOCK_SEGMENT),
                CharacterEditorSetting.CHARACTER_HAIR_LOCK_MIN_SEGMENTS,
                CharacterEditorSetting.CHARACTER_HAIR_LOCK_MAX_SEGMENTS);
        ObjectArrayList<Vector3> joints = new ObjectArrayList<>();
        float spread = 0f;

        for (int j = 0; j <= segments; j++) {

            float share = j / (float) segments;
            Vector3 joint = new Vector3();

            for (int i = 0; i < cards.size(); i++)
                joint.add(cards.get(i).sampleAt(cards.get(i).getLength() * share, sampleScratch));

            joints.add(joint.divide(cards.size()));

            for (int i = 0; i < cards.size(); i++)
                spread += distance(cards.get(i).sampleAt(cards.get(i).getLength() * share, sampleScratch), joint);
        }

        float thickness =
                spread / (cards.size() * (segments + 1)) * CharacterEditorSetting.CHARACTER_HAIR_LOCK_THICKNESS_SHARE;

        return new CharacterHairLockStruct(joints, Math.max(thickness, CharacterEditorSetting.CHARACTER_RIG_SIZE_MIN));
    }

    // Anchor \\

    int resolveAnchor(RiggedMeshStruct riggedMeshStruct, ObjectArrayList<CharacterHairCardStruct> cards) {

        float[] totals = new float[riggedMeshStruct.getRigHandle().getBoneCount()];
        int anchor = EngineSetting.INDEX_NOT_FOUND;

        for (int c = 0; c < cards.size(); c++) {

            CharacterHairCardStruct characterHairCardStruct = cards.get(c);

            for (int i = 0; i < characterHairCardStruct.getVertices().size(); i++) {

                if (characterHairCardStruct.reachAt(
                        characterHairCardStruct.getVertexV(i)) > CharacterEditorSetting.CHARACTER_HAIR_WEIGHT_ROOT)
                    continue;

                int vertex = characterHairCardStruct.getVertex(i);

                for (int k = 0; k < riggedMeshStruct.getInfluenceCount(vertex); k++)
                    totals[riggedMeshStruct.getInfluenceBone(vertex, k)] += riggedMeshStruct.getInfluenceWeight(
                            vertex, k);
            }
        }

        for (int b = 0; b < totals.length; b++)
            if (totals[b] > 0f && (anchor == EngineSetting.INDEX_NOT_FOUND || totals[b] > totals[anchor]))
                anchor = b;

        return anchor;
    }

    // Chains \\

    int findChain(RigHandle rigHandle, CharacterHairCardStruct characterHairCardStruct, FloatArrayList reaches) {

        int nearest = EngineSetting.INDEX_NOT_FOUND;
        float best = Float.MAX_VALUE;

        for (int c = 0; c < rigHandle.getSpringChainCount(); c++) {

            RigSpringChainStruct rigSpringChainStruct = rigHandle.getSpringChain(c);

            if (!isHairChain(rigHandle, rigSpringChainStruct))
                continue;

            resolveReaches(rigHandle, rigSpringChainStruct, reaches);
            sampleChain(rigHandle, rigSpringChainStruct, reaches, 0f, chainScratch);

            if (distance(
                    characterHairCardStruct.getRoot(),
                    chainScratch) > CharacterEditorSetting.CHARACTER_HAIR_WEIGHT_REACH)
                continue;

            float gap = measureChainGap(rigHandle, rigSpringChainStruct, reaches, characterHairCardStruct);

            if (gap < best) {
                best = gap;
                nearest = c;
            }
        }

        return nearest;
    }

    private boolean isHairChain(RigHandle rigHandle, RigSpringChainStruct rigSpringChainStruct) {
        return rigHandle.getBone(
                rigSpringChainStruct.getBone(
                        0)).getName().startsWith(CharacterEditorSetting.CHARACTER_HAIR_LOCK_PREFIX);
    }

    private float measureChainGap(
            RigHandle rigHandle,
            RigSpringChainStruct rigSpringChainStruct,
            FloatArrayList reaches,
            CharacterHairCardStruct characterHairCardStruct) {

        int samples = CharacterEditorSetting.CHARACTER_HAIR_LOCK_SAMPLES;
        float shared = Math.min(characterHairCardStruct.getLength(), reaches.getFloat(reaches.size() - 1));
        float gap = 0f;

        for (int s = 0; s < samples; s++) {

            float reach = shared * s / (samples - 1f);

            characterHairCardStruct.sampleAt(reach, sampleScratch);
            sampleChain(rigHandle, rigSpringChainStruct, reaches, reach, chainScratch);
            gap += distance(sampleScratch, chainScratch);
        }

        return gap / samples;
    }

    void resolveReaches(RigHandle rigHandle, RigSpringChainStruct rigSpringChainStruct, FloatArrayList reaches) {

        reaches.clear();

        float reach = 0f;

        for (int j = 0; j < rigSpringChainStruct.getBoneCount(); j++) {

            CharacterPoseUtility.getTranslation(
                    rigHandle.getBindWorldMatrix(rigSpringChainStruct.getBone(j)), sampleScratch);

            if (j > 0)
                reach += distance(sampleScratch, chainScratch);

            reaches.add(reach);
            chainScratch.set(sampleScratch);
        }
    }

    private Vector3 sampleChain(
            RigHandle rigHandle,
            RigSpringChainStruct rigSpringChainStruct,
            FloatArrayList reaches,
            float reach,
            Vector3 out) {

        int last = rigSpringChainStruct.getBoneCount() - 1;
        int segment = 0;

        while (segment < last - 1 && reach > reaches.getFloat(segment + 1))
            segment++;

        float span = reaches.getFloat(segment + 1) - reaches.getFloat(segment);
        float t = span > 0f ? Math.clamp((reach - reaches.getFloat(segment)) / span, 0f, 1f) : 0f;
        float ax = rigHandle.getBindWorldMatrix(
                rigSpringChainStruct.getBone(segment)).val[EngineSetting.MATRIX4_TRANSLATION_OFFSET
                        + EngineSetting.AXIS_X];
        float ay = rigHandle.getBindWorldMatrix(
                rigSpringChainStruct.getBone(segment)).val[EngineSetting.MATRIX4_TRANSLATION_OFFSET
                        + EngineSetting.AXIS_Y];
        float az = rigHandle.getBindWorldMatrix(
                rigSpringChainStruct.getBone(segment)).val[EngineSetting.MATRIX4_TRANSLATION_OFFSET
                        + EngineSetting.AXIS_Z];
        float bx = rigHandle.getBindWorldMatrix(
                rigSpringChainStruct.getBone(segment + 1)).val[EngineSetting.MATRIX4_TRANSLATION_OFFSET
                        + EngineSetting.AXIS_X];
        float by = rigHandle.getBindWorldMatrix(
                rigSpringChainStruct.getBone(segment + 1)).val[EngineSetting.MATRIX4_TRANSLATION_OFFSET
                        + EngineSetting.AXIS_Y];
        float bz = rigHandle.getBindWorldMatrix(
                rigSpringChainStruct.getBone(segment + 1)).val[EngineSetting.MATRIX4_TRANSLATION_OFFSET
                        + EngineSetting.AXIS_Z];

        return out.set(ax + (bx - ax) * t, ay + (by - ay) * t, az + (bz - az) * t);
    }

    // Geometry \\

    private float distance(Vector3 a, Vector3 b) {

        float dx = b.x - a.x;
        float dy = b.y - a.y;
        float dz = b.z - a.z;

        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}

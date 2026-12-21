package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rig.RigSpringChainStruct;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterRegionStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterDigitStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterHairCardStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterWeightBranch extends BranchPackage {

    /*
     * Performs every change to the bones a character mesh's vertices
     * follow. The selection's edits reach each vertex as far as it is
     * selected, a vertex the brush's soft edge took in half moved half way
     * to the weight asked. Setting one bone's weight scales the others to
     * fill the rest, so a vertex's weights always sum to one; a vertex
     * keeps at most MAX_BONE_INFLUENCES, the lightest dropped first, and
     * never loses its last bone. Weights are rounded to the editor's
     * precision with the remainder given to the heaviest. With mirror on,
     * every vertex changed hands its weights, left and right bones swapped,
     * to its mirror. Brush strokes change weights live and become one undo
     * step when they end. Weighing onto digits hands every vertex a region's
     * hand or foot bone carries to the digit bones the rig tools laid on the
     * digits found below it: a digit's own vertices wholly, along its chain,
     * blended across each joint; the palm near a digit's root partly; a foot's
     * vertices past the ball to its toe, all in one undo step. Weighing onto
     * locks hands every vertex of each long hair card to the spring chain it
     * hangs nearest, by how far down the card it grows: from the bone the
     * hair grows on near the root, then along the chain's bones, blended
     * across each joint, any spring weights it held before let go first.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterDigitBranch characterDigitBranch;
    private CharacterHairBranch characterHairBranch;

    // Palette
    private Object2ObjectOpenHashMap<RigHandle, int[]> rig2MirrorBones;

    // Scratch
    private int[] boneScratch;
    private float[] weightScratch;
    private float[] boneTotals;
    private IntArrayList touchedBones;
    private IntArrayList blendBones;
    private FloatArrayList blendWeights;
    private BooleanArrayList changedVertices;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.rig2MirrorBones = new Object2ObjectOpenHashMap<>();

        // Scratch
        this.boneScratch = new int[GeometrySetting.MAX_BONE_INFLUENCES * EngineSetting.VECTOR2_COMPONENT_COUNT];
        this.weightScratch = new float[GeometrySetting.MAX_BONE_INFLUENCES * EngineSetting.VECTOR2_COMPONENT_COUNT];
        this.boneTotals = new float[0];
        this.touchedBones = new IntArrayList();
        this.blendBones = new IntArrayList();
        this.blendWeights = new FloatArrayList();
        this.changedVertices = new BooleanArrayList();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
        this.characterDigitBranch = get(CharacterDigitBranch.class);
        this.characterHairBranch = get(CharacterHairBranch.class);
    }

    // Selection Edits \\

    void assign(CharacterMeshDocumentInstance characterMeshDocumentInstance, int boneIndex, float weight) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        beginChange(characterMeshDocumentInstance);

        for (int i = 0; i < characterMeshDocumentInstance.getSelection().size(); i++)
            if (characterMeshDocumentInstance.isSelected(i)) {

                float current = riggedMeshStruct.getBoneWeight(i, boneIndex);

                setBoneWeight(
                        riggedMeshStruct, i, boneIndex,
                        current + (weight - current) * characterMeshDocumentInstance.getSelectionWeight(i));
            }

        finishChange(characterMeshDocumentInstance);
    }

    void add(CharacterMeshDocumentInstance characterMeshDocumentInstance, int boneIndex, float delta) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        beginChange(characterMeshDocumentInstance);

        for (int i = 0; i < characterMeshDocumentInstance.getSelection().size(); i++)
            if (characterMeshDocumentInstance.isSelected(i))
                setBoneWeight(
                        riggedMeshStruct, i, boneIndex,
                        riggedMeshStruct.getBoneWeight(i, boneIndex)
                                + delta * characterMeshDocumentInstance.getSelectionWeight(i));

        finishChange(characterMeshDocumentInstance);
    }

    void normalize(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        beginChange(characterMeshDocumentInstance);

        for (int i = 0; i < characterMeshDocumentInstance.getSelection().size(); i++)
            if (characterMeshDocumentInstance.isSelected(i))
                writeVertex(
                        characterMeshDocumentInstance.getMesh(), i, gather(characterMeshDocumentInstance.getMesh(), i));

        finishChange(characterMeshDocumentInstance);
    }

    void smooth(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        beginChange(characterMeshDocumentInstance);
        blendBones.clear();
        blendWeights.clear();

        for (int i = 0; i < riggedMeshStruct.getVertexCount(); i++) {
            resolveBlend(riggedMeshStruct, i, characterMeshDocumentInstance.getSelectionWeight(i));
            changedVertices.set(i, characterMeshDocumentInstance.isSelected(i));
        }

        applyBlend(riggedMeshStruct);
        finishChange(characterMeshDocumentInstance);
    }

    void mirror(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean positiveToNegative) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        IntArrayList mirrorVertices = characterSelectionBranch.resolveMirror(characterMeshDocumentInstance);
        int[] mirrorBones = resolveMirrorBones(riggedMeshStruct.getRigHandle());

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int i = 0; i < riggedMeshStruct.getVertexCount(); i++) {

            int mirror = mirrorVertices.getInt(i);
            float x = riggedMeshStruct.getX(i);

            if (mirror != EngineSetting.INDEX_NOT_FOUND && mirror != i && (positiveToNegative ? x > 0f : x < 0f))
                copyMirrored(riggedMeshStruct, i, mirror, mirrorBones);
        }

        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    // Brush \\

    void beginStroke(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        characterHistoryBranch.begin(characterMeshDocumentInstance);
    }

    void paint(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int boneIndex,
            IntArrayList vertices,
            FloatArrayList strengths,
            float target) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        resetChanged(riggedMeshStruct);

        for (int i = 0; i < vertices.size(); i++) {

            int vertexIndex = vertices.getInt(i);
            float weight = riggedMeshStruct.getBoneWeight(vertexIndex, boneIndex);

            setBoneWeight(riggedMeshStruct, vertexIndex, boneIndex, weight + (target - weight) * strengths.getFloat(i));
            changedVertices.set(vertexIndex, true);
        }

        mirrorChanged(characterMeshDocumentInstance);
    }

    void blur(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            IntArrayList vertices,
            FloatArrayList strengths) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        resetChanged(riggedMeshStruct);
        blendBones.clear();
        blendWeights.clear();

        for (int i = 0; i < riggedMeshStruct.getVertexCount(); i++)
            resolveBlend(riggedMeshStruct, i, 0f);

        for (int i = 0; i < vertices.size(); i++) {

            int vertexIndex = vertices.getInt(i);

            blendTowardNeighbours(riggedMeshStruct, vertexIndex, strengths.getFloat(i));
            changedVertices.set(vertexIndex, true);
        }

        applyBlend(riggedMeshStruct);
        mirrorChanged(characterMeshDocumentInstance);
    }

    void endStroke(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        if (characterMeshDocumentInstance.hasOpenStep())
            characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    // Weights \\

    // Digits \\

    boolean weighDigits(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        ObjectArrayList<CharacterDigitStruct> digits = new ObjectArrayList<>();
        int[] owners = new int[riggedMeshStruct.getVertexCount()];
        int weighed = 0;
        boolean begun = false;

        int[] partBones = characterRegionStruct.getPartBones();

        for (int p = 0; p < partBones.length; p++) {

            int root = partBones[p];
            String side = CharacterMeshUtility.toSideSuffix(rigHandle.getBone(root).getName());

            characterDigitBranch.detect(riggedMeshStruct, root, digits);

            int[][] chains = resolveChains(rigHandle, digits, side);

            if (chains == null)
                continue;

            if (!begun) {
                characterHistoryBranch.begin(characterMeshDocumentInstance);
                begun = true;
            }

            resolveOwners(digits, owners);

            for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
                if (riggedMeshStruct.getBoneWeight(v, root) > 0f
                        && weighVertex(riggedMeshStruct, v, root, digits, chains, owners[v]))
                    weighed++;
        }

        if (!begun)
            return false;

        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
        characterEditorManager.setStatusMessage(weighed + CharacterEditorSetting.CHARACTER_RIG_MESSAGE_WEIGHED);

        return true;
    }

    // Locks \\

    boolean weighLocks(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        ObjectArrayList<CharacterHairCardStruct> cards = new ObjectArrayList<>();
        FloatArrayList reaches = new FloatArrayList();
        int weighed = 0;
        boolean begun = false;

        characterHairBranch.detectCards(riggedMeshStruct, cards);

        for (int c = 0; c < cards.size(); c++) {

            CharacterHairCardStruct characterHairCardStruct = cards.get(c);

            if (characterHairCardStruct.getLength() < CharacterEditorSetting.CHARACTER_HAIR_LOCK_MIN_LENGTH)
                continue;

            int chainIndex = characterHairBranch.findChain(rigHandle, characterHairCardStruct, reaches);

            if (chainIndex == EngineSetting.INDEX_NOT_FOUND)
                continue;

            if (!begun) {
                characterHistoryBranch.begin(characterMeshDocumentInstance);
                begun = true;
            }

            RigSpringChainStruct rigSpringChainStruct = rigHandle.getSpringChain(chainIndex);

            characterHairBranch.resolveReaches(rigHandle, rigSpringChainStruct, reaches);

            for (int i = 0; i < characterHairCardStruct.getVertices().size(); i++) {
                weighHairVertex(
                        riggedMeshStruct, characterHairCardStruct.getVertex(i),
                        characterHairCardStruct.reachAt(characterHairCardStruct.getVertexV(i)), rigSpringChainStruct,
                        reaches);
                weighed++;
            }
        }

        if (!begun)
            return false;

        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
        characterEditorManager.setStatusMessage(weighed + CharacterEditorSetting.CHARACTER_RIG_MESSAGE_HAIR_WEIGHED);

        return true;
    }

    private void weighHairVertex(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            float reach,
            RigSpringChainStruct rigSpringChainStruct,
            FloatArrayList reaches) {

        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        int count = gather(riggedMeshStruct, vertexIndex);

        for (int i = count - 1; i >= 0; i--)
            if (rigHandle.isSpringBone(boneScratch[i]))
                count = removeSlot(i, count);

        if (count == 0) {
            boneScratch[0] = rigHandle.getBone(rigSpringChainStruct.getBone(0)).getParentIndex();
            weightScratch[0] = 1f;
            count = 1;
        }

        float kept = 0f;

        for (int i = 0; i < count; i++)
            kept += weightScratch[i];

        float handed = CurveUtility.smoothstep(0f, CharacterEditorSetting.CHARACTER_HAIR_WEIGHT_ROOT, reach);
        int segments = rigSpringChainStruct.getBoneCount() - 1;
        float total = 0f;

        for (int i = 0; i < count; i++)
            weightScratch[i] *= (1f - handed) / kept;

        for (int j = 0; j < segments; j++)
            total += resolveSegmentShare(reach, reaches, j, segments);

        for (int j = 0; j < segments && total > 0f; j++) {

            float share = handed * resolveSegmentShare(reach, reaches, j, segments) / total;

            if (share <= CharacterEditorSetting.CHARACTER_MESH_WEIGHT_EPSILON || count == boneScratch.length)
                continue;

            boneScratch[count] = rigSpringChainStruct.getBone(j);
            weightScratch[count++] = share;
        }

        writeVertex(riggedMeshStruct, vertexIndex, count);
    }

    private float resolveSegmentShare(float reach, FloatArrayList reaches, int segment, int segments) {

        float blend = CharacterEditorSetting.CHARACTER_HAIR_WEIGHT_BLEND;
        float start = reaches.getFloat(segment);
        float end = reaches.getFloat(segment + 1);
        float from = segment == 0 ? 1f : CurveUtility.smoothstep(start - blend, start + blend, reach);
        float to = segment == segments - 1 ? 1f : 1f - CurveUtility.smoothstep(end - blend, end + blend, reach);

        return from * to;
    }

    private int[][] resolveChains(RigHandle rigHandle, ObjectArrayList<CharacterDigitStruct> digits, String side) {

        if (digits.isEmpty())
            return null;

        int[][] chains = new int[digits.size()][];

        for (int d = 0; d < digits.size(); d++) {

            CharacterDigitStruct characterDigitStruct = digits.get(d);

            chains[d] = new int[characterDigitStruct.getJointCount()];

            for (int j = 0; j < characterDigitStruct.getJointCount(); j++) {

                String boneName = CharacterMeshUtility.toDigitBoneName(
                        characterDigitStruct.getName(), j, characterDigitStruct.getJointCount(), side);

                if (!rigHandle.hasBone(boneName))
                    return null;

                chains[d][j] = rigHandle.getBoneIndex(boneName);
            }
        }

        return chains;
    }

    private void resolveOwners(ObjectArrayList<CharacterDigitStruct> digits, int[] owners) {

        Arrays.fill(owners, EngineSetting.INDEX_NOT_FOUND);

        for (int d = 0; d < digits.size(); d++)
            if (digits.get(d).getJointCount() > 1)
                for (int i = 0; i < digits.get(d).getVertices().size(); i++)
                    owners[digits.get(d).getVertices().getInt(i)] = d;
    }

    private boolean weighVertex(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            int root,
            ObjectArrayList<CharacterDigitStruct> digits,
            int[][] chains,
            int owner) {

        int count;

        if (owner != EngineSetting.INDEX_NOT_FOUND) {
            boneScratch[0] = root;
            weightScratch[0] = 1f;
            count = 1;
        } else {
            count = gather(riggedMeshStruct, vertexIndex);
        }

        int rootSlot = findSlot(root, count);
        float rootWeight = weightScratch[rootSlot];
        float handed = 0f;

        for (int d = 0; d < digits.size(); d++) {

            if (owner != EngineSetting.INDEX_NOT_FOUND && d != owner)
                continue;

            CharacterDigitStruct characterDigitStruct = digits.get(d);
            boolean whole = d == owner || characterDigitStruct.getJointCount() == 1;

            for (int j = 0; j < characterDigitStruct.getJointCount(); j++) {

                float share =
                        resolveJointShare(riggedMeshStruct, vertexIndex, characterDigitStruct, j, whole) * rootWeight;

                if (share <= CharacterEditorSetting.CHARACTER_MESH_WEIGHT_EPSILON || count == boneScratch.length)
                    continue;

                boneScratch[count] = chains[d][j];
                weightScratch[count++] = share;
                handed += share;
            }
        }

        if (handed <= 0f)
            return false;

        weightScratch[rootSlot] = Math.max(0f, rootWeight - handed);
        writeVertex(riggedMeshStruct, vertexIndex, count);

        return true;
    }

    private float resolveJointShare(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            CharacterDigitStruct characterDigitStruct,
            int joint,
            boolean whole) {

        float x = riggedMeshStruct.getX(vertexIndex);
        float y = riggedMeshStruct.getY(vertexIndex);
        float z = riggedMeshStruct.getZ(vertexIndex);
        float total = 0f;

        for (int j = 0; j < characterDigitStruct.getJointCount(); j++)
            total += distance(characterDigitStruct.getJoint(j), characterDigitStruct.getSegmentEnd(j));

        if (total <= 0f)
            return 0f;

        float nearest = Float.MAX_VALUE;
        float along = 0f;
        float reached = 0f;

        for (int j = 0; j < characterDigitStruct.getJointCount(); j++) {

            Vector3 a = characterDigitStruct.getJoint(j);
            Vector3 b = characterDigitStruct.getSegmentEnd(j);
            float length = distance(a, b);
            float t = Math.clamp(
                    ((x - a.x) * (b.x - a.x) + (y - a.y) * (b.y - a.y) + (z - a.z) * (b.z - a.z)) / (length * length),
                    CharacterEditorSetting.CHARACTER_WEIGHT_SEGMENT_REACH_MIN,
                    CharacterEditorSetting.CHARACTER_WEIGHT_SEGMENT_REACH_MAX);
            float held = Math.clamp(t, 0f, 1f);
            float dx = x - (a.x + (b.x - a.x) * held);
            float dy = y - (a.y + (b.y - a.y) * held);
            float dz = z - (a.z + (b.z - a.z) * held);
            float gap = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (gap < nearest) {
                nearest = gap;
                along = (reached + t * length) / total;
            }

            reached += length;
        }

        float blend = characterDigitStruct.getJointCount() == 1
                ? CharacterEditorSetting.CHARACTER_RIG_WEIGHT_BALL_BLEND
                : CharacterEditorSetting.CHARACTER_RIG_WEIGHT_BLEND;
        float start = jointStart(characterDigitStruct, joint, total);
        float share = CurveUtility.smoothstep(start - blend, start + blend, along);

        if (joint + 1 < characterDigitStruct.getJointCount()) {
            float end = jointStart(characterDigitStruct, joint + 1, total);

            share *= 1f - CurveUtility.smoothstep(end - blend, end + blend, along);
        }

        if (whole)
            return share;

        float fade = Math.max(0f, 1f - nearest / CharacterEditorSetting.CHARACTER_RIG_WEIGHT_PALM_REACH);

        return share * fade * fade * CharacterEditorSetting.CHARACTER_RIG_WEIGHT_PALM_SHARE;
    }

    private float jointStart(CharacterDigitStruct characterDigitStruct, int joint, float total) {

        float reached = 0f;

        for (int j = 0; j < joint; j++)
            reached += distance(characterDigitStruct.getJoint(j), characterDigitStruct.getSegmentEnd(j));

        return reached / total;
    }

    private float distance(Vector3 a, Vector3 b) {

        float dx = b.x - a.x;
        float dy = b.y - a.y;
        float dz = b.z - a.z;

        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    boolean setBoneWeight(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int boneIndex, float weight) {

        float target = CharacterViewUtility.clamp(weight, 0f, 1f);
        int count = gather(riggedMeshStruct, vertexIndex);
        int slot = findSlot(boneIndex, count);
        float others = 0f;

        for (int i = 0; i < count; i++)
            if (i != slot)
                others += weightScratch[i];

        if (others <= CharacterEditorSetting.CHARACTER_MESH_WEIGHT_EPSILON) {

            if (target <= CharacterEditorSetting.CHARACTER_MESH_WEIGHT_EPSILON)
                return false;

            boneScratch[0] = boneIndex;
            weightScratch[0] = 1f;
            writeVertex(riggedMeshStruct, vertexIndex, 1);
            return true;
        }

        if (slot == EngineSetting.INDEX_NOT_FOUND) {

            if (target <= CharacterEditorSetting.CHARACTER_MESH_WEIGHT_EPSILON)
                return false;

            slot = count++;
            boneScratch[slot] = boneIndex;
        }

        float scale = (1f - target) / others;

        for (int i = 0; i < count; i++)
            weightScratch[i] = i == slot ? target : weightScratch[i] * scale;

        writeVertex(riggedMeshStruct, vertexIndex, count);

        return true;
    }

    private int gather(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        int count = riggedMeshStruct.getInfluenceCount(vertexIndex);

        for (int i = 0; i < count; i++) {
            boneScratch[i] = riggedMeshStruct.getInfluenceBone(vertexIndex, i);
            weightScratch[i] = riggedMeshStruct.getInfluenceWeight(vertexIndex, i);
        }

        return count;
    }

    private int findSlot(int boneIndex, int count) {

        for (int i = 0; i < count; i++)
            if (boneScratch[i] == boneIndex)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void writeVertex(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int count) {

        count = dropLight(count);

        float sum = 0f;

        for (int i = 0; i < count; i++)
            sum += weightScratch[i];

        if (count == 0 || sum <= 0f)
            return;

        float rounded = 0f;
        int heaviest = 0;

        for (int i = 0; i < count; i++) {

            weightScratch[i] = CharacterViewUtility.round(weightScratch[i] / sum);
            rounded += weightScratch[i];

            if (weightScratch[i] > weightScratch[heaviest])
                heaviest = i;
        }

        weightScratch[heaviest] = CharacterViewUtility.round(weightScratch[heaviest] + 1f - rounded);
        riggedMeshStruct.clearInfluences(vertexIndex);

        for (int i = 0; i < count; i++)
            if (weightScratch[i] > 0f)
                riggedMeshStruct.addInfluence(vertexIndex, boneScratch[i], weightScratch[i]);
    }

    private int dropLight(int count) {

        for (int i = count - 1; i >= 0; i--)
            if (weightScratch[i] <= CharacterEditorSetting.CHARACTER_MESH_WEIGHT_EPSILON && count > 1)
                count = removeSlot(i, count);

        while (count > GeometrySetting.MAX_BONE_INFLUENCES)
            count = removeSlot(findLightest(count), count);

        return count;
    }

    private int findLightest(int count) {

        int lightest = 0;

        for (int i = 1; i < count; i++)
            if (weightScratch[i] < weightScratch[lightest])
                lightest = i;

        return lightest;
    }

    private int removeSlot(int slot, int count) {

        for (int i = slot; i < count - 1; i++) {
            boneScratch[i] = boneScratch[i + 1];
            weightScratch[i] = weightScratch[i + 1];
        }

        return count - 1;
    }

    // Blend \\

    private void resolveBlend(RiggedMeshStruct riggedMeshStruct, int vertexIndex, float amount) {

        if (amount <= 0f) {
            recordBlend(riggedMeshStruct, vertexIndex);
            return;
        }

        blendTowardNeighbours(riggedMeshStruct, vertexIndex, amount);
    }

    private void recordBlend(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        int count = riggedMeshStruct.getInfluenceCount(vertexIndex);

        for (int i = 0; i < GeometrySetting.MAX_BONE_INFLUENCES; i++) {
            blendBones.add(
                    i < count ? riggedMeshStruct.getInfluenceBone(vertexIndex, i) : EngineSetting.INDEX_NOT_FOUND);
            blendWeights.add(i < count ? riggedMeshStruct.getInfluenceWeight(vertexIndex, i) : 0f);
        }
    }

    private void blendTowardNeighbours(RiggedMeshStruct riggedMeshStruct, int vertexIndex, float amount) {

        int boneCount = riggedMeshStruct.getRigHandle().getBoneCount();

        if (boneTotals.length < boneCount)
            this.boneTotals = new float[boneCount];

        touchedBones.clear();

        int neighbours = accumulateNeighbours(riggedMeshStruct, vertexIndex);

        for (int i = 0; i < touchedBones.size(); i++) {

            int bone = touchedBones.getInt(i);
            float average = boneTotals[bone] / neighbours;

            boneTotals[bone] = riggedMeshStruct.getBoneWeight(vertexIndex, bone) * (1f - amount) + average * amount;
        }

        int count = 0;

        for (int i = 0; i < touchedBones.size(); i++) {

            int bone = touchedBones.getInt(i);

            if (count <= GeometrySetting.MAX_BONE_INFLUENCES) {
                boneScratch[count] = bone;
                weightScratch[count] = boneTotals[bone];
                count++;
            } else {
                int lightest = findLightest(count);

                if (boneTotals[bone] > weightScratch[lightest]) {
                    boneScratch[lightest] = bone;
                    weightScratch[lightest] = boneTotals[bone];
                }
            }

            boneTotals[bone] = 0f;
        }

        count = dropLight(count);

        float sum = 0f;

        for (int i = 0; i < count; i++)
            sum += weightScratch[i];

        int base = vertexIndex * GeometrySetting.MAX_BONE_INFLUENCES;

        while (blendBones.size() < base + GeometrySetting.MAX_BONE_INFLUENCES) {
            blendBones.add(EngineSetting.INDEX_NOT_FOUND);
            blendWeights.add(0f);
        }

        for (int i = 0; i < GeometrySetting.MAX_BONE_INFLUENCES; i++) {
            blendBones.set(base + i, i < count ? boneScratch[i] : EngineSetting.INDEX_NOT_FOUND);
            blendWeights.set(base + i, i < count && sum > 0f ? weightScratch[i] / sum : 0f);
        }
    }

    private int accumulateNeighbours(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        int neighbours = 1;

        accumulate(riggedMeshStruct, vertexIndex, 1f);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (!riggedMeshStruct.usesVertex(f, vertexIndex))
                continue;

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int other = riggedMeshStruct.getFaceVertex(f, c);

                if (other == vertexIndex)
                    continue;

                accumulate(riggedMeshStruct, other, 1f);
                neighbours++;
            }
        }

        return neighbours;
    }

    private void accumulate(RiggedMeshStruct riggedMeshStruct, int vertexIndex, float share) {
        for (int i = 0; i < riggedMeshStruct.getInfluenceCount(vertexIndex); i++)
            addTotal(
                    riggedMeshStruct.getInfluenceBone(vertexIndex, i),
                    riggedMeshStruct.getInfluenceWeight(vertexIndex, i) * share);
    }

    private void addTotal(int bone, float weight) {

        if (boneTotals[bone] == 0f && !touchedBones.contains(bone))
            touchedBones.add(bone);

        boneTotals[bone] += weight;
    }

    private void applyBlend(RiggedMeshStruct riggedMeshStruct) {
        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {

            if (!changedVertices.getBoolean(v))
                continue;

            int base = v * GeometrySetting.MAX_BONE_INFLUENCES;
            int count = 0;

            for (int i = 0; i < GeometrySetting.MAX_BONE_INFLUENCES; i++) {

                int bone = blendBones.getInt(base + i);

                if (bone == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                boneScratch[count] = bone;
                weightScratch[count] = blendWeights.getFloat(base + i);
                count++;
            }

            if (count > 0)
                writeVertex(riggedMeshStruct, v, count);
        }
    }

    void remapBones(RiggedMeshStruct riggedMeshStruct, int[] remap) {

        beginTotals(riggedMeshStruct);

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {

            for (int i = 0; i < riggedMeshStruct.getInfluenceCount(v); i++) {

                int bone = remap[riggedMeshStruct.getInfluenceBone(v, i)];

                if (boneTotals[bone] == 0f && !touchedBones.contains(bone))
                    touchedBones.add(bone);

                boneTotals[bone] += riggedMeshStruct.getInfluenceWeight(v, i);
            }

            writeTotals(riggedMeshStruct, v);
            touchedBones.clear();
        }
    }

    boolean fitsBones(RiggedMeshStruct riggedMeshStruct, int boneCount) {

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            for (int i = 0; i < riggedMeshStruct.getInfluenceCount(v); i++)
                if (riggedMeshStruct.getInfluenceBone(v, i) >= boneCount)
                    return false;

        return true;
    }

    void average(RiggedMeshStruct riggedMeshStruct, IntArrayList vertices, int targetVertex) {

        beginTotals(riggedMeshStruct);

        for (int i = 0; i < vertices.size(); i++)
            accumulate(riggedMeshStruct, vertices.getInt(i), 1f);

        writeTotals(riggedMeshStruct, targetVertex);
    }

    void blend(
            RiggedMeshStruct riggedMeshStruct,
            IntArrayList vertices,
            FloatArrayList vertexShares,
            int targetVertex) {

        beginTotals(riggedMeshStruct);

        for (int i = 0; i < vertices.size(); i++)
            accumulate(riggedMeshStruct, vertices.getInt(i), vertexShares.getFloat(i));

        writeTotals(riggedMeshStruct, targetVertex);
    }

    private void beginTotals(RiggedMeshStruct riggedMeshStruct) {

        int boneCount = riggedMeshStruct.getRigHandle().getBoneCount();

        if (boneTotals.length < boneCount)
            this.boneTotals = new float[boneCount];

        touchedBones.clear();
    }

    private void writeTotals(RiggedMeshStruct riggedMeshStruct, int targetVertex) {

        int count = 0;

        for (int i = 0; i < touchedBones.size(); i++) {

            int bone = touchedBones.getInt(i);

            if (count <= GeometrySetting.MAX_BONE_INFLUENCES) {
                boneScratch[count] = bone;
                weightScratch[count] = boneTotals[bone];
                count++;
            } else {
                int lightest = findLightest(count);

                if (boneTotals[bone] > weightScratch[lightest]) {
                    boneScratch[lightest] = bone;
                    weightScratch[lightest] = boneTotals[bone];
                }
            }

            boneTotals[bone] = 0f;
        }

        writeVertex(riggedMeshStruct, targetVertex, count);
    }

    // Mirror \\

    void copyMirrored(RiggedMeshStruct riggedMeshStruct, int fromVertex, int toVertex, int[] mirrorBones) {

        int count = riggedMeshStruct.getInfluenceCount(fromVertex);

        for (int i = 0; i < count; i++) {
            boneScratch[i] = mirrorBones[riggedMeshStruct.getInfluenceBone(fromVertex, i)];
            weightScratch[i] = riggedMeshStruct.getInfluenceWeight(fromVertex, i);
        }

        riggedMeshStruct.clearInfluences(toVertex);

        for (int i = 0; i < count; i++)
            riggedMeshStruct.addInfluence(toVertex, boneScratch[i], weightScratch[i]);
    }

    void symmetrizeWeights(RiggedMeshStruct riggedMeshStruct, int vertexIndex, int[] mirrorBones) {

        beginTotals(riggedMeshStruct);

        for (int i = 0; i < riggedMeshStruct.getInfluenceCount(vertexIndex); i++) {

            int bone = riggedMeshStruct.getInfluenceBone(vertexIndex, i);
            float half = riggedMeshStruct.getInfluenceWeight(
                    vertexIndex, i) * CharacterEditorSetting.CHARACTER_SYMMETRY_HALF;

            addTotal(bone, half);
            addTotal(mirrorBones[bone], half);
        }

        writeTotals(riggedMeshStruct, vertexIndex);
    }

    int[] resolveMirrorBones(RigHandle rigHandle) {

        int[] mirrorBones = rig2MirrorBones.get(rigHandle);

        if (mirrorBones != null)
            return mirrorBones;

        mirrorBones = new int[rigHandle.getBoneCount()];

        for (int i = 0; i < mirrorBones.length; i++) {

            String mirrorName = CharacterMeshUtility.toMirrorBoneName(rigHandle.getBone(i).getName());

            mirrorBones[i] = rigHandle.hasBone(mirrorName) ? rigHandle.getBoneIndex(mirrorName) : i;
        }

        rig2MirrorBones.put(rigHandle, mirrorBones);

        return mirrorBones;
    }

    int resolveMirrorBone(RigHandle rigHandle, int boneIndex) {
        return resolveMirrorBones(rigHandle)[boneIndex];
    }

    // Change \\

    private void beginChange(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        characterHistoryBranch.begin(characterMeshDocumentInstance);
        resetChanged(characterMeshDocumentInstance.getMesh());
    }

    private void finishChange(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        for (int i = 0; i < characterMeshDocumentInstance.getSelection().size(); i++)
            if (characterMeshDocumentInstance.isSelected(i))
                changedVertices.set(i, true);

        mirrorChanged(characterMeshDocumentInstance);
        characterMeshBranch.finishEdit(characterMeshDocumentInstance);
    }

    private void resetChanged(RiggedMeshStruct riggedMeshStruct) {

        changedVertices.clear();
        changedVertices.size(riggedMeshStruct.getVertexCount());
    }

    private void mirrorChanged(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (!characterEditorManager.isMirror())
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        IntArrayList mirrorVertices = characterSelectionBranch.resolveMirror(characterMeshDocumentInstance);
        int[] mirrorBones = resolveMirrorBones(riggedMeshStruct.getRigHandle());

        for (int i = 0; i < changedVertices.size(); i++) {

            int mirror = mirrorVertices.getInt(i);

            if (changedVertices.getBoolean(i) && mirror != EngineSetting.INDEX_NOT_FOUND && mirror != i
                    && !changedVertices.getBoolean(mirror)
                    && characterEditorManager.isInRegion(characterMeshDocumentInstance, mirror))
                copyMirrored(riggedMeshStruct, i, mirror, mirrorBones);
        }
    }
}

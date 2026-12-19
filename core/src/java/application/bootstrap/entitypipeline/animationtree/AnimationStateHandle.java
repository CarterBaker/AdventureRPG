package application.bootstrap.entitypipeline.animationtree;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.animationpipeline.animation.AnimationClipUtility;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.geometrypipeline.rig.RigBoneStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.EngineSetting;
import engine.root.HandlePackage;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

public class AnimationStateHandle extends HandlePackage {

    /*
     * Per-entity playback of an animation tree. Tracks each layer's node,
     * cross-fade and phase, blends clips with Hermite-sampled tracks as
     * offsets from the bind pose, stacks override and additive layers
     * through bone masks — every turn held as a unit quaternion, a clip's
     * Euler keys turned into one as sampled, blended by slerp, an additive
     * layer multiplied on and each bone's bind rotation composed before its
     * pose — and writes the per-bone skinning matrices rendering consumes. A
     * layer with a node for the entity's current action plays it in place of
     * its state node, its phase pinned to the action's phase so a swing's
     * strike always lands on the strike frame; a new action on the node
     * already playing fades in from the pose it left. An action carrying a
     * weapon clip made for the tree's rig plays that clip in its node's
     * place, and the layer fades out of it from a captured pose, so a weapon
     * brings its own moves to any tree that maps the action. A posture —
     * rotations set per bone by whoever poses the body by hand, as the first
     * person view bends and twists the chest after the look, or an editor
     * turns a bone out of the way — is laid over the blended tree, a clip
     * struck still and the rest pose alike, and stays until it is set
     * again. The face's expressions — clips of face bones an appearance
     * plays, each at its own phase and level — are laid additively over the
     * tree, a clip struck still and the rest pose alike, beneath the
     * posture. The appearance's
     * shaping — a move and a turn per bone, as face sliders drive a face rig
     * — sits on the bind pose under all of it. The rig's spring chains are
     * simulated over the finished pose every update, in the frame the body
     * last stood in (setSpringFrame), each chain running only while
     * something worn weighs onto it, and laid over every pose the tree gives
     * until the next update. poseClip() and poseRest() pose the rig outside
     * the tree for editors, exactly as keyed, and the springs start again at
     * the pose once the tree plays. All arrays are allocated once in
     * constructor(), so updates never allocate.
     */

    // Rig — and the structure revision of the rig the per-bone arrays are laid out for
    private RigHandle rigHandle;
    private AnimationTreeHandle animationTreeHandle;
    private int rigRevision;

    // Parameters — indexed by AnimationParameter ordinal
    private float[] parameters;

    // Layers — indexed by layer
    private int[] layerCurrentNodes;
    private int[] layerPreviousNodes;
    private int[] layerPendingNodes;
    private float[] layerPendingElapsed;
    private float[] layerActivations;
    private float[] layerBlendElapsed;
    private float[] layerBlendDurations;
    private boolean[] layerCaptured;
    private float[][] layerNodePhases;

    // Actions — per layer, whether its current node follows the action, the action it last followed, and the
    // weapon clip its current node plays in place of its own
    private boolean[] layerActionDriven;
    private int[] layerActionSequences;
    private AnimationClipHandle[] layerMoveClips;
    private float actionPhase;

    // Layer Pose — the offsets each layer last produced, per bone
    private Vector3[][] layerPositions;
    private Quaternion[][] layerRotations;
    private Vector3[][] layerScales;

    // Capture — the frozen layer pose an interrupted cross-fade fades out of
    private Vector3[][] capturePositions;
    private Quaternion[][] captureRotations;
    private Vector3[][] captureScales;

    // Proportions — per bone, non-inherited
    private Vector3[] boneProportions;

    // Shaping — per bone, the move in blocks and the turn in degrees the appearance lays on the bind pose
    private Vector3[] boneShapePositions;
    private Vector3[] boneShapeRotations;

    // Posture — per bone, rotation in degrees laid over the tree's pose
    private Vector3[] bonePostures;

    // Springs — simulated over the pose, stepped by the time the update hands them
    private AnimationSpringStruct springs;
    private float springTime;

    // Expressions — the face layer an appearance hands over: per expression its clip, the phase it plays at and its
    // level; none until one is handed over
    private AnimationClipHandle[] expressionClips;
    private float[] expressionPhases;
    private float[] expressionLevels;

    // Output — consumed by rendering
    private Matrix4[] skinningMatrices;

    // Scratch — reused every update(), never reallocated
    private Matrix4[] currentWorldMatrices;
    private Matrix4 localScratch;
    private Matrix4 proportionScratch;
    private Matrix4 matrixScratchA;
    private Vector3 positionScratch;
    private Quaternion rotationScratch;
    private Vector3 scaleScratch;
    private Vector3 nodePositionScratch;
    private Quaternion nodeRotationScratch;
    private Vector3 nodeScaleScratch;
    private Vector3 clipPositionScratch;
    private Quaternion clipRotationScratch;
    private Vector3 clipScaleScratch;
    private Vector3 eulerScratch;
    private Quaternion boneTurnScratch;
    private Quaternion turnScratch;

    // Bracket — the two clips a node blends between this sample
    private int bracketLow;
    private int bracketHigh;
    private float bracketWeight;

    // Constructor \\

    public void constructor(AnimationTreeHandle animationTreeHandle, EntityState initialState) {

        // Rig
        this.animationTreeHandle = animationTreeHandle;
        this.rigHandle = animationTreeHandle.getRigHandle();

        // Parameters
        this.parameters = new float[AnimationParameter.VALUES.length];

        // Expressions
        this.expressionClips = new AnimationClipHandle[0];
        this.expressionPhases = new float[0];
        this.expressionLevels = new float[0];

        int layerCount = animationTreeHandle.getLayerCount();

        // Layers
        this.layerCurrentNodes = new int[layerCount];
        this.layerPreviousNodes = new int[layerCount];
        this.layerPendingNodes = new int[layerCount];
        this.layerPendingElapsed = new float[layerCount];
        this.layerActivations = new float[layerCount];
        this.layerBlendElapsed = new float[layerCount];
        this.layerBlendDurations = new float[layerCount];
        this.layerCaptured = new boolean[layerCount];
        this.layerNodePhases = new float[layerCount][];

        // Actions
        this.layerActionDriven = new boolean[layerCount];
        this.layerActionSequences = new int[layerCount];
        this.layerMoveClips = new AnimationClipHandle[layerCount];

        // Layer Pose and Capture
        this.layerPositions = new Vector3[layerCount][];
        this.layerRotations = new Quaternion[layerCount][];
        this.layerScales = new Vector3[layerCount][];
        this.capturePositions = new Vector3[layerCount][];
        this.captureRotations = new Quaternion[layerCount][];
        this.captureScales = new Vector3[layerCount][];

        for (int l = 0; l < layerCount; l++) {
            layerNodePhases[l] = new float[animationTreeHandle.getLayer(l).getNodeCount()];
            layerCurrentNodes[l] = EngineSetting.INDEX_NOT_FOUND;
            layerPreviousNodes[l] = EngineSetting.INDEX_NOT_FOUND;
            layerPendingNodes[l] = EngineSetting.INDEX_NOT_FOUND;
        }

        // Output
        this.boneProportions = null;
        this.boneShapePositions = null;
        this.boneShapeRotations = null;
        this.bonePostures = null;
        this.skinningMatrices = null;
        this.currentWorldMatrices = null;

        layBones();

        // Scratch
        this.localScratch = new Matrix4();
        this.proportionScratch = new Matrix4();
        this.matrixScratchA = new Matrix4();
        this.positionScratch = new Vector3();
        this.rotationScratch = new Quaternion(1f, 0f, 0f, 0f);
        this.scaleScratch = new Vector3();
        this.nodePositionScratch = new Vector3();
        this.nodeRotationScratch = new Quaternion(1f, 0f, 0f, 0f);
        this.nodeScaleScratch = new Vector3();
        this.clipPositionScratch = new Vector3();
        this.clipRotationScratch = new Quaternion(1f, 0f, 0f, 0f);
        this.clipScaleScratch = new Vector3();
        this.eulerScratch = new Vector3();
        this.boneTurnScratch = new Quaternion(1f, 0f, 0f, 0f);
        this.turnScratch = new Quaternion(1f, 0f, 0f, 0f);

        // Playback
        enterInitialNodes(initialState);

        evaluatePose();
    }

    private void enterInitialNodes(EntityState initialState) {

        for (int l = 0; l < animationTreeHandle.getLayerCount(); l++) {

            AnimationLayerStruct layer = animationTreeHandle.getLayer(l);

            if (!layer.hasStateNode(initialState.ordinal()))
                continue;

            enterNode(l, layer.getStateNode(initialState.ordinal()), false);
            layerActivations[l] = 1f;
        }
    }

    // Bones \\

    // Lays the per-bone arrays out again whenever the rig's bones changed since they were laid
    private void holdRig() {

        if (rigRevision != rigHandle.getStructureRevision())
            layBones();
    }

    // Every per-bone array sized to the rig's bones, each bone already held keeping its entries and each new one at
    // rest, the springs started again on the rig's chains; the pose follows at the next update or pose
    private void layBones() {

        int boneCount = rigHandle.getBoneCount();

        for (int l = 0; l < layerPositions.length; l++) {
            layerPositions[l] = resizeVectors(layerPositions[l], boneCount, 0f);
            layerRotations[l] = resizeQuaternions(layerRotations[l], boneCount);
            layerScales[l] = resizeVectors(layerScales[l], boneCount, 1f);
            capturePositions[l] = resizeVectors(capturePositions[l], boneCount, 0f);
            captureRotations[l] = resizeQuaternions(captureRotations[l], boneCount);
            captureScales[l] = resizeVectors(captureScales[l], boneCount, 1f);
        }

        this.boneProportions = resizeVectors(boneProportions, boneCount, 1f);
        this.boneShapePositions = resizeVectors(boneShapePositions, boneCount, 0f);
        this.boneShapeRotations = resizeVectors(boneShapeRotations, boneCount, 0f);
        this.bonePostures = resizeVectors(bonePostures, boneCount, 0f);
        this.skinningMatrices = resizeMatrices(skinningMatrices, boneCount);
        this.currentWorldMatrices = resizeMatrices(currentWorldMatrices, boneCount);
        this.springs = new AnimationSpringStruct(rigHandle);
        this.rigRevision = rigHandle.getStructureRevision();
    }

    private static Vector3[] resizeVectors(Vector3[] vectors, int count, float fill) {

        if (vectors != null && vectors.length == count)
            return vectors;

        Vector3[] resized = new Vector3[count];
        int kept = vectors != null ? Math.min(vectors.length, count) : 0;

        if (kept > 0)
            System.arraycopy(vectors, 0, resized, 0, kept);

        for (int i = kept; i < count; i++)
            resized[i] = new Vector3(fill, fill, fill);

        return resized;
    }

    private static Quaternion[] resizeQuaternions(Quaternion[] quaternions, int count) {

        if (quaternions != null && quaternions.length == count)
            return quaternions;

        Quaternion[] resized = new Quaternion[count];
        int kept = quaternions != null ? Math.min(quaternions.length, count) : 0;

        if (kept > 0)
            System.arraycopy(quaternions, 0, resized, 0, kept);

        for (int i = kept; i < count; i++)
            resized[i] = new Quaternion(1f, 0f, 0f, 0f);

        return resized;
    }

    private static Matrix4[] resizeMatrices(Matrix4[] matrices, int count) {

        if (matrices != null && matrices.length == count)
            return matrices;

        Matrix4[] resized = new Matrix4[count];
        int kept = matrices != null ? Math.min(matrices.length, count) : 0;

        if (kept > 0)
            System.arraycopy(matrices, 0, resized, 0, kept);

        for (int i = kept; i < count; i++)
            resized[i] = new Matrix4();

        return resized;
    }

    // Parameters \\

    public void setParameter(AnimationParameter parameter, float value) {
        parameters[parameter.ordinal()] = value;
    }

    // Proportions \\

    public void setBoneProportion(int boneIndex, float x, float y, float z) {
        holdRig();
        boneProportions[boneIndex].set(x, y, z);
    }

    public Vector3 getBoneProportion(int boneIndex) {
        holdRig();
        return boneProportions[boneIndex];
    }

    // Shaping \\

    // How the appearance shapes a bone's bind pose under every pose: its joint moved and its turn added to
    public void setBoneShape(int boneIndex, Vector3 position, Vector3 rotation) {
        holdRig();
        boneShapePositions[boneIndex].set(position);
        boneShapeRotations[boneIndex].set(rotation);
    }

    public void clearBoneShape(int boneIndex) {
        holdRig();
        boneShapePositions[boneIndex].set(0f, 0f, 0f);
        boneShapeRotations[boneIndex].set(0f, 0f, 0f);
    }

    public Vector3 getBoneShapePosition(int boneIndex) {
        holdRig();
        return boneShapePositions[boneIndex];
    }

    public Vector3 getBoneShapeRotation(int boneIndex) {
        holdRig();
        return boneShapeRotations[boneIndex];
    }

    // Posture \\

    public void setBonePosture(int boneIndex, float x, float y, float z) {
        holdRig();
        bonePostures[boneIndex].set(x, y, z);
    }

    // Expressions \\

    // The face layer laid over every pose: the arrays are the appearance's own, read at every pose, never copied
    public void setExpressionLayer(AnimationClipHandle[] clips, float[] phases, float[] levels) {
        this.expressionClips = clips;
        this.expressionPhases = phases;
        this.expressionLevels = levels;
    }

    // Every expression playing that keys the bone, its offset added on by its level
    private void applyExpressions(int boneIndex) {

        for (int e = 0; e < expressionClips.length; e++) {

            float level = expressionLevels[e];

            if (level <= 0f || !expressionClips[e].hasBoneTrack(boneIndex))
                continue;

            AnimationClipUtility.sampleClip(
                    expressionClips[e],
                    expressionPhases[e],
                    boneIndex,
                    clipPositionScratch,
                    eulerScratch,
                    clipScaleScratch);
            TransformUtility.toQuaternion(eulerScratch, clipRotationScratch);
            addOffset(clipPositionScratch, clipRotationScratch, clipScaleScratch, level);
        }
    }

    // Springs \\

    // How the body stands turned and sized in the world and how far it travelled since the last update, for the
    // springs to keep their momentum through
    public void setSpringFrame(Matrix4 bodyFrame, float travelX, float travelY, float travelZ) {
        springs.setFrame(bodyFrame, travelX, travelY, travelZ);
    }

    // How fast the air moves past the body, in blocks a second along the world's axes, for the springs' drag
    public void setSpringWind(float x, float y, float z) {
        springs.setWind(x, y, z);
    }

    // Whether a spring chain runs, off for one nothing worn weighs onto
    public void setSpringActive(int chainIndex, boolean active) {
        holdRig();
        springs.setActive(chainIndex, active);
    }

    // Update \\

    public void update(
            EntityState movementState,
            EntityAction action,
            AnimationClipHandle actionClip,
            float actionPhase,
            int actionSequence,
            float deltaTime) {

        holdRig();

        this.actionPhase = actionPhase;
        AnimationClipHandle moveClip = resolveMoveClip(actionClip);

        for (int l = 0; l < animationTreeHandle.getLayerCount(); l++) {

            AnimationLayerStruct layer = animationTreeHandle.getLayer(l);
            layerActionDriven[l] = layer.hasActionNode(action.ordinal());

            if (layerActionDriven[l])
                resolveActionNode(l, layer.getActionNode(action.ordinal()), moveClip, actionSequence, deltaTime);
            else
                resolveLayerNode(l, movementState.ordinal(), deltaTime);

            advanceLayer(l, deltaTime);
        }

        this.springTime = deltaTime;
        evaluatePose();
    }

    public void refreshPose() {
        holdRig();
        evaluatePose();
    }

    // Layer State \\

    private void resolveLayerNode(int layerIndex, int stateOrdinal, float deltaTime) {

        AnimationLayerStruct layer = animationTreeHandle.getLayer(layerIndex);
        float fadeStep = layer.getBlendDuration() > 0f ? deltaTime / layer.getBlendDuration() : 1f;

        if (!layer.hasStateNode(stateOrdinal)) {
            layerPendingNodes[layerIndex] = EngineSetting.INDEX_NOT_FOUND;
            layerActivations[layerIndex] = Math.max(0f, layerActivations[layerIndex] - fadeStep);
            return;
        }

        int targetNode = layer.getStateNode(stateOrdinal);

        if (layerActivations[layerIndex] <= 0f)
            enterNode(layerIndex, targetNode, false);
        else if (targetNode == layerCurrentNodes[layerIndex])
            layerPendingNodes[layerIndex] = EngineSetting.INDEX_NOT_FOUND;
        else if (isPendingReady(layerIndex, targetNode, deltaTime))
            enterNode(layerIndex, targetNode, true);

        layerActivations[layerIndex] = Math.min(1f, layerActivations[layerIndex] + fadeStep);
    }

    // A weapon clip plays only on the rig it was made for
    private AnimationClipHandle resolveMoveClip(AnimationClipHandle actionClip) {
        return actionClip != null && actionClip.getRigHandle() == rigHandle ? actionClip : null;
    }

    // An action takes its node at once; a fresh action on the node already playing fades in from where it left
    private void resolveActionNode(
            int layerIndex,
            int actionNode,
            AnimationClipHandle moveClip,
            int actionSequence,
            float deltaTime) {

        AnimationLayerStruct layer = animationTreeHandle.getLayer(layerIndex);
        float fadeStep = layer.getBlendDuration() > 0f ? deltaTime / layer.getBlendDuration() : 1f;

        if (layerActivations[layerIndex] <= 0f)
            enterNode(layerIndex, actionNode, false);
        else if (actionNode != layerCurrentNodes[layerIndex])
            enterNode(layerIndex, actionNode, true);
        else if (actionSequence != layerActionSequences[layerIndex])
            restartNode(layerIndex, actionNode);

        layerMoveClips[layerIndex] = moveClip;
        layerActionSequences[layerIndex] = actionSequence;
        layerPendingNodes[layerIndex] = EngineSetting.INDEX_NOT_FOUND;
        layerActivations[layerIndex] = Math.min(1f, layerActivations[layerIndex] + fadeStep);
    }

    private void restartNode(int layerIndex, int nodeIndex) {

        float blendDuration = animationTreeHandle.getLayer(layerIndex).getNode(nodeIndex).getBlendDuration();

        captureLayer(layerIndex);
        layerBlendElapsed[layerIndex] = 0f;
        layerBlendDurations[layerIndex] = blendDuration;
        layerCaptured[layerIndex] = blendDuration > 0f;
    }

    private boolean isPendingReady(int layerIndex, int targetNode, float deltaTime) {

        if (layerPendingNodes[layerIndex] != targetNode) {
            layerPendingNodes[layerIndex] = targetNode;
            layerPendingElapsed[layerIndex] = 0f;
        }

        layerPendingElapsed[layerIndex] += deltaTime;

        AnimationNodeStruct node = animationTreeHandle.getLayer(layerIndex).getNode(targetNode);

        return layerPendingElapsed[layerIndex] >= node.getDelay();
    }

    private void enterNode(int layerIndex, int targetNode, boolean crossFade) {

        AnimationLayerStruct layer = animationTreeHandle.getLayer(layerIndex);
        int outgoingNode = layerCurrentNodes[layerIndex];
        float blendDuration = crossFade ? layer.getTransitionBlend(outgoingNode, targetNode) : 0f;

        if (blendDuration > 0f && (isLayerBlending(layerIndex) || layerMoveClips[layerIndex] != null))
            captureLayer(layerIndex);
        else {
            layerPreviousNodes[layerIndex] = blendDuration > 0f ? outgoingNode : EngineSetting.INDEX_NOT_FOUND;
            layerCaptured[layerIndex] = false;
        }

        layerNodePhases[layerIndex][targetNode] = resolveEntryPhase(layerIndex, outgoingNode, targetNode);
        layerCurrentNodes[layerIndex] = targetNode;
        layerPendingNodes[layerIndex] = EngineSetting.INDEX_NOT_FOUND;
        layerMoveClips[layerIndex] = null;
        layerBlendElapsed[layerIndex] = 0f;
        layerBlendDurations[layerIndex] = blendDuration;
    }

    // Two looping nodes share a phase across the switch, so footfalls carry from one gait into the next
    private float resolveEntryPhase(int layerIndex, int outgoingNode, int targetNode) {

        if (outgoingNode == EngineSetting.INDEX_NOT_FOUND)
            return 0f;

        AnimationLayerStruct layer = animationTreeHandle.getLayer(layerIndex);

        if (!layer.getNode(outgoingNode).isLooping() || !layer.getNode(targetNode).isLooping())
            return 0f;

        return layerNodePhases[layerIndex][outgoingNode];
    }

    private void captureLayer(int layerIndex) {

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {
            capturePositions[layerIndex][i].set(layerPositions[layerIndex][i]);
            captureRotations[layerIndex][i].set(layerRotations[layerIndex][i]);
            captureScales[layerIndex][i].set(layerScales[layerIndex][i]);
        }

        layerPreviousNodes[layerIndex] = EngineSetting.INDEX_NOT_FOUND;
        layerCaptured[layerIndex] = true;
    }

    private boolean isLayerBlending(int layerIndex) {
        return layerBlendElapsed[layerIndex] < layerBlendDurations[layerIndex];
    }

    // Playback \\

    private void advanceLayer(int layerIndex, float deltaTime) {

        if (layerActivations[layerIndex] <= 0f)
            return;

        if (layerActionDriven[layerIndex])
            layerNodePhases[layerIndex][layerCurrentNodes[layerIndex]] = actionPhase;
        else if (layerMoveClips[layerIndex] != null)
            advanceMoveClip(layerIndex, deltaTime);
        else
            advanceNode(layerIndex, layerCurrentNodes[layerIndex], deltaTime);

        if (!isLayerBlending(layerIndex))
            return;

        layerBlendElapsed[layerIndex] += deltaTime;

        if (layerPreviousNodes[layerIndex] != EngineSetting.INDEX_NOT_FOUND)
            advanceNode(layerIndex, layerPreviousNodes[layerIndex], deltaTime);

        if (isLayerBlending(layerIndex))
            return;

        layerPreviousNodes[layerIndex] = EngineSetting.INDEX_NOT_FOUND;
        layerCaptured[layerIndex] = false;
    }

    private void advanceNode(int layerIndex, int nodeIndex, float deltaTime) {

        AnimationNodeStruct node = animationTreeHandle.getLayer(layerIndex).getNode(nodeIndex);

        resolveBracket(node);

        float lowFrequency = 1f / node.getClip(bracketLow).getDuration();
        float highFrequency = 1f / node.getClip(bracketHigh).getDuration();
        float frequency = lerp(lowFrequency, highFrequency, bracketWeight);
        float phase = layerNodePhases[layerIndex][nodeIndex]
                + deltaTime * frequency * node.getRate() * resolveRateScale(node);

        layerNodePhases[layerIndex][nodeIndex] = node.isLooping()
                ? phase - (float) Math.floor(phase)
                : Math.min(phase, 1f);
    }

    // A weapon clip left playing once its action ends runs on to its last frame at its own pace
    private void advanceMoveClip(int layerIndex, float deltaTime) {

        int nodeIndex = layerCurrentNodes[layerIndex];

        layerNodePhases[layerIndex][nodeIndex] = Math.min(
                1f,
                layerNodePhases[layerIndex][nodeIndex] + deltaTime / layerMoveClips[layerIndex].getDuration());
    }

    // A parameter past either end of a rate-scaled blend space plays its edge clip faster or slower in proportion
    private float resolveRateScale(AnimationNodeStruct node) {

        if (!node.isRateScaled())
            return 1f;

        float value = parameters[node.getParameter().ordinal()];
        float first = node.getValue(0);
        float last = node.getValue(node.getClipCount() - 1);
        float edge = value < first ? first : value > last ? last : 0f;

        if (edge <= 0f)
            return 1f;

        return Math.max(
                AnimationSetting.ANIMATION_RATE_SCALE_MIN,
                Math.min(AnimationSetting.ANIMATION_RATE_SCALE_MAX, value / edge));
    }

    private void resolveBracket(AnimationNodeStruct node) {

        int last = node.getClipCount() - 1;
        float value = node.hasParameter() ? parameters[node.getParameter().ordinal()] : 0f;

        if (last == 0 || value <= node.getValue(0)) {
            setBracket(0, 0, 0f);
            return;
        }

        if (value >= node.getValue(last)) {
            setBracket(last, last, 0f);
            return;
        }

        int low = 0;

        while (value >= node.getValue(low + 1))
            low++;

        float span = node.getValue(low + 1) - node.getValue(low);

        setBracket(low, low + 1, (value - node.getValue(low)) / span);
    }

    private void setBracket(int low, int high, float weight) {
        this.bracketLow = low;
        this.bracketHigh = high;
        this.bracketWeight = weight;
    }

    // Pose Evaluation \\

    private void evaluatePose() {

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {

            positionScratch.set(0f, 0f, 0f);
            rotationScratch.set(1f, 0f, 0f, 0f);
            scaleScratch.set(1f, 1f, 1f);

            for (int l = 0; l < animationTreeHandle.getLayerCount(); l++)
                applyLayer(l, i);

            applyExpressions(i);
            rotationScratch.multiply(TransformUtility.toQuaternion(bonePostures[i], turnScratch));
            composeBone(i);
        }

        resolveSprings();
    }

    // The springs stepped by the time the update handed them over the pose just composed and laid on it, each bone
    // they turn skinned again
    private void resolveSprings() {

        if (!springs.hasChains())
            return;

        springs.capture(currentWorldMatrices);
        springs.step(springTime);
        springs.apply(currentWorldMatrices);
        this.springTime = 0f;

        for (int bone : rigHandle.getSpringCarriedBones())
            writeSkinning(bone);
    }

    // Poses the rig straight from one clip at a time in seconds, outside the tree — the still an editor scrubs
    public void poseClip(AnimationClipHandle clip, float time) {

        if (clip.getRigHandle() != rigHandle)
            throwException("Clip \"" + clip.getClipName() + "\" targets a different rig than this pose.");

        holdRig();

        float phase = Math.max(0f, Math.min(1f, time / clip.getDuration()));

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {

            AnimationClipUtility.sampleClip(clip, phase, i, positionScratch, eulerScratch, scaleScratch);
            TransformUtility.toQuaternion(eulerScratch, rotationScratch);
            applyExpressions(i);
            rotationScratch.multiply(TransformUtility.toQuaternion(bonePostures[i], turnScratch));
            composeBone(i);
        }

        springs.reset();
    }

    // Poses the rig in its bind pose, keeping its proportions and its posture
    public void poseRest() {

        holdRig();

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {

            positionScratch.set(0f, 0f, 0f);
            rotationScratch.set(1f, 0f, 0f, 0f);
            scaleScratch.set(1f, 1f, 1f);
            applyExpressions(i);
            rotationScratch.multiply(TransformUtility.toQuaternion(bonePostures[i], turnScratch));

            composeBone(i);
        }

        springs.reset();
    }

    // Composes one bone from the offsets in the pose scratch over its bind pose as the appearance shapes it, parent
    // before child: the bind rotation, the shaping's turn within it, then the pose's
    private void composeBone(int boneIndex) {

        RigBoneStruct bone = rigHandle.getBone(boneIndex);

        positionScratch.add(bone.getPosition()).add(boneShapePositions[boneIndex]);
        TransformUtility.toQuaternion(bone.getRotation(), boneTurnScratch)
                .multiply(TransformUtility.toQuaternion(boneShapeRotations[boneIndex], turnScratch))
                .multiply(rotationScratch);

        if (!bone.isRoot())
            positionScratch.multiply(boneProportions[bone.getParentIndex()]);

        TransformUtility.composeLocal(positionScratch, boneTurnScratch, scaleScratch, localScratch, matrixScratchA);

        Matrix4 currentWorld = currentWorldMatrices[boneIndex];

        if (bone.isRoot())
            currentWorld.set(localScratch);
        else
            currentWorld.set(currentWorldMatrices[bone.getParentIndex()]).multiply(localScratch);

        writeSkinning(boneIndex);
    }

    private void writeSkinning(int boneIndex) {

        TransformUtility.setScale(proportionScratch, boneProportions[boneIndex]);

        skinningMatrices[boneIndex]
                .set(currentWorldMatrices[boneIndex])
                .multiply(proportionScratch)
                .multiply(rigHandle.getBindWorldInverseMatrix(boneIndex));
    }

    private void applyLayer(int layerIndex, int boneIndex) {

        AnimationLayerStruct layer = animationTreeHandle.getLayer(layerIndex);
        float weight = layer.getWeight() * smoothStep(layerActivations[layerIndex])
                * layer.resolveBoneMask(rigHandle, boneIndex);

        if (weight <= 0f)
            return;

        evaluateLayer(layerIndex, boneIndex);

        Vector3 position = layerPositions[layerIndex][boneIndex];
        Quaternion rotation = layerRotations[layerIndex][boneIndex];
        Vector3 scale = layerScales[layerIndex][boneIndex];

        if (!layer.isAdditive()) {
            lerpInto(positionScratch, position, weight);
            TransformUtility.slerp(rotationScratch, rotation, weight);
            lerpInto(scaleScratch, scale, weight);
            return;
        }

        addOffset(position, rotation, scale, weight);
    }

    // An additive offset laid on the pose scratch by a weight: its move added, its turn multiplied on and its scale
    // multiplied in, each scaled toward none
    private void addOffset(Vector3 position, Quaternion rotation, Vector3 scale, float weight) {

        positionScratch.add(position.x * weight, position.y * weight, position.z * weight);
        TransformUtility.slerp(turnScratch.set(1f, 0f, 0f, 0f), rotation, weight);
        rotationScratch.multiply(turnScratch);
        scaleScratch.multiply(
                lerp(1f, scale.x, weight),
                lerp(1f, scale.y, weight),
                lerp(1f, scale.z, weight));
    }

    private void evaluateLayer(int layerIndex, int boneIndex) {

        Vector3 position = layerPositions[layerIndex][boneIndex];
        Quaternion rotation = layerRotations[layerIndex][boneIndex];
        Vector3 scale = layerScales[layerIndex][boneIndex];

        sampleNode(layerIndex, layerCurrentNodes[layerIndex], boneIndex, position, rotation, scale);

        if (!isLayerBlending(layerIndex))
            return;

        float sourceWeight = 1f - smoothStep(layerBlendElapsed[layerIndex] / layerBlendDurations[layerIndex]);

        if (layerCaptured[layerIndex]) {
            lerpInto(position, capturePositions[layerIndex][boneIndex], sourceWeight);
            TransformUtility.slerp(rotation, captureRotations[layerIndex][boneIndex], sourceWeight);
            lerpInto(scale, captureScales[layerIndex][boneIndex], sourceWeight);
            return;
        }

        sampleNode(
                layerIndex,
                layerPreviousNodes[layerIndex],
                boneIndex,
                nodePositionScratch,
                nodeRotationScratch,
                nodeScaleScratch);

        lerpInto(position, nodePositionScratch, sourceWeight);
        TransformUtility.slerp(rotation, nodeRotationScratch, sourceWeight);
        lerpInto(scale, nodeScaleScratch, sourceWeight);
    }

    // Sampling \\

    private void sampleNode(
            int layerIndex,
            int nodeIndex,
            int boneIndex,
            Vector3 outPosition,
            Quaternion outRotation,
            Vector3 outScale) {

        AnimationNodeStruct node = animationTreeHandle.getLayer(layerIndex).getNode(nodeIndex);
        float phase = layerNodePhases[layerIndex][nodeIndex];

        if (nodeIndex == layerCurrentNodes[layerIndex] && layerMoveClips[layerIndex] != null) {
            AnimationClipUtility.sampleClip(
                    layerMoveClips[layerIndex],
                    phase,
                    boneIndex,
                    outPosition,
                    eulerScratch,
                    outScale);
            TransformUtility.toQuaternion(eulerScratch, outRotation);
            return;
        }

        resolveBracket(node);
        AnimationClipUtility.sampleClip(
                node.getClip(bracketLow), phase, boneIndex, outPosition, eulerScratch, outScale);
        TransformUtility.toQuaternion(eulerScratch, outRotation);

        if (bracketWeight <= 0f)
            return;

        AnimationClipUtility.sampleClip(
                node.getClip(bracketHigh),
                phase,
                boneIndex,
                clipPositionScratch,
                eulerScratch,
                clipScaleScratch);
        TransformUtility.toQuaternion(eulerScratch, clipRotationScratch);

        lerpInto(outPosition, clipPositionScratch, bracketWeight);
        TransformUtility.slerp(outRotation, clipRotationScratch, bracketWeight);
        lerpInto(outScale, clipScaleScratch, bracketWeight);
    }

    // Utility \\

    private static void lerpInto(Vector3 target, Vector3 to, float weight) {
        target.set(
                lerp(target.x, to.x, weight),
                lerp(target.y, to.y, weight),
                lerp(target.z, to.z, weight));
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float smoothStep(float t) {
        return t * t * (3f - 2f * t);
    }

    // Accessible \\

    public RigHandle getRigHandle() {
        return rigHandle;
    }

    public AnimationTreeHandle getAnimationTreeHandle() {
        return animationTreeHandle;
    }

    public Matrix4[] getSkinningMatrices() {
        holdRig();
        return skinningMatrices;
    }

    public Matrix4 getSkinningMatrix(int boneIndex) {
        holdRig();
        return skinningMatrices[boneIndex];
    }

    public Matrix4 getWorldMatrix(int boneIndex) {
        holdRig();
        return currentWorldMatrices[boneIndex];
    }
}

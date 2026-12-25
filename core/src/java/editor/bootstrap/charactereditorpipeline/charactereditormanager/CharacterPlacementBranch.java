package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSide;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPartPlacementStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterLoopUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.stamppipeline.stamp.StampHandle;
import editor.bootstrap.stamppipeline.stamp.StampSocketStruct;
import editor.bootstrap.stamppipeline.util.StampRigUtility;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterPlacementBranch extends BranchPackage {

    /*
     * Works out where a body part chosen in the Stamps tab would join the
     * character's body as the Stamp tab aims it: at an open loop already in
     * the body, whose rim the part is welded or bridged to, or at the surface
     * pointed at, where a hole the size of the part's plug is cut. Either
     * must lie near an attach point, a joint of the rig or an open loop's
     * centre. The plug is turned to face into the body, twisted about that
     * axis by the tool's Twist, tilted as the pointer turns it once set down,
     * and scaled by the tool's Scale; a part standing on the other side of
     * the body from the side its bones were cut on is mirrored, so a left arm
     * joins the right shoulder still facing forward, its bones named for the
     * side it joins. A part whose own bones the rig already holds goes back in
     * its own place instead: aimed at the same part on the body, or near
     * where it joins, it swaps it, and aimed near where that part is missing
     * it fills the gap, stood on those bones. A root part, which has no plug, starts the body over at
     * the rig's root. Fur is laid over a patch about the point aimed at,
     * anywhere on the body, its cards found by CharacterFurBranch. A
     * placement's twin is the same part mirrored across the body. The body's open loops are found once per edit.
     * Aimed on a posed body, the aim comes in already carried back to the
     * bind pose, where every placement is worked out and joined; the
     * pointer's turn, made on screen, is carried there through the turn the
     * pose gives the host bone, and the placement keeps that bone's
     * skinning, so its ghost and the attach points are shown where the pose
     * stands them.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterRigBranch characterRigBranch;
    private CharacterFurBranch characterFurBranch;
    private ToolManager toolManager;
    private MeshManager meshManager;

    // Attach Points
    private IntArrayList attachJoints;
    private float rigHeight;
    private int syncedManagerRevision;

    // Loops
    private CharacterMeshDocumentInstance loopCharacterMeshDocumentInstance;
    private int loopRevision;
    private int loopCount;
    private ObjectArrayList<IntArrayList> loops;
    private FloatArrayList loopCentres;
    private FloatArrayList loopNormals;
    private FloatArrayList loopRadii;
    private IntArrayList loopBones;
    private LongOpenHashSet directedEdges;
    private IntArrayList loopNext;
    private float[] boneTotals;

    // Scratch
    private Vector3 centreScratch;
    private Vector3 normalScratch;
    private Vector3 jointScratch;
    private Vector3 plugNormal;
    private Vector3 target;
    private Vector3 aimScratch;
    private Vector3 axis;
    private Matrix4 align;
    private Matrix4 twist;
    private Matrix4 blendScratch;
    private Matrix4 poseTurn;
    private Matrix4 bindTilt;

    // Internal \\

    @Override
    protected void create() {

        // Attach Points
        this.attachJoints = new IntArrayList();
        this.syncedManagerRevision = EngineSetting.INDEX_NOT_FOUND;

        // Loops
        this.loopRevision = EngineSetting.INDEX_NOT_FOUND;
        this.loops = new ObjectArrayList<>();
        this.loopCentres = new FloatArrayList();
        this.loopNormals = new FloatArrayList();
        this.loopRadii = new FloatArrayList();
        this.loopBones = new IntArrayList();
        this.directedEdges = new LongOpenHashSet();
        this.loopNext = new IntArrayList();
        this.boneTotals = new float[0];

        // Scratch
        this.centreScratch = new Vector3();
        this.normalScratch = new Vector3();
        this.jointScratch = new Vector3();
        this.plugNormal = new Vector3();
        this.target = new Vector3();
        this.aimScratch = new Vector3();
        this.axis = new Vector3();
        this.align = new Matrix4();
        this.twist = new Matrix4();
        this.blendScratch = new Matrix4();
        this.poseTurn = new Matrix4();
        this.bindTilt = new Matrix4();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterRigBranch = get(CharacterRigBranch.class);
        this.characterFurBranch = get(CharacterFurBranch.class);
        this.toolManager = get(ToolManager.class);
        this.meshManager = get(MeshManager.class);
    }

    // Loops \\

    void sync(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (characterMeshDocumentInstance == loopCharacterMeshDocumentInstance
                && characterMeshDocumentInstance.getRevision() == loopRevision
                && characterEditorManager.getRevision() == syncedManagerRevision)
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        this.syncedManagerRevision = characterEditorManager.getRevision();
        syncJoints(riggedMeshStruct);

        this.loopCharacterMeshDocumentInstance = characterMeshDocumentInstance;
        this.loopRevision = characterMeshDocumentInstance.getRevision();
        this.loopCount = CharacterLoopUtility.collectLoops(riggedMeshStruct, null, directedEdges, loopNext, loops);

        if (boneTotals.length < riggedMeshStruct.getRigHandle().getBoneCount())
            this.boneTotals = new float[riggedMeshStruct.getRigHandle().getBoneCount()];

        loopCentres.clear();
        loopNormals.clear();
        loopRadii.clear();
        loopBones.clear();

        for (int i = 0; i < loopCount; i++) {

            IntArrayList loop = loops.get(i);

            CharacterLoopUtility.resolveCentre(riggedMeshStruct, loop, centreScratch);
            CharacterLoopUtility.resolveNormal(riggedMeshStruct, loop, normalScratch);
            loopCentres.add(centreScratch.x);
            loopCentres.add(centreScratch.y);
            loopCentres.add(centreScratch.z);
            loopNormals.add(-normalScratch.x);
            loopNormals.add(-normalScratch.y);
            loopNormals.add(-normalScratch.z);
            loopRadii.add(CharacterLoopUtility.resolveRadius(riggedMeshStruct, loop, centreScratch));
            loopBones.add(CharacterLoopUtility.resolveHeaviestBone(riggedMeshStruct, loop, boneTotals));
        }
    }

    // Attach Points \\

    private void syncJoints(RiggedMeshStruct riggedMeshStruct) {

        if (boneTotals.length < characterRigBranch.getBoneCount())
            this.boneTotals = new float[characterRigBranch.getBoneCount()];

        Arrays.fill(boneTotals, 0f);

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            for (int n = 0; n < riggedMeshStruct.getInfluenceCount(v); n++)
                if (riggedMeshStruct.getInfluenceBone(v, n) < boneTotals.length)
                    boneTotals[riggedMeshStruct.getInfluenceBone(v, n)] += riggedMeshStruct.getInfluenceWeight(v, n);

        float low = Float.POSITIVE_INFINITY;
        float high = Float.NEGATIVE_INFINITY;

        for (int i = 0; i < characterRigBranch.getBoneCount(); i++) {

            TransformUtility.getTranslation(characterRigBranch.getWorldMatrix(i), jointScratch);
            low = Math.min(low, jointScratch.y);
            high = Math.max(high, jointScratch.y);
        }

        this.rigHeight = high > low ? high - low : 1f;
        attachJoints.clear();

        for (int i = 0; i < characterRigBranch.getBoneCount(); i++) {

            Vector3 size = characterRigBranch.getSize(i);
            float largest = Math.max(size.x, Math.max(size.y, size.z));

            if (boneTotals[i] > 0f && largest >= rigHeight * CharacterEditorSetting.CHARACTER_STAMP_JOINT_SIZE_SHARE)
                attachJoints.add(i);
        }
    }

    int getAttachPointCount() {
        return attachJoints.size() + loopCount;
    }

    void getAttachPoint(int attachPoint, Vector3 out) {

        if (attachPoint < attachJoints.size()) {
            Matrix4 world = characterRigBranch.getWorldMatrix(attachJoints.getInt(attachPoint));

            TransformUtility.getTranslation(world, out);
            return;
        }

        int loop = (attachPoint - attachJoints.size()) * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

        out.set(
                loopCentres.getFloat(loop), loopCentres.getFloat(loop + EngineSetting.AXIS_Y),
                loopCentres.getFloat(loop + EngineSetting.AXIS_Z));
    }

    void getShownAttachPoint(int attachPoint, Matrix4[] skinningMatrices, Vector3 out) {

        getAttachPoint(attachPoint, out);

        if (skinningMatrices == null)
            return;

        if (attachPoint < attachJoints.size()) {
            TransformUtility.transformPoint(
                    skinningMatrices[attachJoints.getInt(attachPoint)], out.x, out.y, out.z, out);
            return;
        }

        RiggedMeshStruct riggedMeshStruct = loopCharacterMeshDocumentInstance.getMesh();
        IntArrayList loop = loops.get(attachPoint - attachJoints.size());

        out.set(0f, 0f, 0f);

        for (int i = 0; i < loop.size(); i++) {

            int vertexIndex = loop.getInt(i);

            CharacterMeshUtility.resolveBlend(riggedMeshStruct, vertexIndex, skinningMatrices, blendScratch);
            TransformUtility.transformPoint(
                    blendScratch, riggedMeshStruct.getX(vertexIndex), riggedMeshStruct.getY(vertexIndex),
                    riggedMeshStruct.getZ(vertexIndex), jointScratch);
            out.add(jointScratch);
        }

        out.divide(Math.max(1, loop.size()));
    }

    boolean isLoopPoint(int attachPoint) {
        return attachPoint >= attachJoints.size() && attachPoint < getAttachPointCount();
    }

    private int findNearestAttachPoint(Vector3 point) {

        int nearest = EngineSetting.INDEX_NOT_FOUND;
        float best = Float.POSITIVE_INFINITY;

        for (int i = 0; i < getAttachPointCount(); i++) {

            getAttachPoint(i, jointScratch);

            float distance = CharacterMeshUtility.distanceSquared(jointScratch, point);

            if (distance < best) {
                best = distance;
                nearest = i;
            }
        }

        return nearest;
    }

    private int findLoopNear(Vector3 point, float reach) {

        int nearest = EngineSetting.INDEX_NOT_FOUND;
        float best = reach * reach;

        for (int i = 0; i < loopCount; i++) {

            getAttachPoint(attachJoints.size() + i, jointScratch);

            float distance = CharacterMeshUtility.distanceSquared(jointScratch, point);

            if (distance <= best) {
                best = distance;
                nearest = i;
            }
        }

        return nearest;
    }

    // Placement \\

    void resolve(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            StampHandle stampHandle,
            int attachPoint,
            int faceIndex,
            Vector3 point,
            Vector3 normal,
            Matrix4 tilt,
            Matrix4[] skinningMatrices,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        sync(characterMeshDocumentInstance);
        outCharacterPartPlacementStruct.begin(
                stampHandle, toolManager.getOption(ToolCanvas.CHARACTER_SCULPT, ToolOption.SCALE));

        if (stampHandle.hasFur()) {
            resolveFur(characterMeshDocumentInstance.getMesh(), point, normal, outCharacterPartPlacementStruct);
            return;
        }

        if (resolveBound(
                characterMeshDocumentInstance.getMesh(), attachPoint, faceIndex, point,
                outCharacterPartPlacementStruct)) {
            resolvePosed(
                    Math.max(0, characterRigBranch.findBoneIndex(outCharacterPartPlacementStruct.getHostBoneName())),
                    skinningMatrices, outCharacterPartPlacementStruct);
            return;
        }

        if (!stampHandle.hasPlug()) {
            resolveRoot(stampHandle, outCharacterPartPlacementStruct);
            resolvePosed(0, skinningMatrices, outCharacterPartPlacementStruct);
            return;
        }

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int hostBone;

        if (isLoopPoint(attachPoint)) {

            int loop = attachPoint - attachJoints.size();
            int at = loop * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

            outCharacterPartPlacementStruct.setTarget(
                    loopCentres.getFloat(at),
                    loopCentres.getFloat(at + EngineSetting.AXIS_Y),
                    loopCentres.getFloat(at + EngineSetting.AXIS_Z),
                    loopNormals.getFloat(at),
                    loopNormals.getFloat(at + EngineSetting.AXIS_Y),
                    loopNormals.getFloat(at + EngineSetting.AXIS_Z),
                    loopRadii.getFloat(loop),
                    true);
            hostBone = loopBones.getInt(loop);
        } else {
            outCharacterPartPlacementStruct.setTarget(
                    point.x, point.y, point.z,
                    normal.x, normal.y, normal.z,
                    stampHandle.getPlug().getRadius() * outCharacterPartPlacementStruct.getScale(),
                    false);
            hostBone = resolveFaceBone(riggedMeshStruct, faceIndex);
        }

        int nearest = findNearestAttachPoint(outCharacterPartPlacementStruct.getPoint());

        if (hostBone == EngineSetting.INDEX_NOT_FOUND)
            hostBone = 0;

        outCharacterPartPlacementStruct.setHost(
                riggedMeshStruct.getRigHandle().getBone(hostBone).getName(),
                resolveSide(outCharacterPartPlacementStruct.getPoint().x),
                outCharacterPartPlacementStruct.isOnLoop() ? attachPoint : nearest);

        float reach = rigHeight * CharacterEditorSetting.CHARACTER_STAMP_ATTACH_REACH_SHARE;

        if (!outCharacterPartPlacementStruct.isOnLoop() && (nearest == EngineSetting.INDEX_NOT_FOUND
                || resolveDistance(nearest, outCharacterPartPlacementStruct.getPoint()) > reach))
            outCharacterPartPlacementStruct.refuse(CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_FAR);

        refuseOverLimit(
                riggedMeshStruct.getFaceCount() + stampHandle.getMesh().getFaceCount(),
                outCharacterPartPlacementStruct);

        String stampSide = resolveStampSide(stampHandle);

        outCharacterPartPlacementStruct.setMirrored(
                !stampSide.isEmpty() && !outCharacterPartPlacementStruct.getSide().isEmpty()
                        && !stampSide.equals(outCharacterPartPlacementStruct.getSide()));
        resolvePosed(hostBone, skinningMatrices, outCharacterPartPlacementStruct);
        compose(
                stampHandle.getPlug(), toBindTilt(tilt, outCharacterPartPlacementStruct.getPosed()),
                outCharacterPartPlacementStruct);
    }

    void resolveStart(StampHandle stampHandle, CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        outCharacterPartPlacementStruct.begin(
                stampHandle, toolManager.getOption(ToolCanvas.CHARACTER_SCULPT, ToolOption.SCALE));

        if (canBind(stampHandle, ""))
            bind(stampHandle, "", outCharacterPartPlacementStruct);
        else
            resolveRoot(stampHandle, outCharacterPartPlacementStruct);
    }

    void resolvePart(
            RiggedMeshStruct riggedMeshStruct,
            StampHandle stampHandle,
            String side,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        outCharacterPartPlacementStruct.begin(stampHandle, 1f);

        if (!canBind(stampHandle, side)) {
            outCharacterPartPlacementStruct.refuse(CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_FAR);
            return;
        }

        bind(stampHandle, side, outCharacterPartPlacementStruct);
        refuseOverLimit(
                riggedMeshStruct.getFaceCount() - countHeldFaces(riggedMeshStruct, stampHandle, side)
                        + stampHandle.getMesh().getFaceCount(),
                outCharacterPartPlacementStruct);
    }

    private int countHeldFaces(RiggedMeshStruct riggedMeshStruct, StampHandle stampHandle, String side) {
        return CharacterMeshUtility.countStampFaces(
                riggedMeshStruct,
                riggedMeshStruct.findStamp(stampHandle.getPartName(), CharacterMeshUtility.toStampSide(side)));
    }

    private boolean resolveBound(
            RiggedMeshStruct riggedMeshStruct,
            int attachPoint,
            int faceIndex,
            Vector3 point,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        StampHandle stampHandle = outCharacterPartPlacementStruct.getStampHandle();

        if (attachPoint != EngineSetting.INDEX_NOT_FOUND && isLoopPoint(attachPoint))
            getAttachPoint(attachPoint, aimScratch);
        else
            aimScratch.set(point);

        boolean sided = !resolveStampSide(stampHandle).isEmpty();
        String side = sided ? resolveSide(aimScratch.x) : "";

        if (sided && side.isEmpty() || !canBind(stampHandle, side))
            return false;

        int stampIndex = riggedMeshStruct.findStamp(
                stampHandle.getPartName(), CharacterMeshUtility.toStampSide(side));
        int heldFaces = countHeldFaces(riggedMeshStruct, stampHandle, side);
        boolean held = heldFaces > 0;
        boolean aimed = held && faceIndex != EngineSetting.INDEX_NOT_FOUND
                && riggedMeshStruct.getFaceStamp(faceIndex) == stampIndex;

        if (held && !aimed && !stampHandle.hasPlug()) {
            outCharacterPartPlacementStruct.refuse(CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_ROOT_AIM);
            bind(stampHandle, side, outCharacterPartPlacementStruct);
            return true;
        }

        if (!held && !stampHandle.hasPlug())
            return false;

        bind(stampHandle, side, outCharacterPartPlacementStruct);
        refuseOverLimit(
                riggedMeshStruct.getFaceCount() - heldFaces + stampHandle.getMesh().getFaceCount(),
                outCharacterPartPlacementStruct);

        float reach = rigHeight * CharacterEditorSetting.CHARACTER_STAMP_BIND_REACH_SHARE;

        if (aimed || CharacterMeshUtility.distanceSquared(
                aimScratch, outCharacterPartPlacementStruct.getPoint()) <= reach * reach)
            return true;

        outCharacterPartPlacementStruct.begin(stampHandle, outCharacterPartPlacementStruct.getScale());

        return false;
    }

    private boolean canBind(StampHandle stampHandle, String side) {

        ArpgArrayStruct bones = stampHandle.getBonesArpg();

        for (int i = 0; i < bones.size(); i++)
            if (StampRigUtility.isTopBone(bones, i)
                    && characterRigBranch.findBoneIndex(toBoundName(bones, i, side)) == EngineSetting.INDEX_NOT_FOUND)
                return false;

        return bones.size() > 0;
    }

    private String toBoundName(ArpgArrayStruct bones, int index, String side) {

        String boneName = ArpgUtility.getString(
                bones.get(index).getAsObject(), CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, "");

        return side.isEmpty() ? boneName : CharacterMeshUtility.toSidedBoneName(boneName, side);
    }

    private void bind(
            StampHandle stampHandle,
            String side,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        ArpgArrayStruct bones = stampHandle.getBonesArpg();
        int top = 0;

        while (top < bones.size() - 1 && !StampRigUtility.isTopBone(bones, top))
            top++;

        int bone = characterRigBranch.findBoneIndex(toBoundName(bones, top, side));
        int parent = characterRigBranch.getParent(bone);
        String stampSide = resolveStampSide(stampHandle);
        Matrix4 transform = outCharacterPartPlacementStruct.getTransform();

        outCharacterPartPlacementStruct.setBound(true);
        outCharacterPartPlacementStruct.setMirrored(!stampSide.isEmpty() && !stampSide.equals(side));
        CharacterPoseUtility.resolveBindMove(
                stampHandle.getRigHandle().getBindWorldMatrix(
                        stampHandle.getRigHandle().getBoneIndex(toBoundName(bones, top, ""))),
                characterRigBranch.getWorldMatrix(bone), outCharacterPartPlacementStruct.isMirrored(), transform,
                blendScratch);
        CharacterPoseUtility.extractRotation(transform, outCharacterPartPlacementStruct.getRotation());

        if (stampHandle.hasPlug()) {

            Vector3 plug = stampHandle.getPlug().getPosition();
            Vector3 plugFacing = stampHandle.getPlug().getNormal();

            TransformUtility.transformPoint(transform, plug.x, plug.y, plug.z, target);
            TransformUtility.transformDirection(
                    transform, -plugFacing.x, -plugFacing.y, -plugFacing.z, plugNormal);
            outCharacterPartPlacementStruct.setTarget(
                    target.x, target.y, target.z, plugNormal.x, plugNormal.y, plugNormal.z,
                    stampHandle.getPlug().getRadius(), false);
        } else {
            TransformUtility.getTranslation(characterRigBranch.getWorldMatrix(bone), target);
            outCharacterPartPlacementStruct.setTarget(target.x, target.y, target.z, 0f, 1f, 0f, 0f, false);
        }

        outCharacterPartPlacementStruct.setHost(
                characterRigBranch.getBoneName(parent != EngineSetting.INDEX_NOT_FOUND ? parent : bone), side,
                EngineSetting.INDEX_NOT_FOUND);
    }

    private void resolveRoot(StampHandle stampHandle, CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        float scale = outCharacterPartPlacementStruct.getScale();
        ArpgArrayStruct bones = stampHandle.getBonesArpg();

        TransformUtility.getTranslation(characterRigBranch.getWorldMatrix(0), jointScratch);
        centreScratch.set(0f, 0f, 0f);

        if (bones.size() > 0) {

            ArpgObjectStruct first = bones.get(0).getAsObject();
            String key = CharacterEditorSetting.CHARACTER_EDITOR_FIELD_POSITION;

            centreScratch.set(
                    CharacterViewUtility.getComponent(first, key, EngineSetting.AXIS_X, 0f),
                    CharacterViewUtility.getComponent(first, key, EngineSetting.AXIS_Y, 0f),
                    CharacterViewUtility.getComponent(first, key, EngineSetting.AXIS_Z, 0f));
        }

        outCharacterPartPlacementStruct.setRoot(true);
        refuseOverLimit(stampHandle.getMesh().getFaceCount(), outCharacterPartPlacementStruct);
        outCharacterPartPlacementStruct.setTarget(
                jointScratch.x, jointScratch.y, jointScratch.z, 0f, 1f, 0f, 0f, false);
        outCharacterPartPlacementStruct.setHost(characterRigBranch.getBoneName(0), "", 0);
        outCharacterPartPlacementStruct.getRotation().set(1f);

        Matrix4 transform = outCharacterPartPlacementStruct.getTransform();

        transform.set(scale);
        transform.val[EngineSetting.MATRIX4_HOMOGENEOUS_OFFSET] = 1f;
        transform.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_X] =
                jointScratch.x - centreScratch.x * scale;
        transform.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Y] =
                jointScratch.y - centreScratch.y * scale;
        transform.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Z] =
                jointScratch.z - centreScratch.z * scale;
    }

    void resolveTwin(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            Matrix4[] skinningMatrices,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        sync(characterMeshDocumentInstance);

        if (characterPartPlacementStruct.isBound()) {
            resolvePart(
                    characterMeshDocumentInstance.getMesh(), characterPartPlacementStruct.getStampHandle(),
                    CharacterMeshUtility.toMirrorBoneName(characterPartPlacementStruct.getSide()),
                    outCharacterPartPlacementStruct);
            resolvePosed(
                    Math.max(0, characterRigBranch.findBoneIndex(outCharacterPartPlacementStruct.getHostBoneName())),
                    skinningMatrices, outCharacterPartPlacementStruct);
            return;
        }

        outCharacterPartPlacementStruct.set(characterPartPlacementStruct);

        Vector3 point = characterPartPlacementStruct.getPoint();
        Vector3 normal = characterPartPlacementStruct.getNormal();
        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        String hostName = CharacterMeshUtility.toMirrorBoneName(characterPartPlacementStruct.getHostBoneName());

        target.set(-point.x, point.y, point.z);

        int loop = findLoopNear(
                target,
                Math.max(
                        characterPartPlacementStruct.getRadius(),
                        CharacterEditorSetting.CHARACTER_STAMP_RADIUS_MIN));

        outCharacterPartPlacementStruct.setTarget(
                target.x,
                target.y,
                target.z,
                -normal.x,
                normal.y,
                normal.z,
                characterPartPlacementStruct.getRadius(),
                loop != EngineSetting.INDEX_NOT_FOUND);
        outCharacterPartPlacementStruct.setHost(
                riggedMeshStruct.getRigHandle().hasBone(hostName)
                        ? hostName
                        : characterPartPlacementStruct.getHostBoneName(),
                CharacterMeshUtility.toMirrorBoneName(characterPartPlacementStruct.getSide()),
                characterPartPlacementStruct.getAttachPoint());
        outCharacterPartPlacementStruct.setMirrored(!characterPartPlacementStruct.isMirrored());

        if (characterPartPlacementStruct.getStampHandle().hasFur()) {
            characterFurBranch.resolveCards(riggedMeshStruct, outCharacterPartPlacementStruct);
            refuseFur(riggedMeshStruct, outCharacterPartPlacementStruct, characterPartPlacementStruct.getFurCount());
            return;
        }

        int heldFaces = characterPartPlacementStruct.isBound()
                ? countHeldFaces(
                        riggedMeshStruct, characterPartPlacementStruct.getStampHandle(),
                        characterPartPlacementStruct.getSide())
                : 0;

        refuseOverLimit(
                riggedMeshStruct.getFaceCount()
                        + (characterPartPlacementStruct.getStampHandle().getMesh().getFaceCount() - heldFaces)
                                * CharacterEditorSetting.CHARACTER_PLACEMENT_MIRROR_COPIES,
                outCharacterPartPlacementStruct);
        resolvePosed(
                riggedMeshStruct.getRigHandle().getBoneIndex(outCharacterPartPlacementStruct.getHostBoneName()),
                skinningMatrices, outCharacterPartPlacementStruct);
        CharacterPoseUtility.reflectX(
                characterPartPlacementStruct.getRotation(), outCharacterPartPlacementStruct.getRotation());

        float[] m = outCharacterPartPlacementStruct.getTransform().val;

        for (int column = 0; column < EngineSetting.MATRIX4_COLUMN_COUNT; column++)
            m[column * EngineSetting.MATRIX4_COLUMN_STRIDE] = -m[column * EngineSetting.MATRIX4_COLUMN_STRIDE];
    }

    private void resolveFur(
            RiggedMeshStruct riggedMeshStruct,
            Vector3 point,
            Vector3 normal,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        outCharacterPartPlacementStruct.setTarget(
                point.x, point.y, point.z, normal.x, normal.y, normal.z,
                outCharacterPartPlacementStruct.getStampHandle().getFur().getRadius()
                        * outCharacterPartPlacementStruct.getScale(),
                false);
        outCharacterPartPlacementStruct.setHost("", resolveSide(point.x), EngineSetting.INDEX_NOT_FOUND);
        characterFurBranch.resolveCards(riggedMeshStruct, outCharacterPartPlacementStruct);
        refuseFur(riggedMeshStruct, outCharacterPartPlacementStruct, 0);
    }

    private void refuseFur(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct,
            int twinCards) {

        if (outCharacterPartPlacementStruct.getFurCount() == 0)
            outCharacterPartPlacementStruct.refuse(CharacterEditorSetting.CHARACTER_FUR_MESSAGE_NONE);

        int cardFaces = outCharacterPartPlacementStruct.getStampHandle().getMesh().getFaceCount();

        refuseOverLimit(
                riggedMeshStruct.getFaceCount()
                        + (outCharacterPartPlacementStruct.getFurCount() + twinCards) * cardFaces,
                outCharacterPartPlacementStruct);
    }

    private void refuseOverLimit(int faces, CharacterPartPlacementStruct outCharacterPartPlacementStruct) {
        if (!meshManager.fitsRiggedMeshLimit(faces))
            outCharacterPartPlacementStruct.refuse(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_MESH_LIMIT);
    }

    // Compose \\

    private void compose(
            StampSocketStruct plugStampSocketStruct,
            Matrix4 tilt,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        Vector3 normal = outCharacterPartPlacementStruct.getNormal();
        float sign = outCharacterPartPlacementStruct.isMirrored() ? -1f : 1f;

        plugNormal.set(plugStampSocketStruct.getNormal()).multiply(sign, 1f, 1f);
        target.set(-normal.x, -normal.y, -normal.z);
        resolveAlignment(plugNormal, target, align);
        CharacterPoseUtility.toAxisRotation(target, (float) Math.toRadians(
                toolManager.getOption(ToolCanvas.CHARACTER_SCULPT, ToolOption.TURN)), twist);

        Matrix4 rotation = outCharacterPartPlacementStruct.getRotation();

        rotation.set(tilt).multiply(twist).multiply(align);

        float scale = outCharacterPartPlacementStruct.getScale();
        float[] r = rotation.val;
        float[] m = outCharacterPartPlacementStruct.getTransform().val;
        Vector3 point = outCharacterPartPlacementStruct.getPoint();

        for (int column = 0; column < EngineSetting.AXIS_COUNT; column++) {

            float columnScale = scale * (column == EngineSetting.AXIS_X ? sign : 1f);
            int base = column * EngineSetting.MATRIX4_COLUMN_STRIDE;

            m[base + EngineSetting.AXIS_X] = r[base + EngineSetting.AXIS_X] * columnScale;
            m[base + EngineSetting.AXIS_Y] = r[base + EngineSetting.AXIS_Y] * columnScale;
            m[base + EngineSetting.AXIS_Z] = r[base + EngineSetting.AXIS_Z] * columnScale;
            m[base + EngineSetting.AXIS_W] = 0f;
        }

        m[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_X] = 0f;
        m[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Y] = 0f;
        m[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Z] = 0f;
        m[EngineSetting.MATRIX4_HOMOGENEOUS_OFFSET] = 1f;

        Vector3 plug = plugStampSocketStruct.getPosition();

        TransformUtility.transformPoint(
                outCharacterPartPlacementStruct.getTransform(), plug.x, plug.y, plug.z, plugNormal);
        m[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_X] = point.x - plugNormal.x;
        m[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Y] = point.y - plugNormal.y;
        m[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Z] = point.z - plugNormal.z;
    }

    // Posed \\

    private void resolvePosed(
            int boneIndex,
            Matrix4[] skinningMatrices,
            CharacterPartPlacementStruct outCharacterPartPlacementStruct) {

        if (skinningMatrices == null) {
            outCharacterPartPlacementStruct.getPosed().set(1f);
            return;
        }

        outCharacterPartPlacementStruct.getPosed().set(skinningMatrices[boneIndex]);
    }

    private Matrix4 toBindTilt(Matrix4 tilt, Matrix4 posed) {

        CharacterPoseUtility.extractRotation(posed, poseTurn);
        bindTilt.set(poseTurn).inverse().multiply(tilt).multiply(poseTurn);

        return bindTilt;
    }

    private void resolveAlignment(Vector3 from, Vector3 to, Matrix4 out) {

        float cosine = Math.max(-1f, Math.min(1f, from.dot(to)));

        axis.set(
                from.y * to.z - from.z * to.y,
                from.z * to.x - from.x * to.z,
                from.x * to.y - from.y * to.x);

        if (axis.length() > CharacterEditorSetting.CHARACTER_VIEW_RAY_EPSILON) {
            CharacterPoseUtility.toAxisRotation(axis.normalize(), (float) Math.acos(cosine), out);
            return;
        }

        if (cosine > 0f) {
            out.set(1f);
            return;
        }

        axis.set(Math.abs(from.y) < CharacterEditorSetting.CHARACTER_STAMP_PARALLEL_COSINE ? 0f : 1f,
                Math.abs(from.y) < CharacterEditorSetting.CHARACTER_STAMP_PARALLEL_COSINE ? 1f : 0f, 0f);
        axis.set(
                from.y * axis.z - from.z * axis.y,
                from.z * axis.x - from.x * axis.z,
                from.x * axis.y - from.y * axis.x).normalize();
        CharacterPoseUtility.toAxisRotation(axis, (float) Math.PI, out);
    }

    // Sides \\

    private String resolveSide(float x) {

        if (Math.abs(x) <= rigHeight * CharacterEditorSetting.CHARACTER_STAMP_CENTRE_SHARE)
            return "";

        return CharacterEditorSide.LEFT.holdsX(x)
                ? CharacterEditorSide.LEFT.getSuffix()
                : CharacterEditorSide.RIGHT.getSuffix();
    }

    private String resolveStampSide(StampHandle stampHandle) {

        ArpgArrayStruct bones = stampHandle.getBonesArpg();

        for (int i = 0; i < bones.size(); i++) {

            String side = CharacterMeshUtility.toSideSuffix(
                    ArpgUtility.getString(
                            bones.get(i).getAsObject(), CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, ""));

            if (!side.isEmpty() && StampRigUtility.isTopBone(bones, i))
                return side;
        }

        return "";
    }

    // Utility \\

    private int resolveFaceBone(RiggedMeshStruct riggedMeshStruct, int faceIndex) {

        if (faceIndex == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        if (boneTotals.length < riggedMeshStruct.getRigHandle().getBoneCount())
            this.boneTotals = new float[riggedMeshStruct.getRigHandle().getBoneCount()];

        Arrays.fill(boneTotals, 0f);

        int heaviest = EngineSetting.INDEX_NOT_FOUND;

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int v = riggedMeshStruct.getFaceVertex(faceIndex, c);

            for (int n = 0; n < riggedMeshStruct.getInfluenceCount(v); n++) {

                int bone = riggedMeshStruct.getInfluenceBone(v, n);

                boneTotals[bone] += riggedMeshStruct.getInfluenceWeight(v, n);

                if (heaviest == EngineSetting.INDEX_NOT_FOUND || boneTotals[bone] > boneTotals[heaviest])
                    heaviest = bone;
            }
        }

        return heaviest;
    }

    private float resolveDistance(int attachPoint, Vector3 point) {

        getAttachPoint(attachPoint, jointScratch);

        return (float) Math.sqrt(CharacterMeshUtility.distanceSquared(jointScratch, point));
    }
}

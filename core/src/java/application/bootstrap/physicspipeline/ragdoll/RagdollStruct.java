package application.bootstrap.physicspipeline.ragdoll;

import java.util.Arrays;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.race.BodyPartStruct;
import application.bootstrap.physicspipeline.PhysicsSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

public class RagdollStruct extends StructPackage {

    /*
     * One dead body, or a piece of one, as a chain of rigid parts: where each part's middle lies in metres from its
     * chunk's corner, how it is turned from the way it stands at rest, and how fast both change. Every part of the
     * race's body has its row, present or not, so a piece that comes off is the same body with the other rows switched
     * off. A part's points are the balls it is felt as, its joints where it hangs on its parent, all laid out once from
     * the race and sized to the body. A body that has lain still long enough sleeps and costs nothing until something
     * wakes it. A held part follows the hand that drags it. Stepped by RagdollManager alone, which works on these
     * arrays in place, so a step never allocates.
     */

    // Layout
    private final int partCount;
    private final int[] parents;
    private final float[] inverseMasses;
    private final float[] inverseInertias;
    private final int[] pointStarts;
    private final float[] pointOffsets;
    private final float[] pointRadii;
    private final float[] jointsOnParent;
    private final float[] jointsOnChild;
    private final float[] bendMin;
    private final float[] bendMax;

    // Scale
    private final BodyPartStruct[] bodyParts;
    private final float[] centers;
    private final float scale;
    private final float mass;

    // Presence
    private final boolean[] present;

    // Motion
    private final float[] positions;
    private final float[] turns;
    private final float[] previousPositions;
    private final float[] previousTurns;
    private final float[] speeds;
    private final float[] spins;

    // Ground
    private final float[] rises;
    private final boolean[] wet;

    // Hold
    private int heldPart;
    private final Vector3 holdTarget;

    // Sleep
    private float stillSeconds;
    private boolean asleep;

    // Scratch
    private final Matrix4 matrixScratch;
    private final Quaternion turnScratch;
    private final Vector3 vectorScratch;

    // Constructor \\

    public RagdollStruct(BodyPartStruct[] bodyParts, Matrix4[] jointRests, float scale, float mass) {

        int axes = EngineSetting.AXIS_COUNT;

        // Layout
        this.partCount = bodyParts.length;
        this.parents = new int[partCount];
        this.inverseMasses = new float[partCount];
        this.inverseInertias = new float[partCount];
        this.pointStarts = new int[partCount + 1];

        for (int i = 0; i < partCount; i++)
            pointStarts[i + 1] = pointStarts[i]
                    + bodyParts[i].getPoints().length / EntitySetting.BODY_POINT_FLOATS;

        this.pointOffsets = new float[pointStarts[partCount] * axes];
        this.pointRadii = new float[pointStarts[partCount]];
        this.jointsOnParent = new float[partCount * axes];
        this.jointsOnChild = new float[partCount * axes];
        this.bendMin = new float[partCount * axes];
        this.bendMax = new float[partCount * axes];

        // Scale
        this.bodyParts = bodyParts;
        this.centers = new float[partCount * axes];
        this.scale = scale;
        this.mass = mass;

        // Presence
        this.present = new boolean[partCount];
        Arrays.fill(present, true);

        // Motion
        this.positions = new float[partCount * axes];
        this.turns = new float[partCount * EngineSetting.VECTOR4_COMPONENT_COUNT];
        this.previousPositions = new float[positions.length];
        this.previousTurns = new float[turns.length];
        this.speeds = new float[positions.length];
        this.spins = new float[positions.length];

        // Ground
        this.rises = new float[partCount];
        this.wet = new boolean[partCount];

        // Hold
        this.heldPart = EngineSetting.INDEX_NOT_FOUND;
        this.holdTarget = new Vector3();

        // Scratch
        this.matrixScratch = new Matrix4();
        this.turnScratch = new Quaternion();
        this.vectorScratch = new Vector3();

        for (int i = 0; i < partCount; i++)
            layPart(i, jointRests[i]);

        for (int i = 0; i < partCount; i++)
            layJoint(i, jointRests[i]);
    }

    private void layPart(int part, Matrix4 jointRest) {

        BodyPartStruct bodyPartStruct = bodyParts[part];
        float[] points = bodyPartStruct.getPoints();
        int first = pointStarts[part];
        int count = pointStarts[part + 1] - first;
        int center = part * EngineSetting.AXIS_COUNT;
        float reach = 0f;

        TransformUtility.getTranslation(jointRest, vectorScratch);

        for (int i = 0; i < count; i++) {
            int point = i * EntitySetting.BODY_POINT_FLOATS;

            centers[center + EngineSetting.AXIS_X] += (vectorScratch.x + points[point + EngineSetting.AXIS_X]) / count;
            centers[center + EngineSetting.AXIS_Y] += (vectorScratch.y + points[point + EngineSetting.AXIS_Y]) / count;
            centers[center + EngineSetting.AXIS_Z] += (vectorScratch.z + points[point + EngineSetting.AXIS_Z]) / count;
        }

        for (int i = 0; i < count; i++) {
            int point = i * EntitySetting.BODY_POINT_FLOATS;
            int offset = (first + i) * EngineSetting.AXIS_COUNT;
            float x = (vectorScratch.x + points[point + EngineSetting.AXIS_X] - centers[center + EngineSetting.AXIS_X])
                    * scale;
            float y = (vectorScratch.y + points[point + EngineSetting.AXIS_Y] - centers[center + EngineSetting.AXIS_Y])
                    * scale;
            float z = (vectorScratch.z + points[point + EngineSetting.AXIS_Z] - centers[center + EngineSetting.AXIS_Z])
                    * scale;

            pointOffsets[offset + EngineSetting.AXIS_X] = x;
            pointOffsets[offset + EngineSetting.AXIS_Y] = y;
            pointOffsets[offset + EngineSetting.AXIS_Z] = z;
            pointRadii[first + i] = points[point + EntitySetting.BODY_POINT_RADIUS] * scale;
            reach = Math.max(reach, (float) Math.sqrt(x * x + y * y + z * z) + pointRadii[first + i]);
        }

        float partMass = bodyPartStruct.getMass() * mass;

        parents[part] = bodyPartStruct.getParentIndex();
        inverseMasses[part] = 1f / partMass;
        inverseInertias[part] = 1f / (partMass * reach * reach * PhysicsSetting.RAGDOLL_INERTIA_SHARE);
        writeRadians(bodyPartStruct.getBendMin(), bendMin, center);
        writeRadians(bodyPartStruct.getBendMax(), bendMax, center);
    }

    private static void writeRadians(Vector3 degrees, float[] out, int offset) {

        out[offset + EngineSetting.AXIS_X] = (float) Math.toRadians(degrees.x);
        out[offset + EngineSetting.AXIS_Y] = (float) Math.toRadians(degrees.y);
        out[offset + EngineSetting.AXIS_Z] = (float) Math.toRadians(degrees.z);
    }

    private void layJoint(int part, Matrix4 jointRest) {

        TransformUtility.getTranslation(jointRest, vectorScratch);
        writeJoint(part, part, jointsOnChild);

        if (!bodyParts[part].isRoot())
            writeJoint(parents[part], part, jointsOnParent);
    }

    private void writeJoint(int part, int joint, float[] out) {

        int center = part * EngineSetting.AXIS_COUNT;
        int offset = joint * EngineSetting.AXIS_COUNT;

        out[offset + EngineSetting.AXIS_X] = (vectorScratch.x - centers[center + EngineSetting.AXIS_X]) * scale;
        out[offset + EngineSetting.AXIS_Y] = (vectorScratch.y - centers[center + EngineSetting.AXIS_Y]) * scale;
        out[offset + EngineSetting.AXIS_Z] = (vectorScratch.z - centers[center + EngineSetting.AXIS_Z]) * scale;
    }

    // Pose \\

    public void placePart(int part, Matrix4 restToWorld) {

        int offset = part * EngineSetting.AXIS_COUNT;
        int turn = part * EngineSetting.VECTOR4_COMPONENT_COUNT;

        TransformUtility.transformPoint(
                restToWorld,
                centers[offset + EngineSetting.AXIS_X],
                centers[offset + EngineSetting.AXIS_Y],
                centers[offset + EngineSetting.AXIS_Z],
                positions,
                offset);
        TransformUtility.toQuaternion(restToWorld, turnScratch);
        System.arraycopy(turnScratch.val, 0, turns, turn, EngineSetting.VECTOR4_COMPONENT_COUNT);
        wake();
    }

    public void writePartMatrix(int part, float anchorX, float anchorY, float anchorZ, Matrix4 out) {

        int offset = part * EngineSetting.AXIS_COUNT;
        int turn = part * EngineSetting.VECTOR4_COMPONENT_COUNT;

        turnScratch.set(
                turns[turn], turns[turn + PhysicsSetting.RAGDOLL_TURN_X], turns[turn + PhysicsSetting.RAGDOLL_TURN_Y],
                turns[turn + PhysicsSetting.RAGDOLL_TURN_Z]);
        turnScratch.toMatrix(out);
        TransformUtility.transformPoint(
                out,
                centers[offset + EngineSetting.AXIS_X],
                centers[offset + EngineSetting.AXIS_Y],
                centers[offset + EngineSetting.AXIS_Z],
                vectorScratch);
        out.setM03((positions[offset + EngineSetting.AXIS_X] - anchorX) / scale - vectorScratch.x);
        out.setM13((positions[offset + EngineSetting.AXIS_Y] - anchorY) / scale - vectorScratch.y);
        out.setM23((positions[offset + EngineSetting.AXIS_Z] - anchorZ) / scale - vectorScratch.z);
    }

    public void copyMotion(RagdollStruct sourceRagdollStruct) {

        System.arraycopy(sourceRagdollStruct.positions, 0, positions, 0, positions.length);
        System.arraycopy(sourceRagdollStruct.turns, 0, turns, 0, turns.length);
        System.arraycopy(sourceRagdollStruct.speeds, 0, speeds, 0, speeds.length);
        System.arraycopy(sourceRagdollStruct.spins, 0, spins, 0, spins.length);
        wake();
    }

    public void shift(float x, float z) {

        for (int i = 0; i < positions.length; i += EngineSetting.AXIS_COUNT) {
            positions[i + EngineSetting.AXIS_X] += x;
            positions[i + EngineSetting.AXIS_Z] += z;
        }

        holdTarget.x += x;
        holdTarget.z += z;
    }

    public void push(int part, float x, float y, float z) {

        int offset = part * EngineSetting.AXIS_COUNT;

        speeds[offset + EngineSetting.AXIS_X] += x;
        speeds[offset + EngineSetting.AXIS_Y] += y;
        speeds[offset + EngineSetting.AXIS_Z] += z;
        wake();
    }

    // Joints \\

    public Vector3 getJoint(int part, boolean onParent, Vector3 out) {

        int owner = onParent ? parents[part] : part;
        int offset = part * EngineSetting.AXIS_COUNT;
        int center = owner * EngineSetting.AXIS_COUNT;
        float[] joints = onParent ? jointsOnParent : jointsOnChild;

        turn(owner, joints[offset + EngineSetting.AXIS_X], joints[offset + EngineSetting.AXIS_Y],
                joints[offset + EngineSetting.AXIS_Z], out);

        return out.add(positions[center + EngineSetting.AXIS_X], positions[center + EngineSetting.AXIS_Y],
                positions[center + EngineSetting.AXIS_Z]);
    }

    public Vector3 getCutFacing(int part, boolean onParent, Vector3 out) {

        int offset = part * EngineSetting.AXIS_COUNT;
        float side = onParent ? -1f : 1f;

        turn(onParent ? parents[part] : part, jointsOnChild[offset + EngineSetting.AXIS_X] * side,
                jointsOnChild[offset + EngineSetting.AXIS_Y] * side,
                jointsOnChild[offset + EngineSetting.AXIS_Z] * side, out);

        return out.normalize();
    }

    private void turn(int part, float x, float y, float z, Vector3 out) {

        int turn = part * EngineSetting.VECTOR4_COMPONENT_COUNT;

        turnScratch.set(
                turns[turn], turns[turn + PhysicsSetting.RAGDOLL_TURN_X], turns[turn + PhysicsSetting.RAGDOLL_TURN_Y],
                turns[turn + PhysicsSetting.RAGDOLL_TURN_Z]);
        turnScratch.toMatrix(matrixScratch);
        TransformUtility.transformDirection(matrixScratch, x, y, z, out);
    }

    // Presence \\

    public void keepOnly(boolean[] kept) {

        for (int i = 0; i < partCount; i++)
            present[i] &= kept[i];

        release();
        wake();
    }

    public int getRootPart() {

        for (int i = 0; i < partCount; i++)
            if (present[i])
                return i;

        return 0;
    }

    public boolean isJointed(int part) {
        return present[part] && parents[part] != EngineSetting.INDEX_NOT_FOUND && present[parents[part]];
    }

    public float getPresentMass() {

        float total = 0f;

        for (int i = 0; i < partCount; i++)
            if (present[i])
                total += 1f / inverseMasses[i];

        return total;
    }

    // Hold \\

    public void hold(int part, Vector3 target) {

        this.heldPart = part;
        holdTarget.set(target);
        wake();
    }

    public void release() {
        this.heldPart = EngineSetting.INDEX_NOT_FOUND;
    }

    public int getHeldPart() {
        return heldPart;
    }

    public Vector3 getHoldTarget() {
        return holdTarget;
    }

    // Sleep \\

    public void wake() {

        this.asleep = false;
        this.stillSeconds = 0f;
    }

    public void settle() {

        this.asleep = true;
        Arrays.fill(speeds, 0f);
        Arrays.fill(spins, 0f);
    }

    public void countStill(float seconds) {

        this.stillSeconds += seconds;

        if (stillSeconds >= PhysicsSetting.RAGDOLL_SLEEP_SECONDS)
            settle();
    }

    public void countMoving() {
        this.stillSeconds = 0f;
    }

    public boolean isAsleep() {
        return asleep;
    }

    // Accessible \\

    public int getPartCount() {
        return partCount;
    }

    public int[] getParents() {
        return parents;
    }

    public float[] getInverseMasses() {
        return inverseMasses;
    }

    public float[] getInverseInertias() {
        return inverseInertias;
    }

    public int[] getPointStarts() {
        return pointStarts;
    }

    public float[] getPointOffsets() {
        return pointOffsets;
    }

    public float[] getPointRadii() {
        return pointRadii;
    }

    public float[] getJointsOnParent() {
        return jointsOnParent;
    }

    public float[] getJointsOnChild() {
        return jointsOnChild;
    }

    public float[] getBendMin() {
        return bendMin;
    }

    public float[] getBendMax() {
        return bendMax;
    }

    public boolean[] getPresent() {
        return present;
    }

    public float[] getPositions() {
        return positions;
    }

    public float[] getTurns() {
        return turns;
    }

    public float[] getPreviousPositions() {
        return previousPositions;
    }

    public float[] getPreviousTurns() {
        return previousTurns;
    }

    public float[] getSpeeds() {
        return speeds;
    }

    public float[] getSpins() {
        return spins;
    }

    public float[] getRises() {
        return rises;
    }

    public boolean[] getWet() {
        return wet;
    }

    public Vector3 getPosition(int part, Vector3 out) {

        int offset = part * EngineSetting.AXIS_COUNT;

        return out.set(positions[offset + EngineSetting.AXIS_X], positions[offset + EngineSetting.AXIS_Y],
                positions[offset + EngineSetting.AXIS_Z]);
    }

    public float getScale() {
        return scale;
    }
}

package application.bootstrap.physicspipeline.ragdollmanager;

import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.ragdoll.RagdollStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

class RagdollCastBranch extends BranchPackage {

    /*
     * Finds the part of a lying body a ray meets first. Each part is felt as balls strung evenly from each of its
     * points to the next, a margin wider than its flesh so a thin arm on the ground can still be pointed at.
     */

    // Hit
    private float distance;

    // Scratch
    private Quaternion turnScratch;
    private Matrix4 matrixScratch;
    private Vector3 pointScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.turnScratch = new Quaternion();
        this.matrixScratch = new Matrix4();
        this.pointScratch = new Vector3();
    }

    // Cast \\

    int cast(RagdollStruct ragdollStruct, Vector3 origin, Vector3 direction, float reach, float margin) {

        int nearest = EngineSetting.INDEX_NOT_FOUND;

        this.distance = reach;

        for (int part = 0; part < ragdollStruct.getPartCount(); part++)
            if (ragdollStruct.getPresent()[part] && castPart(ragdollStruct, part, origin, direction, margin))
                nearest = part;

        return nearest;
    }

    private boolean castPart(RagdollStruct ragdollStruct, int part, Vector3 origin, Vector3 direction, float margin) {

        float[] turns = ragdollStruct.getTurns();
        float[] positions = ragdollStruct.getPositions();
        int turn = part * EngineSetting.VECTOR4_COMPONENT_COUNT;
        int center = part * EngineSetting.AXIS_COUNT;
        int first = ragdollStruct.getPointStarts()[part];
        int last = ragdollStruct.getPointStarts()[part + 1] - 1;
        boolean hit = false;

        turnScratch.set(
                turns[turn], turns[turn + PhysicsSetting.RAGDOLL_TURN_X], turns[turn + PhysicsSetting.RAGDOLL_TURN_Y],
                turns[turn + PhysicsSetting.RAGDOLL_TURN_Z]);
        turnScratch.toMatrix(matrixScratch);

        for (int i = first; i <= last; i++)
            for (int j = 0; j < (i < last ? PhysicsSetting.RAGDOLL_CAST_BALLS : 1); j++) {

                interpolate(ragdollStruct, i, Math.min(i + 1, last), j / (float) PhysicsSetting.RAGDOLL_CAST_BALLS);
                hit |= castBall(
                        origin,
                        direction,
                        positions[center + EngineSetting.AXIS_X] + pointScratch.x,
                        positions[center + EngineSetting.AXIS_Y] + pointScratch.y,
                        positions[center + EngineSetting.AXIS_Z] + pointScratch.z,
                        ragdollStruct.getPointRadii()[i] + margin);
            }

        return hit;
    }

    private void interpolate(RagdollStruct ragdollStruct, int point, int nextPoint, float share) {

        float[] offsets = ragdollStruct.getPointOffsets();
        int from = point * EngineSetting.AXIS_COUNT;
        int to = nextPoint * EngineSetting.AXIS_COUNT;
        float x = offsets[from + EngineSetting.AXIS_X]
                + (offsets[to + EngineSetting.AXIS_X] - offsets[from + EngineSetting.AXIS_X]) * share;
        float y = offsets[from + EngineSetting.AXIS_Y]
                + (offsets[to + EngineSetting.AXIS_Y] - offsets[from + EngineSetting.AXIS_Y]) * share;
        float z = offsets[from + EngineSetting.AXIS_Z]
                + (offsets[to + EngineSetting.AXIS_Z] - offsets[from + EngineSetting.AXIS_Z]) * share;

        pointScratch.set(
                matrixScratch.getM00() * x + matrixScratch.getM01() * y + matrixScratch.getM02() * z,
                matrixScratch.getM10() * x + matrixScratch.getM11() * y + matrixScratch.getM12() * z,
                matrixScratch.getM20() * x + matrixScratch.getM21() * y + matrixScratch.getM22() * z);
    }

    private boolean castBall(Vector3 origin, Vector3 direction, float x, float y, float z, float radius) {

        float toX = x - origin.x;
        float toY = y - origin.y;
        float toZ = z - origin.z;
        float along = toX * direction.x + toY * direction.y + toZ * direction.z;
        float apart = toX * toX + toY * toY + toZ * toZ - along * along;

        if (along < 0f || apart > radius * radius)
            return false;

        float entry = Math.max(0f, along - (float) Math.sqrt(radius * radius - apart));

        if (entry >= distance)
            return false;

        this.distance = entry;

        return true;
    }

    // Accessible \\

    float getDistance() {
        return distance;
    }
}

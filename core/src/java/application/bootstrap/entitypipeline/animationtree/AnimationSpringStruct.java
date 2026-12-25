package application.bootstrap.entitypipeline.animationtree;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.rig.RigColliderStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rig.RigSpringChainStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

public class AnimationSpringStruct extends StructPackage {

    /*
     * The live simulation of every spring chain one posed body carries. Each joint after a chain's first is a point
     * kept in the body's frame — the world's axes about where the body stands, turned and sized with it — so it
     * keeps its own momentum as the body turns, runs and stops. Each substep a joint is pulled toward where the pose
     * holds it from the joint before it, its swing against that joint damped, drawn down by gravity less the pull
     * its modelled shape already hangs under, turned with the pose, so a lock hangs as it was modelled while the
     * body stands and falls true once it leans or lies, and held back by the drag of the air, which moves with the
     * wind, so a cape or a lock is blown downwind as far as its drag lets the air carry it against its stiffness,
     * then kept its bone's length from the joint before it and within a cone about the way the pose holds its bone,
     * so no jolt flips a lock over, then pushed out of every collider the chain names — the bone between it and the
     * joint before it a capsule of the chain's radius, each collider placed where the pose just composed carries its
     * bone, its last place moved with it so the push gives it no speed and a lock lying on the body rests there
     * rather than bouncing off it — and held its length again; the bones are then turned about their joints onto the
     * simulated points. A chain starts afresh at the pose when it is first stepped, switched back on, or its body is
     * moved farther than a step could carry it; an update longer than the springs simulate carries them rigidly with
     * the pose for the time past, so a hitch never flings them. Every array is sized once for the rig, so stepping
     * never allocates.
     */

    // Rig
    private final RigHandle rigHandle;

    // Chains
    private final boolean[] chainActive;
    private final boolean[] chainReset;

    // Joints
    private final float[][] positions;
    private final float[][] previous;
    private final float[][] posed;
    private final float[][] lastPosed;

    // Gravity
    private final float[][] pulls;

    // Colliders
    private final float[] colliderEnds;
    private final float[] colliderRadii;

    // Frame
    private final Matrix4 frame;
    private final Matrix4 frameInverse;

    // Wind
    private final float[] wind;
    private final float[] windDrift;

    // Scratch
    private final Vector3 jointScratch;
    private final Vector3 fromScratch;
    private final Vector3 toScratch;
    private final Matrix4 turnScratch;
    private final Matrix4 matrixScratch;
    private float closestBone;
    private float closestCollider;

    // Constructor \\

    public AnimationSpringStruct(RigHandle rigHandle) {

        int chainCount = rigHandle.getSpringChainCount();

        // Rig
        this.rigHandle = rigHandle;

        // Chains
        this.chainActive = new boolean[chainCount];
        this.chainReset = new boolean[chainCount];

        // Joints
        this.positions = new float[chainCount][];
        this.previous = new float[chainCount][];
        this.posed = new float[chainCount][];
        this.lastPosed = new float[chainCount][];

        // Gravity
        this.pulls = new float[chainCount][GeometrySetting.RIGGED_MESH_POSITION_FLOATS];

        for (int c = 0; c < chainCount; c++) {

            int floats = rigHandle.getSpringChain(c).getBoneCount() * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

            positions[c] = new float[floats];
            previous[c] = new float[floats];
            posed[c] = new float[floats];
            lastPosed[c] = new float[floats];
            chainActive[c] = true;
            chainReset[c] = true;
        }

        // Colliders
        this.colliderEnds = new float[AnimationSetting.RIG_COLLIDER_MAX * EntitySetting.RIG_COLLIDER_END_FLOATS];
        this.colliderRadii = new float[AnimationSetting.RIG_COLLIDER_MAX];

        // Frame
        this.frame = new Matrix4(1f);
        this.frameInverse = new Matrix4(1f);

        // Wind
        this.wind = new float[GeometrySetting.RIGGED_MESH_POSITION_FLOATS];
        this.windDrift = new float[GeometrySetting.RIGGED_MESH_POSITION_FLOATS];

        // Scratch
        this.jointScratch = new Vector3();
        this.fromScratch = new Vector3();
        this.toScratch = new Vector3();
        this.turnScratch = new Matrix4();
        this.matrixScratch = new Matrix4();
    }

    // Chains \\

    public boolean hasChains() {
        return chainActive.length > 0;
    }

    public void setActive(int chainIndex, boolean active) {

        if (active && !chainActive[chainIndex])
            chainReset[chainIndex] = true;

        chainActive[chainIndex] = active;
    }

    public void reset() {
        for (int c = 0; c < chainReset.length; c++)
            chainReset[c] = true;
    }

    // Frame \\

    public void setFrame(Matrix4 bodyFrame, float travelX, float travelY, float travelZ) {

        frame.set(bodyFrame);
        frameInverse.set(bodyFrame).inverse();

        if (travelX * travelX + travelY * travelY + travelZ * travelZ
                > EntitySetting.RIG_SPRING_RESET_DISTANCE * EntitySetting.RIG_SPRING_RESET_DISTANCE) {
            reset();
            return;
        }

        for (int c = 0; c < positions.length; c++)
            for (int i = 0; i < positions[c].length; i += GeometrySetting.RIGGED_MESH_POSITION_FLOATS) {
                shift(positions[c], i, travelX, travelY, travelZ);
                shift(previous[c], i, travelX, travelY, travelZ);
                shift(lastPosed[c], i, travelX, travelY, travelZ);
            }
    }

    private static void shift(float[] points, int i, float x, float y, float z) {

        points[i] -= x;
        points[i + EngineSetting.AXIS_Y] -= y;
        points[i + EngineSetting.AXIS_Z] -= z;
    }

    // Wind \\

    public void setWind(float x, float y, float z) {

        wind[EngineSetting.AXIS_X] = x;
        wind[EngineSetting.AXIS_Y] = y;
        wind[EngineSetting.AXIS_Z] = z;
    }

    // Capture \\

    public void capture(Matrix4[] worldMatrices) {

        for (int k = 0; k < rigHandle.getColliderCount(); k++)
            captureCollider(rigHandle.getCollider(k), worldMatrices, k);

        for (int c = 0; c < posed.length; c++) {

            if (!chainActive[c])
                continue;

            RigSpringChainStruct rigSpringChainStruct = rigHandle.getSpringChain(c);

            for (int j = 0; j < rigSpringChainStruct.getBoneCount(); j++)
                writeFramed(worldMatrices[rigSpringChainStruct.getBone(j)], posed[c], j
                        * GeometrySetting.RIGGED_MESH_POSITION_FLOATS);

            capturePull(rigSpringChainStruct, worldMatrices, pulls[c]);
        }
    }

    private void capturePull(RigSpringChainStruct rigSpringChainStruct, Matrix4[] worldMatrices, float[] pull) {

        int rootBone = rigSpringChainStruct.getBone(0);

        matrixScratch
                .set(frame)
                .multiply(worldMatrices[rootBone])
                .multiply(rigHandle.getBindWorldInverseMatrix(rootBone));

        float x = matrixScratch.getM01();
        float y = matrixScratch.getM11();
        float z = matrixScratch.getM21();
        float strength = rigSpringChainStruct.getGravity() / (float) Math.sqrt(x * x + y * y + z * z);

        pull[EngineSetting.AXIS_X] = x * strength;
        pull[EngineSetting.AXIS_Y] = y * strength - rigSpringChainStruct.getGravity();
        pull[EngineSetting.AXIS_Z] = z * strength;
    }

    private void writeFramed(Matrix4 world, float[] out, int i) {
        TransformUtility.transformPoint(frame, world.getM03(), world.getM13(), world.getM23(), out, i);
    }

    private void captureCollider(RigColliderStruct rigColliderStruct, Matrix4[] worldMatrices, int colliderIndex) {

        Vector3 startVector3 = rigColliderStruct.getStart();
        Vector3 endVector3 = rigColliderStruct.getEnd();
        int i = colliderIndex * EntitySetting.RIG_COLLIDER_END_FLOATS;

        matrixScratch.set(frame).multiply(worldMatrices[rigColliderStruct.getBoneIndex()]);
        TransformUtility.transformPoint(matrixScratch, startVector3.x, startVector3.y, startVector3.z, colliderEnds, i);
        TransformUtility.transformPoint(
                matrixScratch,
                endVector3.x,
                endVector3.y,
                endVector3.z,
                colliderEnds,
                i + GeometrySetting.RIGGED_MESH_POSITION_FLOATS);

        float ax = matrixScratch.getM00();
        float ay = matrixScratch.getM10();
        float az = matrixScratch.getM20();

        colliderRadii[colliderIndex] = rigColliderStruct.getRadius() * (float) Math.sqrt(ax * ax + ay * ay + az * az);
    }

    // Step \\

    public void step(float deltaTime) {

        float time = Math.min(deltaTime, EntitySetting.RIG_SPRING_MAX_DELTA);

        if (time <= 0f)
            return;

        float ridden = 1f - time / deltaTime;

        int substeps = Math.clamp(
                (int) Math.ceil(time / EntitySetting.RIG_SPRING_STEP), 1, EntitySetting.RIG_SPRING_MAX_STEPS);
        float substep = time / substeps;

        for (int c = 0; c < positions.length; c++) {

            if (!chainActive[c])
                continue;

            if (chainReset[c]) {
                settle(c);
                continue;
            }

            if (ridden > 0f)
                ride(c, ridden);

            stepChain(rigHandle.getSpringChain(c), c, substeps, substep);
            System.arraycopy(posed[c], 0, lastPosed[c], 0, posed[c].length);
        }
    }

    private void settle(int chainIndex) {

        System.arraycopy(posed[chainIndex], 0, positions[chainIndex], 0, posed[chainIndex].length);
        System.arraycopy(posed[chainIndex], 0, previous[chainIndex], 0, posed[chainIndex].length);
        System.arraycopy(posed[chainIndex], 0, lastPosed[chainIndex], 0, posed[chainIndex].length);
        chainReset[chainIndex] = false;
    }

    private void ride(int chainIndex, float share) {

        float[] p = positions[chainIndex];
        float[] q = previous[chainIndex];
        float[] now = posed[chainIndex];
        float[] then = lastPosed[chainIndex];

        for (int k = 0; k < p.length; k++) {

            float carried = (now[k] - then[k]) * share;

            then[k] += carried;
            p[k] += carried;
            q[k] += carried;
        }
    }

    private void stepChain(RigSpringChainStruct rigSpringChainStruct, int chainIndex, int substeps, float substep) {

        float[] p = positions[chainIndex];
        float[] q = previous[chainIndex];
        float[] now = posed[chainIndex];
        float[] then = lastPosed[chainIndex];
        float keep = (float) Math.exp(-rigSpringChainStruct.getDamping() * substep);
        float hold = (float) Math.exp(-rigSpringChainStruct.getDrag() * substep);
        float pull = rigSpringChainStruct.getStiffness() * substep * substep;
        float fall = substep * substep;
        float share = 1f / substeps;

        for (int axis = 0; axis < GeometrySetting.RIGGED_MESH_POSITION_FLOATS; axis++)
            windDrift[axis] = wind[axis] * substep * (1f - hold);

        for (int s = 1; s <= substeps; s++) {

            float t = s * share;

            for (int axis = 0; axis < GeometrySetting.RIGGED_MESH_POSITION_FLOATS; axis++) {
                q[axis] = p[axis];
                p[axis] = then[axis] + (now[axis] - then[axis]) * t;
            }

            for (int i = GeometrySetting.RIGGED_MESH_POSITION_FLOATS; i < p.length;
                    i += GeometrySetting.RIGGED_MESH_POSITION_FLOATS) {

                stepJoint(p, q, now, then, pulls[chainIndex], i, t, keep, hold, pull, fall);

                if (collide(rigSpringChainStruct, p, q, i))
                    holdLength(p, now, i, i - GeometrySetting.RIGGED_MESH_POSITION_FLOATS);
            }
        }
    }

    private void stepJoint(
            float[] p,
            float[] q,
            float[] now,
            float[] then,
            float[] weight,
            int i,
            float t,
            float keep,
            float hold,
            float pull,
            float fall) {

        int parent = i - GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

        for (int axis = 0; axis < GeometrySetting.RIGGED_MESH_POSITION_FLOATS; axis++) {

            int k = i + axis;
            float carried = p[parent + axis] - q[parent + axis];
            float posedHere = then[k] + (now[k] - then[k]) * t;
            float posedParent = then[parent + axis] + (now[parent + axis] - then[parent + axis]) * t;
            float target = posedHere + p[parent + axis] - posedParent;
            float velocity = (carried + (p[k] - q[k] - carried) * keep) * hold + windDrift[axis];

            float moved = p[k] + velocity;

            q[k] = p[k];
            p[k] = moved + (target - moved) * pull + weight[axis] * fall;
        }

        holdLength(p, now, i, parent);
    }

    private void holdLength(float[] p, float[] now, int i, int parent) {

        float rx = now[i] - now[parent];
        float ry = now[i + EngineSetting.AXIS_Y] - now[parent + EngineSetting.AXIS_Y];
        float rz = now[i + EngineSetting.AXIS_Z] - now[parent + EngineSetting.AXIS_Z];
        float rest = (float) Math.sqrt(rx * rx + ry * ry + rz * rz);
        float dx = p[i] - p[parent];
        float dy = p[i + EngineSetting.AXIS_Y] - p[parent + EngineSetting.AXIS_Y];
        float dz = p[i + EngineSetting.AXIS_Z] - p[parent + EngineSetting.AXIS_Z];
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length <= EngineSetting.RIG_SPRING_DIRECTION_EPSILON || rest <= EngineSetting.RIG_SPRING_DIRECTION_EPSILON)
            return;

        rx /= rest;
        ry /= rest;
        rz /= rest;
        dx /= length;
        dy /= length;
        dz /= length;

        float cos = dx * rx + dy * ry + dz * rz;

        if (cos < EntitySetting.RIG_SPRING_SWING_COSINE) {

            float ox = dx - rx * cos;
            float oy = dy - ry * cos;
            float oz = dz - rz * cos;
            float off = (float) Math.sqrt(ox * ox + oy * oy + oz * oz);

            if (off > EngineSetting.RIG_SPRING_DIRECTION_EPSILON) {

                float cone = EntitySetting.RIG_SPRING_SWING_COSINE;
                float side = (float) Math.sqrt(1f - cone * cone) / off;

                dx = rx * cone + ox * side;
                dy = ry * cone + oy * side;
                dz = rz * cone + oz * side;
            }
        }

        p[i] = p[parent] + dx * rest;
        p[i + EngineSetting.AXIS_Y] = p[parent + EngineSetting.AXIS_Y] + dy * rest;
        p[i + EngineSetting.AXIS_Z] = p[parent + EngineSetting.AXIS_Z] + dz * rest;
    }

    // Collision \\

    private boolean collide(RigSpringChainStruct rigSpringChainStruct, float[] p, float[] q, int i) {

        int parent = i - GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
        boolean pushed = false;

        for (int k = 0; k < rigSpringChainStruct.getColliderCount(); k++) {

            int collider = rigSpringChainStruct.getCollider(k);
            int start = collider * EntitySetting.RIG_COLLIDER_END_FLOATS;
            int end = start + GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
            float reach = colliderRadii[collider] + rigSpringChainStruct.getRadius();

            resolveClosest(p, parent, i, colliderEnds, start, end);

            if (closestBone < EntitySetting.RIG_COLLIDER_SEGMENT_SHARE_MIN)
                continue;

            float dx = p[parent] + (p[i] - p[parent]) * closestBone
                    - colliderEnds[start] - (colliderEnds[end] - colliderEnds[start]) * closestCollider;
            float dy = p[parent + EngineSetting.AXIS_Y]
                    + (p[i + EngineSetting.AXIS_Y] - p[parent + EngineSetting.AXIS_Y]) * closestBone
                    - colliderEnds[start + EngineSetting.AXIS_Y]
                    - (colliderEnds[end + EngineSetting.AXIS_Y] - colliderEnds[start + EngineSetting.AXIS_Y])
                    * closestCollider;
            float dz = p[parent + EngineSetting.AXIS_Z]
                    + (p[i + EngineSetting.AXIS_Z] - p[parent + EngineSetting.AXIS_Z]) * closestBone
                    - colliderEnds[start + EngineSetting.AXIS_Z]
                    - (colliderEnds[end + EngineSetting.AXIS_Z] - colliderEnds[start + EngineSetting.AXIS_Z])
                    * closestCollider;
            float distanceSquared = dx * dx + dy * dy + dz * dz;

            if (distanceSquared >= reach * reach)
                continue;

            float distance = (float) Math.sqrt(distanceSquared);

            if (distance <= EngineSetting.RIG_SPRING_DIRECTION_EPSILON)
                continue;

            float push = (reach - distance) / (distance * closestBone);

            p[i] += dx * push;
            p[i + EngineSetting.AXIS_Y] += dy * push;
            p[i + EngineSetting.AXIS_Z] += dz * push;
            q[i] += dx * push;
            q[i + EngineSetting.AXIS_Y] += dy * push;
            q[i + EngineSetting.AXIS_Z] += dz * push;
            pushed = true;
        }

        return pushed;
    }

    private void resolveClosest(float[] p, int a0, int a1, float[] c, int b0, int b1) {

        float d1x = p[a1] - p[a0];
        float d1y = p[a1 + EngineSetting.AXIS_Y] - p[a0 + EngineSetting.AXIS_Y];
        float d1z = p[a1 + EngineSetting.AXIS_Z] - p[a0 + EngineSetting.AXIS_Z];
        float d2x = c[b1] - c[b0];
        float d2y = c[b1 + EngineSetting.AXIS_Y] - c[b0 + EngineSetting.AXIS_Y];
        float d2z = c[b1 + EngineSetting.AXIS_Z] - c[b0 + EngineSetting.AXIS_Z];
        float rx = p[a0] - c[b0];
        float ry = p[a0 + EngineSetting.AXIS_Y] - c[b0 + EngineSetting.AXIS_Y];
        float rz = p[a0 + EngineSetting.AXIS_Z] - c[b0 + EngineSetting.AXIS_Z];
        float a = d1x * d1x + d1y * d1y + d1z * d1z;
        float e = d2x * d2x + d2y * d2y + d2z * d2z;
        float f = d2x * rx + d2y * ry + d2z * rz;
        float epsilon = EngineSetting.RIG_SPRING_DIRECTION_EPSILON;

        if (a <= epsilon) {
            closestBone = 0f;
            closestCollider = e <= epsilon ? 0f : Math.clamp(f / e, 0f, 1f);
            return;
        }

        float cross = d1x * rx + d1y * ry + d1z * rz;

        if (e <= epsilon) {
            closestCollider = 0f;
            closestBone = Math.clamp(-cross / a, 0f, 1f);
            return;
        }

        float b = d1x * d2x + d1y * d2y + d1z * d2z;
        float denominator = a * e - b * b;

        closestBone = denominator > epsilon ? Math.clamp((b * f - cross * e) / denominator, 0f, 1f) : 0f;
        closestCollider = (b * closestBone + f) / e;

        if (closestCollider < 0f) {
            closestCollider = 0f;
            closestBone = Math.clamp(-cross / a, 0f, 1f);
        } else if (closestCollider > 1f) {
            closestCollider = 1f;
            closestBone = Math.clamp((b - cross) / a, 0f, 1f);
        }
    }

    // Apply \\

    public void apply(Matrix4[] worldMatrices) {
        for (int c = 0; c < positions.length; c++) {

            if (!chainActive[c] || chainReset[c])
                continue;

            RigSpringChainStruct rigSpringChainStruct = rigHandle.getSpringChain(c);

            for (int j = 0; j < rigSpringChainStruct.getBoneCount() - 1; j++)
                turnBone(rigSpringChainStruct, worldMatrices, j, positions[c], (j + 1)
                        * GeometrySetting.RIGGED_MESH_POSITION_FLOATS);
        }
    }

    private void turnBone(
            RigSpringChainStruct rigSpringChainStruct,
            Matrix4[] worldMatrices,
            int joint,
            float[] p,
            int i) {

        Matrix4 world = worldMatrices[rigSpringChainStruct.getBone(joint)];
        Matrix4 child = worldMatrices[rigSpringChainStruct.getBone(joint + 1)];

        TransformUtility.getTranslation(world, jointScratch);
        TransformUtility.getTranslation(child, fromScratch).subtract(jointScratch);
        TransformUtility.transformPoint(
                frameInverse,
                p[i],
                p[i + EngineSetting.AXIS_Y],
                p[i + EngineSetting.AXIS_Z],
                toScratch).subtract(jointScratch);

        TransformUtility.setPivotTurn(turnScratch, jointScratch, fromScratch, toScratch);

        for (int bone : rigSpringChainStruct.getCarried(joint)) {
            matrixScratch.set(turnScratch).multiply(worldMatrices[bone]);
            worldMatrices[bone].set(matrixScratch);
        }
    }
}

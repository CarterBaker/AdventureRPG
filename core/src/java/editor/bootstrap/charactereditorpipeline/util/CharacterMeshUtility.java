package editor.bootstrap.charactereditorpipeline.util;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshStampStruct;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorShape;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class CharacterMeshUtility extends EngineUtility {

    /*
     * Stateless geometry the character editor's mesh tools share: the smooth
     * falloff of proportional edits and brushes, turning a point about an
     * axis, the exact key of a position on the editor's decimal grid so a
     * point and its mirror across x find each other, the grid cell a point
     * falls in for searches near it, a face's normal, a vertex's blended
     * skinning matrix, the mirrored name of a left or right bone, and the
     * starting shapes of a new part. Every
     * position written is rounded to the editor's precision first.
     */

    // Falloff \\

    public static float falloff(float distance, float radius) {

        if (radius <= 0f)
            return distance <= 0f ? 1f : 0f;

        return CurveUtility.smoothstepClamped(1f - distance / radius);
    }

    // Rotation \\

    public static void rotate(
            float x,
            float y,
            float z,
            Vector3 pivot,
            Vector3 axis,
            float angle,
            Vector3 out) {

        float vx = x - pivot.x;
        float vy = y - pivot.y;
        float vz = z - pivot.z;
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        float dot = (axis.x * vx + axis.y * vy + axis.z * vz) * (1f - cos);

        out.set(
                pivot.x + vx * cos + (axis.y * vz - axis.z * vy) * sin + axis.x * dot,
                pivot.y + vy * cos + (axis.z * vx - axis.x * vz) * sin + axis.y * dot,
                pivot.z + vz * cos + (axis.x * vy - axis.y * vx) * sin + axis.z * dot);
    }

    // Positions \\

    public static long toPositionKey(float x, float y, float z) {
        return pack(x) << (CharacterEditorSetting.CHARACTER_MESH_KEY_BITS * EngineSetting.VECTOR2_COMPONENT_COUNT)
                | pack(y) << CharacterEditorSetting.CHARACTER_MESH_KEY_BITS
                | pack(z);
    }

    private static long pack(float value) {
        return Math.round(value * CharacterEditorSetting.CHARACTER_VIEW_DECIMAL_SCALE)
                & CharacterEditorSetting.CHARACTER_MESH_KEY_MASK;
    }

    public static long toCellKey(float x, float y, float z, float reach) {
        return packCell((int) Math.floor(x / reach), (int) Math.floor(y / reach), (int) Math.floor(z / reach));
    }

    public static long packCell(int x, int y, int z) {

        long mask = CharacterEditorSetting.CHARACTER_MESH_KEY_MASK;
        int bits = CharacterEditorSetting.CHARACTER_MESH_KEY_BITS;

        return ((long) x & mask) << (bits * EngineSetting.VECTOR2_COMPONENT_COUNT) | ((long) y & mask) << bits
                | (long) z & mask;
    }

    public static float distanceSquared(RiggedMeshStruct riggedMeshStruct, int vertexA, int vertexB) {

        float dx = riggedMeshStruct.getX(vertexA) - riggedMeshStruct.getX(vertexB);
        float dy = riggedMeshStruct.getY(vertexA) - riggedMeshStruct.getY(vertexB);
        float dz = riggedMeshStruct.getZ(vertexA) - riggedMeshStruct.getZ(vertexB);

        return dx * dx + dy * dy + dz * dz;
    }

    public static float distanceSquared(Vector3 a, Vector3 b) {

        float dx = a.x - b.x;
        float dy = a.y - b.y;
        float dz = a.z - b.z;

        return dx * dx + dy * dy + dz * dz;
    }

    public static float settle(float value) {
        return Math.round(value * CharacterEditorSetting.CHARACTER_STAMP_POSITION_SCALE)
                / CharacterEditorSetting.CHARACTER_STAMP_POSITION_SCALE;
    }

    public static void setRoundedPosition(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            float x,
            float y,
            float z) {
        riggedMeshStruct.setPosition(
                vertexIndex,
                CharacterViewUtility.round(x),
                CharacterViewUtility.round(y),
                CharacterViewUtility.round(z));
    }

    public static void resolveFaceNormal(RiggedMeshStruct riggedMeshStruct, int faceIndex, Vector3 out) {

        out.set(0f, 1f, 0f);

        if (faceIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        out.set(0f, 0f, 0f);

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int a = riggedMeshStruct.getFaceVertex(faceIndex, c);
            int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, c));

            addNewellEdge(riggedMeshStruct, a, b, out);
        }

        if (out.length() > CharacterEditorSetting.CHARACTER_HAIR_EPSILON)
            out.normalize();
        else
            out.set(0f, 1f, 0f);
    }

    public static void addNewellEdge(RiggedMeshStruct riggedMeshStruct, int a, int b, Vector3 out) {

        float ax = riggedMeshStruct.getX(a);
        float ay = riggedMeshStruct.getY(a);
        float az = riggedMeshStruct.getZ(a);
        float bx = riggedMeshStruct.getX(b);
        float by = riggedMeshStruct.getY(b);
        float bz = riggedMeshStruct.getZ(b);

        out.add((ay - by) * (az + bz), (az - bz) * (ax + bx), (ax - bx) * (ay + by));
    }

    // Skinning \\

    public static void resolveBlend(
            RiggedMeshStruct riggedMeshStruct,
            int vertexIndex,
            Matrix4[] skinningMatrices,
            Matrix4 out) {

        int influenceCount = riggedMeshStruct.getInfluenceCount(vertexIndex);

        if (influenceCount == 0) {
            out.set(1f);
            return;
        }

        Arrays.fill(out.val, 0f);

        for (int i = 0; i < influenceCount; i++) {

            float[] m = skinningMatrices[riggedMeshStruct.getInfluenceBone(vertexIndex, i)].val;
            float w = riggedMeshStruct.getInfluenceWeight(vertexIndex, i);

            for (int k = 0; k < out.val.length; k++)
                out.val[k] += m[k] * w;
        }

        for (int column = 0; column < EngineSetting.AXIS_COUNT; column++)
            out.val[column * EngineSetting.MATRIX4_COLUMN_STRIDE + EngineSetting.AXIS_W] = 0f;

        out.val[EngineSetting.MATRIX4_HOMOGENEOUS_OFFSET] = 1f;
    }

    // Bones \\

    public static void liftShapeKey(RiggedMeshStruct riggedMeshStruct, int morphIndex, FloatArrayList base) {

        base.clear();

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {
            base.add(riggedMeshStruct.getX(v));
            base.add(riggedMeshStruct.getY(v));
            base.add(riggedMeshStruct.getZ(v));
        }

        for (int e = 0; e < riggedMeshStruct.getMorphEntryCount(morphIndex); e++) {

            int vertexIndex = riggedMeshStruct.getMorphVertex(morphIndex, e);

            riggedMeshStruct.setPosition(
                    vertexIndex,
                    riggedMeshStruct.getX(vertexIndex)
                            + riggedMeshStruct.getMorphDelta(morphIndex, e, EngineSetting.AXIS_X),
                    riggedMeshStruct.getY(vertexIndex)
                            + riggedMeshStruct.getMorphDelta(morphIndex, e, EngineSetting.AXIS_Y),
                    riggedMeshStruct.getZ(vertexIndex)
                            + riggedMeshStruct.getMorphDelta(morphIndex, e, EngineSetting.AXIS_Z));
        }

        riggedMeshStruct.clearMorph(morphIndex);
    }

    public static void bakeShapeKey(RiggedMeshStruct riggedMeshStruct, int morphIndex, FloatArrayList base) {

        int vertexCount =
                Math.min(riggedMeshStruct.getVertexCount(), base.size() / GeometrySetting.RIGGED_MESH_POSITION_FLOATS);

        riggedMeshStruct.clearMorph(morphIndex);

        for (int v = 0; v < vertexCount; v++) {

            int i = v * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
            float dx = riggedMeshStruct.getX(v) - base.getFloat(i + EngineSetting.AXIS_X);
            float dy = riggedMeshStruct.getY(v) - base.getFloat(i + EngineSetting.AXIS_Y);
            float dz = riggedMeshStruct.getZ(v) - base.getFloat(i + EngineSetting.AXIS_Z);

            if (Math.abs(dx) > GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON
                    || Math.abs(dy) > GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON
                    || Math.abs(dz) > GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON)
                riggedMeshStruct.setMorphDelta(morphIndex, v, dx, dy, dz);

            riggedMeshStruct.setPosition(
                    v, base.getFloat(i + EngineSetting.AXIS_X), base.getFloat(i + EngineSetting.AXIS_Y),
                    base.getFloat(i + EngineSetting.AXIS_Z));
        }
    }

    public static String toSideSuffix(String boneName) {

        if (boneName.endsWith(CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT))
            return CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT;

        if (boneName.endsWith(CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT))
            return CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT;

        return "";
    }

    public static String toStampSide(String side) {
        return side.isEmpty()
                ? ""
                : side.substring(CharacterEditorSetting.CHARACTER_RIG_DIGIT_SEPARATOR.length());
    }

    public static String toBoneSide(String stampSide) {
        return stampSide.isEmpty() ? "" : CharacterEditorSetting.CHARACTER_RIG_DIGIT_SEPARATOR + stampSide;
    }

    public static String toSidedBoneName(String boneName, String side) {
        return boneName.substring(0, boneName.length() - toSideSuffix(boneName).length()) + side;
    }

    public static boolean hasStampFaces(RiggedMeshStruct riggedMeshStruct, int stampIndex) {
        return countStampFaces(riggedMeshStruct, stampIndex) > 0;
    }

    public static int countStampFaces(RiggedMeshStruct riggedMeshStruct, int stampIndex) {

        int count = 0;

        for (int f = 0; f < riggedMeshStruct.getFaceCount() && stampIndex != EngineSetting.INDEX_NOT_FOUND; f++)
            if (riggedMeshStruct.getFaceStamp(f) == stampIndex)
                count++;

        return count;
    }

    public static int resolveTwinStamp(RiggedMeshStruct riggedMeshStruct, int stampIndex) {

        if (stampIndex == EngineSetting.INDEX_NOT_FOUND)
            return stampIndex;

        MeshStampStruct meshStampStruct = riggedMeshStruct.getStamp(stampIndex);

        if (meshStampStruct.getSide().isEmpty())
            return stampIndex;

        return riggedMeshStruct.resolveStamp(
                new MeshStampStruct(
                        meshStampStruct.getRecordName(),
                        toStampSide(toMirrorBoneName(toBoneSide(meshStampStruct.getSide()))),
                        meshStampStruct.getStampName()));
    }

    public static String toDigitBoneName(String digitName, int joint, int jointCount, String side) {
        return jointCount == 1
                ? digitName + side
                : digitName + CharacterEditorSetting.CHARACTER_RIG_DIGIT_SEPARATOR + (joint + 1) + side;
    }

    public static String toMirrorBoneName(String boneName) {

        if (boneName.endsWith(CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT))
            return boneName.substring(
                    0, boneName.length() - CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT.length())
                    + CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT;

        if (boneName.endsWith(CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT))
            return boneName.substring(
                    0, boneName.length() - CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT.length())
                    + CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT;

        return boneName;
    }

    // Shapes \\

    public static int addShape(
            RiggedMeshStruct riggedMeshStruct,
            CharacterEditorShape shape,
            Vector3 center,
            float size,
            int boneIndex,
            int textureIndex) {

        int firstVertex = riggedMeshStruct.getVertexCount();
        float half = size * EngineSetting.HALF;

        switch (shape) {
            case PLANE -> addPlane(riggedMeshStruct, center, half, boneIndex, textureIndex);
            case BOX -> addBox(riggedMeshStruct, center, half, boneIndex, textureIndex);
            case CYLINDER -> addCylinder(riggedMeshStruct, center, half, boneIndex, textureIndex);
            case SPHERE -> addSphere(riggedMeshStruct, center, half, boneIndex, textureIndex);
        }

        return firstVertex;
    }

    private static void addPlane(
            RiggedMeshStruct riggedMeshStruct,
            Vector3 center,
            float half,
            int boneIndex,
            int textureIndex) {

        int v0 = addShapeVertex(riggedMeshStruct, center, -half, -half, 0f, boneIndex);
        int v1 = addShapeVertex(riggedMeshStruct, center, half, -half, 0f, boneIndex);
        int v2 = addShapeVertex(riggedMeshStruct, center, half, half, 0f, boneIndex);
        int v3 = addShapeVertex(riggedMeshStruct, center, -half, half, 0f, boneIndex);

        riggedMeshStruct.addFace(v0, v1, v2, v3, textureIndex);
    }

    private static void addBox(
            RiggedMeshStruct riggedMeshStruct,
            Vector3 center,
            float half,
            int boneIndex,
            int textureIndex) {

        int v0 = addShapeVertex(riggedMeshStruct, center, -half, -half, -half, boneIndex);
        int v1 = addShapeVertex(riggedMeshStruct, center, half, -half, -half, boneIndex);
        int v2 = addShapeVertex(riggedMeshStruct, center, half, half, -half, boneIndex);
        int v3 = addShapeVertex(riggedMeshStruct, center, -half, half, -half, boneIndex);
        int v4 = addShapeVertex(riggedMeshStruct, center, -half, -half, half, boneIndex);
        int v5 = addShapeVertex(riggedMeshStruct, center, half, -half, half, boneIndex);
        int v6 = addShapeVertex(riggedMeshStruct, center, half, half, half, boneIndex);
        int v7 = addShapeVertex(riggedMeshStruct, center, -half, half, half, boneIndex);

        riggedMeshStruct.addFace(v4, v5, v6, v7, textureIndex);
        riggedMeshStruct.addFace(v1, v0, v3, v2, textureIndex);
        riggedMeshStruct.addFace(v5, v1, v2, v6, textureIndex);
        riggedMeshStruct.addFace(v0, v4, v7, v3, textureIndex);
        riggedMeshStruct.addFace(v7, v6, v2, v3, textureIndex);
        riggedMeshStruct.addFace(v0, v1, v5, v4, textureIndex);
    }

    private static void addCylinder(
            RiggedMeshStruct riggedMeshStruct,
            Vector3 center,
            float half,
            int boneIndex,
            int textureIndex) {

        int segments = CharacterEditorSetting.CHARACTER_MESH_SHAPE_SEGMENTS;
        int bottomCenter = addShapeVertex(riggedMeshStruct, center, 0f, -half, 0f, boneIndex);
        int topCenter = addShapeVertex(riggedMeshStruct, center, 0f, half, 0f, boneIndex);
        int firstRing = riggedMeshStruct.getVertexCount();

        for (int i = 0; i < segments; i++) {

            double angle = EngineSetting.FULL_TURN_RADIANS_DOUBLE * i / segments;
            float x = (float) Math.cos(angle) * half;
            float z = (float) Math.sin(angle) * half;

            addShapeVertex(riggedMeshStruct, center, x, -half, z, boneIndex);
            addShapeVertex(riggedMeshStruct, center, x, half, z, boneIndex);
        }

        for (int i = 0; i < segments; i++) {

            int bottom = firstRing + i * CharacterEditorSetting.CHARACTER_MESH_CYLINDER_SEGMENT_VERTICES;
            int nextBottom =
                    firstRing + (i + 1) % segments * CharacterEditorSetting.CHARACTER_MESH_CYLINDER_SEGMENT_VERTICES;

            riggedMeshStruct.addFace(bottom, bottom + 1, nextBottom + 1, nextBottom, textureIndex);
        }

        for (int i = 0; i < segments; i += CharacterEditorSetting.CHARACTER_MESH_CAP_SEGMENTS_PER_FACE) {

            int a = firstRing + i * CharacterEditorSetting.CHARACTER_MESH_CYLINDER_SEGMENT_VERTICES;
            int b = firstRing + (i + 1) % segments * CharacterEditorSetting.CHARACTER_MESH_CYLINDER_SEGMENT_VERTICES;
            int c = firstRing + (i + CharacterEditorSetting.CHARACTER_MESH_CAP_SEGMENTS_PER_FACE) % segments
                    * CharacterEditorSetting.CHARACTER_MESH_CYLINDER_SEGMENT_VERTICES;

            riggedMeshStruct.addFace(topCenter, c + 1, b + 1, a + 1, textureIndex);
            riggedMeshStruct.addFace(bottomCenter, a, b, c, textureIndex);
        }
    }

    private static void addSphere(
            RiggedMeshStruct riggedMeshStruct,
            Vector3 center,
            float half,
            int boneIndex,
            int textureIndex) {

        int segments = CharacterEditorSetting.CHARACTER_MESH_SHAPE_SEGMENTS;
        int rings = CharacterEditorSetting.CHARACTER_MESH_SHAPE_RINGS;
        int top = addShapeVertex(riggedMeshStruct, center, 0f, half, 0f, boneIndex);
        int bottom = addShapeVertex(riggedMeshStruct, center, 0f, -half, 0f, boneIndex);
        int firstRing = riggedMeshStruct.getVertexCount();

        for (int r = 1; r < rings; r++) {

            double polar = Math.PI * r / rings;
            float y = (float) Math.cos(polar) * half;
            float radius = (float) Math.sin(polar) * half;

            for (int i = 0; i < segments; i++) {

                double angle = EngineSetting.FULL_TURN_RADIANS_DOUBLE * i / segments;

                addShapeVertex(riggedMeshStruct, center, (float) Math.cos(angle) * radius, y,
                        (float) Math.sin(angle) * radius, boneIndex);
            }
        }

        int lastRing = firstRing + (rings - CharacterEditorSetting.CHARACTER_MESH_SPHERE_POLE_BANDS) * segments;

        for (int i = 0; i < segments; i++) {

            int next = (i + 1) % segments;

            riggedMeshStruct.addFace(top, firstRing + next, firstRing + i, top, textureIndex);
            riggedMeshStruct.addFace(lastRing + i, lastRing + next, bottom, bottom, textureIndex);

            for (int r = 0; r < rings - CharacterEditorSetting.CHARACTER_MESH_SPHERE_POLE_BANDS; r++) {

                int upper = firstRing + r * segments;
                int lower = upper + segments;

                riggedMeshStruct.addFace(upper + i, upper + next, lower + next, lower + i, textureIndex);
            }
        }
    }

    private static int addShapeVertex(
            RiggedMeshStruct riggedMeshStruct,
            Vector3 center,
            float x,
            float y,
            float z,
            int boneIndex) {

        int vertexIndex = riggedMeshStruct.addVertex(0f, 0f, 0f);

        setRoundedPosition(riggedMeshStruct, vertexIndex, center.x + x, center.y + y, center.z + z);
        riggedMeshStruct.addInfluence(vertexIndex, boneIndex, 1f);

        return vertexIndex;
    }

    // Faces \\

    public static boolean isFaceSelected(RiggedMeshStruct riggedMeshStruct, int faceIndex, BooleanArrayList selection) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (!selection.getBoolean(riggedMeshStruct.getFaceVertex(faceIndex, c)))
                return false;

        return true;
    }
}

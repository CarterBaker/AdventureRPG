package editor.bootstrap.charactereditorpipeline.util;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.util.CharacterViewUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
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

    // Full strength at the centre easing smoothly to none at the radius
    public static float falloff(float distance, float radius) {

        if (radius <= 0f)
            return distance <= 0f ? 1f : 0f;

        float t = CharacterViewUtility.clamp(1f - distance / radius, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    // Rotation \\

    // A point turned about a unit axis through a pivot by an angle in radians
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

    // A position's place on the editor's decimal grid packed into one key, the same for every point that rounds alike
    public static long toPositionKey(float x, float y, float z) {
        return pack(x) << (EditorSetting.CHARACTER_MESH_KEY_BITS * 2)
                | pack(y) << EditorSetting.CHARACTER_MESH_KEY_BITS
                | pack(z);
    }

    private static long pack(float value) {
        return Math.round(value * EditorSetting.CHARACTER_VIEW_DECIMAL_SCALE) & EditorSetting.CHARACTER_MESH_KEY_MASK;
    }

    // The cell of a grid of the given reach a position falls in, packed into one key, so a search near a point
    // looks only in the cells about its own
    public static long toCellKey(float x, float y, float z, float reach) {
        return packCell((int) Math.floor(x / reach), (int) Math.floor(y / reach), (int) Math.floor(z / reach));
    }

    public static long packCell(int x, int y, int z) {
        return ((long) x & EditorSetting.CHARACTER_MESH_KEY_MASK) << (EditorSetting.CHARACTER_MESH_KEY_BITS * 2)
                | ((long) y & EditorSetting.CHARACTER_MESH_KEY_MASK) << EditorSetting.CHARACTER_MESH_KEY_BITS
                | (long) z & EditorSetting.CHARACTER_MESH_KEY_MASK;
    }

    public static float distanceSquared(RiggedMeshStruct mesh, int vertexA, int vertexB) {

        float dx = mesh.getX(vertexA) - mesh.getX(vertexB);
        float dy = mesh.getY(vertexA) - mesh.getY(vertexB);
        float dz = mesh.getZ(vertexA) - mesh.getZ(vertexB);

        return dx * dx + dy * dy + dz * dz;
    }

    public static float distanceSquared(Vector3 a, Vector3 b) {

        float dx = a.x - b.x;
        float dy = a.y - b.y;
        float dz = a.z - b.z;

        return dx * dx + dy * dy + dz * dz;
    }

    public static void setRoundedPosition(RiggedMeshStruct mesh, int vertexIndex, float x, float y, float z) {
        mesh.setPosition(
                vertexIndex,
                CharacterViewUtility.round(x),
                CharacterViewUtility.round(y),
                CharacterViewUtility.round(z));
    }

    // A face's Newell normal from its corners in the bind pose, made unit; straight up for no face or one with no area
    public static void resolveFaceNormal(RiggedMeshStruct mesh, int faceIndex, Vector3 out) {

        out.set(0f, 1f, 0f);

        if (faceIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        out.set(0f, 0f, 0f);

        for (int c = 0; c < mesh.getFaceCornerCount(faceIndex); c++) {

            int a = mesh.getFaceVertex(faceIndex, c);
            int b = mesh.getFaceVertex(faceIndex, mesh.getNextCorner(faceIndex, c));

            out.add(
                    (mesh.getY(a) - mesh.getY(b)) * (mesh.getZ(a) + mesh.getZ(b)),
                    (mesh.getZ(a) - mesh.getZ(b)) * (mesh.getX(a) + mesh.getX(b)),
                    (mesh.getX(a) - mesh.getX(b)) * (mesh.getY(a) + mesh.getY(b)));
        }

        if (out.length() > EditorSetting.CHARACTER_HAIR_EPSILON)
            out.normalize();
        else
            out.set(0f, 1f, 0f);
    }

    // Skinning \\

    // B = Σ wᵢ Mᵢ, a vertex's skinning matrices blended by its weights: affine under linear blend skinning, so its
    // inverse carries a posed point back to the bind pose exactly; the identity for a vertex weighed onto no bone
    public static void resolveBlend(RiggedMeshStruct mesh, int vertexIndex, Matrix4[] skinningMatrices, Matrix4 out) {

        int influenceCount = mesh.getInfluenceCount(vertexIndex);

        if (influenceCount == 0) {
            out.set(1f);
            return;
        }

        Arrays.fill(out.val, 0f);

        for (int i = 0; i < influenceCount; i++) {

            float[] m = skinningMatrices[mesh.getInfluenceBone(vertexIndex, i)].val;
            float w = mesh.getInfluenceWeight(vertexIndex, i);

            for (int k = 0; k < out.val.length; k++)
                out.val[k] += m[k] * w;
        }

        out.val[3] = 0f;
        out.val[7] = 0f;
        out.val[11] = 0f;
        out.val[15] = 1f;
    }

    // Bones \\

    // A left bone's right twin or a right bone's left twin by name; any other bone mirrors onto itself
    // Moves a morph into the positions, holding the base positions in base and leaving the morph empty
    public static void liftShapeKey(RiggedMeshStruct mesh, int morphIndex, FloatArrayList base) {

        base.clear();

        for (int v = 0; v < mesh.getVertexCount(); v++) {
            base.add(mesh.getX(v));
            base.add(mesh.getY(v));
            base.add(mesh.getZ(v));
        }

        for (int e = 0; e < mesh.getMorphEntryCount(morphIndex); e++) {

            int vertexIndex = mesh.getMorphVertex(morphIndex, e);

            mesh.setPosition(
                    vertexIndex,
                    mesh.getX(vertexIndex) + mesh.getMorphDelta(morphIndex, e, 0),
                    mesh.getY(vertexIndex) + mesh.getMorphDelta(morphIndex, e, 1),
                    mesh.getZ(vertexIndex) + mesh.getMorphDelta(morphIndex, e, 2));
        }

        mesh.clearMorph(morphIndex);
    }

    // Moves the positions back into a morph as their offsets from base, and the positions back onto base
    public static void bakeShapeKey(RiggedMeshStruct mesh, int morphIndex, FloatArrayList base) {

        int vertexCount = Math.min(mesh.getVertexCount(), base.size() / GeometrySetting.RIGGED_MESH_POSITION_FLOATS);

        mesh.clearMorph(morphIndex);

        for (int v = 0; v < vertexCount; v++) {

            int i = v * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
            float dx = mesh.getX(v) - base.getFloat(i);
            float dy = mesh.getY(v) - base.getFloat(i + 1);
            float dz = mesh.getZ(v) - base.getFloat(i + 2);

            if (Math.abs(dx) > GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON
                    || Math.abs(dy) > GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON
                    || Math.abs(dz) > GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON)
                mesh.setMorphDelta(morphIndex, v, dx, dy, dz);

            mesh.setPosition(v, base.getFloat(i), base.getFloat(i + 1), base.getFloat(i + 2));
        }
    }

    // The side a bone's name carries, its left or right suffix, or none
    public static String toSideSuffix(String boneName) {

        if (boneName.endsWith(EditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT))
            return EditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT;

        if (boneName.endsWith(EditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT))
            return EditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT;

        return "";
    }

    // The bone a digit's joint takes: a lone joint by the digit's name, a chain's by its name and place from the root
    public static String toDigitBoneName(String digitName, int joint, int jointCount, String side) {
        return jointCount == 1
                ? digitName + side
                : digitName + EditorSetting.CHARACTER_RIG_DIGIT_SEPARATOR + (joint + 1) + side;
    }

    public static String toMirrorBoneName(String boneName) {

        if (boneName.endsWith(EditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT))
            return boneName.substring(0, boneName.length() - EditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT.length())
                    + EditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT;

        if (boneName.endsWith(EditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT))
            return boneName.substring(0, boneName.length() - EditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT.length())
                    + EditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT;

        return boneName;
    }

    // Shapes \\

    // Adds a shape centred on a point, weighted wholly to one bone; returns the index of its first vertex
    public static int addShape(
            RiggedMeshStruct mesh,
            CharacterEditorShape shape,
            Vector3 center,
            float size,
            int boneIndex,
            int textureIndex) {

        int firstVertex = mesh.getVertexCount();
        float half = size * 0.5f;

        switch (shape) {
            case PLANE -> addPlane(mesh, center, half, boneIndex, textureIndex);
            case BOX -> addBox(mesh, center, half, boneIndex, textureIndex);
            case CYLINDER -> addCylinder(mesh, center, half, boneIndex, textureIndex);
            case SPHERE -> addSphere(mesh, center, half, boneIndex, textureIndex);
        }

        return firstVertex;
    }

    private static void addPlane(RiggedMeshStruct mesh, Vector3 center, float half, int boneIndex, int textureIndex) {

        int v0 = addShapeVertex(mesh, center, -half, -half, 0f, boneIndex);
        int v1 = addShapeVertex(mesh, center, half, -half, 0f, boneIndex);
        int v2 = addShapeVertex(mesh, center, half, half, 0f, boneIndex);
        int v3 = addShapeVertex(mesh, center, -half, half, 0f, boneIndex);

        mesh.addFace(v0, v1, v2, v3, textureIndex);
    }

    private static void addBox(RiggedMeshStruct mesh, Vector3 center, float half, int boneIndex, int textureIndex) {

        int v0 = addShapeVertex(mesh, center, -half, -half, -half, boneIndex);
        int v1 = addShapeVertex(mesh, center, half, -half, -half, boneIndex);
        int v2 = addShapeVertex(mesh, center, half, half, -half, boneIndex);
        int v3 = addShapeVertex(mesh, center, -half, half, -half, boneIndex);
        int v4 = addShapeVertex(mesh, center, -half, -half, half, boneIndex);
        int v5 = addShapeVertex(mesh, center, half, -half, half, boneIndex);
        int v6 = addShapeVertex(mesh, center, half, half, half, boneIndex);
        int v7 = addShapeVertex(mesh, center, -half, half, half, boneIndex);

        mesh.addFace(v4, v5, v6, v7, textureIndex);
        mesh.addFace(v1, v0, v3, v2, textureIndex);
        mesh.addFace(v5, v1, v2, v6, textureIndex);
        mesh.addFace(v0, v4, v7, v3, textureIndex);
        mesh.addFace(v7, v6, v2, v3, textureIndex);
        mesh.addFace(v0, v1, v5, v4, textureIndex);
    }

    // A cylinder standing along y, its caps closed by quads fanned from their centres
    private static void addCylinder(
            RiggedMeshStruct mesh,
            Vector3 center,
            float half,
            int boneIndex,
            int textureIndex) {

        int segments = EditorSetting.CHARACTER_MESH_SHAPE_SEGMENTS;
        int bottomCenter = addShapeVertex(mesh, center, 0f, -half, 0f, boneIndex);
        int topCenter = addShapeVertex(mesh, center, 0f, half, 0f, boneIndex);
        int firstRing = mesh.getVertexCount();

        for (int i = 0; i < segments; i++) {

            double angle = Math.PI * 2.0 * i / segments;
            float x = (float) Math.cos(angle) * half;
            float z = (float) Math.sin(angle) * half;

            addShapeVertex(mesh, center, x, -half, z, boneIndex);
            addShapeVertex(mesh, center, x, half, z, boneIndex);
        }

        for (int i = 0; i < segments; i++) {

            int bottom = firstRing + i * 2;
            int nextBottom = firstRing + (i + 1) % segments * 2;

            mesh.addFace(bottom, bottom + 1, nextBottom + 1, nextBottom, textureIndex);
        }

        for (int i = 0; i < segments; i += 2) {

            int a = firstRing + i * 2;
            int b = firstRing + (i + 1) % segments * 2;
            int c = firstRing + (i + 2) % segments * 2;

            mesh.addFace(topCenter, c + 1, b + 1, a + 1, textureIndex);
            mesh.addFace(bottomCenter, a, b, c, textureIndex);
        }
    }

    // A sphere of latitude rings, its polar bands closed by quads standing twice on their pole
    private static void addSphere(
            RiggedMeshStruct mesh,
            Vector3 center,
            float half,
            int boneIndex,
            int textureIndex) {

        int segments = EditorSetting.CHARACTER_MESH_SHAPE_SEGMENTS;
        int rings = EditorSetting.CHARACTER_MESH_SHAPE_RINGS;
        int top = addShapeVertex(mesh, center, 0f, half, 0f, boneIndex);
        int bottom = addShapeVertex(mesh, center, 0f, -half, 0f, boneIndex);
        int firstRing = mesh.getVertexCount();

        for (int r = 1; r < rings; r++) {

            double polar = Math.PI * r / rings;
            float y = (float) Math.cos(polar) * half;
            float radius = (float) Math.sin(polar) * half;

            for (int i = 0; i < segments; i++) {

                double angle = Math.PI * 2.0 * i / segments;
                addShapeVertex(mesh, center, (float) Math.cos(angle) * radius, y,
                        (float) Math.sin(angle) * radius, boneIndex);
            }
        }

        int lastRing = firstRing + (rings - 2) * segments;

        for (int i = 0; i < segments; i++) {

            int next = (i + 1) % segments;

            mesh.addFace(top, firstRing + next, firstRing + i, top, textureIndex);
            mesh.addFace(lastRing + i, lastRing + next, bottom, bottom, textureIndex);

            for (int r = 0; r < rings - 2; r++) {

                int upper = firstRing + r * segments;
                int lower = upper + segments;

                mesh.addFace(upper + i, upper + next, lower + next, lower + i, textureIndex);
            }
        }
    }

    private static int addShapeVertex(
            RiggedMeshStruct mesh,
            Vector3 center,
            float x,
            float y,
            float z,
            int boneIndex) {

        int vertexIndex = mesh.addVertex(0f, 0f, 0f);

        setRoundedPosition(mesh, vertexIndex, center.x + x, center.y + y, center.z + z);
        mesh.addInfluence(vertexIndex, boneIndex, 1f);

        return vertexIndex;
    }

    // Faces \\

    // Whether every corner of a face is selected
    public static boolean isFaceSelected(RiggedMeshStruct mesh, int faceIndex, BooleanArrayList selection) {

        for (int c = 0; c < mesh.getFaceCornerCount(faceIndex); c++)
            if (!selection.getBoolean(mesh.getFaceVertex(faceIndex, c)))
                return false;

        return true;
    }
}

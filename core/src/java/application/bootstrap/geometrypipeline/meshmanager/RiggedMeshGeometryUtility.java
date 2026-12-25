package application.bootstrap.geometrypipeline.meshmanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.util.PackedNormalUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class RiggedMeshGeometryUtility extends EngineUtility {

    /*
     * Builds a rigged mesh into the shared, packed vertex data the skinned shader reads. Every quad corner is packed
     * into RIGGED_MESH_VERTEX_INTS words: its position as floats, its UV snapped to its tile as normalised shorts, bone
     * indices as bytes, bone weights as normalised bytes summing to one, a smooth normal in one 10-bit-per-axis word,
     * where its vertex's morph entries start and how many there are, its face's zone with the tile its texture is drawn
     * from, and its vertex's mask channels as normalised bytes. Corners whose words all match become one indexed
     * vertex, so a vertex is stored once however many quads meet at it. The normal is the sum of the face normals
     * meeting at the corner's exact position within the smoothing angle, so a low-poly body shades as one continuous
     * surface (a mesh file that stores its corners' normals hands them in and none are computed, and a vertex whose
     * normal was authored keeps it, turned as far as the surface under it has turned since); authored winding is free
     * to vary, so each face is turned to the corner's own side before it is added and only the line of the result is
     * kept, which the shader turns toward the face it shades. The morph entries — a delta and the morph it belongs to,
     * grouped vertex by vertex — fill the entry list the mesh's morph texture is made from. Texture tiles arrive
     * resolved, RIGGED_MESH_TILE_INTS per palette entry: the tile ID and its size.
     */

    // Build \\

    static void build(
            RiggedMeshStruct riggedMeshStruct,
            int[] textureTiles,
            RiggedMeshScratchStruct riggedMeshScratchStruct,
            int[] storedNormals,
            IntArrayList vertices,
            IntArrayList indices,
            FloatArrayList morphEntries) {

        int faceCount = riggedMeshStruct.getFaceCount();
        int cornerCount = faceCount * RenderSetting.QUAD_VERTEX_COUNT;

        vertices.clear();
        indices.clear();
        vertices.ensureCapacity(cornerCount * GeometrySetting.RIGGED_MESH_VERTEX_INTS);
        indices.ensureCapacity(faceCount * RenderSetting.QUAD_INDEX_COUNT);

        if (storedNormals == null)
            resolveNormals(riggedMeshStruct, riggedMeshScratchStruct);

        resolveMorphEntries(riggedMeshStruct, riggedMeshScratchStruct.vertexMorphStarts, morphEntries);
        clearVertexTable(riggedMeshScratchStruct, cornerCount);

        int[] quad = riggedMeshScratchStruct.quadVertices;

        for (int f = 0; f < faceCount; f++) {

            int corners = riggedMeshStruct.getFaceCornerCount(f);

            for (int c = 0; c < corners; c++) {
                packCorner(riggedMeshStruct, f, c, textureTiles, storedNormals, riggedMeshScratchStruct);
                quad[c] = shareVertex(riggedMeshScratchStruct, vertices);
            }

            int indexCount = corners == RenderSetting.TRIANGLE_VERTEX_COUNT
                    ? RenderSetting.TRIANGLE_VERTEX_COUNT
                    : RenderSetting.QUAD_INDEX_COUNT;

            for (int i = 0; i < indexCount; i++)
                indices.add(quad[GeometrySetting.QUAD_INDEX_CORNERS[i]]);
        }
    }

    static void packNormals(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshScratchStruct riggedMeshScratchStruct,
            int[] normals) {

        resolveNormals(riggedMeshStruct, riggedMeshScratchStruct);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
                normals[f * RenderSetting.QUAD_VERTEX_COUNT + c] = resolveCornerNormal(
                        riggedMeshStruct, f, riggedMeshStruct.getFaceVertex(f, c), riggedMeshScratchStruct);
    }

    static void settleNormals(RiggedMeshStruct riggedMeshStruct, RiggedMeshScratchStruct riggedMeshScratchStruct) {

        if (!riggedMeshStruct.hasNormals())
            return;

        resolveNormals(riggedMeshStruct, riggedMeshScratchStruct);

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            riggedMeshStruct.setNormal(v, riggedMeshScratchStruct.vertexNormals.getInt(v));
    }

    // Packing \\

    private static void packCorner(
            RiggedMeshStruct riggedMeshStruct,
            int faceIndex,
            int corner,
            int[] textureTiles,
            int[] storedNormals,
            RiggedMeshScratchStruct riggedMeshScratchStruct) {

        int[] packed = riggedMeshScratchStruct.corner;
        int vertexIndex = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int tile = riggedMeshStruct.getFaceTexture(faceIndex) * GeometrySetting.RIGGED_MESH_TILE_INTS;
        int morphStart = riggedMeshScratchStruct.vertexMorphStarts.getInt(vertexIndex);
        int u = packUnit(
                snapUV(riggedMeshStruct.getFaceU(faceIndex, corner),
                textureTiles[tile + GeometrySetting.RIGGED_MESH_TILE_SIZE]),
                GeometrySetting.RIGGED_MESH_UV_SCALE);
        int v = packUnit(
                snapUV(riggedMeshStruct.getFaceV(faceIndex, corner),
                textureTiles[tile + GeometrySetting.RIGGED_MESH_TILE_SIZE]),
                GeometrySetting.RIGGED_MESH_UV_SCALE);
        int masks = 0;

        for (int i = 0; i < GeometrySetting.RIGGED_MESH_MASK_FLOATS; i++)
            masks |= packUnit(riggedMeshStruct.getMask(vertexIndex, i), GeometrySetting.RIGGED_MESH_BYTE_SCALE) << (i
                    * Byte.SIZE);

        packed[EngineSetting.AXIS_X] = Float.floatToRawIntBits(riggedMeshStruct.getX(vertexIndex) + 0f);
        packed[EngineSetting.AXIS_Y] = Float.floatToRawIntBits(riggedMeshStruct.getY(vertexIndex) + 0f);
        packed[EngineSetting.AXIS_Z] = Float.floatToRawIntBits(riggedMeshStruct.getZ(vertexIndex) + 0f);
        packed[GeometrySetting.RIGGED_MESH_VERTEX_UV] = u | v << Short.SIZE;
        packed[GeometrySetting.RIGGED_MESH_VERTEX_BONES] = packBones(riggedMeshStruct, vertexIndex);
        packed[GeometrySetting.RIGGED_MESH_VERTEX_WEIGHTS] = packWeights(riggedMeshStruct, vertexIndex);
        packed[GeometrySetting.RIGGED_MESH_VERTEX_NORMAL] = storedNormals != null
                ? storedNormals[faceIndex * RenderSetting.QUAD_VERTEX_COUNT + corner]
                : resolveCornerNormal(riggedMeshStruct, faceIndex, vertexIndex, riggedMeshScratchStruct);
        packed[GeometrySetting.RIGGED_MESH_VERTEX_MORPH_START] = morphStart;
        packed[GeometrySetting.RIGGED_MESH_VERTEX_MORPH_COUNT] =
                riggedMeshScratchStruct.vertexMorphStarts.getInt(vertexIndex + 1) - morphStart;
        packed[GeometrySetting.RIGGED_MESH_VERTEX_ZONE_TILE] = riggedMeshStruct.getFaceZone(faceIndex).ordinal()
                | textureTiles[tile] << Short.SIZE;
        packed[GeometrySetting.RIGGED_MESH_VERTEX_MASKS] = masks;
    }

    private static int packUnit(float value, int scale) {
        return Math.round(Math.max(0f, Math.min(1f, value)) * scale);
    }

    private static int packBones(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        int influenceCount = riggedMeshStruct.getInfluenceCount(vertexIndex);
        int bones = 0;

        for (int i = 0; i < influenceCount; i++)
            bones |= riggedMeshStruct.getInfluenceBone(vertexIndex, i) << (i * Byte.SIZE);

        return bones;
    }

    private static int packWeights(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        int influenceCount = riggedMeshStruct.getInfluenceCount(vertexIndex);
        int weights = 0;
        int sum = 0;
        int heaviest = 0;
        int heaviestWeight = -1;

        for (int i = 0; i < influenceCount; i++) {

            int weight = packUnit(riggedMeshStruct.getInfluenceWeight(vertexIndex, i),
                    GeometrySetting.RIGGED_MESH_BYTE_SCALE);

            if (weight > heaviestWeight) {
                heaviestWeight = weight;
                heaviest = i;
            }

            weights |= weight << (i * Byte.SIZE);
            sum += weight;
        }

        if (influenceCount == 0 || sum == 0)
            return weights;

        int corrected = Math.max(0, Math.min(
                GeometrySetting.RIGGED_MESH_BYTE_SCALE,
                heaviestWeight + GeometrySetting.RIGGED_MESH_BYTE_SCALE - sum));

        return weights & ~(GeometrySetting.RIGGED_MESH_BYTE_SCALE << (heaviest * Byte.SIZE))
                | corrected << (heaviest * Byte.SIZE);
    }

    // Sharing \\

    private static void clearVertexTable(RiggedMeshScratchStruct riggedMeshScratchStruct, int cornerCount) {

        int capacity = HashCommon.nextPowerOfTwo(Math.max(1, cornerCount))
                * GeometrySetting.RIGGED_MESH_VERTEX_TABLE_SPARSITY;

        if (riggedMeshScratchStruct.vertexTable.length < capacity)
            riggedMeshScratchStruct.vertexTable = new int[capacity];

        Arrays.fill(riggedMeshScratchStruct.vertexTable, EngineSetting.INDEX_NOT_FOUND);
    }

    private static int shareVertex(RiggedMeshScratchStruct riggedMeshScratchStruct, IntArrayList vertices) {

        int[] packed = riggedMeshScratchStruct.corner;
        int[] table = riggedMeshScratchStruct.vertexTable;
        int mask = table.length - 1;
        int hash = 0;

        for (int i = 0; i < GeometrySetting.RIGGED_MESH_VERTEX_INTS; i++)
            hash = hash * EngineSetting.HASH_PRIME + packed[i];

        int slot = (hash ^ hash >>> GeometrySetting.RIGGED_MESH_VERTEX_HASH_MIX_SHIFT) & mask;

        while (table[slot] != EngineSetting.INDEX_NOT_FOUND) {

            if (matchesVertex(vertices.elements(), table[slot] * GeometrySetting.RIGGED_MESH_VERTEX_INTS, packed))
                return table[slot];

            slot = (slot + 1) & mask;
        }

        int index = vertices.size() / GeometrySetting.RIGGED_MESH_VERTEX_INTS;

        table[slot] = index;
        vertices.addElements(vertices.size(), packed, 0, GeometrySetting.RIGGED_MESH_VERTEX_INTS);

        return index;
    }

    private static boolean matchesVertex(int[] vertices, int base, int[] packed) {

        for (int i = 0; i < GeometrySetting.RIGGED_MESH_VERTEX_INTS; i++)
            if (vertices[base + i] != packed[i])
                return false;

        return true;
    }

    // Morphs \\

    private static void resolveMorphEntries(
            RiggedMeshStruct riggedMeshStruct,
            IntArrayList starts,
            FloatArrayList morphEntries) {

        int vertexCount = riggedMeshStruct.getVertexCount();
        int morphCount = riggedMeshStruct.getMorphCount();

        starts.clear();
        starts.size(vertexCount + 1);

        for (int m = 0; m < morphCount; m++)
            for (int e = 0; e < riggedMeshStruct.getMorphEntryCount(m); e++)
                if (movesVertex(riggedMeshStruct, m, e)) {
                    int vertexIndex = riggedMeshStruct.getMorphVertex(m, e);

                    starts.set(vertexIndex + 1, starts.getInt(vertexIndex + 1) + 1);
                }

        for (int v = 0; v < vertexCount; v++)
            starts.set(v + 1, starts.getInt(v + 1) + starts.getInt(v));

        morphEntries.clear();
        morphEntries.size(starts.getInt(vertexCount) * GeometrySetting.RIGGED_MESH_MORPH_ENTRY_FLOATS);

        float[] entries = morphEntries.elements();

        for (int m = 0; m < morphCount; m++)
            for (int e = 0; e < riggedMeshStruct.getMorphEntryCount(m); e++) {

                if (!movesVertex(riggedMeshStruct, m, e))
                    continue;

                int vertexIndex = riggedMeshStruct.getMorphVertex(m, e);
                int slot = starts.getInt(vertexIndex);
                int base = slot * GeometrySetting.RIGGED_MESH_MORPH_ENTRY_FLOATS;

                entries[base + EngineSetting.AXIS_X] = riggedMeshStruct.getMorphDelta(m, e, EngineSetting.AXIS_X);
                entries[base + EngineSetting.AXIS_Y] = riggedMeshStruct.getMorphDelta(m, e, EngineSetting.AXIS_Y);
                entries[base + EngineSetting.AXIS_Z] = riggedMeshStruct.getMorphDelta(m, e, EngineSetting.AXIS_Z);
                entries[base + GeometrySetting.RIGGED_MESH_MORPH_ENTRY_INDEX] = m;
                starts.set(vertexIndex, slot + 1);
            }

        for (int v = vertexCount; v > 0; v--)
            starts.set(v, starts.getInt(v - 1));

        starts.set(0, 0);
    }

    private static boolean movesVertex(RiggedMeshStruct riggedMeshStruct, int morphIndex, int entry) {

        float epsilon = GeometrySetting.RIGGED_MESH_MORPH_DELTA_EPSILON;

        return Math.abs(riggedMeshStruct.getMorphDelta(morphIndex, entry, EngineSetting.AXIS_X)) > epsilon
                || Math.abs(riggedMeshStruct.getMorphDelta(morphIndex, entry, EngineSetting.AXIS_Y)) > epsilon
                || Math.abs(riggedMeshStruct.getMorphDelta(morphIndex, entry, EngineSetting.AXIS_Z)) > epsilon;
    }

    // Normals \\

    private static void resolveNormals(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshScratchStruct riggedMeshScratchStruct) {

        resolveFaceNormals(riggedMeshStruct, riggedMeshScratchStruct.faceNormals);
        resolvePositionGroups(riggedMeshStruct, riggedMeshScratchStruct);

        if (riggedMeshStruct.hasNormals())
            resolveAuthoredNormals(riggedMeshStruct, riggedMeshScratchStruct);
    }

    private static void resolveAuthoredNormals(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshScratchStruct riggedMeshScratchStruct) {

        IntArrayList vertexNormals = riggedMeshScratchStruct.vertexNormals;

        vertexNormals.clear();

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {

            int normal = riggedMeshStruct.getNormal(v);

            if (normal != 0) {

                int surface = packSurfaceNormal(
                        riggedMeshScratchStruct.vertexGroups.getInt(v), riggedMeshScratchStruct);

                if (riggedMeshStruct.getNormalSurface(v) == 0)
                    riggedMeshStruct.setNormalSurface(v, surface);

                normal = PackedNormalUtility.turn(normal, riggedMeshStruct.getNormalSurface(v), surface);
            }

            vertexNormals.add(normal);
        }
    }

    private static int packSurfaceNormal(int group, RiggedMeshScratchStruct riggedMeshScratchStruct) {

        float[] faceNormals = riggedMeshScratchStruct.faceNormals.elements();
        int start = riggedMeshScratchStruct.groupStarts.getInt(group);
        int end = riggedMeshScratchStruct.groupStarts.getInt(group + 1);
        float sumX = 0f;
        float sumY = 0f;
        float sumZ = 0f;

        for (int e = start; e < end; e++) {

            int face = riggedMeshScratchStruct.groupFaces.getInt(e) * GeometrySetting.SKINNED_NORMAL_FLOATS;
            float x = faceNormals[face];
            float y = faceNormals[face + EngineSetting.AXIS_Y];
            float z = faceNormals[face + EngineSetting.AXIS_Z];
            float side = sumX * x + sumY * y + sumZ * z < 0f ? -1f : 1f;

            sumX += x * side;
            sumY += y * side;
            sumZ += z * side;
        }

        return PackedNormalUtility.pack(sumX, sumY, sumZ);
    }

    private static int resolveCornerNormal(
            RiggedMeshStruct riggedMeshStruct,
            int faceIndex,
            int vertexIndex,
            RiggedMeshScratchStruct riggedMeshScratchStruct) {

        if (riggedMeshStruct.getNormal(vertexIndex) != 0)
            return riggedMeshScratchStruct.vertexNormals.getInt(vertexIndex);

        return packSmoothNormal(
                faceIndex, riggedMeshScratchStruct.vertexGroups.getInt(vertexIndex), riggedMeshScratchStruct);
    }

    private static void resolveFaceNormals(RiggedMeshStruct riggedMeshStruct, FloatArrayList faceNormals) {

        faceNormals.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            int c0 = riggedMeshStruct.getFaceVertex(f, 0);
            int c1 = riggedMeshStruct.getFaceVertex(f, 1);
            int c2 = riggedMeshStruct.getFaceVertex(f, GeometrySetting.QUAD_CORNER_THIRD);
            int c3 = riggedMeshStruct.getFaceVertex(f, GeometrySetting.QUAD_CORNER_FOURTH);

            float ax = riggedMeshStruct.getX(c2) - riggedMeshStruct.getX(c0);
            float ay = riggedMeshStruct.getY(c2) - riggedMeshStruct.getY(c0);
            float az = riggedMeshStruct.getZ(c2) - riggedMeshStruct.getZ(c0);
            float bx = riggedMeshStruct.getX(c3) - riggedMeshStruct.getX(c1);
            float by = riggedMeshStruct.getY(c3) - riggedMeshStruct.getY(c1);
            float bz = riggedMeshStruct.getZ(c3) - riggedMeshStruct.getZ(c1);

            faceNormals.add(ay * bz - az * by);
            faceNormals.add(az * bx - ax * bz);
            faceNormals.add(ax * by - ay * bx);
        }
    }

    private static int packSmoothNormal(int faceIndex, int group, RiggedMeshScratchStruct riggedMeshScratchStruct) {

        float[] faceNormals = riggedMeshScratchStruct.faceNormals.elements();
        int self = faceIndex * GeometrySetting.SKINNED_NORMAL_FLOATS;
        int end = riggedMeshScratchStruct.groupStarts.getInt(group + 1);
        float sumX = 0f;
        float sumY = 0f;
        float sumZ = 0f;

        for (int e = riggedMeshScratchStruct.groupStarts.getInt(group); e < end; e++) {

            int other = riggedMeshScratchStruct.groupFaces.getInt(e) * GeometrySetting.SKINNED_NORMAL_FLOATS;
            float alignment = resolveAlignment(faceNormals, self, other);

            if (Math.abs(alignment) < GeometrySetting.SKINNED_NORMAL_SMOOTH_COSINE)
                continue;

            float side = Math.signum(alignment);

            sumX += faceNormals[other] * side;
            sumY += faceNormals[other + EngineSetting.AXIS_Y] * side;
            sumZ += faceNormals[other + EngineSetting.AXIS_Z] * side;
        }

        if (sumX == 0f && sumY == 0f && sumZ == 0f) {
            sumX = faceNormals[self];
            sumY = faceNormals[self + EngineSetting.AXIS_Y];
            sumZ = faceNormals[self + EngineSetting.AXIS_Z];
        }

        return PackedNormalUtility.pack(sumX, sumY, sumZ);
    }

    private static float resolveAlignment(float[] faceNormals, int a, int b) {

        float ax = faceNormals[a];
        float ay = faceNormals[a + EngineSetting.AXIS_Y];
        float az = faceNormals[a + EngineSetting.AXIS_Z];
        float bx = faceNormals[b];
        float by = faceNormals[b + EngineSetting.AXIS_Y];
        float bz = faceNormals[b + EngineSetting.AXIS_Z];
        float lengths = (float) Math.sqrt((ax * ax + ay * ay + az * az) * (bx * bx + by * by + bz * bz));

        if (lengths <= 0f)
            return 0f;

        return (ax * bx + ay * by + az * bz) / lengths;
    }

    // Position Groups \\

    private static void resolvePositionGroups(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshScratchStruct riggedMeshScratchStruct) {

        int vertexCount = riggedMeshStruct.getVertexCount();
        int groupCount = 0;

        riggedMeshScratchStruct.position2Group.clear();
        riggedMeshScratchStruct.vertexGroups.clear();

        while (riggedMeshScratchStruct.positionKeys.size() < vertexCount)
            riggedMeshScratchStruct.positionKeys.add(new Vector3());

        for (int v = 0; v < vertexCount; v++) {

            Vector3 key = riggedMeshScratchStruct.positionKeys.get(v).set(
                    riggedMeshStruct.getX(v) + 0f,
                    riggedMeshStruct.getY(v) + 0f,
                    riggedMeshStruct.getZ(v) + 0f);
            int group = riggedMeshScratchStruct.position2Group.getInt(key);

            if (group == EngineSetting.INDEX_NOT_FOUND) {
                group = groupCount++;
                riggedMeshScratchStruct.position2Group.put(key, group);
            }

            riggedMeshScratchStruct.vertexGroups.add(group);
        }

        layOutGroupCorners(riggedMeshStruct, riggedMeshScratchStruct, groupCount);
    }

    private static void layOutGroupCorners(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshScratchStruct riggedMeshScratchStruct,
            int groupCount) {

        IntArrayList starts = riggedMeshScratchStruct.groupStarts;
        IntArrayList cursors = riggedMeshScratchStruct.groupCursors;
        int faceCount = riggedMeshStruct.getFaceCount();

        starts.clear();
        starts.size(groupCount + 1);

        int cornerTotal = 0;

        for (int f = 0; f < faceCount; f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int group = riggedMeshScratchStruct.vertexGroups.getInt(riggedMeshStruct.getFaceVertex(f, c));

                starts.set(group + 1, starts.getInt(group + 1) + 1);
                cornerTotal++;
            }

        for (int g = 0; g < groupCount; g++)
            starts.set(g + 1, starts.getInt(g + 1) + starts.getInt(g));

        cursors.clear();
        cursors.addElements(0, starts.elements(), 0, groupCount);
        riggedMeshScratchStruct.groupFaces.size(cornerTotal);

        for (int f = 0; f < faceCount; f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int group = riggedMeshScratchStruct.vertexGroups.getInt(riggedMeshStruct.getFaceVertex(f, c));
                int slot = cursors.getInt(group);

                riggedMeshScratchStruct.groupFaces.set(slot, f);
                cursors.set(group, slot + 1);
            }
    }

    // Utility \\

    private static float snapUV(float local, int tilePixelSize) {

        int pixel = Math.round(local * tilePixelSize);
        float inset = GeometrySetting.MESH_UV_EDGE_INSET_TEXELS / tilePixelSize;

        return Math.clamp(pixel / (float) tilePixelSize, inset, 1f - inset);
    }
}

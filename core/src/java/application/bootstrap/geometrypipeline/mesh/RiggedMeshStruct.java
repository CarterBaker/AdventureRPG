package application.bootstrap.geometrypipeline.mesh;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.renderpipeline.RenderSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RiggedMeshStruct extends StructPackage {

    /*
     * An editable rigged mesh of quads and triangles, as a modelling tool
     * holds one, the one form every character mesh is parsed into, built from
     * and written back out of. A vertex is a position with up to
     * MAX_BONE_INFLUENCES weighted bones, shared by every face corner
     * standing on it with the same influences; a face is three or four
     * vertices in winding order (its corner count; a triangle's fourth slot
     * repeats its third and is never read as a corner), a texture from the
     * mesh's palette and, when authored,
     * its own corner UVs, which of its corners are pinned for unwrapping,
     * the zone it is made of and the body part it belongs to, an index into
     * the mesh's stamps. A mesh whose normals were authored by hand holds
     * one packed normal a vertex, with the surface normal it was authored
     * over so it turns with the skin when a tool moves it. Edges marked as seams, each a pair of
     * vertices, cut the surface into UV islands. Each vertex also carries
     * its mask channels, and named morph targets move vertices by sparse
     * deltas, so one mesh holds every face shape and expression a character
     * slides between. MeshBuilder builds the game's meshes from it and the
     * character editor changes it in place.
     */

    // Rig
    private final RigHandle rigHandle;

    // Textures
    private final ObjectArrayList<String> textureNames;

    // Influence
    private final FloatArrayList positions;
    private final IntArrayList influenceBones;
    private final FloatArrayList influenceWeights;
    private final FloatArrayList masks;

    // Normals
    private final IntArrayList normals;
    private final IntArrayList normalSurfaces;

    // Face
    private final IntArrayList faceVertices;
    private final IntArrayList faceCorners;
    private final IntArrayList faceTextures;
    private final FloatArrayList faceUVs;
    private final BooleanArrayList faceAuthoredUVs;
    private final IntArrayList faceUVPins;
    private final IntArrayList faceZones;
    private final IntArrayList faceStamps;

    // Stamps
    private final ObjectArrayList<MeshStampStruct> meshStampStructs;

    // Seams
    private final LongOpenHashSet seams;

    // Morph
    private final ObjectArrayList<String> morphNames;
    private final ObjectArrayList<IntArrayList> morphVertices;
    private final ObjectArrayList<FloatArrayList> morphDeltas;

    // Constructor \\

    public RiggedMeshStruct(RigHandle rigHandle) {

        // Rig
        this.rigHandle = rigHandle;

        // Textures
        this.textureNames = new ObjectArrayList<>();

        // Vertices
        this.positions = new FloatArrayList();
        this.influenceBones = new IntArrayList();
        this.influenceWeights = new FloatArrayList();
        this.masks = new FloatArrayList();

        // Normals
        this.normals = new IntArrayList();
        this.normalSurfaces = new IntArrayList();

        // Faces
        this.faceVertices = new IntArrayList();
        this.faceCorners = new IntArrayList();
        this.faceTextures = new IntArrayList();
        this.faceUVs = new FloatArrayList();
        this.faceAuthoredUVs = new BooleanArrayList();
        this.faceUVPins = new IntArrayList();
        this.faceZones = new IntArrayList();
        this.faceStamps = new IntArrayList();

        // Stamps
        this.meshStampStructs = new ObjectArrayList<>();

        // Seams
        this.seams = new LongOpenHashSet();

        // Morphs
        this.morphNames = new ObjectArrayList<>();
        this.morphVertices = new ObjectArrayList<>();
        this.morphDeltas = new ObjectArrayList<>();
    }

    public RiggedMeshStruct(RiggedMeshStruct sourceRiggedMeshStruct) {

        this(sourceRiggedMeshStruct.rigHandle);
        set(sourceRiggedMeshStruct);
    }

    // Copy \\

    public void set(RiggedMeshStruct sourceRiggedMeshStruct) {

        if (sourceRiggedMeshStruct.rigHandle != rigHandle)
            throwException("A rigged mesh can only take the content of a mesh on the same rig.");

        textureNames.clear();
        textureNames.addAll(sourceRiggedMeshStruct.textureNames);
        positions.clear();
        positions.addAll(sourceRiggedMeshStruct.positions);
        influenceBones.clear();
        influenceBones.addAll(sourceRiggedMeshStruct.influenceBones);
        influenceWeights.clear();
        influenceWeights.addAll(sourceRiggedMeshStruct.influenceWeights);
        masks.clear();
        masks.addAll(sourceRiggedMeshStruct.masks);
        normals.clear();
        normals.addAll(sourceRiggedMeshStruct.normals);
        normalSurfaces.clear();
        normalSurfaces.addAll(sourceRiggedMeshStruct.normalSurfaces);
        faceVertices.clear();
        faceVertices.addAll(sourceRiggedMeshStruct.faceVertices);
        faceCorners.clear();
        faceCorners.addAll(sourceRiggedMeshStruct.faceCorners);
        faceTextures.clear();
        faceTextures.addAll(sourceRiggedMeshStruct.faceTextures);
        faceUVs.clear();
        faceUVs.addAll(sourceRiggedMeshStruct.faceUVs);
        faceAuthoredUVs.clear();
        faceAuthoredUVs.addAll(sourceRiggedMeshStruct.faceAuthoredUVs);
        faceUVPins.clear();
        faceUVPins.addAll(sourceRiggedMeshStruct.faceUVPins);
        faceZones.clear();
        faceZones.addAll(sourceRiggedMeshStruct.faceZones);
        faceStamps.clear();
        faceStamps.addAll(sourceRiggedMeshStruct.faceStamps);
        meshStampStructs.clear();
        meshStampStructs.addAll(sourceRiggedMeshStruct.meshStampStructs);
        seams.clear();
        seams.addAll(sourceRiggedMeshStruct.seams);
        setMorphs(sourceRiggedMeshStruct);
    }

    private void setMorphs(RiggedMeshStruct sourceRiggedMeshStruct) {

        morphNames.clear();
        morphNames.addAll(sourceRiggedMeshStruct.morphNames);

        while (morphVertices.size() < morphNames.size()) {
            morphVertices.add(new IntArrayList());
            morphDeltas.add(new FloatArrayList());
        }

        morphVertices.size(morphNames.size());
        morphDeltas.size(morphNames.size());

        for (int m = 0; m < morphNames.size(); m++) {
            morphVertices.get(m).clear();
            morphVertices.get(m).addAll(sourceRiggedMeshStruct.morphVertices.get(m));
            morphDeltas.get(m).clear();
            morphDeltas.get(m).addAll(sourceRiggedMeshStruct.morphDeltas.get(m));
        }
    }

    // Textures \\

    public int resolveTexture(String textureName) {

        int textureIndex = textureNames.indexOf(textureName);

        if (textureIndex != EngineSetting.INDEX_NOT_FOUND)
            return textureIndex;

        textureNames.add(textureName);

        return textureNames.size() - 1;
    }

    public int getTextureCount() {
        return textureNames.size();
    }

    public String getTextureName(int textureIndex) {
        return textureNames.get(textureIndex);
    }

    // Vertices \\

    public int addVertex(float x, float y, float z) {

        positions.add(x);
        positions.add(y);
        positions.add(z);

        for (int i = 0; i < GeometrySetting.MAX_BONE_INFLUENCES; i++) {
            influenceBones.add(EngineSetting.INDEX_NOT_FOUND);
            influenceWeights.add(0f);
        }

        for (int i = 0; i < GeometrySetting.RIGGED_MESH_MASK_FLOATS; i++)
            masks.add(0f);

        sizeNormals();

        return getVertexCount() - 1;
    }

    public int duplicateVertex(int vertexIndex) {

        int copy = addVertex(getX(vertexIndex), getY(vertexIndex), getZ(vertexIndex));

        copyInfluences(vertexIndex, copy);
        copyMasks(vertexIndex, copy);
        copyNormal(vertexIndex, copy);

        return copy;
    }

    public void setPosition(int vertexIndex, float x, float y, float z) {

        int base = vertexIndex * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

        positions.set(base + EngineSetting.AXIS_X, x);
        positions.set(base + EngineSetting.AXIS_Y, y);
        positions.set(base + EngineSetting.AXIS_Z, z);
    }

    public int getVertexCount() {
        return positions.size() / GeometrySetting.RIGGED_MESH_POSITION_FLOATS;
    }

    public float getX(int vertexIndex) {
        return positions.getFloat(vertexIndex * GeometrySetting.RIGGED_MESH_POSITION_FLOATS + EngineSetting.AXIS_X);
    }

    public float getY(int vertexIndex) {
        return positions.getFloat(vertexIndex * GeometrySetting.RIGGED_MESH_POSITION_FLOATS + EngineSetting.AXIS_Y);
    }

    public float getZ(int vertexIndex) {
        return positions.getFloat(vertexIndex * GeometrySetting.RIGGED_MESH_POSITION_FLOATS + EngineSetting.AXIS_Z);
    }

    public float getAxis(int vertexIndex, int axis) {
        return positions.getFloat(vertexIndex * GeometrySetting.RIGGED_MESH_POSITION_FLOATS + axis);
    }

    public void removeVertices(BooleanArrayList removed, IntArrayList remap) {

        int vertexCount = getVertexCount();
        int kept = 0;

        remap.clear();

        for (int i = 0; i < vertexCount; i++) {

            if (removed.getBoolean(i)) {
                remap.add(EngineSetting.INDEX_NOT_FOUND);
                continue;
            }

            if (kept != i)
                moveVertex(i, kept);

            remap.add(kept++);
        }

        positions.size(kept * GeometrySetting.RIGGED_MESH_POSITION_FLOATS);
        influenceBones.size(kept * GeometrySetting.MAX_BONE_INFLUENCES);
        influenceWeights.size(kept * GeometrySetting.MAX_BONE_INFLUENCES);
        masks.size(kept * GeometrySetting.RIGGED_MESH_MASK_FLOATS);
        sizeNormals();
        remapMorphs(remap);

        for (int i = 0; i < faceVertices.size(); i++) {

            int vertexIndex = remap.getInt(faceVertices.getInt(i));

            if (vertexIndex == EngineSetting.INDEX_NOT_FOUND)
                throwException("A rigged mesh vertex cannot be removed while a face still uses it.");

            faceVertices.set(i, vertexIndex);
        }

        remapSeams(remap);
    }

    public void removeLastVertex() {

        int vertexCount = getVertexCount() - 1;

        positions.size(vertexCount * GeometrySetting.RIGGED_MESH_POSITION_FLOATS);
        influenceBones.size(vertexCount * GeometrySetting.MAX_BONE_INFLUENCES);
        influenceWeights.size(vertexCount * GeometrySetting.MAX_BONE_INFLUENCES);
        masks.size(vertexCount * GeometrySetting.RIGGED_MESH_MASK_FLOATS);
        sizeNormals();
    }

    private void moveVertex(int from, int to) {

        setPosition(to, getX(from), getY(from), getZ(from));
        copyInfluences(from, to);
        copyMasks(from, to);
        copyNormal(from, to);
    }

    public float getMask(int vertexIndex, int channel) {
        return masks.getFloat(vertexIndex * GeometrySetting.RIGGED_MESH_MASK_FLOATS + channel);
    }

    public void setMask(int vertexIndex, int channel, float value) {
        masks.set(vertexIndex * GeometrySetting.RIGGED_MESH_MASK_FLOATS + channel, value);
    }

    public void copyMasks(int fromVertex, int toVertex) {

        int from = fromVertex * GeometrySetting.RIGGED_MESH_MASK_FLOATS;
        int to = toVertex * GeometrySetting.RIGGED_MESH_MASK_FLOATS;

        for (int i = 0; i < GeometrySetting.RIGGED_MESH_MASK_FLOATS; i++)
            masks.set(to + i, masks.getFloat(from + i));
    }

    public int resolveMorph(String morphName) {

        int morphIndex = getMorphIndex(morphName);

        if (morphIndex != EngineSetting.INDEX_NOT_FOUND)
            return morphIndex;

        morphNames.add(morphName);
        morphVertices.add(new IntArrayList());
        morphDeltas.add(new FloatArrayList());

        return morphNames.size() - 1;
    }

    public int getMorphIndex(String morphName) {
        return morphNames.indexOf(morphName);
    }

    public int getMorphCount() {
        return morphNames.size();
    }

    public String getMorphName(int morphIndex) {
        return morphNames.get(morphIndex);
    }

    public int getMorphEntryCount(int morphIndex) {
        return morphVertices.get(morphIndex).size();
    }

    public int getMorphVertex(int morphIndex, int entry) {
        return morphVertices.get(morphIndex).getInt(entry);
    }

    public float getMorphDelta(int morphIndex, int entry, int axis) {
        return morphDeltas.get(morphIndex).getFloat(entry * GeometrySetting.RIGGED_MESH_POSITION_FLOATS + axis);
    }

    public int findMorphEntry(int morphIndex, int vertexIndex) {
        return morphVertices.get(morphIndex).indexOf(vertexIndex);
    }

    public void setMorphDelta(int morphIndex, int vertexIndex, float dx, float dy, float dz) {

        int entry = findMorphEntry(morphIndex, vertexIndex);

        if (entry == EngineSetting.INDEX_NOT_FOUND)
            addMorphDelta(morphIndex, vertexIndex, dx, dy, dz);
        else
            setMorphEntryDelta(morphIndex, entry, dx, dy, dz);
    }

    public void addMorphDelta(int morphIndex, int vertexIndex, float dx, float dy, float dz) {

        FloatArrayList deltas = morphDeltas.get(morphIndex);

        morphVertices.get(morphIndex).add(vertexIndex);
        deltas.add(dx);
        deltas.add(dy);
        deltas.add(dz);
    }

    public void setMorphEntryDelta(int morphIndex, int entry, float dx, float dy, float dz) {

        FloatArrayList deltas = morphDeltas.get(morphIndex);
        int base = entry * GeometrySetting.RIGGED_MESH_POSITION_FLOATS;

        deltas.set(base + EngineSetting.AXIS_X, dx);
        deltas.set(base + EngineSetting.AXIS_Y, dy);
        deltas.set(base + EngineSetting.AXIS_Z, dz);
    }

    public void clearMorph(int morphIndex) {

        morphVertices.get(morphIndex).clear();
        morphDeltas.get(morphIndex).clear();
    }

    private void remapMorphs(IntArrayList remap) {
        for (int m = 0; m < morphNames.size(); m++) {

            IntArrayList vertices = morphVertices.get(m);
            FloatArrayList deltas = morphDeltas.get(m);
            int kept = 0;

            for (int e = 0; e < vertices.size(); e++) {

                int vertexIndex = remap.getInt(vertices.getInt(e));

                if (vertexIndex == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                vertices.set(kept, vertexIndex);

                for (int a = 0; a < GeometrySetting.RIGGED_MESH_POSITION_FLOATS; a++)
                    deltas.set(kept * GeometrySetting.RIGGED_MESH_POSITION_FLOATS + a,
                            deltas.getFloat(e * GeometrySetting.RIGGED_MESH_POSITION_FLOATS + a));

                kept++;
            }

            vertices.size(kept);
            deltas.size(kept * GeometrySetting.RIGGED_MESH_POSITION_FLOATS);
        }
    }

    // Normals \\

    public boolean hasNormals() {
        return !normals.isEmpty();
    }

    public int getNormal(int vertexIndex) {
        return normals.isEmpty() ? 0 : normals.getInt(vertexIndex);
    }

    public int getNormalSurface(int vertexIndex) {
        return normalSurfaces.getInt(vertexIndex);
    }

    public void setNormal(int vertexIndex, int packedNormal) {

        if (normals.isEmpty() && packedNormal == 0)
            return;

        normals.size(getVertexCount());
        normalSurfaces.size(getVertexCount());
        normals.set(vertexIndex, packedNormal);
        normalSurfaces.set(vertexIndex, 0);
    }

    public void setNormalSurface(int vertexIndex, int packedSurface) {
        normalSurfaces.set(vertexIndex, packedSurface);
    }

    public void clearNormalSurfaces() {
        for (int v = 0; v < normalSurfaces.size(); v++)
            normalSurfaces.set(v, 0);
    }

    private void copyNormal(int fromVertex, int toVertex) {

        if (normals.isEmpty())
            return;

        normals.set(toVertex, normals.getInt(fromVertex));
        normalSurfaces.set(toVertex, normalSurfaces.getInt(fromVertex));
    }

    private void sizeNormals() {

        if (normals.isEmpty())
            return;

        normals.size(getVertexCount());
        normalSurfaces.size(getVertexCount());
    }

    // Influences \\

    public int getInfluenceCount(int vertexIndex) {

        int base = vertexIndex * GeometrySetting.MAX_BONE_INFLUENCES;
        int count = 0;

        while (count < GeometrySetting.MAX_BONE_INFLUENCES
                && influenceBones.getInt(base + count) != EngineSetting.INDEX_NOT_FOUND)
            count++;

        return count;
    }

    public int getInfluenceBone(int vertexIndex, int influence) {
        return influenceBones.getInt(vertexIndex * GeometrySetting.MAX_BONE_INFLUENCES + influence);
    }

    public float getInfluenceWeight(int vertexIndex, int influence) {
        return influenceWeights.getFloat(vertexIndex * GeometrySetting.MAX_BONE_INFLUENCES + influence);
    }

    public int findInfluence(int vertexIndex, int boneIndex) {

        int count = getInfluenceCount(vertexIndex);

        for (int i = 0; i < count; i++)
            if (getInfluenceBone(vertexIndex, i) == boneIndex)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public float getBoneWeight(int vertexIndex, int boneIndex) {

        int influence = findInfluence(vertexIndex, boneIndex);

        return influence == EngineSetting.INDEX_NOT_FOUND ? 0f : getInfluenceWeight(vertexIndex, influence);
    }

    public void addInfluence(int vertexIndex, int boneIndex, float weight) {

        int count = getInfluenceCount(vertexIndex);

        if (count == GeometrySetting.MAX_BONE_INFLUENCES)
            throwException("A rigged mesh vertex holds at most " + GeometrySetting.MAX_BONE_INFLUENCES
                    + " bone influences.");

        int slot = vertexIndex * GeometrySetting.MAX_BONE_INFLUENCES + count;

        influenceBones.set(slot, boneIndex);
        influenceWeights.set(slot, weight);
    }

    public void setInfluenceWeight(int vertexIndex, int influence, float weight) {
        influenceWeights.set(vertexIndex * GeometrySetting.MAX_BONE_INFLUENCES + influence, weight);
    }

    public void clearInfluences(int vertexIndex) {

        int base = vertexIndex * GeometrySetting.MAX_BONE_INFLUENCES;

        for (int i = 0; i < GeometrySetting.MAX_BONE_INFLUENCES; i++) {
            influenceBones.set(base + i, EngineSetting.INDEX_NOT_FOUND);
            influenceWeights.set(base + i, 0f);
        }
    }

    public void copyInfluences(int fromVertex, int toVertex) {

        int from = fromVertex * GeometrySetting.MAX_BONE_INFLUENCES;
        int to = toVertex * GeometrySetting.MAX_BONE_INFLUENCES;

        for (int i = 0; i < GeometrySetting.MAX_BONE_INFLUENCES; i++) {
            influenceBones.set(to + i, influenceBones.getInt(from + i));
            influenceWeights.set(to + i, influenceWeights.getFloat(from + i));
        }
    }

    // Faces \\

    public int addFace(int v0, int v1, int v2, int v3, int textureIndex) {
        return addFace(v0, v1, v2, v3, RenderSetting.QUAD_VERTEX_COUNT, textureIndex);
    }

    public int addTriangle(int v0, int v1, int v2, int textureIndex) {
        return addFace(v0, v1, v2, v2, RenderSetting.TRIANGLE_VERTEX_COUNT, textureIndex);
    }

    private int addFace(int v0, int v1, int v2, int v3, int corners, int textureIndex) {

        faceVertices.add(v0);
        faceVertices.add(v1);
        faceVertices.add(v2);
        faceVertices.add(v3);
        faceCorners.add(corners);
        faceTextures.add(textureIndex);
        faceUVs.addElements(faceUVs.size(), GeometrySetting.MESH_QUAD_DEFAULT_UVS);
        faceAuthoredUVs.add(false);
        faceUVPins.add(0);
        faceZones.add(MeshZone.SKIN.ordinal());
        faceStamps.add(EngineSetting.INDEX_NOT_FOUND);

        return getFaceCount() - 1;
    }

    public int duplicateFace(int faceIndex) {

        int copy = addFace(
                getFaceVertex(faceIndex, 0),
                getFaceVertex(faceIndex, 1),
                getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD),
                getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH),
                getFaceCornerCount(faceIndex),
                getFaceTexture(faceIndex));

        copyFaceUVs(faceIndex, copy);
        copyFaceKind(faceIndex, copy);

        return copy;
    }

    public int getFaceCount() {
        return faceTextures.size();
    }

    public int getFaceCornerCount(int faceIndex) {
        return faceCorners.getInt(faceIndex);
    }

    public boolean isTriangle(int faceIndex) {
        return faceCorners.getInt(faceIndex) == RenderSetting.TRIANGLE_VERTEX_COUNT;
    }

    public int getNextCorner(int faceIndex, int corner) {
        return (corner + 1) % faceCorners.getInt(faceIndex);
    }

    public void setTriangle(int faceIndex, int cornerA, int cornerB, int cornerC) {

        int a = getFaceVertex(faceIndex, cornerA);
        int b = getFaceVertex(faceIndex, cornerB);
        int c = getFaceVertex(faceIndex, cornerC);
        float ua = getFaceU(faceIndex, cornerA);
        float va = getFaceV(faceIndex, cornerA);
        float ub = getFaceU(faceIndex, cornerB);
        float vb = getFaceV(faceIndex, cornerB);
        float uc = getFaceU(faceIndex, cornerC);
        float vc = getFaceV(faceIndex, cornerC);
        boolean authored = hasAuthoredUVs(faceIndex);
        int pins = toPinBit(faceIndex, cornerA, 0) | toPinBit(faceIndex, cornerB, 1)
                | toPinBit(faceIndex, cornerC, GeometrySetting.QUAD_CORNER_THIRD);

        setFaceVertex(faceIndex, 0, a);
        setFaceVertex(faceIndex, 1, b);
        setFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD, c);
        setFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH, c);
        faceCorners.set(faceIndex, RenderSetting.TRIANGLE_VERTEX_COUNT);
        writeUV(faceIndex, 0, ua, va);
        writeUV(faceIndex, 1, ub, vb);
        writeUV(faceIndex, GeometrySetting.QUAD_CORNER_THIRD, uc, vc);
        writeUV(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH, uc, vc);
        faceAuthoredUVs.set(faceIndex, authored);
        faceUVPins.set(faceIndex, pins);
    }

    public void setFaceCornerCount(int faceIndex, int corners) {

        faceCorners.set(faceIndex, corners);

        if (corners != RenderSetting.TRIANGLE_VERTEX_COUNT)
            return;

        setFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH,
                getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD));
        writeUV(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH, getFaceU(faceIndex, GeometrySetting.QUAD_CORNER_THIRD),
                getFaceV(faceIndex, GeometrySetting.QUAD_CORNER_THIRD));
    }

    public void settleTriangles() {
        for (int f = 0; f < getFaceCount(); f++) {

            if (isTriangle(f))
                continue;

            int doubled = EngineSetting.INDEX_NOT_FOUND;
            int collapses = 0;

            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
                if (getFaceVertex(f, c) == getFaceVertex(f, (c + 1) % RenderSetting.QUAD_VERTEX_COUNT)) {
                    doubled = c;
                    collapses++;
                }

            if (collapses == 1)
                setTriangle(
                        f,
                        (doubled + 1) % RenderSetting.QUAD_VERTEX_COUNT,
                        (doubled + GeometrySetting.QUAD_CORNER_THIRD) % RenderSetting.QUAD_VERTEX_COUNT,
                        (doubled + GeometrySetting.QUAD_CORNER_FOURTH) % RenderSetting.QUAD_VERTEX_COUNT);
        }
    }

    public int getFaceVertex(int faceIndex, int corner) {
        return faceVertices.getInt(faceIndex * RenderSetting.QUAD_VERTEX_COUNT + corner);
    }

    public void setFaceVertex(int faceIndex, int corner, int vertexIndex) {

        int base = faceIndex * RenderSetting.QUAD_VERTEX_COUNT;

        faceVertices.set(base + corner, vertexIndex);

        if (corner == GeometrySetting.QUAD_CORNER_THIRD && isTriangle(faceIndex))
            faceVertices.set(base + GeometrySetting.QUAD_CORNER_FOURTH, vertexIndex);
    }

    public int getFaceTexture(int faceIndex) {
        return faceTextures.getInt(faceIndex);
    }

    public void setFaceTexture(int faceIndex, int textureIndex) {
        faceTextures.set(faceIndex, textureIndex);
    }

    public MeshZone getFaceZone(int faceIndex) {
        return MeshZone.VALUES[faceZones.getInt(faceIndex)];
    }

    public void setFaceZone(int faceIndex, MeshZone zone) {
        faceZones.set(faceIndex, zone.ordinal());
    }

    public int getFaceStamp(int faceIndex) {
        return faceStamps.getInt(faceIndex);
    }

    public void setFaceStamp(int faceIndex, int stampIndex) {
        faceStamps.set(faceIndex, stampIndex);
    }

    public void copyFaceKind(int fromFace, int toFace) {

        faceZones.set(toFace, faceZones.getInt(fromFace));
        faceStamps.set(toFace, faceStamps.getInt(fromFace));
    }

    public boolean hasAuthoredUVs(int faceIndex) {
        return faceAuthoredUVs.getBoolean(faceIndex);
    }

    public float getFaceU(int faceIndex, int corner) {
        return faceUVs.getFloat(toUVBase(faceIndex, corner));
    }

    public float getFaceV(int faceIndex, int corner) {
        return faceUVs.getFloat(toUVBase(faceIndex, corner) + 1);
    }

    public float getFaceStrand(int faceIndex, int corner) {
        return 1f - getFaceV(faceIndex, corner);
    }

    public void setFaceUV(int faceIndex, int corner, float u, float v) {

        writeUV(faceIndex, corner, u, v);

        if (corner == GeometrySetting.QUAD_CORNER_THIRD && isTriangle(faceIndex))
            writeUV(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH, u, v);

        faceAuthoredUVs.set(faceIndex, true);
    }

    private void writeUV(int faceIndex, int corner, float u, float v) {

        int base = toUVBase(faceIndex, corner);

        faceUVs.set(base, u);
        faceUVs.set(base + 1, v);
    }

    public void copyFaceUVs(int fromFace, int toFace) {

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

            int from = toUVBase(fromFace, c);
            int to = toUVBase(toFace, c);

            faceUVs.set(to, faceUVs.getFloat(from));
            faceUVs.set(to + 1, faceUVs.getFloat(from + 1));
        }

        faceAuthoredUVs.set(toFace, faceAuthoredUVs.getBoolean(fromFace));
        faceUVPins.set(toFace, faceUVPins.getInt(fromFace));
    }

    // Stamps \\

    public int getStampCount() {
        return meshStampStructs.size();
    }

    public MeshStampStruct getStamp(int stampIndex) {
        return meshStampStructs.get(stampIndex);
    }

    public int findStamp(String recordName, String side) {

        for (int i = 0; i < meshStampStructs.size(); i++)
            if (meshStampStructs.get(i).getRecordName().equals(recordName)
                    && meshStampStructs.get(i).getSide().equals(side))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public int resolveStamp(MeshStampStruct meshStampStruct) {

        int stampIndex = findStamp(meshStampStruct.getRecordName(), meshStampStruct.getSide());

        if (stampIndex == EngineSetting.INDEX_NOT_FOUND) {
            meshStampStructs.add(meshStampStruct);
            return meshStampStructs.size() - 1;
        }

        meshStampStructs.set(stampIndex, meshStampStruct);

        return stampIndex;
    }

    // UV Pins \\

    public boolean isCornerPinned(int faceIndex, int corner) {
        return (faceUVPins.getInt(faceIndex) & 1 << corner) != 0;
    }

    public void setCornerPinned(int faceIndex, int corner, boolean pinned) {

        int pins = faceUVPins.getInt(faceIndex);

        faceUVPins.set(faceIndex, pinned ? pins | 1 << corner : pins & ~(1 << corner));
    }

    public int getFacePins(int faceIndex) {
        return faceUVPins.getInt(faceIndex);
    }

    public void setFacePins(int faceIndex, int pins) {
        faceUVPins.set(faceIndex, pins & GeometrySetting.RIGGED_MESH_UV_PIN_MASK);
    }

    public void removeFaces(BooleanArrayList removed) {

        int faceCount = getFaceCount();
        int kept = 0;

        for (int i = 0; i < faceCount; i++) {

            if (removed.getBoolean(i))
                continue;

            if (kept != i)
                moveFace(i, kept);

            kept++;
        }

        faceVertices.size(kept * RenderSetting.QUAD_VERTEX_COUNT);
        faceCorners.size(kept);
        faceTextures.size(kept);
        faceUVs.size(kept * RenderSetting.QUAD_VERTEX_COUNT * GeometrySetting.RIGGED_MESH_UV_FLOATS);
        faceAuthoredUVs.size(kept);
        faceUVPins.size(kept);
        faceZones.size(kept);
        faceStamps.size(kept);
    }

    private void moveFace(int from, int to) {

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
            setFaceVertex(to, c, getFaceVertex(from, c));

        faceCorners.set(to, faceCorners.getInt(from));
        faceTextures.set(to, faceTextures.getInt(from));
        copyFaceKind(from, to);
        copyFaceUVs(from, to);
    }

    public boolean usesVertex(int faceIndex, int vertexIndex) {

        for (int c = 0; c < getFaceCornerCount(faceIndex); c++)
            if (getFaceVertex(faceIndex, c) == vertexIndex)
                return true;

        return false;
    }

    // Seams \\

    public boolean isSeam(int vertexA, int vertexB) {
        return seams.contains(toEdgeKey(vertexA, vertexB));
    }

    public void setSeam(int vertexA, int vertexB, boolean seam) {

        if (vertexA == vertexB)
            return;

        if (seam)
            seams.add(toEdgeKey(vertexA, vertexB));
        else
            seams.remove(toEdgeKey(vertexA, vertexB));
    }

    public int getSeamCount() {
        return seams.size();
    }

    public long[] getSortedSeams() {

        long[] sorted = seams.toLongArray();

        Arrays.sort(sorted);

        return sorted;
    }

    public static int getSeamVertex(long seamKey, int end) {
        return end == 0 ? (int) (seamKey >>> Integer.SIZE) : (int) seamKey;
    }

    public static long toEdgeKey(int vertexA, int vertexB) {
        return (long) Math.min(vertexA, vertexB) << Integer.SIZE | Math.max(vertexA, vertexB);
    }

    private void remapSeams(IntArrayList remap) {

        if (seams.isEmpty())
            return;

        long[] previous = seams.toLongArray();

        seams.clear();

        for (long seamKey : previous) {

            int vertexA = remap.getInt(getSeamVertex(seamKey, 0));
            int vertexB = remap.getInt(getSeamVertex(seamKey, 1));

            if (vertexA != EngineSetting.INDEX_NOT_FOUND && vertexB != EngineSetting.INDEX_NOT_FOUND)
                setSeam(vertexA, vertexB, true);
        }
    }

    private int toUVBase(int faceIndex, int corner) {
        return (faceIndex * RenderSetting.QUAD_VERTEX_COUNT + corner) * GeometrySetting.RIGGED_MESH_UV_FLOATS;
    }

    // Utility \\

    private int toPinBit(int faceIndex, int corner, int slot) {
        return isCornerPinned(faceIndex, corner) ? 1 << slot : 0;
    }

    // Accessible \\

    public RigHandle getRigHandle() {
        return rigHandle;
    }

    public boolean isEmpty() {
        return getFaceCount() == 0;
    }
}

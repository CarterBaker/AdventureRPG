package application.bootstrap.geometrypipeline.dynamicmodel;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.renderpipeline.RenderSetting;
import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class DynamicModelHandle extends HandlePackage {

    /*
     * CPU-side vertex and index buffer for one material bucket within a dynamic
     * draw. Accumulates quad geometry at runtime and enforces the engine vertex
     * limit. Offset copies shift the appended range in place, so merging never
     * builds a temporary vertex list. Owned by DynamicPacketInstance — never
     * shared across packets.
     */

    // Internal
    private int materialID;
    private VAOHandle vaoHandle;
    private int vertStride;
    private FloatArrayList vertices;
    private ShortArrayList indices;

    // Constructor \\

    public void constructor(int materialID, VAOHandle vaoHandle) {

        // Internal
        this.materialID = materialID;
        this.vaoHandle = vaoHandle;
        this.vertStride = vaoHandle.getVAOData().getVertStride();
        this.vertices = new FloatArrayList();
        this.indices = new ShortArrayList();
    }

    // Vertices \\

    public int tryAddVertices(FloatArrayList sourceVerts, int offset, int length) {

        int floatsPerQuad = vertStride * RenderSetting.QUAD_VERTEX_COUNT;

        if (length % floatsPerQuad != 0)
            throwException("Vertex data must be quad-aligned");

        int currentVertCount = vertices.size() / vertStride;
        int availableVerts = GeometrySetting.MESH_VERT_LIMIT - currentVertCount;
        int availableQuads = availableVerts / RenderSetting.QUAD_VERTEX_COUNT;

        if (availableQuads <= 0)
            return 0;

        int quadsRequested = length / floatsPerQuad;
        int quadsFit = Math.min(availableQuads, quadsRequested);
        int floatsToAdd = quadsFit * floatsPerQuad;

        vertices.addElements(vertices.size(), sourceVerts.elements(), offset, floatsToAdd);
        appendQuadIndices(currentVertCount, quadsFit);

        return floatsToAdd;
    }

    public int tryAddVertices(
            FloatArrayList sourceVerts,
            int offset,
            int length,
            int[] offsetIndices,
            float[] offsets) {

        int start = vertices.size();
        int added = tryAddVertices(sourceVerts, offset, length);

        applyOffsets(start, start + added, offsetIndices, offsets);

        return added;
    }

    public void addQuadVertices(FloatArrayList sourceVerts) {

        int floatsPerQuad = vertStride * RenderSetting.QUAD_VERTEX_COUNT;

        if (sourceVerts.size() % floatsPerQuad != 0)
            throwException("Vertex data must be quad-aligned");

        int startVertex = vertices.size() / vertStride;
        int quadCount = sourceVerts.size() / floatsPerQuad;

        vertices.addElements(vertices.size(), sourceVerts.elements(), 0, sourceVerts.size());
        appendQuadIndices(startVertex, quadCount);
    }

    public void mergeWithOffset(DynamicModelHandle sourceDynamicModelHandle, int[] offsetIndices, float[] offsets) {

        if (sourceDynamicModelHandle == null || sourceDynamicModelHandle.isEmpty())
            return;

        if (offsetIndices.length != offsets.length)
            throwException("offsetIndices and offsets must have the same length");

        int start = vertices.size();

        addQuadVertices(sourceDynamicModelHandle.vertices);
        applyOffsets(start, vertices.size(), offsetIndices, offsets);
    }

    public void clear() {

        vertices.clear();
        indices.clear();
    }

    // Utility \\

    private void applyOffsets(int start, int end, int[] offsetIndices, float[] offsets) {

        float[] elements = vertices.elements();

        for (int i = start; i < end; i += vertStride)
            for (int k = 0; k < offsetIndices.length; k++)
                elements[i + offsetIndices[k]] += offsets[k];
    }

    private void appendQuadIndices(int baseVertex, int quadCount) {
        for (int q = 0; q < quadCount; q++) {

            int base = baseVertex + q * RenderSetting.QUAD_VERTEX_COUNT;

            for (int i = 0; i < RenderSetting.QUAD_INDEX_COUNT; i++)
                indices.add((short) (base + GeometrySetting.QUAD_INDEX_CORNERS[i]));
        }
    }

    // Accessible \\

    public int getMaterialID() {
        return materialID;
    }

    public VAOHandle getVAOHandle() {
        return vaoHandle;
    }

    public FloatArrayList getVertices() {
        return vertices;
    }

    public ShortArrayList getIndices() {
        return indices;
    }

    public boolean isEmpty() {
        return vertices.isEmpty();
    }

    public int getVertexCount() {
        return vertices.size() / vertStride;
    }

    public boolean isFull() {

        int currentVertCount = vertices.size() / vertStride;
        int availableVerts = GeometrySetting.MESH_VERT_LIMIT - currentVertCount;

        return availableVerts < RenderSetting.QUAD_VERTEX_COUNT;
    }
}
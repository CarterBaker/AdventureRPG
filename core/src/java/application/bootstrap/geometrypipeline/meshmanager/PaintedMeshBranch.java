package application.bootstrap.geometrypipeline.meshmanager;

import java.io.File;
import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class PaintedMeshBranch extends BranchPackage {

    /*
     * Builds the mesh a painted item is drawn with from the rigged mesh it was made as in the mesh tools: every face
     * at its rest pose, a quad as two triangles fanned from its first corner and a triangle as one, each corner
     * carrying the smooth normal every rigged mesh is shaded by, its own UV and the tile its face is textured with,
     * in the painted item layout every item material's painted twin reads. Corners alike in all of it are one vertex.
     * The item's shape and contents still come from its sub-voxels; only how it looks comes from here. The mesh is
     * built the first time it is asked for and registered under the painted prefix, so one drawn copy serves every
     * item naming the same painted mesh, and an item pattern builds one copy for each set of textures it puts in
     * place of the mesh's own. Runs on the main thread.
     */

    // Internal
    private MeshManager meshManager;
    private VAOManager vaoManager;
    private TextureManager textureManager;

    // Directory
    private File meshDirectory;

    // Scratch
    private FloatArrayList vertices;
    private ShortArrayList indices;
    private IntArrayList textureTiles;
    private int[] normals;
    private int[] faceVertices;
    private float[] cornerVertex;
    private int[] vertexTable;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.meshDirectory = new File(EngineSetting.MESH_PATH);

        // Scratch
        this.vertices = new FloatArrayList();
        this.indices = new ShortArrayList();
        this.textureTiles = new IntArrayList();
        this.normals = new int[0];
        this.faceVertices = new int[RenderSetting.QUAD_VERTEX_COUNT];
        this.cornerVertex = new float[ItemSetting.PAINTED_ITEM_VERTEX_STRIDE];
        this.vertexTable = new int[0];
    }

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.vaoManager = get(VAOManager.class);
        this.textureManager = get(TextureManager.class);
    }

    // Build \\

    public MeshHandle resolve(String meshPath, String itemName) {

        String meshName = ItemSetting.ITEM_PAINTED_MESH_PREFIX + meshPath;

        if (meshManager.hasMesh(meshName))
            return meshManager.getMeshHandleFromMeshName(meshName);

        RiggedMeshStruct riggedMeshStruct = parse(meshPath, itemName);
        String[] textureNames = new String[riggedMeshStruct.getTextureCount()];

        for (int i = 0; i < textureNames.length; i++)
            textureNames[i] = riggedMeshStruct.getTextureName(i);

        return build(riggedMeshStruct, textureNames, meshPath, itemName);
    }

    public RiggedMeshStruct parse(String meshPath, String ownerName) {

        ArpgObjectStruct meshArpg = ArpgUtility.loadObject(ArpgUtility.resolveFile(meshDirectory, meshPath));

        if (!meshManager.isRiggedMesh(meshArpg))
            return throwException("'" + ownerName + "' is painted with mesh '" + meshPath
                    + "', which is not a mesh made in the mesh tools.");

        return meshManager.parseRiggedMesh(meshArpg, meshPath);
    }

    public MeshHandle build(
            RiggedMeshStruct riggedMeshStruct,
            String[] textureNames,
            String paintedName,
            String ownerName) {

        String meshName = ItemSetting.ITEM_PAINTED_MESH_PREFIX + paintedName;

        if (meshManager.hasMesh(meshName))
            return meshManager.getMeshHandleFromMeshName(meshName);

        int faceCount = riggedMeshStruct.getFaceCount();
        int cornerCount = faceCount * RenderSetting.QUAD_VERTEX_COUNT;

        textureTiles.clear();

        for (int i = 0; i < textureNames.length; i++)
            textureTiles.add(textureManager.getTileIDFromTextureName(textureNames[i]));

        if (normals.length < cornerCount)
            this.normals = new int[cornerCount];

        meshManager.packRiggedNormals(riggedMeshStruct, normals);
        prepareVertices(cornerCount);
        indices.clear();
        indices.ensureCapacity(faceCount * RenderSetting.QUAD_INDEX_COUNT);

        for (int face = 0; face < faceCount; face++)
            writeFace(riggedMeshStruct, face);

        if (getVertexCount() > GeometrySetting.MESH_VERT_LIMIT)
            return throwException("'" + ownerName + "' is painted with mesh '" + paintedName + "', whose "
                    + getVertexCount() + " vertices pass the mesh limit of " + GeometrySetting.MESH_VERT_LIMIT + ".");

        MeshHandle meshHandle = meshManager.createMeshHandle(
                meshName, vaoManager.getVAOHandleFromVAOName(ItemSetting.PAINTED_ITEM_VAO), vertices, indices);

        for (int i = 0; i < textureTiles.size(); i++)
            meshHandle.getTiles().add(textureTiles.getInt(i));

        return meshHandle;
    }

    private void writeFace(RiggedMeshStruct riggedMeshStruct, int face) {

        int cornerCount = riggedMeshStruct.getFaceCornerCount(face);
        int indexCount = cornerCount == RenderSetting.TRIANGLE_VERTEX_COUNT
                ? GeometrySetting.TRIANGLE_INDEX_COUNT
                : RenderSetting.QUAD_INDEX_COUNT;

        for (int corner = 0; corner < cornerCount; corner++) {
            writeCorner(riggedMeshStruct, face, corner);
            faceVertices[corner] = shareVertex();
        }

        for (int i = 0; i < indexCount; i++)
            indices.add((short) faceVertices[GeometrySetting.QUAD_INDEX_CORNERS[i]]);
    }

    private void writeCorner(RiggedMeshStruct riggedMeshStruct, int face, int corner) {

        int vertex = riggedMeshStruct.getFaceVertex(face, corner);
        int normal = normals[face * RenderSetting.QUAD_VERTEX_COUNT + corner];
        int index = 0;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            cornerVertex[index++] = riggedMeshStruct.getAxis(vertex, axis);

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            cornerVertex[index++] = unpackNormal(normal, axis);

        cornerVertex[index++] = riggedMeshStruct.getFaceU(face, corner);
        cornerVertex[index++] = riggedMeshStruct.getFaceV(face, corner);
        cornerVertex[index] = textureTiles.getInt(riggedMeshStruct.getFaceTexture(face));
    }

    private float unpackNormal(int normal, int axis) {

        int bits = GeometrySetting.RIGGED_MESH_NORMAL_BITS;

        return (normal << Integer.SIZE - bits * (axis + 1) >> Integer.SIZE - bits)
                / (float) GeometrySetting.RIGGED_MESH_NORMAL_SCALE;
    }

    // Sharing \\

    private void prepareVertices(int cornerCount) {

        int capacity = HashCommon.nextPowerOfTwo(Math.max(1, cornerCount))
                * GeometrySetting.RIGGED_MESH_VERTEX_TABLE_SPARSITY;

        vertices.clear();
        vertices.ensureCapacity(cornerCount * ItemSetting.PAINTED_ITEM_VERTEX_STRIDE);

        if (vertexTable.length < capacity)
            this.vertexTable = new int[capacity];

        Arrays.fill(vertexTable, EngineSetting.INDEX_NOT_FOUND);
    }

    private int shareVertex() {

        int stride = ItemSetting.PAINTED_ITEM_VERTEX_STRIDE;
        int mask = vertexTable.length - 1;
        int slot = HashCommon.mix(Arrays.hashCode(cornerVertex)) & mask;

        while (vertexTable[slot] != EngineSetting.INDEX_NOT_FOUND) {

            int base = vertexTable[slot] * stride;

            if (Arrays.equals(vertices.elements(), base, base + stride, cornerVertex, 0, stride))
                return vertexTable[slot];

            slot = (slot + 1) & mask;
        }

        int vertex = getVertexCount();

        vertexTable[slot] = vertex;
        vertices.addElements(vertices.size(), cornerVertex, 0, stride);

        return vertex;
    }

    private int getVertexCount() {
        return vertices.size() / ItemSetting.PAINTED_ITEM_VERTEX_STRIDE;
    }
}

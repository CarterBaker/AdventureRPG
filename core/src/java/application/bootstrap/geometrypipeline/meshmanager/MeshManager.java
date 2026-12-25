package application.bootstrap.geometrypipeline.meshmanager;

import java.io.File;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.ibo.IBOHandle;
import application.bootstrap.geometrypipeline.ibo.IBOInstance;
import application.bootstrap.geometrypipeline.ibomanager.IBOManager;
import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rigmanager.RigManager;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vao.VAOInstance;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.geometrypipeline.vbo.VBOHandle;
import application.bootstrap.geometrypipeline.vbo.VBOInstance;
import application.bootstrap.geometrypipeline.vbomanager.VBOManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class MeshManager extends ManagerPackage {

    /*
     * Central registry for all GPU-resident mesh data. Owns the name-to-ID
     * and ID-to-handle palettes, with IDs assigned in registration order,
     * drives the mesh load pipeline via MeshLoader, and handles runtime mesh
     * creation, in-place updating, and removal by delegating buffer
     * operations to VAOManager, VBOManager, and IBOManager. createMeshHandle()
     * registers a mesh generated at runtime under a name, exactly like a
     * loaded one. Rigged meshes pass through RiggedMeshStruct: parsed from
     * and written to ARPG, built into shared, packed skinned vertex data with
     * one reusable scratch (indexed by unsigned shorts unless the mesh has
     * more vertices than they reach), and rebuilt in place on their registered handle when an editor
     * changes one, so every view drawing it shows the change at once; their
     * morph targets ride along in a texture on the handle.
     */

    // Internal
    private VAOManager vaoManager;
    private VBOManager vboManager;
    private IBOManager iboManager;
    private RigManager rigManager;
    private TextureManager textureManager;

    // Rigged
    private RiggedMeshScratchStruct riggedMeshScratchStruct;
    private IntArrayList riggedVertices;
    private IntArrayList riggedIndices;
    private ShortArrayList riggedShortIndices;
    private FloatArrayList riggedMorphEntries;

    // Palette
    private Object2IntOpenHashMap<String> meshName2MeshID;
    private ObjectArrayList<MeshHandle> meshID2MeshHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.meshName2MeshID = RegistryUtility.createNameIndex();
        this.meshID2MeshHandle = RegistryUtility.createPalette();

        // Rigged
        this.riggedMeshScratchStruct = new RiggedMeshScratchStruct();
        this.riggedVertices = new IntArrayList();
        this.riggedIndices = new IntArrayList();
        this.riggedShortIndices = new ShortArrayList();
        this.riggedMorphEntries = new FloatArrayList();
        create(MeshLoader.class);
        create(PaintedMeshBranch.class);
        create(PrimitiveMeshBranch.class);
        create(ShapeMeshBranch.class);
    }

    @Override
    protected void get() {

        // Internal
        this.vaoManager = get(VAOManager.class);
        this.vboManager = get(VBOManager.class);
        this.iboManager = get(IBOManager.class);
        this.rigManager = get(RigManager.class);
        this.textureManager = get(TextureManager.class);
    }

    // Management \\

    void addMeshHandle(String meshName, MeshHandle meshHandle) {
        RegistryUtility.registerHandle(
                meshName2MeshID, meshID2MeshHandle, meshName, meshHandle, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    // Bounds \\

    void computeBounds(FloatArrayList vertices, int vertStride, Vector3 outMin, Vector3 outMax) {

        int vertexCount = vertices.size() / vertStride;

        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;

        for (int i = 0; i < vertexCount; i++) {

            int base = i * vertStride;

            float x = vertices.getFloat(base + EngineSetting.AXIS_X);
            float y = vertices.getFloat(base + EngineSetting.AXIS_Y);
            float z = vertices.getFloat(base + EngineSetting.AXIS_Z);

            if (x < minX)
                minX = x;

            if (y < minY)
                minY = y;

            if (z < minZ)
                minZ = z;

            if (x > maxX)
                maxX = x;

            if (y > maxY)
                maxY = y;

            if (z > maxZ)
                maxZ = z;
        }

        outMin.set(minX, minY, minZ);
        outMax.set(maxX, maxY, maxZ);
    }

    // Runtime Mesh Creation \\

    public MeshInstance createMesh(
            VAOHandle templateVAOHandle,
            FloatArrayList vertices,
            ShortArrayList indices) {

        VAOInstance vaoInstance = vaoManager.createVAOInstance(templateVAOHandle);
        VBOInstance vboInstance = vboManager.createVBOInstance(vaoInstance, vertices);
        IBOInstance iboInstance = iboManager.createIBOInstance(vaoInstance, indices);

        MeshInstance meshInstance = create(MeshInstance.class);

        meshInstance.constructor(vaoInstance, vboInstance, iboInstance);

        return meshInstance;
    }

    public void updateMesh(MeshInstance meshInstance, FloatArrayList vertices, ShortArrayList indices) {

        VAOInstance vaoInstance = meshInstance.getVAOInstance();
        VBOInstance vboInstance = vboManager.updateVBOInstance(vaoInstance, meshInstance.getVBOInstance(), vertices);
        IBOInstance iboInstance = iboManager.updateIBOInstance(meshInstance.getIBOInstance(), indices);

        meshInstance.constructor(vaoInstance, vboInstance, iboInstance);
    }

    public MeshInstance createMesh(
            VAOHandle templateVAOHandle,
            FloatArrayList vertices,
            IntArrayList indices) {

        VAOInstance vaoInstance = vaoManager.createVAOInstance(templateVAOHandle);
        VBOInstance vboInstance = vboManager.createVBOInstance(vaoInstance, vertices);
        IBOInstance iboInstance = iboManager.createIBOInstance(vaoInstance, indices);

        MeshInstance meshInstance = create(MeshInstance.class);

        meshInstance.constructor(vaoInstance, vboInstance, iboInstance);

        return meshInstance;
    }

    public void updateMesh(MeshInstance meshInstance, FloatArrayList vertices, IntArrayList indices) {

        VAOInstance vaoInstance = meshInstance.getVAOInstance();
        VBOInstance vboInstance = vboManager.updateVBOInstance(vaoInstance, meshInstance.getVBOInstance(), vertices);
        IBOInstance iboInstance = iboManager.updateIBOInstance(meshInstance.getIBOInstance(), indices);

        meshInstance.constructor(vaoInstance, vboInstance, iboInstance);
    }

    public MeshHandle createMeshHandle(
            String meshName,
            VAOHandle templateVAOHandle,
            FloatArrayList vertices,
            ShortArrayList indices) {

        if (hasMesh(meshName))
            throwException("Mesh \"" + meshName + "\" is already registered.");

        VAOInstance vaoInstance = vaoManager.createVAOInstance(templateVAOHandle);
        VBOHandle vboHandle = vboManager.addVBOFromData(meshName, vertices.toFloatArray(), vaoInstance);
        IBOHandle iboHandle = iboManager.addIBOFromData(meshName, indices.toShortArray(), vaoInstance);

        Vector3 boundsMin = new Vector3();
        Vector3 boundsMax = new Vector3();

        computeBounds(vertices, vaoInstance.getVAOData().getVertStride(), boundsMin, boundsMax);

        MeshHandle meshHandle = create(MeshHandle.class);

        meshHandle.constructor(meshName, vaoInstance, vboHandle, iboHandle, null, boundsMin, boundsMax);
        addMeshHandle(meshName, meshHandle);

        return meshHandle;
    }

    // Rigged Meshes \\

    public boolean isRiggedMesh(ArpgObjectStruct meshArpg) {
        return RiggedMeshArpgUtility.isRigged(meshArpg);
    }

    public RiggedMeshStruct parseRiggedMesh(ArpgObjectStruct meshArpg, String sourceName) {

        RigHandle rigHandle = rigManager.getRigHandleFromRigName(RiggedMeshArpgUtility.getRigName(meshArpg));

        return RiggedMeshArpgUtility.parse(meshArpg, rigHandle, sourceName);
    }

    public RiggedMeshStruct parseRiggedMesh(ArpgObjectStruct meshArpg, RigHandle rigHandle, String sourceName) {
        return RiggedMeshArpgUtility.parse(meshArpg, rigHandle, sourceName);
    }

    public ArpgObjectStruct toRiggedMeshArpg(RiggedMeshStruct riggedMeshStruct, ArpgObjectStruct sourceArpg) {
        return RiggedMeshArpgUtility.write(riggedMeshStruct, sourceArpg);
    }

    public boolean fitsRiggedMeshLimit(RiggedMeshStruct riggedMeshStruct) {
        return fitsRiggedMeshLimit(riggedMeshStruct.getFaceCount());
    }

    public boolean fitsRiggedMeshLimit(int faceCount) {
        return faceCount * RenderSetting.QUAD_VERTEX_COUNT <= GeometrySetting.RIGGED_MESH_VERT_LIMIT;
    }

    public void packRiggedNormals(RiggedMeshStruct riggedMeshStruct, int[] normals) {
        RiggedMeshGeometryUtility.packNormals(riggedMeshStruct, riggedMeshScratchStruct, normals);
    }

    public void settleRiggedNormals(RiggedMeshStruct riggedMeshStruct) {
        RiggedMeshGeometryUtility.settleNormals(riggedMeshStruct, riggedMeshScratchStruct);
    }

    int[] parseRiggedNormals(ArpgObjectStruct meshArpg, RiggedMeshStruct riggedMeshStruct) {
        return RiggedMeshArpgUtility.parseNormals(meshArpg, riggedMeshStruct);
    }

    void buildRiggedGeometry(RiggedMeshStruct riggedMeshStruct, int[] storedNormals) {

        if (riggedMeshStruct.getRigHandle().getBoneCount() > GeometrySetting.RIGGED_MESH_BONE_LIMIT)
            throwException("Rig \"" + riggedMeshStruct.getRigHandle().getRigName() + "\" has more than "
                    + GeometrySetting.RIGGED_MESH_BONE_LIMIT + " bones — a rigged vertex names its bones in a byte.");

        RiggedMeshGeometryUtility.build(
                riggedMeshStruct, resolveTextureTiles(riggedMeshStruct), riggedMeshScratchStruct, storedNormals,
                riggedVertices, riggedIndices, riggedMorphEntries);
    }

    boolean hasRiggedIndices() {
        return !riggedIndices.isEmpty();
    }

    VBOHandle addRiggedVBO(String meshName, VAOInstance vaoInstance) {
        return vboManager.addVBOFromData(meshName, riggedVertices.toIntArray(), vaoInstance);
    }

    IBOHandle addRiggedIBO(String meshName, VAOInstance vaoInstance) {

        if (fitsShortIndices())
            return iboManager.addIBOFromData(meshName, narrowRiggedIndices().toShortArray(), vaoInstance);

        return iboManager.addIBOFromData(meshName, riggedIndices.toIntArray(), vaoInstance);
    }

    private IBOHandle updateRiggedIBO(IBOHandle iboHandle) {

        if (fitsShortIndices())
            return iboManager.updateIBOHandle(iboHandle, narrowRiggedIndices());

        return iboManager.updateIBOHandle(iboHandle, riggedIndices);
    }

    private boolean fitsShortIndices() {
        return riggedVertices.size() / GeometrySetting.RIGGED_MESH_VERTEX_INTS
                <= GeometrySetting.RIGGED_MESH_VERT_LIMIT;
    }

    private ShortArrayList narrowRiggedIndices() {

        int indexCount = riggedIndices.size();
        int[] indices = riggedIndices.elements();

        riggedShortIndices.size(indexCount);

        short[] narrowed = riggedShortIndices.elements();

        for (int i = 0; i < indexCount; i++)
            narrowed[i] = (short) indices[i];

        return riggedShortIndices;
    }

    void computeRiggedBounds(Vector3 outMin, Vector3 outMax) {

        int[] vertices = riggedVertices.elements();
        int intCount = riggedVertices.size();

        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;

        for (int base = 0; base < intCount; base += GeometrySetting.RIGGED_MESH_VERTEX_INTS) {

            float x = Float.intBitsToFloat(vertices[base + EngineSetting.AXIS_X]);
            float y = Float.intBitsToFloat(vertices[base + EngineSetting.AXIS_Y]);
            float z = Float.intBitsToFloat(vertices[base + EngineSetting.AXIS_Z]);

            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
        }

        outMin.set(minX, minY, minZ);
        outMax.set(maxX, maxY, maxZ);
    }

    void applyRiggedMesh(MeshHandle meshHandle, RiggedMeshStruct riggedMeshStruct) {

        String[] morphNames = new String[riggedMeshStruct.getMorphCount()];

        for (int m = 0; m < morphNames.length; m++)
            morphNames[m] = riggedMeshStruct.getMorphName(m);

        RiggedMeshGLSLUtility.deleteTexture(meshHandle.getMorphTexture());
        meshHandle.setMorphTargets(RiggedMeshGLSLUtility.createMorphTexture(riggedMorphEntries), morphNames);
        meshHandle.setWeighedBones(resolveWeighedBones(riggedMeshStruct));
        meshHandle.getTiles().clear();

        for (int t = 0; t < riggedMeshStruct.getTextureCount(); t++)
            meshHandle.getTiles().add(textureManager.getTileIDFromTextureName(riggedMeshStruct.getTextureName(t)));
    }

    private boolean[] resolveWeighedBones(RiggedMeshStruct riggedMeshStruct) {

        boolean[] weighed = new boolean[riggedMeshStruct.getRigHandle().getBoneCount()];

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            for (int i = 0; i < riggedMeshStruct.getInfluenceCount(v); i++)
                if (riggedMeshStruct.getInfluenceWeight(v, i) > 0f)
                    weighed[riggedMeshStruct.getInfluenceBone(v, i)] = true;

        return weighed;
    }

    public void updateRiggedMesh(MeshHandle meshHandle, RiggedMeshStruct riggedMeshStruct) {

        if (meshHandle.getRigHandle() != riggedMeshStruct.getRigHandle())
            throwException("Mesh \"" + meshHandle.getMeshName() + "\" cannot be rebuilt on a different rig.");

        buildRiggedGeometry(riggedMeshStruct, null);

        VAOInstance vaoInstance = meshHandle.getVAOInstance();
        VBOHandle vboHandle = vboManager.updateVBOHandle(vaoInstance, meshHandle.getVBOHandle(), riggedVertices);
        IBOHandle iboHandle = updateRiggedIBO(meshHandle.getIBOHandle());
        Vector3 boundsMin = new Vector3();
        Vector3 boundsMax = new Vector3();

        computeRiggedBounds(boundsMin, boundsMax);
        meshHandle.constructor(
                meshHandle.getMeshName(),
                vaoInstance,
                vboHandle,
                iboHandle,
                meshHandle.getRigHandle(),
                boundsMin,
                boundsMax);
        applyRiggedMesh(meshHandle, riggedMeshStruct);
    }

    private int[] resolveTextureTiles(RiggedMeshStruct riggedMeshStruct) {

        int intCount = riggedMeshStruct.getTextureCount() * GeometrySetting.RIGGED_MESH_TILE_INTS;

        if (riggedMeshScratchStruct.textureTiles.length < intCount)
            riggedMeshScratchStruct.textureTiles = new int[intCount];

        int[] tiles = riggedMeshScratchStruct.textureTiles;

        for (int t = 0; t < riggedMeshStruct.getTextureCount(); t++) {

            TextureHandle textureHandle =
                    textureManager.getTextureHandleFromTextureName(riggedMeshStruct.getTextureName(t));
            int base = t * GeometrySetting.RIGGED_MESH_TILE_INTS;

            if (textureHandle.getTileID() >= GeometrySetting.RIGGED_MESH_TILE_LIMIT)
                throwException("Texture \"" + riggedMeshStruct.getTextureName(t) + "\" has tile "
                        + textureHandle.getTileID() + " — a rigged vertex names its tile in an unsigned short.");

            tiles[base] = textureHandle.getTileID();
            tiles[base + 1] = textureHandle.getTileWidth();
        }

        return tiles;
    }

    // Removal \\

    public void removeMesh(MeshData meshData) {

        vaoManager.removeSourceVAOClones(meshData.getVAOData());
        vaoManager.removeVAOData(meshData.getVAOData());
        vboManager.removeVBO(meshData.getVBOData());
        iboManager.removeIBO(meshData.getIBOData());
    }

    public void removeMesh(MeshHandle meshHandle) {

        RiggedMeshGLSLUtility.deleteTexture(meshHandle.getMorphTexture());
        removeMesh(meshHandle.getMeshData());
    }

    public void removeMesh(MeshInstance meshInstance) {
        removeMesh(meshInstance.getMeshData());
    }

    // Accessible \\

    public void request(String resourceName) {
        ((MeshLoader) internalLoader).request(resourceName);
    }

    public void addMeshFile(String meshName, File file) {
        ((MeshLoader) internalLoader).registerFile(meshName, file);
    }

    public boolean hasMesh(String meshName) {
        return RegistryUtility.getHandle(meshName2MeshID, meshID2MeshHandle, meshName) != null;
    }

    public int getMeshIDFromMeshName(String meshName) {

        if (!hasMesh(meshName))
            request(meshName);

        return meshName2MeshID.getInt(meshName);
    }

    public MeshHandle getMeshHandleFromMeshID(int meshID) {
        return RegistryUtility.getHandle(meshID2MeshHandle, meshID);
    }

    public MeshHandle getMeshHandleFromMeshName(String meshName) {
        return getMeshHandleFromMeshID(getMeshIDFromMeshName(meshName));
    }
}
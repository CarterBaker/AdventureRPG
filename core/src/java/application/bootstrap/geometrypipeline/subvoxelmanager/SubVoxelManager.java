package application.bootstrap.geometrypipeline.subvoxelmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelHitStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelQuadListStruct;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Int;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class SubVoxelManager extends ManagerPackage {

    /*
     * Engine entry point for sub-voxel surfaces. meshGrid() is the one greedy mesher every sub-voxel surface goes
     * through, item models, vehicles and trees alike, merging faces across block boundaries into format-free quads; any
     * thread may call it, each meshing on its own scratch. Item-format meshes are built here from those quads: a
     * model's single mesh, a grid's meshes cut at the mesh vertex limit, a pocket's open box, and live editor meshes,
     * each face carrying its part's texture corner for the item shaders to repeat once per block. Also the single
     * access point for sub-voxel raycasting, the sub-voxel mesh format and registering generated models as named
     * meshes.
     */

    // Internal
    private TextureManager textureManager;
    private VAOManager vaoManager;
    private MeshManager meshManager;
    private SubVoxelMeshAsyncContainer subVoxelMeshAsyncContainer;

    // Scratch
    private SubVoxelGridStruct modelSubVoxelGridStruct;
    private SubVoxelQuadListStruct modelSubVoxelQuadListStruct;
    private float[] minScratch;
    private float[] maxScratch;
    private int[] positionScratch;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.subVoxelMeshAsyncContainer = create(SubVoxelMeshAsyncContainer.class);
        create(VehicleMeshBranch.class);

        // Scratch
        this.modelSubVoxelGridStruct = new SubVoxelGridStruct();
        this.modelSubVoxelQuadListStruct = new SubVoxelQuadListStruct();
        this.minScratch = new float[EngineSetting.AXIS_COUNT];
        this.maxScratch = new float[EngineSetting.AXIS_COUNT];
        this.positionScratch = new int[EngineSetting.AXIS_COUNT];
    }

    @Override
    protected void get() {

        // Internal
        this.textureManager = get(TextureManager.class);
        this.vaoManager = get(VAOManager.class);
        this.meshManager = get(MeshManager.class);
    }

    // Grid \\

    public void meshGrid(
            SubVoxelGridStruct subVoxelGridStruct,
            boolean[] partOpaque,
            SubVoxelQuadListStruct subVoxelQuadListStruct) {
        meshGrid(subVoxelGridStruct, partOpaque, 0, 0, 0, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE,
                subVoxelQuadListStruct);
    }

    public void meshGrid(
            SubVoxelGridStruct subVoxelGridStruct,
            boolean[] partOpaque,
            int minBlockX,
            int minBlockY,
            int minBlockZ,
            int maxBlockX,
            int maxBlockY,
            int maxBlockZ,
            SubVoxelQuadListStruct subVoxelQuadListStruct) {

        subVoxelQuadListStruct.clear();

        SubVoxelGridMeshUtility.mesh(
                subVoxelGridStruct, partOpaque,
                minBlockX, minBlockY, minBlockZ, maxBlockX, maxBlockY, maxBlockZ,
                subVoxelMeshAsyncContainer.getInstance(), subVoxelQuadListStruct);
    }

    public ObjectArrayList<MeshInstance> createGridMeshes(SubVoxelGridStruct subVoxelGridStruct, int[] partTiles) {

        ObjectArrayList<MeshInstance> meshes = new ObjectArrayList<>();
        SubVoxelQuadListStruct subVoxelQuadListStruct = new SubVoxelQuadListStruct();
        FloatArrayList vertices = new FloatArrayList();
        ShortArrayList indices = new ShortArrayList();
        int quadsPerMesh = GeometrySetting.MESH_VERT_LIMIT / RenderSetting.QUAD_VERTEX_COUNT;

        meshGrid(subVoxelGridStruct, null, subVoxelQuadListStruct);

        for (int first = 0; first < subVoxelQuadListStruct.size(); first += quadsPerMesh) {

            vertices.clear();
            indices.clear();

            SubVoxelMeshUtility.emitQuads(
                    subVoxelQuadListStruct, first, Math.min(first + quadsPerMesh, subVoxelQuadListStruct.size()),
                    partTiles,
                    minScratch, maxScratch, vertices, indices);

            meshes.add(createMesh(vertices, indices));
        }

        return meshes;
    }

    void emitQuads(
            SubVoxelQuadListStruct subVoxelQuadListStruct,
            int first,
            int last,
            int[] partTiles,
            FloatArrayList vertices,
            ShortArrayList indices) {
        SubVoxelMeshUtility.emitQuads(
                subVoxelQuadListStruct, first, last, partTiles, minScratch, maxScratch, vertices, indices);
    }

    // Geometry \\

    public int getVertexCount(SubVoxelModelStruct subVoxelModelStruct) {

        meshModel(subVoxelModelStruct);

        return modelSubVoxelQuadListStruct.size() * RenderSetting.QUAD_VERTEX_COUNT;
    }

    public boolean fitsMeshLimit(SubVoxelModelStruct subVoxelModelStruct) {
        return getVertexCount(subVoxelModelStruct) <= GeometrySetting.MESH_VERT_LIMIT;
    }

    public void buildGeometry(
            SubVoxelModelStruct subVoxelModelStruct,
            FloatArrayList vertices,
            ShortArrayList indices) {

        int vertexCount = getVertexCount(subVoxelModelStruct);

        if (vertexCount > GeometrySetting.MESH_VERT_LIMIT)
            throwException("Sub-voxel model needs " + vertexCount + " vertices, over the mesh limit of "
                    + GeometrySetting.MESH_VERT_LIMIT + ".");

        vertices.clear();
        indices.clear();

        SubVoxelMeshUtility.emitQuads(
                modelSubVoxelQuadListStruct, 0, modelSubVoxelQuadListStruct.size(),
                resolvePartTiles(subVoxelModelStruct),
                minScratch, maxScratch, vertices, indices);
    }

    private void meshModel(SubVoxelModelStruct subVoxelModelStruct) {
        meshModel(subVoxelModelStruct, modelSubVoxelQuadListStruct);
    }

    public void resolveQuadCorners(SubVoxelQuadListStruct subVoxelQuadListStruct, int quad, float[] corners) {

        SubVoxelMeshUtility.resolveQuadBounds(subVoxelQuadListStruct, quad, minScratch, maxScratch);
        SubVoxelMeshUtility.resolveCorners(subVoxelQuadListStruct.getFace(quad), minScratch, maxScratch, corners);
    }

    public void meshModel(SubVoxelModelStruct subVoxelModelStruct, SubVoxelQuadListStruct subVoxelQuadListStruct) {

        SubVoxelMeshUtility.writeGrid(subVoxelModelStruct, modelSubVoxelGridStruct, positionScratch);
        meshGrid(modelSubVoxelGridStruct, null, subVoxelQuadListStruct);
    }

    private int[] resolvePartTiles(SubVoxelModelStruct subVoxelModelStruct) {

        int[] partTiles = new int[subVoxelModelStruct.getPartCount()];

        for (int partIndex = 0; partIndex < subVoxelModelStruct.getPartCount(); partIndex++)
            partTiles[partIndex] = resolveTile(subVoxelModelStruct.getPart(partIndex).getTextureName());

        return partTiles;
    }

    public int resolveTile(String textureName) {
        return textureManager.getTileIDFromTextureName(textureName);
    }

    // Runtime Mesh \\

    public MeshInstance createMesh(SubVoxelModelStruct subVoxelModelStruct) {

        FloatArrayList vertices = new FloatArrayList();
        ShortArrayList indices = new ShortArrayList();

        buildGeometry(subVoxelModelStruct, vertices, indices);

        return createMesh(vertices, indices);
    }

    public MeshHandle createMeshHandle(String meshName, SubVoxelModelStruct subVoxelModelStruct) {

        FloatArrayList vertices = new FloatArrayList();
        ShortArrayList indices = new ShortArrayList();

        buildGeometry(subVoxelModelStruct, vertices, indices);

        VAOHandle templateVAOHandle = vaoManager.getVAOHandleFromVAOName(GeometrySetting.SUB_VOXEL_VAO);
        MeshHandle meshHandle = meshManager.createMeshHandle(meshName, templateVAOHandle, vertices, indices);

        SubVoxelMeshUtility.collectTiles(vertices.elements(), vertices.size(), meshHandle.getTiles());

        return meshHandle;
    }

    public MeshInstance createPocketMesh(Vector3Int size, String textureName) {

        FloatArrayList vertices = new FloatArrayList();
        ShortArrayList indices = new ShortArrayList();

        SubVoxelMeshUtility.buildPocket(
                size.x, size.y, size.z, resolveTile(textureName), minScratch, maxScratch, vertices, indices);

        return createMesh(vertices, indices);
    }

    public MeshInstance createMesh(FloatArrayList vertices, ShortArrayList indices) {

        VAOHandle templateVAOHandle = vaoManager.getVAOHandleFromVAOName(GeometrySetting.SUB_VOXEL_VAO);

        return meshManager.createMesh(templateVAOHandle, vertices, indices);
    }

    public void updateMesh(MeshInstance meshInstance, SubVoxelModelStruct subVoxelModelStruct) {

        FloatArrayList vertices = new FloatArrayList();
        ShortArrayList indices = new ShortArrayList();

        buildGeometry(subVoxelModelStruct, vertices, indices);

        meshManager.updateMesh(meshInstance, vertices, indices);
    }

    // Faces \\

    public void emitFace(
            int face,
            float[] min,
            float[] max,
            int tile,
            FloatArrayList vertices,
            ShortArrayList indices) {
        SubVoxelMeshUtility.emitFace(face, min, max, tile, vertices, indices);
    }

    public void emitQuad(
            int face,
            float[] corners,
            int tile,
            FloatArrayList vertices,
            ShortArrayList indices) {
        SubVoxelMeshUtility.emitCorners(face, corners, tile, vertices, indices);
    }

    public int resolveFace(int axis, boolean positive) {
        return SubVoxelMeshUtility.resolveFace(axis, positive);
    }

    public int getFaceNormal(int face, int axis) {
        return SubVoxelMeshUtility.getFaceNormal(face, axis);
    }

    public int getFaceAxis(int face) {
        return SubVoxelMeshUtility.resolveAxis(face);
    }

    // Raycast \\

    public boolean raycast(
            SubVoxelModelStruct subVoxelModelStruct,
            Vector3 origin,
            Vector3 direction,
            SubVoxelHitStruct subVoxelHitStruct) {
        return SubVoxelRaycastUtility.raycast(subVoxelModelStruct, origin, direction, subVoxelHitStruct);
    }

    // Format \\

    public boolean hasSubVoxels(ArpgObjectStruct meshArpg) {
        return SubVoxelArpgUtility.hasSubVoxels(meshArpg);
    }

    public SubVoxelModelStruct parseModel(ArpgObjectStruct meshArpg) {
        return SubVoxelArpgUtility.parse(meshArpg);
    }

    public ArpgObjectStruct toMeshArpg(SubVoxelModelStruct subVoxelModelStruct) {
        return SubVoxelArpgUtility.toMeshArpg(subVoxelModelStruct);
    }

    public SubVoxelModelStruct resolveModel(ArpgObjectStruct meshArpg) {
        return hasSubVoxels(meshArpg) ? parseModel(meshArpg) : null;
    }
}

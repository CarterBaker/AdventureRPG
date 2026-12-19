package application.bootstrap.geometrypipeline.dynamicgeometrymanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeMeshUtility;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeModelUtility;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeRasterUtility;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class TreeShapeMeshBranch extends BranchPackage {

    /*
     * Draws one tree shape whole, apart from any chunk, exactly as a chunk draws it in full: its wood laid on a grid
     * of its own and merged into quads, any wood a leaf cluster wholly hides left out, and every leaf cluster, in
     * blocks from the centre of its root. A shape whose grid would pass TREE_FULL_SHAPE_MAX_CELLS is drawn as a model
     * of itself instead, so a felled giant falls without holding the heap. A falling piece of tree and the editor's
     * tree preview are both drawn through here. Building a shape runs on any thread from per-thread scratch; uploading
     * it in the chunk vertex layout, cut into meshes before the mesh vertex limit, and disposing it are the main
     * thread's.
     */

    // Internal
    private SubVoxelManager subVoxelManager;
    private MeshManager meshManager;
    private VAOManager vaoManager;
    private TreeShapeMeshAsyncContainer treeShapeMeshAsyncContainer;
    private VAOHandle chunkVAOHandle;

    // Upload
    private int quadsPerMesh;
    private short[] quadIndexPattern;
    private FloatArrayList meshVertices;
    private ShortArrayList meshIndices;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.treeShapeMeshAsyncContainer = create(TreeShapeMeshAsyncContainer.class);

        // Upload
        this.quadsPerMesh = GeometrySetting.MESH_VERT_LIMIT / RenderSetting.QUAD_VERTEX_COUNT;
        this.quadIndexPattern = new short[quadsPerMesh * RenderSetting.QUAD_INDEX_COUNT];
        this.meshVertices = new FloatArrayList();
        this.meshIndices = new ShortArrayList();

        for (int quad = 0; quad < quadsPerMesh; quad++)
            for (int i = 0; i < RenderSetting.QUAD_INDEX_COUNT; i++)
                quadIndexPattern[quad * RenderSetting.QUAD_INDEX_COUNT + i] =
                        (short) (quad * RenderSetting.QUAD_VERTEX_COUNT + GeometrySetting.QUAD_INDEX_CORNERS[i]);
    }

    @Override
    protected void get() {

        this.subVoxelManager = get(SubVoxelManager.class);
        this.meshManager = get(MeshManager.class);
        this.vaoManager = get(VAOManager.class);
    }

    @Override
    protected void awake() {
        this.chunkVAOHandle = vaoManager.getVAOHandleFromVAOName(WorldSetting.CHUNK_VAO);
    }

    // Build \\

    public void buildShape(TreeShapeStruct treeShapeStruct, FloatArrayList bark, FloatArrayList leaves) {

        TreeShapeMeshAsyncContainer scratch = treeShapeMeshAsyncContainer.getInstance();

        try {
            buildShape(treeShapeStruct, scratch, bark, leaves);
        } finally {
            scratch.reset();
        }
    }

    private void buildShape(
            TreeShapeStruct treeShapeStruct,
            TreeShapeMeshAsyncContainer scratch,
            FloatArrayList bark,
            FloatArrayList leaves) {

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int margin = WorldSetting.TREE_GEOMETRY_MARGIN_BLOCKS;
        int rootX = (int) Math.ceil(-treeShapeStruct.getMinX()) + margin;
        int rootY = (int) Math.ceil(-treeShapeStruct.getMinY()) + margin;
        int rootZ = (int) Math.ceil(-treeShapeStruct.getMinZ()) + margin;
        int sizeX = (rootX + (int) Math.ceil(treeShapeStruct.getMaxX()) + margin) * resolution;
        int sizeY = (rootY + (int) Math.ceil(treeShapeStruct.getMaxY()) + margin) * resolution;
        int sizeZ = (rootZ + (int) Math.ceil(treeShapeStruct.getMaxZ()) + margin) * resolution;

        if ((long) sizeX * sizeY * sizeZ > WorldSetting.TREE_FULL_SHAPE_MAX_CELLS) {
            TreeModelUtility.emitShape(treeShapeStruct, 0f, 0f, 0f, scratch.treeModelStruct, bark, leaves);
            return;
        }

        scratch.partTreeHandles.add(treeShapeStruct.getTreeHandle());

        if (!treeShapeStruct.getNodes().isEmpty()) {

            float centerX = rootX + WorldSetting.TREE_ROOT_CENTER_BLOCKS;
            float centerZ = rootZ + WorldSetting.TREE_ROOT_CENTER_BLOCKS;

            TreeRasterUtility.rasterize(
                    treeShapeStruct, rootX, rootY, rootZ, 0, 0, 0, sizeX, sizeY, sizeZ, 0,
                    scratch.subVoxelGridStruct);
            subVoxelManager.meshGrid(scratch.subVoxelGridStruct, null, scratch.subVoxelQuadListStruct);
            TreeMeshUtility.collectHiders(
                    treeShapeStruct, centerX * resolution, rootY * resolution, centerZ * resolution, scratch.hiders);
            TreeMeshUtility.emitWood(
                    scratch.subVoxelGridStruct, scratch.subVoxelQuadListStruct, scratch.partTreeHandles,
                    scratch.hiders, -centerX, -rootY, -centerZ,
                    scratch.woodCorners, scratch.woodBounds, scratch.woodCell, bark);
        }

        TreeMeshUtility.emitLeaves(
                treeShapeStruct, 0f, 0f, 0f,
                -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE,
                Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, leaves);
    }

    // Upload \\

    public void uploadMeshes(FloatArrayList vertices, ObjectArrayList<MeshInstance> meshInstances) {

        int quadFloats = GeometrySetting.CHUNK_VERTEX_FLOAT_COUNT * RenderSetting.QUAD_VERTEX_COUNT;
        int quadCount = vertices.size() / quadFloats;

        for (int first = 0; first < quadCount; first += quadsPerMesh) {

            int count = Math.min(quadsPerMesh, quadCount - first);

            meshVertices.clear();
            meshVertices.addElements(0, vertices.elements(), first * quadFloats, count * quadFloats);
            meshIndices.clear();
            meshIndices.addElements(0, quadIndexPattern, 0, count * RenderSetting.QUAD_INDEX_COUNT);
            meshInstances.add(meshManager.createMesh(chunkVAOHandle, meshVertices, meshIndices));
        }
    }

    public void disposeMeshes(ObjectArrayList<MeshInstance> meshInstances) {

        for (int i = 0; i < meshInstances.size(); i++)
            meshManager.removeMesh(meshInstances.get(i));

        meshInstances.clear();
    }
}

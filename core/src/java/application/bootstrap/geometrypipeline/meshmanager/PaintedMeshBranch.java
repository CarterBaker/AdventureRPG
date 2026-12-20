package application.bootstrap.geometrypipeline.meshmanager;

import java.io.File;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.NormalUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class PaintedMeshBranch extends BranchPackage {

    /*
     * Builds the mesh a painted item is drawn with from the rigged mesh it was painted as in the mesh tools: every
     * face at its rest pose, a quad as two triangles fanned from its first corner and a triangle as one, each corner
     * carrying the face's flat normal, its own UV and the tile its face is textured with, in the painted item layout
     * every item material's painted twin reads. The item's shape, grip and contents still come from its sub-voxels;
     * only how it looks comes from here. The mesh is built the first time an item names it and registered under the
     * painted prefix, so one drawn copy serves every item naming the same painted mesh. Runs on the main thread.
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
    private IntArrayList faceTiles;
    private float[] corners;
    private float[] normal;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.meshDirectory = new File(EngineSetting.MESH_PATH);

        // Scratch
        this.vertices = new FloatArrayList();
        this.indices = new ShortArrayList();
        this.faceTiles = new IntArrayList();
        this.corners = new float[RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.AXIS_COUNT];
        this.normal = new float[EngineSetting.AXIS_COUNT];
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

        ArpgObjectStruct meshArpg = ArpgUtility.loadObject(ArpgUtility.resolveFile(meshDirectory, meshPath));

        if (!meshManager.isRiggedMesh(meshArpg))
            return throwException("Item '" + itemName + "' is painted with mesh '" + meshPath
                    + "', which is not a mesh made in the mesh tools.");

        RiggedMeshStruct riggedMeshStruct = meshManager.parseRiggedMesh(meshArpg, meshPath);
        int faceCount = riggedMeshStruct.getFaceCount();
        int vertexCount = faceCount * RenderSetting.QUAD_VERTEX_COUNT;

        if (vertexCount > GeometrySetting.MESH_VERT_LIMIT)
            return throwException("Item '" + itemName + "' is painted with mesh '" + meshPath + "', whose "
                    + vertexCount + " vertices pass the mesh limit of " + GeometrySetting.MESH_VERT_LIMIT + ".");

        vertices.clear();
        indices.clear();
        faceTiles.clear();
        vertices.ensureCapacity(vertexCount * ItemSetting.PAINTED_ITEM_VERTEX_STRIDE);
        indices.ensureCapacity(faceCount * RenderSetting.QUAD_INDEX_COUNT);
        faceTiles.ensureCapacity(faceCount);

        for (int face = 0; face < faceCount; face++) {

            int tile = textureManager.getTileIDFromTextureName(
                    riggedMeshStruct.getTextureName(riggedMeshStruct.getFaceTexture(face)));

            faceTiles.add(tile);
            writeFace(riggedMeshStruct, face, tile);
        }

        VAOHandle vaoHandle = vaoManager.getVAOHandleFromVAOName(ItemSetting.PAINTED_ITEM_VAO);
        MeshHandle meshHandle = meshManager.createMeshHandle(meshName, vaoHandle, vertices, indices);

        for (int i = 0; i < faceTiles.size(); i++)
            meshHandle.getTiles().add(faceTiles.getInt(i));

        return meshHandle;
    }

    private void writeFace(RiggedMeshStruct riggedMeshStruct, int face, int tile) {

        int base = vertices.size() / ItemSetting.PAINTED_ITEM_VERTEX_STRIDE;
        int cornerCount = riggedMeshStruct.getFaceCornerCount(face);

        resolveFaceNormal(riggedMeshStruct, face);

        for (int corner = 0; corner < cornerCount; corner++) {

            int vertex = riggedMeshStruct.getFaceVertex(face, corner);

            vertices.add(riggedMeshStruct.getX(vertex));
            vertices.add(riggedMeshStruct.getY(vertex));
            vertices.add(riggedMeshStruct.getZ(vertex));
            vertices.add(normal[EngineSetting.AXIS_X]);
            vertices.add(normal[EngineSetting.AXIS_Y]);
            vertices.add(normal[EngineSetting.AXIS_Z]);
            vertices.add(riggedMeshStruct.getFaceU(face, corner));
            vertices.add(riggedMeshStruct.getFaceV(face, corner));
            vertices.add(tile);
        }

        int indexCount = cornerCount == RenderSetting.TRIANGLE_VERTEX_COUNT
                ? GeometrySetting.TRIANGLE_INDEX_COUNT
                : RenderSetting.QUAD_INDEX_COUNT;

        for (int i = 0; i < indexCount; i++)
            indices.add((short) (base + GeometrySetting.QUAD_INDEX_CORNERS[i]));
    }

    private void resolveFaceNormal(RiggedMeshStruct riggedMeshStruct, int face) {

        for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {

            int vertex = riggedMeshStruct.getFaceVertex(face, corner);
            int offset = corner * EngineSetting.AXIS_COUNT;

            corners[offset] = riggedMeshStruct.getX(vertex);
            corners[offset + EngineSetting.AXIS_Y] = riggedMeshStruct.getY(vertex);
            corners[offset + EngineSetting.AXIS_Z] = riggedMeshStruct.getZ(vertex);
        }

        NormalUtility.resolveQuadNormal(corners, normal);
    }
}

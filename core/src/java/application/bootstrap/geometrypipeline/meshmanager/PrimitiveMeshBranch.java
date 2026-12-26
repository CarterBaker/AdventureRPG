package application.bootstrap.geometrypipeline.meshmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.renderpipeline.RenderSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class PrimitiveMeshBranch extends BranchPackage {

    /*
     * Builds the simple shared meshes other pipelines draw their instances on, each made the first time it is asked
     * for under the name it is asked by and looked up by that name after. A card is one quad whose corners run from
     * minus one to one across and up, every other float of its vertex layout zero, so any layout can stand a
     * billboard on it (the tree impostors' and the particles' cards). A ribbon is a strip of quads whose vertices run
     * from zero to one along it in pairs a side apart, for a shader to bend along a line. A sphere is a ball of
     * radius one, in rings of quads from pole to pole, for a shader to stretch.
     */

    // Internal
    private MeshManager meshManager;
    private VAOManager vaoManager;

    // Scratch
    private FloatArrayList vertices;
    private ShortArrayList indices;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.vertices = new FloatArrayList();
        this.indices = new ShortArrayList();
    }

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.vaoManager = get(VAOManager.class);
    }

    // Card \\

    public MeshHandle resolveCard(String meshName, String vaoName) {

        if (meshManager.hasMesh(meshName))
            return meshManager.getMeshHandleFromMeshName(meshName);

        VAOHandle vaoHandle = vaoManager.getVAOHandleFromVAOName(vaoName);
        int stride = vaoHandle.getVAOData().getVertStride();

        vertices.clear();
        indices.clear();
        addVertex(-1f, -1f, stride);
        addVertex(1f, -1f, stride);
        addVertex(1f, 1f, stride);
        addVertex(-1f, 1f, stride);
        addQuad(0);

        return meshManager.createMeshHandle(meshName, vaoHandle, vertices, indices);
    }

    // Ribbon \\

    public MeshHandle resolveRibbon(String meshName, String vaoName, int segments) {

        if (meshManager.hasMesh(meshName))
            return meshManager.getMeshHandleFromMeshName(meshName);

        VAOHandle vaoHandle = vaoManager.getVAOHandleFromVAOName(vaoName);
        int stride = vaoHandle.getVAOData().getVertStride();

        vertices.clear();
        indices.clear();

        for (int i = 0; i <= segments; i++) {

            float along = i / (float) segments;

            addVertex(along, -1f, stride);
            addVertex(along, 1f, stride);
        }

        for (int i = 0; i < segments; i++)
            addRibbonQuad(i * GeometrySetting.PRIMITIVE_RIBBON_VERTICES_PER_STEP);

        return meshManager.createMeshHandle(meshName, vaoHandle, vertices, indices);
    }

    // Sphere \\

    public MeshHandle resolveSphere(String meshName, String vaoName, int rings, int segments) {

        if (meshManager.hasMesh(meshName))
            return meshManager.getMeshHandleFromMeshName(meshName);

        VAOHandle vaoHandle = vaoManager.getVAOHandleFromVAOName(vaoName);
        int stride = vaoHandle.getVAOData().getVertStride();

        vertices.clear();
        indices.clear();

        for (int ring = 0; ring <= rings; ring++) {

            double down = Math.PI * ring / rings;
            float around = (float) Math.sin(down);

            for (int segment = 0; segment <= segments; segment++) {

                double turn = EngineSetting.FULL_TURN_RADIANS_DOUBLE * segment / segments;

                addVertex(around * (float) Math.cos(turn), (float) Math.cos(down), around * (float) Math.sin(turn),
                        stride);
            }
        }

        for (int ring = 0; ring < rings; ring++)
            for (int segment = 0; segment < segments; segment++)
                addGridQuad(ring * (segments + 1) + segment, segments + 1);

        return meshManager.createMeshHandle(meshName, vaoHandle, vertices, indices);
    }

    // Utility \\

    private void addVertex(float x, float y, int stride) {

        vertices.add(x);
        vertices.add(y);

        for (int pad = GeometrySetting.PRIMITIVE_VERTEX_POSITION_FLOATS; pad < stride; pad++)
            vertices.add(0f);
    }

    private void addVertex(float x, float y, float z, int stride) {

        vertices.add(x);
        vertices.add(y);
        vertices.add(z);

        for (int pad = EngineSetting.AXIS_COUNT; pad < stride; pad++)
            vertices.add(0f);
    }

    private void addGridQuad(int base, int row) {

        indices.add((short) base);
        indices.add((short) (base + 1));
        indices.add((short) (base + row + 1));
        indices.add((short) base);
        indices.add((short) (base + row + 1));
        indices.add((short) (base + row));
    }

    private void addQuad(int base) {
        for (int i = 0; i < RenderSetting.QUAD_INDEX_COUNT; i++)
            indices.add((short) (base + GeometrySetting.QUAD_INDEX_CORNERS[i]));
    }

    private void addRibbonQuad(int base) {
        for (int i = 0; i < RenderSetting.QUAD_INDEX_COUNT; i++)
            indices.add((short) (base + GeometrySetting.PRIMITIVE_RIBBON_QUAD_CORNERS[i]));
    }
}

package application.bootstrap.geometrypipeline.meshmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class ShapeMeshBranch extends BranchPackage {

    /*
     * Builds the solid shapes a surface is shown on: a sphere, a cube, a cylinder and a plane, each centred on the
     * origin within the shape radius, unwrapped so a material reads the right way round from outside with square
     * texels, and wound counter-clockwise seen from outside. Every vertex starts with position, normal and UV; any
     * further floats of the named layout are zero (the painted item layout's tile). Each call makes a new mesh of its
     * own for the caller to keep and remove, built through scratch lists this branch reuses.
     */

    // Internal
    private MeshManager meshManager;
    private VAOManager vaoManager;

    // Scratch
    private FloatArrayList vertices;
    private ShortArrayList indices;
    private int stride;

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

    // Shape \\

    public MeshInstance createShapeMesh(int shape, String vaoName) {

        VAOHandle vaoHandle = vaoManager.getVAOHandleFromVAOName(vaoName);

        this.stride = vaoHandle.getVAOData().getVertStride();
        vertices.clear();
        indices.clear();

        switch (shape) {
            case GeometrySetting.SHAPE_MESH_CUBE -> buildCube();
            case GeometrySetting.SHAPE_MESH_CYLINDER -> buildCylinder();
            case GeometrySetting.SHAPE_MESH_PLANE -> buildPlane();
            default -> buildSphere();
        }

        return meshManager.createMesh(vaoHandle, vertices, indices);
    }

    private void buildSphere() {

        int segments = GeometrySetting.SHAPE_MESH_SPHERE_SEGMENTS;
        int rings = GeometrySetting.SHAPE_MESH_SPHERE_RINGS;
        float radius = GeometrySetting.SHAPE_MESH_RADIUS;

        for (int r = 0; r <= rings; r++) {

            double theta = Math.PI * r / rings;

            for (int s = 0; s <= segments; s++) {

                double phi = EngineSetting.FULL_TURN_RADIANS_DOUBLE * s / segments;
                float nx = (float) (Math.sin(theta) * Math.cos(phi));
                float ny = (float) Math.cos(theta);
                float nz = (float) (-Math.sin(theta) * Math.sin(phi));

                addVertex(
                        nx * radius,
                        ny * radius,
                        nz * radius,
                        nx,
                        ny,
                        nz,
                        GeometrySetting.SHAPE_MESH_SPHERE_U_REPEAT * s / segments,
                        1f - (float) r / rings);
            }
        }

        addGrid(0, rings, segments);
    }

    private void buildCube() {

        float half = GeometrySetting.SHAPE_MESH_CUBE_HALF_EXTENT;
        int normal = GeometrySetting.SHAPE_MESH_FACE_NORMAL_OFFSET;
        int uAxis = GeometrySetting.SHAPE_MESH_FACE_U_AXIS_OFFSET;
        int vAxis = GeometrySetting.SHAPE_MESH_FACE_V_AXIS_OFFSET;

        for (int f = 0; f < GeometrySetting.SHAPE_MESH_CUBE_FACES.length; f++) {

            float[] face = GeometrySetting.SHAPE_MESH_CUBE_FACES[f];
            int base = toVertexCount();

            for (int c = 0; c < GeometrySetting.SHAPE_MESH_QUAD_CORNERS.length; c++) {

                float cu = GeometrySetting.SHAPE_MESH_QUAD_CORNERS[c][EngineSetting.AXIS_X];
                float cv = GeometrySetting.SHAPE_MESH_QUAD_CORNERS[c][EngineSetting.AXIS_Y];

                addVertex(
                        resolveFaceAxis(face, normal, uAxis, vAxis, EngineSetting.AXIS_X, cu, cv) * half,
                        resolveFaceAxis(face, normal, uAxis, vAxis, EngineSetting.AXIS_Y, cu, cv) * half,
                        resolveFaceAxis(face, normal, uAxis, vAxis, EngineSetting.AXIS_Z, cu, cv) * half,
                        face[normal + EngineSetting.AXIS_X],
                        face[normal + EngineSetting.AXIS_Y],
                        face[normal + EngineSetting.AXIS_Z],
                        (cu + 1f) * GeometrySetting.SHAPE_MESH_CAP_UV_MIDDLE,
                        (cv + 1f) * GeometrySetting.SHAPE_MESH_CAP_UV_MIDDLE);
            }

            addQuad(base);
        }
    }

    private float resolveFaceAxis(float[] face, int normal, int uAxis, int vAxis, int axis, float cu, float cv) {
        return face[normal + axis] + face[uAxis + axis] * cu + face[vAxis + axis] * cv;
    }

    private void buildCylinder() {

        int segments = GeometrySetting.SHAPE_MESH_CYLINDER_SEGMENTS;
        float radius = GeometrySetting.SHAPE_MESH_CYLINDER_RADIUS;
        float half = GeometrySetting.SHAPE_MESH_CYLINDER_HALF_HEIGHT;

        for (int r = 0; r <= 1; r++)
            for (int s = 0; s <= segments; s++) {

                double phi = EngineSetting.FULL_TURN_RADIANS_DOUBLE * s / segments;
                float nx = (float) Math.cos(phi);
                float nz = (float) -Math.sin(phi);

                addVertex(
                        nx * radius,
                        r == 0 ? half : -half,
                        nz * radius,
                        nx,
                        0f,
                        nz,
                        GeometrySetting.SHAPE_MESH_CYLINDER_U_REPEAT * s / segments,
                        1f - r);
            }

        addGrid(0, 1, segments);
        addCap(half, 1f);
        addCap(-half, -1f);
    }

    private void addCap(float y, float facing) {

        int segments = GeometrySetting.SHAPE_MESH_CYLINDER_SEGMENTS;
        float radius = GeometrySetting.SHAPE_MESH_CYLINDER_RADIUS;
        float middle = GeometrySetting.SHAPE_MESH_CAP_UV_MIDDLE;
        int center = toVertexCount();

        addVertex(0f, y, 0f, 0f, facing, 0f, middle, middle);

        for (int s = 0; s <= segments; s++) {

            double phi = EngineSetting.FULL_TURN_RADIANS_DOUBLE * s / segments;
            float x = (float) Math.cos(phi);
            float z = (float) -Math.sin(phi);

            addVertex(x * radius, y, z * radius, 0f, facing, 0f, middle + middle * x, middle - middle * z * facing);
        }

        for (int s = 0; s < segments; s++) {

            int rim = center + 1 + s;

            indices.add((short) center);
            indices.add((short) (facing > 0f ? rim : rim + 1));
            indices.add((short) (facing > 0f ? rim + 1 : rim));
        }
    }

    private void buildPlane() {

        float half = GeometrySetting.SHAPE_MESH_PLANE_HALF_EXTENT;

        for (int c = 0; c < GeometrySetting.SHAPE_MESH_QUAD_CORNERS.length; c++) {

            float cu = GeometrySetting.SHAPE_MESH_QUAD_CORNERS[c][EngineSetting.AXIS_X];
            float cv = GeometrySetting.SHAPE_MESH_QUAD_CORNERS[c][EngineSetting.AXIS_Y];

            addVertex(
                    cu * half,
                    0f,
                    -cv * half,
                    0f,
                    1f,
                    0f,
                    (cu + 1f) * GeometrySetting.SHAPE_MESH_CAP_UV_MIDDLE,
                    (cv + 1f) * GeometrySetting.SHAPE_MESH_CAP_UV_MIDDLE);
        }

        addQuad(0);
    }

    // Utility \\

    private void addGrid(int base, int rows, int columns) {

        int rowStride = columns + 1;

        for (int r = 0; r < rows; r++)
            for (int s = 0; s < columns; s++) {

                int top = base + r * rowStride + s;
                int bottom = top + rowStride;

                addQuad(top, bottom, bottom + 1, top + 1);
            }
    }

    private void addQuad(int base) {
        addQuad(
                base + GeometrySetting.QUAD_CORNER_FIRST,
                base + GeometrySetting.QUAD_CORNER_SECOND,
                base + GeometrySetting.QUAD_CORNER_THIRD,
                base + GeometrySetting.QUAD_CORNER_FOURTH);
    }

    private void addQuad(int a, int b, int c, int d) {

        indices.add((short) a);
        indices.add((short) b);
        indices.add((short) c);
        indices.add((short) c);
        indices.add((short) d);
        indices.add((short) a);
    }

    private void addVertex(float x, float y, float z, float nx, float ny, float nz, float u, float v) {

        vertices.add(x);
        vertices.add(y);
        vertices.add(z);
        vertices.add(nx);
        vertices.add(ny);
        vertices.add(nz);
        vertices.add(u);
        vertices.add(v);

        for (int pad = GeometrySetting.SHAPE_MESH_VERTEX_FLOATS; pad < stride; pad++)
            vertices.add(0f);
    }

    private int toVertexCount() {
        return vertices.size() / stride;
    }
}

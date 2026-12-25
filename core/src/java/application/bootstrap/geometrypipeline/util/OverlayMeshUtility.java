package application.bootstrap.geometrypipeline.util;

import application.bootstrap.geometrypipeline.GeometrySetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class OverlayMeshUtility extends EngineUtility {

    /*
     * Appends the screen-space overlay marks the editor viewports draw over a model or a sheet: a dot is one quad about
     * a point, a line one quad between two points, each corner carrying its own point, the point at the other end, its
     * offset in pixels across the mark and the mark's colour, for the overlay shader to widen into pixels after
     * projection. A dot's other end lies as far off as the marks about it, for the shader to fade a crowd of them, or
     * on it for a dot never faded. A surface vertex carries no offset at all, so the faces a caller indexes over such
     * vertices tint the model's own surface with the colours between them. A flat canvas passes zero for every depth.
     * Callers reserve their vertex and index lists once per rebuild and append into them.
     */

    // Marks \\

    public static void appendDot(
            FloatArrayList vertices,
            IntArrayList indices,
            float x,
            float y,
            float z,
            float half,
            float spacing,
            float[] color) {

        int base = vertices.size() / GeometrySetting.OVERLAY_MESH_VERTEX_FLOATS;

        putVertex(vertices, x, y, z, x + spacing, y, z, -half, -half, color);
        putVertex(vertices, x, y, z, x + spacing, y, z, half, -half, color);
        putVertex(vertices, x, y, z, x + spacing, y, z, half, half, color);
        putVertex(vertices, x, y, z, x + spacing, y, z, -half, half, color);
        putQuad(indices, base);
    }

    public static void appendLine(
            FloatArrayList vertices,
            IntArrayList indices,
            float ax,
            float ay,
            float az,
            float bx,
            float by,
            float bz,
            float half,
            float[] color) {

        int base = vertices.size() / GeometrySetting.OVERLAY_MESH_VERTEX_FLOATS;

        putVertex(vertices, ax, ay, az, bx, by, bz, half, 0f, color);
        putVertex(vertices, ax, ay, az, bx, by, bz, -half, 0f, color);
        putVertex(vertices, bx, by, bz, ax, ay, az, half, 0f, color);
        putVertex(vertices, bx, by, bz, ax, ay, az, -half, 0f, color);
        putQuad(indices, base);
    }

    // Surface \\

    public static void appendSurfaceVertex(FloatArrayList vertices, float x, float y, float z, float[] color) {
        putVertex(vertices, x, y, z, x, y, z, 0f, 0f, color);
    }

    // Utility \\

    private static void putVertex(
            FloatArrayList vertices,
            float x,
            float y,
            float z,
            float otherX,
            float otherY,
            float otherZ,
            float shapeX,
            float shapeY,
            float[] color) {

        vertices.add(x);
        vertices.add(y);
        vertices.add(z);
        vertices.add(otherX);
        vertices.add(otherY);
        vertices.add(otherZ);
        vertices.add(shapeX);
        vertices.add(shapeY);

        for (int i = 0; i < color.length; i++)
            vertices.add(color[i]);
    }

    private static void putQuad(IntArrayList indices, int base) {
        for (int i = 0; i < GeometrySetting.QUAD_INDEX_CORNERS.length; i++)
            indices.add(base + GeometrySetting.QUAD_INDEX_CORNERS[i]);
    }
}

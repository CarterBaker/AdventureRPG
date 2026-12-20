package application.bootstrap.geometrypipeline.subvoxelmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelQuadListStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class SubVoxelMeshUtility extends EngineUtility {

    /*
     * The item vertex format for sub-voxel surfaces. A model's cubes and walls are laid onto a sub-voxel grid and
     * meshed by SubVoxelGridMeshUtility like every other sub-voxel surface, so its faces merge across block
     * boundaries. A face carries only its part's tile ID, and the item shaders repeat the tile once per block of the
     * model grid, so a merged face keeps every texel. A pocket's open box is built here too, one quad per wall, and
     * emitFace is the one face writer every item-format sub-voxel mesh goes through, a vehicle's included: it reads
     * each corner from the face's corner table in the settings, so it allocates nothing.
     */

    // Model \\

    static void writeGrid(
            SubVoxelModelStruct subVoxelModelStruct,
            SubVoxelGridStruct subVoxelGridStruct,
            int[] position) {

        subVoxelGridStruct.clear();

        for (int z = 0; z < subVoxelModelStruct.getSizeZ(); z++)
            for (int y = 0; y < subVoxelModelStruct.getSizeY(); y++)
                for (int x = 0; x < subVoxelModelStruct.getSizeX(); x++) {

                    int part = subVoxelModelStruct.getCellPart(x, y, z);

                    if (part != EngineSetting.INDEX_NOT_FOUND)
                        subVoxelGridStruct.setPart(x, y, z, part);
                }

        for (int axis = 0; axis < GeometrySetting.SUB_VOXEL_AXIS_COUNT; axis++)
            writeWalls(subVoxelModelStruct, subVoxelGridStruct, axis, position);
    }

    private static void writeWalls(
            SubVoxelModelStruct subVoxelModelStruct,
            SubVoxelGridStruct subVoxelGridStruct,
            int axis,
            int[] position) {

        int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;

        for (int v = 0; v < subVoxelModelStruct.getSize(vAxis); v++)
            for (int u = 0; u < subVoxelModelStruct.getSize(uAxis); u++)
                for (int plane = 0; plane <= subVoxelModelStruct.getSize(axis); plane++) {

                    position[axis] = plane;
                    position[uAxis] = u;
                    position[vAxis] = v;

                    int part = subVoxelModelStruct.getWallPart(
                            axis, position[EngineSetting.AXIS_X], position[EngineSetting.AXIS_Y],
                            position[EngineSetting.AXIS_Z]);

                    if (part != EngineSetting.INDEX_NOT_FOUND)
                        subVoxelGridStruct.setWall(
                                axis, position[EngineSetting.AXIS_X], position[EngineSetting.AXIS_Y],
                                position[EngineSetting.AXIS_Z], part);
                }
    }

    // Quads \\

    static void emitQuads(
            SubVoxelQuadListStruct subVoxelQuadListStruct,
            int first,
            int last,
            int[] partTiles,
            float[] minScratch,
            float[] maxScratch,
            FloatArrayList vertices,
            ShortArrayList indices) {

        vertices.ensureCapacity(vertices.size()
                + (last - first) * RenderSetting.QUAD_VERTEX_COUNT * GeometrySetting.SUB_VOXEL_VERTEX_STRIDE);
        indices.ensureCapacity(indices.size() + (last - first) * RenderSetting.QUAD_INDEX_COUNT);

        for (int quad = first; quad < last; quad++) {

            resolveQuadBounds(subVoxelQuadListStruct, quad, minScratch, maxScratch);
            emitFace(
                    subVoxelQuadListStruct.getFace(quad), minScratch, maxScratch,
                    partTiles[subVoxelQuadListStruct.getPart(quad)], vertices, indices);
        }
    }

    // Pocket \\

    static void buildPocket(
            int sizeX,
            int sizeY,
            int sizeZ,
            int tile,
            float[] min,
            float[] max,
            FloatArrayList vertices,
            ShortArrayList indices) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        for (int face = 0; face < GeometrySetting.SUB_VOXEL_FACE_COUNT; face++) {

            int axis = resolveAxis(face);

            if (axis == EngineSetting.AXIS_Y && GeometrySetting.SUB_VOXEL_FACE_NORMALS[face][axis] < 0)
                continue;

            min[EngineSetting.AXIS_X] = 0f;
            min[EngineSetting.AXIS_Y] = 0f;
            min[EngineSetting.AXIS_Z] = 0f;
            max[EngineSetting.AXIS_X] = sizeX / resolution;
            max[EngineSetting.AXIS_Y] = sizeY / resolution;
            max[EngineSetting.AXIS_Z] = sizeZ / resolution;

            float plane = GeometrySetting.SUB_VOXEL_FACE_NORMALS[face][axis] > 0 ? 0f : max[axis];

            min[axis] = plane;
            max[axis] = plane;

            emitFace(face, min, max, tile, vertices, indices);
        }
    }

    // Emit \\

    static void emitFace(
            int face,
            float[] min,
            float[] max,
            int tile,
            FloatArrayList vertices,
            ShortArrayList indices) {

        int baseVertex = vertices.size() / GeometrySetting.SUB_VOXEL_VERTEX_STRIDE;
        int[] cornerTable = GeometrySetting.SUB_VOXEL_FACE_CORNERS[face];

        for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {

            int base = corner * EngineSetting.AXIS_COUNT;

            putVertex(
                    vertices,
                    resolveCorner(cornerTable, base, EngineSetting.AXIS_X, min, max),
                    resolveCorner(cornerTable, base, EngineSetting.AXIS_Y, min, max),
                    resolveCorner(cornerTable, base, EngineSetting.AXIS_Z, min, max),
                    face, tile);
        }

        emitIndices(baseVertex, indices);
    }

    static void emitCorners(
            int face,
            float[] corners,
            int tile,
            FloatArrayList vertices,
            ShortArrayList indices) {

        int baseVertex = vertices.size() / GeometrySetting.SUB_VOXEL_VERTEX_STRIDE;

        for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {

            int base = corner * EngineSetting.AXIS_COUNT;

            putVertex(
                    vertices,
                    corners[base + EngineSetting.AXIS_X],
                    corners[base + EngineSetting.AXIS_Y],
                    corners[base + EngineSetting.AXIS_Z],
                    face, tile);
        }

        emitIndices(baseVertex, indices);
    }

    static void resolveCorners(int face, float[] min, float[] max, float[] corners) {

        int[] cornerTable = GeometrySetting.SUB_VOXEL_FACE_CORNERS[face];

        for (int i = 0; i < cornerTable.length; i++)
            corners[i] = resolveCorner(cornerTable, i - i % EngineSetting.AXIS_COUNT, i % EngineSetting.AXIS_COUNT,
                    min, max);
    }

    private static float resolveCorner(int[] cornerTable, int base, int axis, float[] min, float[] max) {
        return cornerTable[base + axis] == 0 ? min[axis] : max[axis];
    }

    private static void emitIndices(int baseVertex, ShortArrayList indices) {
        for (int i = 0; i < RenderSetting.QUAD_INDEX_COUNT; i++)
            indices.add((short) (baseVertex + GeometrySetting.QUAD_INDEX_CORNERS[i]));
    }

    static void resolveQuadBounds(SubVoxelQuadListStruct subVoxelQuadListStruct, int quad, float[] min, float[] max) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;
        int axis = resolveAxis(subVoxelQuadListStruct.getFace(quad));
        int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;

        min[axis] = subVoxelQuadListStruct.getPlane(quad) * scale;
        max[axis] = min[axis];
        min[uAxis] = subVoxelQuadListStruct.getU(quad) * scale;
        max[uAxis] = (subVoxelQuadListStruct.getU(quad) + subVoxelQuadListStruct.getWidth(quad)) * scale;
        min[vAxis] = subVoxelQuadListStruct.getV(quad) * scale;
        max[vAxis] = (subVoxelQuadListStruct.getV(quad) + subVoxelQuadListStruct.getHeight(quad)) * scale;
    }

    private static void putVertex(
            FloatArrayList vertices,
            float x,
            float y,
            float z,
            int face,
            int tile) {

        vertices.add(x);
        vertices.add(y);
        vertices.add(z);
        vertices.add(face);
        vertices.add(tile);
    }

    // Tiles \\

    public static void collectTiles(float[] vertices, int length, TextureTileSetStruct textureTileSetStruct) {

        int stride = GeometrySetting.SUB_VOXEL_VERTEX_STRIDE;

        for (int v = GeometrySetting.SUB_VOXEL_TILE_OFFSET; v < length; v += stride)
            textureTileSetStruct.add((int) vertices[v]);
    }

    // Utility \\

    public static int getFaceNormal(int face, int axis) {
        return GeometrySetting.SUB_VOXEL_FACE_NORMALS[face][axis];
    }

    static int resolveFace(int axis, boolean positive) {
        return GeometrySetting.SUB_VOXEL_AXIS_FACES[axis][positive ? 1 : 0];
    }

    public static int resolveAxis(int face) {
        return GeometrySetting.SUB_VOXEL_FACE_AXES[face];
    }
}

package application.bootstrap.geometrypipeline.dynamicgeometrymanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometry.MacroStandInStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.MacroTerrainUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class MacroMeshBranch extends BranchPackage {

    /*
     * Meshes the distant terrain's tiles from a sampled lattice of ground heights and packed top and slope colors.
     * A tile that is one flat surface of one color collapses to a single quad; any other becomes one indexed grid
     * with every lattice point shared between its cells. Each outer edge hangs a skirt one cell deep below the
     * tile's lowest point, so neighbours sampled at different resolutions never open a crack between them. Positions
     * are tile-local, placed by the macro's own position UBO, and the colors ride as two exact packed floats. A
     * raised layer (the canopy over the woods, or what settlements stand above the land) is a grid of its own where
     * every raised lattice point stands its height above the ground in its own colors and every other one sinks
     * below it, and only a cell with a raised corner is drawn, so a forest's edge breaks off in jagged slopes. Tree
     * stand-ins are copied in whole, every crown before any trunk, so a tile crowded past what one mesh can index
     * gives up trunks before crowns. Ground, canopy and settlements yield wherever they lie once the chunk grid draws
     * them. The open water plane is one grid of tiles under the distant terrain, leaving out every tile the chunk
     * grid covers. Runs on any thread and holds nothing between calls.
     */

    // Land \\

    public void assembleLand(
            int cellsPerSide,
            float[] heightBlocks,
            float[] topColors,
            float[] sideColors,
            float minHeightBlocks,
            FloatArrayList vertices,
            ShortArrayList indices) {

        vertices.clear();
        indices.clear();

        int sampleCount = (cellsPerSide + 1) * (cellsPerSide + 1);
        int stride = isUniform(sampleCount, heightBlocks, topColors, sideColors) ? cellsPerSide : 1;

        assembleGrid(cellsPerSide, stride, heightBlocks, topColors, sideColors, minHeightBlocks, vertices, indices);
    }

    private boolean isUniform(int sampleCount, float[] heightBlocks, float[] topColors, float[] sideColors) {

        for (int i = 1; i < sampleCount; i++)
            if (heightBlocks[i] != heightBlocks[0] || topColors[i] != topColors[0] || sideColors[i] != sideColors[0])
                return false;

        return true;
    }

    private void assembleGrid(
            int latticeCellsPerSide,
            int stride,
            float[] heightBlocks,
            float[] topColors,
            float[] sideColors,
            float minHeightBlocks,
            FloatArrayList vertices,
            ShortArrayList indices) {

        int samplesPerSide = latticeCellsPerSide + 1;
        int cellsPerSide = latticeCellsPerSide / stride;
        int cornersPerSide = cellsPerSide + 1;
        float cellSizeBlocks = (float) WorldSetting.MACRO_TILE_SIZE_BLOCKS / cellsPerSide;
        float skirtBottom = minHeightBlocks - cellSizeBlocks * GeometrySetting.MACRO_SKIRT_DEPTH_CELLS;
        int edgeCount = cellsPerSide * GeometrySetting.MACRO_TILE_EDGE_COUNT;

        vertices.ensureCapacity((cornersPerSide * cornersPerSide + edgeCount * GeometrySetting.MACRO_SKIRT_VERTICES)
                * GeometrySetting.MACRO_VERTEX_FLOAT_COUNT);
        indices.ensureCapacity((cellsPerSide * cellsPerSide + edgeCount) * RenderSetting.QUAD_INDEX_COUNT);

        for (int z = 0; z < cornersPerSide; z++)
            for (int x = 0; x < cornersPerSide; x++) {

                int sample = z * stride * samplesPerSide + x * stride;

                pushVertex(
                        vertices, x * cellSizeBlocks, heightBlocks[sample], z * cellSizeBlocks,
                        topColors[sample], sideColors[sample], WorldSetting.MACRO_COVER_OWN_CHUNK);
            }

        for (int z = 0; z < cellsPerSide; z++)
            for (int x = 0; x < cellsPerSide; x++) {

                int corner = z * cornersPerSide + x;
                int cornerAbove = corner + cornersPerSide;

                pushQuad(indices, corner, corner + 1, cornerAbove, cornerAbove + 1);

                if (z == 0)
                    pushSkirt(vertices, indices, corner, corner + 1, skirtBottom);

                if (z == cellsPerSide - 1)
                    pushSkirt(vertices, indices, cornerAbove + 1, cornerAbove, skirtBottom);

                if (x == 0)
                    pushSkirt(vertices, indices, cornerAbove, corner, skirtBottom);

                if (x == cellsPerSide - 1)
                    pushSkirt(vertices, indices, corner + 1, cornerAbove + 1, skirtBottom);
            }
    }

    private void pushSkirt(FloatArrayList vertices, ShortArrayList indices, int top, int topNext, float bottom) {

        int base = vertices.size() / GeometrySetting.MACRO_VERTEX_FLOAT_COUNT;

        pushDroppedVertex(vertices, top, bottom);
        pushDroppedVertex(vertices, topNext, bottom);
        pushQuad(indices, base, base + 1, top, topNext);
    }

    private void pushDroppedVertex(FloatArrayList vertices, int vertex, float bottom) {

        int offset = vertex * GeometrySetting.MACRO_VERTEX_FLOAT_COUNT;

        pushVertex(
                vertices,
                vertices.getFloat(offset + GeometrySetting.MACRO_VERTEX_X),
                bottom,
                vertices.getFloat(offset + GeometrySetting.MACRO_VERTEX_Z),
                vertices.getFloat(offset + GeometrySetting.MACRO_VERTEX_TOP_COLOR),
                vertices.getFloat(offset + GeometrySetting.MACRO_VERTEX_SIDE_COLOR),
                vertices.getFloat(offset + GeometrySetting.MACRO_VERTEX_COVER));
    }

    // Raised \\

    public void assembleRaised(
            int cellsPerSide,
            float[] heightBlocks,
            float[] topColors,
            float[] sideColors,
            float[] raisedHeights,
            float[] raisedTopColors,
            float[] raisedSideColors,
            int raisedCount,
            float sinkBlocks,
            FloatArrayList vertices,
            ShortArrayList indices) {

        if (raisedCount == 0)
            return;

        int samplesPerSide = cellsPerSide + 1;
        float cellSizeBlocks = (float) WorldSetting.MACRO_TILE_SIZE_BLOCKS / cellsPerSide;
        int base = vertices.size() / GeometrySetting.MACRO_VERTEX_FLOAT_COUNT;

        for (int z = 0; z < samplesPerSide; z++)
            for (int x = 0; x < samplesPerSide; x++) {

                int sample = z * samplesPerSide + x;
                boolean raised = raisedHeights[sample] > 0f;

                pushVertex(
                        vertices,
                        x * cellSizeBlocks,
                        raised ? heightBlocks[sample] + raisedHeights[sample] : heightBlocks[sample] - sinkBlocks,
                        z * cellSizeBlocks,
                        raised ? raisedTopColors[sample] : topColors[sample],
                        raised ? raisedSideColors[sample] : sideColors[sample],
                        WorldSetting.MACRO_COVER_OWN_CHUNK);
            }

        for (int z = 0; z < cellsPerSide; z++)
            for (int x = 0; x < cellsPerSide; x++) {

                int corner = z * samplesPerSide + x;
                int cornerAbove = corner + samplesPerSide;

                if (raisedHeights[corner] <= 0f
                        && raisedHeights[corner + 1] <= 0f
                        && raisedHeights[cornerAbove] <= 0f
                        && raisedHeights[cornerAbove + 1] <= 0f)
                    continue;

                pushQuad(indices, base + corner, base + corner + 1, base + cornerAbove, base + cornerAbove + 1);
            }
    }

    // Stand-Ins \\

    public void assembleStandIns(
            MacroStandInStruct crownMacroStandInStruct,
            MacroStandInStruct trunkMacroStandInStruct,
            FloatArrayList vertices,
            ShortArrayList indices) {

        vertices.ensureCapacity(vertices.size() + crownMacroStandInStruct.getVertices().size()
                + trunkMacroStandInStruct.getVertices().size());
        indices.ensureCapacity(indices.size() + crownMacroStandInStruct.getIndices().size()
                + trunkMacroStandInStruct.getIndices().size());

        if (pushShapes(crownMacroStandInStruct, vertices, indices))
            pushShapes(trunkMacroStandInStruct, vertices, indices);
    }

    private boolean pushShapes(MacroStandInStruct macroStandInStruct, FloatArrayList vertices, ShortArrayList indices) {

        float[] shapeVertices = macroStandInStruct.getVertices().elements();
        ShortArrayList shapeIndices = macroStandInStruct.getIndices();
        int vertexCursor = 0;
        int indexCursor = 0;

        for (int shape = 0; shape < macroStandInStruct.getShapeCount(); shape++) {

            int vertexCount = macroStandInStruct.getShapeVertexCount(shape);
            int indexCount = macroStandInStruct.getShapeIndexCount(shape);
            int base = vertices.size() / GeometrySetting.MACRO_VERTEX_FLOAT_COUNT;

            if (base + vertexCount > GeometrySetting.MESH_VERT_LIMIT)
                return false;

            vertices.addElements(
                    vertices.size(), shapeVertices, vertexCursor * GeometrySetting.MACRO_VERTEX_FLOAT_COUNT,
                    vertexCount * GeometrySetting.MACRO_VERTEX_FLOAT_COUNT);

            for (int index = 0; index < indexCount; index++)
                indices.add((short) (base + shapeIndices.getShort(indexCursor + index)));

            vertexCursor += vertexCount;
            indexCursor += indexCount;
        }

        return true;
    }

    // Water Plane \\

    public void assembleWaterPlane(int renderDistance, FloatArrayList vertices, ShortArrayList indices) {

        int tilesPerSide = WorldSetting.MACRO_WATER_MASK_TILES;
        int macroChunkSize = EngineSetting.MACRO_CHUNK_SIZE;
        int reachChunks = WorldSetting.MACRO_RING_REACH_TILES * macroChunkSize;
        int cornersPerSide = tilesPerSide + 1;
        float cellSizeBlocks = WorldSetting.MACRO_TILE_SIZE_BLOCKS;
        float originBlocks = -reachChunks * EngineSetting.CHUNK_SIZE;
        int settledHalf = MacroTerrainUtility.resolveSettledHalf(renderDistance);
        float settledRadiusSq = MacroTerrainUtility.resolveSettledRadiusSq(renderDistance);

        vertices.clear();
        indices.clear();

        for (int z = 0; z < cornersPerSide; z++)
            for (int x = 0; x < cornersPerSide; x++) {
                vertices.add(originBlocks + x * cellSizeBlocks);
                vertices.add(originBlocks + z * cellSizeBlocks);
            }

        for (int z = 0; z < tilesPerSide; z++)
            for (int x = 0; x < tilesPerSide; x++) {

                if (MacroTerrainUtility.isCoveredByChunkGrid(
                        x * macroChunkSize - reachChunks, z * macroChunkSize - reachChunks, macroChunkSize,
                        settledHalf, settledRadiusSq))
                    continue;

                int corner = z * cornersPerSide + x;

                pushQuad(indices, corner, corner + 1, corner + cornersPerSide, corner + cornersPerSide + 1);
            }
    }

    // Utility \\

    private void pushVertex(
            FloatArrayList vertices,
            float x,
            float y,
            float z,
            float topColor,
            float sideColor,
            float cover) {

        vertices.add(x);
        vertices.add(y);
        vertices.add(z);
        vertices.add(topColor);
        vertices.add(sideColor);
        vertices.add(cover);
    }

    private void pushQuad(ShortArrayList indices, int low, int lowNext, int high, int highNext) {

        indices.add((short) low);
        indices.add((short) high);
        indices.add((short) lowNext);
        indices.add((short) lowNext);
        indices.add((short) high);
        indices.add((short) highNext);
    }
}

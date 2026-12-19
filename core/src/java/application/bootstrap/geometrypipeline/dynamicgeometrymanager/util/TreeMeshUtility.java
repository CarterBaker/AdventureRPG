package application.bootstrap.geometrypipeline.dynamicgeometrymanager.util;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelQuadListStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelMeshUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public final class TreeMeshUtility extends EngineUtility {

    /*
     * Writes tree geometry in the chunk vertex layout, for the chunk mesher
     * and a falling tree alike. Wood is the merged quads of a sub-voxel grid:
     * each vertex carries its face, its place on the quad and the quad's size
     * in sub-voxels, and how each of the quad's four edges meets the wood
     * beyond it — rounding over an outer edge, folding into an inner one, or
     * running on flat — so the bark shader can bevel the square wood round and
     * shade its creases. Each edge is read along its whole length from the
     * grid and takes the kind most of it is. A quad lying wholly inside a leaf
     * cluster, within the smallest the clump's lumps ever shrink it to, can
     * never be seen and is left out, so the twigs a crown hides cost nothing.
     * A leaf cluster is a sheaf of leaf cards through its centre: upright
     * cards turned evenly about it from a start its seed rolls, and one level
     * card across it. Each vertex carries the way to the cluster's centre, its
     * radii, its seed and its corner on the card, so the leaf shader cuts the
     * transparent sprigs out of each card and rounds the sheaf's light into a
     * dome, and the wind carries the whole sheaf as one. A coarser tier draws
     * its wood as boxes of bark rounded at their upright edges, capped where
     * their ends show. Positions are in blocks in the caller's frame.
     */

    // Wood \\

    public static void emitWood(
            SubVoxelGridStruct subVoxelGridStruct,
            SubVoxelQuadListStruct subVoxelQuadListStruct,
            ObjectArrayList<TreeHandle> partSpecies,
            FloatArrayList hiders,
            float originX,
            float originY,
            float originZ,
            float[] corners,
            float[] bounds,
            int[] cell,
            FloatArrayList out) {
        for (int quad = 0; quad < subVoxelQuadListStruct.size(); quad++) {

            resolveWoodCorners(subVoxelQuadListStruct, quad, corners, bounds);

            if (isHidden(corners, bounds, hiders))
                continue;

            int part = subVoxelQuadListStruct.getPart(quad);
            TreeHandle treeHandle = partSpecies.get(part / WorldSetting.TREE_WOOD_PART_COUNT);
            int woodPart = part % WorldSetting.TREE_WOOD_PART_COUNT;
            int tile = treeHandle.getPartTiles()[woodPart];
            float color = treeHandle.getPartColors()[woodPart];
            int face = subVoxelQuadListStruct.getFace(quad);
            int edges = resolveEdges(subVoxelGridStruct, subVoxelQuadListStruct, quad, cell);
            float meta = face | edges << WorldSetting.TREE_META_EDGE_SHIFT;

            for (int vertex = 0; vertex < RenderSetting.QUAD_VERTEX_COUNT; vertex++) {

                int corner = vertex * EngineSetting.AXIS_COUNT;
                float localU = isHighU(vertex) ? subVoxelQuadListStruct.getWidth(quad) : 0f;
                float localV = isHighV(vertex) ? subVoxelQuadListStruct.getHeight(quad) : 0f;

                out.add(originX + corners[corner + EngineSetting.AXIS_X] * EngineSetting.SUB_VOXEL_SIZE);
                out.add(originY + corners[corner + EngineSetting.AXIS_Y] * EngineSetting.SUB_VOXEL_SIZE);
                out.add(originZ + corners[corner + EngineSetting.AXIS_Z] * EngineSetting.SUB_VOXEL_SIZE);
                out.add(tile);
                addPadding(out, WorldSetting.TREE_TILE_PADDING_FLOATS);
                out.add(meta);
                out.add(color);
                out.add(localU);
                out.add(localV);
                out.add(subVoxelQuadListStruct.getWidth(quad));
                out.add(subVoxelQuadListStruct.getHeight(quad));
                addPadding(out, WorldSetting.TREE_WOOD_PADDING_FLOATS);
            }
        }
    }

    public static void emitWoodBox(
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            int tile,
            float color,
            boolean capped,
            float[] scratch,
            FloatArrayList out) {

        int min = 0;
        int size = min + EngineSetting.AXIS_COUNT;
        int corner = size + EngineSetting.AXIS_COUNT;

        scratch[min + EngineSetting.AXIS_X] = minX;
        scratch[min + EngineSetting.AXIS_Y] = minY;
        scratch[min + EngineSetting.AXIS_Z] = minZ;
        scratch[size + EngineSetting.AXIS_X] = (maxX - minX) * EngineSetting.SUB_VOXEL_RESOLUTION;
        scratch[size + EngineSetting.AXIS_Y] = (maxY - minY) * EngineSetting.SUB_VOXEL_RESOLUTION;
        scratch[size + EngineSetting.AXIS_Z] = (maxZ - minZ) * EngineSetting.SUB_VOXEL_RESOLUTION;

        for (int face = 0; face < GeometrySetting.SUB_VOXEL_FACE_COUNT; face++) {

            int axis = SubVoxelMeshUtility.resolveAxis(face);

            if (axis == EngineSetting.AXIS_Y && !capped)
                continue;

            int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
            int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;
            float width = scratch[size + uAxis];
            float height = scratch[size + vAxis];
            int uEdge = resolveBoxEdge(uAxis, capped);
            int vEdge = resolveBoxEdge(vAxis, capped);
            int edges = uEdge
                    | uEdge << WorldSetting.TREE_EDGE_HIGH_U_SHIFT
                    | vEdge << WorldSetting.TREE_EDGE_LOW_V_SHIFT
                    | vEdge << WorldSetting.TREE_EDGE_HIGH_V_SHIFT;
            float meta = face | edges << WorldSetting.TREE_META_EDGE_SHIFT;

            scratch[corner + axis] = SubVoxelMeshUtility.getFaceNormal(face, axis) > 0 ? scratch[size + axis] : 0f;

            for (int vertex = 0; vertex < RenderSetting.QUAD_VERTEX_COUNT; vertex++) {

                float localU = isHighU(vertex) ? width : 0f;
                float localV = isHighV(vertex) ? height : 0f;

                scratch[corner + uAxis] = localU;
                scratch[corner + vAxis] = localV;

                out.add(scratch[min + EngineSetting.AXIS_X]
                        + scratch[corner + EngineSetting.AXIS_X] * EngineSetting.SUB_VOXEL_SIZE);
                out.add(scratch[min + EngineSetting.AXIS_Y]
                        + scratch[corner + EngineSetting.AXIS_Y] * EngineSetting.SUB_VOXEL_SIZE);
                out.add(scratch[min + EngineSetting.AXIS_Z]
                        + scratch[corner + EngineSetting.AXIS_Z] * EngineSetting.SUB_VOXEL_SIZE);
                out.add(tile);
                addPadding(out, WorldSetting.TREE_TILE_PADDING_FLOATS);
                out.add(meta);
                out.add(color);
                out.add(localU);
                out.add(localV);
                out.add(width);
                out.add(height);
                addPadding(out, WorldSetting.TREE_WOOD_PADDING_FLOATS);
            }
        }
    }

    private static int resolveBoxEdge(int axis, boolean capped) {
        return axis == EngineSetting.AXIS_Y && !capped ? WorldSetting.TREE_EDGE_FLAT : WorldSetting.TREE_EDGE_CONVEX;
    }

    private static void resolveWoodCorners(
            SubVoxelQuadListStruct subVoxelQuadListStruct,
            int quad,
            float[] corners,
            float[] bounds) {

        int axis = SubVoxelMeshUtility.resolveAxis(subVoxelQuadListStruct.getFace(quad));
        int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;
        int lowU = subVoxelQuadListStruct.getU(quad);
        int lowV = subVoxelQuadListStruct.getV(quad);
        int highU = lowU + subVoxelQuadListStruct.getWidth(quad);
        int highV = lowV + subVoxelQuadListStruct.getHeight(quad);

        for (int vertex = 0; vertex < RenderSetting.QUAD_VERTEX_COUNT; vertex++) {

            int corner = vertex * EngineSetting.AXIS_COUNT;

            corners[corner + axis] = subVoxelQuadListStruct.getPlane(quad);
            corners[corner + uAxis] = isHighU(vertex) ? highU : lowU;
            corners[corner + vAxis] = isHighV(vertex) ? highV : lowV;
        }

        bounds[axis] = subVoxelQuadListStruct.getPlane(quad);
        bounds[uAxis] = lowU;
        bounds[vAxis] = lowV;
        bounds[EngineSetting.AXIS_COUNT + axis] = subVoxelQuadListStruct.getPlane(quad);
        bounds[EngineSetting.AXIS_COUNT + uAxis] = highU;
        bounds[EngineSetting.AXIS_COUNT + vAxis] = highV;
    }

    private static boolean isHighU(int vertex) {
        return vertex == 1 || vertex == GeometrySetting.QUAD_CORNER_THIRD;
    }

    private static boolean isHighV(int vertex) {
        return vertex >= GeometrySetting.QUAD_CORNER_THIRD;
    }

    // Edges \\

    private static int resolveEdges(
            SubVoxelGridStruct subVoxelGridStruct,
            SubVoxelQuadListStruct subVoxelQuadListStruct,
            int quad,
            int[] cell) {

        int face = subVoxelQuadListStruct.getFace(quad);
        int axis = SubVoxelMeshUtility.resolveAxis(face);
        int normal = SubVoxelMeshUtility.getFaceNormal(face, axis);
        int solid = normal > 0 ? subVoxelQuadListStruct.getPlane(quad) - 1 : subVoxelQuadListStruct.getPlane(quad);
        int u = subVoxelQuadListStruct.getU(quad);
        int v = subVoxelQuadListStruct.getV(quad);
        int width = subVoxelQuadListStruct.getWidth(quad);
        int height = subVoxelQuadListStruct.getHeight(quad);

        int lowU = classifyEdge(subVoxelGridStruct, axis, solid, normal, true, u - 1, v, height, cell);
        int highU = classifyEdge(subVoxelGridStruct, axis, solid, normal, true, u + width, v, height, cell);
        int lowV = classifyEdge(subVoxelGridStruct, axis, solid, normal, false, v - 1, u, width, cell);
        int highV = classifyEdge(subVoxelGridStruct, axis, solid, normal, false, v + height, u, width, cell);

        return lowU
                | highU << WorldSetting.TREE_EDGE_HIGH_U_SHIFT
                | lowV << WorldSetting.TREE_EDGE_LOW_V_SHIFT
                | highV << WorldSetting.TREE_EDGE_HIGH_V_SHIFT;
    }

    private static int classifyEdge(
            SubVoxelGridStruct subVoxelGridStruct,
            int axis,
            int solid,
            int normal,
            boolean alongV,
            int across,
            int from,
            int length,
            int[] cell) {

        int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;
        int convex = 0;
        int concave = 0;

        for (int step = 0; step < length; step++) {

            cell[axis] = solid;
            cell[alongV ? uAxis : vAxis] = across;
            cell[alongV ? vAxis : uAxis] = from + step;

            if (!subVoxelGridStruct.isFilled(cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                    cell[EngineSetting.AXIS_Z])) {
                convex++;
                continue;
            }

            cell[axis] = solid + normal;

            if (subVoxelGridStruct.isFilled(cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                    cell[EngineSetting.AXIS_Z]))
                concave++;
        }

        int flat = length - convex - concave;

        if (convex >= concave && convex >= flat)
            return WorldSetting.TREE_EDGE_CONVEX;

        return concave >= flat ? WorldSetting.TREE_EDGE_CONCAVE : WorldSetting.TREE_EDGE_FLAT;
    }

    // Hiders \\

    public static void collectHiders(
            TreeShapeStruct treeShapeStruct,
            float rootX,
            float rootY,
            float rootZ,
            FloatArrayList hiders) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        for (int leaf = 0; leaf < treeShapeStruct.getLeafCount(); leaf++) {
            hiders.add(rootX + treeShapeStruct.getLeafX(leaf) * resolution);
            hiders.add(rootY + treeShapeStruct.getLeafY(leaf) * resolution);
            hiders.add(rootZ + treeShapeStruct.getLeafZ(leaf) * resolution);
            hiders.add(treeShapeStruct.getLeafRadiusH(leaf) * resolution * WorldSetting.TREE_LEAF_HIDE_SHARE);
            hiders.add(treeShapeStruct.getLeafRadiusV(leaf) * resolution * WorldSetting.TREE_LEAF_HIDE_SHARE);
        }
    }

    private static boolean isHidden(float[] corners, float[] bounds, FloatArrayList hiders) {

        float[] spheres = hiders.elements();

        for (int hider = 0; hider < hiders.size(); hider += WorldSetting.TREE_HIDER_FLOATS) {

            float centerX = spheres[hider + EngineSetting.AXIS_X];
            float centerY = spheres[hider + EngineSetting.AXIS_Y];
            float centerZ = spheres[hider + EngineSetting.AXIS_Z];
            float radiusH = spheres[hider + WorldSetting.TREE_HIDER_RADIUS_H];
            float radiusV = spheres[hider + WorldSetting.TREE_HIDER_RADIUS_V];

            if (bounds[EngineSetting.BOX_MIN_X] <= centerX - radiusH
                    || bounds[EngineSetting.BOX_MAX_X] >= centerX + radiusH
                    || bounds[EngineSetting.BOX_MIN_Y] <= centerY - radiusV
                    || bounds[EngineSetting.BOX_MAX_Y] >= centerY + radiusV
                    || bounds[EngineSetting.BOX_MIN_Z] <= centerZ - radiusH
                    || bounds[EngineSetting.BOX_MAX_Z] >= centerZ + radiusH)
                continue;

            boolean inside = true;

            for (int corner = 0; corner < corners.length && inside; corner += EngineSetting.AXIS_COUNT) {

                float dx = (corners[corner + EngineSetting.AXIS_X] - centerX) / radiusH;
                float dy = (corners[corner + EngineSetting.AXIS_Y] - centerY) / radiusV;
                float dz = (corners[corner + EngineSetting.AXIS_Z] - centerZ) / radiusH;

                inside = dx * dx + dy * dy + dz * dz < 1f;
            }

            if (inside)
                return true;
        }

        return false;
    }

    // Leaves \\

    public static void emitLeaves(
            TreeShapeStruct treeShapeStruct,
            float rootX,
            float rootY,
            float rootZ,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            FloatArrayList out) {

        TreeHandle treeHandle = treeShapeStruct.getTreeHandle();
        int[] tiles = treeHandle.getPartTiles();
        int[] colors = treeHandle.getPartColors();

        for (int leaf = 0; leaf < treeShapeStruct.getLeafCount(); leaf++) {

            float centerX = rootX + treeShapeStruct.getLeafX(leaf);
            float centerY = rootY + treeShapeStruct.getLeafY(leaf);
            float centerZ = rootZ + treeShapeStruct.getLeafZ(leaf);

            if (centerX < minX || centerX >= maxX || centerY < minY || centerY >= maxY
                    || centerZ < minZ || centerZ >= maxZ)
                continue;

            int part = treeShapeStruct.isLeafAccent(leaf) ? WorldSetting.TREE_PART_ACCENT
                    : WorldSetting.TREE_PART_LEAF;

            emitCluster(
                    centerX, centerY, centerZ,
                    treeShapeStruct.getLeafRadiusH(leaf), treeShapeStruct.getLeafRadiusV(leaf),
                    tiles[part],
                    colors[part],
                    treeShapeStruct.getLeafSeed(leaf),
                    out);
        }
    }

    public static void emitCluster(
            float centerX,
            float centerY,
            float centerZ,
            float radiusH,
            float radiusV,
            int tile,
            int color,
            float seed,
            FloatArrayList out) {

        float turnStep = (float) Math.PI / WorldSetting.TREE_LEAF_UPRIGHT_CARDS;

        for (int card = 0; card < WorldSetting.TREE_LEAF_UPRIGHT_CARDS; card++) {

            float turn = (seed + card) * turnStep;
            float acrossX = (float) Math.cos(turn) * radiusH;
            float acrossZ = (float) Math.sin(turn) * radiusH;

            emitCard(
                    centerX, centerY, centerZ, radiusH, radiusV, acrossX, acrossZ, 0f, radiusV, 0f,
                    tile, color, seed, card, out);
        }

        emitCard(
                centerX, centerY, centerZ, radiusH, radiusV, radiusH, 0f, 0f, 0f, radiusH,
                tile, color, seed, WorldSetting.TREE_LEAF_UPRIGHT_CARDS, out);
    }

    private static void emitCard(
            float centerX,
            float centerY,
            float centerZ,
            float radiusH,
            float radiusV,
            float acrossX,
            float acrossZ,
            float upX,
            float upY,
            float upZ,
            int tile,
            int color,
            float seed,
            int card,
            FloatArrayList out) {
        for (int vertex = 0; vertex < RenderSetting.QUAD_VERTEX_COUNT; vertex++) {

            float cardU = isHighU(vertex) ? 1f : -1f;
            float cardV = isHighV(vertex) ? 1f : -1f;
            float offsetX = acrossX * cardU + upX * cardV;
            float offsetY = upY * cardV;
            float offsetZ = acrossZ * cardU + upZ * cardV;

            out.add(centerX + offsetX);
            out.add(centerY + offsetY);
            out.add(centerZ + offsetZ);
            out.add(tile);
            addPadding(out, WorldSetting.TREE_TILE_PADDING_FLOATS);
            out.add(card);
            out.add(color);
            out.add(-offsetX);
            out.add(-offsetY);
            out.add(-offsetZ);
            out.add(radiusH);
            out.add(radiusV);
            out.add(seed);
            out.add(cardU);
            out.add(cardV);
            addPadding(out, WorldSetting.TREE_LEAF_PADDING_FLOATS);
        }
    }

    // Utility \\

    private static void addPadding(FloatArrayList out, int slots) {
        for (int slot = 0; slot < slots; slot++)
            out.add(0f);
    }
}

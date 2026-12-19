package application.bootstrap.geometrypipeline.subvoxel;

import application.bootstrap.geometrypipeline.GeometrySetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class SubVoxelQuadListStruct extends StructPackage {

    /*
     * The merged faces one sub-voxel mesh pass produced, in sub-voxels and
     * free of any vertex format: each quad's face, numbered as the item
     * shader numbers faces, the plane it lies on along that face's axis, its
     * corner on the plane's two other axes in the mesher's u, v order, its
     * extent along each, and its zero-based part. Whoever draws the quads
     * writes them in its own format. Reused in place by its owner.
     */

    // Layout

    // Quads
    private final IntArrayList quads;

    // Constructor \\

    public SubVoxelQuadListStruct() {
        this.quads = new IntArrayList();
    }

    // Management \\

    public void add(int face, int plane, int u, int v, int width, int height, int partIndex) {

        quads.add(face);
        quads.add(plane);
        quads.add(u);
        quads.add(v);
        quads.add(width);
        quads.add(height);
        quads.add(partIndex);
    }

    public void clear() {
        quads.clear();
    }

    // Accessible \\

    public int size() {
        return quads.size() / GeometrySetting.SUB_VOXEL_QUAD_STRIDE;
    }

    public boolean isEmpty() {
        return quads.isEmpty();
    }

    public int getFace(int quad) {
        return quads.getInt(quad * GeometrySetting.SUB_VOXEL_QUAD_STRIDE + GeometrySetting.SUB_VOXEL_QUAD_FACE);
    }

    public int getPlane(int quad) {
        return quads.getInt(quad * GeometrySetting.SUB_VOXEL_QUAD_STRIDE + GeometrySetting.SUB_VOXEL_QUAD_PLANE);
    }

    public int getU(int quad) {
        return quads.getInt(quad * GeometrySetting.SUB_VOXEL_QUAD_STRIDE + GeometrySetting.SUB_VOXEL_QUAD_U);
    }

    public int getV(int quad) {
        return quads.getInt(quad * GeometrySetting.SUB_VOXEL_QUAD_STRIDE + GeometrySetting.SUB_VOXEL_QUAD_V);
    }

    public int getWidth(int quad) {
        return quads.getInt(quad * GeometrySetting.SUB_VOXEL_QUAD_STRIDE + GeometrySetting.SUB_VOXEL_QUAD_WIDTH);
    }

    public int getHeight(int quad) {
        return quads.getInt(quad * GeometrySetting.SUB_VOXEL_QUAD_STRIDE + GeometrySetting.SUB_VOXEL_QUAD_HEIGHT);
    }

    public int getPart(int quad) {
        return quads.getInt(quad * GeometrySetting.SUB_VOXEL_QUAD_STRIDE + GeometrySetting.SUB_VOXEL_QUAD_PART);
    }
}

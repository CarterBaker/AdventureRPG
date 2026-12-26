package application.bootstrap.geometrypipeline.subvoxel;

import java.util.Arrays;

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
     * writes them in its own format. sortByPart() lays them in another list a
     * part at a time and says where each part's quads end. Reused in place by
     * its owner.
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

    public void sortByPart(int partCount, int[] partQuadEnds, SubVoxelQuadListStruct out) {

        int stride = GeometrySetting.SUB_VOXEL_QUAD_STRIDE;

        Arrays.fill(partQuadEnds, 0);

        for (int quad = 0; quad < size(); quad++)
            partQuadEnds[getPart(quad)]++;

        for (int part = 1; part < partCount; part++)
            partQuadEnds[part] += partQuadEnds[part - 1];

        out.quads.size(quads.size());

        for (int quad = size() - 1; quad >= 0; quad--)
            System.arraycopy(quads.elements(), quad * stride, out.quads.elements(),
                    --partQuadEnds[getPart(quad)] * stride, stride);

        for (int part = 0; part + 1 < partCount; part++)
            partQuadEnds[part] = partQuadEnds[part + 1];

        partQuadEnds[partCount - 1] = size();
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

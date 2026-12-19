package application.bootstrap.geometrypipeline.dynamicgeometrymanager;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelQuadListStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeModelStruct;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import engine.root.AsyncContainerPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TreeGeometryAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for drawing the trees of one chunk: every tree drawn in full with the shape it stood in
     * when the build began, the sub-voxel grid its wood is laid on and the quads it merges into, the species in the
     * order their wood parts were given out, the leaf clusters that hide wood and the corners a wood quad is tested
     * with, the model the trees beyond the tree detail distance are drawn through, and the vertices each material
     * collects. Kept warm between builds, so a build allocates nothing once the grid's cells are pooled.
     */

    // Shapes
    private ObjectArrayList<TreeInstance> grownTrees;
    private ObjectArrayList<TreeShapeStruct> shapes;

    // Wood
    private SubVoxelGridStruct subVoxelGridStruct;
    private SubVoxelQuadListStruct subVoxelQuadListStruct;
    private ObjectArrayList<TreeHandle> partSpecies;
    private FloatArrayList hiders;
    private float[] woodCorners;
    private float[] woodBounds;
    private int[] woodCell;

    // Model
    private TreeModelStruct treeModelStruct;

    // Vertices
    private Int2ObjectOpenHashMap<FloatArrayList> materialID2Vertices;
    private ObjectArrayList<FloatArrayList> vertexLists;

    // Internal \\

    @Override
    protected void create() {

        // Shapes
        this.grownTrees = new ObjectArrayList<>();
        this.shapes = new ObjectArrayList<>();

        // Wood
        this.subVoxelGridStruct = new SubVoxelGridStruct();
        this.subVoxelQuadListStruct = new SubVoxelQuadListStruct();
        this.partSpecies = new ObjectArrayList<>();
        this.hiders = new FloatArrayList();
        this.woodCorners = new float[RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.AXIS_COUNT];
        this.woodBounds = new float[EngineSetting.BOX_INT_STRIDE];
        this.woodCell = new int[EngineSetting.AXIS_COUNT];

        // Model
        this.treeModelStruct = new TreeModelStruct();

        // Vertices
        this.materialID2Vertices = new Int2ObjectOpenHashMap<>();
        this.vertexLists = new ObjectArrayList<>();
    }

    @Override
    public void reset() {

        grownTrees.clear();
        shapes.clear();
        subVoxelGridStruct.clear();
        subVoxelQuadListStruct.clear();
        partSpecies.clear();
        hiders.clear();

        for (int i = 0; i < vertexLists.size(); i++)
            vertexLists.get(i).clear();
    }

    // Accessible \\

    public ObjectArrayList<TreeInstance> getGrownTrees() {
        return grownTrees;
    }

    public ObjectArrayList<TreeShapeStruct> getShapes() {
        return shapes;
    }

    public SubVoxelGridStruct getGrid() {
        return subVoxelGridStruct;
    }

    public SubVoxelQuadListStruct getQuads() {
        return subVoxelQuadListStruct;
    }

    public ObjectArrayList<TreeHandle> getPartSpecies() {
        return partSpecies;
    }

    public FloatArrayList getHiders() {
        return hiders;
    }

    public float[] getWoodCorners() {
        return woodCorners;
    }

    public float[] getWoodBounds() {
        return woodBounds;
    }

    public int[] getWoodCell() {
        return woodCell;
    }

    public TreeModelStruct getModel() {
        return treeModelStruct;
    }

    public FloatArrayList getVerts(int materialID) {

        FloatArrayList vertices = materialID2Vertices.get(materialID);

        if (vertices == null) {
            vertices = new FloatArrayList();
            materialID2Vertices.put(materialID, vertices);
            vertexLists.add(vertices);
        }

        return vertices;
    }

    public Int2ObjectOpenHashMap<FloatArrayList> getVerts() {
        return materialID2Vertices;
    }
}

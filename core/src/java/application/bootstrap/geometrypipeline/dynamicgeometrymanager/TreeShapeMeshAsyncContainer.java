package application.bootstrap.geometrypipeline.dynamicgeometrymanager;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelQuadListStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeModelStruct;
import engine.root.AsyncContainerPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TreeShapeMeshAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for drawing one tree shape whole: the sub-voxel grid its wood is laid on and the quads it
     * merges into, the species each wood part belongs to, the leaf clusters that hide wood and the corners a wood
     * quad is tested with, and the model a shape too large for its grid is drawn as instead. Any thread may draw a
     * shape, and once warm a draw allocates nothing.
     */

    // Wood
    SubVoxelGridStruct subVoxelGridStruct;
    SubVoxelQuadListStruct subVoxelQuadListStruct;
    ObjectArrayList<TreeHandle> partTreeHandles;
    FloatArrayList hiders;
    float[] woodCorners;
    float[] woodBounds;
    int[] woodCell;

    // Model
    TreeModelStruct treeModelStruct;

    // Internal \\

    @Override
    protected void create() {

        // Wood
        this.subVoxelGridStruct = new SubVoxelGridStruct();
        this.subVoxelQuadListStruct = new SubVoxelQuadListStruct();
        this.partTreeHandles = new ObjectArrayList<>();
        this.hiders = new FloatArrayList();
        this.woodCorners = new float[RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.AXIS_COUNT];
        this.woodBounds = new float[EngineSetting.BOX_INT_STRIDE];
        this.woodCell = new int[EngineSetting.AXIS_COUNT];

        // Model
        this.treeModelStruct = new TreeModelStruct();
    }

    @Override
    public void reset() {

        subVoxelGridStruct.clear();
        partTreeHandles.clear();
        hiders.clear();
    }
}

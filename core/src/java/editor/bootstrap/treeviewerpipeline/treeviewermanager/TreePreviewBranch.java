package editor.bootstrap.treeviewerpipeline.treeviewermanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeModelUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeModelStruct;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.util.TreeLodUtility;
import application.kernel.threadpipeline.thread.ThreadHandle;
import editor.bootstrap.treeviewerpipeline.TreeViewerSetting;
import editor.bootstrap.treeviewerpipeline.treeviewer.TreePreviewLayerStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class TreePreviewBranch extends BranchPackage {

    /*
     * Builds the Tree Viewer's preview: one tree of the selected species,
     * grown from the viewer's seed to its age, drawn at every LOD level the
     * world draws trees at, each level from the shared level on as the
     * species' impostor once it has one, and last the impostor itself, as
     * baked from the shared tree its LOD seed grows — every layer through the
     * very code the world draws it with and with its root at the origin, so
     * each stands where the others do. An impostor layer holds no meshes,
     * only where its quad stands and how wide, as an instance of it would.
     * A build runs on the WorldStreaming thread, one at a time; the main
     * thread uploads what it built and lets the old meshes go, and a request
     * made while a build runs is built once that one lands.
     */

    // Internal
    private TreeManager treeManager;
    private ThreadHandle threadHandle;

    // Layers
    private TreePreviewLayerStruct[] layers;

    // Build
    private TreeModelStruct treeModelStruct;
    private float[] builtTreeInstance;
    private float[] builtSharedInstance;
    private boolean[] builtImpostorLayers;
    private float builtHeight;
    private volatile boolean built;
    private boolean building;

    // Request
    private boolean requested;
    private String requestedTreeName;
    private long requestedSeed;
    private float requestedAge;
    private int requestedSharedLevel;

    // Frame
    private float height;

    // Impostor
    private boolean[] impostorLayers;
    private float[] treeInstance;
    private float[] sharedInstance;

    // Revision
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Layers
        this.layers = new TreePreviewLayerStruct[TreeViewerSetting.TREE_VIEWER_LAYER_COUNT];

        for (int i = 0; i < layers.length; i++)
            layers[i] = new TreePreviewLayerStruct();

        // Build
        this.treeModelStruct = new TreeModelStruct();
        this.builtTreeInstance = new float[WorldSetting.TREE_IMPOSTOR_INSTANCE_FLOATS];
        this.builtSharedInstance = new float[WorldSetting.TREE_IMPOSTOR_INSTANCE_FLOATS];
        this.builtImpostorLayers = new boolean[TreeViewerSetting.TREE_VIEWER_LAYER_COUNT];

        // Impostor
        this.impostorLayers = new boolean[TreeViewerSetting.TREE_VIEWER_LAYER_COUNT];
        this.treeInstance = new float[WorldSetting.TREE_IMPOSTOR_INSTANCE_FLOATS];
        this.sharedInstance = new float[WorldSetting.TREE_IMPOSTOR_INSTANCE_FLOATS];
    }

    @Override
    protected void get() {

        this.treeManager = get(TreeManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.WORLD_STREAMING_THREAD_NAME);
    }

    // Request \\

    void request(String treeName, long seed, float age, int sharedLevel) {

        this.requested = true;
        this.requestedTreeName = treeName;
        this.requestedSeed = seed;
        this.requestedAge = age;
        this.requestedSharedLevel = sharedLevel;
    }

    // Refresh \\

    void refresh() {

        if (built)
            upload();

        if (requested && !building)
            beginBuild();
    }

    private void beginBuild() {

        requested = false;

        TreeHandle treeHandle = requestedTreeName != null ? treeManager.findTreeHandle(requestedTreeName) : null;

        if (treeHandle == null) {
            clearLayers();
            revision++;
            return;
        }

        TreeInstance treeInstance = createTree(treeHandle, requestedSeed, requestedAge);
        TreeInstance sharedTreeInstance = createTree(treeHandle, TreeLodUtility.resolveSharedSeed(treeHandle), 1f);
        int sharedLevel = requestedSharedLevel;

        building = true;
        executeAsync(threadHandle, () -> build(treeInstance, sharedTreeInstance, sharedLevel));
    }

    private TreeInstance createTree(TreeHandle treeHandle, long seed, float age) {

        TreeInstance treeInstance = create(TreeInstance.class);

        treeInstance
                .constructor(treeHandle, null, 0L, 0L, 0, seed, -age * treeHandle.getGrowth().getDays(), false, 0.0);

        return treeInstance;
    }

    // Worker
    private void build(TreeInstance treeInstance, TreeInstance sharedTreeInstance, int sharedLevel) {
        try {

            for (int level = 0; level < EngineSetting.TREE_LOD_LEVEL_COUNT; level++)
                buildLevel(treeInstance, level, sharedLevel, layers[level]);

            TreePreviewLayerStruct sharedTreePreviewLayerStruct = layers[TreeViewerSetting.TREE_VIEWER_LAYER_SHARED];
            TreeHandle treeHandle = treeInstance.getTreeHandle();

            sharedTreePreviewLayerStruct.getBuiltBark().clear();
            sharedTreePreviewLayerStruct.getBuiltLeaves().clear();
            builtImpostorLayers[TreeViewerSetting.TREE_VIEWER_LAYER_SHARED] =
                    writeInstance(sharedTreeInstance, builtSharedInstance);
            writeInstance(treeInstance, builtTreeInstance);

            builtHeight = Math.max(
                    Math.max(treeInstance.getShape().getMaxY(), treeHandle.getImpostor() != null
                            ? builtSharedInstance[WorldSetting.TREE_IMPOSTOR_CENTER_Y_FLOAT]
                                    + builtSharedInstance[WorldSetting.TREE_IMPOSTOR_RADIUS_FLOAT]
                            : 0f),
                    TreeViewerSetting.TREE_VIEWER_MIN_FRAME_BLOCKS);
        } finally {
            built = true;
        }
    }

    private void buildLevel(
            TreeInstance treeInstance,
            int level,
            int sharedLevel,
            TreePreviewLayerStruct treePreviewLayerStruct) {

        int lod = TreeLodUtility.resolveLod(level, sharedLevel);

        treePreviewLayerStruct.getBuiltBark().clear();
        treePreviewLayerStruct.getBuiltLeaves().clear();
        builtImpostorLayers[level] = TreeLodUtility.isImpostor(treeInstance.getTreeHandle(), lod, false);

        if (builtImpostorLayers[level])
            return;

        if (level == WorldSetting.TREE_LOD_FULL) {
            treeManager
                    .buildShapeGeometry(treeInstance.getShape(), treePreviewLayerStruct.getBuiltBark(),
                    treePreviewLayerStruct.getBuiltLeaves());
            return;
        }

        TreeModelUtility
                .emit(treeInstance, 0f, 0f, lod, treeModelStruct, treePreviewLayerStruct.getBuiltBark(),
                treePreviewLayerStruct.getBuiltLeaves());
    }

    private boolean writeInstance(TreeInstance treeInstance, float[] out) {

        boolean written = TreeLodUtility.writeImpostorInstance(
                treeInstance.getTreeHandle(), treeInstance.getSeed(), treeInstance.getMatureHeight(),
                treeInstance.getAge(), 0L, 0L, 0f, out, 0);

        out[WorldSetting.TREE_IMPOSTOR_TURN_FLOAT] = 0f;

        return written;
    }

    private void upload() {

        built = false;
        building = false;

        for (int i = 0; i < layers.length; i++) {

            TreePreviewLayerStruct treePreviewLayerStruct = layers[i];

            treeManager.disposeTreeMeshes(treePreviewLayerStruct.getBarkMeshes());
            treeManager.disposeTreeMeshes(treePreviewLayerStruct.getLeafMeshes());
            treeManager.uploadTreeMeshes(treePreviewLayerStruct.getBuiltBark(), treePreviewLayerStruct.getBarkMeshes());
            treeManager
                    .uploadTreeMeshes(treePreviewLayerStruct.getBuiltLeaves(), treePreviewLayerStruct.getLeafMeshes());
            impostorLayers[i] = builtImpostorLayers[i];
            treePreviewLayerStruct.setVertexCount(impostorLayers[i]
                    ? RenderSetting.QUAD_VERTEX_COUNT
                    : (treePreviewLayerStruct.getBuiltBark().size() + treePreviewLayerStruct.getBuiltLeaves().size())
                            / GeometrySetting.CHUNK_VERTEX_FLOAT_COUNT);
            treePreviewLayerStruct.getBuiltBark().clear();
            treePreviewLayerStruct.getBuiltBark().trim();
            treePreviewLayerStruct.getBuiltLeaves().clear();
            treePreviewLayerStruct.getBuiltLeaves().trim();
        }

        System.arraycopy(builtTreeInstance, 0, treeInstance, 0, treeInstance.length);
        System.arraycopy(builtSharedInstance, 0, sharedInstance, 0, sharedInstance.length);
        height = builtHeight;
        revision++;
    }

    private void clearLayers() {
        for (int i = 0; i < layers.length; i++) {
            treeManager.disposeTreeMeshes(layers[i].getBarkMeshes());
            treeManager.disposeTreeMeshes(layers[i].getLeafMeshes());
            layers[i].setVertexCount(0);
            impostorLayers[i] = false;
        }
    }

    // Accessible \\

    TreePreviewLayerStruct getLayer(int layer) {
        return layers[layer];
    }

    float getHeight() {
        return height;
    }

    boolean isImpostorLayer(int layer) {
        return impostorLayers[layer];
    }

    float[] getImpostorInstance(int layer) {
        return layer == TreeViewerSetting.TREE_VIEWER_LAYER_SHARED ? sharedInstance : treeInstance;
    }

    int getRevision() {
        return revision;
    }
}

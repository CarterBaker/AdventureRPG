package editor.bootstrap.treeimpostorpipeline.treeimpostormanager;

import java.nio.ByteBuffer;

import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.pbo.PBOInstance;
import application.bootstrap.renderpipeline.pbomanager.PBOManager;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionScratchStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeImpostorStruct;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.treemanager.TreeImpostorArpgUtility;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.util.TreeLodUtility;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.treeimpostorpipeline.TreeImpostorSetting;
import editor.bootstrap.treeimpostorpipeline.util.TreeImpostorAtlasUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TreeImpostorBakeBranch extends BranchPackage {

    /*
     * Bakes one species' impostor at a time. Its shared tree, grown in full
     * from its LOD seed at full age, is drawn into the bake target from every
     * frame's direction, once for its albedo and once for its normal, one view
     * a frame through the bake materials, which shade the wood and leaves
     * exactly as the game's G-buffer receives them. Each view is read back
     * through a double-buffered pack buffer two frames after it was drawn, so
     * the main thread never waits on the GPU, and copied into its frame of the
     * atlas. Once every view is in, a worker dilates and compresses both maps,
     * writes the impostor file and hands it to TreeManager, which shows it at
     * once. A species asked for while another bakes waits its turn.
     */

    // Internal
    private TreeManager treeManager;
    private ItemModelManager itemModelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private PBOManager pboManager;
    private WindowManager windowManager;
    private ThreadHandle threadHandle;

    // Target
    private FBOInstance bakeFBOInstance;
    private PBOInstance bakePBOInstance;
    private ByteBuffer readback;
    private int barkMaterialID;
    private int leafMaterialID;

    // Job
    private String treeName;
    private long source;
    private ObjectArrayList<MeshInstance> barkMeshes;
    private ObjectArrayList<MeshInstance> leafMeshes;
    private FloatArrayList builtBark;
    private FloatArrayList builtLeaves;
    private float height;
    private float centerY;
    private float radius;

    // Views
    private int nextView;
    private int lastView;
    private IntArrayList pendingViews;
    private int retrievedViews;

    // Atlases
    private byte[] albedo;
    private byte[] normal;
    private boolean[] covered;
    private boolean[] coveredScratch;
    private TextureCompressionScratchStruct textureCompressionScratchStruct;
    private volatile boolean compressing;

    // Scratch
    private float[] direction;
    private Matrix4 viewProjection;

    // Internal \\

    @Override
    protected void create() {

        int atlasTexels = WorldSetting.TREE_IMPOSTOR_ATLAS_TEXELS;

        // Job
        this.barkMeshes = new ObjectArrayList<>();
        this.leafMeshes = new ObjectArrayList<>();
        this.builtBark = new FloatArrayList();
        this.builtLeaves = new FloatArrayList();

        // Views
        this.pendingViews = new IntArrayList();

        // Atlases
        this.albedo = new byte[atlasTexels * atlasTexels * EngineSetting.COLOR_CHANNEL_COUNT];
        this.normal = new byte[albedo.length];
        this.covered = new boolean[atlasTexels * atlasTexels];
        this.coveredScratch = new boolean[covered.length];
        this.textureCompressionScratchStruct = new TextureCompressionScratchStruct();

        // Scratch
        this.direction = new float[EngineSetting.AXIS_COUNT];
        this.viewProjection = new Matrix4();
    }

    @Override
    protected void get() {

        this.treeManager = get(TreeManager.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.pboManager = get(PBOManager.class);
        this.windowManager = get(WindowManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);
    }

    @Override
    protected void start() {

        int texels = WorldSetting.TREE_IMPOSTOR_FRAME_TEXELS;

        // Target
        this.bakeFBOInstance = fboManager.getFbo(TreeImpostorSetting.FBO_TREE_IMPOSTOR_BAKE);
        this.bakePBOInstance = pboManager.createPbo(windowManager.getMainWindow(), texels, texels);
        this.readback = ByteBuffer.allocateDirect(texels * texels * EngineSetting.COLOR_CHANNEL_COUNT);
        this.barkMaterialID = materialManager.getMaterialIDFromMaterialName(
                TreeImpostorSetting.TREE_IMPOSTOR_BAKE_BARK_MATERIAL);
        this.leafMaterialID = materialManager.getMaterialIDFromMaterialName(
                TreeImpostorSetting.TREE_IMPOSTOR_BAKE_LEAF_MATERIAL);
    }

    // Job \\

    boolean isIdle() {
        return treeName == null;
    }

    String getTreeName() {
        return treeName;
    }

    boolean begin(String bakedName, long bakedSource) {

        TreeHandle treeHandle = treeManager.findTreeHandle(bakedName);

        if (treeHandle == null)
            return false;

        TreeInstance treeInstance = create(TreeInstance.class);

        treeInstance.constructor(
                treeHandle, null, 0L, 0L, 0, TreeLodUtility.resolveSharedSeed(treeHandle),
                -treeHandle.getGrowth().getDays(), false, 0.0);

        TreeShapeStruct treeShapeStruct = treeInstance.getShape();

        builtBark.clear();
        builtLeaves.clear();
        treeManager.buildShapeGeometry(treeShapeStruct, builtBark, builtLeaves);
        treeManager.uploadTreeMeshes(builtBark, barkMeshes);
        treeManager.uploadTreeMeshes(builtLeaves, leafMeshes);
        builtBark.clear();
        builtBark.trim();
        builtLeaves.clear();
        builtLeaves.trim();

        float spanX = Math.max(Math.abs(treeShapeStruct.getMinX()), Math.abs(treeShapeStruct.getMaxX()));
        float spanZ = Math.max(Math.abs(treeShapeStruct.getMinZ()), Math.abs(treeShapeStruct.getMaxZ()));
        float halfHeight = (treeShapeStruct.getMaxY() - treeShapeStruct.getMinY()) * EngineSetting.HALF;

        this.treeName = bakedName;
        this.source = bakedSource;
        this.height = treeInstance.getMatureHeight();
        this.centerY = (treeShapeStruct.getMinY() + treeShapeStruct.getMaxY()) * EngineSetting.HALF;
        this.radius = Math.max(
                (float) Math.sqrt(spanX * spanX + spanZ * spanZ + halfHeight * halfHeight),
                TreeImpostorSetting.TREE_IMPOSTOR_MIN_RADIUS_BLOCKS);
        this.nextView = 0;
        this.lastView = EngineSetting.INDEX_NOT_FOUND;
        this.retrievedViews = 0;
        pendingViews.clear();

        return true;
    }

    boolean step() {

        if (compressing)
            return false;

        if (retrievedViews == TreeImpostorSetting.TREE_IMPOSTOR_BAKE_VIEWS) {
            finish();
            return true;
        }

        WindowInstance windowInstance = windowManager.getMainWindow();

        if (pboManager.captureFbo(bakePBOInstance, windowInstance, bakeFBOInstance, readback)
                && !pendingViews.isEmpty())
            takeView(pendingViews.removeInt(0));

        pendingViews.add(lastView);

        if (nextView < TreeImpostorSetting.TREE_IMPOSTOR_BAKE_VIEWS) {
            drawView(nextView, windowInstance);
            lastView = nextView++;
        } else
            lastView = EngineSetting.INDEX_NOT_FOUND;

        if (retrievedViews == TreeImpostorSetting.TREE_IMPOSTOR_BAKE_VIEWS)
            beginCompression();

        return false;
    }

    // Views \\

    private void drawView(int view, WindowInstance windowInstance) {

        int frames = WorldSetting.TREE_IMPOSTOR_FRAMES;
        int frame = view % (frames * frames);
        int map = view / (frames * frames);

        TreeImpostorAtlasUtility.resolveDirection(frame % frames, frame / frames, direction);
        TreeImpostorAtlasUtility.writeViewProjection(direction, centerY, radius, viewProjection);

        pushMeshes(barkMeshes, barkMaterialID, map, windowInstance);
        pushMeshes(leafMeshes, leafMaterialID, map, windowInstance);
        renderManager.ensureFboRendered(bakeFBOInstance, windowInstance);
    }

    private void pushMeshes(
            ObjectArrayList<MeshInstance> meshes,
            int materialID,
            int map,
            WindowInstance windowInstance) {
        for (int i = 0; i < meshes.size(); i++) {

            ModelInstance modelInstance = itemModelManager.acquireModel(meshes.get(i).getMeshData(), materialID);

            modelInstance.getMaterial()
                    .setUniform(TreeImpostorSetting.UNIFORM_TREE_IMPOSTOR_BAKE_VIEW_PROJECTION, viewProjection);
            modelInstance.getMaterial().setUniform(TreeImpostorSetting.UNIFORM_TREE_IMPOSTOR_BAKE_MAP, map);
            renderManager
                    .pushRenderCall(modelInstance, bakeFBOInstance, TreeImpostorSetting.TREE_IMPOSTOR_BAKE_DEPTH,
                    windowInstance);
        }
    }

    private void takeView(int view) {

        if (view == EngineSetting.INDEX_NOT_FOUND)
            return;

        int frames = WorldSetting.TREE_IMPOSTOR_FRAMES;
        int frame = view % (frames * frames);
        byte[] atlas = view / (frames * frames) == TreeImpostorSetting.TREE_IMPOSTOR_BAKE_MAP_ALBEDO ? albedo : normal;

        TreeImpostorAtlasUtility.copyFrame(readback, atlas, frame % frames, frame / frames);
        retrievedViews++;
    }

    // Compression \\

    private void beginCompression() {

        treeManager.disposeTreeMeshes(barkMeshes);
        treeManager.disposeTreeMeshes(leafMeshes);

        String bakedName = treeName;
        TreeImpostorStruct frameTreeImpostorStruct =
                new TreeImpostorStruct(source, height, centerY, radius, null, null);

        compressing = true;
        executeAsync(threadHandle, () -> compress(bakedName, frameTreeImpostorStruct));
    }

    // Worker
    private void compress(String bakedName, TreeImpostorStruct frameTreeImpostorStruct) {
        try {

            TreeImpostorAtlasUtility.dilate(albedo, normal, covered, coveredScratch);

            TreeImpostorStruct treeImpostorStruct = new TreeImpostorStruct(
                    frameTreeImpostorStruct.getSource(), frameTreeImpostorStruct.getHeight(),
                    frameTreeImpostorStruct.getCenterY(), frameTreeImpostorStruct.getRadius(),
                    TreeImpostorAtlasUtility.compress(albedo, albedo, true, textureCompressionScratchStruct),
                    TreeImpostorAtlasUtility.compress(normal, albedo, false, textureCompressionScratchStruct));

            TreeImpostorArpgUtility.tryWrite(bakedName, treeImpostorStruct);
            treeManager.applyImpostor(bakedName, treeImpostorStruct);
        } finally {
            compressing = false;
        }
    }

    private void finish() {
        this.treeName = null;
    }
}

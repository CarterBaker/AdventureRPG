package application.bootstrap.worldpipeline.treemanager;

import java.nio.ByteBuffer;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.compositebuffermanager.CompositeBufferManager;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.PrimitiveMeshBranch;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeImpostorStruct;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.util.TreeLodUtility;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2FloatOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;

public class TreeImpostorRenderSystem extends SystemPackage {

    /*
     * Draws every tree at its impostor stage as one GPU instance of a single
     * camera-facing quad, all species in one instanced draw, each instance
     * naming its species' layer of the impostor arrays and the three frames
     * nearest the view blended. Instances live apart from every chunk, mega
     * and macro tile: the registered trees at their impostor stage, and the
     * sites the macro terrain hands over, those the grid shows itself left out
     * by their registry key, so no tree shows twice and none goes missing. The
     * instance data is laid again only when the registry, a tree's LOD, the
     * trees the grid has on the GPU, a macro tile's sites or a species'
     * impostor changed, at most once an interval, so a tree at its impostor
     * stage rebuilds nothing else. Every instance carries the time its fade
     * starts on the shaders' clock: a tree whose LOD has just brought it to
     * its impostor rises in through the trees' dither while its mesh stands,
     * and one leaving it keeps it for a hold, falling away only once the mesh
     * taking its place has risen; trees arriving already there stand whole.
     * Each species' impostor is written into its layer the frame it is first
     * seen or baked anew, and its atlases are then released from memory.
     */

    // Internal
    private TreeManager treeManager;
    private TreeRegistryBranch treeRegistryBranch;
    private TreeDetailBranch treeDetailBranch;
    private WorldRenderManager worldRenderManager;
    private ClockManager clockManager;
    private WorldStreamManager worldStreamManager;
    private PrimitiveMeshBranch primitiveMeshBranch;
    private MaterialManager materialManager;
    private CompositeBufferManager compositeBufferManager;
    private RenderManager renderManager;

    // Draw
    private CompositeBufferInstance compositeBufferInstance;
    private MaterialInstance materialInstance;

    // Arrays
    private int albedoArray;
    private int normalArray;
    private TreeImpostorStruct[] layer2Impostor;
    private ByteBuffer chainStaging;

    // Macro
    private Long2ObjectOpenHashMap<FloatArrayList> macroCoordinate2Sites;
    private ObjectArrayList<FloatArrayList> siteLists;
    private ObjectArrayList<FloatArrayList> siteListPool;
    private int macroRevision;

    // Hold
    private ReferenceOpenHashSet<TreeInstance> shownTrees;
    private ReferenceOpenHashSet<TreeInstance> nowShown;
    private ObjectArrayList<TreeInstance> holdTrees;
    private FloatArrayList holdSeconds;
    private FloatArrayList holdFallStarts;

    // Fades
    private ReferenceOpenHashSet<TreeInstance> registeredTrees;
    private ReferenceOpenHashSet<TreeInstance> nowRegistered;
    private Reference2FloatOpenHashMap<TreeInstance> riseStarts;
    private Reference2FloatOpenHashMap<TreeInstance> nowRiseStarts;

    // Laying
    private int laidRegistryRevision;
    private int laidDetailRevision;
    private int laidMacroRevision;
    private int laidImpostorRevision;
    private int laidTreeDrawnRevision;
    private int impostorRevision;
    private float sinceLaid;
    private ObjectArrayList<TreeInstance> trees;
    private float[] instance;

    // Internal \\

    @Override
    protected void create() {

        // Macro
        this.macroCoordinate2Sites = new Long2ObjectOpenHashMap<>();
        this.siteLists = new ObjectArrayList<>();
        this.siteListPool = new ObjectArrayList<>();

        // Hold
        this.shownTrees = new ReferenceOpenHashSet<>();
        this.nowShown = new ReferenceOpenHashSet<>();
        this.holdTrees = new ObjectArrayList<>();
        this.holdSeconds = new FloatArrayList();
        this.holdFallStarts = new FloatArrayList();

        // Fades
        this.registeredTrees = new ReferenceOpenHashSet<>();
        this.nowRegistered = new ReferenceOpenHashSet<>();
        this.riseStarts = new Reference2FloatOpenHashMap<>();
        this.nowRiseStarts = new Reference2FloatOpenHashMap<>();

        // Laying
        this.laidRegistryRevision = EngineSetting.INDEX_NOT_FOUND;
        this.trees = new ObjectArrayList<>();
        this.instance = new float[WorldSetting.TREE_IMPOSTOR_INSTANCE_FLOATS];
    }

    @Override
    protected void get() {

        this.treeManager = get(TreeManager.class);
        this.treeRegistryBranch = get(TreeRegistryBranch.class);
        this.treeDetailBranch = get(TreeDetailBranch.class);
        this.worldRenderManager = get(WorldRenderManager.class);
        this.clockManager = get(ClockManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.primitiveMeshBranch = get(PrimitiveMeshBranch.class);
        this.materialManager = get(MaterialManager.class);
        this.compositeBufferManager = get(CompositeBufferManager.class);
        this.renderManager = get(RenderManager.class);
    }

    @Override
    protected void start() {

        // Draw
        this.compositeBufferInstance = create(CompositeBufferInstance.class);
        compositeBufferManager.constructor(compositeBufferInstance,
                primitiveMeshBranch.resolveCard(WorldSetting.TREE_IMPOSTOR_MESH, WorldSetting.CHUNK_VAO),
                WorldSetting.TREE_IMPOSTOR_INSTANCE_ATTR_SIZES);
        this.materialInstance = materialManager.cloneMaterial(
                materialManager.getMaterialIDFromMaterialName(WorldSetting.TREE_IMPOSTOR_MATERIAL));

        // Arrays
        int layers = treeManager.getTreeSlotCount();

        this.albedoArray = TreeImpostorGLSLUtility.createArray(layers);
        this.normalArray = TreeImpostorGLSLUtility.createArray(layers);
        this.layer2Impostor = new TreeImpostorStruct[layers];
        this.chainStaging = ByteBuffer.allocateDirect(
                TextureCompressionUtility.getChainBytes(WorldSetting.TREE_IMPOSTOR_ATLAS_TEXELS));

        materialInstance.setUniform(WorldSetting.UNIFORM_TREE_IMPOSTOR_ALBEDO, albedoArray);
        materialInstance.setUniform(WorldSetting.UNIFORM_TREE_IMPOSTOR_NORMAL, normalArray);
    }

    @Override
    protected void dispose() {

        TreeImpostorGLSLUtility.deleteArray(albedoArray);
        TreeImpostorGLSLUtility.deleteArray(normalArray);
    }

    // Update \\

    @Override
    protected void update() {

        uploadLayers();
        advanceHolds(internal.getDeltaTime());
        sinceLaid += internal.getDeltaTime();

        if (isStale())
            layInstances();

        if (compositeBufferInstance.isEmpty() || !worldStreamManager.hasGrids())
            return;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        for (int i = 0; i < grids.size(); i++) {

            WindowInstance windowInstance = grids.get(i).getWindowInstance();
            FBOInstance worldFBOInstance = grids.get(i).getRenderTargetFbo();

            if (windowInstance == null || worldFBOInstance == null || grids.get(i).isGroundHidden())
                continue;

            materialInstance.setUBO(grids.get(i).getSnowDataUBO());
            renderManager.ensureFboRendered(worldFBOInstance, windowInstance);
            renderManager.pushCompositeCall(materialInstance, compositeBufferInstance, worldFBOInstance,
                    windowInstance);
        }
    }

    // Layers \\

    private void uploadLayers() {
        for (int layer = 1; layer < layer2Impostor.length; layer++) {

            TreeHandle treeHandle = treeManager.findTreeHandleByID((short) layer);
            TreeImpostorStruct treeImpostorStruct = treeHandle != null ? treeHandle.getImpostor() : null;

            if (treeImpostorStruct == null || treeImpostorStruct == layer2Impostor[layer])
                continue;

            uploadChain(albedoArray, layer, treeImpostorStruct.getAlbedo());
            uploadChain(normalArray, layer, treeImpostorStruct.getNormal());
            treeImpostorStruct.releaseMaps();
            layer2Impostor[layer] = treeImpostorStruct;
            impostorRevision++;
        }
    }

    private void uploadChain(int array, int layer, byte[] chain) {

        chainStaging.clear();
        chainStaging.put(chain);
        chainStaging.flip();
        TreeImpostorGLSLUtility.uploadLayer(array, layer, chainStaging);
    }

    // Macro \\

    public void setMacroSites(long macroCoordinate, FloatArrayList sites) {

        removeMacroSites(macroCoordinate);

        if (sites.isEmpty())
            return;

        FloatArrayList stored = siteListPool.isEmpty() ? new FloatArrayList(sites.size()) : siteListPool.pop();

        stored.addAll(sites);
        macroCoordinate2Sites.put(macroCoordinate, stored);
        siteLists.add(stored);
        macroRevision++;
    }

    public void removeMacroSites(long macroCoordinate) {

        FloatArrayList stored = macroCoordinate2Sites.remove(macroCoordinate);

        if (stored == null)
            return;

        siteLists.remove(stored);
        stored.clear();
        siteListPool.push(stored);
        macroRevision++;
    }

    // Hold \\

    private void advanceHolds(float deltaTime) {
        for (int i = holdTrees.size() - 1; i >= 0; i--) {

            float seconds = holdSeconds.getFloat(i) - deltaTime;

            if (seconds > 0f) {
                holdSeconds.set(i, seconds);
                continue;
            }

            holdTrees.remove(i);
            holdSeconds.removeFloat(i);
            holdFallStarts.removeFloat(i);
            impostorRevision++;
        }
    }

    // Laying \\

    private boolean isStale() {
        return sinceLaid >= WorldSetting.TREE_IMPOSTOR_LAY_SECONDS
                && (treeRegistryBranch.getRevision() != laidRegistryRevision
                        || treeDetailBranch.getRevision() != laidDetailRevision
                        || worldRenderManager.getTreeDrawnRevision() != laidTreeDrawnRevision
                        || macroRevision != laidMacroRevision
                        || impostorRevision != laidImpostorRevision);
    }

    private void layInstances() {

        float now = clockManager.getShaderTime();

        sinceLaid = 0f;
        laidRegistryRevision = treeRegistryBranch.getRevision();
        laidDetailRevision = treeDetailBranch.getRevision();
        laidTreeDrawnRevision = worldRenderManager.getTreeDrawnRevision();
        laidMacroRevision = macroRevision;
        laidImpostorRevision = impostorRevision;

        compositeBufferInstance.clear();
        nowShown.clear();
        nowRegistered.clear();
        nowRiseStarts.clear();
        treeRegistryBranch.collectTrees(trees);

        for (int i = 0; i < trees.size(); i++)
            layTree(trees.get(i), now);

        for (int i = 0; i < holdTrees.size(); i++)
            if (!nowShown.contains(holdTrees.get(i)))
                addTree(holdTrees.get(i), holdFallStarts.getFloat(i), WorldSetting.TREE_IMPOSTOR_FALLING);

        trees.clear();
        swapLaying();

        for (int i = 0; i < siteLists.size(); i++)
            addSites(siteLists.get(i));
    }

    private void layTree(TreeInstance treeInstance, float now) {

        nowRegistered.add(treeInstance);

        if (!TreeLodUtility.isImpostor(treeInstance.getTreeHandle(), treeInstance.getLod(), treeInstance.isAltered())) {

            if (shownTrees.contains(treeInstance) && !holdTrees.contains(treeInstance)) {
                holdTrees.add(treeInstance);
                holdSeconds.add(WorldSetting.TREE_IMPOSTOR_HOLD_SECONDS);
                holdFallStarts.add(now + WorldSetting.TREE_IMPOSTOR_HOLD_SECONDS
                        - WorldSetting.TREE_IMPOSTOR_FADE_SECONDS);
            }

            return;
        }

        float start = shownTrees.contains(treeInstance)
                ? riseStarts.getFloat(treeInstance)
                : registeredTrees.contains(treeInstance) ? now : WorldSetting.TREE_IMPOSTOR_WHOLE_START;

        nowShown.add(treeInstance);
        nowRiseStarts.put(treeInstance, start);
        addTree(treeInstance, start, WorldSetting.TREE_IMPOSTOR_RISING);
    }

    private void swapLaying() {

        ReferenceOpenHashSet<TreeInstance> shown = shownTrees;
        ReferenceOpenHashSet<TreeInstance> registered = registeredTrees;
        Reference2FloatOpenHashMap<TreeInstance> starts = riseStarts;

        shownTrees = nowShown;
        nowShown = shown;
        registeredTrees = nowRegistered;
        nowRegistered = registered;
        riseStarts = nowRiseStarts;
        nowRiseStarts = starts;
    }

    private void addTree(TreeInstance treeInstance, float fadeStart, float fadeDirection) {

        if (!TreeLodUtility.writeImpostorInstance(
                treeInstance.getTreeHandle(), treeInstance.getSeed(), treeInstance.getMatureHeight(),
                treeInstance.getAge(),
                treeInstance.getAnchorX(), treeInstance.getAnchorZ(), treeInstance.getBaseY(), instance, 0))
            return;

        instance[WorldSetting.TREE_IMPOSTOR_FADE_START_FLOAT] = fadeStart;
        instance[WorldSetting.TREE_IMPOSTOR_FADE_DIRECTION_FLOAT] = fadeDirection;
        compositeBufferInstance.addInstance(instance);
    }

    private void addSites(FloatArrayList sites) {

        float[] elements = sites.elements();
        int floats = WorldSetting.TREE_IMPOSTOR_INSTANCE_FLOATS;

        for (int offset = 0; offset + floats <= sites.size(); offset += floats) {

            TreeInstance treeInstance = treeRegistryBranch.find(resolveSiteKey(elements, offset));

            if (treeInstance != null && (shownTrees.contains(treeInstance) || holdTrees.contains(treeInstance)
                    || worldRenderManager.isChunkTreesOnGpu(treeInstance.getRootChunkCoordinate())))
                continue;

            System.arraycopy(elements, offset, instance, 0, floats);
            compositeBufferInstance.addInstance(instance);
        }
    }

    private long resolveSiteKey(float[] elements, int offset) {

        int chunkSize = EngineSetting.CHUNK_SIZE;
        long anchorX = (long) Float.floatToRawIntBits(elements[offset + WorldSetting.TREE_IMPOSTOR_CHUNK_X_FLOAT])
                * chunkSize + (long) Math.floor(elements[offset + WorldSetting.TREE_IMPOSTOR_LOCAL_X_FLOAT]);
        long anchorZ = (long) Float.floatToRawIntBits(elements[offset + WorldSetting.TREE_IMPOSTOR_CHUNK_Z_FLOAT])
                * chunkSize + (long) Math.floor(elements[offset + WorldSetting.TREE_IMPOSTOR_LOCAL_Z_FLOAT]);

        return TreeInstance.toRegistryKey(
                anchorX, anchorZ, (short) elements[offset + WorldSetting.TREE_IMPOSTOR_LAYER_FLOAT]);
    }

    // Accessible \\

    public MeshHandle getQuad() {
        return compositeBufferInstance.getMeshHandle();
    }

    public int getAlbedoArray() {
        return albedoArray;
    }

    public int getNormalArray() {
        return normalArray;
    }
}

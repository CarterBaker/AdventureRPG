package application.bootstrap.worldpipeline.worldrendermanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.render.RetainedCallInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroChunkInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroDataSyncContainer;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4Int;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

class MacroRenderSystem extends SystemPackage {

    /*
     * Owns the GPU side of every macro chunk: the position UBO placing it
     * against its grid's active chunk, the coverage UBO marking which of its
     * chunks the grid already draws, its one land mesh and model, and its
     * draw submission through the shared surface push, so it takes the same
     * cloud shadows as the chunks beside it. Every model it draws is held
     * as its retained call, made with the model and removed with it. A tile is drawn whenever it
     * faces the camera, and its coverage is re-resolved before drawing only
     * when the grid's anchor or drawn chunks changed, so macro terrain fills
     * exactly the ground the chunk grid leaves open and meets it with no hole
     * and no overlap. A tile built again keeps drawing what it drew until its
     * new land and canopy are uploaded, then takes them at once, written into
     * the macro's existing buffers, never dithered: two broad surfaces
     * interleaved pixel by pixel read to the lighting pass as edges
     * everywhere and darken the whole tile. A hidden macro keeps its buffers
     * for its next tenant, and only disposal frees them. A
     * tile's trees are models of their own beside its land: its canopy and
     * stand-ins in the land's layout and material, one model swapped whole,
     * and near the grid the
     * models of the trees themselves in the grid's own bark and leaf
     * materials, placed by the same position UBO and marked far, each
     * yielding while the grid draws the chunk its tree roots in, as the
     * land does. A tile built again keeps the trees it drew before for
     * TREE_FADE_SECONDS, falling away through that dither as its new ones
     * rise through it, as a chunk's or mega's trees do, so no tree ever
     * changes its look at once; its trees are made again only when it is
     * built again, and given up whenever it is hidden. Its trees at impostor
     * levels it hands to TreeManager as instances, taken back when it is
     * hidden or disposed.
     */

    // Internal
    private WorldRenderManager worldRenderManager;
    private UBOManager uboManager;
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private VAOManager vaoManager;
    private TreeManager treeManager;
    private RenderManager renderManager;
    private FrustumCullingSystem frustumCullingSystem;

    // Handles
    private UBOHandle gridCoordinateBaseUBOHandle;
    private UBOHandle macroCoverageBaseUBOHandle;
    private VAOHandle macroVAOHandle;
    private int macroMaterialID;

    // Settings
    private int chunkSize;
    private int macroChunkSize;
    private int coverageBitsPerWord;
    private float halfMacroChunks;
    private float halfDiagonalChunks;

    // Coverage
    private int[] coverageScratch;
    private Vector4Int[] coverageVectors;

    // Scratch
    private Vector2 gridPositionScratch;
    private ObjectArrayList<MeshInstance> treeMeshScratch;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.macroChunkSize = EngineSetting.MACRO_CHUNK_SIZE;
        this.coverageBitsPerWord = WorldSetting.MACRO_COVERAGE_BITS_PER_WORD;
        this.halfMacroChunks = macroChunkSize * EngineSetting.HALF;
        this.halfDiagonalChunks = (float) EngineSetting.SQUARE_DIAGONAL_RATIO * halfMacroChunks;

        // Coverage
        this.coverageScratch = new int[WorldSetting.MACRO_COVERAGE_WORD_COUNT];
        this.coverageVectors = new Vector4Int[WorldSetting.MACRO_COVERAGE_VECTOR_COUNT];

        for (int i = 0; i < coverageVectors.length; i++)
            coverageVectors[i] = new Vector4Int();

        // Scratch
        this.gridPositionScratch = new Vector2();
        this.treeMeshScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.worldRenderManager = get(WorldRenderManager.class);
        this.uboManager = get(UBOManager.class);
        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.vaoManager = get(VAOManager.class);
        this.treeManager = get(TreeManager.class);
        this.renderManager = get(RenderManager.class);
        this.frustumCullingSystem = get(FrustumCullingSystem.class);
    }

    @Override
    protected void awake() {

        this.gridCoordinateBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WorldSetting.GRID_COORDINATE_UBO);
        this.macroCoverageBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WorldSetting.MACRO_COVERAGE_UBO);
    }

    @Override
    protected void start() {

        this.macroVAOHandle = vaoManager.getVAOHandleFromVAOName(WorldSetting.MACRO_VAO);
        this.macroMaterialID = materialManager.getMaterialIDFromMaterialName(WorldSetting.MACRO_MATERIAL);
    }

    // Placement \\

    void placeMacro(MacroChunkInstance macroChunkInstance, GridInstance gridInstance) {

        UBOInstance positionUBOInstance = macroChunkInstance.getPositionUBO();

        if (positionUBOInstance == null) {
            positionUBOInstance = uboManager.createUBOInstance(gridCoordinateBaseUBOHandle);
            macroChunkInstance.setPositionUBO(positionUBOInstance);
            macroChunkInstance.setCoverageUBO(uboManager.createUBOInstance(macroCoverageBaseUBOHandle));
            pushCoverage(macroChunkInstance);
        }

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                gridInstance.getWorldHandle(),
                gridInstance.getActiveChunkCoordinate(),
                macroChunkInstance.getCoordinate());

        int deltaX = Coordinate2Long.unpackX(delta);
        int deltaZ = Coordinate2Long.unpackY(delta);

        float centerX = deltaX + halfMacroChunks;
        float centerZ = deltaZ + halfMacroChunks;
        float distanceSq = centerX * centerX + centerZ * centerZ;
        float distance = (float) Math.sqrt(distanceSq);

        float angularRadius = distance > halfDiagonalChunks
                ? (float) Math.atan(halfDiagonalChunks / distance)
                : WorldSetting.FRUSTUM_PI;

        macroChunkInstance.setPlacement((float) Math.atan2(centerZ, centerX), angularRadius);

        positionUBOInstance.updateUniform(WorldSetting.UNIFORM_GRID_POSITION,
                gridPositionScratch.set(deltaX * chunkSize, deltaZ * chunkSize));
        positionUBOInstance.updateUniform(WorldSetting.UNIFORM_DISTANCE_FROM_CENTER, distanceSq);
        uboManager.push(positionUBOInstance);
    }

    // Upload \\

    void uploadMacro(MacroChunkInstance macroChunkInstance) {

        MacroDataSyncContainer macroDataSyncContainer = macroChunkInstance.getMacroDataSyncContainer();
        MeshInstance meshInstance = macroChunkInstance.getMeshInstance();

        boolean drawn = macroChunkInstance.hasGeometry();

        macroChunkInstance.setRendered(true);
        macroChunkInstance.setHasGeometry(!macroDataSyncContainer.getIndices().isEmpty());
        uploadTreeModels(macroChunkInstance, macroDataSyncContainer, drawn);
        treeManager.setMacroImpostorSites(macroChunkInstance.getCoordinate(),
                macroDataSyncContainer.getTreeImpostors());

        if (!macroChunkInstance.hasGeometry())
            return;

        if (meshInstance == null) {

            meshInstance = meshManager.createMesh(macroVAOHandle, macroDataSyncContainer.getVertices(),
                    macroDataSyncContainer.getIndices());

            MaterialInstance materialInstance = cloneMacroMaterial(macroChunkInstance, macroMaterialID);

            macroChunkInstance.setModel(meshInstance, renderManager.createRetainedCall(
                    modelManager.createModel(meshInstance, materialInstance)));
        } else {
            meshManager.updateMesh(meshInstance, macroDataSyncContainer.getVertices(),
                    macroDataSyncContainer.getIndices());
            macroChunkInstance.getModelInstance().updateMeshData(meshInstance.getMeshData());
        }
    }

    private MaterialInstance cloneMacroMaterial(MacroChunkInstance macroChunkInstance, int materialID) {

        MaterialInstance materialInstance = materialManager.cloneMaterial(materialID);

        worldRenderManager.prepareMaterial(materialInstance);
        materialInstance.setUBO(macroChunkInstance.getPositionUBO());
        materialInstance.setUBO(macroChunkInstance.getCoverageUBO());

        return materialInstance;
    }

    private void disposeCanopy(MacroChunkInstance macroChunkInstance) {

        RetainedCallInstance canopyRetainedCallInstance = macroChunkInstance.getCanopyRetainedCall();

        if (canopyRetainedCallInstance == null)
            return;

        disposeRetainedCall(canopyRetainedCallInstance);
        macroChunkInstance.setCanopyRetainedCall(null);
    }

    private void disposeRetainedCall(RetainedCallInstance retainedCallInstance) {

        renderManager.removeRetainedCall(retainedCallInstance);
        modelManager.removeMesh(retainedCallInstance.getModelInstance());
    }

    // Tree Models \\

    private void uploadTreeModels(
            MacroChunkInstance macroChunkInstance,
            MacroDataSyncContainer macroDataSyncContainer,
            boolean drawn) {

        disposeRetainedCalls(macroChunkInstance.getFadingTreeRetainedCalls());

        if (drawn)
            macroChunkInstance.getFadingTreeRetainedCalls().addAll(macroChunkInstance.getTreeRetainedCalls());
        else
            disposeRetainedCalls(macroChunkInstance.getTreeRetainedCalls());

        macroChunkInstance.getTreeRetainedCalls().clear();
        macroChunkInstance.setTreeFadeAge(0f);

        disposeCanopy(macroChunkInstance);
        addCanopyModel(macroChunkInstance, macroDataSyncContainer);
        addTreeModels(macroChunkInstance, macroDataSyncContainer.getTreeBark(), treeManager.getBarkMaterialID());
        addTreeModels(macroChunkInstance, macroDataSyncContainer.getTreeLeaves(), treeManager.getLeafMaterialID());
    }

    private void addCanopyModel(MacroChunkInstance macroChunkInstance, MacroDataSyncContainer macroDataSyncContainer) {

        if (macroDataSyncContainer.getTreeIndices().isEmpty())
            return;

        MeshInstance meshInstance = meshManager.createMesh(macroVAOHandle, macroDataSyncContainer.getTreeVertices(),
                macroDataSyncContainer.getTreeIndices());
        MaterialInstance materialInstance = cloneMacroMaterial(macroChunkInstance, macroMaterialID);

        materialInstance.setUniform(WorldSetting.UNIFORM_TREE_FADE, WorldSetting.TREE_FADE_SHOWN);

        macroChunkInstance.setCanopyRetainedCall(renderManager.createRetainedCall(
                modelManager.createModel(meshInstance, materialInstance)));
    }

    private void addTreeModels(MacroChunkInstance macroChunkInstance, FloatArrayList vertices, int materialID) {

        if (vertices.isEmpty())
            return;

        treeManager.uploadTreeMeshes(vertices, treeMeshScratch);

        ObjectArrayList<RetainedCallInstance> treeRetainedCalls = macroChunkInstance.getTreeRetainedCalls();

        for (int i = 0; i < treeMeshScratch.size(); i++) {

            MaterialInstance materialInstance = cloneMacroMaterial(macroChunkInstance, materialID);

            materialInstance.setUniform(WorldSetting.UNIFORM_TREE_FADE, WorldSetting.TREE_FADE_SHOWN);
            materialInstance.setUniform(WorldSetting.UNIFORM_TREE_FAR, WorldSetting.TREE_FAR_ON);

            treeRetainedCalls.add(renderManager.createRetainedCall(
                    modelManager.createModel(treeMeshScratch.get(i), materialInstance)));
        }

        treeMeshScratch.clear();
    }

    private void disposeTreeModels(MacroChunkInstance macroChunkInstance) {

        disposeRetainedCalls(macroChunkInstance.getTreeRetainedCalls());
        disposeRetainedCalls(macroChunkInstance.getFadingTreeRetainedCalls());
    }

    private void disposeRetainedCalls(ObjectArrayList<RetainedCallInstance> retainedCalls) {

        for (int i = 0; i < retainedCalls.size(); i++)
            disposeRetainedCall(retainedCalls.get(i));

        retainedCalls.clear();
    }

    private void advanceTreeFade(MacroChunkInstance macroChunkInstance) {

        int step = worldRenderManager.resolveTreeFadeStep(macroChunkInstance.getTreeFadeAge());

        if (step == WorldSetting.TREE_FADE_STEPS)
            disposeRetainedCalls(macroChunkInstance.getFadingTreeRetainedCalls());
        else
            macroChunkInstance.setTreeFadeAge(macroChunkInstance.getTreeFadeAge() + internal.getDeltaTime());

        applyTreeFade(macroChunkInstance.getTreeRetainedCalls(), worldRenderManager.getTreeFade(step, true));
        applyTreeFade(macroChunkInstance.getFadingTreeRetainedCalls(), worldRenderManager.getTreeFade(step, false));
    }

    private void applyTreeFade(ObjectArrayList<RetainedCallInstance> retainedCalls, Float fade) {
        for (int i = 0; i < retainedCalls.size(); i++)
            retainedCalls.get(i).getModelInstance().getMaterial().setUniform(WorldSetting.UNIFORM_TREE_FADE, fade);
    }

    private void pushRetainedCalls(
            ObjectArrayList<RetainedCallInstance> retainedCalls,
            GridInstance gridInstance,
            WindowInstance windowInstance,
            FBOInstance worldFBOInstance) {
        for (int i = 0; i < retainedCalls.size(); i++)
            worldRenderManager.pushSurfaceCall(retainedCalls.get(i), gridInstance, worldFBOInstance, windowInstance);
    }

    // Removal \\

    void hideMacro(MacroChunkInstance macroChunkInstance) {

        disposeTreeModels(macroChunkInstance);
        disposeCanopy(macroChunkInstance);
        treeManager.removeMacroImpostorSites(macroChunkInstance.getCoordinate());
        macroChunkInstance.setRendered(false);
        macroChunkInstance.setHasGeometry(false);
    }

    void disposeMacro(MacroChunkInstance macroChunkInstance) {

        RetainedCallInstance retainedCallInstance = macroChunkInstance.getRetainedCall();

        if (retainedCallInstance != null) {
            disposeRetainedCall(retainedCallInstance);
            macroChunkInstance.clearModel();
        }

        disposeTreeModels(macroChunkInstance);
        disposeCanopy(macroChunkInstance);
        treeManager.removeMacroImpostorSites(macroChunkInstance.getCoordinate());

        UBOInstance positionUBOInstance = macroChunkInstance.getPositionUBO();

        if (positionUBOInstance != null) {
            uboManager.destroyInstance(positionUBOInstance);
            uboManager.destroyInstance(macroChunkInstance.getCoverageUBO());
            macroChunkInstance.setPositionUBO(null);
            macroChunkInstance.setCoverageUBO(null);
        }

        macroChunkInstance.setRendered(false);
        macroChunkInstance.setHasGeometry(false);
    }

    // Render \\

    void renderGridMacros(GridInstance gridInstance, WindowInstance windowInstance, FBOInstance worldFBOInstance) {

        Long2ObjectLinkedOpenHashMap<MacroChunkInstance> activeMacroChunks = gridInstance.getActiveMacroChunks();
        ObjectIterator<Long2ObjectMap.Entry<MacroChunkInstance>> iterator = activeMacroChunks
                .long2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            MacroChunkInstance macroChunkInstance = iterator.next().getValue();

            if (!macroChunkInstance.hasGeometry())
                continue;

            advanceTreeFade(macroChunkInstance);

            if (!frustumCullingSystem.isMacroVisible(macroChunkInstance.getAngleFromCenter(),
                    macroChunkInstance.getAngularRadius()))
                continue;

            refreshCoverage(macroChunkInstance, gridInstance);
            worldRenderManager.pushSurfaceCall(macroChunkInstance.getRetainedCall(), gridInstance, worldFBOInstance,
                    windowInstance);

            if (macroChunkInstance.getCanopyRetainedCall() != null)
                worldRenderManager.pushSurfaceCall(macroChunkInstance.getCanopyRetainedCall(), gridInstance,
                        worldFBOInstance, windowInstance);

            pushRetainedCalls(macroChunkInstance.getTreeRetainedCalls(), gridInstance, windowInstance,
                    worldFBOInstance);
            pushRetainedCalls(macroChunkInstance.getFadingTreeRetainedCalls(), gridInstance, windowInstance,
                    worldFBOInstance);
        }
    }

    // Coverage \\

    private void refreshCoverage(MacroChunkInstance macroChunkInstance, GridInstance gridInstance) {

        long anchorCoordinate = gridInstance.getActiveChunkCoordinate();
        int drawnRevision = worldRenderManager.getDrawnRevision();

        if (macroChunkInstance.isCoverageCurrent(anchorCoordinate, drawnRevision))
            return;

        resolveCoverage(macroChunkInstance, gridInstance);
        macroChunkInstance.setCoverageCurrent(anchorCoordinate, drawnRevision);

        int[] coverageWords = macroChunkInstance.getCoverageWords();

        if (Arrays.equals(coverageWords, coverageScratch))
            return;

        System.arraycopy(coverageScratch, 0, coverageWords, 0, coverageWords.length);
        pushCoverage(macroChunkInstance);
    }

    private void resolveCoverage(MacroChunkInstance macroChunkInstance, GridInstance gridInstance) {

        Arrays.fill(coverageScratch, 0);

        long coordinate = macroChunkInstance.getCoordinate();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                gridInstance.getWorldHandle(),
                gridInstance.getActiveChunkCoordinate(),
                coordinate);

        int gridHalf = gridInstance.getRenderHalf();
        int deltaX = Coordinate2Long.unpackX(delta);
        int deltaZ = Coordinate2Long.unpackY(delta);
        int firstX = Math.max(-gridHalf - deltaX, 0);
        int firstZ = Math.max(-gridHalf - deltaZ, 0);
        int endX = Math.min(gridHalf - deltaX, macroChunkSize);
        int endZ = Math.min(gridHalf - deltaZ, macroChunkSize);

        int originX = Coordinate2Long.unpackX(coordinate);
        int originZ = Coordinate2Long.unpackY(coordinate);

        for (int z = firstZ; z < endZ; z++) {
            for (int x = firstX; x < endX; x++) {

                long chunkCoordinate = Coordinate2Long.pack(originX + x, originZ + z);
                int index = z * macroChunkSize + x;

                if (worldRenderManager.isChunkDrawn(gridInstance, chunkCoordinate))
                    markCoverage(index);

                if (worldRenderManager.isChunkTreesShown(gridInstance, chunkCoordinate))
                    markCoverage(index + WorldSetting.MACRO_COVERAGE_TREE_BIT_OFFSET);
            }
        }
    }

    private void markCoverage(int bit) {
        coverageScratch[bit / coverageBitsPerWord] |= 1 << (bit % coverageBitsPerWord);
    }

    private void pushCoverage(MacroChunkInstance macroChunkInstance) {

        int[] coverageWords = macroChunkInstance.getCoverageWords();
        int componentCount = EngineSetting.VECTOR4_COMPONENT_COUNT;

        for (int i = 0; i < coverageVectors.length; i++) {
            int word = i * componentCount;

            coverageVectors[i].set(
                    coverageWords[word + EngineSetting.AXIS_X],
                    coverageWords[word + EngineSetting.AXIS_Y],
                    coverageWords[word + EngineSetting.AXIS_Z],
                    coverageWords[word + EngineSetting.AXIS_W]);
        }

        UBOInstance coverageUBOInstance = macroChunkInstance.getCoverageUBO();

        coverageUBOInstance.updateUniform(WorldSetting.UNIFORM_MACRO_COVERAGE, coverageVectors);
        uboManager.push(coverageUBOInstance);
    }
}

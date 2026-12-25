package application.bootstrap.worldpipeline.worldrendermanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicmodel.DynamicModelHandle;
import application.bootstrap.geometrypipeline.dynamicpacket.DynamicPacketInstance;
import application.bootstrap.geometrypipeline.dynamicpacket.DynamicPacketState;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.geometrypipeline.quadbuffer.QuadBufferInstance;
import application.bootstrap.geometrypipeline.quadbuffermanager.QuadBufferManager;
import application.bootstrap.geometrypipeline.quadpacket.QuadPacketInstance;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.oceanpipeline.wavemanager.WaveManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.render.RetainedCallInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.cloudmanager.CloudManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.grid.WaterTargetStruct;
import application.bootstrap.worldpipeline.gridslot.GridSlotHandle;
import application.bootstrap.worldpipeline.macrochunk.MacroChunkInstance;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class WorldRenderManager extends ManagerPackage {

    /*
     * Owns the GPU representation of every rendered chunk, mega and macro.
     * updateQuadEntries() reconciles a rebuilt terrain packet one entry per
     * material, each a quad buffer its shader pulls records from; a chunk's is
     * assembled into one shared staging packet, so no chunk keeps a merged copy.
     * updateEntries() does the same for a tree packet's meshes; both reupload into
     * the same buffers so per-window VAO clones stay valid, and released entries
     * are emptied and pooled per material so streaming never churns GPU objects or
     * garbage. A mega that has left its grid's mega queue keeps standing in for
     * its chunks until every one of them is individually on the GPU, so switching
     * representation never opens a hole. Every change to the entries advances the
     * drawn revision, so MacroRenderSystem, which owns distant macro terrain,
     * re-resolves which chunks a grid draws only when that can have changed, and
     * MacroWaterRenderSystem owns the grid's distant sea plane. Water, any
     * material reading OceanData, never enters the G-buffer: it is drawn forward
     * into the grid's water target, after deferred lighting, with the grid's light
     * and sky data and the scene it refracts and reflects bound on each push.
     * Every other material whose shader reads the cloud noise, for the clouds'
     * shadows, has it bound on each push with the grid's sunlight, weather map and snow,
     * since the shared buffers behind those blocks are never written.
     * pushSurfaceCall() and pushWaterCall() are the single call sites for both,
     * shared by chunks, megas and macros, and every draw they submit is a retained
     * call made once with its model, so a frame only appends what it shows to
     * batches already sorted. prepareMaterial() gives a cloned material the
     * textures that never change once: the cloud noise, the sea noise map, and the
     * water's baked detail noise and caustic phase table. Trees are entries of
     * their own beside the terrain — a chunk's full trees, a mega's stand-ins —
     * drawn whenever the terrain they belong to is, so a tree that changes
     * reuploads only itself. Until a mega's stand-ins land, the trees its chunks
     * still hold stand in for them, so no forest blinks out as the player walks
     * away from it. A chunk or mega that redraws its trees keeps the ones it drew
     * before for TREE_FADE_SECONDS: the new ones rise through a dither pattern
     * over the first half while the old stand whole, and only then do the old fall
     * away through it, so a crown is never thinner than one whole look, its leaves
     * never flickering where the two looks' cards cover different pixels. A chunk
     * whose trees are taken down lets them fall away over its mega's stand-ins, so
     * a tree changing its look never pops.
     */

    // Internal
    private MaterialManager materialManager;
    private ModelManager modelManager;
    private MeshManager meshManager;
    private QuadBufferManager quadBufferManager;
    private RenderManager renderManager;
    private WorldStreamManager worldStreamManager;
    private CloudManager cloudManager;
    private TextureManager textureManager;
    private WaveManager waveManager;
    private FrustumCullingSystem frustumCullingSystem;
    private MacroRenderSystem macroRenderSystem;
    private MacroWaterRenderSystem macroWaterRenderSystem;

    // Entries
    private Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> chunkEntries;
    private Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> megaEntries;
    private LongOpenHashSet emptyChunks;

    // Texture Users
    private Long2IntOpenHashMap chunkTextureUsers;
    private Long2IntOpenHashMap treeTextureUsers;

    // Tree Entries
    private TreeEntries chunkTrees;
    private TreeEntries megaTrees;
    private LongOpenHashSet drawnMegaTrees;
    private LongOpenHashSet drawnChunkTrees;
    private int treeDrawnRevision;

    // Tree Fades
    private Float[] treeFadeRising;
    private Float[] treeFadeFalling;

    // Stand-In
    private LongOpenHashSet resolvedStandIns;
    private LongOpenHashSet standInMegas;

    // Water
    private FBOInstance waterFBOInstance;
    private int waterSceneColorTexture;
    private int waterSceneDepthTexture;
    private int waterSkyColorTexture;
    private int waterCloudColorTexture;
    private int waterCloudDistanceTexture;

    // Pools
    private Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialID2RenderEntryPool;
    private ObjectArrayList<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> materialEntriesPool;
    private ObjectArrayList<ObjectArrayList<RenderEntry>> bucketListPool;
    private int renderEntryPoolMax;

    // Scratch
    private QuadPacketInstance chunkStagingQuadPacketInstance;
    private IntOpenHashSet seenMaterials;
    private FloatArrayList emptyVertices;
    private ShortArrayList emptyIndices;

    // Settings
    private int batchedChunks;

    // Drawn State
    private int drawnRevision;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.frustumCullingSystem = create(FrustumCullingSystem.class);
        this.macroRenderSystem = create(MacroRenderSystem.class);
        this.macroWaterRenderSystem = create(MacroWaterRenderSystem.class);

        // Entries
        this.chunkEntries = new Long2ObjectOpenHashMap<>();
        this.megaEntries = new Long2ObjectOpenHashMap<>();
        this.emptyChunks = new LongOpenHashSet();

        // Texture Users
        this.chunkTextureUsers = new Long2IntOpenHashMap();
        this.chunkTextureUsers.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.treeTextureUsers = new Long2IntOpenHashMap();
        this.treeTextureUsers.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        // Tree Entries
        this.chunkTrees = new TreeEntries();
        this.megaTrees = new TreeEntries();
        this.drawnMegaTrees = new LongOpenHashSet();
        this.drawnChunkTrees = new LongOpenHashSet();

        // Tree Fades
        this.treeFadeRising = new Float[WorldSetting.TREE_FADE_STEPS + 1];
        this.treeFadeFalling = new Float[WorldSetting.TREE_FADE_STEPS + 1];

        for (int step = 0; step <= WorldSetting.TREE_FADE_STEPS; step++) {
            float share = (float) step / WorldSetting.TREE_FADE_STEPS;

            treeFadeRising[step] = 1f - Math.min(1f, share * EngineSetting.HALVES_PER_WHOLE);
            treeFadeFalling[step] = -Math.max(0f, share * EngineSetting.HALVES_PER_WHOLE - 1f);
        }

        // Stand-In
        this.resolvedStandIns = new LongOpenHashSet();
        this.standInMegas = new LongOpenHashSet();

        // Pools
        this.materialID2RenderEntryPool = new Int2ObjectOpenHashMap<>();
        this.materialEntriesPool = new ObjectArrayList<>();
        this.bucketListPool = new ObjectArrayList<>();
        this.renderEntryPoolMax = WorldSetting.WORLD_RENDER_ENTRY_POOL_MAX_PER_MATERIAL;

        // Scratch
        this.chunkStagingQuadPacketInstance = create(QuadPacketInstance.class);
        this.seenMaterials = new IntOpenHashSet();
        this.emptyVertices = new FloatArrayList();
        this.emptyIndices = new ShortArrayList();

        // Settings
        this.batchedChunks = EngineSetting.MEGA_CHUNK_SIZE * EngineSetting.MEGA_CHUNK_SIZE;
    }

    @Override
    protected void get() {

        this.materialManager = get(MaterialManager.class);
        this.modelManager = get(ModelManager.class);
        this.meshManager = get(MeshManager.class);
        this.quadBufferManager = get(QuadBufferManager.class);
        this.renderManager = get(RenderManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.cloudManager = get(CloudManager.class);
        this.textureManager = get(TextureManager.class);
        this.waveManager = get(WaveManager.class);
    }

    @Override
    protected void lateUpdate() {

        advanceTreeFades(chunkTrees);
        advanceTreeFades(megaTrees);
        renderWorld();
    }

    // Render \\

    private void renderWorld() {

        if (!worldStreamManager.hasGrids())
            return;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] gridElements = grids.elements();
        int gridCount = grids.size();

        for (int g = 0; g < gridCount; g++) {

            GridInstance gridInstance = (GridInstance) gridElements[g];

            WindowInstance windowInstance = gridInstance.getWindowInstance();
            FBOInstance worldFBOInstance = gridInstance.getRenderTargetFbo();

            if (windowInstance == null || worldFBOInstance == null)
                continue;

            if (gridInstance.isGroundHidden()) {
                renderManager.ensureFboRendered(worldFBOInstance, windowInstance);
                continue;
            }

            frustumCullingSystem.refresh(gridInstance);
            resolveWaterTarget(gridInstance);

            macroRenderSystem.renderGridMacros(gridInstance, windowInstance, worldFBOInstance);

            if (waterFBOInstance != null)
                macroWaterRenderSystem.renderGridWater(gridInstance, windowInstance);

            renderGridMegas(gridInstance, windowInstance, worldFBOInstance);
            renderGridChunks(gridInstance, windowInstance, worldFBOInstance);
        }
    }

    private void renderGridMegas(
            GridInstance gridInstance,
            WindowInstance windowInstance,
            FBOInstance worldFBOInstance) {

        Long2ObjectLinkedOpenHashMap<GridSlotHandle> megaQueue = gridInstance.getMegaRenderQueue();
        ObjectIterator<Long2ObjectMap.Entry<GridSlotHandle>> iterator = megaQueue.long2ObjectEntrySet().fastIterator();

        while (iterator.hasNext()) {

            Long2ObjectMap.Entry<GridSlotHandle> queued = iterator.next();
            long coordinate = queued.getLongKey();
            GridSlotHandle gridSlotHandle = queued.getValue();

            if (!frustumCullingSystem.isMegaVisible(gridSlotHandle))
                continue;

            Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = megaEntries.get(coordinate);

            if (materialEntries == null) {
                renderCoveredChunksIndividually(gridSlotHandle, gridInstance, windowInstance, worldFBOInstance);
                continue;
            }

            pushEntries(materialEntries, gridSlotHandle.getSlotUBO(), gridInstance, worldFBOInstance, windowInstance);

            if (drawnMegaTrees.contains(coordinate)) {
                pushTrees(megaTrees, coordinate, gridSlotHandle.getSlotUBO(), gridInstance, worldFBOInstance,
                        windowInstance);
                pushCoveredChunkFades(gridSlotHandle, gridInstance, windowInstance, worldFBOInstance);
            } else
                pushCoveredChunkTrees(gridSlotHandle, gridInstance, windowInstance, worldFBOInstance);
        }
    }

    private void pushCoveredChunkFades(
            GridSlotHandle megaGridSlotHandle,
            GridInstance gridInstance,
            WindowInstance windowInstance,
            FBOInstance worldFBOInstance) {

        if (chunkTrees.fadingEntries.isEmpty())
            return;

        ObjectArrayList<GridSlotHandle> coveredSlots = megaGridSlotHandle.getCoveredSlots();

        for (int i = 0; i < coveredSlots.size(); i++) {

            GridSlotHandle coveredGridSlotHandle = coveredSlots.get(i);
            long chunkCoordinate = coveredGridSlotHandle.getChunkCoordinate();

            if (!chunkTrees.fadingEntries.containsKey(chunkCoordinate)
                    || !frustumCullingSystem.isChunkVisible(coveredGridSlotHandle))
                continue;

            pushFadingTrees(
                    chunkTrees, chunkCoordinate, resolveTreeFadeStep(chunkTrees, chunkCoordinate),
                    coveredGridSlotHandle.getSlotUBO(), gridInstance, worldFBOInstance, windowInstance);
        }
    }

    private void pushCoveredChunkTrees(
            GridSlotHandle megaGridSlotHandle,
            GridInstance gridInstance,
            WindowInstance windowInstance,
            FBOInstance worldFBOInstance) {

        ObjectArrayList<GridSlotHandle> coveredSlots = megaGridSlotHandle.getCoveredSlots();

        for (int i = 0; i < coveredSlots.size(); i++) {

            GridSlotHandle coveredGridSlotHandle = coveredSlots.get(i);

            if (frustumCullingSystem.isChunkVisible(coveredGridSlotHandle))
                pushTrees(chunkTrees, coveredGridSlotHandle.getChunkCoordinate(), coveredGridSlotHandle.getSlotUBO(),
                        gridInstance,
                        worldFBOInstance, windowInstance);
        }
    }

    private void renderCoveredChunksIndividually(
            GridSlotHandle megaGridSlotHandle,
            GridInstance gridInstance,
            WindowInstance windowInstance,
            FBOInstance worldFBOInstance) {

        ObjectArrayList<GridSlotHandle> coveredSlots = megaGridSlotHandle.getCoveredSlots();

        for (int i = 0; i < coveredSlots.size(); i++) {

            GridSlotHandle coveredGridSlotHandle = coveredSlots.get(i);

            if (!frustumCullingSystem.isChunkVisible(coveredGridSlotHandle))
                continue;

            pushChunk(coveredGridSlotHandle.getChunkCoordinate(), coveredGridSlotHandle.getSlotUBO(), gridInstance,
                    worldFBOInstance, windowInstance);
        }
    }

    private void renderGridChunks(
            GridInstance gridInstance,
            WindowInstance windowInstance,
            FBOInstance worldFBOInstance) {

        Long2ObjectLinkedOpenHashMap<GridSlotHandle> chunkQueue = gridInstance.getChunkRenderQueue();
        Long2ObjectLinkedOpenHashMap<GridSlotHandle> megaQueue = gridInstance.getMegaRenderQueue();
        ObjectIterator<Long2ObjectMap.Entry<GridSlotHandle>> iterator = chunkQueue.long2ObjectEntrySet().fastIterator();

        resolvedStandIns.clear();
        standInMegas.clear();

        while (iterator.hasNext()) {

            Long2ObjectMap.Entry<GridSlotHandle> queued = iterator.next();
            long coordinate = queued.getLongKey();
            GridSlotHandle gridSlotHandle = queued.getValue();
            long megaCoordinate = Coordinate2Long.toMegaChunkCoordinate(coordinate);

            if (megaQueue.containsKey(megaCoordinate))
                continue;

            if (renderStandInMega(gridInstance, megaCoordinate, windowInstance, worldFBOInstance))
                continue;

            if (!frustumCullingSystem.isChunkVisible(gridSlotHandle))
                continue;

            pushChunk(coordinate, gridSlotHandle.getSlotUBO(), gridInstance, worldFBOInstance, windowInstance);
        }
    }

    private void pushChunk(
            long coordinate,
            UBOInstance slotUBOInstance,
            GridInstance gridInstance,
            FBOInstance worldFBOInstance,
            WindowInstance windowInstance) {

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = chunkEntries.get(coordinate);

        if (materialEntries == null && !emptyChunks.contains(coordinate))
            return;

        if (materialEntries != null)
            pushEntries(materialEntries, slotUBOInstance, gridInstance, worldFBOInstance, windowInstance);

        pushTrees(chunkTrees, coordinate, slotUBOInstance, gridInstance, worldFBOInstance, windowInstance);
    }

    private boolean renderStandInMega(
            GridInstance gridInstance,
            long megaCoordinate,
            WindowInstance windowInstance,
            FBOInstance worldFBOInstance) {

        if (!resolvedStandIns.add(megaCoordinate))
            return standInMegas.contains(megaCoordinate);

        if (!isMegaStandingIn(gridInstance, megaCoordinate))
            return false;

        standInMegas.add(megaCoordinate);

        GridSlotHandle megaGridSlotHandle = gridInstance.getGridSlotForChunk(megaCoordinate);

        if (frustumCullingSystem.isMegaVisible(megaGridSlotHandle)) {
            pushEntries(megaEntries.get(megaCoordinate), megaGridSlotHandle.getSlotUBO(), gridInstance,
                    worldFBOInstance, windowInstance);
            pushTrees(megaTrees, megaCoordinate, megaGridSlotHandle.getSlotUBO(), gridInstance, worldFBOInstance,
                    windowInstance);
        }

        return true;
    }

    private void pushTrees(
            TreeEntries trees,
            long coordinate,
            UBOInstance slotUBOInstance,
            GridInstance gridInstance,
            FBOInstance worldFBOInstance,
            WindowInstance windowInstance) {

        int step = resolveTreeFadeStep(trees, coordinate);
        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = trees.entries.get(coordinate);

        if (materialEntries != null) {
            applyTreeFade(materialEntries, treeFadeRising[step]);
            pushEntries(materialEntries, slotUBOInstance, gridInstance, worldFBOInstance, windowInstance);
        }

        pushFadingTrees(trees, coordinate, step, slotUBOInstance, gridInstance, worldFBOInstance, windowInstance);
    }

    private void pushFadingTrees(
            TreeEntries trees,
            long coordinate,
            int step,
            UBOInstance slotUBOInstance,
            GridInstance gridInstance,
            FBOInstance worldFBOInstance,
            WindowInstance windowInstance) {

        if (step == WorldSetting.TREE_FADE_STEPS)
            return;

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> fadingEntries = trees.fadingEntries.get(coordinate);

        if (fadingEntries == null)
            return;

        applyTreeFade(fadingEntries, treeFadeFalling[step]);
        pushEntries(fadingEntries, slotUBOInstance, gridInstance, worldFBOInstance, windowInstance);
    }

    private void pushEntries(
            Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries,
            UBOInstance slotUBOInstance,
            GridInstance gridInstance,
            FBOInstance worldFBOInstance,
            WindowInstance windowInstance) {

        ObjectIterator<Int2ObjectMap.Entry<ObjectArrayList<RenderEntry>>> iterator = materialEntries
                .int2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            ObjectArrayList<RenderEntry> bucketList = iterator.next().getValue();

            for (int i = 0; i < bucketList.size(); i++) {

                RenderEntry renderEntry = bucketList.get(i);

                renderEntry.modelInstance.getMaterial().setUBO(slotUBOInstance);

                if (renderEntry.usesOceanData)
                    pushWaterCall(renderEntry.retainedCallInstance, gridInstance, windowInstance);
                else
                    pushSurfaceCall(renderEntry.retainedCallInstance, gridInstance, worldFBOInstance, windowInstance);
            }
        }
    }

    // Surface \\

    void prepareMaterial(MaterialInstance materialInstance) {

        if (materialInstance.getUniform(WeatherSetting.UNIFORM_CLOUD_NOISE) != null)
            materialInstance.setUniform(WeatherSetting.UNIFORM_CLOUD_NOISE, cloudManager.getCloudNoiseTexture());

        if (materialInstance.getUniform(OceanSetting.UNIFORM_OCEAN_SEA_NOISE) != null)
            materialInstance.setUniform(OceanSetting.UNIFORM_OCEAN_SEA_NOISE, waveManager.getSeaNoiseTexture());

        if (materialInstance.getUniform(OceanSetting.UNIFORM_OCEAN_DETAIL_NOISE) != null)
            materialInstance.setUniform(OceanSetting.UNIFORM_OCEAN_DETAIL_NOISE, waveManager.getDetailNoiseTexture());

        if (materialInstance.getUniform(OceanSetting.UNIFORM_OCEAN_CAUSTIC_PHASES) != null)
            materialInstance.setUniform(
                    OceanSetting.UNIFORM_OCEAN_CAUSTIC_PHASES, waveManager.getCausticPhaseTexture());
    }

    void pushSurfaceCall(
            RetainedCallInstance retainedCallInstance,
            GridInstance gridInstance,
            FBOInstance worldFBOInstance,
            WindowInstance windowInstance) {

        MaterialInstance materialInstance = retainedCallInstance.getModelInstance().getMaterial();

        if (materialInstance.getUniform(WeatherSetting.UNIFORM_CLOUD_NOISE) != null) {
            materialInstance.setUBO(gridInstance.getSunLightUBO());
            materialInstance.setUBO(gridInstance.getWeatherMapUBO());
            materialInstance.setUBO(gridInstance.getSnowDataUBO());
        }

        if (materialInstance.getUniform(WeatherSetting.UNIFORM_SNOW_TRAIL_TEXTURE) != null)
            materialInstance.setUniform(
                    WeatherSetting.UNIFORM_SNOW_TRAIL_TEXTURE, gridInstance.getSnowInstance().getTrailTexture());

        renderManager.pushRetainedCall(retainedCallInstance, worldFBOInstance, WorldSetting.DEFAULT_RENDER_DEPTH,
                windowInstance);
    }

    // Water \\

    private void resolveWaterTarget(GridInstance gridInstance) {

        WaterTargetStruct waterTargetStruct = gridInstance.getWaterTarget();

        if (waterTargetStruct == null) {
            waterFBOInstance = null;
            return;
        }

        waterFBOInstance = waterTargetStruct.getWaterFbo();
        waterSceneColorTexture = waterTargetStruct.getSceneColorTexture();
        waterSceneDepthTexture = waterTargetStruct.getSceneDepthTexture();
        waterSkyColorTexture = waterTargetStruct.getSkyColorTexture();
        waterCloudColorTexture = waterTargetStruct.getCloudColorTexture();
        waterCloudDistanceTexture = waterTargetStruct.getCloudDistanceTexture();
    }

    void pushWaterCall(
            RetainedCallInstance retainedCallInstance,
            GridInstance gridInstance,
            WindowInstance windowInstance) {

        if (waterFBOInstance == null)
            return;

        MaterialInstance materialInstance = retainedCallInstance.getModelInstance().getMaterial();

        materialInstance.setUBO(gridInstance.getOceanDataUBO());
        materialInstance.setUBO(gridInstance.getSunLightUBO());
        materialInstance.setUBO(gridInstance.getMoonLightUBO());
        materialInstance.setUBO(gridInstance.getSkyColorUBO());

        materialInstance.setUniform(OceanSetting.UNIFORM_WATER_SCENE_COLOR, waterSceneColorTexture);
        materialInstance.setUniform(OceanSetting.UNIFORM_WATER_SCENE_DEPTH, waterSceneDepthTexture);
        materialInstance.setUniform(OceanSetting.UNIFORM_WATER_SKY_COLOR, waterSkyColorTexture);
        materialInstance.setUniform(OceanSetting.UNIFORM_WATER_CLOUD_COLOR, waterCloudColorTexture);
        materialInstance.setUniform(OceanSetting.UNIFORM_WATER_CLOUD_DISTANCE, waterCloudDistanceTexture);

        renderManager.pushRetainedCall(retainedCallInstance, waterFBOInstance, WorldSetting.DEFAULT_RENDER_DEPTH,
                windowInstance);
    }

    // Update \\

    public boolean addChunkInstance(ChunkInstance chunkInstance) {

        long coordinate = chunkInstance.getCoordinate();

        chunkInstance.assemble(chunkStagingQuadPacketInstance);

        if (chunkStagingQuadPacketInstance.getState() != DynamicPacketState.EMPTY) {

            if (emptyChunks.remove(coordinate))
                drawnRevision++;

            boolean drawn = updateQuadEntries(coordinate, chunkStagingQuadPacketInstance, chunkEntries);

            if (drawn)
                updateTextureUser(chunkTextureUsers, coordinate, chunkStagingQuadPacketInstance.getTiles());

            chunkStagingQuadPacketInstance.clear();
            return drawn;
        }

        if (!hasGridSlotForChunk(coordinate))
            return false;

        removeEntries(coordinate, chunkEntries);
        removeTextureUser(chunkTextureUsers, coordinate);

        if (emptyChunks.add(coordinate))
            drawnRevision++;

        return true;
    }

    public boolean addMegaInstance(WorldRenderInstance worldRenderInstance) {
        return updateQuadEntries(
                worldRenderInstance.getCoordinate(), worldRenderInstance.getQuadPacketInstance(), megaEntries);
    }

    // Trees \\

    public boolean addChunkTrees(long coordinate, DynamicPacketInstance treeDynamicPacketInstance) {

        if (!updateTrees(coordinate, treeDynamicPacketInstance, chunkTrees)) {

            if (drawnChunkTrees.remove(coordinate))
                drawnRevision++;

            return false;
        }

        if (drawnChunkTrees.add(coordinate)) {
            drawnRevision++;
            treeDrawnRevision++;
        }

        updateTextureUser(treeTextureUsers, coordinate, treeDynamicPacketInstance.getTiles());

        return true;
    }

    public void removeChunkTrees(long coordinate) {

        if (drawnChunkTrees.remove(coordinate)) {
            drawnRevision++;
            treeDrawnRevision++;
        }

        retireTrees(coordinate, chunkTrees);
        removeTextureUser(treeTextureUsers, coordinate);
    }

    public boolean addMegaTrees(long coordinate, DynamicPacketInstance treeDynamicPacketInstance) {

        if (!updateTrees(coordinate, treeDynamicPacketInstance, megaTrees))
            return false;

        if (drawnMegaTrees.add(coordinate)) {
            drawnRevision++;
            treeDrawnRevision++;
        }

        return true;
    }

    public boolean isMegaTreesDrawn(long megaCoordinate) {
        return drawnMegaTrees.contains(megaCoordinate);
    }

    private boolean updateTrees(long coordinate, DynamicPacketInstance treeDynamicPacketInstance, TreeEntries trees) {

        if (!hasGridSlotForChunk(coordinate)) {
            removeTrees(coordinate, trees);
            return false;
        }

        retireTrees(coordinate, trees);

        if (treeDynamicPacketInstance.getState() == DynamicPacketState.READY)
            updateEntries(coordinate, treeDynamicPacketInstance, trees.entries);

        return true;
    }

    private void removeTrees(long coordinate, TreeEntries trees) {

        removeEntries(coordinate, trees.entries);
        removeEntries(coordinate, trees.fadingEntries);
        trees.fadeAges.remove(coordinate);
    }

    // Tree Fades \\

    private void retireTrees(long coordinate, TreeEntries trees) {

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = trees.entries.remove(coordinate);

        if (materialEntries == null)
            return;

        drawnRevision++;

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> earlier = trees.fadingEntries.put(
                coordinate, materialEntries);

        if (earlier != null)
            releaseMaterialEntries(earlier);

        trees.fadeAges.put(coordinate, 0f);
    }

    private void advanceTreeFades(TreeEntries trees) {

        if (trees.fadeAges.isEmpty())
            return;

        float deltaTime = internal.getDeltaTime();
        ObjectIterator<Long2FloatMap.Entry> iterator = trees.fadeAges.long2FloatEntrySet().fastIterator();

        while (iterator.hasNext()) {

            Long2FloatMap.Entry fade = iterator.next();
            float age = fade.getFloatValue() + deltaTime;

            if (age < WorldSetting.TREE_FADE_SECONDS) {
                fade.setValue(age);
                continue;
            }

            removeEntries(fade.getLongKey(), trees.fadingEntries);
            iterator.remove();
        }
    }

    private int resolveTreeFadeStep(TreeEntries trees, long coordinate) {

        float age = trees.fadeAges.get(coordinate);

        if (age < 0f)
            return WorldSetting.TREE_FADE_STEPS;

        return resolveTreeFadeStep(age);
    }

    int resolveTreeFadeStep(float age) {
        return Math.min(
                (int) (age / WorldSetting.TREE_FADE_SECONDS * WorldSetting.TREE_FADE_STEPS),
                WorldSetting.TREE_FADE_STEPS);
    }

    Float getTreeFade(int step, boolean rising) {
        return rising ? treeFadeRising[step] : treeFadeFalling[step];
    }

    private void applyTreeFade(Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries, Float fade) {

        ObjectIterator<Int2ObjectMap.Entry<ObjectArrayList<RenderEntry>>> iterator = materialEntries
                .int2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            ObjectArrayList<RenderEntry> bucketList = iterator.next().getValue();

            for (int i = 0; i < bucketList.size(); i++) {

                MaterialInstance materialInstance = bucketList.get(i).modelInstance.getMaterial();

                if (materialInstance.getUniform(WorldSetting.UNIFORM_TREE_FADE) != null)
                    materialInstance.setUniform(WorldSetting.UNIFORM_TREE_FADE, fade);
            }
        }
    }

    // Macro \\

    public void placeMacroInstance(MacroChunkInstance macroChunkInstance, GridInstance gridInstance) {
        macroRenderSystem.placeMacro(macroChunkInstance, gridInstance);
    }

    public void addMacroInstance(MacroChunkInstance macroChunkInstance, GridInstance gridInstance) {

        macroRenderSystem.uploadMacro(macroChunkInstance);
        macroWaterRenderSystem.writeMask(macroChunkInstance, gridInstance);
    }

    public void removeMacroInstance(MacroChunkInstance macroChunkInstance, GridInstance gridInstance) {

        macroRenderSystem.hideMacro(macroChunkInstance);
        macroWaterRenderSystem.clearMask(macroChunkInstance, gridInstance);
    }

    public void disposeMacroInstance(MacroChunkInstance macroChunkInstance) {
        macroRenderSystem.disposeMacro(macroChunkInstance);
    }

    public void disposeMacroWater(GridInstance gridInstance) {
        macroWaterRenderSystem.disposeWater(gridInstance);
    }

    // Mega Readiness \\

    public boolean isMegaRendered(long megaCoordinate) {
        return megaEntries.containsKey(megaCoordinate);
    }

    // Mega Handoff \\

    public boolean isMegaStandingIn(GridInstance gridInstance, long megaCoordinate) {

        if (gridInstance.getMegaRenderQueue().containsKey(megaCoordinate) || !megaEntries.containsKey(megaCoordinate))
            return false;

        GridSlotHandle megaGridSlotHandle = gridInstance.getGridSlotForChunk(megaCoordinate);

        if (megaGridSlotHandle == null)
            return false;

        ObjectArrayList<GridSlotHandle> coveredSlots = megaGridSlotHandle.getCoveredSlots();

        if (coveredSlots.size() != batchedChunks)
            return false;

        Long2ObjectLinkedOpenHashMap<GridSlotHandle> chunkQueue = gridInstance.getChunkRenderQueue();

        for (int i = 0; i < coveredSlots.size(); i++) {

            long chunkCoordinate = coveredSlots.get(i).getChunkCoordinate();

            if (chunkQueue.containsKey(chunkCoordinate) && !isChunkRendered(chunkCoordinate))
                return true;
        }

        return false;
    }

    private boolean isChunkRendered(long chunkCoordinate) {
        return chunkEntries.containsKey(chunkCoordinate) || emptyChunks.contains(chunkCoordinate);
    }

    // Drawn State \\

    int getDrawnRevision() {
        return drawnRevision;
    }

    boolean isChunkTreesShown(GridInstance gridInstance, long chunkCoordinate) {

        if (gridInstance.getGridSlotForChunk(chunkCoordinate) == null)
            return false;

        long megaCoordinate = Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate);

        if (gridInstance.getMegaRenderQueue().containsKey(megaCoordinate) && megaEntries.containsKey(megaCoordinate)
                || isMegaStandingIn(gridInstance, megaCoordinate))
            return drawnMegaTrees.contains(megaCoordinate);

        return drawnChunkTrees.contains(chunkCoordinate);
    }

    public boolean isChunkTreesOnGpu(long chunkCoordinate) {
        return drawnChunkTrees.contains(chunkCoordinate)
                || drawnMegaTrees.contains(Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate));
    }

    public int getTreeDrawnRevision() {
        return treeDrawnRevision;
    }

    boolean isChunkDrawn(GridInstance gridInstance, long chunkCoordinate) {

        if (gridInstance.getGridSlotForChunk(chunkCoordinate) == null)
            return false;

        long megaCoordinate = Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate);

        if (gridInstance.getMegaRenderQueue().containsKey(megaCoordinate) && megaEntries.containsKey(megaCoordinate))
            return true;

        if (isMegaStandingIn(gridInstance, megaCoordinate))
            return true;

        return isChunkRendered(chunkCoordinate);
    }

    // Entries \\

    private boolean updateQuadEntries(
            long coordinate,
            QuadPacketInstance quadPacketInstance,
            Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> entries) {

        if (!hasGridSlotForChunk(coordinate)) {
            removeEntries(coordinate, entries);
            return false;
        }

        if (quadPacketInstance.getState() != DynamicPacketState.READY)
            return false;

        drawnRevision++;

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = entries.get(coordinate);

        if (materialEntries == null) {
            materialEntries = acquireMaterialEntries();
            entries.put(coordinate, materialEntries);
        }

        seenMaterials.clear();

        for (int bucket = 0; bucket < quadPacketInstance.getBucketCount(); bucket++) {

            IntArrayList records = quadPacketInstance.getBucketRecords(bucket);

            if (records.isEmpty())
                continue;

            int materialID = quadPacketInstance.getBucketMaterialID(bucket);
            int stride = quadPacketInstance.getBucketStride(bucket);
            ObjectArrayList<RenderEntry> renderBuckets = materialEntries.get(materialID);

            if (renderBuckets == null) {
                renderBuckets = acquireBucketList();
                materialEntries.put(materialID, renderBuckets);
            }

            if (renderBuckets.isEmpty())
                renderBuckets.add(acquireQuadEntry(materialID, records, stride));
            else
                uploadQuadEntry(renderBuckets.get(0), records, stride);

            seenMaterials.add(materialID);
        }

        return pruneUnseenMaterials(coordinate, materialEntries, entries);
    }

    private boolean updateEntries(
            long coordinate,
            DynamicPacketInstance dynamicPacketInstance,
            Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> entries) {

        if (!hasGridSlotForChunk(coordinate)) {
            removeEntries(coordinate, entries);
            return false;
        }

        if (dynamicPacketInstance.getState() != DynamicPacketState.READY)
            return false;

        drawnRevision++;

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = entries.get(coordinate);

        if (materialEntries == null) {
            materialEntries = acquireMaterialEntries();
            entries.put(coordinate, materialEntries);
        }

        seenMaterials.clear();

        ObjectIterator<Int2ObjectMap.Entry<ObjectArrayList<DynamicModelHandle>>> sourceIterator = dynamicPacketInstance
                .getMaterialID2ModelCollection()
                .int2ObjectEntrySet()
                .fastIterator();

        while (sourceIterator.hasNext()) {

            Int2ObjectMap.Entry<ObjectArrayList<DynamicModelHandle>> entry = sourceIterator.next();
            int materialID = entry.getIntKey();
            ObjectArrayList<DynamicModelHandle> sourceBuckets = entry.getValue();
            ObjectArrayList<RenderEntry> renderBuckets = materialEntries.get(materialID);

            if (renderBuckets == null) {
                renderBuckets = acquireBucketList();
                materialEntries.put(materialID, renderBuckets);
            }

            int liveCount = 0;

            for (int i = 0; i < sourceBuckets.size(); i++) {

                DynamicModelHandle dynamicModelHandle = sourceBuckets.get(i);

                if (dynamicModelHandle.isEmpty())
                    continue;

                if (liveCount < renderBuckets.size())
                    uploadEntry(renderBuckets.get(liveCount), dynamicModelHandle);
                else
                    renderBuckets.add(acquireEntry(materialID, dynamicModelHandle));

                liveCount++;
            }

            while (renderBuckets.size() > liveCount)
                releaseEntry(renderBuckets.remove(renderBuckets.size() - 1));

            if (renderBuckets.isEmpty()) {
                materialEntries.remove(materialID);
                bucketListPool.push(renderBuckets);
            } else
                seenMaterials.add(materialID);
        }

        return pruneUnseenMaterials(coordinate, materialEntries, entries);
    }

    private boolean pruneUnseenMaterials(
            long coordinate,
            Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries,
            Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> entries) {

        ObjectIterator<Int2ObjectMap.Entry<ObjectArrayList<RenderEntry>>> iterator = materialEntries
                .int2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            Int2ObjectMap.Entry<ObjectArrayList<RenderEntry>> entry = iterator.next();

            if (seenMaterials.contains(entry.getIntKey()))
                continue;

            releaseBucketList(entry.getValue());
            iterator.remove();
        }

        if (materialEntries.isEmpty()) {
            entries.remove(coordinate);
            materialEntriesPool.push(materialEntries);
            return false;
        }

        return true;
    }

    private boolean hasGridSlotForChunk(long coordinate) {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {
            if (((GridInstance) elements[i]).getGridSlotForChunk(coordinate) != null)
                return true;
        }

        return false;
    }

    // Removal \\

    public void removeChunkInstance(long coordinate) {

        if (emptyChunks.remove(coordinate))
            drawnRevision++;

        removeEntries(coordinate, chunkEntries);
        removeTextureUser(chunkTextureUsers, coordinate);
    }

    // Texture Users \\

    private void updateTextureUser(
            Long2IntOpenHashMap users,
            long coordinate,
            TextureTileSetStruct textureTileSetStruct) {

        if (textureTileSetStruct.isEmpty()) {
            removeTextureUser(users, coordinate);
            return;
        }

        int user = users.get(coordinate);

        if (user != EngineSetting.INDEX_NOT_FOUND) {
            textureManager.setTextureUserTiles(user, textureTileSetStruct.getTileIDs());
            return;
        }

        float minX = Coordinate2Long.unpackX(coordinate) * (float) EngineSetting.CHUNK_SIZE;
        float minZ = Coordinate2Long.unpackY(coordinate) * (float) EngineSetting.CHUNK_SIZE;

        users.put(coordinate, textureManager.registerTextureUser(
                textureTileSetStruct.getTileIDs(), minX, minZ, minX + EngineSetting.CHUNK_SIZE,
                minZ + EngineSetting.CHUNK_SIZE));
    }

    private void removeTextureUser(Long2IntOpenHashMap users, long coordinate) {

        int user = users.remove(coordinate);

        if (user != EngineSetting.INDEX_NOT_FOUND)
            textureManager.removeTextureUser(user);
    }

    public void removeMegaInstance(long coordinate) {

        removeEntries(coordinate, megaEntries);
        removeTrees(coordinate, megaTrees);

        if (drawnMegaTrees.remove(coordinate))
            treeDrawnRevision++;
    }

    private void removeEntries(
            long coordinate,
            Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> entries) {

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = entries.remove(coordinate);

        if (materialEntries == null)
            return;

        drawnRevision++;
        releaseMaterialEntries(materialEntries);
    }

    // Pools \\

    private Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> acquireMaterialEntries() {
        return materialEntriesPool.isEmpty() ? new Int2ObjectOpenHashMap<>() : materialEntriesPool.pop();
    }

    private void releaseMaterialEntries(Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries) {

        ObjectIterator<Int2ObjectMap.Entry<ObjectArrayList<RenderEntry>>> iterator = materialEntries
                .int2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext())
            releaseBucketList(iterator.next().getValue());

        materialEntries.clear();
        materialEntriesPool.push(materialEntries);
    }

    private ObjectArrayList<RenderEntry> acquireBucketList() {
        return bucketListPool.isEmpty() ? new ObjectArrayList<>() : bucketListPool.pop();
    }

    private void releaseBucketList(ObjectArrayList<RenderEntry> bucketList) {

        for (int i = 0; i < bucketList.size(); i++)
            releaseEntry(bucketList.get(i));

        bucketList.clear();
        bucketListPool.push(bucketList);
    }

    private RenderEntry acquireEntry(int materialID, DynamicModelHandle bucketDynamicModelHandle) {

        ObjectArrayList<RenderEntry> pool = materialID2RenderEntryPool.get(materialID);

        while (pool != null && !pool.isEmpty()) {

            RenderEntry pooledRenderEntry = pool.pop();

            if (pooledRenderEntry.vaoHandle == bucketDynamicModelHandle.getVAOHandle()) {
                uploadEntry(pooledRenderEntry, bucketDynamicModelHandle);
                return pooledRenderEntry;
            }

            disposeEntry(pooledRenderEntry);
        }

        MeshInstance meshInstance = meshManager.createMesh(
                bucketDynamicModelHandle.getVAOHandle(), bucketDynamicModelHandle.getVertices(),
                bucketDynamicModelHandle.getIndices());
        ModelInstance modelInstance = modelManager.createModel(meshInstance, cloneMaterial(materialID));

        return new RenderEntry(
                bucketDynamicModelHandle.getVAOHandle(),
                meshInstance,
                null,
                modelInstance,
                renderManager.createRetainedCall(modelInstance));
    }

    private RenderEntry acquireQuadEntry(int materialID, IntArrayList records, int stride) {

        ObjectArrayList<RenderEntry> pool = materialID2RenderEntryPool.get(materialID);

        while (pool != null && !pool.isEmpty()) {

            RenderEntry pooledRenderEntry = pool.pop();

            if (pooledRenderEntry.quadBufferInstance != null) {
                uploadQuadEntry(pooledRenderEntry, records, stride);
                return pooledRenderEntry;
            }

            disposeEntry(pooledRenderEntry);
        }

        QuadBufferInstance quadBufferInstance = quadBufferManager.createQuadBuffer(records, stride);
        MaterialInstance materialInstance = cloneMaterial(materialID);

        materialInstance.setUniform(GeometrySetting.UNIFORM_QUAD_BUFFER, quadBufferInstance.getTextureHandle());

        ModelInstance modelInstance = modelManager.createModel(quadBufferInstance.getMeshData(), materialInstance);

        return new RenderEntry(
                null,
                null,
                quadBufferInstance,
                modelInstance,
                renderManager.createRetainedCall(modelInstance));
    }

    private MaterialInstance cloneMaterial(int materialID) {

        MaterialInstance materialInstance = materialManager.cloneMaterial(materialID);

        prepareMaterial(materialInstance);

        return materialInstance;
    }

    private void releaseEntry(RenderEntry renderEntry) {

        int materialID = renderEntry.modelInstance.getMaterial().getMaterialID();
        ObjectArrayList<RenderEntry> pool = materialID2RenderEntryPool.get(materialID);

        if (pool == null) {
            pool = new ObjectArrayList<>();
            materialID2RenderEntryPool.put(materialID, pool);
        }

        if (pool.size() >= renderEntryPoolMax) {
            disposeEntry(renderEntry);
            return;
        }

        if (renderEntry.quadBufferInstance != null)
            quadBufferManager.empty(renderEntry.quadBufferInstance);
        else {
            meshManager.updateMesh(renderEntry.meshInstance, emptyVertices, emptyIndices);
            renderEntry.modelInstance.updateMeshData(renderEntry.meshInstance.getMeshData());
        }

        pool.push(renderEntry);
    }

    private void uploadEntry(RenderEntry renderEntry, DynamicModelHandle bucketDynamicModelHandle) {
        meshManager.updateMesh(renderEntry.meshInstance, bucketDynamicModelHandle.getVertices(),
                bucketDynamicModelHandle.getIndices());
        renderEntry.modelInstance.updateMeshData(renderEntry.meshInstance.getMeshData());
    }

    private void uploadQuadEntry(RenderEntry renderEntry, IntArrayList records, int stride) {
        quadBufferManager.upload(renderEntry.quadBufferInstance, records, stride);
        renderEntry.modelInstance.updateMeshData(renderEntry.quadBufferInstance.getMeshData());
    }

    private void disposeEntry(RenderEntry renderEntry) {

        renderManager.removeRetainedCall(renderEntry.retainedCallInstance);

        if (renderEntry.quadBufferInstance != null)
            quadBufferManager.removeQuadBuffer(renderEntry.quadBufferInstance);
        else
            modelManager.removeMesh(renderEntry.modelInstance);
    }

    // Tree Entries \\

    private static final class TreeEntries {

        final Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> entries;
        final Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> fadingEntries;
        final Long2FloatOpenHashMap fadeAges;

        TreeEntries() {

            this.entries = new Long2ObjectOpenHashMap<>();
            this.fadingEntries = new Long2ObjectOpenHashMap<>();
            this.fadeAges = new Long2FloatOpenHashMap();
            this.fadeAges.defaultReturnValue(WorldSetting.TREE_FADE_NONE);
        }
    }

    // Render Entry \\

    private static final class RenderEntry {

        final VAOHandle vaoHandle;
        final MeshInstance meshInstance;
        final QuadBufferInstance quadBufferInstance;
        final ModelInstance modelInstance;
        final RetainedCallInstance retainedCallInstance;
        final boolean usesOceanData;

        RenderEntry(
                VAOHandle vaoHandle,
                MeshInstance meshInstance,
                QuadBufferInstance quadBufferInstance,
                ModelInstance modelInstance,
                RetainedCallInstance retainedCallInstance) {

            this.vaoHandle = vaoHandle;
            this.meshInstance = meshInstance;
            this.quadBufferInstance = quadBufferInstance;
            this.modelInstance = modelInstance;
            this.retainedCallInstance = retainedCallInstance;
            this.usesOceanData = modelInstance.getMaterial().getShaderHandle()
                    .getCompiledUBOBlockNames().contains(OceanSetting.OCEAN_DATA_UBO);
        }
    }
}

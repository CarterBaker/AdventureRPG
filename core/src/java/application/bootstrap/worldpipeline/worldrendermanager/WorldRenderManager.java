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
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.weatherpipeline.cloudmanager.CloudManager;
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
     * assembled into one shared staging packet, so no chunk keeps a merged
     * copy. updateEntries() does the same for a tree packet's meshes; both reupload
     * into the same buffers so per-window VAO clones stay valid, and released
     * entries are emptied and pooled per material so streaming never churns GPU
     * objects or garbage. A mega that has left its grid's mega queue keeps
     * standing in for its chunks until every one of them is individually on the
     * GPU, so switching representation never opens a hole. Every change to the
     * entries advances the drawn revision, so MacroRenderSystem, which owns
     * distant macro terrain, re-resolves which chunks a grid draws only when
     * that can have changed, and MacroWaterRenderSystem owns the grid's
     * distant sea plane. Water, any material reading OceanData, never enters
     * the G-buffer: it is drawn forward into the grid's water target, after
     * deferred lighting, with the grid's light and sky data and the scene it
     * refracts and reflects bound on each push. Every other material whose
     * shader reads the cloud noise, for the clouds' shadows, has it bound on
     * each push with the grid's sunlight and weather map, since the shared
     * buffers behind those blocks are never written. pushSurfaceModel() and
     * pushWaterModel() are the single call sites for both, shared by chunks,
     * megas and macros. Trees are entries of their own beside the terrain —
     * a chunk's full trees, a mega's stand-ins — drawn whenever the terrain
     * they belong to is, so a tree that changes reuploads only itself. Until
     * a mega's stand-ins land, the trees its chunks still hold stand in for
     * them, so no forest blinks out as the player walks away from it. A chunk
     * or mega that redraws its trees keeps the ones it drew before for
     * TREE_FADE_SECONDS: the new ones rise through a dither pattern over the
     * first half while the old stand whole, and only then do the old fall
     * away through it, so a crown is never thinner than one whole look, its
     * leaves never flickering where the two looks' cards cover different
     * pixels. A chunk whose trees are taken down lets them fall away over its
     * mega's stand-ins, so a tree changing its look never pops.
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
    private FrustumCullingSystem frustumCullingSystem;
    private MacroRenderSystem macroRenderSystem;
    private MacroWaterRenderSystem macroWaterRenderSystem;

    // Entries
    private Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> chunkEntries;
    private Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> megaEntries;
    private LongOpenHashSet emptyChunks;

    // Texture Users — the texture user of every chunk whose terrain, and whose trees, are on the GPU
    private Long2IntOpenHashMap chunkTextureUsers;
    private Long2IntOpenHashMap treeTextureUsers;

    // Tree Entries
    private TreeEntries chunkTrees;
    private TreeEntries megaTrees;
    private LongOpenHashSet drawnMegaTrees;
    private LongOpenHashSet drawnChunkTrees;
    private int treeDrawnRevision;

    // Tree Fades — every fade step's value for the look rising in and the look falling away, boxed once
    private Float[] treeFadeRising;
    private Float[] treeFadeFalling;

    // Stand-In — resolved once per grid per frame
    private LongOpenHashSet resolvedStandIns;
    private LongOpenHashSet standInMegas;

    // Water — resolved once per grid per frame
    private FBOInstance waterFbo;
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
    private QuadPacketInstance chunkStaging;
    private IntOpenHashSet seenMaterials;
    private FloatArrayList emptyVertices;
    private ShortArrayList emptyIndices;

    // Settings
    private int batchedChunks;

    // Drawn State
    private int drawnRevision;

    // Base \\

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
        this.treeFadeRising = new Float[EngineSetting.TREE_FADE_STEPS + 1];
        this.treeFadeFalling = new Float[EngineSetting.TREE_FADE_STEPS + 1];

        // The new look rises over the first half while the old stands whole, then the old falls away over the
        // second, so two looks whose leaves cover different pixels never both stand half drawn
        for (int step = 0; step <= EngineSetting.TREE_FADE_STEPS; step++) {
            float share = (float) step / EngineSetting.TREE_FADE_STEPS;
            treeFadeRising[step] = 1f - Math.min(1f, share * 2f);
            treeFadeFalling[step] = -Math.max(0f, share * 2f - 1f);
        }

        // Stand-In
        this.resolvedStandIns = new LongOpenHashSet();
        this.standInMegas = new LongOpenHashSet();

        // Pools
        this.materialID2RenderEntryPool = new Int2ObjectOpenHashMap<>();
        this.materialEntriesPool = new ObjectArrayList<>();
        this.bucketListPool = new ObjectArrayList<>();
        this.renderEntryPoolMax = EngineSetting.WORLD_RENDER_ENTRY_POOL_MAX_PER_MATERIAL;

        // Scratch
        this.chunkStaging = create(QuadPacketInstance.class);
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

            GridInstance grid = (GridInstance) gridElements[g];

            WindowInstance window = grid.getWindowInstance();
            FBOInstance worldFbo = grid.getRenderTargetFbo();

            if (window == null || worldFbo == null)
                continue;

            frustumCullingSystem.refresh(grid);
            resolveWaterTarget(grid);

            macroRenderSystem.renderGridMacros(grid, window, worldFbo);

            if (waterFbo != null)
                macroWaterRenderSystem.renderGridWater(grid, window);

            renderGridMegas(grid, window, worldFbo);
            renderGridChunks(grid, window, worldFbo);
        }
    }

    private void renderGridMegas(GridInstance grid, WindowInstance window, FBOInstance worldFbo) {

        Long2ObjectLinkedOpenHashMap<GridSlotHandle> megaQueue = grid.getMegaRenderQueue();
        ObjectIterator<Long2ObjectMap.Entry<GridSlotHandle>> iterator = megaQueue.long2ObjectEntrySet().fastIterator();

        while (iterator.hasNext()) {

            Long2ObjectMap.Entry<GridSlotHandle> queued = iterator.next();
            long coordinate = queued.getLongKey();
            GridSlotHandle slot = queued.getValue();

            if (!frustumCullingSystem.isMegaVisible(slot))
                continue;

            Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = megaEntries.get(coordinate);

            if (materialEntries == null) {
                renderCoveredChunksIndividually(slot, grid, window, worldFbo);
                continue;
            }

            pushEntries(materialEntries, slot.getSlotUBO(), grid, worldFbo, window);

            if (drawnMegaTrees.contains(coordinate)) {
                pushTrees(megaTrees, coordinate, slot.getSlotUBO(), grid, worldFbo, window);
                pushCoveredChunkFades(slot, grid, window, worldFbo);
            } else
                pushCoveredChunkTrees(slot, grid, window, worldFbo);
        }
    }

    // The trees a mega's chunks drew before handing them to the mega, falling away over its stand-ins
    private void pushCoveredChunkFades(
            GridSlotHandle megaSlot,
            GridInstance grid,
            WindowInstance window,
            FBOInstance worldFbo) {

        if (chunkTrees.fadingEntries.isEmpty())
            return;

        ObjectArrayList<GridSlotHandle> coveredSlots = megaSlot.getCoveredSlots();

        for (int i = 0; i < coveredSlots.size(); i++) {

            GridSlotHandle coveredSlot = coveredSlots.get(i);
            long chunkCoordinate = coveredSlot.getChunkCoordinate();

            if (!chunkTrees.fadingEntries.containsKey(chunkCoordinate)
                    || !frustumCullingSystem.isChunkVisible(coveredSlot))
                continue;

            pushFadingTrees(
                    chunkTrees, chunkCoordinate, resolveTreeFadeStep(chunkTrees, chunkCoordinate),
                    coveredSlot.getSlotUBO(), grid, worldFbo, window);
        }
    }

    // A mega whose stand-ins are not on the GPU yet shows whatever trees its chunks still hold
    private void pushCoveredChunkTrees(
            GridSlotHandle megaSlot,
            GridInstance grid,
            WindowInstance window,
            FBOInstance worldFbo) {

        ObjectArrayList<GridSlotHandle> coveredSlots = megaSlot.getCoveredSlots();

        for (int i = 0; i < coveredSlots.size(); i++) {

            GridSlotHandle coveredSlot = coveredSlots.get(i);

            if (frustumCullingSystem.isChunkVisible(coveredSlot))
                pushTrees(chunkTrees, coveredSlot.getChunkCoordinate(), coveredSlot.getSlotUBO(), grid,
                        worldFbo, window);
        }
    }

    private void renderCoveredChunksIndividually(
            GridSlotHandle megaSlot,
            GridInstance grid,
            WindowInstance window,
            FBOInstance worldFbo) {

        ObjectArrayList<GridSlotHandle> coveredSlots = megaSlot.getCoveredSlots();

        for (int i = 0; i < coveredSlots.size(); i++) {

            GridSlotHandle coveredSlot = coveredSlots.get(i);

            if (!frustumCullingSystem.isChunkVisible(coveredSlot))
                continue;

            pushChunk(coveredSlot.getChunkCoordinate(), coveredSlot.getSlotUBO(), grid, worldFbo, window);
        }
    }

    private void renderGridChunks(GridInstance grid, WindowInstance window, FBOInstance worldFbo) {

        Long2ObjectLinkedOpenHashMap<GridSlotHandle> chunkQueue = grid.getChunkRenderQueue();
        Long2ObjectLinkedOpenHashMap<GridSlotHandle> megaQueue = grid.getMegaRenderQueue();
        ObjectIterator<Long2ObjectMap.Entry<GridSlotHandle>> iterator = chunkQueue.long2ObjectEntrySet().fastIterator();

        resolvedStandIns.clear();
        standInMegas.clear();

        while (iterator.hasNext()) {

            Long2ObjectMap.Entry<GridSlotHandle> queued = iterator.next();
            long coordinate = queued.getLongKey();
            GridSlotHandle slot = queued.getValue();
            long megaCoordinate = Coordinate2Long.toMegaChunkCoordinate(coordinate);

            if (megaQueue.containsKey(megaCoordinate))
                continue;

            if (renderStandInMega(grid, megaCoordinate, window, worldFbo))
                continue;

            if (!frustumCullingSystem.isChunkVisible(slot))
                continue;

            pushChunk(coordinate, slot.getSlotUBO(), grid, worldFbo, window);
        }
    }

    // A chunk drawn on its own, its trees with it once its ground is on the GPU — ground with no geometry included
    private void pushChunk(
            long coordinate,
            UBOInstance slotUBO,
            GridInstance grid,
            FBOInstance worldFbo,
            WindowInstance window) {

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = chunkEntries.get(coordinate);

        if (materialEntries == null && !emptyChunks.contains(coordinate))
            return;

        if (materialEntries != null)
            pushEntries(materialEntries, slotUBO, grid, worldFbo, window);

        pushTrees(chunkTrees, coordinate, slotUBO, grid, worldFbo, window);
    }

    // A standing-in mega is drawn once, the first time one of its chunks comes up, and covers all of them
    private boolean renderStandInMega(
            GridInstance grid,
            long megaCoordinate,
            WindowInstance window,
            FBOInstance worldFbo) {

        if (!resolvedStandIns.add(megaCoordinate))
            return standInMegas.contains(megaCoordinate);

        if (!isMegaStandingIn(grid, megaCoordinate))
            return false;

        standInMegas.add(megaCoordinate);

        GridSlotHandle megaSlot = grid.getGridSlotForChunk(megaCoordinate);

        if (frustumCullingSystem.isMegaVisible(megaSlot)) {
            pushEntries(megaEntries.get(megaCoordinate), megaSlot.getSlotUBO(), grid, worldFbo, window);
            pushTrees(megaTrees, megaCoordinate, megaSlot.getSlotUBO(), grid, worldFbo, window);
        }

        return true;
    }

    // The trees standing on a chunk or mega, when it has any on the GPU, and those it drew before its last redraw
    // while they are still falling away
    private void pushTrees(
            TreeEntries trees,
            long coordinate,
            UBOInstance slotUBO,
            GridInstance grid,
            FBOInstance worldFbo,
            WindowInstance window) {

        int step = resolveTreeFadeStep(trees, coordinate);
        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = trees.entries.get(coordinate);

        if (materialEntries != null) {
            applyTreeFade(materialEntries, treeFadeRising[step]);
            pushEntries(materialEntries, slotUBO, grid, worldFbo, window);
        }

        pushFadingTrees(trees, coordinate, step, slotUBO, grid, worldFbo, window);
    }

    // The trees a chunk or mega drew before its last redraw, while their fade has steps left to run
    private void pushFadingTrees(
            TreeEntries trees,
            long coordinate,
            int step,
            UBOInstance slotUBO,
            GridInstance grid,
            FBOInstance worldFbo,
            WindowInstance window) {

        if (step == EngineSetting.TREE_FADE_STEPS)
            return;

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> fadingEntries = trees.fadingEntries.get(coordinate);

        if (fadingEntries == null)
            return;

        applyTreeFade(fadingEntries, treeFadeFalling[step]);
        pushEntries(fadingEntries, slotUBO, grid, worldFbo, window);
    }

    private void pushEntries(
            Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries,
            UBOInstance slotUBO,
            GridInstance grid,
            FBOInstance worldFbo,
            WindowInstance window) {

        ObjectIterator<Int2ObjectMap.Entry<ObjectArrayList<RenderEntry>>> iterator = materialEntries
                .int2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            ObjectArrayList<RenderEntry> bucketList = iterator.next().getValue();

            for (int i = 0; i < bucketList.size(); i++) {

                RenderEntry entry = bucketList.get(i);
                entry.modelInstance.getMaterial().setUBO(slotUBO);

                if (entry.usesOceanData)
                    pushWaterModel(entry.modelInstance, grid, window);
                else
                    pushSurfaceModel(entry.modelInstance, grid, worldFbo, window);
            }
        }
    }

    // Surface \\

    void pushSurfaceModel(
            ModelInstance modelInstance,
            GridInstance grid,
            FBOInstance worldFbo,
            WindowInstance window) {

        MaterialInstance material = modelInstance.getMaterial();

        if (material.getUniform(EngineSetting.UNIFORM_CLOUD_NOISE) != null) {
            material.setUniform(EngineSetting.UNIFORM_CLOUD_NOISE, cloudManager.getCloudNoiseTexture());
            material.setUBO(grid.getSunLightUBO());
            material.setUBO(grid.getWeatherMapUBO());
        }

        renderManager.pushRenderCall(modelInstance, worldFbo, EngineSetting.DEFAULT_RENDER_DEPTH, window);
    }

    // Water \\

    private void resolveWaterTarget(GridInstance grid) {

        WaterTargetStruct waterTarget = grid.getWaterTarget();

        if (waterTarget == null) {
            waterFbo = null;
            return;
        }

        waterFbo = waterTarget.getWaterFbo();
        waterSceneColorTexture = waterTarget.getSceneColorTexture();
        waterSceneDepthTexture = waterTarget.getSceneDepthTexture();
        waterSkyColorTexture = waterTarget.getSkyColorTexture();
        waterCloudColorTexture = waterTarget.getCloudColorTexture();
        waterCloudDistanceTexture = waterTarget.getCloudDistanceTexture();
    }

    void pushWaterModel(ModelInstance modelInstance, GridInstance grid, WindowInstance window) {

        if (waterFbo == null)
            return;

        MaterialInstance material = modelInstance.getMaterial();

        material.setUBO(grid.getOceanDataUBO());
        material.setUBO(grid.getSunLightUBO());
        material.setUBO(grid.getMoonLightUBO());
        material.setUBO(grid.getSkyColorUBO());

        material.setUniform(EngineSetting.UNIFORM_WATER_SCENE_COLOR, waterSceneColorTexture);
        material.setUniform(EngineSetting.UNIFORM_WATER_SCENE_DEPTH, waterSceneDepthTexture);
        material.setUniform(EngineSetting.UNIFORM_WATER_SKY_COLOR, waterSkyColorTexture);
        material.setUniform(EngineSetting.UNIFORM_WATER_CLOUD_COLOR, waterCloudColorTexture);
        material.setUniform(EngineSetting.UNIFORM_WATER_CLOUD_DISTANCE, waterCloudDistanceTexture);

        renderManager.pushRenderCall(modelInstance, waterFbo, EngineSetting.DEFAULT_RENDER_DEPTH, window);
    }

    // Update \\

    // A merged chunk with no geometry is rendered as nothing, so it never stalls a handoff or retries its upload
    public boolean addChunkInstance(ChunkInstance chunkInstance) {

        long coordinate = chunkInstance.getCoordinate();

        chunkInstance.assemble(chunkStaging);

        if (chunkStaging.getState() != DynamicPacketState.EMPTY) {

            if (emptyChunks.remove(coordinate))
                drawnRevision++;

            boolean drawn = updateQuadEntries(coordinate, chunkStaging, chunkEntries);

            if (drawn)
                updateTextureUser(chunkTextureUsers, coordinate, chunkStaging.getTiles());

            chunkStaging.clear();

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

    // A chunk's tree packet on the GPU, or its old trees taken down when it holds none — false only when no grid
    // draws the chunk any more
    public boolean addChunkTrees(long coordinate, DynamicPacketInstance treePacket) {

        if (!updateTrees(coordinate, treePacket, chunkTrees)) {

            if (drawnChunkTrees.remove(coordinate))
                drawnRevision++;

            return false;
        }

        if (drawnChunkTrees.add(coordinate)) {
            drawnRevision++;
            treeDrawnRevision++;
        }

        updateTextureUser(treeTextureUsers, coordinate, treePacket.getTiles());

        return true;
    }

    // A chunk's trees taken down fall away rather than vanish, under whatever draws the ground they stood on next
    public void removeChunkTrees(long coordinate) {

        if (drawnChunkTrees.remove(coordinate)) {
            drawnRevision++;
            treeDrawnRevision++;
        }

        retireTrees(coordinate, chunkTrees);
        removeTextureUser(treeTextureUsers, coordinate);
    }

    public boolean addMegaTrees(long coordinate, DynamicPacketInstance treePacket) {

        if (!updateTrees(coordinate, treePacket, megaTrees))
            return false;

        if (drawnMegaTrees.add(coordinate)) {
            drawnRevision++;
            treeDrawnRevision++;
        }

        return true;
    }

    // True once a mega's stand-ins are on the GPU, none at all included
    public boolean isMegaTreesDrawn(long megaCoordinate) {
        return drawnMegaTrees.contains(megaCoordinate);
    }

    // The trees drawn until now fall away under the new packet's, uploaded into entries of their own
    private boolean updateTrees(long coordinate, DynamicPacketInstance treePacket, TreeEntries trees) {

        if (!hasGridSlotForChunk(coordinate)) {
            removeTrees(coordinate, trees);
            return false;
        }

        retireTrees(coordinate, trees);

        if (treePacket.getState() == DynamicPacketState.READY)
            updateEntries(coordinate, treePacket, trees.entries);

        return true;
    }

    private void removeTrees(long coordinate, TreeEntries trees) {

        removeEntries(coordinate, trees.entries);
        removeEntries(coordinate, trees.fadingEntries);
        trees.fadeAges.remove(coordinate);
    }

    // Tree Fades \\

    // The trees a chunk or mega draws now set falling away from this frame on, any still falling from an earlier
    // redraw let go at once; with nothing drawn now, a fade already under way runs on for whatever comes next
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

    // Every fade aged by the frame, and the trees of each one that has run its course let go
    private void advanceTreeFades(TreeEntries trees) {

        if (trees.fadeAges.isEmpty())
            return;

        float deltaTime = internal.getDeltaTime();
        ObjectIterator<Long2FloatMap.Entry> iterator = trees.fadeAges.long2FloatEntrySet().fastIterator();

        while (iterator.hasNext()) {

            Long2FloatMap.Entry fade = iterator.next();
            float age = fade.getFloatValue() + deltaTime;

            if (age < EngineSetting.TREE_FADE_SECONDS) {
                fade.setValue(age);
                continue;
            }

            removeEntries(fade.getLongKey(), trees.fadingEntries);
            iterator.remove();
        }
    }

    // How far a chunk's or mega's fade has run, in steps of the dither pattern — every step once none is under way
    private int resolveTreeFadeStep(TreeEntries trees, long coordinate) {

        float age = trees.fadeAges.get(coordinate);

        if (age < 0f)
            return EngineSetting.TREE_FADE_STEPS;

        return resolveTreeFadeStep(age);
    }

    // How far a fade aged this long has run, in steps of the dither pattern, shared with macro terrain's trees
    int resolveTreeFadeStep(float age) {
        return Math.min(
                (int) (age / EngineSetting.TREE_FADE_SECONDS * EngineSetting.TREE_FADE_STEPS),
                EngineSetting.TREE_FADE_STEPS);
    }

    // The fade a look rising in, or one falling away, takes at a step of the dither pattern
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

                MaterialInstance material = bucketList.get(i).modelInstance.getMaterial();

                if (material.getUniform(EngineSetting.UNIFORM_TREE_FADE) != null)
                    material.setUniform(EngineSetting.UNIFORM_TREE_FADE, fade);
            }
        }
    }

    // Macro \\

    public void placeMacroInstance(MacroChunkInstance macro, GridInstance grid) {
        macroRenderSystem.placeMacro(macro, grid);
    }

    public void addMacroInstance(MacroChunkInstance macro, GridInstance grid) {
        macroRenderSystem.uploadMacro(macro);
        macroWaterRenderSystem.writeMask(macro, grid);
    }

    public void removeMacroInstance(MacroChunkInstance macro, GridInstance grid) {
        macroRenderSystem.hideMacro(macro);
        macroWaterRenderSystem.clearMask(macro, grid);
    }

    public void disposeMacroInstance(MacroChunkInstance macro) {
        macroRenderSystem.disposeMacro(macro);
    }

    public void disposeMacroWater(GridInstance grid) {
        macroWaterRenderSystem.disposeWater(grid);
    }

    // Mega Readiness \\

    public boolean isMegaRendered(long megaCoordinate) {
        return megaEntries.containsKey(megaCoordinate);
    }

    // Mega Handoff \\

    // A mega outside the queue still on the GPU covers its whole footprint until each queued chunk is uploaded
    public boolean isMegaStandingIn(GridInstance grid, long megaCoordinate) {

        if (grid.getMegaRenderQueue().containsKey(megaCoordinate) || !megaEntries.containsKey(megaCoordinate))
            return false;

        GridSlotHandle megaSlot = grid.getGridSlotForChunk(megaCoordinate);

        if (megaSlot == null)
            return false;

        ObjectArrayList<GridSlotHandle> coveredSlots = megaSlot.getCoveredSlots();

        if (coveredSlots.size() != batchedChunks)
            return false;

        Long2ObjectLinkedOpenHashMap<GridSlotHandle> chunkQueue = grid.getChunkRenderQueue();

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

    // True once the grid's own trees over a chunk are on the GPU, none at all included — whichever of its chunk or
    // its mega draws the chunk now — so whatever stood in for them until then yields only once they stand: a first
    // look stands whole at once, and a redrawn one rises in while the look before it stands whole
    boolean isChunkTreesShown(GridInstance grid, long chunkCoordinate) {

        if (grid.getGridSlotForChunk(chunkCoordinate) == null)
            return false;

        long megaCoordinate = Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate);

        if (grid.getMegaRenderQueue().containsKey(megaCoordinate) && megaEntries.containsKey(megaCoordinate)
                || isMegaStandingIn(grid, megaCoordinate))
            return drawnMegaTrees.contains(megaCoordinate);

        return drawnChunkTrees.contains(chunkCoordinate);
    }

    // True while a chunk's trees are on the GPU, drawn by the chunk itself or by its mega, in any grid
    public boolean isChunkTreesOnGpu(long chunkCoordinate) {
        return drawnChunkTrees.contains(chunkCoordinate)
                || drawnMegaTrees.contains(Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate));
    }

    // Moves whenever a chunk's or mega's trees come onto the GPU or leave it
    public int getTreeDrawnRevision() {
        return treeDrawnRevision;
    }

    boolean isChunkDrawn(GridInstance grid, long chunkCoordinate) {

        if (grid.getGridSlotForChunk(chunkCoordinate) == null)
            return false;

        long megaCoordinate = Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate);

        if (grid.getMegaRenderQueue().containsKey(megaCoordinate) && megaEntries.containsKey(megaCoordinate))
            return true;

        if (isMegaStandingIn(grid, megaCoordinate))
            return true;

        return isChunkRendered(chunkCoordinate);
    }

    // Entries \\

    // One entry per material bucket, its quad buffer rewritten in place
    private boolean updateQuadEntries(
            long coordinate,
            QuadPacketInstance quadPacket,
            Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> entries) {

        if (!hasGridSlotForChunk(coordinate)) {
            removeEntries(coordinate, entries);
            return false;
        }

        if (quadPacket.getState() != DynamicPacketState.READY)
            return false;

        drawnRevision++;

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = entries.get(coordinate);

        if (materialEntries == null) {
            materialEntries = acquireMaterialEntries();
            entries.put(coordinate, materialEntries);
        }

        seenMaterials.clear();

        for (int bucket = 0; bucket < quadPacket.getBucketCount(); bucket++) {

            IntArrayList records = quadPacket.getBucketRecords(bucket);

            if (records.isEmpty())
                continue;

            int materialID = quadPacket.getBucketMaterialID(bucket);
            int stride = quadPacket.getBucketStride(bucket);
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
            DynamicPacketInstance dynamicPacket,
            Long2ObjectOpenHashMap<Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>>> entries) {

        if (!hasGridSlotForChunk(coordinate)) {
            removeEntries(coordinate, entries);
            return false;
        }

        if (dynamicPacket.getState() != DynamicPacketState.READY)
            return false;

        drawnRevision++;

        Int2ObjectOpenHashMap<ObjectArrayList<RenderEntry>> materialEntries = entries.get(coordinate);

        if (materialEntries == null) {
            materialEntries = acquireMaterialEntries();
            entries.put(coordinate, materialEntries);
        }

        seenMaterials.clear();

        ObjectIterator<Int2ObjectMap.Entry<ObjectArrayList<DynamicModelHandle>>> sourceIterator = dynamicPacket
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

                DynamicModelHandle bucket = sourceBuckets.get(i);

                if (bucket.isEmpty())
                    continue;

                if (liveCount < renderBuckets.size())
                    uploadEntry(renderBuckets.get(liveCount), bucket);
                else
                    renderBuckets.add(acquireEntry(materialID, bucket));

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

    // Every material the rebuilt packet no longer holds released — false when nothing of the instance is left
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

    // A chunk's texture user for the tiles its geometry draws from, registered over the chunk's footprint on its
    // first upload and given its new tiles on every one after; dropped once it draws none
    private void updateTextureUser(Long2IntOpenHashMap users, long coordinate, TextureTileSetStruct tiles) {

        if (tiles.isEmpty()) {
            removeTextureUser(users, coordinate);
            return;
        }

        int user = users.get(coordinate);

        if (user != EngineSetting.INDEX_NOT_FOUND) {
            textureManager.setTextureUserTiles(user, tiles.getTileIDs());
            return;
        }

        float minX = Coordinate2Long.unpackX(coordinate) * (float) EngineSetting.CHUNK_SIZE;
        float minZ = Coordinate2Long.unpackY(coordinate) * (float) EngineSetting.CHUNK_SIZE;

        users.put(coordinate, textureManager.registerTextureUser(
                tiles.getTileIDs(), minX, minZ, minX + EngineSetting.CHUNK_SIZE, minZ + EngineSetting.CHUNK_SIZE));
    }

    private void removeTextureUser(Long2IntOpenHashMap users, long coordinate) {

        int user = users.remove(coordinate);

        if (user != EngineSetting.INDEX_NOT_FOUND)
            textureManager.removeTextureUser(user);
    }

    // A mega's stand-in trees leave with it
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

    private RenderEntry acquireEntry(int materialID, DynamicModelHandle bucket) {

        ObjectArrayList<RenderEntry> pool = materialID2RenderEntryPool.get(materialID);

        while (pool != null && !pool.isEmpty()) {

            RenderEntry pooled = pool.pop();

            if (pooled.vaoHandle == bucket.getVAOHandle()) {
                uploadEntry(pooled, bucket);
                return pooled;
            }

            disposeEntry(pooled);
        }

        MeshInstance meshInstance = meshManager.createMesh(
                bucket.getVAOHandle(), bucket.getVertices(), bucket.getIndices());
        MaterialInstance clonedMaterial = materialManager.cloneMaterial(materialID);
        ModelInstance modelInstance = modelManager.createModel(meshInstance, clonedMaterial);

        return new RenderEntry(bucket.getVAOHandle(), meshInstance, null, modelInstance);
    }

    private RenderEntry acquireQuadEntry(int materialID, IntArrayList records, int stride) {

        ObjectArrayList<RenderEntry> pool = materialID2RenderEntryPool.get(materialID);

        while (pool != null && !pool.isEmpty()) {

            RenderEntry pooled = pool.pop();

            if (pooled.quadBuffer != null) {
                uploadQuadEntry(pooled, records, stride);
                return pooled;
            }

            disposeEntry(pooled);
        }

        QuadBufferInstance quadBuffer = quadBufferManager.createQuadBuffer(records, stride);
        MaterialInstance clonedMaterial = materialManager.cloneMaterial(materialID);

        clonedMaterial.setUniform(GeometrySetting.UNIFORM_QUAD_BUFFER, quadBuffer.getTextureHandle());

        ModelInstance modelInstance = modelManager.createModel(quadBuffer.getMeshData(), clonedMaterial);

        return new RenderEntry(null, null, quadBuffer, modelInstance);
    }

    // A pooled entry keeps its buffer handles but gives up its storage until its next tenant uploads
    private void releaseEntry(RenderEntry entry) {

        int materialID = entry.modelInstance.getMaterial().getMaterialID();
        ObjectArrayList<RenderEntry> pool = materialID2RenderEntryPool.get(materialID);

        if (pool == null) {
            pool = new ObjectArrayList<>();
            materialID2RenderEntryPool.put(materialID, pool);
        }

        if (pool.size() >= renderEntryPoolMax) {
            disposeEntry(entry);
            return;
        }

        if (entry.quadBuffer != null)
            quadBufferManager.empty(entry.quadBuffer);
        else {
            meshManager.updateMesh(entry.meshInstance, emptyVertices, emptyIndices);
            entry.modelInstance.updateMeshData(entry.meshInstance.getMeshData());
        }

        pool.push(entry);
    }

    private void uploadEntry(RenderEntry entry, DynamicModelHandle bucket) {
        meshManager.updateMesh(entry.meshInstance, bucket.getVertices(), bucket.getIndices());
        entry.modelInstance.updateMeshData(entry.meshInstance.getMeshData());
    }

    private void uploadQuadEntry(RenderEntry entry, IntArrayList records, int stride) {
        quadBufferManager.upload(entry.quadBuffer, records, stride);
        entry.modelInstance.updateMeshData(entry.quadBuffer.getMeshData());
    }

    private void disposeEntry(RenderEntry entry) {

        if (entry.quadBuffer != null)
            quadBufferManager.removeQuadBuffer(entry.quadBuffer);
        else
            modelManager.removeMesh(entry.modelInstance);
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
            this.fadeAges.defaultReturnValue(EngineSetting.TREE_FADE_NONE);
        }
    }

    // Render Entry \\

    private static final class RenderEntry {

        final VAOHandle vaoHandle;
        final MeshInstance meshInstance;
        final QuadBufferInstance quadBuffer;
        final ModelInstance modelInstance;
        final boolean usesOceanData;

        RenderEntry(
                VAOHandle vaoHandle,
                MeshInstance meshInstance,
                QuadBufferInstance quadBuffer,
                ModelInstance modelInstance) {
            this.vaoHandle = vaoHandle;
            this.meshInstance = meshInstance;
            this.quadBuffer = quadBuffer;
            this.modelInstance = modelInstance;
            this.usesOceanData = modelInstance.getMaterial().getShaderHandle()
                    .getCompiledUBOBlockNames().contains(EngineSetting.OCEAN_DATA_UBO);
        }
    }
}

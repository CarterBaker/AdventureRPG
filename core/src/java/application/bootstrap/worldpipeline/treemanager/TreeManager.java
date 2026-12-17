package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.combat.BlowOutcome;
import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryManager;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.TreeShapeMeshBranch;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.worldpipeline.tree.TreeCastStruct;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeImpostorStruct;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreePaletteHandle;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.tree.TreeSiteStruct;
import application.bootstrap.worldpipeline.util.SurfacePointStruct;
import application.bootstrap.worldpipeline.util.TreeDistributionUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TreeManager extends ManagerPackage {

    /*
     * Owns the tree species palette and every tree standing in the loaded
     * world. Every species is loaded in awake(), before any chunk generates,
     * so the streaming threads only ever read the palette. World generation
     * asks it for the trees that reach a chunk, which the chunk holds until
     * it is reset; the registry shares one instance of each tree between
     * every chunk it reaches. Where wild trees root is one answer, given room
     * from one another, read alike by chunk placement and by distant terrain
     * that stands each tree in on its own. A tree stays virtual — its height
     * and age, nothing grown — until something near enough needs its shape,
     * and gives the shape back once nothing has for a while. Trees are drawn
     * apart from the ground on one LOD ladder, coarser the farther each one
     * stands from a player whatever draws it: in full while its root lies
     * within the tree detail distance, then at coarser levels of its own
     * trunk, limbs and crown by the chunks and megas holding it and the macro
     * terrain nearest them alike, and from the shared level on as one GPU
     * instance of its species' baked impostor, drawn by
     * TreeImpostorRenderSystem apart from every one of them; past those the
     * macro terrain draws faceted flat-colored stand-ins and then a canopy,
     * so a tree that changes redraws only itself. resolveTreeLod() gives the
     * LOD of a tree only a site knows, and applyImpostor() takes a species'
     * impostor baked anew. It
     * is the one way anything
     * touches a tree: castTree() finds what a ray meets, strikeTree() lands a
     * blow on it, collectWoodBoxes() gives movement the wood to collide
     * with, and plant() roots a seed. buildShapeGeometry() draws a shape
     * whole apart from any chunk, and uploadTreeMeshes() puts such geometry
     * on the GPU, for whatever shows a tree on its own. Each frame it
     * publishes the game day for the streaming threads, grows the trees
     * whose stage has come, and carries every felled piece through its fall;
     * while the game is paused nothing grows or falls. Tree IDs are assigned
     * in registration order.
     */

    // Internal
    private ClockManager clockManager;
    private MaterialManager materialManager;
    private DynamicGeometryManager dynamicGeometryManager;
    private TreeShapeMeshBranch treeShapeMeshBranch;
    private TreeRegistryBranch treeRegistryBranch;
    private TreeDetailBranch treeDetailBranch;
    private TreeSiteBranch treeSiteBranch;
    private TreePlacementBranch treePlacementBranch;
    private TreeSpaceBranch treeSpaceBranch;
    private TreeChopBranch treeChopBranch;
    private TreeFallBranch treeFallBranch;
    private TreeGrowthBranch treeGrowthBranch;
    private TreePlantBranch treePlantBranch;
    private TreeSpeciesBranch treeSpeciesBranch;
    private TreeImpostorRenderSystem treeImpostorRenderSystem;

    // Palette
    private Object2IntOpenHashMap<String> treeName2TreeID;
    private ObjectArrayList<TreeHandle> treeID2TreeHandle;

    // Reach — the farthest any species can reach from its root, and the most room any keeps around it, in blocks
    private volatile float maxReachBlocks;
    private volatile float maxClearanceBlocks;

    // Materials
    private int barkMaterialID;
    private int leafMaterialID;

    // Clock — the game day, published for the streaming threads
    private volatile double currentDay;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.treeName2TreeID = RegistryUtility.createNameIndex();
        this.treeID2TreeHandle = RegistryUtility.createPalette();

        create(TreeLoader.class);
        this.treeRegistryBranch = create(TreeRegistryBranch.class);
        this.treeDetailBranch = create(TreeDetailBranch.class);
        this.treeSiteBranch = create(TreeSiteBranch.class);
        this.treePlacementBranch = create(TreePlacementBranch.class);
        this.treeSpaceBranch = create(TreeSpaceBranch.class);
        create(TreeRebuildBranch.class);
        this.treeFallBranch = create(TreeFallBranch.class);
        this.treeChopBranch = create(TreeChopBranch.class);
        this.treeGrowthBranch = create(TreeGrowthBranch.class);
        this.treePlantBranch = create(TreePlantBranch.class);
        this.treeSpeciesBranch = create(TreeSpeciesBranch.class);
        create(TreeFallRenderSystem.class);
        this.treeImpostorRenderSystem = create(TreeImpostorRenderSystem.class);
    }

    @Override
    protected void get() {
        this.clockManager = get(ClockManager.class);
        this.materialManager = get(MaterialManager.class);
        this.dynamicGeometryManager = get(DynamicGeometryManager.class);
        this.treeShapeMeshBranch = get(TreeShapeMeshBranch.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        // Materials
        this.barkMaterialID = materialManager.getMaterialIDFromMaterialName(EngineSetting.TREE_BARK_MATERIAL);
        this.leafMaterialID = materialManager.getMaterialIDFromMaterialName(EngineSetting.TREE_LEAF_MATERIAL);

        dynamicGeometryManager.bindTreeManager(this);
    }

    // Update \\

    // Runs before the world streams each frame, so a chunk always generates against this frame's day
    @Override
    protected void update() {

        ClockHandle clockHandle = clockManager.getClockHandle();
        float deltaTime = internal.getDeltaTime();

        currentDay = clockHandle.getTotalDaysElapsed() + clockHandle.getDayProgress();

        treeDetailBranch.update(deltaTime);

        if (clockManager.isPaused())
            return;

        treeGrowthBranch.update(deltaTime);
        treeFallBranch.update(deltaTime);
    }

    // Management \\

    short registerTreeName(String treeName) {
        return (short) RegistryUtility.registerID(
                treeName2TreeID, treeID2TreeHandle, treeName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addTreeHandle(TreeHandle treeHandle) {

        short treeID = treeHandle.getTreeID();

        if (treeID2TreeHandle.get(treeID) != null)
            throwException("Duplicate tree name: '" + treeHandle.getTreeName()
                    + "' was registered more than once");

        treeID2TreeHandle.set(treeID, treeHandle);
        updateMaxReach(treeHandle);
    }

    // A species reaching further, or keeping more room, than any before widens how far around a region its trees
    // are looked for
    void updateMaxReach(TreeHandle treeHandle) {
        maxReachBlocks = Math.max(maxReachBlocks, treeHandle.getReachBlocks());
        maxClearanceBlocks = Math.max(maxClearanceBlocks, TreeDistributionUtility.resolveClearance(treeHandle));
    }

    // Live Edit \\

    // Throws a catchable InternalException, leaving the species as it was, when the edit cannot go live
    public void rebuildSpecies(String treeName, ArpgObjectStruct treeArpg) {
        treeSpeciesBranch.rebuild(treeName, treeArpg);
    }

    // A species' impostor taken live, its layer written again the next frame — the editor's bake of it
    public void applyImpostor(String treeName, TreeImpostorStruct impostor) {

        TreeHandle treeHandle = findTreeHandle(treeName);

        if (treeHandle != null)
            treeHandle.setImpostor(impostor);
    }

    // Impostors \\

    // Main thread — a macro tile's sites laid as impostor instances, in the instance layout, in place of its last
    public void setMacroImpostorSites(long macroCoordinate, FloatArrayList sites) {
        treeImpostorRenderSystem.setMacroSites(macroCoordinate, sites);
    }

    public void removeMacroImpostorSites(long macroCoordinate) {
        treeImpostorRenderSystem.removeMacroSites(macroCoordinate);
    }

    // The quad every impostor stands on and the arrays its species' impostors are written into, for whatever shows
    // an impostor on its own
    public MeshHandle getImpostorQuad() {
        return treeImpostorRenderSystem.getQuad();
    }

    public int getImpostorAlbedoArray() {
        return treeImpostorRenderSystem.getAlbedoArray();
    }

    public int getImpostorNormalArray() {
        return treeImpostorRenderSystem.getNormalArray();
    }

    // On-Demand \\

    public void request(String treeName) {
        ((TreeLoader) internalLoader).request(treeName);
    }

    // Generation \\

    // Streaming thread — the trees reaching a chunk handed to its palette, any it held before let go first
    public void generateTrees(
            WorldHandle worldHandle,
            long chunkCoordinate,
            GlobeFrameStruct frame,
            TreePaletteHandle treePaletteHandle) {

        releaseTrees(treePaletteHandle);
        treePaletteHandle.set(treePlacementBranch.placeTrees(worldHandle, chunkCoordinate, frame, currentDay));
    }

    // Any thread — every wild tree rooted in a block region that stands once its neighbours are judged, handed back
    // from the thread's own scratch and read before the thread's next search
    public void collectSites(
            SurfacePointStruct home,
            long minX,
            long minZ,
            long maxX,
            long maxZ,
            ObjectArrayList<TreeSiteStruct> out) {
        treeSiteBranch.collectSites(home, minX, minZ, maxX, maxZ, out);
    }

    // Any thread — the LOD a tree rooted at a block column is drawn at, judged as every registered tree is
    public int resolveTreeLod(WorldHandle worldHandle, long anchorX, long anchorZ) {
        return treeDetailBranch.resolveLod(
                worldHandle,
                Coordinate2Long.pack(
                        (int) Math.floorDiv(anchorX, EngineSetting.CHUNK_SIZE),
                        (int) Math.floorDiv(anchorZ, EngineSetting.CHUNK_SIZE)),
                EngineSetting.TREE_LOD_NONE);
    }

    // Every tree a palette holds let go, the palette left empty
    public void releaseTrees(TreePaletteHandle treePaletteHandle) {

        TreeInstance[] released = treePaletteHandle.clear();

        for (int i = 0; i < released.length; i++)
            treeRegistryBranch.release(released[i]);
    }

    // Every tree standing in the loaded world, copied into the list
    public void collectTrees(ObjectArrayList<TreeInstance> out) {
        treeRegistryBranch.collectTrees(out);
    }

    // Space \\

    // The nearest wood or leaf cluster a ray from a point of a chunk's frame meets within its reach
    public void castTree(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            TreeCastStruct out) {
        treeSpaceBranch.cast(worldHandle, chunkCoordinate, origin, direction, maxDistance, out);
    }

    // Every wood box overlapping a box of a chunk's frame, appended six floats each, min corner then max
    public void collectWoodBoxes(
            WorldHandle worldHandle,
            long chunkCoordinate,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            FloatArrayList out) {
        treeSpaceBranch.collectWoodBoxes(worldHandle, chunkCoordinate, minX, minY, minZ, maxX, maxY, maxZ, out);
    }

    // Interaction \\

    // A blow landing on what a cast met, swung or thrown
    public BlowOutcome strikeTree(BlowStruct blow, TreeCastStruct cast) {
        return treeChopBranch.strike(blow, cast);
    }

    // A seed of a species set into the ground, rooting in the block above — false when one already stands there
    public boolean plant(TreeHandle treeHandle, WorldHandle worldHandle, long anchorX, long anchorZ, int baseY) {
        return treePlantBranch.plant(treeHandle, worldHandle, anchorX, anchorZ, baseY);
    }

    // Geometry \\

    // Any thread — a shape drawn whole, its wood and leaves appended in blocks from the centre of its root
    public void buildShapeGeometry(TreeShapeStruct shape, FloatArrayList bark, FloatArrayList leaves) {
        treeShapeMeshBranch.buildShape(shape, bark, leaves);
    }

    // Main thread — tree geometry in the chunk vertex layout uploaded as meshes, each cut before the mesh vertex
    // limit
    public void uploadTreeMeshes(FloatArrayList vertices, ObjectArrayList<MeshInstance> out) {
        treeShapeMeshBranch.uploadMeshes(vertices, out);
    }

    public void disposeTreeMeshes(ObjectArrayList<MeshInstance> meshes) {
        treeShapeMeshBranch.disposeMeshes(meshes);
    }

    // Accessible \\

    public boolean hasTree(String treeName) {
        return findTreeHandle(treeName) != null;
    }

    // A loaded species by name, null when none carries it — never loads, so any thread may ask
    public TreeHandle findTreeHandle(String treeName) {
        return RegistryUtility.getHandle(treeName2TreeID, treeID2TreeHandle, treeName);
    }

    public TreeHandle getTreeHandleFromTreeName(String treeName) {

        TreeHandle handle = findTreeHandle(treeName);

        if (handle == null) {
            request(treeName);
            handle = findTreeHandle(treeName);
        }

        if (handle == null)
            throwException("Tree \"" + treeName + "\" was not registered after its on-demand load completed — "
                    + "check for a resource-name/path mismatch in the tree directory.");

        return handle;
    }

    // A loaded species by ID, null for the sentinel slot or one never filled
    public TreeHandle findTreeHandleByID(short treeID) {
        return treeID > 0 && treeID < treeID2TreeHandle.size() ? treeID2TreeHandle.get(treeID) : null;
    }

    // How many ID slots the palette holds, the sentinel included
    public int getTreeSlotCount() {
        return treeID2TreeHandle.size();
    }

    public TreeHandle getTreeHandleFromTreeID(short treeID) {

        TreeHandle handle = RegistryUtility.getHandle(treeID2TreeHandle, treeID);

        if (handle == null)
            throwException("No handle registered for tree ID: " + treeID);

        return handle;
    }

    public float getMaxReachBlocks() {
        return maxReachBlocks;
    }

    public float getMaxClearanceBlocks() {
        return maxClearanceBlocks;
    }

    public int getBarkMaterialID() {
        return barkMaterialID;
    }

    public int getLeafMaterialID() {
        return leafMaterialID;
    }

    public double getCurrentDay() {
        return currentDay;
    }
}

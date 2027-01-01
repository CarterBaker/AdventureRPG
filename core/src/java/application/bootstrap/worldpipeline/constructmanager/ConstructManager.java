package application.bootstrap.worldpipeline.constructmanager;

import java.util.Arrays;
import java.util.Comparator;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructData;
import application.bootstrap.worldpipeline.construct.ConstructDamageStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructPoolStruct;
import application.bootstrap.worldpipeline.construct.ConstructTagStruct;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.mathematics.extras.WeightedTableUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.ShortIterator;

public class ConstructManager extends ManagerPackage {

    /*
     * Owns the construct palette and is world generation's single entry point
     * for stamping constructs into a chunk, whether they place themselves,
     * were placed by hand in the world or stand on a layout's lot. Every
     * construct is resolved on demand in awake(), before any chunk generates,
     * and published to worker threads as an immutable name-sorted snapshot so
     * every chunk walks constructs in the same order without locking, with
     * the pools a layout draws a role or a road from, one for each type, tag
     * and architecture, so a site draws only what occurs in the architecture
     * it is built in. A road or partial construct may be rebuilt live from an edit,
     * every plan laying it planned again. A construct drawn at the land
     * drafting table keeps its drawing and is built into blocks as it loads,
     * and one a player kept is registered under its saved name the same way.
     * Construct IDs are assigned in registration order.
     */

    // Internal
    private WorldManager worldManager;
    private ConstructPlacementBranch constructPlacementBranch;
    private ConstructStampBranch constructStampBranch;
    private ConstructWeatheringBranch constructWeatheringBranch;
    private ConstructStormWatchBranch constructStormWatchBranch;

    // Palette
    private Object2IntOpenHashMap<String> constructName2ConstructID;
    private ObjectArrayList<ConstructHandle> constructID2ConstructHandle;
    private ObjectArrayList<ConstructHandle> constructHandleList;

    // Generation Snapshot
    private volatile ConstructHandle[] constructHandles;
    private volatile ObjectArrayList<Object2ObjectOpenHashMap<String, ConstructTagStruct>> type2TagPools;

    // Live Edit
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.constructName2ConstructID = RegistryUtility.createNameIndex();
        this.constructID2ConstructHandle = RegistryUtility.createPalette();
        this.constructHandleList = new ObjectArrayList<>();

        // Generation Snapshot
        this.constructHandles = new ConstructHandle[0];
        this.type2TagPools = buildTagPools(constructHandles);

        create(ConstructDrawingBranch.class);
        create(ConstructWalkwayBranch.class);
        create(ConstructBuildManager.class);
        create(ConstructLoader.class);
        this.constructStampBranch = create(ConstructStampBranch.class);
        this.constructWeatheringBranch = create(ConstructWeatheringBranch.class);
        this.constructStormWatchBranch = create(ConstructStormWatchBranch.class);
        this.constructPlacementBranch = create(ConstructPlacementBranch.class);
    }

    @Override
    protected void get() {
        this.worldManager = get(WorldManager.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerConstructName(String constructName) {
        return (short) RegistryUtility.registerID(
                constructName2ConstructID, constructID2ConstructHandle, constructName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addConstructHandle(ConstructHandle constructHandle) {

        short constructID = constructHandle.getConstructID();

        if (constructID2ConstructHandle.get(constructID) != null)
            throwException("Duplicate construct name: '" + constructHandle.getConstructName()
                    + "' was registered more than once");

        constructID2ConstructHandle.set(constructID, constructHandle);
        constructHandleList.add(constructHandle);

        publishSnapshot();
    }

    private void publishSnapshot() {

        ConstructHandle[] snapshot = constructHandleList.toArray(new ConstructHandle[0]);

        Arrays.sort(snapshot, Comparator.comparing(ConstructHandle::getConstructName));

        type2TagPools = buildTagPools(snapshot);
        constructHandles = snapshot;
    }

    private ObjectArrayList<Object2ObjectOpenHashMap<String, ConstructTagStruct>> buildTagPools(
            ConstructHandle[] snapshot) {

        ConstructType[] types = ConstructType.values();
        ObjectArrayList<Object2ObjectOpenHashMap<String, ConstructTagStruct>> pools =
                new ObjectArrayList<>(types.length);

        for (int t = 0; t < types.length; t++) {

            Object2ObjectOpenHashMap<String, ObjectArrayList<ConstructHandle>> tag2Constructs =
                    new Object2ObjectOpenHashMap<>();

            for (ConstructHandle constructHandle : snapshot)
                if (constructHandle.getType() == types[t])
                    for (String tag : constructHandle.getTags())
                        tag2Constructs.computeIfAbsent(tag, key -> new ObjectArrayList<>()).add(constructHandle);

            Object2ObjectOpenHashMap<String, ConstructTagStruct> tag2Pool = new Object2ObjectOpenHashMap<>();

            for (Object2ObjectMap.Entry<String, ObjectArrayList<ConstructHandle>> entry
                    : tag2Constructs.object2ObjectEntrySet())
                tag2Pool.put(entry.getKey(), buildTag(entry.getKey(), entry.getValue()));

            pools.add(tag2Pool);
        }

        return pools;
    }

    private ConstructTagStruct buildTag(String tag, ObjectArrayList<ConstructHandle> tagged) {

        ObjectArrayList<ConstructHandle> drawn = new ObjectArrayList<>(tagged.size());
        Short2ObjectOpenHashMap<ConstructPoolStruct> architectureID2Pool = new Short2ObjectOpenHashMap<>();

        for (int i = 0; i < tagged.size(); i++)
            if (tagged.get(i).getArchitectureIDs().isEmpty())
                drawn.add(tagged.get(i));

        architectureID2Pool.defaultReturnValue(buildPool(tag, drawn));

        for (int i = 0; i < tagged.size(); i++) {

            ShortIterator iterator = tagged.get(i).getArchitectureIDs().iterator();

            while (iterator.hasNext()) {

                short architectureID = iterator.nextShort();

                if (architectureID2Pool.containsKey(architectureID))
                    continue;

                drawn.clear();

                for (int j = 0; j < tagged.size(); j++)
                    if (tagged.get(j).occursIn(architectureID))
                        drawn.add(tagged.get(j));

                architectureID2Pool.put(architectureID, buildPool(tag, drawn));
            }
        }

        return new ConstructTagStruct(buildPool(tag, tagged), architectureID2Pool);
    }

    private ConstructPoolStruct buildPool(String tag, ObjectArrayList<ConstructHandle> drawn) {

        if (drawn.isEmpty())
            return null;

        FloatArrayList weights = new FloatArrayList(drawn.size());

        for (int i = 0; i < drawn.size(); i++)
            weights.add(drawn.get(i).getWeight());

        return new ConstructPoolStruct(
                drawn.toArray(new ConstructHandle[0]),
                WeightedTableUtility.buildCumulative(weights, tag));
    }

    // On-Demand \\

    public void request(String constructName) {
        ((ConstructLoader) internalLoader).request(constructName);
    }

    // Update \\

    @Override
    protected void update() {
        constructStormWatchBranch.watch();
    }

    // Generation \\

    public void generateConstructs(
            WorldHandle worldHandle,
            long chunkCoordinate,
            GlobeFrameStruct globeFrameStruct,
            SubChunkInstance[] subChunks) {
        constructPlacementBranch.generateConstructs(
                worldHandle, chunkCoordinate, globeFrameStruct, subChunks, constructHandles,
                worldManager.getPlacements(worldHandle), worldManager.getStructurePlacements(worldHandle));
    }

    public void stampLot(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            LayoutPlanStruct layoutPlanStruct,
            LayoutLotStruct layoutLotStruct,
            long anchorX,
            long anchorZ,
            int quarterTurns) {
        constructStampBranch.stamp(
                worldHandle, chunkCoordinate, subChunks, layoutLotStruct.getConstructHandle(),
                layoutPlanStruct.getArchitectureHandle(), anchorX, anchorZ, layoutLotStruct.getAnchorY(),
                quarterTurns, resolveDamage(worldHandle, layoutPlanStruct, layoutLotStruct), null, 0,
                true);
    }

    // Weather \\

    public ConstructDamageStruct resolveDamage(
            WorldHandle worldHandle,
            LayoutPlanStruct layoutPlanStruct,
            LayoutLotStruct layoutLotStruct) {
        return constructWeatheringBranch.resolveDamage(worldHandle, layoutPlanStruct, layoutLotStruct);
    }

    // Draw \\

    public ConstructHandle drawConstruct(
            ConstructType type,
            String tag,
            ArchitectureHandle architectureHandle,
            float roll) {

        ConstructTagStruct constructTagStruct = type2TagPools.get(type.ordinal()).get(tag);

        if (constructTagStruct == null)
            return null;

        ConstructPoolStruct constructPoolStruct = architectureHandle != null
                ? constructTagStruct.getPool(architectureHandle.getArchitectureID())
                : constructTagStruct.getWholePool();

        if (constructPoolStruct == null)
            return null;

        return constructPoolStruct.getConstructs()[WeightedTableUtility.pick(
                constructPoolStruct.getCumulativeWeights(), roll)];
    }

    public ConstructHandle resolveRoad(LayoutRoadKind kind, ArchitectureHandle architectureHandle) {

        long seed = architectureHandle != null ? architectureHandle.getNameSeed() : 0L;

        for (LayoutRoadKind tried = kind; tried != null; tried = tried.getFallback()) {

            ConstructHandle constructHandle = drawConstruct(
                    ConstructType.ROAD, tried.getTag(), architectureHandle,
                    BiomeFieldUtility.hash01(seed ^ WorldSetting.CONSTRUCT_ROAD_DRAW_SALT * (tried.ordinal() + 1)));

            if (constructHandle != null)
                return constructHandle;
        }

        return throwException("No road construct carries the \"" + kind.getTag() + "\" tag or the tag of a kind "
                + "it falls back to where it is laid — tag a construct of type road with it that names no "
                + "architectures, or names the one building it.");
    }

    // Live Edit \\

    public synchronized void rebuildConstruct(String constructName, ArpgObjectStruct constructArpg) {

        ConstructHandle constructHandle = RegistryUtility.getHandle(
                constructName2ConstructID, constructID2ConstructHandle, constructName);

        if (constructHandle == null || constructHandle.getType() == ConstructType.SIMPLE)
            throw new InternalException("Construct \"" + constructName + "\" is not a loaded road or partial "
                    + "construct — only one the game started with, laid only by layouts, can be edited live.");

        ConstructData constructData = ((ConstructLoader) internalLoader).parse(
                constructArpg, constructName, constructHandle.getConstructID());

        if (constructData.getType() != constructHandle.getType())
            throw new InternalException("Construct \"" + constructName + "\" must stay "
                    + constructHandle.getType().name().toLowerCase()
                    + " to be edited live — save it and start again to change its type.");

        constructHandle.constructor(constructData);
        publishSnapshot();
        revision++;
    }

    public synchronized void addSavedConstruct(String constructName, ArpgObjectStruct constructArpg) {

        ConstructHandle constructHandle = RegistryUtility.getHandle(
                constructName2ConstructID, constructID2ConstructHandle, constructName);

        if (constructHandle != null) {
            constructHandle.constructor(((ConstructLoader) internalLoader).parse(
                    constructArpg, constructName, constructHandle.getConstructID()));
            publishSnapshot();
            revision++;
            return;
        }

        ConstructData constructData = ((ConstructLoader) internalLoader).parse(
                constructArpg, constructName, registerConstructName(constructName));
        ConstructHandle savedConstructHandle = create(ConstructHandle.class);

        savedConstructHandle.constructor(constructData);
        addConstructHandle(savedConstructHandle);
        revision++;
    }

    public int getRevision() {
        return revision;
    }

    // Accessible \\

    public ConstructHandle[] getConstructHandles() {
        return constructHandles;
    }

    public boolean hasConstruct(String constructName) {
        return RegistryUtility.getHandle(
                constructName2ConstructID, constructID2ConstructHandle, constructName) != null;
    }

    public ConstructHandle getConstructHandleFromConstructName(String constructName) {

        ConstructHandle constructHandle = RegistryUtility.getHandle(
                constructName2ConstructID, constructID2ConstructHandle, constructName);

        if (constructHandle == null) {
            request(constructName);
            constructHandle = RegistryUtility.getHandle(
                    constructName2ConstructID, constructID2ConstructHandle, constructName);
        }

        if (constructHandle == null)
            throwException("Construct \"" + constructName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the construct directory.");

        return constructHandle;
    }
}

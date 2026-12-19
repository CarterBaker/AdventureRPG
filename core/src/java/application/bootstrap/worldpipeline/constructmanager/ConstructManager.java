package application.bootstrap.worldpipeline.constructmanager;

import java.util.Arrays;
import java.util.Comparator;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructData;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructTagStruct;
import application.bootstrap.worldpipeline.construct.ConstructType;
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

public class ConstructManager extends ManagerPackage {

    /*
     * Owns the construct palette and is world generation's single entry point
     * for stamping constructs into a chunk, whether they place themselves,
     * were placed by hand in the world or stand on a layout's lot. Every
     * construct is resolved on demand in awake(), before any chunk generates,
     * and published to worker threads as an immutable name-sorted snapshot so
     * every chunk walks constructs in the same order without locking, with
     * the pools a layout draws a role or a road from, one for each type and
     * tag. A road or partial construct may be rebuilt live from an edit,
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

    // Palette
    private Object2IntOpenHashMap<String> constructName2ConstructID;
    private ObjectArrayList<ConstructHandle> constructID2ConstructHandle;
    private ObjectArrayList<ConstructHandle> constructHandleList;

    // Generation Snapshot
    private volatile ConstructHandle[] constructHandles;
    private volatile ObjectArrayList<Object2ObjectOpenHashMap<String, ConstructTagStruct>> type2TagPools;

    // Live Edit — raised by every live edit, so whatever was planned from the old roads and pieces is planned again
    private int revision;

    // Base \\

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
        create(ConstructLoader.class);
        this.constructStampBranch = create(ConstructStampBranch.class);
        this.constructWeatheringBranch = create(ConstructWeatheringBranch.class);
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

    // Update \\

    @Override
    protected void update() {
        constructWeatheringBranch.watch();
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

    // Every construct of each type gathered under each tag it carries, name-sorted, with its running weights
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
                    : tag2Constructs.object2ObjectEntrySet()) {

                ObjectArrayList<ConstructHandle> constructs = entry.getValue();
                FloatArrayList weights = new FloatArrayList(constructs.size());

                for (int i = 0; i < constructs.size(); i++)
                    weights.add(constructs.get(i).getWeight());

                tag2Pool.put(entry.getKey(), new ConstructTagStruct(
                        constructs.toArray(new ConstructHandle[0]),
                        WeightedTableUtility.buildCumulative(weights, entry.getKey())));
            }

            pools.add(tag2Pool);
        }

        return pools;
    }

    // On-Demand \\

    public void request(String constructName) {
        ((ConstructLoader) internalLoader).request(constructName);
    }

    // Generation \\

    public void generateConstructs(
            WorldHandle worldHandle,
            long chunkCoordinate,
            GlobeFrameStruct frame,
            SubChunkInstance[] subChunks) {
        constructPlacementBranch.generateConstructs(
                worldHandle, chunkCoordinate, frame, subChunks, constructHandles,
                worldManager.getPlacements(worldHandle), worldManager.getStructurePlacements(worldHandle));
    }

    // Worker — one construct's share of a chunk, built in an architecture or as authored when it is null, laid at an
    // anchor and turned clockwise by whole quarter turns, weathered as the lot at a site's canonical anchor is, or not
    // at all when the site is CONSTRUCT_SITE_UNWEATHERED
    public void stampConstruct(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            long anchorX,
            long anchorZ,
            int anchorY,
            int quarterTurns,
            long siteX,
            long siteZ) {
        constructStampBranch.stamp(
                worldHandle, chunkCoordinate, subChunks, constructHandle, architectureHandle,
                anchorX, anchorZ, anchorY, quarterTurns, siteX, siteZ);
    }

    // Draw \\

    // The construct of a type a roll from 0 up to 1 draws among those carrying a tag, each as likely as its weight;
    // null when none carries it
    public ConstructHandle drawConstruct(ConstructType type, String tag, float roll) {

        ConstructTagStruct pool = type2TagPools.get(type.ordinal()).get(tag);

        if (pool == null)
            return null;

        return pool.getConstructs()[WeightedTableUtility.pick(pool.getCumulativeWeights(), roll)];
    }

    // The road construct an architecture's settlements lay for a kind of road, the same one every time it is asked,
    // a kind no road construct carries falling back to the kind before it; drawn as authored with no architecture
    public ConstructHandle resolveRoad(LayoutRoadKind kind, ArchitectureHandle architectureHandle) {

        long seed = architectureHandle != null ? architectureHandle.getNameSeed() : 0L;

        for (LayoutRoadKind tried = kind; tried != null; tried = tried.getFallback()) {

            ConstructHandle road = drawConstruct(
                    ConstructType.ROAD, tried.getTag(),
                    BiomeFieldUtility.hash01(seed ^ WorldSetting.CONSTRUCT_ROAD_DRAW_SALT * (tried.ordinal() + 1)));

            if (road != null)
                return road;
        }

        return throwException("No road construct carries the \"" + kind.getTag() + "\" tag or the tag of a kind "
                + "it falls back to — tag a construct of type road with it.");
    }

    // Live Edit \\

    // A loaded road or partial construct, laid only by layouts, rebuilt in place from an edit, every plan laying it
    // planned again; throws a catchable InternalException, leaving the construct as it was, when the edit cannot go
    // live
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

    // A structure a player drew and kept, registered under its name or rebuilt in place when it is known already, so
    // generation stands it wherever the player placed it; throws a catchable InternalException when it cannot be built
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
        ConstructHandle savedHandle = create(ConstructHandle.class);

        savedHandle.constructor(constructData);
        addConstructHandle(savedHandle);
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

        ConstructHandle handle = RegistryUtility.getHandle(
                constructName2ConstructID, constructID2ConstructHandle, constructName);

        if (handle == null) {
            request(constructName);
            handle = RegistryUtility.getHandle(
                    constructName2ConstructID, constructID2ConstructHandle, constructName);
        }

        if (handle == null)
            throwException("Construct \"" + constructName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the construct directory.");

        return handle;
    }

    public short getConstructIDFromConstructName(String constructName) {
        return getConstructHandleFromConstructName(constructName).getConstructID();
    }

    public ConstructHandle getConstructHandleFromConstructID(short constructID) {

        ConstructHandle handle = RegistryUtility.getHandle(constructID2ConstructHandle, constructID);

        if (handle == null)
            throwException("No handle registered for construct ID: " + constructID);

        return handle;
    }
}

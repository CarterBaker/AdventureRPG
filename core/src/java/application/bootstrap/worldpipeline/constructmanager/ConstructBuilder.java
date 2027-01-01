package application.bootstrap.worldpipeline.constructmanager;

import java.io.File;
import java.util.Arrays;

import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.fillingmanager.FillingManager;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.furnishingpipeline.util.FurnishingArpgUtility;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.BlockRotationType;
import application.bootstrap.worldpipeline.block.SubBlockShape;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructConnectorRole;
import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import application.bootstrap.worldpipeline.construct.ConstructData;
import application.bootstrap.worldpipeline.construct.ConstructDrawingRole;
import application.bootstrap.worldpipeline.construct.ConstructDwellingStruct;
import application.bootstrap.worldpipeline.construct.ConstructFixedPlacementStruct;
import application.bootstrap.worldpipeline.construct.ConstructFrequencyStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructPaletteEntryStruct;
import application.bootstrap.worldpipeline.construct.ConstructPartStruct;
import application.bootstrap.worldpipeline.construct.ConstructPassageStruct;
import application.bootstrap.worldpipeline.construct.ConstructRoadStruct;
import application.bootstrap.worldpipeline.construct.ConstructRulesStruct;
import application.bootstrap.worldpipeline.construct.ConstructSpawnStruct;
import application.bootstrap.worldpipeline.construct.ConstructSurfaceType;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.road.RoadBridgeStruct;
import application.bootstrap.worldpipeline.road.RoadTunnelStruct;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.PassageArpgUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.extras.WeightedTableUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

class ConstructBuilder extends BuilderPackage {

    /*
     * Parses construct ARPG into a ConstructData and wraps it in a
     * ConstructHandle. A construct may keep its own "palette" of blocks keyed by
     * single characters, each a block with its facing, spin and an optional
     * sub-block "shape" or raw "mask" for a partial block, an optional "covering"
     * grown over it to its "coverage" level, and an optional "content" a whole
     * block holds, and an optional architecture block "slot" ("siding/wall") it is
     * laid in, so the architecture building it lays its own block there, the block
     * named being the one laid where none does. Its "layers" lay those keys row by
     * row, a row running along x and each row one step along z, over one or more
     * heights, with a space leaving a cell untouched; its "blocks" then lay single
     * "position"s or inclusive "from"/"to" boxes, each naming a block or a palette
     * key. Everything is applied in order, so a later entry overwrites an earlier
     * one at the same cell. The "front" names the side its entrance faces,
     * "furnishings" the places it comes furnished at, "spawns" the spots NPCs live
     * at, each naming its "npc", the block it stands in as an "offset" from the
     * origin and the "chance" it is lived in, "household" the NPC whose family
     * makes its home there, "shops" the kinds of shop that household may keep in
     * it, one of them drawn for each that stands, "lodging" the rooms it lets to
     * those who left their own homes, "dwellings" the sets of rooms it is split into, each with the block it is "from"
     * and the one it is "to", a "household" of its own, the "students" it lodges or, for a room a class is taught
     * in, the number of the "teacher"'s dwelling, "commons" whether those without a roof
     * gather at it, and
     * "clear_terrain" whether the ground inside its footprint is carved away
     * before it is laid. Every block, biome, table, NPC and value is resolved and validated
     * here, so a malformed construct fails at boot. Its optional "parts", as an
     * editor stacks its layers, each lay "layers", "blocks", "furnishings" and
     * "spawns" of their own over the construct's, the first listed lowest and a
     * later part winning a cell an earlier one lays; the palette is shared. A
     * part with a "chance" below 1 is laid over the rest only by that share of
     * the construct's placements, so one piece varies from place to place. Its
     * "type" (simple unless named) says how it is placed, its "tags" the roles a
     * layout may draw it for, its "architectures" the building styles it occurs
     * in, every one when it names none, and its "weight" how often it is drawn
     * among the constructs sharing a tag. Its "foundation_block" carries it down
     * to uneven ground, laid in its "foundation_slot" if it names one. A road
     * construct lays no blocks and holds its "road" instead: the width, weighted
     * surface, shoulder, base, clearance, grade, bridge and tunnel, each block
     * optionally in a block slot. Its "connectors" are the
     * doorways a partial construct is joined to others through, each named once,
     * an entrance or an exit, cut for a "socket", its block an "offset" from the
     * origin and opening out of its "facing". Its "drawing", when it was drawn at
     * the land drafting table, is built into blocks after its own, each octant in
     * its role's material, and its drawn furniture joins its furnishings. Its
     * floor cells are found once its blocks are laid: every open cell standing on
     * a whole block, with an open cell of headroom over it and a block somewhere
     * above, that no furnishing but a rug stands in; a home needs at least one.
     */

    // Internal
    private ConstructManager constructManager;
    private BlockManager blockManager;
    private CoveringManager coveringManager;
    private ContentManager contentManager;
    private BiomeManager biomeManager;
    private FurnishingManager furnishingManager;
    private FillingManager fillingManager;
    private LootTableManager lootTableManager;
    private NpcManager npcManager;
    private ShopManager shopManager;
    private ArchitectureManager architectureManager;
    private ConstructDrawingBranch constructDrawingBranch;
    private ConstructWalkwayBranch constructWalkwayBranch;
    private ItemRotationBufferSystem itemRotationBufferSystem;

    // Palette
    private Object2ObjectOpenHashMap<String, ConstructPaletteEntryStruct> key2PaletteEntry;

    // Block Accumulation
    private IntArrayList offsetX;
    private IntArrayList offsetY;
    private IntArrayList offsetZ;
    private ShortArrayList blockIDs;
    private ShortArrayList blockOrientations;
    private ByteArrayList blockMasks;
    private ShortArrayList blockCoverages;
    private ShortArrayList blockContents;
    private ObjectArrayList<DynamicGeometryType> blockGeometry;
    private ShortArrayList blockSlotIDs;
    private Long2IntOpenHashMap position2BlockIndex;
    private Long2IntOpenHashMap partPosition2BlockIndex;
    private Long2IntOpenHashMap layingPosition2BlockIndex;

    // Floor Accumulation
    private IntArrayList floorCellX;
    private IntArrayList floorCellY;
    private IntArrayList floorCellZ;
    private LongOpenHashSet furnishedCells;
    private LongOpenHashSet passageCells;

    // Drawing
    private ConstructPaletteEntryStruct[] drawingMaterials;
    private ConstructPaletteEntryStruct[][] drawingEntries;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.key2PaletteEntry = new Object2ObjectOpenHashMap<>();

        // Block Accumulation
        this.offsetX = new IntArrayList();
        this.offsetY = new IntArrayList();
        this.offsetZ = new IntArrayList();
        this.blockIDs = new ShortArrayList();
        this.blockOrientations = new ShortArrayList();
        this.blockMasks = new ByteArrayList();
        this.blockCoverages = new ShortArrayList();
        this.blockContents = new ShortArrayList();
        this.blockGeometry = new ObjectArrayList<>();
        this.blockSlotIDs = new ShortArrayList();
        this.position2BlockIndex = new Long2IntOpenHashMap();
        this.position2BlockIndex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.partPosition2BlockIndex = new Long2IntOpenHashMap();
        this.partPosition2BlockIndex.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        // Floor Accumulation
        this.floorCellX = new IntArrayList();
        this.floorCellY = new IntArrayList();
        this.floorCellZ = new IntArrayList();
        this.furnishedCells = new LongOpenHashSet();
        this.passageCells = new LongOpenHashSet();

        // Drawing
        this.drawingMaterials = new ConstructPaletteEntryStruct[ConstructDrawingRole.VALUES.length + 1];
        this.drawingEntries = new ConstructPaletteEntryStruct[ConstructDrawingRole.VALUES.length + 1]
                [(GeometrySetting.SUB_BLOCK_MASK_FULL + 1) * WorldSetting.CONSTRUCT_DRAWING_FACING_STATES];
    }

    @Override
    protected void get() {

        this.constructManager = get(ConstructManager.class);
        this.blockManager = get(BlockManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.contentManager = get(ContentManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.fillingManager = get(FillingManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.npcManager = get(NpcManager.class);
        this.shopManager = get(ShopManager.class);
        this.architectureManager = get(ArchitectureManager.class);
        this.constructDrawingBranch = get(ConstructDrawingBranch.class);
        this.constructWalkwayBranch = get(ConstructWalkwayBranch.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
    }

    // Build \\

    ConstructHandle build(File file, String constructName) {

        short constructID = constructManager.registerConstructName(constructName);
        ConstructHandle constructHandle = create(ConstructHandle.class);

        constructHandle.constructor(parse(ArpgUtility.loadObject(file), constructName, constructID));

        return constructHandle;
    }

    ConstructData parse(ArpgObjectStruct arpg, String constructName, short constructID) {

        ConstructType type = ConstructType.read(arpg);
        String[] tags = parseTags(arpg);
        ShortOpenHashSet architectureIDs = parseArchitectures(arpg);
        float weight = ArpgUtility.getFloat(arpg, WorldSetting.CONSTRUCT_KEY_WEIGHT,
                WorldSetting.DEFAULT_CONSTRUCT_WEIGHT);

        if (weight <= 0f)
            throwException("Construct \"" + constructName + "\" \"weight\" " + weight
                    + " — a construct is drawn for its tags at a weight above 0.");

        ConstructRoadStruct constructRoadStruct = type == ConstructType.ROAD ? parseRoad(arpg, constructName) : null;
        ConstructPassageStruct constructPassageStruct = type == ConstructType.PASSAGE
                ? PassageArpgUtility.parse(arpg, constructName, blockManager, architectureManager) : null;
        int[] origin = parseOrigin(arpg);

        clearBlocks();
        parsePalette(arpg, constructName);
        parseLayers(arpg, constructName, origin);
        parseBlocks(arpg, constructName, origin);
        parseParts(arpg, constructName, origin);
        layDrawing(arpg, constructName, origin);

        int certainBlockCount = blockIDs.size();
        ObjectArrayList<ArpgObjectStruct> chancedPartsArpg = collectChancedParts(arpg, constructName);
        int[] partEndBlocks = layChancedParts(chancedPartsArpg, constructName, origin);

        if (blockIDs.isEmpty() != type.isLaidAlongLine())
            throwException("Construct \"" + constructName + "\" is " + type.name().toLowerCase()
                    + " — a road or passage construct lays no blocks of its own and every other construct lays "
                    + "at least one through its \"layers\" or \"blocks\".");

        int minOffsetX = min(offsetX);
        int maxOffsetX = max(offsetX);
        int minOffsetZ = min(offsetZ);
        int maxOffsetZ = max(offsetZ);
        int horizontalReachBlocks = Math.max(
                Math.max(-minOffsetX, maxOffsetX),
                Math.max(-minOffsetZ, maxOffsetZ));

        int width = maxOffsetX - minOffsetX + 1;
        int depth = maxOffsetZ - minOffsetZ + 1;
        int yOffsetBlocks = ArpgUtility.getInt(
                arpg, WorldSetting.CONSTRUCT_KEY_Y_OFFSET_BLOCKS, WorldSetting.DEFAULT_CONSTRUCT_Y_OFFSET_BLOCKS);
        boolean[] footprint = new boolean[width * depth];
        boolean[] footprintGrounded = new boolean[width * depth];
        int[] footprintTopOffsetY = new int[width * depth];
        int[] footprintTopColors = new int[width * depth];
        int[] footprintSideColors = new int[width * depth];

        buildFootprint(
                certainBlockCount, minOffsetX, minOffsetZ, width, yOffsetBlocks,
                footprint, footprintGrounded, footprintTopOffsetY, footprintTopColors, footprintSideColors);

        boolean foundation = arpg.has(WorldSetting.CONSTRUCT_KEY_FOUNDATION_BLOCK);
        short foundationBlockID = foundation
                ? parseFoundationBlockID(arpg, constructName)
                : EngineSetting.REGISTRY_RESERVED_ID;
        short foundationSlotID = foundation && arpg.has(WorldSetting.CONSTRUCT_KEY_FOUNDATION_SLOT)
                ? architectureManager.registerBlockSlotName(
                        arpg.get(WorldSetting.CONSTRUCT_KEY_FOUNDATION_SLOT).getAsString(), constructName)
                : EngineSetting.REGISTRY_RESERVED_ID;
        boolean clearTerrain = ArpgUtility.getBoolean(arpg, WorldSetting.CONSTRUCT_KEY_CLEAR_TERRAIN, false);

        Direction3Vector front = parseFront(arpg, constructName);
        ObjectArrayList<FurnishingSlotStruct> furnishings = FurnishingArpgUtility.parseSlots(
                arpg, WorldSetting.CONSTRUCT_KEY_FURNISHINGS, constructName, furnishingManager, lootTableManager,
                fillingManager);
        ObjectArrayList<ConstructSpawnStruct> spawns = parseSpawns(arpg, constructName);

        if (ArpgUtility.hasObject(arpg, WorldSetting.CONSTRUCT_KEY_DRAWING))
            constructDrawingBranch.collectFurniture(arpg.getAsObject(WorldSetting.CONSTRUCT_KEY_DRAWING), constructName,
                    origin, furnishings);

        if (ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_PARTS))
            for (ArpgElementStruct part : arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_PARTS))
                if (getPartChance(part.getAsObject(), constructName) == 1f)
                    parsePartContents(part.getAsObject(), constructName, furnishings, spawns);

        ConstructPartStruct[] parts = buildParts(
                chancedPartsArpg, certainBlockCount, partEndBlocks, constructName, furnishings, spawns);

        short householdNpcID = parseHousehold(arpg, EngineSetting.REGISTRY_RESERVED_ID);

        short[] shopIDs = ProgressionArpgUtility.parseNames(
                arpg, WorldSetting.CONSTRUCT_KEY_SHOPS, shopManager::getShopIDFromShopName);

        if (shopIDs.length > 0 && householdNpcID == EngineSetting.REGISTRY_RESERVED_ID)
            throwException("Construct \"" + constructName + "\" is a shop but names no \"household\" to keep it.");

        int lodgingRooms = ArpgUtility.getInt(arpg, WorldSetting.CONSTRUCT_KEY_LODGING, 0);
        boolean commons = ArpgUtility.getBoolean(arpg, WorldSetting.CONSTRUCT_KEY_COMMONS, false);

        if (lodgingRooms < 0)
            throwException("Construct \"" + constructName + "\" lets " + lodgingRooms
                    + " rooms — \"lodging\" must be 0 or more.");

        buildFloorCells(certainBlockCount, furnishings);

        ConstructDwellingStruct[] dwellings = buildDwellings(arpg, constructName, origin, householdNpcID);

        int[] exposedBlocks = buildExposedBlocks(
                certainBlockCount, minOffsetX, minOffsetZ, width, footprint.length);

        if (lodgingRooms > 0 && floorCellX.isEmpty())
            throwException("Construct \"" + constructName + "\" lets rooms but has no floor cell — an inn needs a "
                    + "whole block to stand on under a roof, with headroom.");

        ConstructConnectorStruct[] connectors = parseConnectors(arpg, constructName);
        ConstructRulesStruct constructRulesStruct = parseRules(arpg, constructName);
        ConstructFrequencyStruct constructFrequencyStruct = parseFrequency(arpg, constructName);
        ObjectArrayList<ConstructFixedPlacementStruct> fixedPlacements = parseFixedPlacements(arpg, constructName);

        if (type != ConstructType.SIMPLE && (constructFrequencyStruct != null || !fixedPlacements.isEmpty()))
            throwException("Construct \"" + constructName + "\" is " + type.name().toLowerCase()
                    + " — only a simple construct places itself through a \"frequency\" or \"fixed_placements\".");

        if (type.isLaidAlongLine()
                && (!furnishings.isEmpty() || !spawns.isEmpty() || dwellings[0].isHome()
                        || lodgingRooms > 0 || commons))
            throwException("Construct \"" + constructName
                    + "\" is laid along a line — a road or passage construct is furnished and lived in by nothing.");

        return new ConstructData(
                constructName, constructID, RegistryUtility.toNameSeed(constructName),
                type, tags, architectureIDs, weight, constructRoadStruct, constructPassageStruct,
                offsetX.toIntArray(), offsetY.toIntArray(), offsetZ.toIntArray(),
                blockIDs.toShortArray(), blockOrientations.toShortArray(), blockMasks.toByteArray(),
                blockCoverages.toShortArray(),
                blockContents.toShortArray(),
                blockGeometry.toArray(new DynamicGeometryType[0]),
                blockSlotIDs.toShortArray(),
                certainBlockCount, parts, exposedBlocks,
                minOffsetX, maxOffsetX, min(offsetY), max(offsetY), minOffsetZ, maxOffsetZ, horizontalReachBlocks,
                footprint, footprintGrounded, footprintTopOffsetY, footprintTopColors, footprintSideColors,
                yOffsetBlocks, foundationBlockID, foundationSlotID, foundation, clearTerrain,
                front, furnishings, spawns,
                dwellings, shopIDs, lodgingRooms, commons,
                floorCellX.toIntArray(), floorCellY.toIntArray(), floorCellZ.toIntArray(),
                connectors,
                constructRulesStruct, constructFrequencyStruct, fixedPlacements);
    }

    // Tag Parsing \\

    private String[] parseTags(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_TAGS))
            return new String[0];

        ArpgArrayStruct tagsArpg = arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_TAGS);
        ObjectArrayList<String> tags = new ObjectArrayList<>(tagsArpg.size());

        for (ArpgElementStruct element : tagsArpg)
            if (!tags.contains(element.getAsString()))
                tags.add(element.getAsString());

        return tags.toArray(new String[0]);
    }

    // Architecture Parsing \\

    private ShortOpenHashSet parseArchitectures(ArpgObjectStruct arpg) {

        ShortOpenHashSet architectureIDs = new ShortOpenHashSet();

        if (!ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_ARCHITECTURES))
            return architectureIDs;

        for (ArpgElementStruct element : arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_ARCHITECTURES))
            architectureIDs.add(architectureManager.getArchitectureHandleFromArchitectureName(
                    element.getAsString()).getArchitectureID());

        return architectureIDs;
    }

    // Road Parsing \\

    private ConstructRoadStruct parseRoad(ArpgObjectStruct arpg, String constructName) {

        ArpgObjectStruct roadArpg = ArpgUtility.validateObject(arpg, WorldSetting.CONSTRUCT_KEY_ROAD);
        float widthBlocks = ArpgUtility.validateFloat(roadArpg, WorldSetting.CONSTRUCT_KEY_WIDTH_BLOCKS);

        if (widthBlocks <= 0f || widthBlocks > WorldSetting.ROAD_MAX_WIDTH_BLOCKS)
            throwException("Construct \"" + constructName + "\" road \"width_blocks\" " + widthBlocks
                    + " — a road is wider than 0 and no wider than " + WorldSetting.ROAD_MAX_WIDTH_BLOCKS
                    + " blocks.");

        ArpgArrayStruct surfaceArpg = ArpgUtility.validateArray(roadArpg, WorldSetting.CONSTRUCT_KEY_SURFACE);
        short[] surfaceBlockIDs = new short[surfaceArpg.size()];
        short[] surfaceSlotIDs = new short[surfaceArpg.size()];
        FloatArrayList surfaceWeights = new FloatArrayList(surfaceArpg.size());
        boolean smoothSlopes = ArpgUtility.getBoolean(roadArpg, WorldSetting.CONSTRUCT_KEY_SMOOTH_SLOPES, true);

        for (int i = 0; i < surfaceArpg.size(); i++) {

            ArpgObjectStruct entry = surfaceArpg.get(i).getAsObject();
            BlockHandle blockHandle = resolveRoadBlock(entry, WorldSetting.CONSTRUCT_KEY_BLOCK, constructName);

            if (smoothSlopes && blockHandle.getGeometry() != DynamicGeometryType.FULL)
                throwException("Construct \"" + constructName + "\" road surface block \""
                        + blockHandle.getBlockName() + "\" must be a FULL-geometry block to lay smooth slopes in half "
                        + "steps.");

            surfaceBlockIDs[i] = blockHandle.getBlockID();
            surfaceSlotIDs[i] = parseRoadSlot(entry, WorldSetting.CONSTRUCT_KEY_SLOT, blockHandle, constructName);
            surfaceWeights.add(ArpgUtility.getFloat(entry, WorldSetting.CONSTRUCT_KEY_WEIGHT, 1f));
        }

        float[] surfaceCumulativeWeights = WeightedTableUtility.buildCumulative(surfaceWeights, constructName);
        BlockHandle surfaceBlockHandle = blockManager.getBlockHandleFromBlockID(surfaceBlockIDs[0]);

        boolean hasShoulder = ArpgUtility.hasObject(roadArpg, WorldSetting.CONSTRUCT_KEY_SHOULDER);
        ArpgObjectStruct shoulderArpg = hasShoulder ? roadArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_SHOULDER)
                : new ArpgObjectStruct();
        BlockHandle shoulderBlockHandle = hasShoulder
                ? resolveRoadBlock(shoulderArpg, WorldSetting.CONSTRUCT_KEY_BLOCK, constructName) : surfaceBlockHandle;
        short shoulderSlotID = hasShoulder
                ? parseRoadSlot(shoulderArpg, WorldSetting.CONSTRUCT_KEY_SLOT, shoulderBlockHandle, constructName)
                : surfaceSlotIDs[0];
        float shoulderWidthBlocks = hasShoulder
                ? ArpgUtility.validateFloat(shoulderArpg, WorldSetting.CONSTRUCT_KEY_WIDTH_BLOCKS) : 0f;

        boolean hasBase = roadArpg.has(WorldSetting.CONSTRUCT_KEY_BASE_BLOCK);
        BlockHandle baseBlockHandle = hasBase
                ? resolveRoadBlock(roadArpg, WorldSetting.CONSTRUCT_KEY_BASE_BLOCK, constructName) : surfaceBlockHandle;
        short baseSlotID = hasBase
                ? parseRoadSlot(roadArpg, WorldSetting.CONSTRUCT_KEY_BASE_SLOT, baseBlockHandle, constructName)
                : surfaceSlotIDs[0];

        int clearanceBlocks = ArpgUtility.getInt(
                roadArpg, WorldSetting.CONSTRUCT_KEY_CLEARANCE_BLOCKS, WorldSetting.DEFAULT_ROAD_CLEARANCE_BLOCKS);
        float maxGrade = ArpgUtility.getFloat(roadArpg, WorldSetting.CONSTRUCT_KEY_MAX_GRADE,
                WorldSetting.DEFAULT_ROAD_MAX_GRADE);

        if (shoulderWidthBlocks < 0f || clearanceBlocks < 1)
            throwException("Construct \"" + constructName + "\" road needs a shoulder of at least 0 blocks and a "
                    + "clearance of at least 1 block.");

        if (maxGrade <= 0f || maxGrade > 1f)
            throwException("Construct \"" + constructName + "\" road \"max_grade\" " + maxGrade
                    + " — a road climbs more than 0 and at most 1 block per block.");

        RoadBridgeStruct roadBridgeStruct = parseBridge(roadArpg, constructName);
        RoadTunnelStruct roadTunnelStruct = parseTunnel(roadArpg, constructName);

        return new ConstructRoadStruct(
                widthBlocks,
                surfaceBlockIDs,
                surfaceSlotIDs,
                surfaceCumulativeWeights,
                smoothSlopes,
                shoulderBlockHandle.getBlockID(),
                shoulderSlotID,
                shoulderWidthBlocks,
                baseBlockHandle.getBlockID(),
                baseSlotID,
                clearanceBlocks,
                maxGrade,
                roadBridgeStruct,
                roadTunnelStruct);
    }

    private RoadBridgeStruct parseBridge(ArpgObjectStruct roadArpg, String constructName) {

        if (!ArpgUtility.hasObject(roadArpg, WorldSetting.CONSTRUCT_KEY_BRIDGE))
            return null;

        ArpgObjectStruct bridgeArpg = roadArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_BRIDGE);
        int pillarSpacingBlocks = ArpgUtility.getInt(
                bridgeArpg, WorldSetting.CONSTRUCT_KEY_PILLAR_SPACING_BLOCKS,
                WorldSetting.DEFAULT_ROAD_PILLAR_SPACING_BLOCKS);
        int minHeightBlocks = ArpgUtility.getInt(
                bridgeArpg, WorldSetting.CONSTRUCT_KEY_MIN_HEIGHT_BLOCKS,
                WorldSetting.DEFAULT_ROAD_BRIDGE_MIN_HEIGHT_BLOCKS);

        if (pillarSpacingBlocks < 1 || minHeightBlocks < 1)
            throwException("Construct \"" + constructName + "\" road bridge needs a pillar spacing and a minimum "
                    + "height of at least 1 block.");

        BlockHandle deckBlockHandle = resolveRoadBlock(bridgeArpg, WorldSetting.CONSTRUCT_KEY_DECK_BLOCK,
                constructName);
        BlockHandle railBlockHandle = resolveRoadBlock(bridgeArpg, WorldSetting.CONSTRUCT_KEY_RAIL_BLOCK,
                constructName);
        BlockHandle pillarBlockHandle = resolveRoadBlock(bridgeArpg, WorldSetting.CONSTRUCT_KEY_PILLAR_BLOCK,
                constructName);

        return new RoadBridgeStruct(
                deckBlockHandle.getBlockID(),
                railBlockHandle.getBlockID(),
                pillarBlockHandle.getBlockID(),
                parseRoadSlot(bridgeArpg, WorldSetting.CONSTRUCT_KEY_DECK_SLOT, deckBlockHandle, constructName),
                parseRoadSlot(bridgeArpg, WorldSetting.CONSTRUCT_KEY_RAIL_SLOT, railBlockHandle, constructName),
                parseRoadSlot(bridgeArpg, WorldSetting.CONSTRUCT_KEY_PILLAR_SLOT, pillarBlockHandle, constructName),
                pillarSpacingBlocks,
                ArpgUtility.getBoolean(bridgeArpg, WorldSetting.CONSTRUCT_KEY_ARCH, false),
                minHeightBlocks);
    }

    private RoadTunnelStruct parseTunnel(ArpgObjectStruct roadArpg, String constructName) {

        if (!ArpgUtility.hasObject(roadArpg, WorldSetting.CONSTRUCT_KEY_TUNNEL))
            return null;

        ArpgObjectStruct tunnelArpg = roadArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_TUNNEL);
        int heightBlocks = ArpgUtility.getInt(
                tunnelArpg, WorldSetting.CONSTRUCT_KEY_HEIGHT_BLOCKS, WorldSetting.DEFAULT_ROAD_TUNNEL_HEIGHT_BLOCKS);
        int minDepthBlocks = ArpgUtility.getInt(
                tunnelArpg, WorldSetting.CONSTRUCT_KEY_MIN_DEPTH_BLOCKS,
                WorldSetting.DEFAULT_ROAD_TUNNEL_MIN_DEPTH_BLOCKS);

        if (heightBlocks < WorldSetting.ROAD_TUNNEL_MIN_HEIGHT_BLOCKS || minDepthBlocks <= heightBlocks)
            throwException("Construct \"" + constructName + "\" road tunnel must be at least "
                    + WorldSetting.ROAD_TUNNEL_MIN_HEIGHT_BLOCKS
                    + " blocks high and need more ground over the road than its height before it bores.");

        BlockHandle blockHandle = resolveRoadBlock(tunnelArpg, WorldSetting.CONSTRUCT_KEY_LINING_BLOCK, constructName);

        return new RoadTunnelStruct(
                blockHandle.getBlockID(),
                parseRoadSlot(tunnelArpg, WorldSetting.CONSTRUCT_KEY_LINING_SLOT, blockHandle, constructName),
                heightBlocks,
                minDepthBlocks);
    }

    private BlockHandle resolveRoadBlock(ArpgObjectStruct arpg, String key, String constructName) {
        return blockManager.getSolidBlockHandleFromBlockName(ArpgUtility.validateString(arpg, key), constructName);
    }

    private short parseRoadSlot(ArpgObjectStruct arpg, String key, BlockHandle blockHandle, String constructName) {

        if (!arpg.has(key))
            return EngineSetting.REGISTRY_RESERVED_ID;

        if (blockHandle.getGeometry() != DynamicGeometryType.FULL)
            throwException("Construct \"" + constructName + "\" lays \"" + blockHandle.getBlockName()
                    + "\" in a block slot — only a whole block takes a slot, so every block an architecture lays "
                    + "there fits.");

        return architectureManager.registerBlockSlotName(arpg.get(key).getAsString(), constructName);
    }

    // Origin Parsing \\

    private int[] parseOrigin(ArpgObjectStruct arpg) {

        if (!arpg.has(WorldSetting.CONSTRUCT_KEY_ORIGIN))
            return new int[EngineSetting.AXIS_COUNT];

        return parseVector(arpg, WorldSetting.CONSTRUCT_KEY_ORIGIN);
    }

    // Palette Parsing \\

    private void parsePalette(ArpgObjectStruct arpg, String constructName) {

        key2PaletteEntry.clear();

        if (!ArpgUtility.hasObject(arpg, WorldSetting.CONSTRUCT_KEY_PALETTE))
            return;

        ArpgObjectStruct paletteArpg = arpg.getAsObject(WorldSetting.CONSTRUCT_KEY_PALETTE);

        for (String key : paletteArpg.keySet()) {

            if (key.length() != 1 || key.charAt(0) == WorldSetting.CONSTRUCT_LAYER_SKIP_CHARACTER)
                throwException("Construct \"" + constructName + "\" palette key \"" + key
                        + "\" must be a single character other than a space.");

            key2PaletteEntry.put(key, parseEntry(paletteArpg.getAsObject(key), constructName));
        }
    }

    private ConstructPaletteEntryStruct parseEntry(ArpgObjectStruct entry, String constructName) {

        boolean hasKey = entry.has(WorldSetting.CONSTRUCT_KEY_PALETTE);

        if (hasKey == entry.has(WorldSetting.CONSTRUCT_KEY_BLOCK))
            throwException("Construct \"" + constructName
                    + "\" entry must name exactly one of \"block\" or \"palette\".");

        if (hasKey) {

            String key = entry.get(WorldSetting.CONSTRUCT_KEY_PALETTE).getAsString();
            ConstructPaletteEntryStruct constructPaletteEntryStruct = key2PaletteEntry.get(key);

            if (constructPaletteEntryStruct == null)
                throwException("Construct \"" + constructName + "\" names palette key \"" + key
                        + "\", which its \"palette\" does not list.");

            return constructPaletteEntryStruct;
        }

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockName(ArpgUtility.validateString(entry,
                WorldSetting.CONSTRUCT_KEY_BLOCK));
        int mask = parseMask(entry, blockHandle, constructName);
        short coverage = parseCoverage(entry, blockHandle, constructName);
        short content = parseContent(entry, blockHandle, mask, constructName);

        return new ConstructPaletteEntryStruct(
                blockHandle,
                parseOrientation(entry, blockHandle, constructName),
                mask,
                coverage,
                content,
                parseBlockSlot(entry, blockHandle, coverage, content, constructName));
    }

    // Block Slot Parsing \\

    private short parseBlockSlot(
            ArpgObjectStruct entry,
            BlockHandle blockHandle,
            short coverage,
            short content,
            String constructName) {

        if (!entry.has(WorldSetting.CONSTRUCT_KEY_SLOT))
            return EngineSetting.REGISTRY_RESERVED_ID;

        if (blockHandle.getGeometry() != DynamicGeometryType.FULL || coverage != WorldSetting.COVERAGE_NONE
                || content != ContentSetting.CONTENT_NONE)
            throwException("Construct \"" + constructName + "\" lays \"" + blockHandle.getBlockName()
                    + "\" in a block slot — only a whole bare block, with no covering or content, takes a slot, "
                    + "so the block an architecture lays there fits every shape it is laid in.");

        return architectureManager.registerBlockSlotName(entry.get(WorldSetting.CONSTRUCT_KEY_SLOT).getAsString(),
                constructName);
    }

    // Layer Parsing \\

    private void parseLayers(ArpgObjectStruct arpg, String constructName, int[] origin) {

        if (!ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_LAYERS))
            return;

        for (ArpgElementStruct element : arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_LAYERS))
            parseLayer(element.getAsObject(), constructName, origin);
    }

    private void parseLayer(ArpgObjectStruct layer, String constructName, int[] origin) {

        int baseY = ArpgUtility.validateInt(layer, WorldSetting.CONSTRUCT_KEY_Y);
        int height = ArpgUtility.getInt(layer, WorldSetting.CONSTRUCT_KEY_HEIGHT, 1);
        ArpgArrayStruct rows = ArpgUtility.validateArray(layer, WorldSetting.CONSTRUCT_KEY_ROWS);

        if (height < 1)
            throwException("Construct \"" + constructName + "\" layer at y " + baseY + " has height " + height
                    + " — a layer covers at least one height.");

        for (int y = baseY; y < baseY + height; y++)
            for (int z = 0; z < rows.size(); z++)
                parseRow(rows.get(z).getAsString(), y, z, constructName, origin);
    }

    private void parseRow(String row, int y, int z, String constructName, int[] origin) {
        for (int x = 0; x < row.length(); x++) {

            char key = row.charAt(x);

            if (key == WorldSetting.CONSTRUCT_LAYER_SKIP_CHARACTER)
                continue;

            ConstructPaletteEntryStruct constructPaletteEntryStruct = key2PaletteEntry.get(String.valueOf(key));

            if (constructPaletteEntryStruct == null)
                throwException("Construct \"" + constructName + "\" layer at y " + y + " uses key '" + key
                        + "', which its \"palette\" does not list.");

            putBlock(x - origin[EngineSetting.AXIS_X], y - origin[EngineSetting.AXIS_Y], z
                    - origin[EngineSetting.AXIS_Z], constructPaletteEntryStruct, constructName);
        }
    }

    // Part Parsing \\

    private void parseParts(ArpgObjectStruct arpg, String constructName, int[] origin) {

        if (!ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_PARTS))
            return;

        for (ArpgElementStruct part : arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_PARTS)) {

            if (getPartChance(part.getAsObject(), constructName) < 1f)
                continue;

            parseLayers(part.getAsObject(), constructName, origin);
            parseBlocks(part.getAsObject(), constructName, origin);
        }
    }

    private float getPartChance(ArpgObjectStruct partArpg, String constructName) {

        float chance = ArpgUtility.getFloat(partArpg, WorldSetting.CONSTRUCT_KEY_CHANCE, 1f);

        if (chance <= 0f || chance > 1f)
            throwException("Construct \"" + constructName + "\" part \"chance\" " + chance
                    + " — a part is laid at a chance greater than 0 and no more than 1.");

        return chance;
    }

    private ObjectArrayList<ArpgObjectStruct> collectChancedParts(ArpgObjectStruct arpg, String constructName) {

        ObjectArrayList<ArpgObjectStruct> chancedPartsArpg = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_PARTS))
            return chancedPartsArpg;

        for (ArpgElementStruct part : arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_PARTS))
            if (getPartChance(part.getAsObject(), constructName) < 1f)
                chancedPartsArpg.add(part.getAsObject());

        if (chancedPartsArpg.size() > Long.SIZE)
            throwException("Construct \"" + constructName + "\" has " + chancedPartsArpg.size()
                    + " parts laid by chance — it may have at most " + Long.SIZE + ".");

        return chancedPartsArpg;
    }

    private int[] layChancedParts(
            ObjectArrayList<ArpgObjectStruct> chancedPartsArpg,
            String constructName,
            int[] origin) {

        int[] partEndBlocks = new int[chancedPartsArpg.size()];

        this.layingPosition2BlockIndex = partPosition2BlockIndex;

        for (int i = 0; i < partEndBlocks.length; i++) {

            partPosition2BlockIndex.clear();
            parseLayers(chancedPartsArpg.get(i), constructName, origin);
            parseBlocks(chancedPartsArpg.get(i), constructName, origin);
            partEndBlocks[i] = blockIDs.size();
        }

        return partEndBlocks;
    }

    private ConstructPartStruct[] buildParts(
            ObjectArrayList<ArpgObjectStruct> chancedPartsArpg,
            int certainBlockCount,
            int[] partEndBlocks,
            String constructName,
            ObjectArrayList<FurnishingSlotStruct> furnishings,
            ObjectArrayList<ConstructSpawnStruct> spawns) {

        ConstructPartStruct[] parts = new ConstructPartStruct[partEndBlocks.length];

        for (int i = 0; i < parts.length; i++) {

            int firstFurnishing = furnishings.size();
            int firstSpawn = spawns.size();

            parsePartContents(chancedPartsArpg.get(i), constructName, furnishings, spawns);

            parts[i] = new ConstructPartStruct(
                    getPartChance(chancedPartsArpg.get(i), constructName),
                    i == 0 ? certainBlockCount : partEndBlocks[i - 1], partEndBlocks[i],
                    firstFurnishing, furnishings.size(),
                    firstSpawn, spawns.size());
        }

        return parts;
    }

    private void parsePartContents(
            ArpgObjectStruct partArpg,
            String constructName,
            ObjectArrayList<FurnishingSlotStruct> furnishings,
            ObjectArrayList<ConstructSpawnStruct> spawns) {

        furnishings.addAll(FurnishingArpgUtility.parseSlots(
                partArpg, WorldSetting.CONSTRUCT_KEY_FURNISHINGS, constructName, furnishingManager, lootTableManager,
                fillingManager));
        spawns.addAll(parseSpawns(partArpg, constructName));
    }

    // Drawing Parsing \\

    private void layDrawing(ArpgObjectStruct arpg, String constructName, int[] origin) {

        if (!ArpgUtility.hasObject(arpg, WorldSetting.CONSTRUCT_KEY_DRAWING))
            return;

        ArpgObjectStruct drawingArpg = arpg.getAsObject(WorldSetting.CONSTRUCT_KEY_DRAWING);

        parseDrawingMaterials(ArpgUtility.validateObject(drawingArpg, WorldSetting.CONSTRUCT_KEY_MATERIALS),
                constructName);

        Long2IntOpenHashMap block2Octants = constructDrawingBranch.lay(
                drawingArpg, constructName, RegistryUtility.toNameSeed(constructName));
        LongIterator blocks = block2Octants.keySet().iterator();

        while (blocks.hasNext()) {

            long block = blocks.nextLong();
            int octants = block2Octants.get(block);
            int code = ConstructDrawingRole.VALUES.length + 1;
            int mask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;

            for (int octant = 0; octant < GeometrySetting.SUB_BLOCK_OCTANT_COUNT; octant++) {

                int octantCode = (octants >>> (octant * WorldSetting.CONSTRUCT_DRAWING_ROLE_BITS))
                        & WorldSetting.CONSTRUCT_DRAWING_ROLE_MASK;

                if (octantCode == 0)
                    continue;

                mask |= SubBlockUtility.getOctantBit(octant);
                code = Math.min(code, octantCode);
            }

            putBlock(
                    Coordinate3Long.unpackX(block) - origin[EngineSetting.AXIS_X],
                    Coordinate3Long.unpackY(block) - origin[EngineSetting.AXIS_Y],
                    Coordinate3Long.unpackZ(block) - origin[EngineSetting.AXIS_Z],
                    resolveDrawingEntry(code, mask, constructDrawingBranch.getFacing(block, code), constructName),
                    constructName);
        }
    }

    private void parseDrawingMaterials(ArpgObjectStruct materialsArpg, String constructName) {

        Arrays.fill(drawingMaterials, null);

        for (int code = 0; code < drawingEntries.length; code++)
            Arrays.fill(drawingEntries[code], null);

        for (ConstructDrawingRole role : ConstructDrawingRole.VALUES) {

            if (!ArpgUtility.hasObject(materialsArpg, role.getKey()))
                continue;

            ConstructPaletteEntryStruct constructPaletteEntryStruct =
                    parseEntry(materialsArpg.getAsObject(role.getKey()), constructName);

            if (constructPaletteEntryStruct.getBlockHandle().getGeometry() != DynamicGeometryType.FULL
                    || constructPaletteEntryStruct.getCoverage() != WorldSetting.COVERAGE_NONE
                    || constructPaletteEntryStruct.getContent() != ContentSetting.CONTENT_NONE)
                throwException("Construct \"" + constructName + "\" draws its " + role.getKey() + " in \""
                        + constructPaletteEntryStruct.getBlockHandle().getBlockName()
                        + "\" — a drawing's material is a whole bare "
                        + "block of full geometry.");

            drawingMaterials[role.getCode()] = constructPaletteEntryStruct;
        }

        if (drawingMaterials[ConstructDrawingRole.PARTITION.getCode()] == null)
            drawingMaterials[ConstructDrawingRole.PARTITION.getCode()] =
                    drawingMaterials[ConstructDrawingRole.WALL.getCode()];
    }

    private ConstructPaletteEntryStruct resolveDrawingEntry(int code, int mask, int facing, String constructName) {

        int entry = mask * WorldSetting.CONSTRUCT_DRAWING_FACING_STATES + facing;
        ConstructPaletteEntryStruct constructPaletteEntryStruct = drawingEntries[code][entry];

        if (constructPaletteEntryStruct != null)
            return constructPaletteEntryStruct;

        ConstructPaletteEntryStruct materialConstructPaletteEntryStruct = drawingMaterials[code];

        if (materialConstructPaletteEntryStruct == null)
            throwException("Construct \"" + constructName + "\" draws a "
                    + ConstructDrawingRole.fromCode(code).getKey() + " but its drawing's \"materials\" name none.");

        BlockHandle blockHandle = materialConstructPaletteEntryStruct.getBlockHandle();
        short orientation = facing == WorldSetting.CONSTRUCT_DRAWING_FACING_NONE
                || blockHandle.getRotationType() != BlockRotationType.CARDINAL
                ? materialConstructPaletteEntryStruct.getOrientation()
                : ConstructPlacementUtility.encodeOrientation(Direction3Vector.UP, facing - 1);

        constructPaletteEntryStruct = new ConstructPaletteEntryStruct(
                blockHandle,
                orientation,
                mask,
                materialConstructPaletteEntryStruct.getCoverage(),
                materialConstructPaletteEntryStruct.getContent(),
                materialConstructPaletteEntryStruct.getBlockSlotID());
        drawingEntries[code][entry] = constructPaletteEntryStruct;

        return constructPaletteEntryStruct;
    }

    // Block Parsing \\

    private void clearBlocks() {

        offsetX.clear();
        offsetY.clear();
        offsetZ.clear();
        blockIDs.clear();
        blockOrientations.clear();
        blockMasks.clear();
        blockCoverages.clear();
        blockContents.clear();
        blockGeometry.clear();
        blockSlotIDs.clear();
        position2BlockIndex.clear();
        this.layingPosition2BlockIndex = position2BlockIndex;
    }

    private void parseBlocks(ArpgObjectStruct arpg, String constructName, int[] origin) {

        if (!ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_BLOCKS))
            return;

        for (ArpgElementStruct element : arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_BLOCKS))
            parseBlockEntry(element.getAsObject(), constructName, origin);
    }

    private void parseBlockEntry(ArpgObjectStruct entry, String constructName, int[] origin) {

        ConstructPaletteEntryStruct constructPaletteEntryStruct = parseEntry(entry, constructName);

        boolean hasPosition = entry.has(WorldSetting.CONSTRUCT_KEY_POSITION);
        boolean hasBox = entry.has(WorldSetting.CONSTRUCT_KEY_FROM) || entry.has(WorldSetting.CONSTRUCT_KEY_TO);

        if (hasPosition == hasBox)
            throwException("Construct \"" + constructName + "\" block entry \""
                    + constructPaletteEntryStruct.getBlockHandle().getBlockName()
                    + "\" must declare either \"position\" or both \"from\" and \"to\" — not both, not neither.");

        if (hasPosition) {
            int[] position = parseVector(entry, WorldSetting.CONSTRUCT_KEY_POSITION);

            putBlock(position[EngineSetting.AXIS_X] - origin[EngineSetting.AXIS_X], position[EngineSetting.AXIS_Y]
                    - origin[EngineSetting.AXIS_Y], position[EngineSetting.AXIS_Z] - origin[EngineSetting.AXIS_Z],
                    constructPaletteEntryStruct, constructName);
            return;
        }

        int[] from = parseVector(entry, WorldSetting.CONSTRUCT_KEY_FROM);
        int[] to = parseVector(entry, WorldSetting.CONSTRUCT_KEY_TO);

        parseBlockBox(from, to, origin, constructPaletteEntryStruct, constructName);
    }

    private void parseBlockBox(
            int[] from,
            int[] to,
            int[] origin,
            ConstructPaletteEntryStruct constructPaletteEntryStruct,
            String constructName) {

        int minX = Math.min(from[EngineSetting.AXIS_X], to[EngineSetting.AXIS_X]) - origin[EngineSetting.AXIS_X];
        int maxX = Math.max(from[EngineSetting.AXIS_X], to[EngineSetting.AXIS_X]) - origin[EngineSetting.AXIS_X];
        int minY = Math.min(from[EngineSetting.AXIS_Y], to[EngineSetting.AXIS_Y]) - origin[EngineSetting.AXIS_Y];
        int maxY = Math.max(from[EngineSetting.AXIS_Y], to[EngineSetting.AXIS_Y]) - origin[EngineSetting.AXIS_Y];
        int minZ = Math.min(from[EngineSetting.AXIS_Z], to[EngineSetting.AXIS_Z]) - origin[EngineSetting.AXIS_Z];
        int maxZ = Math.max(from[EngineSetting.AXIS_Z], to[EngineSetting.AXIS_Z]) - origin[EngineSetting.AXIS_Z];

        long volume = ((long) maxX - minX + 1) * ((long) maxY - minY + 1) * ((long) maxZ - minZ + 1);

        if (volume > WorldSetting.CONSTRUCT_MAX_BLOCK_COUNT)
            throwException("Construct \"" + constructName + "\" box of \""
                    + constructPaletteEntryStruct.getBlockHandle().getBlockName()
                    + "\" covers " + volume + " blocks, which exceeds the construct limit of "
                    + WorldSetting.CONSTRUCT_MAX_BLOCK_COUNT + ".");

        for (int y = minY; y <= maxY; y++)
            for (int z = minZ; z <= maxZ; z++)
                for (int x = minX; x <= maxX; x++)
                    putBlock(x, y, z, constructPaletteEntryStruct, constructName);
    }

    private void putBlock(
            int x,
            int y,
            int z,
            ConstructPaletteEntryStruct constructPaletteEntryStruct,
            String constructName) {

        validateExtent(x, constructName);
        validateExtent(y, constructName);
        validateExtent(z, constructName);

        BlockHandle blockHandle = constructPaletteEntryStruct.getBlockHandle();
        long position = Coordinate3Long.pack(x, y, z);
        int index = layingPosition2BlockIndex.get(position);

        if (index != EngineSetting.INDEX_NOT_FOUND) {
            blockIDs.set(index, blockHandle.getBlockID());
            blockOrientations.set(index, constructPaletteEntryStruct.getOrientation());
            blockMasks.set(index, (byte) constructPaletteEntryStruct.getMask());
            blockCoverages.set(index, constructPaletteEntryStruct.getCoverage());
            blockContents.set(index, constructPaletteEntryStruct.getContent());
            blockGeometry.set(index, blockHandle.getGeometry());
            blockSlotIDs.set(index, constructPaletteEntryStruct.getBlockSlotID());
            return;
        }

        if (blockIDs.size() >= WorldSetting.CONSTRUCT_MAX_BLOCK_COUNT)
            throwException("Construct \"" + constructName + "\" declares more than "
                    + WorldSetting.CONSTRUCT_MAX_BLOCK_COUNT + " blocks.");

        layingPosition2BlockIndex.put(position, blockIDs.size());

        offsetX.add(x);
        offsetY.add(y);
        offsetZ.add(z);
        blockIDs.add(blockHandle.getBlockID());
        blockOrientations.add(constructPaletteEntryStruct.getOrientation());
        blockMasks.add((byte) constructPaletteEntryStruct.getMask());
        blockCoverages.add(constructPaletteEntryStruct.getCoverage());
        blockContents.add(constructPaletteEntryStruct.getContent());
        blockGeometry.add(blockHandle.getGeometry());
        blockSlotIDs.add(constructPaletteEntryStruct.getBlockSlotID());
    }

    private void validateExtent(int offset, String constructName) {
        if (Math.abs(offset) > WorldSetting.CONSTRUCT_MAX_EXTENT_BLOCKS)
            throwException("Construct \"" + constructName + "\" places a block " + offset
                    + " blocks from its origin — every block must lie within "
                    + WorldSetting.CONSTRUCT_MAX_EXTENT_BLOCKS + " blocks of the origin on each axis.");
    }

    // Orientation Parsing \\

    private short parseOrientation(ArpgObjectStruct entry, BlockHandle blockHandle, String constructName) {

        int spinCount = WorldSetting.CONSTRUCT_ORIENTATION_SPIN_COUNT;

        if (blockHandle.getRotationType() == BlockRotationType.NONE)
            return WorldSetting.DEFAULT_BLOCK_ORIENTATION;

        Direction3Vector facing = entry.has(WorldSetting.CONSTRUCT_KEY_FACING)
                ? parseFacing(entry.get(WorldSetting.CONSTRUCT_KEY_FACING).getAsString(), constructName)
                : Direction3Vector.VALUES[WorldSetting.DEFAULT_BLOCK_ORIENTATION / spinCount];

        int spin = ArpgUtility.getInt(entry, WorldSetting.CONSTRUCT_KEY_SPIN,
                WorldSetting.DEFAULT_BLOCK_ORIENTATION % spinCount);

        if (spin < 0 || spin >= spinCount)
            throwException("Construct \"" + constructName + "\" block \"" + blockHandle.getBlockName()
                    + "\" has spin " + spin + " — spin must be between 0 and " + (spinCount - 1) + ".");

        return ConstructPlacementUtility.encodeOrientation(facing, spin);
    }

    private Direction3Vector parseFacing(String raw, String constructName) {
        try {
            return Direction3Vector.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            return throwException("Construct \"" + constructName + "\" has invalid facing \"" + raw
                    + "\" — expected NORTH, EAST, SOUTH, WEST, UP, or DOWN.", e);
        }
    }

    // Coverage Parsing \\

    private short parseCoverage(ArpgObjectStruct entry, BlockHandle blockHandle, String constructName) {

        String coveringName = ArpgUtility.getString(entry, WorldSetting.CONSTRUCT_KEY_COVERING,
                WorldSetting.CONSTRUCT_COVERING_NONE);

        if (coveringName.equals(WorldSetting.CONSTRUCT_COVERING_NONE)) {

            if (entry.has(WorldSetting.CONSTRUCT_KEY_COVERAGE))
                throwException("Construct \"" + constructName + "\" block \"" + blockHandle.getBlockName()
                        + "\" declares a \"coverage\" level but names no \"covering\".");

            return WorldSetting.COVERAGE_NONE;
        }

        return coveringManager.resolveCoverage(
                coveringName,
                ArpgUtility.getInt(entry, WorldSetting.CONSTRUCT_KEY_COVERAGE, WorldSetting.COVERAGE_LEVEL_MAX),
                blockHandle.getBlockID(),
                constructName);
    }

    // Content Parsing \\

    private short parseContent(ArpgObjectStruct entry, BlockHandle blockHandle, int mask, String constructName) {

        String contentName = ArpgUtility.getString(entry, WorldSetting.CONSTRUCT_KEY_CONTENT,
                WorldSetting.CONSTRUCT_CONTENT_NONE);

        if (contentName.equals(WorldSetting.CONSTRUCT_CONTENT_NONE))
            return ContentSetting.CONTENT_NONE;

        if (mask != GeometrySetting.SUB_BLOCK_MASK_FULL)
            throwException("Construct \"" + constructName + "\" block \"" + blockHandle.getBlockName()
                    + "\" holds content \"" + contentName + "\" but is laid as sub-blocks — only a whole block "
                    + "holds a content.");

        return contentManager.resolveContent(contentName, blockHandle.getBlockID(), constructName);
    }

    // Mask Parsing \\

    private int parseMask(ArpgObjectStruct entry, BlockHandle blockHandle, String constructName) {

        boolean hasShape = entry.has(WorldSetting.CONSTRUCT_KEY_SHAPE);
        boolean hasMask = entry.has(WorldSetting.CONSTRUCT_KEY_MASK);

        if (hasShape && hasMask)
            throwException("Construct \"" + constructName + "\" block \"" + blockHandle.getBlockName()
                    + "\" declares both \"shape\" and \"mask\" — name one.");

        int mask = hasShape
                ? ArpgUtility.getEnum(entry, WorldSetting.CONSTRUCT_KEY_SHAPE, SubBlockShape.class,
                SubBlockShape.FULL).getMask()
                : ArpgUtility.getInt(entry, WorldSetting.CONSTRUCT_KEY_MASK, GeometrySetting.SUB_BLOCK_MASK_FULL);

        if (mask <= GeometrySetting.SUB_BLOCK_MASK_EMPTY || mask > GeometrySetting.SUB_BLOCK_MASK_FULL)
            throwException("Construct \"" + constructName + "\" block \"" + blockHandle.getBlockName()
                    + "\" has mask " + mask + " — a mask fills from 1 to " + GeometrySetting.SUB_BLOCK_MASK_FULL
                    + " octants' bits; lay air to empty a cell.");

        if (SubBlockUtility.isSubdivided(mask) && blockHandle.getGeometry() != DynamicGeometryType.FULL)
            throwException("Construct \"" + constructName + "\" block \"" + blockHandle.getBlockName()
                    + "\" is partial, but only a FULL-geometry block can be laid as sub-blocks.");

        return mask;
    }

    // Front Parsing \\

    private Direction3Vector parseFront(ArpgObjectStruct arpg, String constructName) {

        Direction3Vector front = ArpgUtility.getEnum(arpg, WorldSetting.CONSTRUCT_KEY_FRONT, Direction3Vector.class,
                Direction3Vector.NORTH);

        if (front.y != 0)
            throwException("Construct \"" + constructName + "\" \"front\" must be NORTH, EAST, SOUTH, or WEST.");

        return front;
    }

    // Footprint \\

    private void buildFootprint(
            int certainBlockCount,
            int minOffsetX,
            int minOffsetZ,
            int width,
            int yOffsetBlocks,
            boolean[] footprint,
            boolean[] footprintGrounded,
            int[] topOffsetY,
            int[] topColors,
            int[] sideColors) {

        Arrays.fill(topOffsetY, WorldSetting.CONSTRUCT_FOOTPRINT_EMPTY);

        int[] lowOffsetY = new int[topOffsetY.length];

        Arrays.fill(lowOffsetY, Integer.MAX_VALUE);

        for (int i = 0; i < certainBlockCount; i++) {

            int column = (offsetZ.getInt(i) - minOffsetZ) * width + offsetX.getInt(i) - minOffsetX;

            footprint[column] = true;
            footprintGrounded[column] |= offsetY.getInt(i) + yOffsetBlocks < 0;

            BlockHandle blockHandle = resolveVisibleBlock(i);

            if (blockHandle == null)
                continue;

            int y = offsetY.getInt(i);

            lowOffsetY[column] = Math.min(lowOffsetY[column], y);

            if (y <= topOffsetY[column])
                continue;

            topOffsetY[column] = y;
            topColors[column] = coveringManager.resolveCoveredColor(
                    contentManager.resolveContentColor(
                            blockHandle.getMapColorForFace(Direction3Vector.UP), blockContents.getShort(i)),
                    blockCoverages.getShort(i),
                    EngineSetting.PACKED_COLOR_WHITE,
                    false);
        }

        for (int column = 0; column < topOffsetY.length; column++)
            if (topOffsetY[column] != WorldSetting.CONSTRUCT_FOOTPRINT_EMPTY)
                sideColors[column] = resolveSideColor(
                        minOffsetX + column % width, minOffsetZ + column / width,
                        lowOffsetY[column], topOffsetY[column], topColors[column]);
    }

    private int resolveSideColor(int x, int z, int lowY, int topY, int topColor) {

        for (int y = (lowY + topY) / EngineSetting.HALVES_PER_WHOLE; y >= lowY; y--) {

            int index = position2BlockIndex.get(Coordinate3Long.pack(x, y, z));

            if (index == EngineSetting.INDEX_NOT_FOUND)
                continue;

            BlockHandle blockHandle = resolveVisibleBlock(index);

            if (blockHandle != null)
                return blockHandle.getMapColorForFace(Direction3Vector.NORTH);
        }

        return topColor;
    }

    private BlockHandle resolveVisibleBlock(int index) {

        DynamicGeometryType geometry = blockGeometry.get(index);

        if (geometry == DynamicGeometryType.NONE || geometry == DynamicGeometryType.LIQUID)
            return null;

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(blockIDs.getShort(index));

        return blockHandle.hasMapColor() ? blockHandle : null;
    }

    // Foundation Parsing \\

    private short parseFoundationBlockID(ArpgObjectStruct arpg, String constructName) {
        return blockManager.getSolidBlockHandleFromBlockName(
                arpg.get(WorldSetting.CONSTRUCT_KEY_FOUNDATION_BLOCK).getAsString(), constructName).getBlockID();
    }

    // Rules Parsing \\

    private ConstructRulesStruct parseRules(ArpgObjectStruct arpg, String constructName) {

        ArpgObjectStruct rulesArpg = arpg.has(WorldSetting.CONSTRUCT_KEY_RULES)
                ? arpg.getAsObject(WorldSetting.CONSTRUCT_KEY_RULES) : new ArpgObjectStruct();

        ShortOpenHashSet biomeIDs = parseBiomes(rulesArpg);
        ConstructSurfaceType surfaceType = parseSurfaceType(rulesArpg, constructName);

        int minGroundHeightBlocks = ArpgUtility.getInt(
                rulesArpg, WorldSetting.CONSTRUCT_KEY_MIN_GROUND_HEIGHT_BLOCKS, WorldSetting.TERRAIN_MIN_HEIGHT_BLOCKS);
        int maxGroundHeightBlocks = ArpgUtility.getInt(
                rulesArpg, WorldSetting.CONSTRUCT_KEY_MAX_GROUND_HEIGHT_BLOCKS, WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS);

        if (minGroundHeightBlocks > maxGroundHeightBlocks)
            throwException("Construct \"" + constructName + "\" \"min_ground_height_blocks\" ("
                    + minGroundHeightBlocks + ") exceeds \"max_ground_height_blocks\" ("
                    + maxGroundHeightBlocks + ").");

        boolean slopeLimited = rulesArpg.has(WorldSetting.CONSTRUCT_KEY_MAX_SLOPE_BLOCKS);
        int maxSlopeBlocks = slopeLimited
                ? rulesArpg.get(WorldSetting.CONSTRUCT_KEY_MAX_SLOPE_BLOCKS).getAsInt()
                : WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS - WorldSetting.TERRAIN_MIN_HEIGHT_BLOCKS;

        if (maxSlopeBlocks < 0)
            throwException("Construct \"" + constructName + "\" \"max_slope_blocks\" must not be negative.");

        return new ConstructRulesStruct(
                biomeIDs, surfaceType,
                minGroundHeightBlocks, maxGroundHeightBlocks,
                maxSlopeBlocks, slopeLimited);
    }

    private ShortOpenHashSet parseBiomes(ArpgObjectStruct rulesArpg) {

        ShortOpenHashSet biomeIDs = new ShortOpenHashSet();

        if (!rulesArpg.has(WorldSetting.CONSTRUCT_KEY_BIOMES))
            return biomeIDs;

        for (ArpgElementStruct element : rulesArpg.getAsArray(WorldSetting.CONSTRUCT_KEY_BIOMES))
            biomeIDs.add(biomeManager.getBiomeIDFromBiomeName(element.getAsString()));

        return biomeIDs;
    }

    private ConstructSurfaceType parseSurfaceType(ArpgObjectStruct rulesArpg, String constructName) {

        if (!rulesArpg.has(WorldSetting.CONSTRUCT_KEY_SURFACE))
            return ConstructSurfaceType.ANY;

        String raw = rulesArpg.get(WorldSetting.CONSTRUCT_KEY_SURFACE).getAsString();

        try {
            return ConstructSurfaceType.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            return throwException("Construct \"" + constructName + "\" has invalid surface \"" + raw
                    + "\" — expected LAND, UNDERWATER, ANY, or CAVE.", e);
        }
    }

    // Frequency Parsing \\

    private ConstructFrequencyStruct parseFrequency(ArpgObjectStruct arpg, String constructName) {

        if (!arpg.has(WorldSetting.CONSTRUCT_KEY_FREQUENCY))
            return null;

        ArpgObjectStruct frequencyArpg = arpg.getAsObject(WorldSetting.CONSTRUCT_KEY_FREQUENCY);

        float chance = ArpgUtility.validateFloat(frequencyArpg, WorldSetting.CONSTRUCT_KEY_CHANCE);
        int spacingBlocks = ArpgUtility.validateInt(frequencyArpg, WorldSetting.CONSTRUCT_KEY_SPACING_BLOCKS);
        int separationBlocks = ArpgUtility.getInt(
                frequencyArpg, WorldSetting.CONSTRUCT_KEY_SEPARATION_BLOCKS,
                WorldSetting.DEFAULT_CONSTRUCT_SEPARATION_BLOCKS);
        boolean randomRotation = ArpgUtility.getBoolean(frequencyArpg, WorldSetting.CONSTRUCT_KEY_RANDOM_ROTATION,
                false);

        if (chance <= 0f || chance > 1f)
            throwException("Construct \"" + constructName + "\" frequency \"chance\" " + chance
                    + " — chance must be greater than 0 and no more than 1.");

        if (spacingBlocks <= 0)
            throwException("Construct \"" + constructName + "\" frequency \"spacing_blocks\" must be greater than 0.");

        if (separationBlocks < 0 || separationBlocks >= spacingBlocks)
            throwException("Construct \"" + constructName + "\" frequency \"separation_blocks\" " + separationBlocks
                    + " — separation must be at least 0 and less than spacing_blocks (" + spacingBlocks + ").");

        return new ConstructFrequencyStruct(chance, spacingBlocks, separationBlocks, randomRotation);
    }

    // Fixed Placement Parsing \\

    private ObjectArrayList<ConstructFixedPlacementStruct> parseFixedPlacements(
            ArpgObjectStruct arpg,
            String constructName) {

        ObjectArrayList<ConstructFixedPlacementStruct> fixedPlacements = new ObjectArrayList<>();

        if (!arpg.has(WorldSetting.CONSTRUCT_KEY_FIXED_PLACEMENTS))
            return fixedPlacements;

        for (ArpgElementStruct element : arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_FIXED_PLACEMENTS))
            fixedPlacements.add(parseFixedPlacement(element.getAsObject(), constructName));

        return fixedPlacements;
    }

    private ConstructFixedPlacementStruct parseFixedPlacement(ArpgObjectStruct entry, String constructName) {

        int worldX = ArpgUtility.validateInt(entry, WorldSetting.CONSTRUCT_KEY_X);
        int worldZ = ArpgUtility.validateInt(entry, WorldSetting.CONSTRUCT_KEY_Z);
        boolean hasWorldY = entry.has(WorldSetting.CONSTRUCT_KEY_Y);
        int worldY = hasWorldY ? entry.get(WorldSetting.CONSTRUCT_KEY_Y).getAsInt() : 0;
        int quarterTurns = ArpgUtility.getInt(entry, WorldSetting.CONSTRUCT_KEY_ROTATION, 0);
        boolean enforceRules = ArpgUtility.getBoolean(entry, WorldSetting.CONSTRUCT_KEY_ENFORCE_RULES, false);

        int worldHeightBlocks = EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE;

        if (hasWorldY && (worldY < 0 || worldY >= worldHeightBlocks))
            throwException("Construct \"" + constructName + "\" fixed placement at (" + worldX + ", " + worldZ
                    + ") has y " + worldY + " — y must be between 0 and " + (worldHeightBlocks - 1) + ".");

        if (quarterTurns < 0 || quarterTurns >= WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT)
            throwException("Construct \"" + constructName + "\" fixed placement at (" + worldX + ", " + worldZ
                    + ") has rotation " + quarterTurns + " — rotation must be between 0 and "
                    + (WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT - 1) + " clockwise quarter turns.");

        return new ConstructFixedPlacementStruct(worldX, worldZ, worldY, hasWorldY, quarterTurns, enforceRules);
    }

    // Floor \\

    private void buildFloorCells(int certainBlockCount, ObjectArrayList<FurnishingSlotStruct> furnishings) {

        int maxOffsetY = max(offsetY);

        floorCellX.clear();
        floorCellY.clear();
        floorCellZ.clear();
        furnishedCells.clear();
        passageCells.clear();

        for (int i = 0; i < furnishings.size(); i++)
            addFurnishedCells(furnishings.get(i));

        for (int i = certainBlockCount; i < blockIDs.size(); i++)
            if (blockGeometry.get(i) != DynamicGeometryType.NONE)
                furnishedCells.add(Coordinate3Long.pack(offsetX.getInt(i), offsetY.getInt(i), offsetZ.getInt(i)));

        for (int i = 0; i < certainBlockCount; i++) {

            int x = offsetX.getInt(i);
            int y = offsetY.getInt(i) + 1;
            int z = offsetZ.getInt(i);

            if (blockGeometry.get(i) == DynamicGeometryType.PARTIAL && isOpen(x, y, z))
                passageCells.add(Coordinate3Long.pack(x, y - 1, z));

            if (blockGeometry.get(i) != DynamicGeometryType.FULL || !isOpen(x, y, z) || !isOpen(x, y + 1, z)
                    || furnishedCells.contains(Coordinate3Long.pack(x, y, z))
                    || furnishedCells.contains(Coordinate3Long.pack(x, y + 1, z))
                    || !isRoofed(x, y + WorldSetting.CONSTRUCT_FLOOR_HEADROOM_BLOCKS, z, maxOffsetY))
                continue;

            floorCellX.add(x);
            floorCellY.add(y);
            floorCellZ.add(z);
        }
    }

    // Dwellings \\

    private ConstructDwellingStruct[] buildDwellings(
            ArpgObjectStruct arpg,
            String constructName,
            int[] origin,
            short householdNpcID) {

        if (!ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_DWELLINGS)) {

            requireFloor(constructName, 0, householdNpcID, floorCellX.size());
            return new ConstructDwellingStruct[] { new ConstructDwellingStruct(
                    0, householdNpcID, 0, WorldSetting.CONSTRUCT_TEACHER_NONE, WorldSetting.CONSTRUCT_DWELLING_MIN,
                    WorldSetting.CONSTRUCT_DWELLING_END, 0, floorCellX.size(), sortSpareCells(0, floorCellX.size())) };
        }

        ArpgArrayStruct dwellingsArpg = arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_DWELLINGS);
        ConstructDwellingStruct[] dwellings = new ConstructDwellingStruct[dwellingsArpg.size()];
        int sorted = 0;

        for (int i = 0; i < dwellings.length; i++) {

            ArpgObjectStruct dwellingArpg = dwellingsArpg.get(i).getAsObject();
            short npcID = parseHousehold(dwellingArpg, householdNpcID);
            int[] from = parseVector(dwellingArpg, WorldSetting.CONSTRUCT_KEY_FROM);
            int[] to = parseVector(dwellingArpg, WorldSetting.CONSTRUCT_KEY_TO);

            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {
                from[axis] -= origin[axis];
                to[axis] += 1 - origin[axis];
            }

            int end = sortFloorCells(from, to, sorted);

            requireFloor(constructName, i, npcID, end - sorted);
            dwellings[i] = new ConstructDwellingStruct(
                    i, npcID,
                    ArpgUtility.getInt(dwellingArpg, WorldSetting.CONSTRUCT_KEY_STUDENTS, 0),
                    resolveTeacher(dwellingArpg, constructName, dwellings.length), from, to, sorted, end - sorted,
                    sortSpareCells(sorted, end));
            sorted = end;
        }

        return dwellings;
    }

    private int resolveTeacher(ArpgObjectStruct dwellingArpg, String constructName, int dwellingCount) {

        int teacherNumber = ArpgUtility.getInt(
                dwellingArpg, WorldSetting.CONSTRUCT_KEY_TEACHER, WorldSetting.CONSTRUCT_TEACHER_NONE);

        if (teacherNumber < 0 || teacherNumber >= dwellingCount)
            throwException("Construct \"" + constructName + "\" has a class taught from dwelling " + teacherNumber
                    + " — it has only " + dwellingCount + ".");

        return teacherNumber;
    }

    private short parseHousehold(ArpgObjectStruct arpg, short fallbackNpcID) {

        String npcName = ArpgUtility.getString(arpg, WorldSetting.CONSTRUCT_KEY_HOUSEHOLD,
                WorldSetting.CONSTRUCT_HOUSEHOLD_NONE);

        return npcName.isEmpty() ? fallbackNpcID : npcManager.getNpcIDFromNpcName(npcName);
    }

    private int sortFloorCells(int[] min, int[] end, int sorted) {

        for (int i = sorted; i < floorCellX.size(); i++)
            if (isBetween(floorCellX.getInt(i), min, end, EngineSetting.AXIS_X)
                    && isBetween(floorCellY.getInt(i), min, end, EngineSetting.AXIS_Y)
                    && isBetween(floorCellZ.getInt(i), min, end, EngineSetting.AXIS_Z)) {
                swap(floorCellX, i, sorted);
                swap(floorCellY, i, sorted);
                swap(floorCellZ, i, sorted);
                sorted++;
            }

        return sorted;
    }

    private int sortSpareCells(int first, int end) {
        return constructWalkwayBranch.sortSpareCells(floorCellX, floorCellY, floorCellZ, first, end, passageCells);
    }

    private static boolean isBetween(int value, int[] min, int[] end, int axis) {
        return value >= min[axis] && value < end[axis];
    }

    private void swap(IntArrayList values, int first, int second) {
        values.set(first, values.set(second, values.getInt(first)));
    }

    private void requireFloor(String constructName, int number, short npcID, int count) {
        if (npcID != EngineSetting.REGISTRY_RESERVED_ID && count == 0)
            throwException("Construct \"" + constructName + "\" is a home but its dwelling " + number
                    + " has no floor cell — a home needs a whole block to stand on under a roof, with headroom.");
    }

    private void addFurnishedCells(FurnishingSlotStruct furnishingSlotStruct) {

        ItemDefinitionHandle[] itemDefinitionHandles = furnishingManager.getFurnishingHandleFromFurnishingID(
                furnishingSlotStruct.getFurnishingID()).getItems();
        int orientation = furnishingSlotStruct.getOrientation();

        for (int i = 0; i < itemDefinitionHandles.length; i++) {

            ItemShapeStruct itemShapeStruct = itemDefinitionHandles[i].getShape();

            if (itemShapeStruct.getSizeY() <= WorldSetting.CONSTRUCT_FLOOR_TREAD_SUB_VOXELS)
                continue;

            int maxX = toShapeMaxBlock(
                    itemShapeStruct, orientation, EngineSetting.AXIS_X, furnishingSlotStruct.getCornerX());
            int maxY = toShapeMaxBlock(
                    itemShapeStruct, orientation, EngineSetting.AXIS_Y, furnishingSlotStruct.getCornerY());
            int maxZ = toShapeMaxBlock(
                    itemShapeStruct, orientation, EngineSetting.AXIS_Z, furnishingSlotStruct.getCornerZ());
            int minY = toShapeMinBlock(
                    itemShapeStruct, orientation, EngineSetting.AXIS_Y, furnishingSlotStruct.getCornerY());
            int minZ = toShapeMinBlock(
                    itemShapeStruct, orientation, EngineSetting.AXIS_Z, furnishingSlotStruct.getCornerZ());

            for (int x = toShapeMinBlock(itemShapeStruct, orientation, EngineSetting.AXIS_X,
                    furnishingSlotStruct.getCornerX()); x <= maxX; x++)
                for (int y = minY; y <= maxY; y++)
                    for (int z = minZ; z <= maxZ; z++)
                        addFurnishedCell(x, y, z, itemDefinitionHandles[i].getHandAction() != null);
        }
    }

    private void addFurnishedCell(int x, int y, int z, boolean opens) {

        long cell = Coordinate3Long.pack(x, y, z);

        furnishedCells.add(cell);

        if (opens)
            passageCells.add(cell);
    }

    private int toShapeMinBlock(ItemShapeStruct itemShapeStruct, int orientation, int axis, int corner) {
        return Math.floorDiv(corner + itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, axis),
                EngineSetting.SUB_VOXEL_RESOLUTION);
    }

    private int toShapeMaxBlock(ItemShapeStruct itemShapeStruct, int orientation, int axis, int corner) {
        return Math.floorDiv(corner + itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, axis),
                EngineSetting.SUB_VOXEL_RESOLUTION);
    }

    private boolean isOpen(int x, int y, int z) {

        int index = position2BlockIndex.get(Coordinate3Long.pack(x, y, z));

        return index == EngineSetting.INDEX_NOT_FOUND || blockGeometry.get(index) == DynamicGeometryType.NONE;
    }

    private boolean isRoofed(int x, int fromY, int z, int maxOffsetY) {

        for (int y = fromY; y <= maxOffsetY; y++)
            if (!isOpen(x, y, z))
                return true;

        return false;
    }

    // Weather \\

    private int[] buildExposedBlocks(
            int certainBlockCount,
            int minOffsetX,
            int minOffsetZ,
            int width,
            int columnCount) {

        int[] tops = new int[columnCount];
        IntArrayList exposedBlocks = new IntArrayList();

        Arrays.fill(tops, EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < blockIDs.size(); i++) {

            int column = (offsetZ.getInt(i) - minOffsetZ) * width + offsetX.getInt(i) - minOffsetX;

            if (blockGeometry.get(i) != DynamicGeometryType.NONE && (tops[column] == EngineSetting.INDEX_NOT_FOUND
                    || offsetY.getInt(i) >= offsetY.getInt(tops[column])))
                tops[column] = i;
        }

        for (int top : tops)
            if (top != EngineSetting.INDEX_NOT_FOUND && top < certainBlockCount && isWorn(top))
                exposedBlocks.add(top);

        return exposedBlocks.toIntArray();
    }

    private boolean isWorn(int block) {
        return offsetY.getInt(block) > 0 && blockGeometry.get(block) != DynamicGeometryType.LIQUID
                && !furnishedCells.contains(Coordinate3Long.pack(
                        offsetX.getInt(block), offsetY.getInt(block) + 1, offsetZ.getInt(block)));
    }

    // Spawn Parsing \\

    private ObjectArrayList<ConstructSpawnStruct> parseSpawns(ArpgObjectStruct arpg, String constructName) {

        ObjectArrayList<ConstructSpawnStruct> spawns = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_SPAWNS))
            return spawns;

        for (ArpgElementStruct element : arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_SPAWNS))
            spawns.add(parseSpawn(element.getAsObject(), constructName));

        return spawns;
    }

    private ConstructSpawnStruct parseSpawn(ArpgObjectStruct entry, String constructName) {

        String npcName = ArpgUtility.validateString(entry, WorldSetting.CONSTRUCT_KEY_NPC);
        int[] offset = parseVector(entry, WorldSetting.CONSTRUCT_KEY_OFFSET);
        float chance = ArpgUtility.getFloat(entry, WorldSetting.CONSTRUCT_KEY_CHANCE, 1f);

        validateExtent(offset[EngineSetting.AXIS_X], constructName);
        validateExtent(offset[EngineSetting.AXIS_Y], constructName);
        validateExtent(offset[EngineSetting.AXIS_Z], constructName);

        if (chance < 0f || chance > 1f)
            throwException("Construct \"" + constructName + "\" spawns '" + npcName
                    + "' with a chance outside 0 to 1.");

        return new ConstructSpawnStruct(
                npcName,
                npcManager.getNpcIDFromNpcName(npcName),
                RegistryUtility.toNameSeed(npcName),
                offset[EngineSetting.AXIS_X],
                offset[EngineSetting.AXIS_Y],
                offset[EngineSetting.AXIS_Z],
                chance);
    }

    // Connector Parsing \\

    private ConstructConnectorStruct[] parseConnectors(ArpgObjectStruct arpg, String constructName) {

        if (!ArpgUtility.hasArray(arpg, WorldSetting.CONSTRUCT_KEY_CONNECTORS))
            return new ConstructConnectorStruct[0];

        ArpgArrayStruct connectorsArpg = arpg.getAsArray(WorldSetting.CONSTRUCT_KEY_CONNECTORS);
        ConstructConnectorStruct[] connectors = new ConstructConnectorStruct[connectorsArpg.size()];

        for (int i = 0; i < connectors.length; i++) {

            connectors[i] = parseConnector(connectorsArpg.get(i).getAsObject(), constructName);

            for (int j = 0; j < i; j++)
                if (connectors[j].getName().equals(connectors[i].getName()))
                    throwException("Construct \"" + constructName + "\" names connector '"
                            + connectors[i].getName() + "' more than once.");
        }

        return connectors;
    }

    private ConstructConnectorStruct parseConnector(ArpgObjectStruct entry, String constructName) {

        String name = ArpgUtility.validateString(entry, WorldSetting.CONSTRUCT_KEY_NAME);
        String socket = ArpgUtility.getString(entry, WorldSetting.CONSTRUCT_KEY_SOCKET,
                WorldSetting.DEFAULT_CONSTRUCT_CONNECTOR_SOCKET);
        int[] offset = parseVector(entry, WorldSetting.CONSTRUCT_KEY_OFFSET);
        Direction3Vector facing = ArpgUtility.getEnum(entry, WorldSetting.CONSTRUCT_KEY_FACING, Direction3Vector.class,
                Direction3Vector.NORTH);

        validateExtent(offset[EngineSetting.AXIS_X], constructName);
        validateExtent(offset[EngineSetting.AXIS_Y], constructName);
        validateExtent(offset[EngineSetting.AXIS_Z], constructName);

        if (name.isEmpty() || socket.isEmpty())
            throwException("Construct \"" + constructName + "\" has a connector without a name or a socket.");

        if (facing.y != 0)
            throwException("Construct \"" + constructName + "\" connector '" + name
                    + "' \"facing\" must be NORTH, EAST, SOUTH, or WEST.");

        return new ConstructConnectorStruct(
                name,
                ArpgUtility.getEnum(entry, WorldSetting.CONSTRUCT_KEY_ROLE, ConstructConnectorRole.class,
                ConstructConnectorRole.EXIT),
                socket,
                offset[EngineSetting.AXIS_X],
                offset[EngineSetting.AXIS_Y],
                offset[EngineSetting.AXIS_Z],
                facing);
    }

    // Vector Parsing \\

    private int[] parseVector(ArpgObjectStruct arpg, String field) {

        ArpgArrayStruct array = ArpgUtility.validateArray(arpg, field, EngineSetting.VECTOR3_COMPONENT_COUNT);

        return new int[] { array.get(EngineSetting.AXIS_X).getAsInt(), array.get(EngineSetting.AXIS_Y).getAsInt(),
                array.get(EngineSetting.AXIS_Z).getAsInt() };
    }

    // Bounds \\

    private int min(IntArrayList values) {

        if (values.isEmpty())
            return 0;

        int result = Integer.MAX_VALUE;

        for (int i = 0; i < values.size(); i++)
            result = Math.min(result, values.getInt(i));

        return result;
    }

    private int max(IntArrayList values) {

        if (values.isEmpty())
            return 0;

        int result = Integer.MIN_VALUE;

        for (int i = 0; i < values.size(); i++)
            result = Math.max(result, values.getInt(i));

        return result;
    }
}

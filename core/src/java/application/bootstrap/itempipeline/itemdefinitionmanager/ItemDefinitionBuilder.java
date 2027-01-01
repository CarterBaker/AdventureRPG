package application.bootstrap.itempipeline.itemdefinitionmanager;

import java.io.File;

import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.bookpipeline.bookmanager.BookManager;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.weaponmanager.WeaponManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.meshmanager.PaintedMeshBranch;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.fit.FitHandle;
import application.bootstrap.itempipeline.fitmanager.FitManager;
import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.itempipeline.itemdefinition.ContainerSpaceStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemActionStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemActionTrigger;
import application.bootstrap.itempipeline.itemdefinition.ItemBlueprintStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionData;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemServingStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.itempipeline.itemdefinition.ItemSurfaceStruct;
import application.bootstrap.itempipeline.itemdefinition.LidClearanceStruct;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import application.bootstrap.itempipeline.itempatternmanager.ItemPatternManager;
import application.bootstrap.itempipeline.tooltypemanager.ToolTypeManager;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.savepipeline.library.SaveLibrary;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.universepipeline.substancemanager.SubstanceManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import engine.root.BuilderPackage;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Int;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ItemDefinitionBuilder extends BuilderPackage {

    /*
     * Parses item definition ARPG files and builds ItemDefinitionHandle instances. Each ARPG file may contain multiple
     * item entries under an 'items' array. Resolves mesh and material references from their respective managers, and
     * reads the item's mesh file through SubVoxelManager — every item mesh must be a sub-voxel model, the model it lies
     * in the world as; the models it is worn as on a body, skinned to the body's rig, are read by WornModelBranch from
     * its "worn" list. The shape an item claims in a container and in the world is the boxes its 'space' lists inside
     * that model's grid, or the model's own cubes and walls when it lists none. That grid spans as many blocks as the
     * model does, so furniture claims its full size. A container's model spans one block, and its space either lies
     * inside that model at an offset, clear of its cubes, or is a pocket shown as its own box of walls; either must
     * name the parts of its lid, left off its model while it stands open. The lid's clearance — the cells that must be
     * empty before it opens — is the boxes the container's 'clearance' lists, or when it lists none the space the lid
     * swings through: the cells over its upper surface, as high as the lid is short across, so a block or an item
     * anywhere in its way keeps it shut. A "pattern" names the item pattern whose parts the item is drawn as in place
     * of its model, each real one by its own look. An item without a display name is titled from its local name split
     * into words. A tool names its tool type, whose model it is drawn with unless it names its own mesh, and the
     * highest break tier it can break. A "weapon" names the weapon the item is wielded with, loaded on demand; one that
     * names none fights with the default item weapon. An "instrument" names the instrument the item is played as,
     * loaded on demand the same way; one that names none plays nothing. "made_of" names the substances it is made of,
     * each with its share of its weight, which every item must say. "stats" names what the item grants from the stat
     * registry, and "skill" the skill its use trains. A stackable item holds up to its stack size in one item, which a
     * container cannot. An item's "actions" each name a "trigger", optionally the item held "with" it, whether it
     * "consumes" one of that, and the model "parts" it must be aimed at, and the item it "becomes"; one may "fire" an
     * item from a "muzzle" in model sub-voxels along an "aim" at a "speed". "pick_up_as" names the item it is picked up
     * as, and "plants" the tree a seed grows into. "sows" names the covering an item lays over the block it is used on
     * and "nurtures" the levels it adds there, which a sower must name; an item that only nurtures feeds whatever
     * already covers the block. A container carries no actions, so its contents are never lost. "station" names the
     * work an item opens where it stands, as a drafting table opens the shipwright, which a container cannot also be; a
     * workshop station must be one, its container the open top things are worked on, lying over its model at an offset,
     * of any size and with no lid. "value" is what one of an item is worth in silver, and "coin" names what one that is
     * money is called when counted, as gold, worth a whole number of silver. "surfaces" are the boxes of empty room
     * over the tops, boards and seats of a piece of furniture, each of a "kind" a filling lays things by, one of
     * "goods" a shop's too, and "spine" says a thing is bound along its low x side, lying flat as it is modelled, and
     * stands on end on a board with that side out. A "blueprint" names the
     * "library" a paper's design is copied into, the asset it is copied from as its "source" and the "name" it is kept
     * under. "claim_blocks" makes a paper the deed to a square of land that many blocks across, and "teaches" one that
     * sets down the recipe it names. "conceals" is the share of a face that wearing it hides. "book" names the whole
     * text an item is read for, "journal" makes it one its reader writes in what it is asked for, and "cover" is the
     * color either is bound in. A "serving" says what eating or drinking the item does: its "kind", the "verb" for
     * having it, the share of "health" it gives back over its "seconds", the "stats" it lends for as long as it
     * "lasts", and its "cue". "leaves" names what is left once an item is used up, and "scoops" the block one takes up
     * where it lies to become the item "scooped" names. Bootstrap-only.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;
    private MeshManager meshManager;
    private MaterialManager materialManager;
    private SubVoxelManager subVoxelManager;
    private ToolTypeManager toolTypeManager;
    private ItemCategoryManager itemCategoryManager;
    private FitManager fitManager;
    private ItemPatternManager itemPatternManager;
    private WeaponManager weaponManager;
    private InstrumentManager instrumentManager;
    private CoveringManager coveringManager;
    private StatManager statManager;
    private SkillManager skillManager;
    private SoundCueManager soundCueManager;
    private SubstanceManager substanceManager;
    private BookManager bookManager;
    private PaintedMeshBranch paintedMeshBranch;
    private WornModelBranch wornModelBranch;

    // Directory
    private File meshRoot;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.meshRoot = new File(EngineSetting.MESH_PATH);
    }

    @Override
    protected void get() {

        // Internal
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.meshManager = get(MeshManager.class);
        this.materialManager = get(MaterialManager.class);
        this.subVoxelManager = get(SubVoxelManager.class);
        this.toolTypeManager = get(ToolTypeManager.class);
        this.itemCategoryManager = get(ItemCategoryManager.class);
        this.fitManager = get(FitManager.class);
        this.itemPatternManager = get(ItemPatternManager.class);
        this.weaponManager = get(WeaponManager.class);
        this.instrumentManager = get(InstrumentManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.statManager = get(StatManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.skillManager = get(SkillManager.class);
        this.substanceManager = get(SubstanceManager.class);
        this.bookManager = get(BookManager.class);
        this.paintedMeshBranch = get(PaintedMeshBranch.class);
        this.wornModelBranch = get(WornModelBranch.class);
    }

    // Build \\

    ObjectArrayList<ItemDefinitionHandle> build(File arpgFile, File root) {

        String pathPrefix = FileUtility.getPathWithFileNameWithoutExtension(root, arpgFile);
        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct itemArray = ArpgUtility.validateArray(rootArpg, ItemSetting.ITEM_DEFINITION_KEY_ITEMS);
        ObjectArrayList<ItemDefinitionHandle> items = new ObjectArrayList<>();

        for (int i = 0; i < itemArray.size(); i++) {
            ArpgObjectStruct itemArpg = itemArray.get(i).getAsObject();
            ItemDefinitionHandle itemDefinitionHandle = parseItem(itemArpg, pathPrefix);

            if (itemDefinitionHandle != null)
                items.add(itemDefinitionHandle);
        }

        return items;
    }

    // Parse \\

    private ItemDefinitionHandle parseItem(ArpgObjectStruct itemArpg, String pathPrefix) {

        String localName = ArpgUtility.validateString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_NAME);
        String itemName = ItemRegistryUtility.toItemName(pathPrefix, localName);
        int itemID = itemDefinitionManager.registerItemName(itemName);

        String displayName = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_DISPLAY_NAME,
                ItemSetting.ITEM_DISPLAY_NAME_NONE);

        if (displayName.isEmpty())
            displayName = ItemRegistryUtility.toDisplayName(localName);

        String description = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_DESCRIPTION,
                ItemSetting.ITEM_DESCRIPTION_NONE);
        short itemCategoryID = itemCategoryManager.getItemCategoryIDFromItemCategoryName(ArpgUtility.getString(
                itemArpg, ItemSetting.ITEM_DEFINITION_KEY_CATEGORY, ItemSetting.ITEM_CATEGORY_DEFAULT));

        float weight = ArpgUtility.getFloat(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_WEIGHT, 1.0f);
        boolean solid = ArpgUtility.getBoolean(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SOLID, true);

        FitHandle fitHandle = parseFit(itemArpg);
        ValueMapStruct valueMapStruct = ProgressionArpgUtility.parseValueMap(
                itemArpg, ItemSetting.ITEM_DEFINITION_KEY_STATS, statManager::getStatIDFromStatName, "Item '" + itemName
                + "' stats");

        short toolTypeID = parseToolType(itemArpg);
        int toolTier = parseToolTier(itemArpg, toolTypeID, itemName);
        short weaponID = parseWeapon(itemArpg);
        short instrumentID = parseInstrument(itemArpg);
        short skillID = parseSkill(itemArpg);
        int stackSize = parseStackSize(itemArpg, itemName);

        String meshPath = resolveMeshPath(itemArpg, toolTypeID, itemName);
        int meshID = meshManager.getMeshIDFromMeshName(meshPath);
        MeshHandle meshHandle = resolveDrawnMesh(
                itemArpg, meshManager.getMeshHandleFromMeshID(meshID), itemName);
        SubVoxelModelStruct subVoxelModelStruct = parseModel(meshPath, itemName);
        ItemShapeStruct itemShapeStruct = parseShape(itemArpg, subVoxelModelStruct, itemName);
        ItemStation station = ArpgUtility.getEnum(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_STATION, ItemStation.class,
                ItemStation.NONE);
        ContainerSpaceStruct containerSpaceStruct = station == ItemStation.WORKSHOP
                ? parseStationSpace(itemArpg, subVoxelModelStruct, itemShapeStruct, itemName)
                : parseContainerSpace(itemArpg, subVoxelModelStruct, itemShapeStruct, itemName);
        MeshData openMeshData = station == ItemStation.WORKSHOP
                ? null
                : buildOpenMesh(itemArpg, subVoxelModelStruct, containerSpaceStruct, itemName);
        MeshData pocketMeshData = buildPocketMesh(containerSpaceStruct);

        if (stackSize > 1 && containerSpaceStruct != null)
            throwException("Item '" + itemName
                    + "' is a container and cannot stack — each one keeps its own contents.");

        ObjectArrayList<ItemActionStruct> actions = parseActions(itemArpg, subVoxelModelStruct, itemName);

        if (!actions.isEmpty() && containerSpaceStruct != null)
            throwException("Item '" + itemName + "' is a container with actions; turning it into another item "
                    + "would lose its contents.");

        String plantsTreeName = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_PLANTS,
                ItemSetting.ITEM_PLANTS_NONE);
        String sowsCoveringName = parseSows(itemArpg, plantsTreeName, itemName);
        int nurtureLevels = parseNurtures(itemArpg, sowsCoveringName, itemName);

        if (station != ItemStation.NONE && station != ItemStation.WORKSHOP && containerSpaceStruct != null)
            throwException("Item '" + itemName + "' is both a container and a station; activating it could only "
                    + "open one of them.");

        int materialID = materialManager.getMaterialIDFromMaterialName(ArpgUtility.getString(
                itemArpg, ItemSetting.ITEM_DEFINITION_KEY_MATERIAL, ItemSetting.DEFAULT_ITEM_MATERIAL));

        ItemDefinitionData itemDefinitionData = new ItemDefinitionData(
                itemName,
                localName,
                itemID,
                displayName,
                description,
                itemCategoryID,
                weight,
                substanceManager.parseMakeup(itemArpg, "Item '" + itemName + "' makeup"),
                solid,
                ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SHATTERS_INTO,
                ItemSetting.ITEM_SHATTERS_NONE),
                fitHandle,
                wornModelBranch.parse(itemArpg, fitHandle, itemName),
                valueMapStruct,
                itemShapeStruct,
                containerSpaceStruct,
                meshHandle,
                parsePattern(itemArpg, itemName),
                openMeshData,
                pocketMeshData,
                materialID,
                toolTypeID,
                toolTier,
                weaponID,
                instrumentID,
                skillID,
                stackSize,
                ItemSetting.BLOCK_PIECE_NONE,
                actions,
                ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_PICK_UP_AS,
                ItemSetting.ITEM_PICK_UP_AS_SELF),
                plantsTreeName,
                sowsCoveringName,
                nurtureLevels,
                parseServing(itemArpg, itemName),
                ArpgUtility.getString(
                        itemArpg, ItemSetting.ITEM_DEFINITION_KEY_LEAVES, ItemSetting.ITEM_LEAVES_NONE),
                ArpgUtility.getString(
                        itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SCOOPS, ItemSetting.ITEM_SCOOPS_NONE),
                ArpgUtility.getString(
                        itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SCOOPED, ItemSetting.ITEM_SCOOPED_NONE),
                station,
                parseValue(itemArpg, itemName),
                ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_COIN, ItemSetting.ITEM_COIN_NONE),
                parseSurfaces(itemArpg, subVoxelModelStruct, itemName),
                ArpgUtility.getBoolean(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SPINE, false),
                parseBlueprint(itemArpg),
                ArpgUtility.getInt(
                        itemArpg, ItemSetting.ITEM_DEFINITION_KEY_CLAIM_BLOCKS, ItemSetting.ITEM_CLAIM_NONE),
                ArpgUtility.getString(
                        itemArpg, ItemSetting.ITEM_DEFINITION_KEY_TEACHES, ItemSetting.ITEM_TEACHES_NONE),
                parseConceals(itemArpg, itemName),
                parseBook(itemArpg),
                ArpgUtility.getBoolean(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_JOURNAL, false),
                parseCover(itemArpg, itemName));

        ItemDefinitionHandle itemDefinitionHandle = create(ItemDefinitionHandle.class);

        itemDefinitionHandle.constructor(itemDefinitionData);

        return itemDefinitionHandle;
    }

    private float parseConceals(ArpgObjectStruct itemArpg, String itemName) {

        float concealment = ArpgUtility.getFloat(
                itemArpg, ItemSetting.ITEM_DEFINITION_KEY_CONCEALS, ItemSetting.ITEM_CONCEALS_NONE);

        if (concealment < 0f || concealment > 1f)
            throwException("Item '" + itemName + "' \"conceals\" " + concealment
                    + " of whoever wears it — name a share "
                    + "from 0 to 1.");

        return concealment;
    }

    private FitHandle parseFit(ArpgObjectStruct itemArpg) {

        String fitName = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_FIT, "");

        return fitName.isEmpty() ? null : fitManager.getFitHandleFromFitName(fitName);
    }

    private short parseSkill(ArpgObjectStruct itemArpg) {

        String skillName = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SKILL,
                ProgressionSetting.ITEM_SKILL_NONE);

        return skillName.isEmpty() ? ProgressionSetting.SKILL_NONE : skillManager.getSkillIDFromSkillName(skillName);
    }

    private int parseBook(ArpgObjectStruct itemArpg) {

        String bookName = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_BOOK, "");

        return bookName.isEmpty() ? BookSetting.BOOK_NONE : bookManager.getBookIDFromBookName(bookName);
    }

    private Color parseCover(ArpgObjectStruct itemArpg, String itemName) {

        boolean readable = itemArpg.has(ItemSetting.ITEM_DEFINITION_KEY_BOOK)
                || itemArpg.has(ItemSetting.ITEM_DEFINITION_KEY_JOURNAL);

        if (readable != itemArpg.has(ItemSetting.ITEM_DEFINITION_KEY_COVER))
            throwException("Item '" + itemName + "' — whatever is read names the color of its \"cover\", and "
                    + "nothing else does.");

        if (!readable)
            return null;

        ArpgArrayStruct coverArpg = ArpgUtility.validateArray(
                itemArpg, ItemSetting.ITEM_DEFINITION_KEY_COVER, ItemSetting.ITEM_COVER_CHANNELS);

        return new Color(
                coverArpg.get(EngineSetting.RGBA_RED_OFFSET).getAsFloat(),
                coverArpg.get(EngineSetting.RGBA_GREEN_OFFSET).getAsFloat(),
                coverArpg.get(EngineSetting.RGBA_BLUE_OFFSET).getAsFloat());
    }

    // Coverage \\

    private String parseSows(ArpgObjectStruct itemArpg, String plantsTreeName, String itemName) {

        String sowsCoveringName = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SOWS,
                ItemSetting.ITEM_SOWS_NONE);

        if (sowsCoveringName.equals(ItemSetting.ITEM_SOWS_NONE))
            return sowsCoveringName;

        if (!plantsTreeName.equals(ItemSetting.ITEM_PLANTS_NONE))
            throwException("Item '" + itemName + "' both \"plants\" a tree and \"sows\" a covering — name one.");

        coveringManager.getCoveringHandleFromCoveringName(sowsCoveringName);

        return sowsCoveringName;
    }

    private int parseNurtures(ArpgObjectStruct itemArpg, String sowsCoveringName, String itemName) {

        int nurtureLevels = ArpgUtility.getInt(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_NURTURES,
                ItemSetting.ITEM_NURTURES_NONE);

        if (nurtureLevels < 0 || nurtureLevels > WorldSetting.COVERAGE_LEVEL_MAX)
            throwException("Item '" + itemName + "' \"nurtures\" " + nurtureLevels
                    + " levels — it must run from 0 to " + WorldSetting.COVERAGE_LEVEL_MAX + ".");

        if (nurtureLevels == ItemSetting.ITEM_NURTURES_NONE && !sowsCoveringName.equals(ItemSetting.ITEM_SOWS_NONE))
            throwException("Item '" + itemName + "' \"sows\" a covering but \"nurtures\" no levels — name how many "
                    + "levels one use lays.");

        return nurtureLevels;
    }

    // Serving \\

    private ItemServingStruct parseServing(ArpgObjectStruct itemArpg, String itemName) {

        if (!ArpgUtility.hasObject(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SERVING))
            return null;

        ArpgObjectStruct servingArpg = itemArpg.getAsObject(ItemSetting.ITEM_DEFINITION_KEY_SERVING);
        String owner = "Item '" + itemName + "' serving";
        float healthShare = ArpgUtility.getFloat(servingArpg, ItemSetting.ITEM_SERVING_KEY_HEALTH, 0f);
        float healthSeconds = ArpgUtility.getFloat(servingArpg, ItemSetting.ITEM_SERVING_KEY_SECONDS, 0f);
        float lastingSeconds = ArpgUtility.getFloat(servingArpg, ItemSetting.ITEM_SERVING_KEY_LASTS, 0f);
        ValueMapStruct statsValueMapStruct = ProgressionArpgUtility.parseValueMap(
                servingArpg, ItemSetting.ITEM_DEFINITION_KEY_STATS, statManager::getStatIDFromStatName, owner);

        if (healthShare < 0f || healthShare > 1f || healthShare > 0f != healthSeconds > 0f)
            throwException(owner + " gives back " + healthShare + " of \"health\" over " + healthSeconds
                    + " \"seconds\" — it takes a share from 0 to 1 and the time it comes back in, or neither.");

        if (statsValueMapStruct.isEmpty() == lastingSeconds > 0f)
            throwException(owner + " \"lasts\" " + lastingSeconds + " seconds with " + statsValueMapStruct.size()
                    + " \"stats\" — name both or neither.");

        return new ItemServingStruct(
                ArpgUtility.validateString(servingArpg, ItemSetting.ITEM_SERVING_KEY_KIND),
                ArpgUtility.validateString(servingArpg, ItemSetting.ITEM_SERVING_KEY_VERB),
                healthShare,
                healthSeconds,
                lastingSeconds,
                statsValueMapStruct,
                soundCueManager.getCueIDFromCueName(
                        ArpgUtility.validateString(servingArpg, ItemSetting.ITEM_DEFINITION_KEY_CUE)));
    }

    // Trade \\

    private float parseValue(ArpgObjectStruct itemArpg, String itemName) {

        float value = ArpgUtility.getFloat(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_VALUE,
                ItemSetting.ITEM_VALUE_NONE);

        if (value < ItemSetting.ITEM_VALUE_NONE)
            throwException("Item '" + itemName + "' is worth " + value + " silver — a \"value\" is 0 or more.");

        if (ArpgUtility.hasString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_COIN)
                && (value < 1f || value != Math.round(value)))
            throwException("Item '" + itemName + "' is a \"coin\" worth " + value
                    + " silver — a coin is worth a whole number of it, 1 or more.");

        return value;
    }

    private ObjectArrayList<ItemSurfaceStruct> parseSurfaces(
            ArpgObjectStruct itemArpg,
            SubVoxelModelStruct subVoxelModelStruct,
            String itemName) {

        ObjectArrayList<ItemSurfaceStruct> surfaces = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SURFACES))
            return surfaces;

        ArpgArrayStruct surfacesArpg = itemArpg.getAsArray(ItemSetting.ITEM_DEFINITION_KEY_SURFACES);

        for (int i = 0; i < surfacesArpg.size(); i++) {

            ArpgObjectStruct surfaceArpg = surfacesArpg.get(i).getAsObject();
            Vector3Int size = parseVector(surfaceArpg);
            Vector3Int offset = parseBoxOffset(surfaceArpg);

            validateBox(
                    size,
                    offset,
                    new Vector3Int(),
                    new Vector3Int(subVoxelModelStruct.getSizeX(), subVoxelModelStruct.getSizeY() + size.y,
                    subVoxelModelStruct.getSizeZ()),
                    ItemSetting.ITEM_DEFINITION_KEY_SURFACES,
                    itemName);
            surfaces.add(new ItemSurfaceStruct(
                    offset,
                    size,
                    ArpgUtility.validateString(surfaceArpg, ItemSetting.ITEM_DEFINITION_KEY_SURFACE_KIND),
                    ArpgUtility.getBoolean(surfaceArpg, ItemSetting.ITEM_DEFINITION_KEY_SURFACE_GOODS, false)));
        }

        return surfaces;
    }

    private ItemBlueprintStruct parseBlueprint(ArpgObjectStruct itemArpg) {

        if (!ArpgUtility.hasObject(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_BLUEPRINT))
            return null;

        ArpgObjectStruct blueprintArpg = itemArpg.getAsObject(ItemSetting.ITEM_DEFINITION_KEY_BLUEPRINT);

        return new ItemBlueprintStruct(
                ArpgUtility.toEnum(ArpgUtility.validateString(blueprintArpg, ItemSetting.ITEM_DEFINITION_KEY_LIBRARY),
                SaveLibrary.class),
                ArpgUtility.validateString(blueprintArpg, ItemSetting.ITEM_DEFINITION_KEY_SOURCE),
                ArpgUtility.validateString(blueprintArpg, ItemSetting.ITEM_DEFINITION_KEY_NAME));
    }

    // Tool \\

    private short parseToolType(ArpgObjectStruct itemArpg) {

        String toolTypeName = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_TOOL,
                ItemSetting.ITEM_TOOL_NONE);

        if (toolTypeName.isEmpty())
            return ItemSetting.TOOL_NONE;

        return toolTypeManager.getToolTypeIDFromToolTypeName(toolTypeName);
    }

    private int parseToolTier(ArpgObjectStruct itemArpg, short toolTypeID, String itemName) {

        if (toolTypeID == ItemSetting.TOOL_NONE)
            return ItemSetting.DEFAULT_TOOL_TIER;

        int toolTier = ArpgUtility.getInt(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_TOOL_TIER,
                ItemSetting.DEFAULT_TOOL_TIER);

        if (toolTier < 0)
            throwException("Item '" + itemName + "' declares a negative \"tool_tier\".");

        return toolTier;
    }

    // Combat \\

    private short parseWeapon(ArpgObjectStruct itemArpg) {

        String weaponName = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_WEAPON,
                CombatSetting.ITEM_WEAPON_NONE);

        if (weaponName.isEmpty())
            return CombatSetting.WEAPON_NONE;

        return weaponManager.getWeaponIDFromWeaponName(weaponName);
    }

    // Music \\

    private short parseInstrument(ArpgObjectStruct itemArpg) {

        String instrumentName = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_INSTRUMENT,
                ItemSetting.ITEM_INSTRUMENT_NONE);

        if (instrumentName.isEmpty())
            return MusicSetting.INSTRUMENT_NONE;

        return instrumentManager.getInstrumentIDFromInstrumentName(instrumentName);
    }

    // Stacking \\

    private int parseStackSize(ArpgObjectStruct itemArpg, String itemName) {

        int stackSize = ArpgUtility.getInt(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_STACK,
                ItemSetting.DEFAULT_ITEM_STACK_SIZE);

        if (stackSize < 1 || stackSize > ItemSetting.MAX_ITEM_STACK_SIZE)
            throwException("Item '" + itemName + "' declares a \"stack\" outside 1 to "
                    + ItemSetting.MAX_ITEM_STACK_SIZE + ".");

        return stackSize;
    }

    // Model \\

    private String resolveMeshPath(ArpgObjectStruct itemArpg, short toolTypeID, String itemName) {

        String meshPath = ArpgUtility.getString(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_MESH,
                ItemSetting.ITEM_MESH_NONE);

        if (!meshPath.isEmpty())
            return meshPath;

        if (toolTypeID == ItemSetting.TOOL_NONE)
            return throwException("Item '" + itemName + "' names no \"mesh\".");

        String modelPath = toolTypeManager.getToolTypeHandleFromToolTypeID(toolTypeID).getDefaultModelPath();

        if (modelPath.isEmpty())
            return throwException("Item '" + itemName + "' names no \"mesh\", and its tool type has no \"model\".");

        return modelPath;
    }

    private MeshHandle resolveDrawnMesh(ArpgObjectStruct itemArpg, MeshHandle meshHandle, String itemName) {

        String paintedPath = ArpgUtility.getString(
                itemArpg, ItemSetting.ITEM_PAINTED_FIELD, ItemSetting.ITEM_MESH_NONE);

        return paintedPath.isEmpty() ? meshHandle : paintedMeshBranch.resolve(paintedPath, itemName);
    }

    private ItemPatternHandle parsePattern(ArpgObjectStruct itemArpg, String itemName) {

        String itemPatternName = ArpgUtility.getString(
                itemArpg, ItemSetting.ITEM_DEFINITION_KEY_PATTERN, ItemSetting.ITEM_PATTERN_NONE);

        if (itemPatternName.isEmpty())
            return null;

        if (ArpgUtility.hasString(itemArpg, ItemSetting.ITEM_PAINTED_FIELD)
                || ArpgUtility.hasObject(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_CONTAINER))
            return throwException("Item '" + itemName + "' names a \"pattern\" beside a \"painted\" mesh or a "
                    + "\"container\" — a pattern's parts are all an item is drawn as.");

        return itemPatternManager.getItemPatternHandleFromItemPatternName(itemPatternName);
    }

    private SubVoxelModelStruct parseModel(String meshPath, String itemName) {

        File meshFile = ArpgUtility.resolveFile(meshRoot, meshPath);
        ArpgObjectStruct meshArpg = ArpgUtility.loadObject(meshFile);

        if (!subVoxelManager.hasSubVoxels(meshArpg))
            return throwException("Item '" + itemName + "' uses mesh '" + meshPath
                    + "', which is not a sub-voxel model. Every item is built from sub-voxels.");

        SubVoxelModelStruct subVoxelModelStruct = subVoxelManager.parseModel(meshArpg);

        if (subVoxelModelStruct.isEmpty())
            return throwException("Item '" + itemName + "' uses mesh '" + meshPath
                    + "', which holds no sub-voxel cubes or walls, so it cannot take up space in a container.");

        return subVoxelModelStruct;
    }

    // Shape \\

    private ItemShapeStruct parseShape(
            ArpgObjectStruct itemArpg,
            SubVoxelModelStruct subVoxelModelStruct,
            String itemName) {

        if (!ArpgUtility.hasArray(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_SPACE))
            return new ItemShapeStruct(subVoxelModelStruct);

        ArpgArrayStruct spaceArpg = itemArpg.getAsArray(ItemSetting.ITEM_DEFINITION_KEY_SPACE);

        if (spaceArpg.isEmpty())
            return throwException("Item '" + itemName + "' declares a space with no boxes.");

        boolean[] occupied = new boolean[subVoxelModelStruct.getSizeX() * subVoxelModelStruct.getSizeY()
                * subVoxelModelStruct.getSizeZ()];

        for (int i = 0; i < spaceArpg.size(); i++)
            claimBox(occupied, subVoxelModelStruct, spaceArpg.get(i).getAsObject(), itemName);

        return new ItemShapeStruct(occupied, subVoxelModelStruct.getSizeX(), subVoxelModelStruct.getSizeY(),
                subVoxelModelStruct.getSizeZ());
    }

    private void claimBox(
            boolean[] occupied,
            SubVoxelModelStruct subVoxelModelStruct,
            ArpgObjectStruct boxArpg,
            String itemName) {

        Vector3Int size = parseVector(boxArpg);
        Vector3Int offset = parseBoxOffset(boxArpg);

        validateBox(
                size,
                offset,
                new Vector3Int(),
                new Vector3Int(subVoxelModelStruct.getSizeX(), subVoxelModelStruct.getSizeY(),
                subVoxelModelStruct.getSizeZ()),
                ItemSetting.ITEM_DEFINITION_KEY_SPACE,
                itemName);

        for (int z = offset.z; z < offset.z + size.z; z++)
            for (int y = offset.y; y < offset.y + size.y; y++)
                for (int x = offset.x; x < offset.x + size.x; x++)
                    occupied[ItemShapeStruct.toCellIndex(x, y, z, subVoxelModelStruct.getSizeX(),
                            subVoxelModelStruct.getSizeY())] = true;
    }

    private Vector3Int parseBoxOffset(ArpgObjectStruct boxArpg) {
        return ArpgUtility.hasObject(boxArpg, ItemSetting.ITEM_DEFINITION_KEY_OFFSET)
                ? parseVector(boxArpg.getAsObject(ItemSetting.ITEM_DEFINITION_KEY_OFFSET))
                : new Vector3Int();
    }

    private void validateBox(
            Vector3Int size,
            Vector3Int offset,
            Vector3Int low,
            Vector3Int high,
            String fieldName,
            String itemName) {

        if (size.x <= 0 || size.y <= 0 || size.z <= 0)
            throwException("Item '" + itemName + "' declares a " + fieldName + " box with a non-positive size.");

        if (offset.x < low.x || offset.y < low.y || offset.z < low.z
                || offset.x + size.x > high.x
                || offset.y + size.y > high.y
                || offset.z + size.z > high.z)
            throwException("Item '" + itemName + "' declares a " + fieldName + " box outside cells ("
                    + low.x + ", " + low.y + ", " + low.z + ") to (" + high.x + ", " + high.y + ", " + high.z
                    + ") of its model grid.");
    }

    // Container \\

    private ContainerSpaceStruct parseContainerSpace(
            ArpgObjectStruct itemArpg,
            SubVoxelModelStruct subVoxelModelStruct,
            ItemShapeStruct itemShapeStruct,
            String itemName) {

        if (!ArpgUtility.hasObject(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_CONTAINER))
            return null;

        if (!subVoxelModelStruct.isSingleBlock())
            throwException("Item '" + itemName + "' is a container with a model of " + subVoxelModelStruct.getBlocksX()
                    + " x " + subVoxelModelStruct.getBlocksY() + " x " + subVoxelModelStruct.getBlocksZ()
                    + " blocks. A container's model spans one "
                    + "block, so its lid has a block of clearance to open into.");

        ArpgObjectStruct containerArpg = itemArpg.getAsObject(ItemSetting.ITEM_DEFINITION_KEY_CONTAINER);
        Vector3Int size = parseContainerSize(containerArpg, itemName);
        String textureName = ArpgUtility.getString(containerArpg, ItemSetting.ITEM_DEFINITION_KEY_TEXTURE,
                ItemSetting.CONTAINER_TEXTURE_NONE);
        LidClearanceStruct lidClearanceStruct = parseLidClearance(containerArpg, subVoxelModelStruct, itemShapeStruct,
                itemName);

        if (!ArpgUtility.hasObject(containerArpg, ItemSetting.ITEM_DEFINITION_KEY_OFFSET))
            return new ContainerSpaceStruct(
                    size,
                    null,
                    textureName.isEmpty() ? subVoxelModelStruct.getPart(0).getTextureName() : textureName,
                    lidClearanceStruct,
                    null);

        if (!textureName.isEmpty())
            throwException("Item '" + itemName + "' names a pocket texture for a container inside its own model.");

        Vector3Int offset = parseVector(containerArpg.getAsObject(ItemSetting.ITEM_DEFINITION_KEY_OFFSET));

        validateSpace(subVoxelModelStruct, size, offset, itemName);

        return new ContainerSpaceStruct(size, offset, null, lidClearanceStruct, null);
    }

    private Vector3Int parseContainerSize(ArpgObjectStruct containerArpg, String itemName) {

        Vector3Int size = parseVector(containerArpg);

        if (size.x <= 0 || size.y <= 0 || size.z <= 0)
            throwException("Item '" + itemName + "' declares a container with a non-positive size.");

        if (size.x * size.y * size.z > ItemSetting.CONTAINER_MAX_CELLS)
            throwException("Item '" + itemName + "' declares a container over the limit of "
                    + ItemSetting.CONTAINER_MAX_CELLS + " sub-voxels.");

        return size;
    }

    private ContainerSpaceStruct parseStationSpace(
            ArpgObjectStruct itemArpg,
            SubVoxelModelStruct subVoxelModelStruct,
            ItemShapeStruct itemShapeStruct,
            String itemName) {

        ArpgObjectStruct containerArpg =
                ArpgUtility.validateObject(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_CONTAINER);
        Vector3Int size = parseContainerSize(containerArpg, itemName);
        Vector3Int offset = parseVector(
                ArpgUtility.validateObject(containerArpg, ItemSetting.ITEM_DEFINITION_KEY_OFFSET));

        validateClear(
                subVoxelModelStruct,
                new int[] { offset.x, offset.y, offset.z },
                new int[] { offset.x + size.x, offset.y + size.y, offset.z + size.z },
                itemName);

        return new ContainerSpaceStruct(
                size, offset, null, new LidClearanceStruct(new int[0], new int[0], new int[0]), itemShapeStruct);
    }

    private Vector3Int parseVector(ArpgObjectStruct vectorArpg) {
        return new Vector3Int(
                ArpgUtility.validateInt(vectorArpg, ItemSetting.ITEM_DEFINITION_KEY_X),
                ArpgUtility.validateInt(vectorArpg, ItemSetting.ITEM_DEFINITION_KEY_Y),
                ArpgUtility.validateInt(vectorArpg, ItemSetting.ITEM_DEFINITION_KEY_Z));
    }

    private void validateSpace(
            SubVoxelModelStruct subVoxelModelStruct,
            Vector3Int size,
            Vector3Int offset,
            String itemName) {

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int[] min = { offset.x, offset.y, offset.z };
        int[] max = { offset.x + size.x, offset.y + size.y, offset.z + size.z };

        for (int axis = 0; axis < GeometrySetting.SUB_VOXEL_AXIS_COUNT; axis++)
            if (min[axis] < 0 || max[axis] > resolution)
                throwException("Item '" + itemName + "' declares a container that does not fit inside its model.");

        validateClear(subVoxelModelStruct, min, max, itemName);
    }

    private void validateClear(SubVoxelModelStruct subVoxelModelStruct, int[] min, int[] max, String itemName) {
        for (int z = min[EngineSetting.AXIS_Z]; z <= max[EngineSetting.AXIS_Z]; z++)
            for (int y = min[EngineSetting.AXIS_Y]; y <= max[EngineSetting.AXIS_Y]; y++)
                for (int x = min[EngineSetting.AXIS_X]; x <= max[EngineSetting.AXIS_X]; x++) {

                    boolean inside = x < max[EngineSetting.AXIS_X] && y < max[EngineSetting.AXIS_Y]
                            && z < max[EngineSetting.AXIS_Z];

                    if (inside && subVoxelModelStruct.isFilled(x, y, z))
                        throwException("Item '" + itemName + "' has a cube at (" + x + ", " + y + ", " + z
                                + ") inside its container's space.");

                    int[] position = { x, y, z };

                    for (int axis = 0; axis < GeometrySetting.SUB_VOXEL_AXIS_COUNT; axis++)
                        if (isInteriorWall(subVoxelModelStruct, axis, position, min, max))
                            throwException("Item '" + itemName + "' has a wall at (" + x + ", " + y + ", " + z
                                    + ") cutting through its container's space.");
                }
    }

    private boolean isInteriorWall(
            SubVoxelModelStruct subVoxelModelStruct,
            int axis,
            int[] position,
            int[] min,
            int[] max) {

        for (int i = 0; i < GeometrySetting.SUB_VOXEL_AXIS_COUNT; i++) {

            boolean covered = i == axis
                    ? position[i] > min[i] && position[i] < max[i]
                    : position[i] < max[i];

            if (!covered)
                return false;
        }

        return subVoxelModelStruct.hasWall(
                axis, position[EngineSetting.AXIS_X], position[EngineSetting.AXIS_Y], position[EngineSetting.AXIS_Z]);
    }

    // Lid \\

    private LidClearanceStruct parseLidClearance(
            ArpgObjectStruct containerArpg,
            SubVoxelModelStruct subVoxelModelStruct,
            ItemShapeStruct itemShapeStruct,
            String itemName) {

        if (!ArpgUtility.hasArray(containerArpg, ItemSetting.ITEM_DEFINITION_KEY_LID)
                || containerArpg.getAsArray(ItemSetting.ITEM_DEFINITION_KEY_LID).isEmpty())
            return throwException("Item '" + itemName + "' is a container without a lid. A container names "
                    + "the model parts of its lid, which must stand clear before it opens.");

        if (ArpgUtility.hasArray(containerArpg, ItemSetting.ITEM_DEFINITION_KEY_CLEARANCE))
            return parseDeclaredClearance(containerArpg.getAsArray(ItemSetting.ITEM_DEFINITION_KEY_CLEARANCE),
                    itemName);

        return resolveLidClearance(containerArpg.getAsArray(ItemSetting.ITEM_DEFINITION_KEY_LID), subVoxelModelStruct,
                itemShapeStruct, itemName);
    }

    private LidClearanceStruct parseDeclaredClearance(ArpgArrayStruct clearanceArpg, String itemName) {

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int span = resolution * ItemSetting.ITEM_CLEARANCE_GRID_SPAN;
        boolean[] held = new boolean[span * span * span];
        IntArrayList cellX = new IntArrayList();
        IntArrayList cellY = new IntArrayList();
        IntArrayList cellZ = new IntArrayList();

        for (int i = 0; i < clearanceArpg.size(); i++) {

            ArpgObjectStruct boxArpg = clearanceArpg.get(i).getAsObject();
            Vector3Int size = parseVector(boxArpg);
            Vector3Int offset = parseBoxOffset(boxArpg);

            validateBox(
                    size,
                    offset,
                    new Vector3Int(-resolution),
                    new Vector3Int(span - resolution),
                    ItemSetting.ITEM_DEFINITION_KEY_CLEARANCE,
                    itemName);

            for (int z = offset.z; z < offset.z + size.z; z++)
                for (int y = offset.y; y < offset.y + size.y; y++)
                    for (int x = offset.x; x < offset.x + size.x; x++) {

                        int index = (x + resolution) + span * ((y + resolution) + span * (z + resolution));

                        if (held[index])
                            continue;

                        held[index] = true;
                        cellX.add(x);
                        cellY.add(y);
                        cellZ.add(z);
                    }
        }

        return new LidClearanceStruct(cellX.toIntArray(), cellY.toIntArray(), cellZ.toIntArray());
    }

    private LidClearanceStruct resolveLidClearance(
            ArpgArrayStruct lidArpg,
            SubVoxelModelStruct subVoxelModelStruct,
            ItemShapeStruct itemShapeStruct,
            String itemName) {

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int top = resolution * ItemSetting.ITEM_CLEARANCE_GRID_SPAN - resolution;
        boolean[] lid = ItemShapeStruct.resolveOccupied(isolateParts(subVoxelModelStruct, lidArpg, itemName));
        int swing = resolveLidSwing(lid);
        IntArrayList cellX = new IntArrayList();
        IntArrayList cellY = new IntArrayList();
        IntArrayList cellZ = new IntArrayList();

        for (int z = 0; z < resolution; z++)
            for (int x = 0; x < resolution; x++) {

                int reached = 0;

                for (int y = 0; y < resolution; y++) {

                    if (!lid[ItemShapeStruct.toCellIndex(x, y, z, resolution, resolution)])
                        continue;

                    if (y + 1 < resolution && lid[ItemShapeStruct.toCellIndex(x, y + 1, z, resolution, resolution)])
                        continue;

                    for (int rise = Math.max(y + 1, reached); rise <= y + swing && rise < top; rise++) {

                        reached = rise + 1;

                        if (itemShapeStruct.claimsGridCell(x, rise, z))
                            continue;

                        cellX.add(x);
                        cellY.add(rise);
                        cellZ.add(z);
                    }
                }
            }

        return new LidClearanceStruct(cellX.toIntArray(), cellY.toIntArray(), cellZ.toIntArray());
    }

    private int resolveLidSwing(boolean[] lid) {

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int minX = resolution, minZ = resolution, maxX = -1, maxZ = -1;

        for (int z = 0; z < resolution; z++)
            for (int y = 0; y < resolution; y++)
                for (int x = 0; x < resolution; x++) {

                    if (!lid[ItemShapeStruct.toCellIndex(x, y, z, resolution, resolution)])
                        continue;

                    minX = Math.min(minX, x);
                    minZ = Math.min(minZ, z);
                    maxX = Math.max(maxX, x);
                    maxZ = Math.max(maxZ, z);
                }

        return maxX < 0 ? 0 : Math.min(maxX - minX, maxZ - minZ) + 1;
    }

    private MeshData buildOpenMesh(
            ArpgObjectStruct itemArpg,
            SubVoxelModelStruct subVoxelModelStruct,
            ContainerSpaceStruct containerSpaceStruct,
            String itemName) {

        if (containerSpaceStruct == null)
            return null;

        ArpgArrayStruct lidArpg = itemArpg.getAsObject(ItemSetting.ITEM_DEFINITION_KEY_CONTAINER)
                .getAsArray(ItemSetting.ITEM_DEFINITION_KEY_LID);
        SubVoxelModelStruct openSubVoxelModelStruct = new SubVoxelModelStruct(subVoxelModelStruct);

        for (int i = 0; i < lidArpg.size(); i++)
            openSubVoxelModelStruct.removePart(findPart(openSubVoxelModelStruct, lidArpg.get(i).getAsString(),
                    itemName));

        if (openSubVoxelModelStruct.isEmpty())
            return throwException("Item '" + itemName + "' is nothing but its lid, so it has nothing to show open.");

        return subVoxelManager.createMesh(openSubVoxelModelStruct).getMeshData();
    }

    private MeshData buildPocketMesh(ContainerSpaceStruct containerSpaceStruct) {

        if (containerSpaceStruct == null || !containerSpaceStruct.isPocket())
            return null;

        return subVoxelManager.createPocketMesh(
                containerSpaceStruct.getSize(), containerSpaceStruct.getPocketTextureName()).getMeshData();
    }

    private SubVoxelModelStruct isolateParts(
            SubVoxelModelStruct subVoxelModelStruct,
            ArpgArrayStruct partsArpg,
            String itemName) {

        boolean[] kept = new boolean[subVoxelModelStruct.getPartCount()];
        SubVoxelModelStruct isolatedSubVoxelModelStruct = new SubVoxelModelStruct(subVoxelModelStruct);

        for (int i = 0; i < partsArpg.size(); i++)
            kept[findPart(subVoxelModelStruct, partsArpg.get(i).getAsString(), itemName)] = true;

        for (int partIndex = isolatedSubVoxelModelStruct.getPartCount() - 1; partIndex >= 0; partIndex--)
            if (!kept[partIndex])
                isolatedSubVoxelModelStruct.removePart(partIndex);

        return isolatedSubVoxelModelStruct;
    }

    private int findPart(SubVoxelModelStruct subVoxelModelStruct, String partName, String itemName) {

        for (int partIndex = 0; partIndex < subVoxelModelStruct.getPartCount(); partIndex++)
            if (subVoxelModelStruct.getPart(partIndex).getPartName().equals(partName))
                return partIndex;

        return throwException("Item '" + itemName + "' names part '" + partName + "', which its model lacks.");
    }

    // Actions \\

    private ObjectArrayList<ItemActionStruct> parseActions(
            ArpgObjectStruct itemArpg,
            SubVoxelModelStruct subVoxelModelStruct,
            String itemName) {

        ObjectArrayList<ItemActionStruct> actions = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(itemArpg, ItemSetting.ITEM_DEFINITION_KEY_ACTIONS))
            return actions;

        ArpgArrayStruct actionsArpg = itemArpg.getAsArray(ItemSetting.ITEM_DEFINITION_KEY_ACTIONS);

        for (int i = 0; i < actionsArpg.size(); i++)
            actions.add(parseAction(actionsArpg.get(i).getAsObject(), subVoxelModelStruct, itemName));

        return actions;
    }

    private ItemActionStruct parseAction(
            ArpgObjectStruct actionArpg,
            SubVoxelModelStruct subVoxelModelStruct,
            String itemName) {

        ItemActionTrigger trigger = ArpgUtility.toEnum(
                ArpgUtility.validateString(actionArpg, ItemSetting.ITEM_DEFINITION_KEY_TRIGGER),
                ItemActionTrigger.class);
        String heldItemName = ArpgUtility.getString(actionArpg, ItemSetting.ITEM_DEFINITION_KEY_WITH,
                ItemSetting.ITEM_ACTION_HELD_ANY);
        boolean consumesHeld = ArpgUtility.getBoolean(actionArpg, ItemSetting.ITEM_DEFINITION_KEY_CONSUMES, false);

        if (consumesHeld && heldItemName.equals(ItemSetting.ITEM_ACTION_HELD_ANY))
            throwException("Item '" + itemName + "' has an action that consumes what is held without naming it.");

        ItemShapeStruct itemShapeStruct = ArpgUtility.hasArray(actionArpg, ItemSetting.ITEM_DEFINITION_KEY_PARTS)
                ? new ItemShapeStruct(isolateParts(subVoxelModelStruct,
                actionArpg.getAsArray(ItemSetting.ITEM_DEFINITION_KEY_PARTS), itemName))
                : null;
        String becomesItemName = ArpgUtility.validateString(actionArpg, ItemSetting.ITEM_DEFINITION_KEY_BECOMES);
        int cueID = ArpgUtility.hasString(actionArpg, ItemSetting.ITEM_DEFINITION_KEY_CUE)
                ? soundCueManager.getCueIDFromCueName(actionArpg.get(ItemSetting.ITEM_DEFINITION_KEY_CUE).getAsString())
                : EngineSetting.INDEX_NOT_FOUND;

        if (!ArpgUtility.hasObject(actionArpg, ItemSetting.ITEM_DEFINITION_KEY_FIRE))
            return new ItemActionStruct(
                    trigger,
                    heldItemName,
                    consumesHeld,
                    itemShapeStruct,
                    becomesItemName,
                    cueID,
                    ItemSetting.ITEM_ACTION_FIRE_NONE,
                    new Vector3(),
                    new Vector3(),
                    0f);

        ArpgObjectStruct fireArpg = actionArpg.getAsObject(ItemSetting.ITEM_DEFINITION_KEY_FIRE);
        Vector3 aim = parseFloatVector(fireArpg, ItemSetting.ITEM_DEFINITION_KEY_AIM);

        if (aim.lengthSquared() <= EngineSetting.DIVISION_EPSILON)
            throwException("Item '" + itemName + "' fires along an aim of no length.");

        return new ItemActionStruct(
                trigger,
                heldItemName,
                consumesHeld,
                itemShapeStruct,
                becomesItemName,
                cueID,
                ArpgUtility.validateString(fireArpg, ItemSetting.ITEM_DEFINITION_KEY_ITEM),
                parseFloatVector(fireArpg, ItemSetting.ITEM_DEFINITION_KEY_MUZZLE),
                aim.normalize(),
                ArpgUtility.validateFloat(fireArpg, ItemSetting.ITEM_DEFINITION_KEY_SPEED));
    }

    private Vector3 parseFloatVector(ArpgObjectStruct objectArpg, String key) {

        ArpgArrayStruct vectorArpg = ArpgUtility.validateArray(objectArpg, key, EngineSetting.AXIS_COUNT);

        return new Vector3(
                vectorArpg.get(EngineSetting.AXIS_X).getAsFloat(),
                vectorArpg.get(EngineSetting.AXIS_Y).getAsFloat(),
                vectorArpg.get(EngineSetting.AXIS_Z).getAsFloat());
    }
}

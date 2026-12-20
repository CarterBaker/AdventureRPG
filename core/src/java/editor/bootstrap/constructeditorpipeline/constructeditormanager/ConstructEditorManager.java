package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import java.util.Objects;

import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.entitypipeline.placement.PlacementPreviewKind;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.SubBlockShape;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import editor.bootstrap.constructeditorpipeline.constructeditor.ConstructEditorLayer;
import editor.bootstrap.constructeditorpipeline.constructeditor.ConstructEditorPartStruct;
import editor.bootstrap.constructeditorpipeline.constructeditor.ConstructEditorStepStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.propertiespipeline.util.PaletteRowUtility;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.label.LabelUtility;
import editor.runtime.voxelpreview.VoxelPreviewPlacementStruct;
import editor.runtime.voxelpreview.VoxelPreviewUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructEditorManager extends ManagerPackage {

    /*
     * Owns the Construct Editor's shared state: the construct painted, the
     * one the Hierarchy and the Palette tab pick, read from its entry as a
     * stack of layers (a floor, a roof, any alteration), each laying its own
     * cells, furniture and NPCs, the layer picked and, within it, the job
     * picked: Blocks, Coverage, Contents, Furniture or Entities, fixed in
     * every layer. Layers are added, removed, moved up and down, renamed and
     * shown or hidden as a painting tool's are; a higher layer wins a cell a
     * lower one also lays, and only shown layers are drawn and struck. Road
     * constructs lay no blocks and are the Road Planner's, so the editor
     * never opens one. The Palette tab lists every construct that lays
     * blocks, then what the job paints with: the architectures the construct
     * may be shown built in, the slots the one chosen fills, the construct's
     * own block entries and every block; every covering or content after
     * None; every furnishing table, the loot its containers are filled with
     * and the turn it stands at; every NPC. The Brush lays the block chosen
     * against the face struck, whole or, as the Piece option says, octant by
     * octant as a partial block, or paints every cell of the layer within its
     * Size that can take the covering or content chosen, the covering at its
     * Strength's level, or stands the furniture or NPC chosen in the cell
     * against the face; held with Ctrl it takes away what the job lays
     * instead. A stroke that lays or takes away is held to the plane it began
     * on, so holding the button never stacks pieces toward the camera. Fill
     * works every cell of the layer joined to the one struck and laid alike,
     * or empties them with Ctrl; Pick takes up what the cell holds. No cell
     * lies below zero: building past the low edge shifts every layer and the
     * origin up together. Every stroke and layer change is one step of the
     * editor's own history, written into the entry through
     * InfoManager.editEntry() when it ends, so the file is saved and reverted
     * as any content; any other change to the entry reads the layers again.
     */

    // Internal
    private InfoManager infoManager;
    private ToolManager toolManager;
    private BlockManager blockManager;
    private CoveringManager coveringManager;
    private ContentManager contentManager;
    private FurnishingManager furnishingManager;
    private ItemDefinitionManager itemDefinitionManager;
    private SubVoxelManager subVoxelManager;
    private ConstructDocumentBranch constructDocumentBranch;
    private ConstructPaintBranch constructPaintBranch;
    private ConstructPlaceBranch constructPlaceBranch;
    private ConstructRuleBranch constructRuleBranch;

    // Document — every layer, lowest first, the one picked, and the origin
    private String constructName;
    private ObjectArrayList<ConstructEditorPartStruct> parts;
    private int partIndex;
    private int[] origin;
    private boolean committing;

    // Shown — every shown layer's cells, a higher layer's winning, made again whenever the revision moves
    private Long2ObjectOpenHashMap<ArpgObjectStruct> shownCells;
    private int shownRevision;

    // Choice
    private ConstructEditorLayer layer;
    private String architectureName;
    private Object2ObjectOpenHashMap<String, String> slot2Block;
    private Object2ObjectOpenHashMap<String, String> furnishing2Item;
    private ArpgObjectStruct chosenEntry;
    private String chosenCovering;
    private String chosenContent;
    private String chosenFurnishing;
    private String chosenLoot;
    private int chosenSpin;
    private String chosenNpc;

    // Palette — the construct's own block entries as last listed, which their rows name by index
    private ObjectArrayList<ArpgObjectStruct> listedEntries;

    // Stroke — whether Ctrl turns the next stroke to taking away, the grid it works in (places to a block) and the
    // plane a stroke that lays or takes away is held to, its axis INDEX_NOT_FOUND until the first stamp
    private boolean stroking;
    private boolean strokeChanged;
    private boolean inverted;
    private boolean strokeErasing;
    private int strokeResolution;
    private int strokeAxis;
    private int strokePlane;
    private long lastStrokeCell;
    private LongArrayList fillQueue;
    private LongOpenHashSet fillSeen;

    // Rule — what Place does at the place struck by the game's rules: the cell it works and the octant where it works
    // one, what it does there and whether the game takes it, the mask a block cell is left with and the entry laid,
    // the item a furnishing stands as and its turn, and the boxes furniture claims, in sub-voxels
    private PlacementPreviewKind ruleKind;
    private boolean ruleValid;
    private int ruleX;
    private int ruleY;
    private int ruleZ;
    private int ruleOctant;
    private int ruleMask;
    private ArpgObjectStruct ruleBase;
    private ItemDefinitionHandle ruleItem;
    private int ruleOrientation;
    private IntArrayList claimBoxes;
    private IntArrayList targetBox;

    // History — everything before each step, and the steps undone
    private ObjectArrayList<ConstructEditorStepStruct> undoSteps;
    private ObjectArrayList<ConstructEditorStepStruct> redoSteps;

    // Status
    private String statusMessage;
    private int revision;
    private int listRevision;

    // Base \\

    @Override
    protected void create() {

        // Internal
        this.constructDocumentBranch = create(ConstructDocumentBranch.class);
        this.constructPaintBranch = create(ConstructPaintBranch.class);
        this.constructPlaceBranch = create(ConstructPlaceBranch.class);
        this.constructRuleBranch = create(ConstructRuleBranch.class);

        // Document
        this.parts = new ObjectArrayList<>();
        this.origin = new int[EngineSetting.AXIS_COUNT];

        // Shown
        this.shownCells = new Long2ObjectOpenHashMap<>();
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;

        // Choice
        this.layer = ConstructEditorLayer.BLOCKS;
        this.architectureName = "";
        this.slot2Block = new Object2ObjectOpenHashMap<>();
        this.furnishing2Item = new Object2ObjectOpenHashMap<>();
        this.chosenCovering = "";
        this.chosenContent = "";
        this.chosenFurnishing = "";
        this.chosenLoot = "";
        this.chosenNpc = "";

        // Palette
        this.listedEntries = new ObjectArrayList<>();

        // Stroke
        this.fillQueue = new LongArrayList();
        this.fillSeen = new LongOpenHashSet();

        // Rule
        this.ruleKind = PlacementPreviewKind.NONE;
        this.claimBoxes = new IntArrayList();
        this.targetBox = new IntArrayList(EngineSetting.AXIS_COUNT * 2);

        // History
        this.undoSteps = new ObjectArrayList<>();
        this.redoSteps = new ObjectArrayList<>();

        // Status
        this.statusMessage = "";
    }

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
        this.toolManager = get(ToolManager.class);
        this.blockManager = get(BlockManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.contentManager = get(ContentManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.subVoxelManager = get(SubVoxelManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_CONSTRUCTS, this::applySelection);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_CONSTRUCTS, this::applyChange);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_CONSTRUCTS, this::applyDelete);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_ARCHITECTURES, this::applyArchitectureChange);
    }

    // Selection \\

    // A construct picked in the Palette tab, opened in the Hierarchy and the Info Panel alike
    public void selectConstruct(String selectedName) {

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_CONSTRUCTS, selectedName, selectedName);
        chooseConstruct(selectedName);
    }

    // A construct picked in the Hierarchy opened only when it lays blocks
    private void applySelection(InfoEntryStruct entry) {

        if (laysBlocks(entry))
            chooseConstruct(entry.getEntryName());
    }

    private void chooseConstruct(String selectedName) {

        if (Objects.equals(selectedName, constructName))
            return;

        endStroke();
        this.constructName = selectedName;
        undoSteps.clear();
        redoSteps.clear();
        readParts();
    }

    // The entry changed from anywhere but this editor read again, its history let go
    private void applyChange(InfoEntryStruct entry) {

        if (committing || !entry.getEntryName().equals(constructName))
            return;

        undoSteps.clear();
        redoSteps.clear();
        readParts();
    }

    private void applyDelete(InfoEntryStruct entry) {

        if (!entry.getEntryName().equals(constructName))
            return;

        this.constructName = null;
        parts.clear();
        notifyChanged();
    }

    private void applyArchitectureChange(InfoEntryStruct entry) {

        if (entry.getEntryName().equals(architectureName))
            chooseArchitecture(architectureName);
    }

    // Every layer read from the entry, the same one picked by name where it still stands, the top one otherwise
    private void readParts() {

        String pickedName = parts.isEmpty() ? null : part().getName();
        InfoEntryStruct entry = findEntry();

        parts.clear();

        if (entry != null)
            constructDocumentBranch.read(entry.getArpg(), parts, origin);

        this.partIndex = Math.max(0, parts.size() - 1);

        for (int i = 0; i < parts.size(); i++)
            if (parts.get(i).getName().equals(pickedName))
                this.partIndex = i;

        notifyChanged();
    }

    // The construct opened in the Hierarchy so the Info Panel's own New and Duplicate act on it — false with none
    public boolean focusConstruct() {

        if (constructName == null) {
            setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_NONE);
            return false;
        }

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName, constructName);
        return true;
    }

    // Layers \\

    // Every layer, top first, each a group holding its fixed jobs, its eye showing or hiding all it lays
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        ConstructEditorLayer[] jobs = ConstructEditorLayer.values();

        for (int i = parts.size() - 1; i >= 0; i--) {

            ConstructEditorPartStruct part = parts.get(i);
            LayerNodeStruct group = new LayerNodeStruct(
                    part.getName(), part.getName(), i == partIndex, true, part.isShown());

            for (int j = 0; j < jobs.length; j++)
                group.addChild(new LayerNodeStruct(
                        toLayerKey(part, jobs[j]), jobs[j].label, i == partIndex && jobs[j] == layer));

            roots.add(group);
        }
    }

    // A layer picked keeps the job picked; a job picked is picked in its layer
    public void selectLayer(String layerKey) {

        int separator = layerKey.lastIndexOf(EditorSetting.CONSTRUCT_EDITOR_LAYER_SEPARATOR);
        int picked = findPart(separator < 0 ? layerKey : layerKey.substring(0, separator));

        if (picked == EngineSetting.INDEX_NOT_FOUND)
            return;

        endStroke();
        this.partIndex = picked;

        if (separator >= 0)
            this.layer = ConstructEditorLayer.valueOf(layerKey.substring(separator + 1));

        notifyChanged();
    }

    // A layer's eye: shown or hidden in the editor only, never in the game
    public void toggleLayerShown(String layerKey) {

        int picked = findPart(layerKey);

        if (picked == EngineSetting.INDEX_NOT_FOUND)
            return;

        parts.get(picked).setShown(!parts.get(picked).isShown());
        notifyChanged();
    }

    // A new empty layer standing just above the one picked, and picked
    public void addLayer() {

        if (constructName == null)
            return;

        beginStep();
        parts.add(partIndex + 1, new ConstructEditorPartStruct(resolveFreeName()));
        this.partIndex++;
        this.strokeChanged = true;
        endStroke();
    }

    // The layer picked taken away with all it lays, the last layer always kept
    public void removeLayer() {

        if (constructName == null || parts.size() <= 1) {
            setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_LAST_LAYER);
            return;
        }

        beginStep();
        parts.remove(partIndex);
        this.partIndex = Math.min(partIndex, parts.size() - 1);
        this.strokeChanged = true;
        endStroke();
    }

    // The layer picked moved one place up or down the stack, staying picked
    public void moveLayer(int direction) {

        int target = partIndex + direction;

        if (constructName == null || target < 0 || target >= parts.size())
            return;

        beginStep();
        parts.add(target, parts.remove(partIndex));
        this.partIndex = target;
        this.strokeChanged = true;
        endStroke();
    }

    // Whether a name may be given to the layer picked: not empty, not another layer's, never holding the separator
    public boolean isLayerNameAvailable(String name) {
        return !name.isBlank() && name.indexOf(EditorSetting.CONSTRUCT_EDITOR_LAYER_SEPARATOR) < 0
                && (findPart(name) == EngineSetting.INDEX_NOT_FOUND || findPart(name) == partIndex);
    }

    public void renameLayer(String name) {

        if (constructName == null || parts.isEmpty() || !isLayerNameAvailable(name))
            return;

        beginStep();
        part().setName(name.strip());
        this.strokeChanged = true;
        endStroke();
    }

    public String getLayerName() {
        return parts.isEmpty() ? "" : part().getName();
    }

    private String resolveFreeName() {

        int number = parts.size() + 1;

        while (findPart(EditorSetting.CONSTRUCT_EDITOR_LAYER_NAME + InfoSetting.INFO_LABEL_WORD_SEPARATOR
                + number) != EngineSetting.INDEX_NOT_FOUND)
            number++;

        return EditorSetting.CONSTRUCT_EDITOR_LAYER_NAME + InfoSetting.INFO_LABEL_WORD_SEPARATOR + number;
    }

    private int findPart(String name) {

        for (int i = 0; i < parts.size(); i++)
            if (parts.get(i).getName().equals(name))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private String toLayerKey(ConstructEditorPartStruct part, ConstructEditorLayer job) {
        return part.getName() + EditorSetting.CONSTRUCT_EDITOR_LAYER_SEPARATOR + job.name();
    }

    private ConstructEditorPartStruct part() {
        return parts.get(partIndex);
    }

    // Palette \\

    // Every construct, then what the job picked paints with
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(EditorSetting.CONSTRUCT_EDITOR_PALETTE_CONSTRUCTS));
        PaletteRowUtility.addEntryRows(
                infoManager, rows, InfoSetting.INFO_SCHEMA_CONSTRUCTS,
                EditorSetting.CONSTRUCT_EDITOR_ROW_CONSTRUCT, constructName, ConstructEditorManager::laysBlocks);

        if (constructName == null)
            return;

        switch (layer) {
            case BLOCKS -> addBlockRows(rows);
            case COVERAGE -> addChoiceRows(rows, EditorSetting.CONSTRUCT_EDITOR_ROW_COVERING, chosenCovering);
            case CONTENTS -> addChoiceRows(rows, EditorSetting.CONSTRUCT_EDITOR_ROW_CONTENT, chosenContent);
            case FURNITURE -> addFurnitureRows(rows);
            case ENTITIES -> addChoiceRows(rows, EditorSetting.CONSTRUCT_EDITOR_ROW_NPC, chosenNpc);
        }
    }

    // None, then every entry of the job's schema
    private void addChoiceRows(ObjectArrayList<CharacterViewRowStruct> rows, String prefix, String chosen) {

        rows.add(CharacterViewRowStruct.header(layer.label));
        rows.add(CharacterViewRowStruct.item(prefix, EditorSetting.CONSTRUCT_EDITOR_LABEL_NONE, chosen.isEmpty()));
        PaletteRowUtility.addEntryRows(
                infoManager, rows, layer.schemaName, prefix, chosen);
    }

    // Every furnishing table, then the loot its containers are filled with, then the turn it stands at
    private void addFurnitureRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(layer.label));
        PaletteRowUtility.addEntryRows(
                infoManager, rows, layer.schemaName, EditorSetting.CONSTRUCT_EDITOR_ROW_FURNISHING, chosenFurnishing);

        rows.add(CharacterViewRowStruct.header(EditorSetting.CONSTRUCT_EDITOR_PALETTE_LOOT));
        rows.add(CharacterViewRowStruct.item(
                EditorSetting.CONSTRUCT_EDITOR_ROW_LOOT, EditorSetting.CONSTRUCT_EDITOR_LABEL_NONE,
                chosenLoot.isEmpty()));
        PaletteRowUtility.addEntryRows(
                infoManager, rows, InfoSetting.INFO_SCHEMA_LOOT_TABLES,
                EditorSetting.CONSTRUCT_EDITOR_ROW_LOOT, chosenLoot);

        rows.add(CharacterViewRowStruct.header(EditorSetting.CONSTRUCT_EDITOR_PALETTE_TURN));

        for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++)
            rows.add(CharacterViewRowStruct.item(
                    EditorSetting.CONSTRUCT_EDITOR_ROW_TURN + spin,
                    EditorSetting.CONSTRUCT_EDITOR_TURN_LABELS[spin],
                    spin == chosenSpin));
    }

    // The architectures it may be shown built in, the slots the one chosen fills, its own entries and every block
    private void addBlockRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(EditorSetting.CONSTRUCT_EDITOR_PALETTE_ARCHITECTURES));
        rows.add(CharacterViewRowStruct.item(
                EditorSetting.CONSTRUCT_EDITOR_ROW_ARCHITECTURE, EditorSetting.CONSTRUCT_EDITOR_LABEL_AS_AUTHORED,
                architectureName.isEmpty()));
        PaletteRowUtility.addEntryRows(
                infoManager, rows, InfoSetting.INFO_SCHEMA_ARCHITECTURES,
                EditorSetting.CONSTRUCT_EDITOR_ROW_ARCHITECTURE, architectureName);

        if (!slot2Block.isEmpty()) {

            rows.add(CharacterViewRowStruct.header(architectureName + EditorSetting.CONSTRUCT_EDITOR_PALETTE_SLOTS));

            ObjectArrayList<String> slots = new ObjectArrayList<>(slot2Block.keySet());
            slots.sort(null);

            for (int i = 0; i < slots.size(); i++)
                rows.add(CharacterViewRowStruct.item(
                        EditorSetting.CONSTRUCT_EDITOR_ROW_SLOT + slots.get(i),
                        LabelUtility.toWords(slots.get(i).replace(WorldSetting.ARCHITECTURE_SLOT_SEPARATOR,
                                InfoSetting.INFO_KEY_WORD_SEPARATOR))
                                + EditorSetting.CONSTRUCT_EDITOR_LABEL_SEPARATOR
                                + toBlockLabel(slot2Block.get(slots.get(i))),
                        chosenEntry != null && slots.get(i).equals(ArpgUtility.getString(chosenEntry, "slot", ""))));
        }

        rows.add(CharacterViewRowStruct.header(EditorSetting.CONSTRUCT_EDITOR_PALETTE_ENTRIES));
        gatherListedEntries();

        for (int i = 0; i < listedEntries.size(); i++)
            rows.add(CharacterViewRowStruct.item(
                    EditorSetting.CONSTRUCT_EDITOR_ROW_ENTRY + i,
                    describeEntry(listedEntries.get(i)),
                    isChosen(listedEntries.get(i))));

        rows.add(CharacterViewRowStruct.header(EditorSetting.CONSTRUCT_EDITOR_PALETTE_BLOCKS));

        int blockIDCount = blockManager.getBlockIDCount();

        for (int blockID = EngineSetting.REGISTRY_RESERVED_ID + 1; blockID < blockIDCount; blockID++) {

            BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(blockID);
            String name = blockHandle.getBlockName();

            rows.add(CharacterViewRowStruct.item(
                    EditorSetting.CONSTRUCT_EDITOR_ROW_BLOCK + name, blockHandle.getLocalName(),
                    chosenEntry != null && chosenEntry.size() == 1
                            && name.equals(ArpgUtility.getString(chosenEntry, "block", ""))));
        }
    }

    // Every distinct block entry any layer lays, in the order first met
    private void gatherListedEntries() {

        listedEntries.clear();

        ObjectArrayList<String> texts = new ObjectArrayList<>();

        for (int i = 0; i < parts.size(); i++)
            for (ArpgObjectStruct entry : parts.get(i).getCells().values()) {

                String text = ArpgUtility.formatCompactText(entry);

                if (!texts.contains(text)) {
                    texts.add(text);
                    listedEntries.add(entry);
                }
            }
    }

    private boolean isChosen(ArpgObjectStruct entry) {
        return chosenEntry != null
                && ArpgUtility.formatCompactText(chosenEntry).equals(ArpgUtility.formatCompactText(entry));
    }

    // A Palette row chosen: a construct, an architecture to show it in, or what the job paints with
    public void choosePaletteRow(String rowKey) {

        if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_CONSTRUCT))
            selectConstruct(after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_CONSTRUCT));
        else if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_ARCHITECTURE))
            chooseArchitecture(after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_ARCHITECTURE));
        else if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_SLOT))
            chooseSlot(after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_SLOT));
        else if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_ENTRY))
            chooseEntry(listedEntries.get(Integer.parseInt(after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_ENTRY))));
        else if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_BLOCK))
            chooseBlock(after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_BLOCK));
        else if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_COVERING))
            this.chosenCovering = after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_COVERING);
        else if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_CONTENT))
            this.chosenContent = after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_CONTENT);
        else if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_FURNISHING))
            this.chosenFurnishing = after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_FURNISHING);
        else if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_LOOT))
            this.chosenLoot = after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_LOOT);
        else if (rowKey.startsWith(EditorSetting.CONSTRUCT_EDITOR_ROW_TURN))
            this.chosenSpin = Integer.parseInt(after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_TURN));
        else
            this.chosenNpc = after(rowKey, EditorSetting.CONSTRUCT_EDITOR_ROW_NPC);

        notifyChanged();
    }

    private String after(String rowKey, String prefix) {
        return rowKey.substring(prefix.length());
    }

    // The architecture the construct is shown built in, empty to show it as authored: its block and furniture slots
    private void chooseArchitecture(String chosenName) {

        this.architectureName = chosenName;
        slot2Block.clear();
        furnishing2Item.clear();

        InfoEntryStruct entry = chosenName.isEmpty()
                ? null
                : infoManager.findEntry(InfoSetting.INFO_SCHEMA_ARCHITECTURES, chosenName, chosenName);

        if (entry != null && ArpgUtility.hasObject(entry.getArpg(), "blocks")) {

            ArpgObjectStruct blocksArpg = entry.getArpg().getAsObject("blocks");

            for (String group : blocksArpg.keySet())
                if (ArpgUtility.hasObject(blocksArpg, group))
                    for (String place : blocksArpg.getAsObject(group).keySet())
                        slot2Block.put(
                                group + WorldSetting.ARCHITECTURE_SLOT_SEPARATOR + place,
                                blocksArpg.getAsObject(group).get(place).getAsString());
        }

        if (entry != null && ArpgUtility.hasObject(entry.getArpg(), "furniture")) {

            ArpgObjectStruct furnitureArpg = entry.getArpg().getAsObject("furniture");

            for (String table : furnitureArpg.keySet())
                furnishing2Item.put(table, furnitureArpg.get(table).getAsString());
        }

        notifyChanged();
    }

    // A slot laid with the block the architecture fills it with, so the construct is authored in that look
    private void chooseSlot(String slotName) {

        ArpgObjectStruct entry = new ArpgObjectStruct();
        entry.addProperty("block", slot2Block.get(slotName));
        entry.addProperty("slot", slotName);
        chooseEntry(entry);
    }

    private void chooseBlock(String blockName) {

        ArpgObjectStruct entry = new ArpgObjectStruct();
        entry.addProperty("block", blockName);
        chooseEntry(entry);
    }

    private void chooseEntry(ArpgObjectStruct entry) {
        this.chosenEntry = entry;
    }

    // Tools \\

    // Whether Ctrl is held, turning the next Brush or Fill stroke to taking away
    public void setInverted(boolean inverted) {
        this.inverted = inverted;
    }

    // The places to a block the pointer's ray is cast through on the Blocks job: two, each an octant, while partial
    // blocks are laid or Place breaks, as a blow breaks a subdivided cell octant by octant; one otherwise
    public int getCastResolution() {

        if (layer != ConstructEditorLayer.BLOCKS)
            return 1;

        boolean breaking = inverted && toolManager.getTool(ToolCanvas.CONSTRUCT) == EditorTool.PLACE;
        boolean partial = Math.round(toolManager.getOption(ToolCanvas.CONSTRUCT, ToolOption.PIECE))
                == EditorSetting.TOOL_PIECE_PARTIAL;

        return breaking || partial ? EngineSetting.SUB_BLOCK_DIVISIONS : 1;
    }

    // A press on the place struck, in the grid the ray was cast through, or on the ground below the construct where
    // nothing is struck
    public void pressTool(int placeX, int placeY, int placeZ, Direction3Vector face) {

        EditorTool tool = toolManager.getTool(ToolCanvas.CONSTRUCT);

        if (constructName == null || parts.isEmpty() || tool == EditorTool.HAND)
            return;

        if (!part().isShown()) {
            setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_HIDDEN);
            return;
        }

        this.strokeErasing = inverted;
        this.strokeResolution = getCastResolution();

        long cell = placeX >= 0 && placeY >= 0 && placeZ >= 0
                ? Coordinate3Long.pack(
                        placeX / strokeResolution, placeY / strokeResolution, placeZ / strokeResolution)
                : Long.MIN_VALUE;

        if (tool == EditorTool.PICK) {
            pick(cell);
            return;
        }

        if (tool == EditorTool.PLACE) {
            place(placeX, placeY, placeZ, face);
            return;
        }

        beginStep();

        if (tool == EditorTool.FILL) {
            fill(cell);
            endStroke();
            return;
        }

        this.stroking = true;
        this.lastStrokeCell = Long.MIN_VALUE;
        this.strokeAxis = EngineSetting.INDEX_NOT_FOUND;
        dragTool(placeX, placeY, placeZ, face);
    }

    // The stroke carried on to the place the pointer now strikes, each stamped once as the pointer reaches it
    public void dragTool(int placeX, int placeY, int placeZ, Direction3Vector face) {

        if (!stroking)
            return;

        boolean against = isBuilding() && face != null;
        int centerX = against ? placeX + face.x : placeX;
        int centerY = against ? placeY + face.y : placeY;
        int centerZ = against ? placeZ + face.z : placeZ;
        long center = Coordinate3Long.pack(Math.max(0, centerX), Math.max(0, centerY), Math.max(0, centerZ));

        if (center == lastStrokeCell || !holdsPlane(centerX, centerY, centerZ, face))
            return;

        this.lastStrokeCell = center;
        stamp(centerX, centerY, centerZ);
    }

    // Whether a stamp lies on the plane the stroke began on, the first fixing it; a stroke that only paints the
    // cells it passes over, a covering or a content, goes anywhere
    private boolean holdsPlane(int centerX, int centerY, int centerZ, Direction3Vector face) {

        if (face == null || layer == ConstructEditorLayer.COVERAGE || layer == ConstructEditorLayer.CONTENTS)
            return true;

        int axis = face.x != 0 ? EngineSetting.AXIS_X : face.y != 0 ? EngineSetting.AXIS_Y : EngineSetting.AXIS_Z;
        int plane = axis == EngineSetting.AXIS_X ? centerX : axis == EngineSetting.AXIS_Y ? centerY : centerZ;

        if (strokeAxis == EngineSetting.INDEX_NOT_FOUND) {
            this.strokeAxis = axis;
            this.strokePlane = plane;
        }

        return axis == strokeAxis && plane == strokePlane;
    }

    public void releaseTool() {
        endStroke();
    }

    // Whether the tool puts something new against the face struck: the Brush laying blocks, furniture or NPCs
    private boolean isBuilding() {
        return toolManager.getTool(ToolCanvas.CONSTRUCT) == EditorTool.BRUSH && !strokeErasing
                && (layer == ConstructEditorLayer.BLOCKS || layer == ConstructEditorLayer.FURNITURE
                        || layer == ConstructEditorLayer.ENTITIES);
    }

    // Every place of the stroke's grid within the Brush's Size of a centre given the tool's work, furniture and NPCs
    // one cell alone; the construct shifted up first, by whole cells, where the tool builds past its low edge
    private void stamp(int centerX, int centerY, int centerZ) {

        boolean single = layer == ConstructEditorLayer.FURNITURE || layer == ConstructEditorLayer.ENTITIES;
        int reach = single
                ? 0
                : Math.max(0, Math.round(toolManager.getOption(ToolCanvas.CONSTRUCT, ToolOption.SIZE)) - 1);

        if (isBuilding()) {

            int shiftX = Math.ceilDiv(Math.max(0, reach - centerX), strokeResolution);
            int shiftY = Math.ceilDiv(Math.max(0, reach - centerY), strokeResolution);
            int shiftZ = Math.ceilDiv(Math.max(0, reach - centerZ), strokeResolution);

            shift(shiftX, shiftY, shiftZ);
            centerX += shiftX * strokeResolution;
            centerY += shiftY * strokeResolution;
            centerZ += shiftZ * strokeResolution;
        }

        for (int y = centerY - reach; y <= centerY + reach; y++)
            for (int z = centerZ - reach; z <= centerZ + reach; z++)
                for (int x = centerX - reach; x <= centerX + reach; x++)
                    if (x >= 0 && y >= 0 && z >= 0)
                        applyPlace(x, y, z);
    }

    // One place of the stroke's grid given the tool's work: a whole cell, or one octant of it
    private void applyPlace(int placeX, int placeY, int placeZ) {

        long cell = Coordinate3Long.pack(
                placeX / strokeResolution, placeY / strokeResolution, placeZ / strokeResolution);

        if (strokeResolution == 1) {
            apply(cell);
            return;
        }

        applyPiece(cell, SubBlockUtility.getOctant(
                placeX % strokeResolution, placeY % strokeResolution, placeZ % strokeResolution));
    }

    // Every layer's cells and the origin moved up together, so furniture and NPCs, placed from the origin, hold
    private void shift(int shiftX, int shiftY, int shiftZ) {

        if (shiftX == 0 && shiftY == 0 && shiftZ == 0)
            return;

        for (int i = 0; i < parts.size(); i++) {

            Long2ObjectOpenHashMap<ArpgObjectStruct> cells = parts.get(i).getCells();
            Long2ObjectOpenHashMap<ArpgObjectStruct> shifted = new Long2ObjectOpenHashMap<>(cells.size());

            for (Long2ObjectOpenHashMap.Entry<ArpgObjectStruct> cell : cells.long2ObjectEntrySet())
                shifted.put(Coordinate3Long.pack(
                        Coordinate3Long.unpackX(cell.getLongKey()) + shiftX,
                        Coordinate3Long.unpackY(cell.getLongKey()) + shiftY,
                        Coordinate3Long.unpackZ(cell.getLongKey()) + shiftZ), cell.getValue());

            cells.clear();
            cells.putAll(shifted);
        }

        origin[0] += shiftX;
        origin[1] += shiftY;
        origin[2] += shiftZ;

        if (strokeAxis != EngineSetting.INDEX_NOT_FOUND)
            this.strokePlane += strokeResolution * (strokeAxis == EngineSetting.AXIS_X
                    ? shiftX
                    : strokeAxis == EngineSetting.AXIS_Y ? shiftY : shiftZ);

        this.lastStrokeCell = Long.MIN_VALUE;
        this.strokeChanged = true;
    }

    // Every cell of the layer joined face to face to the one struck and laid alike given the tool's work
    private void fill(long start) {

        Long2ObjectOpenHashMap<ArpgObjectStruct> cells = part().getCells();
        ArpgObjectStruct match = cells.get(start);

        if (match == null || layer == ConstructEditorLayer.FURNITURE || layer == ConstructEditorLayer.ENTITIES)
            return;

        fillQueue.clear();
        fillSeen.clear();
        fillQueue.add(start);
        fillSeen.add(start);

        while (!fillQueue.isEmpty() && fillSeen.size() <= WorldSetting.CONSTRUCT_MAX_BLOCK_COUNT) {

            long cell = fillQueue.removeLong(fillQueue.size() - 1);
            int x = Coordinate3Long.unpackX(cell);
            int y = Coordinate3Long.unpackY(cell);
            int z = Coordinate3Long.unpackZ(cell);

            for (int i = 0; i < Direction3Vector.VALUES.length; i++) {

                Direction3Vector direction = Direction3Vector.VALUES[i];

                if (x + direction.x < 0 || y + direction.y < 0 || z + direction.z < 0)
                    continue;

                long neighbour = Coordinate3Long.pack(x + direction.x, y + direction.y, z + direction.z);

                if (cells.get(neighbour) == match && fillSeen.add(neighbour))
                    fillQueue.add(neighbour);
            }
        }

        for (long cell : fillSeen)
            apply(cell);
    }

    // One cell given the tool's work on the job picked, in the layer picked
    private void apply(long cell) {

        EditorTool tool = toolManager.getTool(ToolCanvas.CONSTRUCT);

        switch (layer) {
            case BLOCKS -> applyBlock(cell, tool);
            case COVERAGE, CONTENTS -> applyPaint(cell, tool);
            case FURNITURE -> applyFurniture(cell);
            case ENTITIES -> applySpawn(cell);
        }
    }

    // The Brush lays the block chosen in empty cells, Fill lays it over the cells filled, either takes blocks away
    // with Ctrl
    private void applyBlock(long cell, EditorTool tool) {

        Long2ObjectOpenHashMap<ArpgObjectStruct> cells = part().getCells();
        ArpgObjectStruct entry = cells.get(cell);

        if (strokeErasing) {

            if (entry != null) {
                cells.remove(cell);
                markChanged();
            }

            return;
        }

        if (chosenEntry == null) {
            setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_NO_CHOICE);
            return;
        }

        if ((tool == EditorTool.BRUSH && entry != null)
                || (entry == null && countCells() >= WorldSetting.CONSTRUCT_MAX_BLOCK_COUNT))
            return;

        cells.put(cell, chosenEntry);
        markChanged();
    }

    // One octant of a cell laid with the block chosen, or taken away with Ctrl; a cell keeps one block, so an octant
    // joins a cell only where it lays that block alike, and a cell left with no octant is emptied
    private void applyPiece(long cell, int octant) {

        Long2ObjectOpenHashMap<ArpgObjectStruct> cells = part().getCells();
        ArpgObjectStruct entry = cells.get(cell);
        int bit = SubBlockUtility.getOctantBit(octant);
        int mask = entry != null ? constructPaintBranch.resolveMask(entry) : GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        if (strokeErasing) {

            if (!SubBlockUtility.hasOctant(mask, octant))
                return;

            if (mask == bit)
                cells.remove(cell);
            else
                cells.put(cell, constructPaintBranch.withMask(entry, mask & ~bit));

            markChanged();
            return;
        }

        if (chosenEntry == null) {
            setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_NO_CHOICE);
            return;
        }

        if (!constructPaintBranch.takesOctants(chosenEntry)) {
            setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_NOT_PARTIAL);
            return;
        }

        if (entry == null) {

            if (countCells() >= WorldSetting.CONSTRUCT_MAX_BLOCK_COUNT)
                return;

            cells.put(cell, constructPaintBranch.withMask(chosenEntry, bit));
            markChanged();
            return;
        }

        if (SubBlockUtility.hasOctant(mask, octant) || !constructPaintBranch.isSameBlock(entry, chosenEntry))
            return;

        cells.put(cell, constructPaintBranch.withMask(entry, mask | bit));
        markChanged();
    }

    // A covering or a content painted on, or taken from, a cell the layer lays
    private void applyPaint(long cell, EditorTool tool) {

        Long2ObjectOpenHashMap<ArpgObjectStruct> cells = part().getCells();
        ArpgObjectStruct entry = cells.get(cell);

        if (entry == null)
            return;

        ArpgObjectStruct painted = strokeErasing
                ? constructPaintBranch.clear(layer, entry)
                : constructPaintBranch.paint(
                        layer, entry, layer == ConstructEditorLayer.COVERAGE ? chosenCovering : chosenContent,
                        resolveCoverageLevel());

        if (painted == entry)
            return;

        cells.put(cell, painted);
        markChanged();
    }

    // The furniture chosen stood in the cell, any standing there before replaced; Ctrl takes it away
    private void applyFurniture(long cell) {

        ObjectArrayList<ArpgObjectStruct> furnishings = part().getFurnishings();
        boolean removed = constructPlaceBranch.remove(furnishings, cell, origin);

        if (!strokeErasing) {

            if (chosenFurnishing.isEmpty()) {
                setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_NO_CHOICE);
                return;
            }

            furnishings.add(constructPlaceBranch.createFurnishing(
                    chosenFurnishing, chosenLoot, chosenSpin, cell, origin));
            removed = true;
        }

        if (removed)
            markChanged();
    }

    // The NPC chosen placed in the cell, any living there before replaced; Ctrl takes them away
    private void applySpawn(long cell) {

        ObjectArrayList<ArpgObjectStruct> spawns = part().getSpawns();
        boolean removed = constructPlaceBranch.remove(spawns, cell, origin);

        if (!strokeErasing) {

            if (chosenNpc.isEmpty()) {
                setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_NO_CHOICE);
                return;
            }

            spawns.add(constructPlaceBranch.createSpawn(chosenNpc, cell, origin));
            removed = true;
        }

        if (removed)
            markChanged();
    }

    // What the cell struck holds in the layer taken up as the job's choice
    private void pick(long cell) {

        ConstructEditorPartStruct part = part();

        switch (layer) {
            case BLOCKS -> pickEntry(part.getCells().get(cell));
            case COVERAGE -> pickValue(part.getCells().get(cell), true);
            case CONTENTS -> pickValue(part.getCells().get(cell), false);
            case FURNITURE -> pickFurnishing(constructPlaceBranch.find(part.getFurnishings(), cell, origin));
            case ENTITIES -> pickNpc(constructPlaceBranch.find(part.getSpawns(), cell, origin));
        }

        notifyChanged();
    }

    private void pickEntry(ArpgObjectStruct entry) {

        if (entry != null)
            chooseEntry(entry);
    }

    private void pickValue(ArpgObjectStruct entry, boolean covering) {

        if (entry == null)
            return;

        if (covering)
            this.chosenCovering = ArpgUtility.getString(entry, layer.field, "");
        else
            this.chosenContent = ArpgUtility.getString(entry, layer.field, "");
    }

    private void pickFurnishing(ArpgObjectStruct entry) {

        if (entry == null)
            return;

        this.chosenFurnishing = ArpgUtility.getString(entry, "furnishing", "");
        this.chosenLoot = ArpgUtility.getString(entry, "loot", "");
        this.chosenSpin = ArpgUtility.getInt(entry, "spin", 0);
    }

    private void pickNpc(ArpgObjectStruct entry) {

        if (entry != null)
            this.chosenNpc = ArpgUtility.getString(entry, "npc", "");
    }

    // The covering's level the Brush's Strength gives, never under one
    private int resolveCoverageLevel() {
        return Math.max(1, Math.round(
                toolManager.getOption(ToolCanvas.CONSTRUCT, ToolOption.STRENGTH) * WorldSetting.COVERAGE_LEVEL_MAX));
    }

    private int countCells() {

        int count = 0;

        for (int i = 0; i < parts.size(); i++)
            count += parts.get(i).getCells().size();

        return count;
    }

    private void markChanged() {

        this.strokeChanged = true;
        notifyChanged();
    }

    // Place \\

    // What Place would do at the place struck, by the game's rules, as the frame or ghost shown over it
    public void previewPlace(
            int placeX,
            int placeY,
            int placeZ,
            Direction3Vector face,
            VoxelPreviewPlacementStruct out) {

        out.clear();

        if (constructName == null || parts.isEmpty() || !part().isShown())
            return;

        resolveRule(placeX, placeY, placeZ, face, getCastResolution(), inverted);

        if (ruleKind == PlacementPreviewKind.NONE)
            return;

        if (ruleKind == PlacementPreviewKind.ITEM) {
            out.setItem(ruleValid, ruleItem, ruleX, ruleY, ruleZ, ruleOrientation);
            return;
        }

        boolean octant = ruleOctant != EngineSetting.INDEX_NOT_FOUND;
        float size = octant ? GeometrySetting.SUB_BLOCK_SIZE : EngineSetting.BLOCK_SIZE;

        out.setFrame(
                ruleKind,
                ruleValid,
                ruleX + (octant ? SubBlockUtility.getOctantX(ruleOctant) * size : 0f),
                ruleY + (octant ? SubBlockUtility.getOctantY(ruleOctant) * size : 0f),
                ruleZ + (octant ? SubBlockUtility.getOctantZ(ruleOctant) * size : 0f),
                size);
    }

    // One piece laid, broken, painted or stood as a player would, and only where the game takes it, as one step
    private void place(int placeX, int placeY, int placeZ, Direction3Vector face) {

        resolveRule(placeX, placeY, placeZ, face, strokeResolution, strokeErasing);

        if (ruleKind == PlacementPreviewKind.NONE)
            return;

        if (!ruleValid) {
            setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_REFUSED);
            return;
        }

        beginStep();

        if (!strokeErasing)
            holdRuleCell();

        long cell = Coordinate3Long.pack(ruleX, ruleY, ruleZ);

        switch (layer) {
            case BLOCKS -> placeBlock(cell);
            case COVERAGE, CONTENTS -> applyPaint(cell, EditorTool.PLACE);
            case FURNITURE -> applyFurniture(cell);
            case ENTITIES -> applySpawn(cell);
        }

        endStroke();
    }

    // The construct shifted up by whole cells where the rule's cell lies below its corner, the cell following it
    private void holdRuleCell() {

        int shiftX = Math.max(0, -ruleX);
        int shiftY = Math.max(0, -ruleY);
        int shiftZ = Math.max(0, -ruleZ);

        this.strokeAxis = EngineSetting.INDEX_NOT_FOUND;
        shift(shiftX, shiftY, shiftZ);
        this.ruleX += shiftX;
        this.ruleY += shiftY;
        this.ruleZ += shiftZ;
    }

    // The rule's block cell laid with the mask the game gives it, or broken down to it, an empty cell taken away
    private void placeBlock(long cell) {

        Long2ObjectOpenHashMap<ArpgObjectStruct> cells = part().getCells();

        if (ruleMask == GeometrySetting.SUB_BLOCK_MASK_EMPTY)
            cells.remove(cell);
        else
            cells.put(cell, constructPaintBranch.withMask(strokeErasing ? cells.get(cell) : ruleBase, ruleMask));

        markChanged();
    }

    // What Place does at the place struck by the game's rules, written to the rule's fields: building and setting
    // down work the cell against the face struck, breaking and painting the one struck; on a grid of octants the
    // octant is kept
    private void resolveRule(
            int placeX,
            int placeY,
            int placeZ,
            Direction3Vector face,
            int resolution,
            boolean breaking) {

        boolean painting = layer == ConstructEditorLayer.COVERAGE || layer == ConstructEditorLayer.CONTENTS;
        boolean against = !breaking && !painting && face != null;

        this.ruleKind = PlacementPreviewKind.NONE;
        this.ruleValid = false;

        if (!against && placeY < 0)
            return;

        int targetX = against ? placeX + face.x : placeX;
        int targetY = against ? placeY + face.y : placeY;
        int targetZ = against ? placeZ + face.z : placeZ;

        this.ruleX = Math.floorDiv(targetX, resolution);
        this.ruleY = Math.floorDiv(targetY, resolution);
        this.ruleZ = Math.floorDiv(targetZ, resolution);
        this.ruleOctant = resolution == 1
                ? EngineSetting.INDEX_NOT_FOUND
                : SubBlockUtility.getOctant(
                        Math.floorMod(targetX, resolution),
                        Math.floorMod(targetY, resolution),
                        Math.floorMod(targetZ, resolution));
        this.ruleKind = breaking ? PlacementPreviewKind.BREAK : PlacementPreviewKind.PLACE;

        ArpgObjectStruct shown = findCell(getShownCells());
        ArpgObjectStruct own = findCell(part().getCells());

        switch (layer) {
            case BLOCKS -> resolveBlockRule(shown, own, breaking, resolution != 1);
            case COVERAGE, CONTENTS -> resolvePaintRule(own, breaking);
            case FURNITURE -> resolveFurnitureRule(breaking);
            case ENTITIES -> resolveSpawnRule(shown, breaking);
        }
    }

    // A block or one octant of it laid by the game's building rule, never into space furniture claims nor past the
    // blocks a construct holds; or broken where the game breaks it, a subdivided cell octant by octant
    private void resolveBlockRule(ArpgObjectStruct shown, ArpgObjectStruct own, boolean breaking, boolean subBlock) {

        if (breaking) {

            if (own == null) {
                this.ruleKind = shown != null ? PlacementPreviewKind.BREAK : PlacementPreviewKind.NONE;
                this.ruleOctant = EngineSetting.INDEX_NOT_FOUND;
                return;
            }

            int mask = constructPaintBranch.resolveMask(own);

            if (!SubBlockUtility.isSubdivided(mask))
                this.ruleOctant = EngineSetting.INDEX_NOT_FOUND;

            this.ruleMask = SubBlockUtility.resolveBrokenMask(mask, ruleOctant);
            this.ruleValid = constructRuleBranch.isBreakable(own);
            return;
        }

        if (chosenEntry == null)
            return;

        this.ruleMask = constructRuleBranch.resolvePlacedMask(shown, chosenEntry, ruleOctant, subBlock);
        this.ruleBase = shown != null && constructPaintBranch.isSameBlock(shown, chosenEntry) ? shown : chosenEntry;

        if (ruleMask == GeometrySetting.SUB_BLOCK_MASK_REFUSED
                || (own == null && countCells() >= WorldSetting.CONSTRUCT_MAX_BLOCK_COUNT))
            return;

        targetBox.clear();
        constructRuleBranch.addCellBox(ruleX, ruleY, ruleZ, ruleOctant, targetBox);
        gatherClaims();

        this.ruleValid = !constructRuleBranch.isSolid(chosenEntry)
                || !constructRuleBranch.overlapsAny(targetBox, 0, claimBoxes);
    }

    // A covering or a content painted on the cell struck where the game lets its block take it, or cleared from one
    // that holds it
    private void resolvePaintRule(ArpgObjectStruct own, boolean breaking) {

        if (own == null) {
            this.ruleKind = PlacementPreviewKind.NONE;
            return;
        }

        String choice = layer == ConstructEditorLayer.COVERAGE ? chosenCovering : chosenContent;

        this.ruleValid = breaking
                ? own.has(layer.field)
                : !choice.isEmpty() && constructPaintBranch.canTake(layer, own, choice);
    }

    // The furniture chosen stood in the cell against the face struck only where its turned shape meets no solid
    // octant and no other furniture, as a world item's must; or furniture taken from the cell struck
    private void resolveFurnitureRule(boolean breaking) {

        if (breaking) {
            resolveTakeRule(part().getFurnishings());
            return;
        }

        this.ruleItem = chosenFurnishing.isEmpty() ? null : resolveTableItem(chosenFurnishing);

        if (ruleItem == null)
            return;

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        this.ruleKind = PlacementPreviewKind.ITEM;
        this.ruleOrientation = WorldSetting.DEFAULT_BLOCK_ORIENTATION
                + Math.floorMod(chosenSpin, WorldSetting.ENCODED_FACE_SPIN_COUNT);

        targetBox.clear();
        constructRuleBranch.addItemBox(
                ruleItem, ruleOrientation, ruleX * resolution, ruleY * resolution, ruleZ * resolution, targetBox);
        gatherClaims();

        this.ruleValid = !constructRuleBranch.overlapsSolid(targetBox, 0, getShownCells())
                && !constructRuleBranch.overlapsAny(targetBox, 0, claimBoxes);
    }

    // The NPC chosen stood in an open cell against the face struck that none lives in yet; or one taken from the
    // cell struck
    private void resolveSpawnRule(ArpgObjectStruct shown, boolean breaking) {

        ObjectArrayList<ArpgObjectStruct> spawns = part().getSpawns();

        if (breaking) {
            resolveTakeRule(spawns);
            return;
        }

        boolean taken = ruleX >= 0 && ruleY >= 0 && ruleZ >= 0
                && constructPlaceBranch.find(spawns, Coordinate3Long.pack(ruleX, ruleY, ruleZ), origin) != null;

        this.ruleValid = !chosenNpc.isEmpty() && !taken && (shown == null || !constructRuleBranch.isSolid(shown));
    }

    // Something the layer places taken from the cell struck, framed only where something stands there
    private void resolveTakeRule(ObjectArrayList<ArpgObjectStruct> entries) {

        this.ruleValid = ruleX >= 0 && ruleY >= 0 && ruleZ >= 0
                && constructPlaceBranch.find(entries, Coordinate3Long.pack(ruleX, ruleY, ruleZ), origin) != null;

        if (!ruleValid)
            this.ruleKind = PlacementPreviewKind.NONE;
    }

    // The entry a list of cells holds at the rule's cell, null below the corner
    private ArpgObjectStruct findCell(Long2ObjectOpenHashMap<ArpgObjectStruct> cells) {
        return ruleX < 0 || ruleY < 0 || ruleZ < 0 ? null : cells.get(Coordinate3Long.pack(ruleX, ruleY, ruleZ));
    }

    // The box every piece of furniture of every shown layer claims, in sub-voxels from the corner
    private void gatherClaims() {

        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        claimBoxes.clear();

        for (int i = 0; i < parts.size(); i++) {

            if (!parts.get(i).isShown())
                continue;

            ObjectArrayList<ArpgObjectStruct> furnishings = parts.get(i).getFurnishings();

            for (int f = 0; f < furnishings.size(); f++) {

                ArpgObjectStruct entry = furnishings.get(f);
                ItemDefinitionHandle item = resolveFurnitureItem(entry);

                if (item == null || resolvePlacedCell(entry) == Long.MIN_VALUE)
                    continue;

                constructRuleBranch.addItemBox(
                        item,
                        WorldSetting.DEFAULT_BLOCK_ORIENTATION
                                + Math.floorMod(ArpgUtility.getInt(entry, "spin", 0),
                                        WorldSetting.ENCODED_FACE_SPIN_COUNT),
                        origin[EngineSetting.AXIS_X] * resolution
                                + entry.getAsArray("corner").get(EngineSetting.AXIS_X).getAsInt(),
                        origin[EngineSetting.AXIS_Y] * resolution
                                + entry.getAsArray("corner").get(EngineSetting.AXIS_Y).getAsInt(),
                        origin[EngineSetting.AXIS_Z] * resolution
                                + entry.getAsArray("corner").get(EngineSetting.AXIS_Z).getAsInt(),
                        claimBoxes);
            }
        }
    }

    // History \\

    private void beginStep() {

        undoSteps.add(new ConstructEditorStepStruct(parts, origin, partIndex));
        redoSteps.clear();

        if (undoSteps.size() > EditorSetting.CONSTRUCT_EDITOR_HISTORY_STEPS)
            undoSteps.remove(0);

        this.strokeChanged = false;
    }

    // The step ended and written into the entry, or forgotten when it changed nothing
    private void endStroke() {

        boolean ended = stroking || strokeChanged;

        this.stroking = false;

        if (!ended)
            return;

        if (!strokeChanged) {
            undoSteps.remove(undoSteps.size() - 1);
            notifyChanged();
            return;
        }

        this.strokeChanged = false;
        commit();
    }

    public void undo() {
        step(undoSteps, redoSteps, EditorSetting.CONSTRUCT_EDITOR_MESSAGE_UNDONE);
    }

    public void redo() {
        step(redoSteps, undoSteps, EditorSetting.CONSTRUCT_EDITOR_MESSAGE_REDONE);
    }

    private void step(
            ObjectArrayList<ConstructEditorStepStruct> from,
            ObjectArrayList<ConstructEditorStepStruct> to,
            String message) {

        endStroke();

        if (constructName == null || from.isEmpty())
            return;

        to.add(new ConstructEditorStepStruct(parts, origin, partIndex));

        ConstructEditorStepStruct step = from.remove(from.size() - 1);

        parts.clear();

        for (int i = 0; i < step.getParts().size(); i++)
            parts.add(new ConstructEditorPartStruct(step.getParts().get(i)));

        System.arraycopy(step.getOrigin(), 0, origin, 0, EngineSetting.AXIS_COUNT);
        this.partIndex = Math.min(step.getPartIndex(), parts.size() - 1);
        commit();
        setStatusMessage(message);
    }

    // Every layer written into the construct's entry, the file marked changed and every window told
    private void commit() {

        if (findEntry() == null)
            return;

        this.committing = true;

        try {
            infoManager.editEntry(
                    InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName, constructName,
                    constructArpg -> {
                        if (!constructDocumentBranch.write(constructArpg, parts, origin))
                            setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_TOO_MANY);
                    });
        } finally {
            this.committing = false;
        }

        notifyChanged();
    }

    // File \\

    public void save() {

        if (!focusConstruct())
            return;

        endStroke();

        String message = infoManager.saveDocument(InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName)
                ? EditorSetting.CONSTRUCT_EDITOR_MESSAGE_SAVED
                : EditorSetting.CONSTRUCT_EDITOR_MESSAGE_SAVE_FAILED;

        setStatusMessage(message + constructName);
    }

    public void revert() {

        if (!focusConstruct())
            return;

        endStroke();
        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName);
        setStatusMessage(EditorSetting.CONSTRUCT_EDITOR_MESSAGE_REVERTED + constructName);
    }

    private InfoEntryStruct findEntry() {

        if (constructName == null || !infoManager.hasDocument(InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName))
            return null;

        return infoManager.findEntry(InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName, constructName);
    }

    // Shown \\

    // Every shown layer's cells, a higher layer's winning a cell a lower one lays
    public Long2ObjectOpenHashMap<ArpgObjectStruct> getShownCells() {

        if (shownRevision == revision)
            return shownCells;

        this.shownRevision = revision;
        shownCells.clear();

        for (int i = 0; i < parts.size(); i++)
            if (parts.get(i).isShown())
                shownCells.putAll(parts.get(i).getCells());

        return shownCells;
    }

    // Whether the pointer's ray stops at a place of a grid a resolution of places to a block: a block of any shown
    // layer, an octant it fills where the grid is of octants, or furniture or an NPC the layer picked places there
    // while its job is picked
    public boolean strikes(int placeX, int placeY, int placeZ, int resolution) {

        long cell = Coordinate3Long.pack(placeX / resolution, placeY / resolution, placeZ / resolution);
        ArpgObjectStruct entry = getShownCells().get(cell);

        if (entry != null)
            return resolution == 1 || SubBlockUtility.hasOctant(resolveCellMask(entry), SubBlockUtility.getOctant(
                    placeX % resolution, placeY % resolution, placeZ % resolution));

        if (parts.isEmpty() || !part().isShown())
            return false;

        return (layer == ConstructEditorLayer.FURNITURE
                && constructPlaceBranch.find(part().getFurnishings(), cell, origin) != null)
                || (layer == ConstructEditorLayer.ENTITIES
                        && constructPlaceBranch.find(part().getSpawns(), cell, origin) != null);
    }

    // Every shown layer, lowest first, for the furniture and NPCs it places
    public ObjectArrayList<ConstructEditorPartStruct> getParts() {
        return parts;
    }

    // The block an entry stands in from the corner, Long.MIN_VALUE when it stands below it
    public long resolvePlacedCell(ArpgObjectStruct entry) {
        return constructPlaceBranch.resolveCell(entry, origin);
    }

    // The furniture standing in a furnished place: the architecture's own piece for its table, else the first its
    // table draws; null for a table that is not content yet
    public ItemDefinitionHandle resolveFurnitureItem(ArpgObjectStruct entry) {
        return resolveTableItem(ArpgUtility.getString(entry, "furnishing", ""));
    }

    // The furniture a furnishing table stands as: the architecture's own piece for it, else the first it draws
    private ItemDefinitionHandle resolveTableItem(String table) {

        String itemName = furnishing2Item.get(table);

        if (itemName != null && itemDefinitionManager.hasItem(itemName))
            return itemDefinitionManager.getItemHandleFromItemName(itemName);

        return furnishingManager.hasFurnishing(table)
                ? furnishingManager.getFurnishingHandleFromFurnishingName(table).getItems()[0]
                : null;
    }

    // The tile a cell is drawn with on the job picked: its covering's or content's where it holds one, else its
    // block's, laid as the architecture chosen fills its slot; INDEX_NOT_FOUND for a cell that draws nothing
    public int resolveCellTile(ArpgObjectStruct entry) {

        if (layer == ConstructEditorLayer.COVERAGE && entry.has("covering")
                && coveringManager.hasCovering(entry.get("covering").getAsString()))
            return coveringManager.getCoveringHandleFromCoveringName(entry.get("covering").getAsString())
                    .getTopTileID();

        if (layer == ConstructEditorLayer.CONTENTS && entry.has("content")
                && contentManager.hasContent(entry.get("content").getAsString()))
            return contentManager.getContentHandleFromContentName(entry.get("content").getAsString()).getTileID();

        String blockName = entry.has("slot") && slot2Block.containsKey(entry.get("slot").getAsString())
                ? slot2Block.get(entry.get("slot").getAsString())
                : ArpgUtility.getString(entry, "block", "");

        if (!blockManager.hasBlock(blockName))
            return EngineSetting.INDEX_NOT_FOUND;

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockName(blockName);

        if (blockHandle.getGeometry() == DynamicGeometryType.NONE)
            return EngineSetting.INDEX_NOT_FOUND;

        return VoxelPreviewUtility.resolveBlockTile(subVoxelManager, blockHandle);
    }

    // The tile an NPC's marker is drawn with
    public int resolveSpawnTile() {
        return subVoxelManager.resolveTile(EditorSetting.CONSTRUCT_EDITOR_SPAWN_MARKER_TEXTURE);
    }

    // The octants a cell fills as authored
    public int resolveCellMask(ArpgObjectStruct entry) {
        return constructPaintBranch.resolveMask(entry);
    }

    // Labels \\

    // A block entry read as words: its block, then its shape, slot, covering and content where it names them
    private String describeEntry(ArpgObjectStruct entry) {

        StringBuilder label = new StringBuilder(toBlockLabel(ArpgUtility.getString(entry, "block", "")));
        String shape = ArpgUtility.getString(entry, "shape", SubBlockShape.FULL.name());

        if (!shape.equalsIgnoreCase(SubBlockShape.FULL.name()))
            appendLabel(label, LabelUtility.toWords(shape.toLowerCase()));

        appendLabel(label, ArpgUtility.getString(entry, "slot", ""));
        appendLabel(label, ArpgUtility.getString(entry, "covering", ""));
        appendLabel(label, ArpgUtility.getString(entry, "content", ""));

        return label.toString();
    }

    private void appendLabel(StringBuilder label, String part) {

        if (!part.isEmpty())
            label.append(EditorSetting.CONSTRUCT_EDITOR_LABEL_SEPARATOR).append(part);
    }

    private String toBlockLabel(String blockName) {
        return blockManager.hasBlock(blockName)
                ? blockManager.getBlockHandleFromBlockName(blockName).getLocalName()
                : blockName;
    }

    // Status \\

    private void setStatusMessage(String message) {

        this.statusMessage = message;
        notifyChanged();
    }

    // The revision moved, and the lists' with it unless a stroke is under way, so the Palette and Layers tabs are
    // laid out again only once a stroke ends
    private void notifyChanged() {

        this.revision++;

        if (!stroking)
            this.listRevision = revision;
    }

    // Utility \\

    // Whether a Constructs entry lays blocks the editor builds, every type but a road
    private static boolean laysBlocks(InfoEntryStruct entry) {
        return ConstructType.read(entry.getArpg()) != ConstructType.ROAD;
    }

    // Accessible \\

    // The construct painted, null before one is chosen
    public String getConstructName() {
        return constructName;
    }

    public ConstructEditorLayer getLayer() {
        return layer;
    }

    // The architecture it is shown built in, empty while shown as authored
    public String getArchitectureName() {
        return architectureName;
    }

    // The origin on an axis, in blocks from the construct's corner
    public int getOrigin(int axis) {
        return origin[axis];
    }

    public int getCellCount() {
        return countCells();
    }

    public boolean isStroking() {
        return stroking;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    // Moves whenever the layers, a job, the architecture or a choice change, a stroke's stamps included
    public int getRevision() {
        return revision;
    }

    // Moves with the revision, but only once a stroke has ended
    public int getListRevision() {
        return listRevision;
    }
}

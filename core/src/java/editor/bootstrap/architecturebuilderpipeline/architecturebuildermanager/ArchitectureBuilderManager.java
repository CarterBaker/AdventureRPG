package editor.bootstrap.architecturebuilderpipeline.architecturebuildermanager;

import java.util.Objects;

import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import editor.bootstrap.architecturebuilderpipeline.ArchitectureBuilderSetting;
import editor.bootstrap.architecturebuilderpipeline.architecturebuilder.ArchitectureSlotKind;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import editor.bootstrap.propertiespipeline.util.PaletteRowUtility;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ArchitectureBuilderManager extends ManagerPackage {

    /*
     * Owns the Architecture Builder's shared state: the architecture worked
     * on, the one the Hierarchy and the Palette tab pick, and the slot picked
     * in the Layers tab, every block slot grouped as its constructs name it
     * (Siding, Roof, Floor...) and every furnishing table grouped by its
     * folder (Beds: Large, Small, Parents, Kids Bunk...). A slot is a layer;
     * its group and its kind are layers holding it. The Palette tab lists
     * every architecture, then what the picked slot may be filled with: every
     * whole block that breaks into a piece for a block slot, every piece of
     * furniture for a furniture slot, each after the choice to leave the slot
     * as constructs were authored. Choosing one fills the slot in the
     * architecture's entry through ArchitectureSlotBranch, so the file is
     * changed, saved and reverted as any content and every builder tab shows
     * the new look at once. The catalogue of slots is gathered again whenever
     * the architecture or the slot picked changes or the entry is edited.
     */

    // Internal
    private InfoManager infoManager;
    private ItemCategoryManager itemCategoryManager;
    private ArchitectureManager architectureManager;
    private FurnishingManager furnishingManager;
    private BlockManager blockManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ArchitectureSlotBranch architectureSlotBranch;
    private EditorMessageManager editorMessageManager;

    // Choice
    private String architectureName;
    private String layerKey;

    // Catalogue
    private ObjectArrayList<String> blockSlotNames;
    private ObjectArrayList<String> furnitureSlotNames;
    private ObjectArrayList<BlockHandle> blockCandidates;
    private ObjectArrayList<ItemDefinitionHandle> furnitureCandidates;
    private ObjectArrayList<String> scratchNames;
    private boolean candidatesGathered;

    // Status
    private String statusMessage;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.architectureSlotBranch = create(ArchitectureSlotBranch.class);

        // Choice
        this.layerKey = ArchitectureSlotKind.BLOCKS.name();

        // Catalogue
        this.blockSlotNames = new ObjectArrayList<>();
        this.furnitureSlotNames = new ObjectArrayList<>();
        this.blockCandidates = new ObjectArrayList<>();
        this.furnitureCandidates = new ObjectArrayList<>();
        this.scratchNames = new ObjectArrayList<>();

        // Status
        this.statusMessage = "";
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.itemCategoryManager = get(ItemCategoryManager.class);
        this.architectureManager = get(ArchitectureManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.blockManager = get(BlockManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_ARCHITECTURES, entry -> applySelection(entry.getEntryName()));
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_ARCHITECTURES, this::applyChange);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_ARCHITECTURES, this::applyDelete);
        gatherSlots();
    }

    // Selection \\

    public void selectArchitecture(String selectedName) {

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_ARCHITECTURES, selectedName, selectedName);
        applySelection(selectedName);
    }

    private void applySelection(String selectedName) {

        if (Objects.equals(selectedName, architectureName))
            return;

        this.architectureName = selectedName;
        notifyChanged();
    }

    private void applyChange(InfoEntryStruct infoEntryStruct) {
        if (infoEntryStruct.getEntryName().equals(architectureName))
            notifyChanged();
    }

    private void applyDelete(InfoEntryStruct infoEntryStruct) {

        if (!infoEntryStruct.getEntryName().equals(architectureName))
            return;

        this.architectureName = null;
        notifyChanged();
    }

    public void selectLayer(String selectedKey) {

        if (selectedKey.equals(layerKey))
            return;

        this.layerKey = selectedKey;
        this.statusMessage = "";
        notifyChanged();
    }

    public boolean focusArchitecture() {

        if (architectureName == null) {
            setStatusMessage(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_MESSAGE_NONE);
            return false;
        }

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_ARCHITECTURES, architectureName, architectureName);

        return true;
    }

    // Palette \\

    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_PALETTE_ARCHITECTURES));

        PaletteRowUtility.addEntryRows(
                infoManager, rows, InfoSetting.INFO_SCHEMA_ARCHITECTURES,
                ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_ROW_ARCHITECTURE, architectureName);

        if (architectureName == null || !isSlot(layerKey))
            return;

        gatherCandidates();

        ArchitectureSlotKind kind = toKind(layerKey);
        String slotName = toSlotName(layerKey);
        String filled = architectureSlotBranch.read(architectureName, kind, slotName);

        rows.add(CharacterViewRowStruct.header(toSlotLabel(kind, slotName)));
        rows.add(CharacterViewRowStruct.item(
                ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_ROW_EMPTY, toEmptyLabel(kind), filled == null));

        if (kind.nested)
            addBlockRows(rows, filled);
        else
            addFurnitureRows(rows, filled);
    }

    private void addBlockRows(ObjectArrayList<CharacterViewRowStruct> rows, String filled) {
        for (int i = 0; i < blockCandidates.size(); i++) {

            String name = blockCandidates.get(i).getBlockName();

            rows.add(CharacterViewRowStruct.item(
                    ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_ROW_FILL + name,
                    blockCandidates.get(i).getLocalName(),
                    name.equals(filled)));
        }
    }

    private void addFurnitureRows(ObjectArrayList<CharacterViewRowStruct> rows, String filled) {
        for (int i = 0; i < furnitureCandidates.size(); i++) {

            String name = furnitureCandidates.get(i).getItemName();

            rows.add(CharacterViewRowStruct.item(
                    ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_ROW_FILL + name,
                    furnitureCandidates.get(i).getDisplayName(),
                    name.equals(filled)));
        }
    }

    public void choosePaletteRow(String rowKey) {

        if (rowKey.startsWith(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_ROW_ARCHITECTURE)) {
            selectArchitecture(
                    rowKey.substring(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_ROW_ARCHITECTURE.length()));
            return;
        }

        if (architectureName == null || !isSlot(layerKey))
            return;

        ArchitectureSlotKind kind = toKind(layerKey);
        String slotName = toSlotName(layerKey);

        if (rowKey.startsWith(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_ROW_FILL))
            architectureSlotBranch.fill(architectureName, kind, slotName,
                    rowKey.substring(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_ROW_FILL.length()));
        else
            architectureSlotBranch.empty(architectureName, kind, slotName);
    }

    private void gatherCandidates() {

        if (candidatesGathered)
            return;

        this.candidatesGathered = true;

        int blockIDCount = blockManager.getBlockIDCount();

        for (int blockID = EngineSetting.REGISTRY_RESERVED_ID + 1; blockID < blockIDCount; blockID++) {

            BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(blockID);

            if (blockHandle.getGeometry() == DynamicGeometryType.FULL && blockHandle.hasPiece())
                blockCandidates.add(blockHandle);
        }

        ObjectArrayList<ItemDefinitionHandle> items = itemDefinitionManager.getItemHandles();
        short furnitureCategoryID =
                itemCategoryManager.getItemCategoryIDFromItemCategoryName(ItemSetting.ITEM_CATEGORY_FURNITURE);

        for (int i = 0; i < items.size(); i++)
            if (items.get(i).getItemCategoryID() == furnitureCategoryID)
                furnitureCandidates.add(items.get(i));
    }

    // Layers \\

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        roots.add(buildKindLayer(ArchitectureSlotKind.BLOCKS, blockSlotNames));
        roots.add(buildKindLayer(ArchitectureSlotKind.FURNITURE, furnitureSlotNames));
    }

    private LayerNodeStruct buildKindLayer(ArchitectureSlotKind kind, ObjectArrayList<String> slotNames) {

        String kindKey = kind.name();
        LayerNodeStruct kindLayerNodeStruct = new LayerNodeStruct(kindKey, kind.label, holds(kindKey));
        LayerNodeStruct groupLayerNodeStruct = null;
        String group = null;

        markChosen(kindLayerNodeStruct, kindKey);

        for (int i = 0; i < slotNames.size(); i++) {

            String slotName = slotNames.get(i);
            String slotGroup = toGroup(slotName);

            if (!slotGroup.equals(group)) {

                group = slotGroup;

                String groupKey = toLayerKey(kind, group);

                groupLayerNodeStruct = new LayerNodeStruct(groupKey, LabelUtility.toWords(group), holds(groupKey));
                markChosen(groupLayerNodeStruct, groupKey);
                kindLayerNodeStruct.addChild(groupLayerNodeStruct);
            }

            String slotKey = toLayerKey(kind, slotName);

            groupLayerNodeStruct.addChild(new LayerNodeStruct(slotKey, toLayerLabel(kind, slotName), holds(slotKey)));
        }

        return kindLayerNodeStruct;
    }

    private void markChosen(LayerNodeStruct layerNodeStruct, String key) {
        if (key.equals(layerKey))
            layerNodeStruct.markChosen();
    }

    private boolean holds(String key) {
        return layerKey.equals(key)
                || layerKey.startsWith(key + ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_LAYER_SEPARATOR)
                || layerKey.startsWith(key + WorldSetting.ARCHITECTURE_SLOT_SEPARATOR);
    }

    private String toLayerLabel(ArchitectureSlotKind kind, String slotName) {
        return toPlaceLabel(kind, slotName) + ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_LABEL_SEPARATOR
                + toFillLabel(kind, slotName);
    }

    private String toFillLabel(ArchitectureSlotKind kind, String slotName) {

        String filled = architectureSlotBranch.read(architectureName, kind, slotName);

        return filled == null ? toEmptyLabel(kind) : toValueLabel(kind, filled);
    }

    // Catalogue \\

    private void gatherSlots() {

        scratchNames.clear();

        ObjectArrayList<String> registered = architectureManager.getBlockSlotNames();

        for (int i = EngineSetting.REGISTRY_RESERVED_ID + 1; i < registered.size(); i++)
            scratchNames.add(registered.get(i));

        architectureSlotBranch.collect(architectureName, ArchitectureSlotKind.BLOCKS, scratchNames::add);
        fillSorted(blockSlotNames);

        furnishingManager.collectFurnishingNames("", scratchNames);
        architectureSlotBranch.collect(architectureName, ArchitectureSlotKind.FURNITURE, scratchNames::add);
        fillSorted(furnitureSlotNames);
    }

    private void fillSorted(ObjectArrayList<String> slotNames) {

        slotNames.clear();
        scratchNames.sort(null);

        for (int i = 0; i < scratchNames.size(); i++)
            if (slotNames.isEmpty() || !slotNames.get(slotNames.size() - 1).equals(scratchNames.get(i)))
                slotNames.add(scratchNames.get(i));

        scratchNames.clear();
    }

    // Preview \\

    public void collectPreviewSlots(ObjectArrayList<String> out) {

        ArchitectureSlotKind kind = toKind(layerKey);
        String path = toSlotName(layerKey);
        ObjectArrayList<String> slotNames = kind.nested ? blockSlotNames : furnitureSlotNames;

        for (int i = 0; i < slotNames.size(); i++) {

            String slotName = slotNames.get(i);

            if (path.isEmpty() || slotName.equals(path)
                    || slotName.startsWith(path + WorldSetting.ARCHITECTURE_SLOT_SEPARATOR))
                out.add(toLayerKey(kind, slotName));
        }
    }

    public ItemDefinitionHandle resolvePreviewItem(String slotKey) {

        ArchitectureSlotKind kind = toKind(slotKey);
        String slotName = toSlotName(slotKey);
        String filled = architectureSlotBranch.read(architectureName, kind, slotName);

        if (kind.nested)
            return resolveBlockPiece(filled);

        if (filled != null && itemDefinitionManager.hasItem(filled))
            return itemDefinitionManager.getItemHandleFromItemName(filled);

        return furnishingManager.hasFurnishing(slotName)
                ? furnishingManager.getFurnishingHandleFromFurnishingName(slotName).getItems()[0]
                : null;
    }

    private ItemDefinitionHandle resolveBlockPiece(String blockName) {

        if (blockName == null || !blockManager.hasBlock(blockName))
            return null;

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockName(blockName);

        return blockHandle.hasPiece() ? itemDefinitionManager.getBlockPieceHandle(blockHandle.getBlockID()) : null;
    }

    public boolean isBlockSlot(String slotKey) {
        return toKind(slotKey).nested;
    }

    // File \\

    public void save() {

        if (!focusArchitecture())
            return;

        String message = infoManager.saveDocument(InfoSetting.INFO_SCHEMA_ARCHITECTURES, architectureName)
                ? ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_MESSAGE_SAVED
                : ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_MESSAGE_SAVE_FAILED;

        setStatusMessage(message + architectureName);
    }

    public void revert() {

        if (!focusArchitecture())
            return;

        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_ARCHITECTURES, architectureName);
        setStatusMessage(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_MESSAGE_REVERTED + architectureName);
    }

    // Keys \\

    private ArchitectureSlotKind toKind(String key) {

        int separator = key.indexOf(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_LAYER_SEPARATOR);

        return ArchitectureSlotKind.valueOf(separator < 0 ? key : key.substring(0, separator));
    }

    private String toSlotName(String key) {

        int separator = key.indexOf(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_LAYER_SEPARATOR);

        return separator < 0 ? "" : key.substring(separator + 1);
    }

    private boolean isSlot(String key) {
        return toSlotName(key).indexOf(WorldSetting.ARCHITECTURE_SLOT_SEPARATOR) > 0;
    }

    private String toLayerKey(ArchitectureSlotKind kind, String path) {
        return kind.name() + ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_LAYER_SEPARATOR + path;
    }

    private String toGroup(String slotName) {
        return slotName.substring(0, slotName.lastIndexOf(WorldSetting.ARCHITECTURE_SLOT_SEPARATOR));
    }

    // Labels \\

    private String toSlotLabel(ArchitectureSlotKind kind, String slotName) {
        return LabelUtility.toWords(toGroup(slotName)) + InfoSetting.INFO_LABEL_WORD_SEPARATOR
                + toPlaceLabel(kind, slotName);
    }

    private String toPlaceLabel(ArchitectureSlotKind kind, String slotName) {

        if (!kind.nested)
            return CharacterViewUtility.toResourceLabel(slotName);

        return LabelUtility.toWords(
                slotName.substring(slotName.lastIndexOf(WorldSetting.ARCHITECTURE_SLOT_SEPARATOR) + 1));
    }

    private String toValueLabel(ArchitectureSlotKind kind, String filled) {

        if (kind.nested)
            return blockManager.hasBlock(filled)
                    ? blockManager.getBlockHandleFromBlockName(filled).getLocalName()
                    : filled;

        return itemDefinitionManager.hasItem(filled)
                ? itemDefinitionManager.getItemHandleFromItemName(filled).getDisplayName()
                : filled;
    }

    private String toEmptyLabel(ArchitectureSlotKind kind) {
        return kind.nested
                ? ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_EMPTY_BLOCK
                : ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_EMPTY_FURNITURE;
    }

    // Status \\

    private void setStatusMessage(String message) {

        this.statusMessage = message;
        editorMessageManager.report(message);
        this.revision++;
    }

    private void notifyChanged() {

        gatherSlots();
        this.revision++;
    }

    // Accessible \\

    public String getArchitectureName() {
        return architectureName;
    }

    public String describeLayer() {

        ArchitectureSlotKind kind = toKind(layerKey);
        String path = toSlotName(layerKey);

        if (path.isEmpty())
            return kind.label;

        if (!isSlot(layerKey))
            return LabelUtility.toWords(path);

        return toSlotLabel(kind, path) + ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_LABEL_SEPARATOR
                + toFillLabel(kind, path);
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public int getRevision() {
        return revision;
    }
}

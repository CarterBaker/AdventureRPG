package editor.bootstrap.itemeditorpipeline.itemeditormanager;

import java.io.File;
import java.util.function.Predicate;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelHitStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelPartStruct;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureBakeUtility;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import editor.bootstrap.itemeditorpipeline.itemdocument.ItemDocumentInstance;
import editor.bootstrap.itemeditorpipeline.itementry.ItemEntryStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialsManager;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.runtime.EditorSetting;
import editor.runtime.charactereditor.CharacterToolContext;
import editor.runtime.itemeditor.ItemEditorContext;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ItemEditorManager extends ManagerPackage {

    /*
     * Owns the item editor's shared state — open items, the active item and
     * the status line. Items are worked as a modelling tool works its
     * projects: New, Open, Save, Revert and Delete keep workspace items in
     * the workspace's Items folder, and Import brings the one open into the
     * game. An item of the game opens whenever it is picked in the
     * Hierarchy, in any tab: the item itself, the item an entry of another
     * schema names (a furnishing's, a loot table's), or the item that names
     * the entry (an instrument's); its mesh then saves in place, before the
     * definition naming it, an item the game could not load refused there
     * and a mesh only removed once no content names it. Every part of an
     * item is one material, listed as a layer in the Layers tab, the layer
     * picked being the part the tools lay; a material dropped from the
     * Materials tab colours the part under the pointer. The tools are the
     * Tools tab's for the item, stamping with the Brushes tab's brush. Items
     * stay open with their edits until saved, deleted, or the editor
     * closes. Export bakes the item for the mesh tools, its maps into its own
     * texture and its mesh into a workspace model the character tabs open,
     * to paint, unwrap, model and rig as any mesh; the first modelling tab
     * made active after the Item Editor was worked in shows the item's model
     * at once, its last export when it has one, so painted maps are never
     * baked over, else a first export. Disk access, the
     * workspace, stamps, bakes and model edits each live in their own
     * branch.
     */

    // Internal
    private InfoManager infoManager;
    private ToolManager toolManager;
    private MaterialsManager materialsManager;
    private CharacterEditorManager characterEditorManager;
    private TabManager tabManager;
    private ActiveWindowManager activeWindowManager;
    private ItemLibraryBranch itemLibraryBranch;
    private ItemWorkspaceBranch itemWorkspaceBranch;
    private ItemEditBranch itemEditBranch;
    private ItemBrushBranch itemBrushBranch;
    private ItemBakeBranch itemBakeBranch;
    private EditorMessageManager editorMessageManager;

    // Palette
    private Object2ObjectOpenHashMap<String, ItemDocumentInstance> meshName2ItemDocument;
    private Object2ObjectOpenHashMap<String, ItemDocumentInstance> workspaceName2ItemDocument;

    // Active
    private ItemDocumentInstance activeItemDocumentInstance;

    // Tool
    private boolean inverted;

    // Mesh Tabs
    private int seenWindowRevision;
    private boolean meshTabsPending;

    // Status
    private String statusMessage;
    private int revision;

    // Scratch
    private StringBuilder statusStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.itemLibraryBranch = create(ItemLibraryBranch.class);
        this.itemWorkspaceBranch = create(ItemWorkspaceBranch.class);
        this.itemEditBranch = create(ItemEditBranch.class);
        this.itemBrushBranch = create(ItemBrushBranch.class);
        this.itemBakeBranch = create(ItemBakeBranch.class);

        // Palette
        this.meshName2ItemDocument = new Object2ObjectOpenHashMap<>();
        this.workspaceName2ItemDocument = new Object2ObjectOpenHashMap<>();

        // Scratch
        this.statusStringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.toolManager = get(ToolManager.class);
        this.materialsManager = get(MaterialsManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.tabManager = get(TabManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {
        infoManager.addSelectionListener(this::openEntry);
    }

    // Game Items \\

    private void openEntry(InfoEntryStruct infoEntryStruct) {

        InfoEntryStruct itemInfoEntryStruct = resolveItemEntry(infoEntryStruct);

        if (itemInfoEntryStruct == null)
            return;

        String meshName = toMeshName(itemInfoEntryStruct);

        if (meshName.isEmpty()) {
            activate(null);
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_NO_MESH);
            return;
        }

        openItem(
                new ItemEntryStruct(
                        itemInfoEntryStruct.getDefinitionName(), itemInfoEntryStruct.getEntryName(), meshName));
    }

    private InfoEntryStruct resolveItemEntry(InfoEntryStruct infoEntryStruct) {

        String schemaName = infoEntryStruct.getSchemaName();

        if (schemaName.equals(InfoSetting.INFO_SCHEMA_ITEMS))
            return infoEntryStruct;

        if (infoManager.referencesSchema(schemaName, InfoSetting.INFO_SCHEMA_ITEMS)) {

            InfoEntryStruct namedInfoEntryStruct = findNamedItem(infoEntryStruct.getArpg());

            if (namedInfoEntryStruct != null)
                return namedInfoEntryStruct;
        }

        return infoManager.referencesSchema(InfoSetting.INFO_SCHEMA_ITEMS, schemaName)
                ? findNamingItem(infoEntryStruct.getEntryName())
                : null;
    }

    private InfoEntryStruct findNamedItem(ArpgElementStruct element) {

        String itemName = findString(element, this::isItemName);

        return itemName != null ? findItem(itemName) : null;
    }

    private InfoEntryStruct findNamingItem(String entryName) {

        ObjectArrayList<InfoEntryStruct> items = infoManager.getEntries(InfoSetting.INFO_SCHEMA_ITEMS);

        for (int i = 0; i < items.size(); i++)
            if (findString(items.get(i).getArpg(), entryName::equals) != null)
                return items.get(i);

        return null;
    }

    private boolean isItemName(String text) {
        return findItem(text) != null;
    }

    private InfoEntryStruct findItem(String itemName) {
        return infoManager.findEntry(
                InfoSetting.INFO_SCHEMA_ITEMS,
                ItemRegistryUtility.toDefinitionName(itemName),
                itemName.substring(itemName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR) + 1));
    }

    private static String findString(ArpgElementStruct element, Predicate<String> test) {

        if (element.isBuffer())
            return null;

        if (element.isObject()) {

            ArpgObjectStruct object = element.getAsObject();

            for (String key : object.keySet()) {

                String found = findString(object.get(key), test);

                if (found != null)
                    return found;
            }

            return null;
        }

        if (element.isArray()) {

            ArpgArrayStruct array = element.getAsArray();

            for (int i = 0; i < array.size(); i++) {

                String found = findString(array.get(i), test);

                if (found != null)
                    return found;
            }

            return null;
        }

        return element.isValue() && element.getAsValue().isString() && test.test(element.getAsString())
                ? element.getAsString()
                : null;
    }

    private void openItem(ItemEntryStruct itemEntryStruct) {

        ItemDocumentInstance itemDocumentInstance = meshName2ItemDocument.get(itemEntryStruct.getMeshName());

        if (itemDocumentInstance != null) {
            itemDocumentInstance.setEntry(itemEntryStruct);
            activate(itemDocumentInstance);
            return;
        }

        if (!itemLibraryBranch.hasMesh(itemEntryStruct.getMeshName())) {
            activate(createDocument(itemEntryStruct, createStarterModel(), true));
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_NEW_MESH);
            return;
        }

        activate(createDocument(itemEntryStruct, itemLibraryBranch.loadModel(itemEntryStruct), false));
    }

    private ItemDocumentInstance createDocument(
            ItemEntryStruct itemEntryStruct,
            SubVoxelModelStruct subVoxelModelStruct,
            boolean dirty) {

        ItemDocumentInstance itemDocumentInstance = create(ItemDocumentInstance.class);

        itemDocumentInstance.constructor(itemEntryStruct, subVoxelModelStruct, dirty);
        meshName2ItemDocument.put(itemEntryStruct.getMeshName(), itemDocumentInstance);

        return itemDocumentInstance;
    }

    private boolean hasItemDefinition(ItemEntryStruct itemEntryStruct) {
        return infoManager.hasEntry(
                InfoSetting.INFO_SCHEMA_ITEMS, itemEntryStruct.getDefinitionName(), itemEntryStruct.getLocalName());
    }

    private boolean isMeshReferenced(String meshName) {
        return infoManager.isResourceNamed(EngineSetting.MESH_PATH, meshName);
    }

    private String toMeshName(InfoEntryStruct itemInfoEntryStruct) {
        return ArpgUtility.hasString(itemInfoEntryStruct.getArpg(), InfoSetting.INFO_ITEM_MESH_FIELD)
                ? itemInfoEntryStruct.getArpg().get(InfoSetting.INFO_ITEM_MESH_FIELD).getAsString()
                : "";
    }

    // Workspace Items \\

    public void createItem(String itemName) {

        if (!isItemNameAvailable(itemName))
            throwException("Cannot create an item named '" + itemName + "'.");

        SubVoxelModelStruct subVoxelModelStruct = createStarterModel();

        if (!itemWorkspaceBranch.write(itemName, subVoxelModelStruct)) {
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_NOT_WRITTEN + itemName);
            return;
        }

        activate(createWorkspaceDocument(itemName, subVoxelModelStruct));
        setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_CREATED + itemName);
    }

    public boolean isItemNameAvailable(String itemName) {
        return itemWorkspaceBranch.isNameAvailable(itemName) && !workspaceName2ItemDocument.containsKey(itemName);
    }

    public void openItemFile(File file) {

        String itemName = itemWorkspaceBranch.toItemName(file);

        if (itemName == null) {
            setStatusMessage(EditorSetting.WORKSPACE_MESSAGE_OUTSIDE + itemWorkspaceBranch.getFolder().getPath());
            return;
        }

        ItemDocumentInstance itemDocumentInstance = workspaceName2ItemDocument.get(itemName);

        if (itemDocumentInstance != null) {
            activate(itemDocumentInstance);
            return;
        }

        SubVoxelModelStruct subVoxelModelStruct = itemWorkspaceBranch.read(itemName);

        if (subVoxelModelStruct == null) {
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_NOT_READ + itemName);
            return;
        }

        activate(createWorkspaceDocument(itemName, subVoxelModelStruct));
    }

    private ItemDocumentInstance createWorkspaceDocument(String itemName, SubVoxelModelStruct subVoxelModelStruct) {

        ItemDocumentInstance itemDocumentInstance = create(ItemDocumentInstance.class);

        itemDocumentInstance.constructWorkspace(itemName, subVoxelModelStruct);
        workspaceName2ItemDocument.put(itemName, itemDocumentInstance);

        return itemDocumentInstance;
    }

    public boolean canImport() {

        if (activeItemDocumentInstance == null)
            return false;

        if (!activeItemDocumentInstance.isWorkspace()) {
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_IMPORT_WORKSPACE);
            return false;
        }

        if (activeItemDocumentInstance.getModel().isEmpty()) {
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_EMPTY);
            return false;
        }

        return true;
    }

    public boolean isImportDefinition(String definitionName) {
        return activeItemDocumentInstance != null && activeItemDocumentInstance.isWorkspace()
                && itemWorkspaceBranch.isImportDefinition(
                        activeItemDocumentInstance.getWorkspaceName(), definitionName);
    }

    public void importActiveItem(String definitionName) {

        if (!canImport())
            return;

        ItemDocumentInstance itemDocumentInstance = activeItemDocumentInstance;
        String itemName = itemDocumentInstance.getWorkspaceName();

        saveActiveItem();
        meshName2ItemDocument.remove(itemWorkspaceBranch.toMeshName(itemName));

        String refusal = itemWorkspaceBranch.importItem(itemName, itemDocumentInstance.getModel(), definitionName);

        setStatusMessage(refusal != null ? refusal : ItemEditorSetting.ITEM_EDITOR_MESSAGE_IMPORTED + itemName);
    }

    public File getItemFolder() {
        return itemWorkspaceBranch.getFolder();
    }

    public boolean exportActiveItem() {

        if (activeItemDocumentInstance == null)
            return false;

        String stem = FileUtility.getFileName(activeItemDocumentInstance.getLocalName());
        RiggedMeshStruct riggedMeshStruct = itemBakeBranch.bake(
                activeItemDocumentInstance.getModel(),
                TextureBakeUtility.toTileName(ItemEditorSetting.ITEM_BAKE_PACK, stem));

        if (riggedMeshStruct == null) {
            setStatusMessage(itemBakeBranch.getRefusal());
            return false;
        }

        characterEditorManager.openBakedModel(ItemEditorSetting.ITEM_BAKE_MODEL_FOLDER + stem, riggedMeshStruct);
        setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_EXPORTED + stem);

        return true;
    }

    // Mesh Tabs \\

    @Override
    protected void update() {

        int windowRevision = activeWindowManager.getRevision();

        if (windowRevision == seenWindowRevision)
            return;

        this.seenWindowRevision = windowRevision;

        WindowInstance activeWindowInstance = activeWindowManager.getActiveWindow();

        if (activeWindowInstance == null)
            return;

        if (activeWindowInstance.getContext() instanceof ItemEditorContext) {
            this.meshTabsPending = true;
            return;
        }

        if (!(activeWindowInstance.getContext() instanceof CharacterToolContext tool)
                || !tool.getMode().sharesView()
                || tool.getMode().groomsHair())
            return;

        if (meshTabsPending)
            showActiveItemInMeshTabs();

        this.meshTabsPending = false;
    }

    private void showActiveItemInMeshTabs() {

        if (activeItemDocumentInstance == null || activeItemDocumentInstance.getModel().isEmpty()
                || showActiveItemPattern())
            return;

        String stem = FileUtility.getFileName(activeItemDocumentInstance.getLocalName());

        if (!characterEditorManager.showWorkspaceModel(ItemEditorSetting.ITEM_BAKE_MODEL_FOLDER + stem))
            exportActiveItem();
    }

    private boolean showActiveItemPattern() {

        ItemEntryStruct itemEntryStruct = activeItemDocumentInstance.getEntry();

        if (activeItemDocumentInstance.isWorkspace() || !hasItemDefinition(itemEntryStruct))
            return false;

        InfoEntryStruct itemInfoEntryStruct = infoManager.findEntry(
                InfoSetting.INFO_SCHEMA_ITEMS, itemEntryStruct.getDefinitionName(), itemEntryStruct.getLocalName());
        String itemPatternName =
                ArpgUtility.getString(itemInfoEntryStruct.getArpg(), ItemSetting.ITEM_DEFINITION_KEY_PATTERN, "");

        if (itemPatternName.isEmpty())
            return false;

        characterEditorManager.showItemPattern(itemPatternName);

        return true;
    }

    // File \\

    public void saveActiveItem() {

        if (activeItemDocumentInstance == null)
            return;

        if (activeItemDocumentInstance.getModel().isEmpty()) {
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_EMPTY);
            return;
        }

        if (activeItemDocumentInstance.isWorkspace()) {
            saveWorkspaceItem();
            return;
        }

        ItemEntryStruct itemEntryStruct = activeItemDocumentInstance.getEntry();

        itemLibraryBranch.save(activeItemDocumentInstance);
        infoManager.notifyResourcesChanged();
        activeItemDocumentInstance.markClean();

        if (hasItemDefinition(itemEntryStruct)
                && !infoManager.saveDocument(InfoSetting.INFO_SCHEMA_ITEMS, itemEntryStruct.getDefinitionName())) {
            setStatusMessage(infoManager.getRefusal());
            return;
        }

        setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_SAVED + activeItemDocumentInstance.getItemName());
    }

    private void saveWorkspaceItem() {

        if (!itemWorkspaceBranch.write(
                activeItemDocumentInstance.getWorkspaceName(), activeItemDocumentInstance.getModel())) {
            setStatusMessage(
                    ItemEditorSetting.ITEM_EDITOR_MESSAGE_NOT_WRITTEN + activeItemDocumentInstance.getItemName());
            return;
        }

        activeItemDocumentInstance.markClean();
        setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_SAVED + activeItemDocumentInstance.getItemName());
    }

    public void reloadActiveItem() {

        if (activeItemDocumentInstance == null)
            return;

        if (activeItemDocumentInstance.isWorkspace()) {
            reloadWorkspaceItem();
            return;
        }

        ItemEntryStruct itemEntryStruct = activeItemDocumentInstance.getEntry();

        if (!itemLibraryBranch.hasMesh(itemEntryStruct.getMeshName())) {
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_NOT_SAVED);
            return;
        }

        activeItemDocumentInstance.replaceModel(itemLibraryBranch.loadModel(itemEntryStruct));
        activeItemDocumentInstance.markClean();
        setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_RELOADED + itemEntryStruct.getItemName());
    }

    private void reloadWorkspaceItem() {

        SubVoxelModelStruct subVoxelModelStruct =
                itemWorkspaceBranch.read(activeItemDocumentInstance.getWorkspaceName());

        if (subVoxelModelStruct == null) {
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_NOT_READ + activeItemDocumentInstance.getItemName());
            return;
        }

        activeItemDocumentInstance.replaceModel(subVoxelModelStruct);
        activeItemDocumentInstance.markClean();
        setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_RELOADED + activeItemDocumentInstance.getItemName());
    }

    public void deleteActiveItem() {

        if (activeItemDocumentInstance == null)
            return;

        if (activeItemDocumentInstance.isWorkspace()) {
            deleteWorkspaceItem();
            return;
        }

        ItemEntryStruct itemEntryStruct = activeItemDocumentInstance.getEntry();
        boolean definitionSaved = true;

        if (hasItemDefinition(itemEntryStruct)) {

            if (!infoManager.deleteEntry(
                    InfoSetting.INFO_SCHEMA_ITEMS, itemEntryStruct.getDefinitionName(),
                    itemEntryStruct.getLocalName())) {
                setStatusMessage(infoManager.getRefusal());
                return;
            }

            definitionSaved =
                    infoManager.saveDocument(InfoSetting.INFO_SCHEMA_ITEMS, itemEntryStruct.getDefinitionName());
        }

        if (definitionSaved && !isMeshReferenced(itemEntryStruct.getMeshName())) {
            itemLibraryBranch.deleteMesh(itemEntryStruct.getMeshName());
            infoManager.notifyResourcesChanged();
        }

        meshName2ItemDocument.remove(itemEntryStruct.getMeshName());
        activate(null);
        setStatusMessage(definitionSaved
                ? ItemEditorSetting.ITEM_EDITOR_MESSAGE_DELETED + itemEntryStruct.getItemName()
                : infoManager.getRefusal());
    }

    private void deleteWorkspaceItem() {

        String itemName = activeItemDocumentInstance.getWorkspaceName();

        if (!itemWorkspaceBranch.delete(itemName)) {
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_NOT_DELETED + itemName);
            return;
        }

        workspaceName2ItemDocument.remove(itemName);
        activate(null);
        setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_DELETED + itemName);
    }

    public boolean isActiveItemName(String localName) {
        return activeItemDocumentInstance != null && activeItemDocumentInstance.getLocalName().equals(localName);
    }

    private SubVoxelModelStruct createStarterModel() {

        int center = EngineSetting.SUB_VOXEL_RESOLUTION / EngineSetting.HALVES_PER_WHOLE;
        SubVoxelModelStruct subVoxelModelStruct = new SubVoxelModelStruct();
        int partIndex = subVoxelModelStruct.addPart(new SubVoxelPartStruct(
                ItemEditorSetting.ITEM_EDITOR_DEFAULT_PART_NAME, materialsManager.getSelectedMaterial()));

        subVoxelModelStruct.setCell(center, 0, center, partIndex);

        return subVoxelModelStruct;
    }

    private void activate(ItemDocumentInstance itemDocumentInstance) {

        itemBrushBranch.endStroke();
        this.activeItemDocumentInstance = itemDocumentInstance;
        this.statusMessage = null;
        notifyChanged();
    }

    // Parts \\

    public void selectPart(int partIndex) {

        if (activeItemDocumentInstance == null || !activeItemDocumentInstance.getModel().hasPart(partIndex))
            return;

        activeItemDocumentInstance.selectPart(partIndex);
        notifyChanged();
    }

    public void addPart() {
        if (activeItemDocumentInstance != null)
            itemEditBranch.addPart(activeItemDocumentInstance, materialsManager.getSelectedMaterial());
    }

    public void removeSelectedPart() {
        if (activeItemDocumentInstance != null)
            itemEditBranch.removeSelectedPart(activeItemDocumentInstance);
    }

    public void renameSelectedPart(String partName) {
        if (activeItemDocumentInstance != null)
            itemEditBranch.renameSelectedPart(activeItemDocumentInstance, partName);
    }

    public boolean isPartNameAvailable(String partName) {
        return activeItemDocumentInstance != null
                && FileUtility.isValidFileName(partName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !ItemEditBranch.hasPartNamed(activeItemDocumentInstance.getModel(), partName);
    }

    // Layers \\

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        if (activeItemDocumentInstance == null)
            return;

        SubVoxelModelStruct subVoxelModelStruct = activeItemDocumentInstance.getModel();

        for (int i = 0; i < subVoxelModelStruct.getPartCount(); i++) {

            SubVoxelPartStruct subVoxelPartStruct = subVoxelModelStruct.getPart(i);

            roots.add(new LayerNodeStruct(
                    subVoxelPartStruct.getPartName(),
                    subVoxelPartStruct.getPartName() + ItemEditorSetting.ITEM_EDITOR_TEXTURE_SEPARATOR
                            + CharacterViewUtility.toResourceLabel(subVoxelPartStruct.getTextureName()),
                    i == activeItemDocumentInstance.getSelectedPartIndex()));
        }
    }

    public void selectLayer(String layerKey) {

        if (activeItemDocumentInstance == null)
            return;

        SubVoxelModelStruct subVoxelModelStruct = activeItemDocumentInstance.getModel();

        for (int i = 0; i < subVoxelModelStruct.getPartCount(); i++)
            if (subVoxelModelStruct.getPart(i).getPartName().equals(layerKey)) {
                selectPart(i);
                return;
            }
    }

    public void act(String actionKey, WindowInstance osWindowInstance) {
        if (activeItemDocumentInstance != null && actionKey.equals(ItemEditorSetting.ITEM_EDITOR_KEY_PAINT))
            paintActiveItem(osWindowInstance);
    }

    private void paintActiveItem(WindowInstance osWindowInstance) {

        if (activeItemDocumentInstance == null || !showActiveItemPattern() && !exportActiveItem())
            return;

        tabManager.showCharacterPaint(osWindowInstance);
        toolManager.selectTool(ToolCanvas.CHARACTER_PAINT, EditorTool.BRUSH);
    }

    // Materials \\

    public boolean dropMaterial(SubVoxelHitStruct subVoxelHitStruct, String materialName) {

        if (activeItemDocumentInstance == null || !subVoxelHitStruct.hasTarget()) {
            setStatusMessage(ItemEditorSetting.ITEM_EDITOR_MESSAGE_DROP_MISSED);
            return false;
        }

        SubVoxelModelStruct subVoxelModelStruct = activeItemDocumentInstance.getModel();
        int partIndex =
                subVoxelHitStruct.isTargetWall()
                        ? subVoxelModelStruct.getWallPart(
                                subVoxelHitStruct.getTargetAxis(), subVoxelHitStruct.getTargetX(),
                                subVoxelHitStruct.getTargetY(), subVoxelHitStruct.getTargetZ())
                        : subVoxelModelStruct.getCellPart(
                                subVoxelHitStruct.getTargetX(), subVoxelHitStruct.getTargetY(),
                                subVoxelHitStruct.getTargetZ());

        activeItemDocumentInstance.selectPart(partIndex);
        itemEditBranch.setPartMaterial(activeItemDocumentInstance, partIndex, materialName);

        return true;
    }

    // Tools \\

    public void setInverted(boolean inverted) {
        this.inverted = inverted;
    }

    public boolean isErasing() {
        return getTool() == EditorTool.BRUSH && inverted;
    }

    public boolean isActingTool() {
        return getTool() != EditorTool.HAND;
    }

    public void pressTool(SubVoxelHitStruct subVoxelHitStruct) {

        if (activeItemDocumentInstance == null)
            return;

        switch (getTool()) {
            case BRUSH -> brushAt(subVoxelHitStruct);
            case FILL -> itemBrushBranch.fill(activeItemDocumentInstance, subVoxelHitStruct);
            case WALL -> itemEditBranch.placeWall(activeItemDocumentInstance, subVoxelHitStruct);
            case PICK -> itemEditBranch.pick(activeItemDocumentInstance, subVoxelHitStruct);
            default -> {
            }
        }
    }

    private void brushAt(SubVoxelHitStruct subVoxelHitStruct) {
        if (!inverted)
            itemBrushBranch.beginStroke(activeItemDocumentInstance, true, subVoxelHitStruct);
        else if (subVoxelHitStruct.hasTarget() && subVoxelHitStruct.isTargetWall())
            itemEditBranch.eraseWall(activeItemDocumentInstance, subVoxelHitStruct);
        else
            itemBrushBranch.beginStroke(activeItemDocumentInstance, false, subVoxelHitStruct);
    }

    public void dragTool(Vector3 rayOrigin, Vector3 rayDirection) {
        if (activeItemDocumentInstance != null)
            itemBrushBranch.strokeTo(activeItemDocumentInstance, rayOrigin, rayDirection);
    }

    public void releaseTool() {
        itemBrushBranch.endStroke();
    }

    public boolean isStampTool() {
        return getTool() == EditorTool.BRUSH;
    }

    public boolean buildStampPreview(
            SubVoxelHitStruct subVoxelHitStruct,
            SubVoxelModelStruct previewSubVoxelModelStruct) {
        return activeItemDocumentInstance != null && isStampTool()
                && itemBrushBranch.buildPreview(
                        activeItemDocumentInstance, !isErasing(), subVoxelHitStruct, previewSubVoxelModelStruct);
    }

    // Status \\

    void notifyChanged() {
        revision++;
    }

    void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        editorMessageManager.report(statusMessage);
        notifyChanged();
    }

    // Accessible \\

    public ItemDocumentInstance getActiveDocument() {
        return activeItemDocumentInstance;
    }

    public boolean hasActiveDocument() {
        return activeItemDocumentInstance != null;
    }

    public EditorTool getTool() {
        return toolManager.getTool(ToolCanvas.ITEM);
    }

    public int getRevision() {
        return revision;
    }

    public String getStatusText() {

        statusStringBuilder.setLength(0);

        if (activeItemDocumentInstance == null)
            statusStringBuilder.append(ItemEditorSetting.ITEM_EDITOR_STATUS_NO_ITEM);
        else
            appendDocumentStatus(statusStringBuilder);

        if (statusMessage != null)
            statusStringBuilder.append(ItemEditorSetting.ITEM_EDITOR_STATUS_SEPARATOR).append(statusMessage);

        return statusStringBuilder.toString();
    }

    private void appendDocumentStatus(StringBuilder statusStringBuilder) {

        SubVoxelPartStruct subVoxelPartStruct =
                activeItemDocumentInstance.getModel().getPart(activeItemDocumentInstance.getSelectedPartIndex());

        statusStringBuilder.append(activeItemDocumentInstance.getItemName());

        if (activeItemDocumentInstance.isDirty())
            statusStringBuilder.append(ItemEditorSetting.ITEM_EDITOR_DIRTY_MARKER);

        statusStringBuilder.append(
                ItemEditorSetting.ITEM_EDITOR_STATUS_SEPARATOR).append(subVoxelPartStruct.getPartName());
        statusStringBuilder.append(ItemEditorSetting.ITEM_EDITOR_STATUS_SEPARATOR)
                .append(CharacterViewUtility.toResourceLabel(subVoxelPartStruct.getTextureName()));
        statusStringBuilder.append(ItemEditorSetting.ITEM_EDITOR_STATUS_SEPARATOR).append(getTool().getLabel());
    }
}

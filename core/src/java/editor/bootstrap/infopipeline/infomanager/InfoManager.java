package editor.bootstrap.infopipeline.infomanager;

import java.io.File;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import application.bootstrap.menupipeline.hierarchy.HierarchyNodeStruct;
import application.bootstrap.menupipeline.hierarchymanager.HierarchyManager;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infodocument.InfoDocumentInstance;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infoissue.InfoIssueStruct;
import editor.bootstrap.infopipeline.infolink.InfoLinkStruct;
import editor.bootstrap.infopipeline.inforow.InfoRowStruct;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import editor.bootstrap.infopipeline.infotab.InfoTabInstance;
import editor.bootstrap.infopipeline.infotarget.InfoTargetStruct;
import editor.bootstrap.infopipeline.util.InfoFieldType;
import editor.bootstrap.infopipeline.util.InfoIssueSeverity;
import editor.bootstrap.infopipeline.util.InfoReferenceKind;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class InfoManager extends ManagerPackage {

    /*
     * Owns the editor's ARPG content: every schema, the files opened under it,
     * and the single selection shared by the hierarchy and info panels. Files
     * load on first view and keep edits until saved or reverted; disk access,
     * edits, rows, hierarchy nodes, validation, names and integrity each live
     * in their own branch. Every change to a file's content, from a panel or
     * a tool, goes through commit(), and every write to disk through
     * writeDocuments(), so nothing reaches disk that the game could not load:
     * a file with a problem, one naming an entry not yet saved, or one taking
     * away a name a saved file still uses is refused with the reason, and
     * nothing anything names can be deleted. A file's problems are found once
     * per change that can reach them and shown in red wherever it appears;
     * keys the game never reads are shown muted, kept, and never stop a save.
     * Change listeners hear every entry whose content moves — edited, created
     * or reverted, saved or not — and delete listeners every entry removed, so
     * tools can preview edits live. New and Duplicate draft the entry apart
     * from every file and make it only once it checks out (InfoDraftBranch);
     * Delete plans what becomes of everything naming what goes, removed or
     * replaced, and carries it out before deleting (InfoDeleteBranch), replace
     * listeners hearing each replacement where a schema holds more than its
     * entries say.
     */

    // Internal
    private HierarchyManager hierarchyManager;
    private InfoLibraryBranch infoLibraryBranch;
    private InfoEditBranch infoEditBranch;
    private InfoRowBranch infoRowBranch;
    private InfoChoiceBranch infoChoiceBranch;
    private InfoHierarchyBranch infoHierarchyBranch;
    private InfoReferenceBranch infoReferenceBranch;
    private InfoValidationBranch infoValidationBranch;
    private InfoIntegrityBranch infoIntegrityBranch;
    private InfoDraftBranch infoDraftBranch;
    private InfoDeleteBranch infoDeleteBranch;
    private EditorMessageManager editorMessageManager;

    // Palette
    private Object2ObjectOpenHashMap<String, InfoSchemaHandle> schemaName2InfoSchemaHandle;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<InfoDocumentInstance>> schemaName2Documents;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<Consumer<InfoEntryStruct>>> schemaName2Listeners;
    private ObjectArrayList<Consumer<InfoEntryStruct>> anySchemaListeners;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<Consumer<InfoEntryStruct>>> schemaName2ChangeListeners;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<Consumer<InfoEntryStruct>>> schemaName2DeleteListeners;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<Consumer<InfoEntryStruct>>> schemaName2SaveListeners;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<BiConsumer<InfoLinkStruct,
            String>>> schemaName2ReplaceListeners;

    // Dependencies
    private Object2ObjectOpenHashMap<String, ObjectArrayList<InfoSchemaHandle>> schemaName2NamingSchemas;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<InfoSchemaHandle>> schemaName2ReferrerSchemas;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<InfoSchemaHandle>> directory2ReferrerSchemas;

    // Selection
    private InfoSchemaHandle activeInfoSchemaHandle;
    private InfoDocumentInstance selectedInfoDocumentInstance;
    private String selectedEntryName;
    private String selectedFolderName;

    // Expansion
    private ObjectOpenHashSet<String> toggledPaths;

    // Revisions
    private Object2IntOpenHashMap<String> schemaName2UniqueRevision;
    private int nameRevision;
    private int dependencyRevision;

    // Status
    private String statusMessage;
    private boolean statusRefused;
    private String refusal;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.infoLibraryBranch = create(InfoLibraryBranch.class);
        this.infoEditBranch = create(InfoEditBranch.class);
        this.infoRowBranch = create(InfoRowBranch.class);
        this.infoChoiceBranch = create(InfoChoiceBranch.class);
        this.infoHierarchyBranch = create(InfoHierarchyBranch.class);
        this.infoReferenceBranch = create(InfoReferenceBranch.class);
        this.infoValidationBranch = create(InfoValidationBranch.class);
        this.infoIntegrityBranch = create(InfoIntegrityBranch.class);
        this.infoDraftBranch = create(InfoDraftBranch.class);
        this.infoDeleteBranch = create(InfoDeleteBranch.class);

        // Palette
        this.schemaName2InfoSchemaHandle = new Object2ObjectOpenHashMap<>();
        this.schemaName2Documents = new Object2ObjectOpenHashMap<>();
        this.schemaName2Listeners = new Object2ObjectOpenHashMap<>();
        this.anySchemaListeners = new ObjectArrayList<>();
        this.schemaName2ChangeListeners = new Object2ObjectOpenHashMap<>();
        this.schemaName2DeleteListeners = new Object2ObjectOpenHashMap<>();
        this.schemaName2SaveListeners = new Object2ObjectOpenHashMap<>();
        this.schemaName2ReplaceListeners = new Object2ObjectOpenHashMap<>();

        // Dependencies
        this.schemaName2NamingSchemas = new Object2ObjectOpenHashMap<>();
        this.schemaName2ReferrerSchemas = new Object2ObjectOpenHashMap<>();
        this.directory2ReferrerSchemas = new Object2ObjectOpenHashMap<>();

        // Expansion
        this.toggledPaths = new ObjectOpenHashSet<>();

        // Revisions
        this.schemaName2UniqueRevision = new Object2IntOpenHashMap<>();

        // Status
        this.refusal = InfoSetting.INFO_REFUSAL_NONE;

        create(InfoSchemaLoader.class);
    }

    @Override
    protected void get() {

        this.hierarchyManager = get(HierarchyManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();
        registerNamingSchemas();
        registerDependencies();
        registerTabs();
    }

    private void registerNamingSchemas() {

        for (InfoSchemaHandle infoSchemaHandle : schemaName2InfoSchemaHandle.values())
            schemaName2NamingSchemas.put(infoSchemaHandle.getSchemaName(), ObjectArrayList.of(infoSchemaHandle));

        for (InfoSchemaHandle infoSchemaHandle : schemaName2InfoSchemaHandle.values()) {

            if (infoSchemaHandle.getPieces() == null)
                continue;

            ObjectArrayList<InfoSchemaHandle> namingSchemas =
                    schemaName2NamingSchemas.get(infoSchemaHandle.getPieces().getTargetSchemaName());

            if (namingSchemas == null)
                throwException("Info schema '" + infoSchemaHandle.getSchemaName() + "' names its pieces in unknown "
                        + "schema '" + infoSchemaHandle.getPieces().getTargetSchemaName() + "'.");

            namingSchemas.add(infoSchemaHandle);
        }
    }

    private void registerDependencies() {

        for (InfoSchemaHandle infoSchemaHandle : schemaName2InfoSchemaHandle.values())
            schemaName2ReferrerSchemas.put(infoSchemaHandle.getSchemaName(), new ObjectArrayList<>());

        for (InfoSchemaHandle infoSchemaHandle : schemaName2InfoSchemaHandle.values()) {

            ObjectArrayList<String> referencedSchemaNames = infoSchemaHandle.getReferencedSchemaNames();
            ObjectArrayList<String> referencedDirectories = infoSchemaHandle.getReferencedDirectories();

            for (int i = 0; i < referencedSchemaNames.size(); i++) {

                ObjectArrayList<InfoSchemaHandle> referrers = schemaName2ReferrerSchemas.get(
                        referencedSchemaNames.get(i));

                if (referrers == null)
                    throwException("Info schema '" + infoSchemaHandle.getSchemaName() + "' references unknown schema '"
                            + referencedSchemaNames.get(i) + "'.");

                referrers.add(infoSchemaHandle);
            }

            for (int i = 0; i < referencedDirectories.size(); i++)
                directory2ReferrerSchemas
                        .computeIfAbsent(referencedDirectories.get(i), directory -> new ObjectArrayList<>())
                        .add(infoSchemaHandle);
        }
    }

    private void registerTabs() {

        ObjectArrayList<InfoSchemaHandle> schemas = new ObjectArrayList<>(schemaName2InfoSchemaHandle.values());

        schemas.sort((a, b) -> a.getOrder() != b.getOrder()
                ? Integer.compare(a.getOrder(), b.getOrder())
                : String.CASE_INSENSITIVE_ORDER.compare(a.getTabName(), b.getTabName()));

        for (int i = 0; i < schemas.size(); i++) {

            InfoTabInstance infoTabInstance = create(InfoTabInstance.class);

            infoTabInstance.constructor(schemas.get(i), this);
            hierarchyManager.registerTabProvider(infoTabInstance);
        }

        if (!schemas.isEmpty())
            this.activeInfoSchemaHandle = schemas.get(0);
    }

    // Management \\

    void addSchema(InfoSchemaHandle infoSchemaHandle) {
        schemaName2InfoSchemaHandle.put(infoSchemaHandle.getSchemaName(), infoSchemaHandle);
    }

    public void addSelectionListener(String schemaName, Consumer<InfoEntryStruct> listener) {
        schemaName2Listeners.computeIfAbsent(schemaName, name -> new ObjectArrayList<>()).add(listener);
    }

    public void addSelectionListener(Consumer<InfoEntryStruct> listener) {
        anySchemaListeners.add(listener);
    }

    public void addChangeListener(String schemaName, Consumer<InfoEntryStruct> listener) {
        schemaName2ChangeListeners.computeIfAbsent(schemaName, name -> new ObjectArrayList<>()).add(listener);
    }

    public void addDeleteListener(String schemaName, Consumer<InfoEntryStruct> listener) {
        schemaName2DeleteListeners.computeIfAbsent(schemaName, name -> new ObjectArrayList<>()).add(listener);
    }

    public void addSaveListener(String schemaName, Consumer<InfoEntryStruct> listener) {
        schemaName2SaveListeners.computeIfAbsent(schemaName, name -> new ObjectArrayList<>()).add(listener);
    }

    public void addReplaceListener(String referrerSchemaName, BiConsumer<InfoLinkStruct, String> listener) {
        schemaName2ReplaceListeners.computeIfAbsent(referrerSchemaName, k -> new ObjectArrayList<>()).add(listener);
    }

    // Build \\

    public void buildNodes(InfoSchemaHandle infoSchemaHandle, ObjectArrayList<HierarchyNodeStruct> roots) {
        infoHierarchyBranch.buildNodes(infoSchemaHandle, roots);
    }

    public void buildRows(ObjectArrayList<InfoRowStruct> rows) {

        ArpgObjectStruct entryArpg = getSelectedEntryArpg();

        if (entryArpg != null)
            infoRowBranch.buildRows(
                    entryArpg,
                    activeInfoSchemaHandle.getRootField(),
                    collectSelectedIssuePaths(InfoIssueSeverity.ERROR),
                    collectSelectedIssuePaths(InfoIssueSeverity.IGNORED),
                    rows);
    }

    // Documents \\

    ObjectArrayList<InfoDocumentInstance> getDocuments(InfoSchemaHandle infoSchemaHandle) {

        ObjectArrayList<InfoDocumentInstance> documents = schemaName2Documents.get(infoSchemaHandle.getSchemaName());

        if (documents == null) {
            documents = loadDocuments(infoSchemaHandle);
            schemaName2Documents.put(infoSchemaHandle.getSchemaName(), documents);
        }

        return documents;
    }

    private ObjectArrayList<InfoDocumentInstance> loadDocuments(InfoSchemaHandle infoSchemaHandle) {

        ObjectArrayList<String> definitionNames = infoLibraryBranch.scanDefinitionNames(infoSchemaHandle);
        ObjectArrayList<InfoDocumentInstance> documents = new ObjectArrayList<>(definitionNames.size());

        for (int i = 0; i < definitionNames.size(); i++) {

            ArpgObjectStruct root = infoLibraryBranch.load(infoSchemaHandle, definitionNames.get(i));

            if (root != null)
                documents.add(createDocument(infoSchemaHandle, definitionNames.get(i), root, true));
        }

        return documents;
    }

    private InfoDocumentInstance createDocument(
            InfoSchemaHandle infoSchemaHandle,
            String definitionName,
            ArpgObjectStruct root,
            boolean onDisk) {

        InfoDocumentInstance infoDocumentInstance = create(InfoDocumentInstance.class);

        infoDocumentInstance.constructor(infoSchemaHandle, definitionName, root, onDisk);

        return infoDocumentInstance;
    }

    private InfoDocumentInstance openNewDocument(
            InfoSchemaHandle infoSchemaHandle,
            String definitionName,
            ArpgObjectStruct root) {

        ObjectArrayList<InfoDocumentInstance> documents = getDocuments(infoSchemaHandle);
        InfoDocumentInstance infoDocumentInstance = createDocument(infoSchemaHandle, definitionName, root, false);

        documents.add(infoDocumentInstance);
        documents.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.getDefinitionName(), b.getDefinitionName()));
        notifyDocumentsChanged(infoSchemaHandle);

        return infoDocumentInstance;
    }

    private void closeDocument(InfoDocumentInstance infoDocumentInstance) {

        getDocuments(infoDocumentInstance.getSchema()).remove(infoDocumentInstance);
        notifyDocumentsChanged(infoDocumentInstance.getSchema());
    }

    InfoDocumentInstance findDocument(InfoSchemaHandle infoSchemaHandle, String definitionName) {

        ObjectArrayList<InfoDocumentInstance> documents = getDocuments(infoSchemaHandle);

        for (int i = 0; i < documents.size(); i++)
            if (documents.get(i).getDefinitionName().equals(definitionName))
                return documents.get(i);

        return null;
    }

    boolean isDefinitionNameTaken(InfoSchemaHandle infoSchemaHandle, String definitionName) {
        return findDocument(infoSchemaHandle, definitionName) != null
                || infoLibraryBranch.exists(infoSchemaHandle, definitionName);
    }

    // Commit \\

    private void commit(InfoDocumentInstance infoDocumentInstance) {

        infoDocumentInstance.markEdited();
        refreshDependents(infoDocumentInstance);

        this.statusMessage = null;
        this.statusRefused = false;
        notifyChanged();
    }

    void commitEntry(InfoDocumentInstance infoDocumentInstance, String entryName) {

        InfoSchemaHandle infoSchemaHandle = infoDocumentInstance.getSchema();
        ArpgObjectStruct entryArpg =
                infoSchemaHandle.isArrayLayout() ? infoDocumentInstance.findEntry(entryName)
                : infoDocumentInstance.getRoot();

        commit(infoDocumentInstance);

        if (entryArpg != null)
            notifyEntry(schemaName2ChangeListeners, new InfoEntryStruct(
                    infoSchemaHandle.getSchemaName(), infoDocumentInstance.getDefinitionName(), entryName, entryArpg));
    }

    private void replaceContent(InfoDocumentInstance infoDocumentInstance, ArpgObjectStruct root, boolean dirty) {

        infoDocumentInstance.restoreRoot(root, dirty);
        notifyContentReplaced(infoDocumentInstance);
    }

    private void notifyContentReplaced(InfoDocumentInstance infoDocumentInstance) {

        refreshDependents(infoDocumentInstance);
        notifyChanged();
    }

    private void refreshDependents(InfoDocumentInstance infoDocumentInstance) {

        if (infoDocumentInstance.refreshNames())
            notifyNamesChanged();

        if (infoDocumentInstance.refreshUniqueSignature())
            schemaName2UniqueRevision.addTo(infoDocumentInstance.getSchema().getSchemaName(), 1);
    }

    private void notifyDocumentsChanged(InfoSchemaHandle infoSchemaHandle) {

        schemaName2UniqueRevision.addTo(infoSchemaHandle.getSchemaName(), 1);
        notifyNamesChanged();
    }

    private void notifyNamesChanged() {

        nameRevision++;
        dependencyRevision++;
    }

    public void notifyResourcesChanged() {

        infoReferenceBranch.forgetResources();
        dependencyRevision++;
        notifyChanged();
    }

    // Selection \\

    public void selectTab(String schemaName) {
        selectTab(getSchema(schemaName));
    }

    public void selectTab(InfoSchemaHandle infoSchemaHandle) {

        if (infoSchemaHandle == activeInfoSchemaHandle)
            return;

        select(infoSchemaHandle, null, null, null);
    }

    public void selectNode(InfoSchemaHandle infoSchemaHandle, String nodeKey) {

        if (nodeKey.startsWith(InfoSetting.HIERARCHY_FOLDER_KEY_PREFIX)) {
            select(infoSchemaHandle, null, null, nodeKey.substring(InfoSetting.HIERARCHY_FOLDER_KEY_PREFIX.length()));
            return;
        }

        if (nodeKey.startsWith(InfoSetting.HIERARCHY_FILE_KEY_PREFIX)) {
            String definitionName = nodeKey.substring(InfoSetting.HIERARCHY_FILE_KEY_PREFIX.length());

            select(infoSchemaHandle, findDocument(infoSchemaHandle, definitionName), null, null);
            return;
        }

        if (!nodeKey.startsWith(InfoSetting.HIERARCHY_ENTRY_KEY_PREFIX))
            return;

        String entryKey = nodeKey.substring(InfoSetting.HIERARCHY_ENTRY_KEY_PREFIX.length());
        int separator = entryKey.indexOf(InfoSetting.HIERARCHY_KEY_SEPARATOR);
        InfoDocumentInstance infoDocumentInstance = findDocument(infoSchemaHandle, entryKey.substring(0, separator));

        select(infoSchemaHandle, infoDocumentInstance,
                entryKey.substring(separator + InfoSetting.HIERARCHY_KEY_SEPARATOR.length()), null);
    }

    public void selectEntry(String schemaName, String definitionName, String entryName) {

        InfoSchemaHandle infoSchemaHandle = getSchema(schemaName);
        InfoDocumentInstance infoDocumentInstance = findDocument(infoSchemaHandle, definitionName);
        String selectedName = infoSchemaHandle.isArrayLayout() ? entryName : null;

        if (infoDocumentInstance == null)
            return;

        if (infoSchemaHandle != activeInfoSchemaHandle || infoDocumentInstance != selectedInfoDocumentInstance
                || !Objects.equals(selectedName, selectedEntryName))
            select(infoSchemaHandle, infoDocumentInstance, selectedName, null);

        hierarchyManager.showTab(infoSchemaHandle.getTabName());
    }

    private void select(
            InfoSchemaHandle infoSchemaHandle,
            InfoDocumentInstance infoDocumentInstance,
            String entryName,
            String folderName) {

        this.activeInfoSchemaHandle = infoSchemaHandle;
        this.selectedInfoDocumentInstance = infoDocumentInstance;
        this.selectedEntryName = entryName;
        this.selectedFolderName = folderName;
        this.statusMessage = null;
        this.statusRefused = false;
        notifyChanged();
        notifyListeners();
    }

    private void notifyListeners() {

        InfoEntryStruct infoEntryStruct = getSelectedEntry();
        ObjectArrayList<Consumer<InfoEntryStruct>> listeners = infoEntryStruct != null
                ? schemaName2Listeners.get(activeInfoSchemaHandle.getSchemaName())
                : null;

        if (listeners != null)
            for (int i = 0; i < listeners.size(); i++)
                listeners.get(i).accept(infoEntryStruct);

        if (infoEntryStruct != null)
            for (int i = 0; i < anySchemaListeners.size(); i++)
                anySchemaListeners.get(i).accept(infoEntryStruct);
    }

    boolean isFolderSelected(InfoSchemaHandle infoSchemaHandle, String folderName) {
        return infoSchemaHandle == activeInfoSchemaHandle && folderName.equals(selectedFolderName);
    }

    boolean isFileSelected(InfoDocumentInstance infoDocumentInstance) {
        return infoDocumentInstance == selectedInfoDocumentInstance
                && (!infoDocumentInstance.getSchema().isArrayLayout() || selectedEntryName == null);
    }

    boolean isEntrySelected(InfoDocumentInstance infoDocumentInstance, String entryName) {
        return infoDocumentInstance == selectedInfoDocumentInstance && entryName.equals(selectedEntryName);
    }

    private InfoEntryStruct getSelectedEntry() {

        ArpgObjectStruct entryArpg = getSelectedEntryArpg();

        if (entryArpg == null)
            return null;

        return new InfoEntryStruct(
                activeInfoSchemaHandle.getSchemaName(),
                selectedInfoDocumentInstance.getDefinitionName(),
                getSelectedIssueEntryName(),
                entryArpg);
    }

    private ArpgObjectStruct getSelectedEntryArpg() {

        if (selectedInfoDocumentInstance == null)
            return null;

        if (!activeInfoSchemaHandle.isArrayLayout())
            return selectedInfoDocumentInstance.getRoot();

        return selectedEntryName != null ? selectedInfoDocumentInstance.findEntry(selectedEntryName) : null;
    }

    private String getSelectedIssueEntryName() {
        return activeInfoSchemaHandle.isArrayLayout() ? selectedEntryName
                : selectedInfoDocumentInstance.getDefinitionName();
    }

    // Create \\

    public boolean isNewNameValid(String name) {
        return activeInfoSchemaHandle != null && (createsFile() ? isNewFileNameValid(name) : isNewEntryNameValid(name));
    }

    public void createNew(String name) {

        if (!isNewNameValid(name))
            return;

        if (createsFile())
            createFile(name);
        else
            createEntry(name);
    }

    private boolean createsFile() {
        return activeInfoSchemaHandle.isArrayLayout() && selectedFolderName != null;
    }

    private boolean isNewEntryNameValid(String entryName) {

        if (activeInfoSchemaHandle == null || activeInfoSchemaHandle.hasFixedEntries()
                || !FileUtility.isValidFileName(entryName, EditorSetting.NAME_INPUT_MAX_LENGTH))
            return false;

        if (!activeInfoSchemaHandle.isArrayLayout())
            return !isDefinitionNameTaken(activeInfoSchemaHandle, resolveFolderPrefix() + entryName);

        InfoDocumentInstance infoDocumentInstance = findDocument(activeInfoSchemaHandle, resolveTargetDefinitionName());

        return infoDocumentInstance == null
                || infoDocumentInstance.findEntryIndex(entryName) == EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean isNewFileNameValid(String fileName) {
        return activeInfoSchemaHandle != null && !activeInfoSchemaHandle.hasFixedEntries()
                && FileUtility.isValidFileName(fileName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !isDefinitionNameTaken(activeInfoSchemaHandle, resolveFolderPrefix() + fileName);
    }

    private void createEntry(String entryName) {

        if (!isNewEntryNameValid(entryName))
            return;

        if (activeInfoSchemaHandle.isArrayLayout())
            createEntry(activeInfoSchemaHandle.getSchemaName(), resolveTargetDefinitionName(), entryName, null);
        else
            createFile(entryName);
    }

    public void createEntry(
            String schemaName,
            String definitionName,
            String entryName,
            Consumer<ArpgObjectStruct> customizer) {

        InfoSchemaHandle infoSchemaHandle = getSchema(schemaName);

        if (!infoSchemaHandle.isArrayLayout())
            throwException("Info schema '" + schemaName + "' keeps one entry per file; create a file instead.");

        InfoDocumentInstance infoDocumentInstance = findDocument(infoSchemaHandle, definitionName);

        if (infoDocumentInstance == null)
            infoDocumentInstance = openNewDocument(infoSchemaHandle, definitionName, new ArpgObjectStruct());

        if (infoDocumentInstance.findEntryIndex(entryName) != EngineSetting.INDEX_NOT_FOUND)
            throwException("Info file '" + definitionName + "' already holds an entry named '" + entryName + "'.");

        ArpgObjectStruct entryArpg = infoEditBranch.createDefault(infoSchemaHandle.getRootField()).getAsObject();

        entryArpg.addProperty(infoSchemaHandle.getNameField(), entryName);

        if (customizer != null)
            customizer.accept(entryArpg);

        infoDocumentInstance.requireEntryArray().add(entryArpg);
        commit(infoDocumentInstance);

        select(infoSchemaHandle, infoDocumentInstance, entryName, null);
        notifyEntry(schemaName2ChangeListeners, getSelectedEntry());
        setStatusMessage(InfoSetting.INFO_MESSAGE_CREATED + entryName);
    }

    private void createFile(String fileName) {

        if (!isNewFileNameValid(fileName))
            return;

        String definitionName = resolveFolderPrefix() + fileName;
        ArpgObjectStruct root = activeInfoSchemaHandle.isArrayLayout()
                ? new ArpgObjectStruct()
                : infoEditBranch.createDefault(activeInfoSchemaHandle.getRootField()).getAsObject();

        if (activeInfoSchemaHandle.isArrayLayout())
            root.add(activeInfoSchemaHandle.getEntriesKey(), new ArpgArrayStruct());

        InfoDocumentInstance infoDocumentInstance = openNewDocument(activeInfoSchemaHandle, definitionName, root);

        select(activeInfoSchemaHandle, infoDocumentInstance, null, null);
        notifyEntries(schemaName2ChangeListeners, activeInfoSchemaHandle, infoDocumentInstance);
        setStatusMessage(InfoSetting.INFO_MESSAGE_CREATED + definitionName);
    }

    public void createDocument(String schemaName, String definitionName, Consumer<ArpgObjectStruct> customizer) {

        InfoSchemaHandle infoSchemaHandle = getSchema(schemaName);

        if (infoSchemaHandle.isArrayLayout())
            throwException("Info schema '" + schemaName + "' keeps its entries in an array; create an entry instead.");

        if (isDefinitionNameTaken(infoSchemaHandle, definitionName))
            throwException("Info file '" + definitionName + "' already exists under schema '" + schemaName + "'.");

        ArpgObjectStruct root = infoEditBranch.createDefault(infoSchemaHandle.getRootField()).getAsObject();

        if (customizer != null)
            customizer.accept(root);

        InfoDocumentInstance infoDocumentInstance = openNewDocument(infoSchemaHandle, definitionName, root);

        select(infoSchemaHandle, infoDocumentInstance, null, null);
        notifyEntries(schemaName2ChangeListeners, infoSchemaHandle, infoDocumentInstance);
        setStatusMessage(InfoSetting.INFO_MESSAGE_CREATED + definitionName);
    }

    private String resolveTargetDefinitionName() {
        return selectedInfoDocumentInstance != null ? selectedInfoDocumentInstance.getDefinitionName()
                : activeInfoSchemaHandle.getDefaultFile();
    }

    private String resolveFolderPrefix() {

        String folderName = selectedFolderName != null
                ? selectedFolderName
                : selectedInfoDocumentInstance != null ? selectedInfoDocumentInstance.getFolderName() : "";

        return toFolderPrefix(folderName);
    }

    private String toFolderPrefix(String folderName) {
        return folderName.isEmpty() ? "" : folderName + InfoSetting.INFO_FOLDER_SEPARATOR;
    }

    // Draft \\

    public boolean createsNewFile() {
        return activeInfoSchemaHandle != null && createsFile();
    }

    public boolean beginNewDraft() {

        if (activeInfoSchemaHandle == null || activeInfoSchemaHandle.hasFixedEntries() || createsFile())
            return false;

        infoDraftBranch.begin(activeInfoSchemaHandle, resolveTargetDefinitionName(), resolveFolderPrefix(), null, null);

        return true;
    }

    public boolean beginCopyDraft() {

        ArpgObjectStruct sourceArpg = getSelectedEntryArpg();

        if (sourceArpg == null || activeInfoSchemaHandle.hasFixedEntries())
            return false;

        infoDraftBranch.begin(
                activeInfoSchemaHandle,
                selectedInfoDocumentInstance.getDefinitionName(),
                toFolderPrefix(selectedInfoDocumentInstance.getFolderName()),
                sourceArpg,
                getSelectionName());

        return true;
    }

    public boolean isDrafting() {
        return infoDraftBranch.isOpen();
    }

    public String getDraftTitle() {
        return infoDraftBranch.getTitle();
    }

    public ObjectArrayList<String> getDraftKeys() {
        return infoDraftBranch.getKeys();
    }

    public InfoFieldType getDraftType(String key) {
        return infoDraftBranch.getType(key);
    }

    public String getDraftValueText(String key) {
        return infoDraftBranch.getValueText(key);
    }

    public boolean isDraftChoice(String key) {
        return infoDraftBranch.isChoice(key);
    }

    public boolean hasDraftRange(String key) {
        return infoDraftBranch.hasRange(key);
    }

    public float getDraftFraction(String key) {
        return infoDraftBranch.getFraction(key);
    }

    public void setDraftFraction(String key, float fraction) {
        infoDraftBranch.setFraction(key, fraction);
    }

    public void stepDraftValue(String key, int steps) {
        infoDraftBranch.step(key, steps);
    }

    public boolean isDraftValueValid(String key, String text) {
        return infoDraftBranch.isValueValid(key, text);
    }

    public void editDraftValue(String key, String text) {
        infoDraftBranch.editValue(key, text);
    }

    public String findDraftProblem(String name) {
        return infoDraftBranch.findProblem(name);
    }

    public boolean createFromDraft(String name) {
        return infoDraftBranch.create(name);
    }

    public void endDraft() {
        infoDraftBranch.end();
    }

    // Delete Plan \\

    public boolean beginDeletePlan() {

        String selectionName = getSelectionName();

        if (selectionName == null)
            return false;

        infoDeleteBranch.begin(
                selectedInfoDocumentInstance,
                activeInfoSchemaHandle.isArrayLayout() ? selectedEntryName : null,
                selectionName);

        return true;
    }

    public boolean isPlanningDelete() {
        return infoDeleteBranch.isOpen();
    }

    public String getDeleteTitle() {
        return infoDeleteBranch.getTitle();
    }

    public int getDeleteLinkCount() {
        return infoDeleteBranch.getLinkCount();
    }

    public String describeDeleteLink(int index) {
        return infoDeleteBranch.describeLink(index);
    }

    public String getDeleteChoiceText(int index) {
        return infoDeleteBranch.getChoiceText(index);
    }

    public void stepDeleteChoice(int index, int steps) {
        infoDeleteBranch.step(index, steps);
    }

    public String findDeleteProblem() {
        return infoDeleteBranch.findProblem();
    }

    public boolean applyDeletePlan() {
        return infoDeleteBranch.apply();
    }

    public void endDeletePlan() {
        infoDeleteBranch.end();
    }

    boolean hasReplaceListener(String referrerSchemaName) {
        return schemaName2ReplaceListeners.containsKey(referrerSchemaName);
    }

    void notifyReplaced(InfoLinkStruct infoLinkStruct, String replacementName) {

        ObjectArrayList<BiConsumer<InfoLinkStruct, String>> listeners =
                schemaName2ReplaceListeners.get(infoLinkStruct.getSourceSchemaName());

        if (listeners != null)
            for (int i = 0; i < listeners.size(); i++)
                listeners.get(i).accept(infoLinkStruct, replacementName);
    }

    // Delete \\

    public String getSelectionName() {

        if (selectedInfoDocumentInstance == null)
            return null;

        return activeInfoSchemaHandle.isArrayLayout() && selectedEntryName != null
                ? selectedEntryName
                : selectedInfoDocumentInstance.getFileName();
    }

    public boolean isSelectionName(String name) {
        return name.equals(getSelectionName());
    }

    public boolean isSelected(String schemaName, String name) {
        return activeInfoSchemaHandle != null && activeInfoSchemaHandle.getSchemaName().equals(schemaName)
                && isSelectionName(name);
    }

    public void deleteSelection() {

        if (selectedInfoDocumentInstance == null)
            return;

        if (activeInfoSchemaHandle.isArrayLayout() && selectedEntryName != null) {
            deleteEntry(activeInfoSchemaHandle.getSchemaName(), selectedInfoDocumentInstance.getDefinitionName(),
                    selectedEntryName);
            return;
        }

        deleteFile(selectedInfoDocumentInstance);
    }

    public boolean deleteDocument(String schemaName, String definitionName) {

        InfoDocumentInstance infoDocumentInstance = findDocument(getSchema(schemaName), definitionName);

        return infoDocumentInstance != null && deleteFile(infoDocumentInstance);
    }

    private boolean deleteFile(InfoDocumentInstance infoDocumentInstance) {

        String deleteRefusal = infoIntegrityBranch.findDeleteRefusal(infoDocumentInstance, null);

        if (!deleteRefusal.isEmpty())
            return refuse(deleteRefusal);

        InfoSchemaHandle infoSchemaHandle = infoDocumentInstance.getSchema();

        if (infoDocumentInstance.isOnDisk())
            infoLibraryBranch.delete(infoDocumentInstance);

        notifyEntries(schemaName2DeleteListeners, infoSchemaHandle, infoDocumentInstance);
        closeDocument(infoDocumentInstance);

        if (infoDocumentInstance == selectedInfoDocumentInstance)
            select(infoSchemaHandle, null, null, emptyToNull(infoDocumentInstance.getFolderName()));

        setStatusMessage(InfoSetting.INFO_MESSAGE_DELETED + infoDocumentInstance.getDefinitionName());

        return true;
    }

    public boolean deleteEntry(String schemaName, String definitionName, String entryName) {

        InfoSchemaHandle infoSchemaHandle = getSchema(schemaName);
        InfoDocumentInstance infoDocumentInstance = findDocument(infoSchemaHandle, definitionName);
        int entryIndex =
                infoDocumentInstance != null ? infoDocumentInstance.findEntryIndex(entryName)
                : EngineSetting.INDEX_NOT_FOUND;

        if (entryIndex == EngineSetting.INDEX_NOT_FOUND)
            return false;

        String deleteRefusal = infoIntegrityBranch.findDeleteRefusal(infoDocumentInstance, entryName);

        if (!deleteRefusal.isEmpty())
            return refuse(deleteRefusal);

        notifyEntry(schemaName2DeleteListeners, new InfoEntryStruct(
                schemaName, definitionName, entryName, infoDocumentInstance.findEntry(entryName)));
        infoDocumentInstance.requireEntryArray().remove(entryIndex);
        commit(infoDocumentInstance);

        if (infoDocumentInstance == selectedInfoDocumentInstance && entryName.equals(selectedEntryName))
            select(infoSchemaHandle, infoDocumentInstance, null, null);

        setStatusMessage(InfoSetting.INFO_MESSAGE_DELETED + entryName);

        return true;
    }

    // Save \\

    public void saveSelection() {
        if (selectedInfoDocumentInstance != null)
            save(selectedInfoDocumentInstance);
    }

    public boolean saveDocument(String schemaName, String definitionName) {

        InfoDocumentInstance infoDocumentInstance = findDocument(getSchema(schemaName), definitionName);

        return infoDocumentInstance != null && save(infoDocumentInstance);
    }

    public void saveAll() {

        ObjectArrayList<InfoDocumentInstance> dirtyDocuments = new ObjectArrayList<>();

        for (ObjectArrayList<InfoDocumentInstance> documents : schemaName2Documents.values())
            for (int i = 0; i < documents.size(); i++)
                if (documents.get(i).isDirty())
                    dirtyDocuments.add(documents.get(i));

        if (dirtyDocuments.isEmpty()) {
            setStatusMessage(InfoSetting.INFO_MESSAGE_NOTHING_TO_SAVE);
            return;
        }

        int written = writeDocuments(dirtyDocuments);

        if (written == dirtyDocuments.size()) {
            setStatusMessage(InfoSetting.INFO_MESSAGE_SAVED_ALL);
            return;
        }

        refuse(InfoSetting.INFO_MESSAGE_SAVED + written + InfoSetting.INFO_MESSAGE_SAVED_OF
                + dirtyDocuments.size() + InfoSetting.INFO_MESSAGE_SAVED_SUFFIX + refusal);
    }

    private boolean save(InfoDocumentInstance infoDocumentInstance) {

        ObjectArrayList<InfoDocumentInstance> documents = new ObjectArrayList<>(1);

        documents.add(infoDocumentInstance);

        if (writeDocuments(documents) == 0)
            return refuse(refusal);

        setStatusMessage(InfoSetting.INFO_MESSAGE_SAVED + infoDocumentInstance.getDefinitionName());

        return true;
    }

    int writeDocuments(ObjectArrayList<InfoDocumentInstance> candidates) {

        ObjectArrayList<InfoDocumentInstance> writable = new ObjectArrayList<>(candidates);
        ObjectArrayList<InfoDocumentInstance> refused = new ObjectArrayList<>();

        infoReferenceBranch.forgetResources();
        this.refusal = InfoSetting.INFO_REFUSAL_NONE;

        do {

            refused.clear();
            infoIntegrityBranch.beginSave(writable);

            for (int i = 0; i < writable.size(); i++) {

                String documentRefusal = infoIntegrityBranch.findSaveRefusal(writable.get(i));

                if (documentRefusal.isEmpty())
                    continue;

                refused.add(writable.get(i));

                if (refusal.isEmpty())
                    this.refusal = documentRefusal;
            }

            infoIntegrityBranch.endSave();
            writable.removeAll(refused);
        } while (!refused.isEmpty() && !writable.isEmpty());

        for (int i = 0; i < writable.size(); i++) {
            infoLibraryBranch.save(writable.get(i));
            writable.get(i).markSaved();
            notifyEntries(schemaName2SaveListeners, writable.get(i).getSchema(), writable.get(i));
        }

        notifyChanged();

        return writable.size();
    }

    public boolean writeDocument(String schemaName, String definitionName, ArpgObjectStruct root) {

        InfoSchemaHandle infoSchemaHandle = getSchema(schemaName);

        if (infoSchemaHandle.isArrayLayout())
            throwException("Info schema '" + schemaName + "' keeps its entries in an array; write an entry instead.");

        InfoDocumentInstance infoDocumentInstance = findDocument(infoSchemaHandle, definitionName);
        boolean created = infoDocumentInstance == null;
        ArpgObjectStruct previousRoot = created ? null : infoDocumentInstance.getRoot();
        boolean previousDirty = !created && infoDocumentInstance.isDirty();

        if (created)
            infoDocumentInstance = openNewDocument(infoSchemaHandle, definitionName, root);
        else
            replaceContent(infoDocumentInstance, root, true);

        if (!save(infoDocumentInstance)) {

            if (created)
                closeDocument(infoDocumentInstance);
            else
                replaceContent(infoDocumentInstance, previousRoot, previousDirty);

            return refuse(refusal);
        }

        notifyEntries(schemaName2ChangeListeners, infoSchemaHandle, infoDocumentInstance);

        return true;
    }

    public void revertSelection() {
        if (selectedInfoDocumentInstance != null)
            revert(selectedInfoDocumentInstance);
    }

    public void revertDocument(String schemaName, String definitionName) {

        InfoDocumentInstance infoDocumentInstance = findDocument(getSchema(schemaName), definitionName);

        if (infoDocumentInstance != null)
            revert(infoDocumentInstance);
    }

    private void revert(InfoDocumentInstance infoDocumentInstance) {

        InfoSchemaHandle infoSchemaHandle = infoDocumentInstance.getSchema();
        boolean selected = infoDocumentInstance == selectedInfoDocumentInstance;

        if (!infoDocumentInstance.isOnDisk()) {
            notifyEntries(schemaName2DeleteListeners, infoSchemaHandle, infoDocumentInstance);
            closeDocument(infoDocumentInstance);

            if (selected)
                select(infoSchemaHandle, null, null, emptyToNull(infoDocumentInstance.getFolderName()));

            setStatusMessage(InfoSetting.INFO_MESSAGE_REVERTED + infoDocumentInstance.getDefinitionName());
            return;
        }

        ArpgObjectStruct root = infoLibraryBranch.load(infoSchemaHandle, infoDocumentInstance.getDefinitionName());

        if (root == null)
            return;

        infoDocumentInstance.replaceRoot(root);
        notifyContentReplaced(infoDocumentInstance);
        notifyEntries(schemaName2ChangeListeners, infoSchemaHandle, infoDocumentInstance);

        if (selected)
            select(infoSchemaHandle, infoDocumentInstance, resolveRevertedEntryName(infoDocumentInstance), null);

        setStatusMessage(InfoSetting.INFO_MESSAGE_REVERTED + infoDocumentInstance.getDefinitionName());
    }

    private String resolveRevertedEntryName(InfoDocumentInstance infoDocumentInstance) {
        return selectedEntryName != null
                && infoDocumentInstance.findEntryIndex(selectedEntryName) != EngineSetting.INDEX_NOT_FOUND
                ? selectedEntryName
                : null;
    }

    // Fields \\

    public InfoFieldType getValueType(String path) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        return infoTargetStruct != null && infoTargetStruct.hasValue() ? infoTargetStruct.resolveType() : null;
    }

    public String getValueText(String path) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        return infoTargetStruct != null && infoTargetStruct.hasValue()
                ? infoEditBranch.formatValue(infoTargetStruct.getValue(), infoTargetStruct.resolveType())
                : "";
    }

    public boolean isValueValid(String path, String text) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        if (infoTargetStruct == null || !infoTargetStruct.hasValue())
            return false;

        ArpgElementStruct value = infoEditBranch.parse(infoTargetStruct, text);

        return value != null && isNameValueValid(path, value);
    }

    public void editValue(String path, String text) {

        if (!isValueValid(path, text))
            return;

        InfoTargetStruct infoTargetStruct = resolveSelected(path);
        ArpgElementStruct value = infoEditBranch.parse(infoTargetStruct, text);

        infoTargetStruct.write(value);

        if (isNamePath(path))
            this.selectedEntryName = value.getAsString();

        commitSelection();
    }

    public void stepValue(String path, int steps) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        if (infoTargetStruct == null || !infoTargetStruct.hasValue() || steps == 0)
            return;

        InfoFieldType type = infoTargetStruct.resolveType();
        boolean changed = type == InfoFieldType.INT || type == InfoFieldType.FLOAT
                ? infoEditBranch.step(infoTargetStruct, steps)
                : stepChoice(infoTargetStruct, steps);

        if (changed)
            commitSelection();
    }

    private boolean stepChoice(InfoTargetStruct infoTargetStruct, int steps) {

        if (!infoChoiceBranch.isChoice(infoTargetStruct.getField()))
            return false;

        infoChoiceBranch.cycle(infoTargetStruct, steps);

        return true;
    }

    public void setValueFraction(String path, float fraction) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        if (infoTargetStruct == null || !infoTargetStruct.hasValue()
                || !infoEditBranch.hasRange(infoTargetStruct.getField()))
            return;

        if (infoEditBranch.setFraction(infoTargetStruct, fraction))
            commitSelection();
    }

    public boolean isMapEntry(String path) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        return infoTargetStruct != null && infoTargetStruct.hasValue() && infoEditBranch.isMapEntry(infoTargetStruct);
    }

    public void duplicateValue(String path) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        if (infoTargetStruct == null || !infoTargetStruct.hasValue() || !infoTargetStruct.isInArray()
                || !infoEditBranch.isDuplicable(infoTargetStruct))
            return;

        infoEditBranch.duplicateElement(infoTargetStruct);
        setStatusMessage(InfoSetting.INFO_MESSAGE_DUPLICATED + path);
        commitSelection();
    }

    public boolean isDuplicateKeyValid(String path, String key) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        return infoTargetStruct != null
                && infoTargetStruct.hasValue()
                && infoEditBranch.isMapEntry(infoTargetStruct)
                && infoEditBranch.isDuplicateKeyAvailable(infoTargetStruct, key);
    }

    public void duplicateMapEntry(String path, String key) {

        if (!isDuplicateKeyValid(path, key))
            return;

        infoEditBranch.duplicateMapEntry(resolveSelected(path), key);
        setStatusMessage(InfoSetting.INFO_MESSAGE_DUPLICATED + key);
        commitSelection();
    }

    public void addField(String path) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        if (infoTargetStruct == null || infoTargetStruct.hasValue() || infoTargetStruct.getField() == null)
            return;

        infoEditBranch.addField(infoTargetStruct);
        commitSelection();
    }

    public void removeValue(String path) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        if (infoTargetStruct == null || !infoTargetStruct.hasValue())
            return;

        if (!infoEditBranch.isRemovable(infoTargetStruct)) {
            setStatusMessage(infoTargetStruct.isInArray()
                    ? InfoSetting.INFO_MESSAGE_FIXED_LENGTH
                    : InfoSetting.INFO_MESSAGE_REQUIRED);
            return;
        }

        infoTargetStruct.remove();
        commitSelection();
    }

    public boolean isMap(String path) {
        return getValueType(path) == InfoFieldType.MAP;
    }

    public void addElement(String path) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        if (infoTargetStruct == null || !infoTargetStruct.hasValue()
                || infoTargetStruct.resolveType() != InfoFieldType.ARRAY)
            return;

        if (!infoEditBranch.isAddable(infoTargetStruct)) {
            setStatusMessage(InfoSetting.INFO_MESSAGE_FIXED_LENGTH);
            return;
        }

        infoEditBranch.addElement(infoTargetStruct);
        commitSelection();
    }

    public boolean isMapKeyValid(String path, String key) {

        InfoTargetStruct infoTargetStruct = resolveSelected(path);

        return infoTargetStruct != null
                && infoTargetStruct.hasValue()
                && infoTargetStruct.resolveType() == InfoFieldType.MAP
                && infoEditBranch.isMapKeyAvailable(infoTargetStruct, key);
    }

    public void addMapEntry(String path, String key) {

        if (!isMapKeyValid(path, key))
            return;

        infoEditBranch.addMapEntry(resolveSelected(path), key);
        commitSelection();
    }

    public void editEntry(
            String schemaName,
            String definitionName,
            String entryName,
            Consumer<ArpgObjectStruct> editor) {

        InfoSchemaHandle infoSchemaHandle = getSchema(schemaName);
        InfoDocumentInstance infoDocumentInstance = findDocument(infoSchemaHandle, definitionName);
        ArpgObjectStruct entryArpg =
                infoDocumentInstance != null ? resolveEntryArpg(infoSchemaHandle, infoDocumentInstance, entryName)
                : null;

        if (entryArpg == null)
            throwException("Info file '" + definitionName + "' holds no entry named '" + entryName + "'.");

        editor.accept(entryArpg);
        commit(infoDocumentInstance);

        notifyEntry(
                schemaName2ChangeListeners,
                new InfoEntryStruct(schemaName, definitionName, entryName, entryArpg));
    }

    private ArpgObjectStruct resolveEntryArpg(
            InfoSchemaHandle infoSchemaHandle,
            InfoDocumentInstance infoDocumentInstance,
            String entryName) {
        return infoSchemaHandle.isArrayLayout() ? infoDocumentInstance.findEntry(entryName)
                : infoDocumentInstance.getRoot();
    }

    private InfoTargetStruct resolveSelected(String path) {

        ArpgObjectStruct entryArpg = getSelectedEntryArpg();

        return entryArpg != null ? infoEditBranch.resolve(entryArpg, activeInfoSchemaHandle.getRootField(), path)
                : null;
    }

    private boolean isNamePath(String path) {
        return activeInfoSchemaHandle.isArrayLayout() && path.equals(activeInfoSchemaHandle.getNameField());
    }

    private boolean isNameValueValid(String path, ArpgElementStruct value) {

        if (!isNamePath(path))
            return true;

        if (!value.isValue())
            return false;

        String entryName = value.getAsString();

        if (entryName.equals(selectedEntryName))
            return true;

        return !entryName.isEmpty()
                && !entryName.contains(InfoSetting.HIERARCHY_KEY_SEPARATOR)
                && selectedInfoDocumentInstance.findEntryIndex(entryName) == EngineSetting.INDEX_NOT_FOUND;
    }

    private void commitSelection() {

        commit(selectedInfoDocumentInstance);
        notifyListeners();
        notifyEntry(schemaName2ChangeListeners, getSelectedEntry());
    }

    // Entry Listeners \\

    private void notifyEntries(
            Object2ObjectOpenHashMap<String, ObjectArrayList<Consumer<InfoEntryStruct>>> schemaName2EntryListeners,
            InfoSchemaHandle infoSchemaHandle,
            InfoDocumentInstance infoDocumentInstance) {

        if (!schemaName2EntryListeners.containsKey(infoSchemaHandle.getSchemaName()))
            return;

        ObjectArrayList<InfoEntryStruct> entries = new ObjectArrayList<>();

        addEntries(infoSchemaHandle, infoDocumentInstance, entries);

        for (int i = 0; i < entries.size(); i++)
            notifyEntry(schemaName2EntryListeners, entries.get(i));
    }

    private void notifyEntry(
            Object2ObjectOpenHashMap<String, ObjectArrayList<Consumer<InfoEntryStruct>>> schemaName2EntryListeners,
            InfoEntryStruct infoEntryStruct) {

        ObjectArrayList<Consumer<InfoEntryStruct>> listeners = infoEntryStruct != null
                ? schemaName2EntryListeners.get(infoEntryStruct.getSchemaName())
                : null;

        if (listeners != null)
            for (int i = 0; i < listeners.size(); i++)
                listeners.get(i).accept(infoEntryStruct);
    }

    // Issues \\

    ObjectArrayList<InfoIssueStruct> getIssues(InfoDocumentInstance infoDocumentInstance) {

        if (!infoDocumentInstance
                .hasIssuesAt(infoDocumentInstance.getEditRevision(), toDependencyStamp(infoDocumentInstance)))
            refreshIssues(infoDocumentInstance);

        return infoDocumentInstance.getIssues();
    }

    ObjectArrayList<InfoIssueStruct> refreshIssues(InfoDocumentInstance infoDocumentInstance) {

        infoDocumentInstance.setIssues(
                infoValidationBranch.validate(infoDocumentInstance), infoDocumentInstance.getEditRevision(),
                toDependencyStamp(infoDocumentInstance));

        return infoDocumentInstance.getIssues();
    }

    private int toDependencyStamp(InfoDocumentInstance infoDocumentInstance) {
        return dependencyRevision + getUniqueRevision(infoDocumentInstance.getSchema());
    }

    public boolean hasProblem(InfoSchemaHandle infoSchemaHandle) {

        ObjectArrayList<InfoDocumentInstance> documents = getDocuments(infoSchemaHandle);

        for (int i = 0; i < documents.size(); i++)
            if (hasErrors(documents.get(i)))
                return true;

        return false;
    }

    boolean hasErrors(InfoDocumentInstance infoDocumentInstance) {

        getIssues(infoDocumentInstance);

        return infoDocumentInstance.hasErrors();
    }

    boolean hasEntryErrors(InfoDocumentInstance infoDocumentInstance, String entryName) {

        ObjectArrayList<InfoIssueStruct> issues = getIssues(infoDocumentInstance);

        for (int i = 0; i < issues.size(); i++)
            if (issues.get(i).isError() && entryName.equals(issues.get(i).getEntryName()))
                return true;

        return false;
    }

    private ObjectOpenHashSet<String> collectSelectedIssuePaths(InfoIssueSeverity severity) {

        ObjectOpenHashSet<String> issuePaths = new ObjectOpenHashSet<>();
        ObjectArrayList<InfoIssueStruct> issues = getSelectedIssues();

        for (int i = 0; i < issues.size(); i++) {

            if (issues.get(i).getSeverity() != severity)
                continue;

            String path = issues.get(i).getPath();

            while (!path.isEmpty() && issuePaths.add(path)) {

                int separator = path.lastIndexOf(InfoSetting.INFO_PATH_SEPARATOR);

                path = separator != EngineSetting.INDEX_NOT_FOUND ? path.substring(0, separator) : "";
            }
        }

        return issuePaths;
    }

    private ObjectArrayList<InfoIssueStruct> getSelectedIssues() {

        ObjectArrayList<InfoIssueStruct> selectedIssues = new ObjectArrayList<>();

        if (selectedInfoDocumentInstance == null)
            return selectedIssues;

        ObjectArrayList<InfoIssueStruct> issues = getIssues(selectedInfoDocumentInstance);
        String entryName = getSelectedEntryArpg() != null ? getSelectedIssueEntryName() : null;

        for (int i = 0; i < issues.size(); i++)
            if (entryName == null || entryName.equals(issues.get(i).getEntryName()))
                selectedIssues.add(issues.get(i));

        selectedIssues.sort((a, b) -> Boolean.compare(b.isError(), a.isError()));

        return selectedIssues;
    }

    private int countErrors(ObjectArrayList<InfoIssueStruct> issues) {

        int errors = 0;

        for (int i = 0; i < issues.size(); i++)
            if (issues.get(i).isError())
                errors++;

        return errors;
    }

    String describeIssue(InfoIssueStruct infoIssueStruct) {

        String location = infoIssueStruct.getPath().isEmpty()
                ? infoIssueStruct.getEntryName() != null ? infoIssueStruct.getEntryName() : ""
                : toDisplayPath(infoIssueStruct.getPath());

        return location.isEmpty()
                ? infoIssueStruct.getMessage()
                : location + InfoSetting.INFO_ISSUE_SEPARATOR + infoIssueStruct.getMessage();
    }

    String toDisplayPath(String path) {
        return path.replace(InfoSetting.INFO_PATH_SEPARATOR, InfoSetting.INFO_ISSUE_PATH_SEPARATOR);
    }

    public String findResourceName(InfoEntryStruct infoEntryStruct, String directory) {

        InfoSchemaHandle infoSchemaHandle = getSchema(infoEntryStruct.getSchemaName());
        InfoDocumentInstance infoDocumentInstance = findDocument(infoSchemaHandle, infoEntryStruct.getDefinitionName());

        if (infoDocumentInstance == null)
            return null;

        ObjectArrayList<InfoLinkStruct> links = infoValidationBranch.collectLinks(
                infoSchemaHandle, infoDocumentInstance.getDefinitionName(), infoDocumentInstance.getRoot());

        for (int i = 0; i < links.size(); i++) {

            InfoLinkStruct infoLinkStruct = links.get(i);

            if (infoLinkStruct.getKind() == InfoReferenceKind.RESOURCE
                    && infoLinkStruct.getTargetName().equals(directory)
                    && infoLinkStruct.getEntryName().equals(infoEntryStruct.getEntryName()))
                return infoLinkStruct.getName();
        }

        return null;
    }

    public boolean isResourceNamed(String directory, String name) {
        return infoIntegrityBranch.isResourceNamed(directory, name);
    }

    // Expansion \\

    public void toggleExpanded(String path) {

        if (getSelectedEntryArpg() == null)
            return;

        String expansionKey = toExpansionKey(path);

        if (!toggledPaths.remove(expansionKey))
            toggledPaths.add(expansionKey);

        notifyChanged();
    }

    boolean isExpanded(String path) {
        return toggledPaths.contains(toExpansionKey(path));
    }

    private String toExpansionKey(String path) {
        return activeInfoSchemaHandle.getSchemaName() + InfoSetting.HIERARCHY_KEY_SEPARATOR
                + selectedInfoDocumentInstance.getDefinitionName() + InfoSetting.HIERARCHY_KEY_SEPARATOR
                + selectedEntryName + InfoSetting.HIERARCHY_KEY_SEPARATOR
                + path;
    }

    // Status \\

    private void notifyChanged() {
        revision++;
    }

    private void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        editorMessageManager.report(statusMessage);
        this.statusRefused = false;
        notifyChanged();
    }

    boolean refuse(String reason) {

        this.refusal = reason;
        setStatusMessage(reason);
        this.statusRefused = true;

        return false;
    }

    public String getRefusal() {
        return refusal;
    }

    public String getTitleText() {

        if (activeInfoSchemaHandle == null)
            return "";

        StringBuilder titleStringBuilder = new StringBuilder(activeInfoSchemaHandle.getTabName());

        if (selectedFolderName != null)
            titleStringBuilder.append(InfoSetting.INFO_TITLE_SEPARATOR).append(selectedFolderName);

        if (selectedInfoDocumentInstance == null)
            return titleStringBuilder.toString();

        titleStringBuilder.append(InfoSetting.INFO_TITLE_SEPARATOR)
                .append(selectedInfoDocumentInstance.getDefinitionName());

        if (selectedInfoDocumentInstance.isDirty())
            titleStringBuilder.append(InfoSetting.INFO_DIRTY_MARKER);

        if (activeInfoSchemaHandle.isArrayLayout() && selectedEntryName != null)
            titleStringBuilder.append(InfoSetting.INFO_TITLE_SEPARATOR).append(selectedEntryName);

        return titleStringBuilder.toString();
    }

    public File getSelectedFile() {
        return selectedInfoDocumentInstance != null
                ? infoLibraryBranch
                        .getFile(selectedInfoDocumentInstance.getSchema(),
                        selectedInfoDocumentInstance.getDefinitionName())
                : null;
    }

    public String getStatusText() {

        if (statusMessage != null)
            return statusMessage;

        if (selectedFolderName != null)
            return InfoSetting.INFO_STATUS_FOLDER_SELECTED;

        if (selectedInfoDocumentInstance == null)
            return InfoSetting.INFO_STATUS_NO_SELECTION;

        ObjectArrayList<InfoIssueStruct> issues = getSelectedIssues();
        int errors = countErrors(issues);

        if (errors > 0)
            return errors + (errors == 1
                    ? InfoSetting.INFO_STATUS_PROBLEM
                    : InfoSetting.INFO_STATUS_PROBLEMS) + describeIssue(issues.get(0));

        if (!issues.isEmpty())
            return issues.size() + (issues.size() == 1
                    ? InfoSetting.INFO_STATUS_IGNORED
                    : InfoSetting.INFO_STATUS_IGNORED_PLURAL) + describeIssue(issues.get(0));

        if (getSelectedEntryArpg() == null)
            return InfoSetting.INFO_STATUS_FILE_SELECTED;

        return activeInfoSchemaHandle.getDirectory() + InfoSetting.INFO_FOLDER_SEPARATOR
                + ArpgUtility.toFileName(selectedInfoDocumentInstance.getDefinitionName());
    }

    public boolean hasStatusProblem() {
        return statusMessage != null ? statusRefused : countErrors(getSelectedIssues()) > 0;
    }

    // Utility \\

    private String emptyToNull(String text) {
        return text.isEmpty() ? null : text;
    }

    // Accessible \\

    InfoSchemaHandle getSchema(String schemaName) {

        InfoSchemaHandle infoSchemaHandle = schemaName2InfoSchemaHandle.get(schemaName);

        if (infoSchemaHandle == null)
            throwException("Unknown info schema '" + schemaName + "'.");

        return infoSchemaHandle;
    }

    ObjectArrayList<InfoSchemaHandle> getNamingSchemas(String schemaName) {
        return schemaName2NamingSchemas.get(schemaName);
    }

    ObjectArrayList<InfoSchemaHandle> getReferrerSchemas(String schemaName) {
        return schemaName2ReferrerSchemas.get(schemaName);
    }

    ObjectArrayList<InfoSchemaHandle> getResourceReferrerSchemas(String directory) {

        ObjectArrayList<InfoSchemaHandle> referrers = directory2ReferrerSchemas.get(directory);

        return referrers != null ? referrers : new ObjectArrayList<>();
    }

    int getUniqueRevision(InfoSchemaHandle infoSchemaHandle) {
        return schemaName2UniqueRevision.getInt(infoSchemaHandle.getSchemaName());
    }

    int getNameRevision() {
        return nameRevision;
    }

    public boolean hasEntry(String schemaName, String definitionName, String entryName) {

        InfoDocumentInstance infoDocumentInstance = findDocument(getSchema(schemaName), definitionName);

        return infoDocumentInstance != null
                && infoDocumentInstance.findEntryIndex(entryName) != EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean referencesSchema(String schemaName, String referencedSchemaName) {
        return getSchema(schemaName).getReferencedSchemaNames().contains(referencedSchemaName);
    }

    public boolean hasDocument(String schemaName, String definitionName) {
        return isDefinitionNameTaken(getSchema(schemaName), definitionName);
    }

    public boolean isDocumentDirty(String schemaName, String definitionName) {

        InfoDocumentInstance infoDocumentInstance = findDocument(getSchema(schemaName), definitionName);

        return infoDocumentInstance != null && infoDocumentInstance.isDirty();
    }

    public InfoEntryStruct findEntry(String schemaName, String definitionName, String entryName) {

        InfoSchemaHandle infoSchemaHandle = getSchema(schemaName);
        InfoDocumentInstance infoDocumentInstance = findDocument(infoSchemaHandle, definitionName);
        ArpgObjectStruct entryArpg =
                infoDocumentInstance != null ? resolveEntryArpg(infoSchemaHandle, infoDocumentInstance, entryName)
                : null;

        return entryArpg != null ? new InfoEntryStruct(schemaName, definitionName, entryName, entryArpg) : null;
    }

    public ObjectArrayList<InfoEntryStruct> getEntries(String schemaName) {

        InfoSchemaHandle infoSchemaHandle = getSchema(schemaName);
        ObjectArrayList<InfoDocumentInstance> documents = getDocuments(infoSchemaHandle);
        ObjectArrayList<InfoEntryStruct> entries = new ObjectArrayList<>();

        for (int i = 0; i < documents.size(); i++)
            addEntries(infoSchemaHandle, documents.get(i), entries);

        return entries;
    }

    private void addEntries(
            InfoSchemaHandle infoSchemaHandle,
            InfoDocumentInstance infoDocumentInstance,
            ObjectArrayList<InfoEntryStruct> entries) {

        if (!infoSchemaHandle.isArrayLayout()) {
            entries.add(new InfoEntryStruct(
                    infoSchemaHandle.getSchemaName(), infoDocumentInstance.getDefinitionName(),
                    infoDocumentInstance.getDefinitionName(),
                    infoDocumentInstance.getRoot()));
            return;
        }

        ObjectArrayList<String> entryNames = infoDocumentInstance.getEntryNames();

        for (int i = 0; i < entryNames.size(); i++)
            entries.add(new InfoEntryStruct(
                    infoSchemaHandle.getSchemaName(), infoDocumentInstance.getDefinitionName(), entryNames.get(i),
                    infoDocumentInstance.findEntry(entryNames.get(i))));
    }

    public int getRevision() {
        return revision;
    }
}

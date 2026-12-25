package editor.bootstrap.infopipeline.infomanager;

import java.io.File;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infodocument.InfoDocumentInstance;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import editor.bootstrap.infopipeline.util.InfoResourceNaming;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgValueStruct;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class InfoReferenceBranch extends BranchPackage {

    /*
     * Answers what the game would find by a name. Every schema's entries are
     * indexed under the names the game registers them by — the file for one
     * entry per file, the file and entry name for an array layout, the entry
     * name alone for a schema referenced by name, every pairing for an entry
     * the game makes many of — counted, so a name held
     * twice shows, and rebuilt only once names have moved anywhere. Resource
     * directories are scanned once and named as the game names their files,
     * until a tool writes or removes one. Unique values are counted per
     * schema and recounted once one of them moves. An entry kept one to a
     * file is found by its name as it stands in the editor, for a loop to be
     * walked through it.
     */

    // Internal
    private InfoManager infoManager;

    // Names
    private Object2ObjectOpenHashMap<String, Object2IntOpenHashMap<String>> schemaName2NameCounts;
    private Object2IntOpenHashMap<String> schemaName2NameRevision;

    // Values
    private Object2ObjectOpenHashMap<String, Object2IntOpenHashMap<String>> uniqueKey2ValueCounts;
    private Object2IntOpenHashMap<String> uniqueKey2UniqueRevision;

    // Resources
    private Object2ObjectOpenHashMap<String, ObjectOpenHashSet<String>> resourceKey2ResourceNames;

    // Internal \\

    @Override
    protected void create() {

        // Names
        this.schemaName2NameCounts = new Object2ObjectOpenHashMap<>();
        this.schemaName2NameRevision = new Object2IntOpenHashMap<>();
        this.schemaName2NameRevision.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        // Values
        this.uniqueKey2ValueCounts = new Object2ObjectOpenHashMap<>();
        this.uniqueKey2UniqueRevision = new Object2IntOpenHashMap<>();
        this.uniqueKey2UniqueRevision.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        // Resources
        this.resourceKey2ResourceNames = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
    }

    // Names \\

    private String toReferenceName(InfoSchemaHandle infoSchemaHandle, String definitionName, String entryName) {

        if (!infoSchemaHandle.isArrayLayout())
            return definitionName;

        return infoSchemaHandle.isReferencedByName()
                ? entryName
                : definitionName + InfoSetting.INFO_REFERENCE_SEPARATOR + entryName;
    }

    void addLiveNames(InfoDocumentInstance infoDocumentInstance, ObjectOpenHashSet<String> names) {

        InfoSchemaHandle infoSchemaHandle = infoDocumentInstance.getSchema();

        if (!infoSchemaHandle.isArrayLayout()) {
            names.add(infoDocumentInstance.getDefinitionName());
            return;
        }

        addReferenceNames(infoDocumentInstance, infoDocumentInstance.collectNames(), names);
    }

    void addEntryNames(
            InfoDocumentInstance infoDocumentInstance,
            String entryName,
            ObjectOpenHashSet<String> names) {

        ObjectArrayList<String> entryNames = new ObjectArrayList<>();

        infoDocumentInstance.addEntryNames(entryName, entryNames);
        addReferenceNames(infoDocumentInstance, entryNames, names);
    }

    private void addReferenceNames(
            InfoDocumentInstance infoDocumentInstance,
            ObjectArrayList<String> entryNames,
            ObjectOpenHashSet<String> names) {
        for (int i = 0; i < entryNames.size(); i++)
            names.add(toReferenceName(
                    infoDocumentInstance.getSchema(), infoDocumentInstance.getDefinitionName(), entryNames.get(i)));
    }

    void addSavedNames(InfoDocumentInstance infoDocumentInstance, ObjectOpenHashSet<String> names) {

        if (!infoDocumentInstance.isOnDisk())
            return;

        InfoSchemaHandle infoSchemaHandle = infoDocumentInstance.getSchema();

        if (!infoSchemaHandle.isArrayLayout()) {
            names.add(infoDocumentInstance.getDefinitionName());
            return;
        }

        for (String entryName : infoDocumentInstance.getSavedNames())
            names.add(toReferenceName(infoSchemaHandle, infoDocumentInstance.getDefinitionName(), entryName));
    }

    String getTabName(String schemaName) {
        return infoManager.getSchema(schemaName).getTabName();
    }

    boolean hasName(String schemaName, String name) {
        return countName(schemaName, name) > 0;
    }

    void collectNames(String schemaName, ObjectArrayList<String> names) {
        names.addAll(resolveNameCounts(schemaName).keySet());
    }

    int countName(String schemaName, String name) {
        return resolveNameCounts(schemaName).getInt(name);
    }

    ArpgObjectStruct findEntryArpg(String schemaName, String name) {

        InfoEntryStruct infoEntryStruct = infoManager.findEntry(schemaName, name, name);

        return infoEntryStruct != null ? infoEntryStruct.getArpg() : null;
    }

    private Object2IntOpenHashMap<String> resolveNameCounts(String schemaName) {

        Object2IntOpenHashMap<String> nameCounts = schemaName2NameCounts.get(schemaName);

        if (nameCounts != null && schemaName2NameRevision.getInt(schemaName) == infoManager.getNameRevision())
            return nameCounts;

        nameCounts = new Object2IntOpenHashMap<>();

        ObjectArrayList<InfoDocumentInstance> documents = infoManager.getDocuments(infoManager.getSchema(schemaName));
        ObjectOpenHashSet<String> names = new ObjectOpenHashSet<>();

        for (int i = 0; i < documents.size(); i++)
            countNames(documents.get(i), names, nameCounts);

        schemaName2NameCounts.put(schemaName, nameCounts);
        schemaName2NameRevision.put(schemaName, infoManager.getNameRevision());

        return nameCounts;
    }

    private void countNames(
            InfoDocumentInstance infoDocumentInstance,
            ObjectOpenHashSet<String> names,
            Object2IntOpenHashMap<String> nameCounts) {

        InfoSchemaHandle infoSchemaHandle = infoDocumentInstance.getSchema();

        if (!infoSchemaHandle.isArrayLayout()) {
            nameCounts.addTo(infoDocumentInstance.getDefinitionName(), 1);
            return;
        }

        ObjectArrayList<String> entryNames = infoDocumentInstance.collectNames();

        names.clear();

        for (int i = 0; i < entryNames.size(); i++) {

            String name =
                    toReferenceName(infoSchemaHandle, infoDocumentInstance.getDefinitionName(), entryNames.get(i));

            if (names.add(name) || infoSchemaHandle.isReferencedByName())
                nameCounts.addTo(name, 1);
        }
    }

    // Values \\

    int countUniqueValue(InfoSchemaHandle infoSchemaHandle, String key, ArpgValueStruct value) {
        return resolveValueCounts(infoSchemaHandle, key).getInt(toValueKey(value));
    }

    private Object2IntOpenHashMap<String> resolveValueCounts(InfoSchemaHandle infoSchemaHandle, String key) {

        String uniqueKey = infoSchemaHandle.getSchemaName() + InfoSetting.HIERARCHY_KEY_SEPARATOR + key;
        Object2IntOpenHashMap<String> valueCounts = uniqueKey2ValueCounts.get(uniqueKey);
        int uniqueRevision = infoManager.getUniqueRevision(infoSchemaHandle);

        if (valueCounts != null && uniqueKey2UniqueRevision.getInt(uniqueKey) == uniqueRevision)
            return valueCounts;

        valueCounts = new Object2IntOpenHashMap<>();

        ObjectArrayList<InfoDocumentInstance> documents = infoManager.getDocuments(infoSchemaHandle);

        for (int i = 0; i < documents.size(); i++)
            countValues(documents.get(i), key, valueCounts);

        uniqueKey2ValueCounts.put(uniqueKey, valueCounts);
        uniqueKey2UniqueRevision.put(uniqueKey, uniqueRevision);

        return valueCounts;
    }

    private void countValues(
            InfoDocumentInstance infoDocumentInstance,
            String key,
            Object2IntOpenHashMap<String> valueCounts) {

        if (!infoDocumentInstance.getSchema().isArrayLayout()) {
            countValue(infoDocumentInstance.getRoot(), key, valueCounts);
            return;
        }

        for (ArpgElementStruct entry : infoDocumentInstance.getEntryArray())
            if (entry.isObject())
                countValue(entry.getAsObject(), key, valueCounts);
    }

    private void countValue(ArpgObjectStruct entryArpg, String key, Object2IntOpenHashMap<String> valueCounts) {

        ArpgElementStruct value = entryArpg.get(key);

        if (value != null && value.isValue())
            valueCounts.addTo(toValueKey(value.getAsValue()), 1);
    }

    private String toValueKey(ArpgValueStruct value) {
        return value.isString()
                ? InfoSetting.INFO_VALUE_KEY_STRING + value.getAsString().toLowerCase()
                : InfoSetting.INFO_VALUE_KEY_OTHER + value.getAsString();
    }

    // Resources \\

    boolean hasResource(String directory, InfoResourceNaming naming, String name) {
        return resolveResourceNames(directory, naming).contains(name);
    }

    void collectResources(String directory, InfoResourceNaming naming, ObjectArrayList<String> names) {
        names.addAll(resolveResourceNames(directory, naming));
    }

    void forgetResources() {
        resourceKey2ResourceNames.clear();
    }

    private ObjectOpenHashSet<String> resolveResourceNames(String directory, InfoResourceNaming naming) {

        String resourceKey = directory + InfoSetting.HIERARCHY_KEY_SEPARATOR + naming.getSchemaName();
        ObjectOpenHashSet<String> resourceNames = resourceKey2ResourceNames.get(resourceKey);

        if (resourceNames != null)
            return resourceNames;

        resourceNames = scanResources(new File(directory), naming);
        resourceKey2ResourceNames.put(resourceKey, resourceNames);

        return resourceNames;
    }

    private ObjectOpenHashSet<String> scanResources(File root, InfoResourceNaming naming) {

        ObjectOpenHashSet<String> resourceNames = new ObjectOpenHashSet<>();

        if (!root.isDirectory())
            return resourceNames;

        ObjectArrayList<File> files = naming == InfoResourceNaming.TILE
                ? FileUtility.collectFiles(root, EngineSetting.TEXTURE_FILE_EXTENSIONS)
                : FileUtility.collectFiles(root);

        for (int i = 0; i < files.size(); i++) {

            String resourceName = toResourceName(root, files.get(i), naming);

            if (resourceName != null)
                resourceNames.add(resourceName);
        }

        return resourceNames;
    }

    private String toResourceName(File root, File file, InfoResourceNaming naming) {
        return switch (naming) {
            case STEM -> FileUtility.getPathWithFileNameWithoutExtension(root, file);
            case FILE -> FileUtility.getPathWithFileNameWithExtension(root, file);
            case TILE -> toTileName(FileUtility.getPathWithFileNameWithoutExtension(root, file));
        };
    }

    private String toTileName(String path) {

        int folderEnd = path.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);
        int aliasStart = path.indexOf(InfoSetting.INFO_TILE_ALIAS_SEPARATOR, folderEnd + 1);

        if (folderEnd == EngineSetting.INDEX_NOT_FOUND || aliasStart == EngineSetting.INDEX_NOT_FOUND)
            return null;

        if (aliasStart == folderEnd + 1 || path.indexOf(InfoSetting.INFO_TILE_ALIAS_SEPARATOR, aliasStart + 1)
                != EngineSetting.INDEX_NOT_FOUND)
            return null;

        return path.substring(0, aliasStart);
    }
}

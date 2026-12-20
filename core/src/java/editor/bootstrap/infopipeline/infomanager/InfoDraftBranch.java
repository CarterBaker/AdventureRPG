package editor.bootstrap.infopipeline.infomanager;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infodocument.InfoDocumentInstance;
import editor.bootstrap.infopipeline.infoissue.InfoIssueStruct;
import editor.bootstrap.infopipeline.infoschema.InfoFieldStruct;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import editor.bootstrap.infopipeline.infotarget.InfoTargetStruct;
import editor.bootstrap.infopipeline.util.InfoFieldType;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class InfoDraftBranch extends BranchPackage {

    /*
     * The entry the New and Duplicate dialog makes before it exists: a blank
     * entry of the schema's defaults, or a copy of the one selected, held
     * apart from every file until it checks out. Its plain top-level fields
     * are edited through the same paths as the Properties tab's rows, a field
     * left as it is keeping its default, and it is only made once its name is
     * free, every unique value is its own and the game could load it, so a
     * new or copied entry never starts broken. A unique value is written into
     * the draft from the start, so its default is checked like any other.
     */

    // Internal
    private InfoManager infoManager;
    private InfoEditBranch infoEditBranch;
    private InfoChoiceBranch infoChoiceBranch;
    private InfoReferenceBranch infoReferenceBranch;
    private InfoValidationBranch infoValidationBranch;

    // Draft
    private InfoSchemaHandle infoSchemaHandle;
    private String definitionName;
    private String folderPrefix;
    private String sourceName;
    private ArpgObjectStruct draftArpg;
    private ObjectArrayList<String> keys;

    // Check
    private InfoDocumentInstance checkInfoDocumentInstance;

    // Internal \\

    @Override
    protected void create() {

        // Draft
        this.keys = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.infoEditBranch = get(InfoEditBranch.class);
        this.infoChoiceBranch = get(InfoChoiceBranch.class);
        this.infoReferenceBranch = get(InfoReferenceBranch.class);
        this.infoValidationBranch = get(InfoValidationBranch.class);
    }

    // Draft \\

    void begin(
            InfoSchemaHandle draftInfoSchemaHandle,
            String draftDefinitionName,
            String draftFolderPrefix,
            ArpgObjectStruct sourceArpg,
            String draftSourceName) {

        this.infoSchemaHandle = draftInfoSchemaHandle;
        this.definitionName = draftDefinitionName;
        this.folderPrefix = draftFolderPrefix;
        this.sourceName = draftSourceName;
        this.draftArpg = sourceArpg != null
                ? sourceArpg.deepCopy()
                : infoEditBranch.createDefault(draftInfoSchemaHandle.getRootField()).getAsObject();

        if (draftInfoSchemaHandle.isArrayLayout())
            draftArpg.remove(draftInfoSchemaHandle.getNameField());

        collectKeys();
        writeUniqueDefaults();
    }

    void end() {

        this.infoSchemaHandle = null;
        this.definitionName = null;
        this.folderPrefix = null;
        this.sourceName = null;
        this.draftArpg = null;
        keys.clear();
    }

    private void collectKeys() {

        keys.clear();

        ObjectArrayList<InfoFieldStruct> fields = infoSchemaHandle.getRootField().getFields();

        for (int i = 0; i < fields.size(); i++)
            if (isPlain(fields.get(i).getType()) && !isNameKey(fields.get(i).getKey()))
                keys.add(fields.get(i).getKey());
    }

    private void writeUniqueDefaults() {

        ObjectArrayList<String> uniqueKeys = infoSchemaHandle.getUniqueKeys();

        for (int i = 0; i < uniqueKeys.size(); i++)
            if (keys.contains(uniqueKeys.get(i)))
                resolveWritten(uniqueKeys.get(i));
    }

    private boolean isPlain(InfoFieldType type) {
        return type == InfoFieldType.STRING || type == InfoFieldType.INT || type == InfoFieldType.FLOAT
                || type == InfoFieldType.BOOLEAN || type == InfoFieldType.ENUM;
    }

    private boolean isNameKey(String key) {
        return infoSchemaHandle.isArrayLayout() && key.equals(infoSchemaHandle.getNameField());
    }

    // Fields \\

    InfoFieldType getType(String key) {
        return infoSchemaHandle.getRootField().findField(key).getType();
    }

    String getValueText(String key) {

        InfoTargetStruct infoTargetStruct = resolve(key);
        ArpgElementStruct value =
                infoTargetStruct.hasValue() ? infoTargetStruct.getValue()
                : infoTargetStruct.getField().getDefaultValue();

        return infoEditBranch.formatValue(value, infoTargetStruct.getField().getType());
    }

    boolean isChoice(String key) {
        return infoChoiceBranch.isChoice(infoSchemaHandle.getRootField().findField(key));
    }

    boolean hasRange(String key) {
        return infoEditBranch.hasRange(infoSchemaHandle.getRootField().findField(key));
    }

    float getFraction(String key) {

        InfoTargetStruct infoTargetStruct = resolve(key);
        ArpgElementStruct value =
                infoTargetStruct.hasValue() ? infoTargetStruct.getValue()
                : infoTargetStruct.getField().getDefaultValue();

        return infoEditBranch.toFraction(infoTargetStruct.getField(), value);
    }

    void setFraction(String key, float fraction) {
        infoEditBranch.setFraction(resolveWritten(key), fraction);
    }

    void step(String key, int steps) {

        InfoTargetStruct infoTargetStruct = resolveWritten(key);
        InfoFieldType type = infoTargetStruct.resolveType();

        if (type == InfoFieldType.INT || type == InfoFieldType.FLOAT)
            infoEditBranch.step(infoTargetStruct, steps);
        else if (infoChoiceBranch.isChoice(infoTargetStruct.getField()))
            infoChoiceBranch.cycle(infoTargetStruct, steps);
    }

    boolean isValueValid(String key, String text) {
        return infoEditBranch.parse(resolve(key), text) != null;
    }

    void editValue(String key, String text) {

        InfoTargetStruct infoTargetStruct = resolveWritten(key);
        ArpgElementStruct value = infoEditBranch.parse(infoTargetStruct, text);

        if (value != null)
            infoTargetStruct.write(value);
    }

    private InfoTargetStruct resolve(String key) {
        return infoEditBranch.resolve(draftArpg, infoSchemaHandle.getRootField(), key);
    }

    private InfoTargetStruct resolveWritten(String key) {

        InfoTargetStruct infoTargetStruct = resolve(key);

        if (infoTargetStruct.hasValue())
            return infoTargetStruct;

        infoTargetStruct.write(infoEditBranch.createDefault(infoTargetStruct.getField()));

        return resolve(key);
    }

    // Check \\

    String findProblem(String name) {

        if (name.isEmpty())
            return InfoSetting.INFO_DRAFT_PROBLEM_NO_NAME;

        if (!FileUtility.isValidFileName(name, EditorSetting.NAME_INPUT_MAX_LENGTH)
                || name.contains(InfoSetting.HIERARCHY_KEY_SEPARATOR))
            return InfoSetting.INFO_DRAFT_PROBLEM_INVALID_NAME;

        if (isNameTaken(name))
            return name + InfoSetting.INFO_DRAFT_PROBLEM_TAKEN;

        String uniqueProblem = findUniqueProblem();

        return uniqueProblem.isEmpty() ? findIssue(name) : uniqueProblem;
    }

    private boolean isNameTaken(String name) {

        if (!infoSchemaHandle.isArrayLayout())
            return infoManager.isDefinitionNameTaken(infoSchemaHandle, folderPrefix + name);

        InfoDocumentInstance infoDocumentInstance = infoManager.findDocument(infoSchemaHandle, definitionName);

        return infoDocumentInstance != null
                && infoDocumentInstance.findEntryIndex(name) != EngineSetting.INDEX_NOT_FOUND;
    }

    private String findUniqueProblem() {

        ObjectArrayList<String> uniqueKeys = infoSchemaHandle.getUniqueKeys();

        for (int i = 0; i < uniqueKeys.size(); i++) {

            ArpgElementStruct value = draftArpg.get(uniqueKeys.get(i));

            if (value != null && value.isValue()
                    && infoReferenceBranch
                            .countUniqueValue(infoSchemaHandle, uniqueKeys.get(i), value.getAsValue()) > 0)
                return infoManager.toDisplayPath(uniqueKeys.get(i)) + InfoSetting.INFO_DRAFT_PROBLEM_UNIQUE;
        }

        return InfoSetting.INFO_REFUSAL_NONE;
    }

    private String findIssue(String name) {

        if (checkInfoDocumentInstance == null)
            this.checkInfoDocumentInstance = create(InfoDocumentInstance.class);

        ArpgObjectStruct entryArpg = draftArpg.deepCopy();
        ArpgObjectStruct root = entryArpg;
        String documentName = folderPrefix + name;

        if (infoSchemaHandle.isArrayLayout()) {

            ArpgArrayStruct entries = new ArpgArrayStruct();

            entryArpg.addProperty(infoSchemaHandle.getNameField(), name);
            entries.add(entryArpg);
            root = new ArpgObjectStruct();
            root.add(infoSchemaHandle.getEntriesKey(), entries);
            documentName = definitionName;
        }

        checkInfoDocumentInstance.constructor(infoSchemaHandle, documentName, root, false);

        ObjectArrayList<InfoIssueStruct> issues = infoValidationBranch.validate(checkInfoDocumentInstance);

        for (int i = 0; i < issues.size(); i++)
            if (issues.get(i).isError())
                return infoManager.describeIssue(issues.get(i));

        return InfoSetting.INFO_REFUSAL_NONE;
    }

    // Create \\

    boolean create(String name) {

        if (!findProblem(name).isEmpty())
            return false;

        InfoSchemaHandle madeInfoSchemaHandle = infoSchemaHandle;
        ArpgObjectStruct madeArpg = draftArpg;
        String madeDefinitionName = madeInfoSchemaHandle.isArrayLayout() ? definitionName : folderPrefix + name;

        end();

        if (madeInfoSchemaHandle.isArrayLayout())
            infoManager.createEntry(
                    madeInfoSchemaHandle.getSchemaName(), madeDefinitionName, name, entryArpg ->
                    copyInto(madeArpg, entryArpg));
        else
            infoManager.createDocument(
                    madeInfoSchemaHandle.getSchemaName(), madeDefinitionName, root -> copyInto(madeArpg, root));

        return true;
    }

    private void copyInto(ArpgObjectStruct source, ArpgObjectStruct target) {
        for (String key : source.keySet())
            target.add(key, source.get(key).deepCopy());
    }

    // Accessible \\

    boolean isOpen() {
        return infoSchemaHandle != null;
    }

    ObjectArrayList<String> getKeys() {
        return keys;
    }

    String getTitle() {
        return sourceName != null
                ? InfoSetting.INFO_DRAFT_TITLE_COPY + sourceName
                : InfoSetting.INFO_DRAFT_TITLE_NEW + infoReferenceBranch.getTabName(infoSchemaHandle.getSchemaName());
    }
}

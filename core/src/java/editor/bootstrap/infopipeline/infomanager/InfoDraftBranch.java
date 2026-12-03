package editor.bootstrap.infopipeline.infomanager;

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
    private InfoSchemaHandle schema;
    private String definitionName;
    private String folderPrefix;
    private String sourceName;
    private ArpgObjectStruct draftArpg;
    private ObjectArrayList<String> keys;

    // Check — the document a draft is validated in, never listed with the schema's files
    private InfoDocumentInstance checkDocument;

    // Base \\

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

    // A draft of the schema's defaults, or of a copy of an entry, made in a file (an array layout's) or a folder
    void begin(
            InfoSchemaHandle draftSchema,
            String draftDefinitionName,
            String draftFolderPrefix,
            ArpgObjectStruct sourceArpg,
            String draftSourceName) {

        this.schema = draftSchema;
        this.definitionName = draftDefinitionName;
        this.folderPrefix = draftFolderPrefix;
        this.sourceName = draftSourceName;
        this.draftArpg = sourceArpg != null
                ? sourceArpg.deepCopy()
                : infoEditBranch.createDefault(draftSchema.getRootField()).getAsObject();

        if (draftSchema.isArrayLayout())
            draftArpg.remove(draftSchema.getNameField());

        collectKeys();
        writeUniqueDefaults();
    }

    void end() {

        this.schema = null;
        this.definitionName = null;
        this.folderPrefix = null;
        this.sourceName = null;
        this.draftArpg = null;
        keys.clear();
    }

    // Every plain field at the top of an entry, in the schema's order: the values the dialog sets
    private void collectKeys() {

        keys.clear();

        ObjectArrayList<InfoFieldStruct> fields = schema.getRootField().getFields();

        for (int i = 0; i < fields.size(); i++)
            if (isPlain(fields.get(i).getType()) && !isNameKey(fields.get(i).getKey()))
                keys.add(fields.get(i).getKey());
    }

    private void writeUniqueDefaults() {

        ObjectArrayList<String> uniqueKeys = schema.getUniqueKeys();

        for (int i = 0; i < uniqueKeys.size(); i++)
            if (keys.contains(uniqueKeys.get(i)))
                resolveWritten(uniqueKeys.get(i));
    }

    private boolean isPlain(InfoFieldType type) {
        return type == InfoFieldType.STRING || type == InfoFieldType.INT || type == InfoFieldType.FLOAT
                || type == InfoFieldType.BOOLEAN || type == InfoFieldType.ENUM;
    }

    private boolean isNameKey(String key) {
        return schema.isArrayLayout() && key.equals(schema.getNameField());
    }

    // Fields \\

    InfoFieldType getType(String key) {
        return schema.getRootField().findField(key).getType();
    }

    // The value as the entry would hold it: the one set, or the field's default
    String getValueText(String key) {

        InfoTargetStruct target = resolve(key);
        ArpgElementStruct value = target.hasValue() ? target.getValue() : target.getField().getDefaultValue();

        return infoEditBranch.formatValue(value, target.getField().getType());
    }

    boolean isChoice(String key) {
        return infoChoiceBranch.isChoice(schema.getRootField().findField(key));
    }

    boolean hasRange(String key) {
        return infoEditBranch.hasRange(schema.getRootField().findField(key));
    }

    float getFraction(String key) {

        InfoTargetStruct target = resolve(key);
        ArpgElementStruct value = target.hasValue() ? target.getValue() : target.getField().getDefaultValue();

        return infoEditBranch.toFraction(target.getField(), value);
    }

    void setFraction(String key, float fraction) {
        infoEditBranch.setFraction(resolveWritten(key), fraction);
    }

    // A number moved a count of its steps, or a choice that many places along its choices
    void step(String key, int steps) {

        InfoTargetStruct target = resolveWritten(key);
        InfoFieldType type = target.resolveType();

        if (type == InfoFieldType.INT || type == InfoFieldType.FLOAT)
            infoEditBranch.step(target, steps);
        else if (infoChoiceBranch.isChoice(target.getField()))
            infoChoiceBranch.cycle(target, steps);
    }

    boolean isValueValid(String key, String text) {
        return infoEditBranch.parse(resolve(key), text) != null;
    }

    void editValue(String key, String text) {

        InfoTargetStruct target = resolveWritten(key);
        ArpgElementStruct value = infoEditBranch.parse(target, text);

        if (value != null)
            target.write(value);
    }

    private InfoTargetStruct resolve(String key) {
        return infoEditBranch.resolve(draftArpg, schema.getRootField(), key);
    }

    // The field's slot, its default written into the draft first when it holds none yet
    private InfoTargetStruct resolveWritten(String key) {

        InfoTargetStruct target = resolve(key);

        if (target.hasValue())
            return target;

        target.write(infoEditBranch.createDefault(target.getField()));
        return resolve(key);
    }

    // Check \\

    // Why the draft cannot be made under this name, empty once it can
    String findProblem(String name) {

        if (name.isEmpty())
            return EditorSetting.INFO_DRAFT_PROBLEM_NO_NAME;

        if (!FileUtility.isValidFileName(name, EditorSetting.NAME_INPUT_MAX_LENGTH)
                || name.contains(EditorSetting.HIERARCHY_KEY_SEPARATOR))
            return EditorSetting.INFO_DRAFT_PROBLEM_INVALID_NAME;

        if (isNameTaken(name))
            return name + EditorSetting.INFO_DRAFT_PROBLEM_TAKEN;

        String uniqueProblem = findUniqueProblem();

        return uniqueProblem.isEmpty() ? findIssue(name) : uniqueProblem;
    }

    private boolean isNameTaken(String name) {

        if (!schema.isArrayLayout())
            return infoManager.isDefinitionNameTaken(schema, folderPrefix + name);

        InfoDocumentInstance document = infoManager.findDocument(schema, definitionName);
        return document != null && document.findEntryIndex(name) != EngineSetting.INDEX_NOT_FOUND;
    }

    private String findUniqueProblem() {

        ObjectArrayList<String> uniqueKeys = schema.getUniqueKeys();

        for (int i = 0; i < uniqueKeys.size(); i++) {

            ArpgElementStruct value = draftArpg.get(uniqueKeys.get(i));

            if (value != null && value.isValue()
                    && infoReferenceBranch.countUniqueValue(schema, uniqueKeys.get(i), value.getAsValue()) > 0)
                return infoManager.toDisplayPath(uniqueKeys.get(i)) + EditorSetting.INFO_DRAFT_PROBLEM_UNIQUE;
        }

        return EditorSetting.INFO_REFUSAL_NONE;
    }

    // The first problem the game would refuse the entry for, found in a document of its own
    private String findIssue(String name) {

        if (checkDocument == null)
            this.checkDocument = create(InfoDocumentInstance.class);

        ArpgObjectStruct entryArpg = draftArpg.deepCopy();
        ArpgObjectStruct root = entryArpg;
        String documentName = folderPrefix + name;

        if (schema.isArrayLayout()) {

            ArpgArrayStruct entries = new ArpgArrayStruct();

            entryArpg.addProperty(schema.getNameField(), name);
            entries.add(entryArpg);
            root = new ArpgObjectStruct();
            root.add(schema.getEntriesKey(), entries);
            documentName = definitionName;
        }

        checkDocument.constructor(schema, documentName, root, false);

        ObjectArrayList<InfoIssueStruct> issues = infoValidationBranch.validate(checkDocument);

        for (int i = 0; i < issues.size(); i++)
            if (issues.get(i).isError())
                return infoManager.describeIssue(issues.get(i));

        return EditorSetting.INFO_REFUSAL_NONE;
    }

    // Create \\

    // Makes the entry, selected, once nothing stands in its way, and ends the draft
    boolean create(String name) {

        if (!findProblem(name).isEmpty())
            return false;

        InfoSchemaHandle madeSchema = schema;
        ArpgObjectStruct madeArpg = draftArpg;
        String madeDefinitionName = madeSchema.isArrayLayout() ? definitionName : folderPrefix + name;

        end();

        if (madeSchema.isArrayLayout())
            infoManager.createEntry(
                    madeSchema.getSchemaName(), madeDefinitionName, name, entryArpg -> copyInto(madeArpg, entryArpg));
        else
            infoManager.createDocument(
                    madeSchema.getSchemaName(), madeDefinitionName, root -> copyInto(madeArpg, root));

        return true;
    }

    private void copyInto(ArpgObjectStruct source, ArpgObjectStruct target) {
        for (String key : source.keySet())
            target.add(key, source.get(key).deepCopy());
    }

    // Accessible \\

    boolean isOpen() {
        return schema != null;
    }

    ObjectArrayList<String> getKeys() {
        return keys;
    }

    String getTitle() {
        return sourceName != null
                ? EditorSetting.INFO_DRAFT_TITLE_COPY + sourceName
                : EditorSetting.INFO_DRAFT_TITLE_NEW + infoReferenceBranch.getTabName(schema.getSchemaName());
    }
}

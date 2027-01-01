package editor.bootstrap.infopipeline.infodocument;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoissue.InfoIssueStruct;
import editor.bootstrap.infopipeline.infoschema.InfoPairStruct;
import editor.bootstrap.infopipeline.infoschema.InfoPieceStruct;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class InfoDocumentInstance extends InstancePackage {

    /*
     * One content file held in the editor: the schema it follows, its name
     * relative to the schema's directory, and the ARPG tree being edited. Edits stay
     * in memory until saved; dirty marks changes not yet written and onDisk
     * whether the file exists at all. In an array layout the named entries
     * are the objects of the schema's entries array, found by their name field.
     * The names the game makes of its entries, one or, where the schema pairs
     * lists, many to an entry, and those of the entries that break into a
     * piece are kept as they stand and as they lie on disk, so a save can tell which names it would take away, and every edit moves the
     * edit revision its cached problems were found at. The values it holds
     * under its schema's unique keys are kept as one signature, so only an
     * edit that moves one of them makes every file of the schema look again.
     */

    // Identity
    private InfoSchemaHandle infoSchemaHandle;
    private String definitionName;

    // Arpg
    private ArpgObjectStruct root;

    // State
    private boolean dirty;
    private boolean onDisk;
    private int editRevision;

    // Names
    private ObjectArrayList<String> liveNames;
    private ObjectArrayList<String> livePieceNames;
    private ObjectOpenHashSet<String> savedNames;
    private ObjectOpenHashSet<String> savedPieceNames;

    // Unique
    private String uniqueSignature;

    // Issues
    private ObjectArrayList<InfoIssueStruct> issues;
    private int errorCount;
    private int issueEditRevision;
    private int issueContentRevision;

    // Constructor \\

    public void constructor(
            InfoSchemaHandle infoSchemaHandle,
            String definitionName,
            ArpgObjectStruct root,
            boolean onDisk) {

        // Identity
        this.infoSchemaHandle = infoSchemaHandle;
        this.definitionName = definitionName;

        // Arpg
        this.root = root;

        // State
        this.dirty = !onDisk;
        this.onDisk = onDisk;

        // Names
        this.liveNames = collectNames();
        this.livePieceNames = collectPieceNames();
        this.savedNames = onDisk ? new ObjectOpenHashSet<>(liveNames) : new ObjectOpenHashSet<>();
        this.savedPieceNames = onDisk ? new ObjectOpenHashSet<>(livePieceNames) : new ObjectOpenHashSet<>();

        // Unique
        this.uniqueSignature = collectUniqueSignature();

        // Issues
        this.issues = new ObjectArrayList<>();
        this.issueEditRevision = EngineSetting.INDEX_NOT_FOUND;
        this.issueContentRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    // Management \\

    public void markEdited() {

        this.dirty = true;
        this.editRevision++;
    }

    public void markSaved() {

        this.dirty = false;
        this.onDisk = true;
        keepSavedNames();
    }

    public void replaceRoot(ArpgObjectStruct root) {

        this.root = root;
        this.dirty = false;
        this.editRevision++;
        keepSavedNames();
    }

    private void keepSavedNames() {

        this.savedNames = new ObjectOpenHashSet<>(collectNames());
        this.savedPieceNames = new ObjectOpenHashSet<>(collectPieceNames());
    }

    public void restoreRoot(ArpgObjectStruct root, boolean dirty) {

        this.root = root;
        this.dirty = dirty;
        this.editRevision++;
    }

    public boolean refreshNames() {

        ObjectArrayList<String> names = collectNames();
        ObjectArrayList<String> pieceNames = collectPieceNames();

        if (names.equals(liveNames) && pieceNames.equals(livePieceNames))
            return false;

        this.liveNames = names;
        this.livePieceNames = pieceNames;

        return true;
    }

    public boolean refreshUniqueSignature() {

        String signature = collectUniqueSignature();

        if (signature.equals(uniqueSignature))
            return false;

        this.uniqueSignature = signature;

        return true;
    }

    private String collectUniqueSignature() {

        ObjectArrayList<String> uniqueKeys = infoSchemaHandle.getUniqueKeys();
        StringBuilder signatureStringBuilder = new StringBuilder();

        if (uniqueKeys.isEmpty())
            return "";

        if (!infoSchemaHandle.isArrayLayout()) {
            appendUniqueValues(root, uniqueKeys, signatureStringBuilder);
            return signatureStringBuilder.toString();
        }

        for (ArpgElementStruct entry : getEntryArray())
            if (entry.isObject())
                appendUniqueValues(entry.getAsObject(), uniqueKeys, signatureStringBuilder);

        return signatureStringBuilder.toString();
    }

    private void appendUniqueValues(
            ArpgObjectStruct entryArpg,
            ObjectArrayList<String> uniqueKeys,
            StringBuilder outStringBuilder) {
        for (int i = 0; i < uniqueKeys.size(); i++) {

            ArpgElementStruct value = entryArpg.get(uniqueKeys.get(i));

            outStringBuilder.append(value != null ? value.toString() : "").append(InfoSetting.HIERARCHY_KEY_SEPARATOR);
        }
    }

    // Issues \\

    public void setIssues(ObjectArrayList<InfoIssueStruct> issues, int issueEditRevision, int issueContentRevision) {

        this.issues = issues;
        this.errorCount = 0;
        this.issueEditRevision = issueEditRevision;

        for (int i = 0; i < issues.size(); i++)
            if (issues.get(i).isError())
                errorCount++;

        this.issueContentRevision = issueContentRevision;
    }

    public boolean hasIssuesAt(int issueEditRevision, int issueContentRevision) {
        return this.issueEditRevision == issueEditRevision && this.issueContentRevision == issueContentRevision;
    }

    // Entries \\

    public ArpgArrayStruct getEntryArray() {

        ArpgElementStruct entries = root.get(infoSchemaHandle.getEntriesKey());

        return entries != null && entries.isArray() ? entries.getAsArray() : new ArpgArrayStruct();
    }

    public ArpgArrayStruct requireEntryArray() {

        ArpgElementStruct entries = root.get(infoSchemaHandle.getEntriesKey());

        if (entries == null || !entries.isArray())
            root.add(infoSchemaHandle.getEntriesKey(), new ArpgArrayStruct());

        return root.getAsArray(infoSchemaHandle.getEntriesKey());
    }

    public int findEntryIndex(String entryName) {

        ArpgArrayStruct entries = getEntryArray();

        for (int i = 0; i < entries.size(); i++)
            if (entryName.equals(getEntryName(entries.get(i))))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public ArpgObjectStruct findEntry(String entryName) {

        int entryIndex = findEntryIndex(entryName);

        return entryIndex != EngineSetting.INDEX_NOT_FOUND
                ? getEntryArray().get(entryIndex).getAsObject()
                : null;
    }

    public ObjectArrayList<String> getEntryNames() {

        if (!infoSchemaHandle.isArrayLayout())
            return new ObjectArrayList<>();

        ArpgArrayStruct entries = getEntryArray();
        ObjectArrayList<String> entryNames = new ObjectArrayList<>(entries.size());

        for (int i = 0; i < entries.size(); i++) {

            String entryName = getEntryName(entries.get(i));

            if (entryName != null)
                entryNames.add(entryName);
        }

        return entryNames;
    }

    public ObjectArrayList<String> collectNames() {

        ObjectArrayList<String> entryNames = getEntryNames();

        if (infoSchemaHandle.getPairs() == null)
            return entryNames;

        ObjectArrayList<String> names = new ObjectArrayList<>(entryNames.size());

        for (int i = 0; i < entryNames.size(); i++)
            addEntryNames(entryNames.get(i), names);

        return names;
    }

    public void addEntryNames(String entryName, ObjectArrayList<String> names) {

        InfoPairStruct infoPairStruct = infoSchemaHandle.getPairs();
        ArpgObjectStruct entryArpg = infoPairStruct != null ? findEntry(entryName) : null;

        if (entryArpg != null && infoPairStruct.isPaired(entryArpg))
            infoPairStruct.addNames(entryArpg, entryName, names);
        else
            names.add(entryName);
    }

    public ObjectArrayList<String> collectPieceNames() {

        ObjectArrayList<String> names = new ObjectArrayList<>();

        if (infoSchemaHandle.getPieces() == null)
            return names;

        if (!infoSchemaHandle.isArrayLayout()) {
            addPieceNames(root, definitionName, names);
            return names;
        }

        ArpgArrayStruct entries = getEntryArray();

        for (int i = 0; i < entries.size(); i++) {

            String entryName = getEntryName(entries.get(i));

            if (entryName != null)
                addPieceNames(entries.get(i).getAsObject(), entryName, names);
        }

        return names;
    }

    public void addPieceNames(ArpgObjectStruct entryArpg, String entryName, ObjectArrayList<String> names) {

        InfoPairStruct infoPairStruct = infoSchemaHandle.getPairs();
        InfoPieceStruct infoPieceStruct = infoSchemaHandle.getPieces();

        if (infoPairStruct == null || !infoPairStruct.isPaired(entryArpg)) {

            if (infoPieceStruct.hasPiece(entryArpg))
                names.add(entryName);

            return;
        }

        ObjectArrayList<String> firstNames = infoPairStruct.collectFirstNames(entryArpg);

        for (int i = 0; i < firstNames.size(); i++) {

            ArpgObjectStruct firstArpg = findEntry(firstNames.get(i));

            if (firstArpg != null && infoPieceStruct.hasPiece(firstArpg))
                infoPairStruct.addNamesOfFirst(entryArpg, entryName, firstNames.get(i), names);
        }
    }

    public String getEntryName(ArpgElementStruct entry) {

        if (!entry.isObject())
            return null;

        ArpgElementStruct name = entry.getAsObject().get(infoSchemaHandle.getNameField());

        return name != null && name.isValue() ? name.getAsString() : null;
    }

    // Accessible \\

    public InfoSchemaHandle getSchema() {
        return infoSchemaHandle;
    }

    public String getDefinitionName() {
        return definitionName;
    }

    public String getFolderName() {

        int separator = definitionName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);

        return separator != EngineSetting.INDEX_NOT_FOUND ? definitionName.substring(0, separator) : "";
    }

    public String getFileName() {

        int separator = definitionName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);

        return separator != EngineSetting.INDEX_NOT_FOUND ? definitionName.substring(separator + 1) : definitionName;
    }

    public ArpgObjectStruct getRoot() {
        return root;
    }

    public boolean isDirty() {
        return dirty;
    }

    public boolean isOnDisk() {
        return onDisk;
    }

    public int getEditRevision() {
        return editRevision;
    }

    public ObjectOpenHashSet<String> getSavedNames() {
        return savedNames;
    }

    public ObjectOpenHashSet<String> getSavedPieceNames() {
        return savedPieceNames;
    }

    public ObjectArrayList<InfoIssueStruct> getIssues() {
        return issues;
    }

    public int getErrorCount() {
        return errorCount;
    }

    public boolean hasErrors() {
        return errorCount > 0;
    }
}

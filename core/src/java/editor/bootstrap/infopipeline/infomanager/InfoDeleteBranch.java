package editor.bootstrap.infopipeline.infomanager;

import editor.bootstrap.infopipeline.infodocument.InfoDocumentInstance;
import editor.bootstrap.infopipeline.infolink.InfoLinkStruct;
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
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class InfoDeleteBranch extends BranchPackage {

    /*
     * The plan the Delete dialog shows before anything is deleted: every place
     * the editor's content names what goes, each with what becomes of it,
     * removed (where it stands in a list or names a map's key) or replaced by
     * another name it may take. A schema with a replace listener holds more
     * than its entries say (a world's image is painted with its biomes), so
     * its links are only ever replaced, and its listeners hear each
     * replacement before the delete. Carrying the plan out edits every file
     * it reaches, from the last link back so a removal never moves one still
     * to come, saves them, and only then deletes; a file that cannot be saved
     * stops it with the reason before anything is deleted, its edits kept
     * unsaved to be saved or reverted. Either way the plan ends once carried
     * out.
     */

    // Internal
    private InfoManager infoManager;
    private InfoEditBranch infoEditBranch;
    private InfoChoiceBranch infoChoiceBranch;
    private InfoReferenceBranch infoReferenceBranch;
    private InfoIntegrityBranch infoIntegrityBranch;

    // Plan
    private InfoDocumentInstance document;
    private String entryName;
    private String deleteName;
    private ObjectOpenHashSet<String> names;
    private ObjectArrayList<InfoLinkStruct> links;
    private ObjectArrayList<ObjectArrayList<String>> link2Replacements;
    private BooleanArrayList link2Removable;
    private IntArrayList link2Choice;

    // Scratch — main thread only
    private ObjectArrayList<String> choices;
    private ObjectArrayList<InfoDocumentInstance> touched;

    // Base \\

    @Override
    protected void create() {

        // Plan
        this.links = new ObjectArrayList<>();
        this.link2Replacements = new ObjectArrayList<>();
        this.link2Removable = new BooleanArrayList();
        this.link2Choice = new IntArrayList();

        // Scratch
        this.choices = new ObjectArrayList<>();
        this.touched = new ObjectArrayList<>();
    }

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
        this.infoEditBranch = get(InfoEditBranch.class);
        this.infoChoiceBranch = get(InfoChoiceBranch.class);
        this.infoReferenceBranch = get(InfoReferenceBranch.class);
        this.infoIntegrityBranch = get(InfoIntegrityBranch.class);
    }

    // Plan \\

    // Every link to a whole file, or one entry of it, planned removed where it may be and replaced otherwise
    void begin(InfoDocumentInstance deletedDocument, String deletedEntryName, String deletedName) {

        end();

        this.document = deletedDocument;
        this.entryName = deletedEntryName;
        this.deleteName = deletedName;
        this.names = infoIntegrityBranch.collectDeletedNames(deletedDocument, deletedEntryName);

        infoIntegrityBranch.collectReferrerLinks(
                deletedDocument.getSchema().getSchemaName(), names, deletedDocument, deletedEntryName, links);

        for (int i = 0; i < links.size(); i++)
            planLink(links.get(i));
    }

    void end() {

        this.document = null;
        this.entryName = null;
        this.deleteName = null;
        this.names = null;
        links.clear();
        link2Replacements.clear();
        link2Removable.clear();
        link2Choice.clear();
    }

    private void planLink(InfoLinkStruct link) {

        ObjectArrayList<String> replacements = new ObjectArrayList<>();
        ArpgObjectStruct entryArpg = resolveEntry(link);
        InfoTargetStruct target = entryArpg != null ? resolve(entryArpg, link) : null;
        boolean removable = target != null && !infoManager.hasReplaceListener(link.getSourceSchemaName());

        if (target != null && isKeyLink(target, link)) {
            collectKeyReplacements(target, link, replacements);
        } else if (target != null) {
            collectValueReplacements(target, replacements);
            removable &= findElementPath(entryArpg, link) != null;
        }

        link2Replacements.add(replacements);
        link2Removable.add(removable);
        link2Choice.add(removable ? EditorSetting.INFO_DELETE_CHOICE_REMOVE : 0);
    }

    // Every name the field may take but those deleted
    private void collectValueReplacements(InfoTargetStruct target, ObjectArrayList<String> outReplacements) {

        choices.clear();
        infoChoiceBranch.collectChoices(target, choices);

        for (int i = 0; i < choices.size(); i++)
            if (!names.contains(choices.get(i)))
                outReplacements.add(choices.get(i));
    }

    // Every name the map's keys may take but those deleted and those the map already holds
    private void collectKeyReplacements(
            InfoTargetStruct target,
            InfoLinkStruct link,
            ObjectArrayList<String> outReplacements) {

        ArpgObjectStruct map = target.getContainer().getAsObject();

        choices.clear();
        infoReferenceBranch.collectNames(link.getTargetName(), choices);
        choices.sort(String.CASE_INSENSITIVE_ORDER);

        for (int i = 0; i < choices.size(); i++)
            if (!names.contains(choices.get(i)) && !map.has(choices.get(i)))
                outReplacements.add(choices.get(i));
    }

    // Choices \\

    // A link's choice moved a number of places along Remove (where it may be removed) and every replacement
    void step(int index, int steps) {

        boolean removable = link2Removable.getBoolean(index);
        int count = link2Replacements.get(index).size() + (removable ? 1 : 0);

        if (count == 0)
            return;

        int position = link2Choice.getInt(index) + (removable ? 1 : 0);
        int next = Math.floorMod(position + steps, count);

        link2Choice.set(index, removable ? next - 1 : next);
    }

    String getChoiceText(int index) {

        int choice = link2Choice.getInt(index);
        ObjectArrayList<String> replacements = link2Replacements.get(index);

        if (choice == EditorSetting.INFO_DELETE_CHOICE_REMOVE)
            return EditorSetting.INFO_DELETE_REMOVE;

        if (replacements.isEmpty())
            return EditorSetting.INFO_DELETE_NO_REPLACEMENT;

        String replacement = replacements.get(choice);

        return EditorSetting.INFO_DELETE_REPLACE + (replacement.isEmpty() ? EditorSetting.INFO_VALUE_NONE : replacement);
    }

    String describeLink(int index) {
        return infoIntegrityBranch.describeLink(links.get(index));
    }

    // Why the plan cannot be carried out, empty once it can
    String findProblem() {

        String requiredRefusal = infoIntegrityBranch.findRequiredRefusal(document.getSchema(), names);

        if (!requiredRefusal.isEmpty())
            return requiredRefusal;

        for (int i = 0; i < links.size(); i++)
            if (link2Choice.getInt(i) != EditorSetting.INFO_DELETE_CHOICE_REMOVE
                    && link2Replacements.get(i).isEmpty())
                return EditorSetting.INFO_DELETE_PROBLEM_NO_REPLACEMENT + describeLink(i);

        return EditorSetting.INFO_REFUSAL_NONE;
    }

    // Apply \\

    // Every link removed or replaced, every file reached saved, then the delete; false, with the reason, when refused
    boolean apply() {

        String problem = findProblem();

        if (!problem.isEmpty())
            return infoManager.refuse(problem);

        touched.clear();

        for (int i = links.size() - 1; i >= 0; i--)
            applyLink(i);

        if (!touched.isEmpty() && infoManager.writeDocuments(touched) < touched.size()) {
            end();
            return infoManager.refuse(infoManager.getRefusal());
        }

        InfoDocumentInstance deletedDocument = document;
        String deletedEntryName = entryName;
        String schemaName = deletedDocument.getSchema().getSchemaName();

        end();

        return deletedEntryName != null
                ? infoManager.deleteEntry(schemaName, deletedDocument.getDefinitionName(), deletedEntryName)
                : infoManager.deleteDocument(schemaName, deletedDocument.getDefinitionName());
    }

    private void applyLink(int index) {

        InfoLinkStruct link = links.get(index);
        ArpgObjectStruct entryArpg = resolveEntry(link);
        InfoTargetStruct target = entryArpg != null ? resolve(entryArpg, link) : null;

        if (target == null)
            return;

        int choice = link2Choice.getInt(index);
        String replacement = choice != EditorSetting.INFO_DELETE_CHOICE_REMOVE
                ? link2Replacements.get(index).get(choice)
                : null;

        if (isKeyLink(target, link))
            replaceKey(target, replacement);
        else if (replacement == null)
            resolve(entryArpg, link.getSourceSchemaName(), findElementPath(entryArpg, link)).remove();
        else
            replaceValue(target, replacement);

        if (replacement != null)
            infoManager.notifyReplaced(link, replacement);

        InfoDocumentInstance referrer = findReferrer(link);

        infoManager.commitEntry(referrer, link.getEntryName());

        if (!touched.contains(referrer))
            touched.add(referrer);
    }

    // A map's key renamed with its value kept, or removed when the map already holds the new one
    private void replaceKey(InfoTargetStruct target, String replacement) {

        ArpgObjectStruct map = target.getContainer().getAsObject();
        ArpgElementStruct value = map.remove(target.getKey());

        if (replacement != null && !map.has(replacement))
            map.add(replacement, value);
    }

    // A name written over, or dropped from a list that already holds the new one
    private void replaceValue(InfoTargetStruct target, String replacement) {

        if (target.isInArray() && holds(target.getContainer().getAsArray(), replacement)) {
            target.remove();
            return;
        }

        ArpgElementStruct value = infoEditBranch.parse(target, replacement);

        if (value != null)
            target.write(value);
    }

    private boolean holds(ArpgArrayStruct array, String text) {

        for (int i = 0; i < array.size(); i++)
            if (array.get(i).isValue() && array.get(i).getAsValue().isString()
                    && array.get(i).getAsString().equals(text))
                return true;

        return false;
    }

    // Utility \\

    private InfoDocumentInstance findReferrer(InfoLinkStruct link) {
        return infoManager.findDocument(infoManager.getSchema(link.getSourceSchemaName()), link.getDefinitionName());
    }

    private ArpgObjectStruct resolveEntry(InfoLinkStruct link) {

        InfoDocumentInstance referrer = findReferrer(link);

        if (referrer == null)
            return null;

        return referrer.getSchema().isArrayLayout() ? referrer.findEntry(link.getEntryName()) : referrer.getRoot();
    }

    private InfoTargetStruct resolve(ArpgObjectStruct entryArpg, InfoLinkStruct link) {
        return resolve(entryArpg, link.getSourceSchemaName(), link.getPath());
    }

    private InfoTargetStruct resolve(ArpgObjectStruct entryArpg, String schemaName, String path) {
        return infoEditBranch.resolve(entryArpg, infoManager.getSchema(schemaName).getRootField(), path);
    }

    // A link naming one of a map's keys rather than a value
    private boolean isKeyLink(InfoTargetStruct target, InfoLinkStruct link) {

        InfoFieldStruct containerField = target.getContainerField();

        return containerField != null && containerField.getType() == InfoFieldType.MAP
                && containerField.hasKeyReference() && link.getName().equals(target.getKey());
    }

    // The path of the list element the link stands in, the link's own or one holding it; null when it stands in none
    private String findElementPath(ArpgObjectStruct entryArpg, InfoLinkStruct link) {

        String path = link.getPath();

        while (!path.isEmpty()) {

            InfoTargetStruct target = resolve(entryArpg, link.getSourceSchemaName(), path);

            if (target != null && target.isInArray())
                return path;

            int cut = path.lastIndexOf(EditorSetting.INFO_PATH_SEPARATOR);

            if (cut == EngineSetting.INDEX_NOT_FOUND)
                return null;

            path = path.substring(0, cut);
        }

        return null;
    }

    // Accessible \\

    boolean isOpen() {
        return document != null;
    }

    int getLinkCount() {
        return links.size();
    }

    String getTitle() {
        return EditorSetting.INFO_DELETE_TITLE + deleteName;
    }
}

package editor.bootstrap.infopipeline.infomanager;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infodocument.InfoDocumentInstance;
import editor.bootstrap.infopipeline.infolink.InfoLinkStruct;
import editor.bootstrap.infopipeline.infoschema.InfoFieldStruct;
import editor.bootstrap.infopipeline.infotarget.InfoTargetStruct;
import editor.bootstrap.infopipeline.util.InfoFieldType;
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
    private InfoDocumentInstance infoDocumentInstance;
    private String entryName;
    private String deleteName;
    private ObjectOpenHashSet<String> names;
    private ObjectArrayList<InfoLinkStruct> links;
    private ObjectArrayList<ObjectArrayList<String>> link2Replacements;
    private BooleanArrayList link2Removable;
    private IntArrayList link2Choice;

    // Scratch
    private ObjectArrayList<String> choices;
    private ObjectArrayList<InfoDocumentInstance> touched;

    // Internal \\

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

    void begin(InfoDocumentInstance deletedInfoDocumentInstance, String deletedEntryName, String deletedName) {

        end();

        this.infoDocumentInstance = deletedInfoDocumentInstance;
        this.entryName = deletedEntryName;
        this.deleteName = deletedName;
        this.names = new ObjectOpenHashSet<>();

        ObjectArrayList<String> schemaNames = deletedInfoDocumentInstance.getSchema().getNamedInSchemaNames();

        for (int i = 0; i < schemaNames.size(); i++) {

            ObjectOpenHashSet<String> schemaDeletedNames = infoIntegrityBranch.collectDeletedNames(
                    deletedInfoDocumentInstance, deletedEntryName, schemaNames.get(i));

            infoIntegrityBranch.collectReferrerLinks(
                    schemaNames.get(i), schemaDeletedNames, deletedInfoDocumentInstance, deletedEntryName, links);
            names.addAll(schemaDeletedNames);
        }

        for (int i = 0; i < links.size(); i++)
            planLink(links.get(i));
    }

    void end() {

        this.infoDocumentInstance = null;
        this.entryName = null;
        this.deleteName = null;
        this.names = null;
        links.clear();
        link2Replacements.clear();
        link2Removable.clear();
        link2Choice.clear();
    }

    private void planLink(InfoLinkStruct infoLinkStruct) {

        ObjectArrayList<String> replacements = new ObjectArrayList<>();
        ArpgObjectStruct entryArpg = resolveEntry(infoLinkStruct);
        InfoTargetStruct infoTargetStruct = entryArpg != null ? resolve(entryArpg, infoLinkStruct) : null;
        boolean removable =
                infoTargetStruct != null && !infoManager.hasReplaceListener(infoLinkStruct.getSourceSchemaName());

        if (infoTargetStruct != null && isKeyLink(infoTargetStruct, infoLinkStruct)) {
            collectKeyReplacements(infoTargetStruct, infoLinkStruct, replacements);
        } else if (infoTargetStruct != null) {
            collectValueReplacements(infoTargetStruct, replacements);
            removable &= findElementPath(entryArpg, infoLinkStruct) != null;
        }

        link2Replacements.add(replacements);
        link2Removable.add(removable);
        link2Choice.add(removable ? InfoSetting.INFO_DELETE_CHOICE_REMOVE : 0);
    }

    private void collectValueReplacements(InfoTargetStruct infoTargetStruct, ObjectArrayList<String> outReplacements) {

        choices.clear();
        infoChoiceBranch.collectChoices(infoTargetStruct, choices);

        for (int i = 0; i < choices.size(); i++)
            if (!names.contains(choices.get(i)))
                outReplacements.add(choices.get(i));
    }

    private void collectKeyReplacements(
            InfoTargetStruct infoTargetStruct,
            InfoLinkStruct infoLinkStruct,
            ObjectArrayList<String> outReplacements) {

        ArpgObjectStruct map = infoTargetStruct.getContainer().getAsObject();

        choices.clear();
        infoReferenceBranch.collectNames(infoLinkStruct.getTargetName(), choices);
        choices.sort(String.CASE_INSENSITIVE_ORDER);

        for (int i = 0; i < choices.size(); i++)
            if (!names.contains(choices.get(i)) && !map.has(choices.get(i)))
                outReplacements.add(choices.get(i));
    }

    // Choices \\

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

        if (choice == InfoSetting.INFO_DELETE_CHOICE_REMOVE)
            return InfoSetting.INFO_DELETE_REMOVE;

        if (replacements.isEmpty())
            return InfoSetting.INFO_DELETE_NO_REPLACEMENT;

        String replacement = replacements.get(choice);

        return InfoSetting.INFO_DELETE_REPLACE + (replacement.isEmpty() ? InfoSetting.INFO_VALUE_NONE : replacement);
    }

    String describeLink(int index) {
        return infoIntegrityBranch.describeLink(links.get(index));
    }

    String findProblem() {

        String requiredRefusal = infoIntegrityBranch.findRequiredRefusal(infoDocumentInstance.getSchema(), names);

        if (!requiredRefusal.isEmpty())
            return requiredRefusal;

        for (int i = 0; i < links.size(); i++)
            if (link2Choice.getInt(i) != InfoSetting.INFO_DELETE_CHOICE_REMOVE
                    && link2Replacements.get(i).isEmpty())
                return InfoSetting.INFO_DELETE_PROBLEM_NO_REPLACEMENT + describeLink(i);

        return InfoSetting.INFO_REFUSAL_NONE;
    }

    // Apply \\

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

        InfoDocumentInstance deletedInfoDocumentInstance = infoDocumentInstance;
        String deletedEntryName = entryName;
        String schemaName = deletedInfoDocumentInstance.getSchema().getSchemaName();

        end();

        return deletedEntryName != null
                ? infoManager.deleteEntry(schemaName, deletedInfoDocumentInstance.getDefinitionName(), deletedEntryName)
                : infoManager.deleteDocument(schemaName, deletedInfoDocumentInstance.getDefinitionName());
    }

    private void applyLink(int index) {

        InfoLinkStruct infoLinkStruct = links.get(index);
        ArpgObjectStruct entryArpg = resolveEntry(infoLinkStruct);
        InfoTargetStruct infoTargetStruct = entryArpg != null ? resolve(entryArpg, infoLinkStruct) : null;

        if (infoTargetStruct == null)
            return;

        int choice = link2Choice.getInt(index);
        String replacement = choice != InfoSetting.INFO_DELETE_CHOICE_REMOVE
                ? link2Replacements.get(index).get(choice)
                : null;

        if (isKeyLink(infoTargetStruct, infoLinkStruct))
            replaceKey(infoTargetStruct, replacement);
        else if (replacement == null)
            resolve(entryArpg, infoLinkStruct.getSourceSchemaName(), findElementPath(entryArpg, infoLinkStruct))
                    .remove();
        else
            replaceValue(infoTargetStruct, replacement);

        if (replacement != null)
            infoManager.notifyReplaced(infoLinkStruct, replacement);

        InfoDocumentInstance referrerInfoDocumentInstance = findReferrer(infoLinkStruct);

        infoManager.commitEntry(referrerInfoDocumentInstance, infoLinkStruct.getEntryName());

        if (!touched.contains(referrerInfoDocumentInstance))
            touched.add(referrerInfoDocumentInstance);
    }

    private void replaceKey(InfoTargetStruct infoTargetStruct, String replacement) {

        ArpgObjectStruct map = infoTargetStruct.getContainer().getAsObject();
        ArpgElementStruct value = map.remove(infoTargetStruct.getKey());

        if (replacement != null && !map.has(replacement))
            map.add(replacement, value);
    }

    private void replaceValue(InfoTargetStruct infoTargetStruct, String replacement) {

        if (infoTargetStruct.isInArray() && holds(infoTargetStruct.getContainer().getAsArray(), replacement)) {
            infoTargetStruct.remove();
            return;
        }

        ArpgElementStruct value = infoEditBranch.parse(infoTargetStruct, replacement);

        if (value != null)
            infoTargetStruct.write(value);
    }

    private boolean holds(ArpgArrayStruct array, String text) {

        for (int i = 0; i < array.size(); i++)
            if (array.get(i).isValue() && array.get(i).getAsValue().isString()
                    && array.get(i).getAsString().equals(text))
                return true;

        return false;
    }

    // Utility \\

    private InfoDocumentInstance findReferrer(InfoLinkStruct infoLinkStruct) {
        return infoManager
                .findDocument(infoManager.getSchema(infoLinkStruct.getSourceSchemaName()),
                infoLinkStruct.getDefinitionName());
    }

    private ArpgObjectStruct resolveEntry(InfoLinkStruct infoLinkStruct) {

        InfoDocumentInstance referrerInfoDocumentInstance = findReferrer(infoLinkStruct);

        if (referrerInfoDocumentInstance == null)
            return null;

        return referrerInfoDocumentInstance.getSchema().isArrayLayout()
                ? referrerInfoDocumentInstance.findEntry(infoLinkStruct.getEntryName())
                : referrerInfoDocumentInstance.getRoot();
    }

    private InfoTargetStruct resolve(ArpgObjectStruct entryArpg, InfoLinkStruct infoLinkStruct) {
        return resolve(entryArpg, infoLinkStruct.getSourceSchemaName(), infoLinkStruct.getPath());
    }

    private InfoTargetStruct resolve(ArpgObjectStruct entryArpg, String schemaName, String path) {
        return infoEditBranch.resolve(entryArpg, infoManager.getSchema(schemaName).getRootField(), path);
    }

    private boolean isKeyLink(InfoTargetStruct infoTargetStruct, InfoLinkStruct infoLinkStruct) {

        InfoFieldStruct containerInfoFieldStruct = infoTargetStruct.getContainerField();

        return containerInfoFieldStruct != null && containerInfoFieldStruct.getType() == InfoFieldType.MAP
                && containerInfoFieldStruct.hasKeyReference()
                        && infoLinkStruct.getName().equals(infoTargetStruct.getKey());
    }

    private String findElementPath(ArpgObjectStruct entryArpg, InfoLinkStruct infoLinkStruct) {

        String path = infoLinkStruct.getPath();

        while (!path.isEmpty()) {

            InfoTargetStruct infoTargetStruct = resolve(entryArpg, infoLinkStruct.getSourceSchemaName(), path);

            if (infoTargetStruct != null && infoTargetStruct.isInArray())
                return path;

            int cut = path.lastIndexOf(InfoSetting.INFO_PATH_SEPARATOR);

            if (cut == EngineSetting.INDEX_NOT_FOUND)
                return null;

            path = path.substring(0, cut);
        }

        return null;
    }

    // Accessible \\

    boolean isOpen() {
        return infoDocumentInstance != null;
    }

    int getLinkCount() {
        return links.size();
    }

    String getTitle() {
        return InfoSetting.INFO_DELETE_TITLE + deleteName;
    }
}

package editor.bootstrap.infopipeline.infomanager;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infodocument.InfoDocumentInstance;
import editor.bootstrap.infopipeline.infoissue.InfoIssueStruct;
import editor.bootstrap.infopipeline.infolink.InfoLinkStruct;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import editor.bootstrap.infopipeline.util.InfoReferenceKind;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class InfoIntegrityBranch extends BranchPackage {

    /*
     * Keeps what lies on disk loadable by the game. A set of files may only
     * be written when none of them holds an error — a key the game ignores is
     * no error — every entry they name will
     * be on disk once they are written — saved already, or written with them
     * — and no name they take away is still named by a file that stays on
     * disk as it is. A file or entry may only be deleted when nothing names
     * it, as it stands in the editor or as it lies on disk, and a resource
     * file only when no content names it. The files being written are checked
     * afresh, against resource directories scanned again for the save, and a
     * dirty file's disk content is read back from its file, so neither a stale
     * check nor a change not yet saved ever hides a dependency. It also lists
     * every link to what a delete takes away, for the delete dialog to clear.
     */

    // Internal
    private InfoManager infoManager;
    private InfoLibraryBranch infoLibraryBranch;
    private InfoValidationBranch infoValidationBranch;
    private InfoReferenceBranch infoReferenceBranch;

    // Check
    private ObjectOpenHashSet<InfoDocumentInstance> saving;
    private Object2ObjectOpenHashMap<String, ObjectOpenHashSet<String>> schemaName2ProjectedNames;

    // Internal \\

    @Override
    protected void create() {

        // Check
        this.saving = new ObjectOpenHashSet<>();
        this.schemaName2ProjectedNames = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.infoLibraryBranch = get(InfoLibraryBranch.class);
        this.infoValidationBranch = get(InfoValidationBranch.class);
        this.infoReferenceBranch = get(InfoReferenceBranch.class);
    }

    // Save \\

    void beginSave(ObjectArrayList<InfoDocumentInstance> documents) {

        saving.clear();
        saving.addAll(documents);
        schemaName2ProjectedNames.clear();
    }

    void endSave() {

        saving.clear();
        schemaName2ProjectedNames.clear();
    }

    String findSaveRefusal(InfoDocumentInstance infoDocumentInstance) {

        ObjectArrayList<InfoIssueStruct> issues = infoManager.refreshIssues(infoDocumentInstance);

        if (infoDocumentInstance.hasErrors())
            return describeProblems(infoDocumentInstance, issues);

        String unsaved = findUnsavedName(infoDocumentInstance);

        if (!unsaved.isEmpty())
            return unsaved;

        return findTakenName(infoDocumentInstance);
    }

    private String findUnsavedName(InfoDocumentInstance infoDocumentInstance) {

        ObjectArrayList<InfoLinkStruct> links = collectLinks(infoDocumentInstance, infoDocumentInstance.getRoot());

        for (int i = 0; i < links.size(); i++) {

            InfoLinkStruct infoLinkStruct = links.get(i);

            if (infoLinkStruct.getKind() == InfoReferenceKind.SCHEMA
                    && !resolveProjectedNames(infoLinkStruct.getTargetName()).contains(infoLinkStruct.getName()))
                return InfoSetting.INFO_REFUSAL_PREFIX + infoDocumentInstance.getDefinitionName()
                        + InfoSetting.INFO_REFUSAL_NAMES + infoLinkStruct.getName()
                        + InfoSetting.INFO_REFUSAL_IN + infoReferenceBranch.getTabName(infoLinkStruct.getTargetName())
                        + InfoSetting.INFO_REFUSAL_NOT_SAVED;
        }

        return InfoSetting.INFO_REFUSAL_NONE;
    }

    private String findTakenName(InfoDocumentInstance infoDocumentInstance) {

        InfoSchemaHandle infoSchemaHandle = infoDocumentInstance.getSchema();
        ObjectOpenHashSet<String> taken = new ObjectOpenHashSet<>();

        infoReferenceBranch.addSavedNames(infoDocumentInstance, taken);
        taken.removeAll(resolveProjectedNames(infoSchemaHandle.getSchemaName()));

        if (taken.isEmpty())
            return InfoSetting.INFO_REFUSAL_NONE;

        InfoLinkStruct infoLinkStruct = findSavedReferrer(infoSchemaHandle.getSchemaName(), taken);

        return infoLinkStruct != null
                ? InfoSetting.INFO_REFUSAL_PREFIX + infoDocumentInstance.getDefinitionName()
                        + InfoSetting.INFO_REFUSAL_TAKES + infoLinkStruct.getName()
                        + InfoSetting.INFO_REFUSAL_STILL_NAMED + describeLink(infoLinkStruct)
                : InfoSetting.INFO_REFUSAL_NONE;
    }

    private InfoLinkStruct findSavedReferrer(String schemaName, ObjectOpenHashSet<String> names) {

        ObjectArrayList<InfoSchemaHandle> referrers = infoManager.getReferrerSchemas(schemaName);

        for (int i = 0; i < referrers.size(); i++) {

            ObjectArrayList<InfoDocumentInstance> documents = infoManager.getDocuments(referrers.get(i));

            for (int j = 0; j < documents.size(); j++) {

                InfoDocumentInstance referrerInfoDocumentInstance = documents.get(j);

                if (saving.contains(referrerInfoDocumentInstance) || !referrerInfoDocumentInstance.isOnDisk())
                    continue;

                InfoLinkStruct infoLinkStruct = findLink(
                        collectLinks(referrerInfoDocumentInstance, resolveSavedRoot(referrerInfoDocumentInstance)),
                        schemaName, names, null);

                if (infoLinkStruct != null)
                    return infoLinkStruct;
            }
        }

        return null;
    }

    private ObjectOpenHashSet<String> resolveProjectedNames(String schemaName) {

        ObjectOpenHashSet<String> names = schemaName2ProjectedNames.get(schemaName);

        if (names != null)
            return names;

        names = new ObjectOpenHashSet<>();

        ObjectArrayList<InfoDocumentInstance> documents = infoManager.getDocuments(infoManager.getSchema(schemaName));

        for (int i = 0; i < documents.size(); i++) {

            InfoDocumentInstance infoDocumentInstance = documents.get(i);

            if (saving.contains(infoDocumentInstance))
                infoReferenceBranch.addLiveNames(infoDocumentInstance, names);
            else
                infoReferenceBranch.addSavedNames(infoDocumentInstance, names);
        }

        schemaName2ProjectedNames.put(schemaName, names);

        return names;
    }

    // Delete \\

    String findDeleteRefusal(InfoDocumentInstance infoDocumentInstance, String entryName) {

        InfoSchemaHandle infoSchemaHandle = infoDocumentInstance.getSchema();
        ObjectOpenHashSet<String> names = collectDeletedNames(infoDocumentInstance, entryName);
        String requiredRefusal = findRequiredRefusal(infoSchemaHandle, names);

        if (!requiredRefusal.isEmpty())
            return requiredRefusal;

        InfoLinkStruct infoLinkStruct =
                findAnyReferrer(infoSchemaHandle.getSchemaName(), names, infoDocumentInstance, entryName);

        return infoLinkStruct != null
                ? InfoSetting.INFO_REFUSAL_DELETE_PREFIX + infoLinkStruct.getName()
                        + InfoSetting.INFO_REFUSAL_STILL_NAMED + describeLink(infoLinkStruct)
                : InfoSetting.INFO_REFUSAL_NONE;
    }

    ObjectOpenHashSet<String> collectDeletedNames(InfoDocumentInstance infoDocumentInstance, String entryName) {

        ObjectOpenHashSet<String> names = new ObjectOpenHashSet<>();

        if (entryName != null) {
            names.add(infoReferenceBranch.toReferenceName(
                    infoDocumentInstance.getSchema(), infoDocumentInstance.getDefinitionName(), entryName));
        } else {
            infoReferenceBranch.addLiveNames(infoDocumentInstance, names);
            infoReferenceBranch.addSavedNames(infoDocumentInstance, names);
        }

        return names;
    }

    String findRequiredRefusal(InfoSchemaHandle infoSchemaHandle, ObjectOpenHashSet<String> names) {

        String requiredName = findLastRequiredName(infoSchemaHandle, names);

        return requiredName != null
                ? InfoSetting.INFO_REFUSAL_DELETE_PREFIX + requiredName + InfoSetting.INFO_REFUSAL_REQUIRED
                : InfoSetting.INFO_REFUSAL_NONE;
    }

    private String findLastRequiredName(InfoSchemaHandle infoSchemaHandle, ObjectOpenHashSet<String> names) {

        ObjectArrayList<String> requiredNames = infoSchemaHandle.getRequiredNames();

        for (int i = 0; i < requiredNames.size(); i++)
            if (names.contains(requiredNames.get(i))
                    && infoReferenceBranch.countName(infoSchemaHandle.getSchemaName(), requiredNames.get(i)) <= 1)
                return requiredNames.get(i);

        return null;
    }

    void collectReferrerLinks(
            String schemaName,
            ObjectOpenHashSet<String> names,
            InfoDocumentInstance deletedInfoDocumentInstance,
            String deletedEntryName,
            ObjectArrayList<InfoLinkStruct> outLinks) {

        ObjectArrayList<InfoSchemaHandle> referrers = infoManager.getReferrerSchemas(schemaName);

        for (int i = 0; i < referrers.size(); i++) {

            ObjectArrayList<InfoDocumentInstance> documents = infoManager.getDocuments(referrers.get(i));

            for (int j = 0; j < documents.size(); j++) {

                InfoDocumentInstance referrerInfoDocumentInstance = documents.get(j);

                if (referrerInfoDocumentInstance == deletedInfoDocumentInstance && deletedEntryName == null)
                    continue;

                String skippedEntryName =
                        referrerInfoDocumentInstance == deletedInfoDocumentInstance ? deletedEntryName : null;
                ObjectArrayList<InfoLinkStruct> links =
                        collectLinks(referrerInfoDocumentInstance, referrerInfoDocumentInstance.getRoot());

                for (int k = 0; k < links.size(); k++)
                    if (isLinkTo(links.get(k), schemaName, names, skippedEntryName))
                        outLinks.add(links.get(k));
            }
        }
    }

    private InfoLinkStruct findAnyReferrer(
            String schemaName,
            ObjectOpenHashSet<String> names,
            InfoDocumentInstance deletedInfoDocumentInstance,
            String deletedEntryName) {

        ObjectArrayList<InfoSchemaHandle> referrers = infoManager.getReferrerSchemas(schemaName);

        for (int i = 0; i < referrers.size(); i++) {

            ObjectArrayList<InfoDocumentInstance> documents = infoManager.getDocuments(referrers.get(i));

            for (int j = 0; j < documents.size(); j++) {

                InfoDocumentInstance referrerInfoDocumentInstance = documents.get(j);

                if (referrerInfoDocumentInstance == deletedInfoDocumentInstance && deletedEntryName == null)
                    continue;

                String skippedEntryName =
                        referrerInfoDocumentInstance == deletedInfoDocumentInstance ? deletedEntryName : null;
                InfoLinkStruct infoLinkStruct = findLink(
                        collectLinks(referrerInfoDocumentInstance, referrerInfoDocumentInstance.getRoot()), schemaName,
                        names, skippedEntryName);

                if (infoLinkStruct == null && referrerInfoDocumentInstance.isOnDisk()
                        && referrerInfoDocumentInstance.isDirty())
                    infoLinkStruct = findLink(
                            collectLinks(referrerInfoDocumentInstance, resolveSavedRoot(referrerInfoDocumentInstance)),
                            schemaName, names, skippedEntryName);

                if (infoLinkStruct != null)
                    return infoLinkStruct;
            }
        }

        return null;
    }

    // Resources \\

    boolean isResourceNamed(String directory, String name) {

        ObjectArrayList<InfoSchemaHandle> referrers = infoManager.getResourceReferrerSchemas(directory);
        ObjectOpenHashSet<String> names = new ObjectOpenHashSet<>();

        names.add(name);

        for (int i = 0; i < referrers.size(); i++) {

            ObjectArrayList<InfoDocumentInstance> documents = infoManager.getDocuments(referrers.get(i));

            for (int j = 0; j < documents.size(); j++) {

                InfoDocumentInstance referrerInfoDocumentInstance = documents.get(j);

                if (findLink(collectLinks(referrerInfoDocumentInstance, referrerInfoDocumentInstance.getRoot()),
                        directory, names, null) != null)
                    return true;

                if (referrerInfoDocumentInstance.isOnDisk() && referrerInfoDocumentInstance.isDirty()
                        && findLink(collectLinks(referrerInfoDocumentInstance,
                                resolveSavedRoot(referrerInfoDocumentInstance)), directory, names, null) != null)
                    return true;
            }
        }

        return false;
    }

    // Links \\

    private ObjectArrayList<InfoLinkStruct> collectLinks(
            InfoDocumentInstance infoDocumentInstance,
            ArpgObjectStruct root) {
        return root != null
                ? infoValidationBranch
                        .collectLinks(infoDocumentInstance.getSchema(), infoDocumentInstance.getDefinitionName(), root)
                : new ObjectArrayList<>();
    }

    private InfoLinkStruct findLink(
            ObjectArrayList<InfoLinkStruct> links,
            String targetName,
            ObjectOpenHashSet<String> names,
            String skippedEntryName) {

        for (int i = 0; i < links.size(); i++)
            if (isLinkTo(links.get(i), targetName, names, skippedEntryName))
                return links.get(i);

        return null;
    }

    private boolean isLinkTo(
            InfoLinkStruct infoLinkStruct,
            String targetName,
            ObjectOpenHashSet<String> names,
            String skippedEntryName) {
        return infoLinkStruct.getTargetName().equals(targetName) && names.contains(infoLinkStruct.getName())
                && (skippedEntryName == null || !skippedEntryName.equals(infoLinkStruct.getEntryName()));
    }

    private ArpgObjectStruct resolveSavedRoot(InfoDocumentInstance infoDocumentInstance) {
        return infoDocumentInstance.isDirty()
                ? infoLibraryBranch.load(infoDocumentInstance.getSchema(), infoDocumentInstance.getDefinitionName())
                : infoDocumentInstance.getRoot();
    }

    // Text \\

    private String describeProblems(
            InfoDocumentInstance infoDocumentInstance,
            ObjectArrayList<InfoIssueStruct> issues) {

        InfoIssueStruct firstInfoIssueStruct = null;

        for (int i = 0; i < issues.size() && firstInfoIssueStruct == null; i++)
            if (issues.get(i).isError())
                firstInfoIssueStruct = issues.get(i);

        int errors = infoDocumentInstance.getErrorCount();

        return InfoSetting.INFO_REFUSAL_PREFIX + infoDocumentInstance.getDefinitionName()
                + InfoSetting.INFO_REFUSAL_HAS + errors
                + (errors == 1 ? InfoSetting.INFO_STATUS_PROBLEM : InfoSetting.INFO_STATUS_PROBLEMS)
                + infoManager.describeIssue(firstInfoIssueStruct);
    }

    String describeLink(InfoLinkStruct infoLinkStruct) {

        String location = infoLinkStruct.getDefinitionName().equals(infoLinkStruct.getEntryName())
                ? infoLinkStruct.getDefinitionName()
                : infoLinkStruct.getDefinitionName() + InfoSetting.INFO_TITLE_SEPARATOR + infoLinkStruct.getEntryName();

        return infoReferenceBranch.getTabName(infoLinkStruct.getSourceSchemaName()) + InfoSetting.INFO_TITLE_SEPARATOR
                + location + InfoSetting.INFO_REFUSAL_AT + infoManager.toDisplayPath(infoLinkStruct.getPath());
    }
}

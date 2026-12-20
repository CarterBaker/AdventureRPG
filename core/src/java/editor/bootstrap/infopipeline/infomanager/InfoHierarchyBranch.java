package editor.bootstrap.infopipeline.infomanager;

import application.bootstrap.menupipeline.hierarchy.HierarchyNodeStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infodocument.InfoDocumentInstance;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class InfoHierarchyBranch extends BranchPackage {

    /*
     * Builds one schema's hierarchy tab: every file under the folders it sits
     * in, marked while it holds unsaved edits, and in an array layout every
     * named entry beneath its file. Node keys name the folder, file, or entry
     * so a click can be routed back to InfoManager. A file holding an error is
     * marked, with every folder above it, and so is each entry holding one.
     */

    // Internal
    private InfoManager infoManager;

    // Internal \\

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
    }

    // Nodes \\

    void buildNodes(InfoSchemaHandle infoSchemaHandle, ObjectArrayList<HierarchyNodeStruct> roots) {

        ObjectArrayList<InfoDocumentInstance> documents = infoManager.getDocuments(infoSchemaHandle);
        Object2ObjectOpenHashMap<String, HierarchyNodeStruct> folderName2FolderNode = new Object2ObjectOpenHashMap<>();

        for (int i = 0; i < documents.size(); i++) {

            InfoDocumentInstance infoDocumentInstance = documents.get(i);
            HierarchyNodeStruct fileHierarchyNodeStruct = createFileNode(infoDocumentInstance);
            HierarchyNodeStruct folderHierarchyNodeStruct = resolveFolderNode(
                    infoSchemaHandle, infoDocumentInstance.getFolderName(), roots, folderName2FolderNode);

            if (folderHierarchyNodeStruct != null)
                folderHierarchyNodeStruct.addChild(fileHierarchyNodeStruct);
            else
                roots.add(fileHierarchyNodeStruct);

            if (infoSchemaHandle.isArrayLayout())
                addEntryNodes(fileHierarchyNodeStruct, infoDocumentInstance);

            if (infoManager.hasErrors(infoDocumentInstance))
                markProblem(fileHierarchyNodeStruct, infoDocumentInstance.getFolderName(), folderName2FolderNode);
        }
    }

    private void markProblem(
            HierarchyNodeStruct fileHierarchyNodeStruct,
            String folderName,
            Object2ObjectOpenHashMap<String, HierarchyNodeStruct> folderName2FolderNode) {

        fileHierarchyNodeStruct.markProblem();

        while (!folderName.isEmpty()) {

            folderName2FolderNode.get(folderName).markProblem();

            int separator = folderName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);

            folderName = separator != EngineSetting.INDEX_NOT_FOUND ? folderName.substring(0, separator) : "";
        }
    }

    private HierarchyNodeStruct resolveFolderNode(
            InfoSchemaHandle infoSchemaHandle,
            String folderName,
            ObjectArrayList<HierarchyNodeStruct> roots,
            Object2ObjectOpenHashMap<String, HierarchyNodeStruct> folderName2FolderNode) {

        if (folderName.isEmpty())
            return null;

        HierarchyNodeStruct folderHierarchyNodeStruct = folderName2FolderNode.get(folderName);

        if (folderHierarchyNodeStruct != null)
            return folderHierarchyNodeStruct;

        int separator = folderName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);
        String parentName = separator != EngineSetting.INDEX_NOT_FOUND ? folderName.substring(0, separator) : "";
        String label = separator != EngineSetting.INDEX_NOT_FOUND ? folderName.substring(separator + 1) : folderName;
        HierarchyNodeStruct parentHierarchyNodeStruct =
                resolveFolderNode(infoSchemaHandle, parentName, roots, folderName2FolderNode);

        folderHierarchyNodeStruct = new HierarchyNodeStruct(
                InfoSetting.HIERARCHY_FOLDER_KEY_PREFIX + folderName,
                label,
                infoManager.isFolderSelected(infoSchemaHandle, folderName));

        if (parentHierarchyNodeStruct != null)
            parentHierarchyNodeStruct.addChild(folderHierarchyNodeStruct);
        else
            roots.add(folderHierarchyNodeStruct);

        folderName2FolderNode.put(folderName, folderHierarchyNodeStruct);

        return folderHierarchyNodeStruct;
    }

    private HierarchyNodeStruct createFileNode(InfoDocumentInstance infoDocumentInstance) {

        String label = infoDocumentInstance.isDirty()
                ? infoDocumentInstance.getFileName() + InfoSetting.INFO_DIRTY_MARKER
                : infoDocumentInstance.getFileName();

        return new HierarchyNodeStruct(
                InfoSetting.HIERARCHY_FILE_KEY_PREFIX + infoDocumentInstance.getDefinitionName(),
                label,
                infoManager.isFileSelected(infoDocumentInstance));
    }

    private void addEntryNodes(HierarchyNodeStruct fileHierarchyNodeStruct, InfoDocumentInstance infoDocumentInstance) {

        ObjectArrayList<String> entryNames = infoDocumentInstance.getEntryNames();

        for (int i = 0; i < entryNames.size(); i++) {

            HierarchyNodeStruct entryHierarchyNodeStruct = new HierarchyNodeStruct(
                    InfoSetting.HIERARCHY_ENTRY_KEY_PREFIX + infoDocumentInstance.getDefinitionName()
                            + InfoSetting.HIERARCHY_KEY_SEPARATOR + entryNames.get(i),
                    entryNames.get(i),
                    infoManager.isEntrySelected(infoDocumentInstance, entryNames.get(i)));

            if (infoManager.hasEntryErrors(infoDocumentInstance, entryNames.get(i)))
                entryHierarchyNodeStruct.markProblem();

            fileHierarchyNodeStruct.addChild(entryHierarchyNodeStruct);
        }
    }
}

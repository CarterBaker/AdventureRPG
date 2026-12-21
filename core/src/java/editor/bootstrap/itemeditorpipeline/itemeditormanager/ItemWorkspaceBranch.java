package editor.bootstrap.itemeditorpipeline.itemeditormanager;

import java.io.File;

import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;

class ItemWorkspaceBranch extends BranchPackage {

    /*
     * The items of the workspace, as a modelling tool keeps its project
     * files apart from the engine that imports them: each a sub-voxel mesh
     * file in the workspace's Items folder, written exactly as the game's
     * item meshes are. Import brings one into the game: its mesh written
     * among the game's item meshes under its own name, and an item naming it
     * made in the definition file asked for, unless content already names
     * that mesh, which then simply takes the new shape. The workspace file
     * stays to be worked and imported again.
     */

    // Internal
    private SubVoxelManager subVoxelManager;
    private MeshManager meshManager;
    private InfoManager infoManager;

    // Directory
    private File itemRoot;
    private File meshRoot;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.itemRoot = WorkspaceUtility.resolveFolder(internal.path, ItemEditorSetting.ITEM_WORKSPACE_DIRECTORY);
        this.meshRoot = new File(EngineSetting.MESH_PATH);
    }

    @Override
    protected void get() {

        this.subVoxelManager = get(SubVoxelManager.class);
        this.meshManager = get(MeshManager.class);
        this.infoManager = get(InfoManager.class);
    }

    // Files \\

    File getFolder() {
        return itemRoot;
    }

    String toItemName(File file) {
        return WorkspaceUtility.toName(itemRoot, file);
    }

    boolean isNameAvailable(String itemName) {
        return FileUtility.isValidFileName(itemName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !resolveFile(itemName).exists();
    }

    private File resolveFile(String itemName) {
        return ArpgUtility.resolveFile(itemRoot, itemName);
    }

    // Read \\

    SubVoxelModelStruct read(String itemName) {

        ArpgObjectStruct meshArpg = ArpgUtility.tryLoadObject(resolveFile(itemName));

        if (meshArpg == null)
            return null;

        SubVoxelModelStruct subVoxelModelStruct = subVoxelManager.resolveModel(meshArpg);

        return subVoxelModelStruct != null && subVoxelModelStruct.getPartCount() > 0 ? subVoxelModelStruct : null;
    }

    // Save \\

    boolean write(String itemName, SubVoxelModelStruct subVoxelModelStruct) {

        File file = resolveFile(itemName);

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, subVoxelManager.toMeshArpg(subVoxelModelStruct));
    }

    // Delete \\

    boolean delete(String itemName) {

        File file = resolveFile(itemName);

        return !file.isFile() || file.delete();
    }

    // Import \\

    String toMeshName(String itemName) {
        return ItemEditorSetting.ITEM_EDITOR_MESH_DIRECTORY + InfoSetting.INFO_FOLDER_SEPARATOR
                + FileUtility.getFileName(itemName);
    }

    boolean isImportDefinition(String itemName, String definitionName) {

        if (infoManager.isResourceNamed(EngineSetting.MESH_PATH, toMeshName(itemName)))
            return true;

        return (infoManager.hasDocument(InfoSetting.INFO_SCHEMA_ITEMS, definitionName)
                || FileUtility.isValidFileName(definitionName, EditorSetting.NAME_INPUT_MAX_LENGTH))
                && !infoManager.hasEntry(
                        InfoSetting.INFO_SCHEMA_ITEMS, definitionName, FileUtility.getFileName(itemName));
    }

    String importItem(String itemName, SubVoxelModelStruct subVoxelModelStruct, String definitionName) {

        String meshName = toMeshName(itemName);
        File meshFile = ArpgUtility.resolveFile(meshRoot, meshName);
        boolean named = infoManager.isResourceNamed(EngineSetting.MESH_PATH, meshName);

        meshFile.getParentFile().mkdirs();

        if (!ArpgUtility.tryWriteObject(meshFile, subVoxelManager.toMeshArpg(subVoxelModelStruct)))
            return ItemEditorSetting.ITEM_EDITOR_MESSAGE_NOT_WRITTEN + meshName;

        meshManager.addMeshFile(meshName, meshFile);
        infoManager.notifyResourcesChanged();

        if (named)
            return null;

        infoManager.createEntry(
                InfoSetting.INFO_SCHEMA_ITEMS,
                definitionName,
                FileUtility.getFileName(itemName),
                itemArpg -> itemArpg.addProperty(InfoSetting.INFO_ITEM_MESH_FIELD, meshName));

        return infoManager.saveDocument(InfoSetting.INFO_SCHEMA_ITEMS, definitionName)
                ? null
                : infoManager.getRefusal();
    }
}

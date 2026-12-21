package editor.bootstrap.itemeditorpipeline.itemeditormanager;

import java.io.File;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import editor.bootstrap.itemeditorpipeline.itemdocument.ItemDocumentInstance;
import editor.bootstrap.itemeditorpipeline.itementry.ItemEntryStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ItemLibraryBranch extends BranchPackage {

    /*
     * Reads and writes item meshes on disk. A mesh opens as sub-voxels,
     * converting an authored quad mesh on the way, and saves back to the same
     * mesh file. The item definitions that name those meshes belong to
     * InfoManager, never to this branch.
     */

    // Internal
    private SubVoxelManager subVoxelManager;

    // Directory
    private File meshRoot;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.meshRoot = new File(EngineSetting.MESH_PATH);
    }

    @Override
    protected void get() {
        this.subVoxelManager = get(SubVoxelManager.class);
    }

    // Load \\

    SubVoxelModelStruct loadModel(ItemEntryStruct itemEntryStruct) {

        SubVoxelModelStruct subVoxelModelStruct = subVoxelManager.resolveModel(loadMeshArpg(itemEntryStruct));

        if (subVoxelModelStruct == null)
            return throwException(
                    "Item '" + itemEntryStruct.getItemName() + "' uses mesh '" + itemEntryStruct.getMeshName()
                            + "', which holds no sub-voxels.");

        if (subVoxelModelStruct.getPartCount() == 0)
            throwException("Item '" + itemEntryStruct.getItemName() + "' declares no parts in mesh '"
                    + itemEntryStruct.getMeshName() + "'.");

        return subVoxelModelStruct;
    }

    private ArpgObjectStruct loadMeshArpg(ItemEntryStruct itemEntryStruct) {

        File meshFile = getMeshFile(itemEntryStruct.getMeshName());

        if (!meshFile.isFile())
            throwException(
                    "Item '" + itemEntryStruct.getItemName() + "' has no mesh file: " + meshFile.getAbsolutePath());

        return ArpgUtility.loadObject(meshFile);
    }

    // Save \\

    void save(ItemDocumentInstance itemDocumentInstance) {
        ArpgUtility.writeObject(
                getMeshFile(itemDocumentInstance.getEntry().getMeshName()),
                subVoxelManager.toMeshArpg(itemDocumentInstance.getModel()));
    }

    // Delete \\

    void deleteMesh(String meshName) {

        File meshFile = getMeshFile(meshName);

        if (meshFile.isFile() && !meshFile.delete())
            throwException("Failed to delete mesh file: " + meshFile.getAbsolutePath());
    }

    // Utility \\

    private File getMeshFile(String meshName) {
        return ArpgUtility.resolveFile(meshRoot, meshName);
    }

    // Accessible \\

    boolean hasMesh(String meshName) {
        return getMeshFile(meshName).isFile();
    }
}

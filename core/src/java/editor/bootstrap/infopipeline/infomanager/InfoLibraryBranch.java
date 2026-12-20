package editor.bootstrap.infopipeline.infomanager;

import java.io.File;

import editor.bootstrap.infopipeline.infodocument.InfoDocumentInstance;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class InfoLibraryBranch extends BranchPackage {

    /*
     * Reads and writes info content on disk. A schema's files are every ARPG
     * file under its directory, named by their path relative to it — the same
     * names the game loads them under. A file that is not an ARPG object is
     * reported and left out rather than opened.
     */

    // Load \\

    ArpgObjectStruct load(InfoSchemaHandle infoSchemaHandle, String definitionName) {

        File file = getFile(infoSchemaHandle, definitionName);
        ArpgObjectStruct root = ArpgUtility.tryLoadObject(file);

        if (root == null)
            errorLog("Info schema '" + infoSchemaHandle.getSchemaName()
                    + "' skipped a file that is not an ARPG object: "
                    + file.getAbsolutePath());

        return root;
    }

    // Scan \\

    ObjectArrayList<String> scanDefinitionNames(InfoSchemaHandle infoSchemaHandle) {

        File root = new File(infoSchemaHandle.getDirectory());
        ObjectArrayList<String> definitionNames = new ObjectArrayList<>();

        if (!root.isDirectory())
            return definitionNames;

        ObjectArrayList<File> files = FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS);

        for (int i = 0; i < files.size(); i++)
            definitionNames.add(FileUtility.getPathWithFileNameWithoutExtension(root, files.get(i)));

        definitionNames.sort(String.CASE_INSENSITIVE_ORDER);

        return definitionNames;
    }

    // Save \\

    void save(InfoDocumentInstance infoDocumentInstance) {
        ArpgUtility.writeObject(
                getFile(infoDocumentInstance.getSchema(), infoDocumentInstance.getDefinitionName()),
                infoDocumentInstance.getRoot());
    }

    // Delete \\

    void delete(InfoDocumentInstance infoDocumentInstance) {

        File file = getFile(infoDocumentInstance.getSchema(), infoDocumentInstance.getDefinitionName());

        if (file.isFile() && !file.delete())
            throwException("Failed to delete info file: " + file.getAbsolutePath());
    }

    // Utility \\

    boolean exists(InfoSchemaHandle infoSchemaHandle, String definitionName) {
        return getFile(infoSchemaHandle, definitionName).exists();
    }

    File getFile(InfoSchemaHandle infoSchemaHandle, String definitionName) {
        return ArpgUtility.resolveFile(new File(infoSchemaHandle.getDirectory()), definitionName);
    }
}

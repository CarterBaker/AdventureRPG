package editor.bootstrap.materialspipeline.materialsmanager;

import java.io.File;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.materialspipeline.materials.MaterialDocumentInstance;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;

class MaterialDocumentBranch extends BranchPackage {

    /*
     * The materials of the workspace, as a texturing tool keeps its
     * materials apart from the engine that imports their maps: each one file
     * in the workspace's Materials folder naming the texture it is made from,
     * the texture or the image any of its maps is taken from instead, each
     * keyed by the map's alias, and its parameters by key. An image inside
     * the workspace is kept by its path below it, so the workspace moves
     * whole; one outside it by its full path. A key the file leaves out keeps
     * its default, so a material written before a parameter existed still
     * opens.
     */

    // Directory
    private File workspaceRoot;
    private File materialRoot;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.workspaceRoot = WorkspaceUtility.resolveRoot(internal.path);
        this.materialRoot =
                WorkspaceUtility.resolveFolder(internal.path, MaterialsSetting.MATERIALS_WORKSPACE_DIRECTORY);
    }

    // Load \\

    MaterialDocumentInstance read(String materialName) {

        ArpgObjectStruct materialArpg = ArpgUtility.tryLoadObject(resolveFile(materialName));

        if (materialArpg == null)
            return null;

        try {
            return toDocument(materialName, materialArpg);
        } catch (InternalException e) {
            return null;
        }
    }

    private MaterialDocumentInstance toDocument(String materialName, ArpgObjectStruct materialArpg) {

        MaterialDocumentInstance materialDocumentInstance = create(MaterialDocumentInstance.class);

        materialDocumentInstance.constructor(
                materialName,
                materialArpg.get(MaterialsSetting.MATERIALS_FIELD_BASE).getAsString());

        ArpgObjectStruct mapsArpg = materialArpg.has(MaterialsSetting.MATERIALS_FIELD_MAPS)
                ? materialArpg.getAsObject(MaterialsSetting.MATERIALS_FIELD_MAPS)
                : new ArpgObjectStruct();
        ArpgObjectStruct imagesArpg = materialArpg.has(MaterialsSetting.MATERIALS_FIELD_IMAGES)
                ? materialArpg.getAsObject(MaterialsSetting.MATERIALS_FIELD_IMAGES)
                : new ArpgObjectStruct();
        ArpgObjectStruct parametersArpg = materialArpg.has(MaterialsSetting.MATERIALS_FIELD_PARAMETERS)
                ? materialArpg.getAsObject(MaterialsSetting.MATERIALS_FIELD_PARAMETERS)
                : new ArpgObjectStruct();

        for (int m = 0; m < CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES.length; m++) {

            String alias = CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES[m];

            if (imagesArpg.has(alias))
                materialDocumentInstance.setMapImage(m, imagesArpg.get(alias).getAsString());
            else
                materialDocumentInstance.setMapTexture(m, ArpgUtility.getString(mapsArpg, alias, ""));
        }

        for (int p = 0; p < MaterialsSetting.MATERIALS_PARAMETER_KEYS.length; p++)
            materialDocumentInstance.setParameter(p, ArpgUtility.getFloat(
                    parametersArpg,
                    MaterialsSetting.MATERIALS_PARAMETER_KEYS[p],
                    MaterialsSetting.MATERIALS_PARAMETER_DEFAULT[p]));

        materialDocumentInstance.markSaved();

        return materialDocumentInstance;
    }

    // Files \\

    File getFolder() {
        return materialRoot;
    }

    String toMaterialName(File file) {
        return WorkspaceUtility.toName(materialRoot, file);
    }

    boolean isNameAvailable(String materialName) {
        return FileUtility.isValidFileName(materialName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !resolveFile(materialName).exists();
    }

    private File resolveFile(String materialName) {
        return ArpgUtility.resolveFile(materialRoot, materialName);
    }

    // Images \\

    String toImagePath(File imageFile) {

        String rootPath = workspaceRoot.getAbsoluteFile().toPath().normalize().toString();
        String filePath = imageFile.getAbsoluteFile().toPath().normalize().toString();

        return filePath.startsWith(rootPath + File.separator)
                ? FileUtility.getPathWithFileNameWithExtension(workspaceRoot, imageFile)
                : filePath;
    }

    File resolveImageFile(String imagePath) {

        File file = new File(imagePath);

        return file.isAbsolute() ? file : new File(workspaceRoot, imagePath);
    }

    File getImageFolder() {
        return WorkspaceUtility.resolveFolder(internal.path, ImageEditorSetting.IMAGE_EXPORT_DIRECTORY);
    }

    // Save \\

    boolean write(MaterialDocumentInstance materialDocumentInstance) {

        File file = resolveFile(materialDocumentInstance.getMaterialName());

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, toArpg(materialDocumentInstance));
    }

    private ArpgObjectStruct toArpg(MaterialDocumentInstance materialDocumentInstance) {

        ArpgObjectStruct materialArpg = new ArpgObjectStruct();
        ArpgObjectStruct mapsArpg = new ArpgObjectStruct();
        ArpgObjectStruct imagesArpg = new ArpgObjectStruct();
        ArpgObjectStruct parametersArpg = new ArpgObjectStruct();

        for (int m = 0; m < CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES.length; m++) {

            String alias = CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES[m];

            if (materialDocumentInstance.hasMapImage(m))
                imagesArpg.addProperty(alias, materialDocumentInstance.getMapImage(m));
            else if (!materialDocumentInstance.getMapTexture(m).isEmpty())
                mapsArpg.addProperty(alias, materialDocumentInstance.getMapTexture(m));
        }

        for (int p = 0; p < MaterialsSetting.MATERIALS_PARAMETER_KEYS.length; p++)
            parametersArpg
                    .addProperty(MaterialsSetting.MATERIALS_PARAMETER_KEYS[p],
                            materialDocumentInstance.getParameter(p));

        materialArpg.addProperty(MaterialsSetting.MATERIALS_FIELD_BASE, materialDocumentInstance.getBaseTexture());
        materialArpg.add(MaterialsSetting.MATERIALS_FIELD_MAPS, mapsArpg);
        materialArpg.add(MaterialsSetting.MATERIALS_FIELD_IMAGES, imagesArpg);
        materialArpg.add(MaterialsSetting.MATERIALS_FIELD_PARAMETERS, parametersArpg);

        return materialArpg;
    }

    // Delete \\

    boolean delete(String materialName) {

        File file = resolveFile(materialName);

        return !file.isFile() || file.delete();
    }
}

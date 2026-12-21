package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import application.bootstrap.geometrypipeline.mesh.MeshZone;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.gltf.GltfImportStruct;
import editor.bootstrap.charactereditorpipeline.util.GltfExportUtility;
import editor.bootstrap.charactereditorpipeline.util.GltfImportUtility;
import editor.bootstrap.charactereditorpipeline.util.GltfReadUtility;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.root.UtilityPackage.InternalException;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterModelBranch extends BranchPackage {

    /*
     * Import and Export for the mesh being edited (see
     * .claude/docs/GLTF.md). Export writes the open mesh, its rig and its
     * morphs as a .glb in the workspace's Models folder beside the saves.
     * Import reads a .glb from that folder in steps the File menu's dialogs
     * walk: the file is inspected, bones the rig lacks are added only when
     * the user says so, a model with no skin is given the bone it hangs
     * from, and every material that names no texture and zone of its own is
     * given them by the user; then the model replaces the open mesh as one
     * edit, undone like any other and written by Save. The game never reads
     * a .glb, and nothing imported is an AI asset.
     */

    // Internal
    private MeshManager meshManager;
    private TextureManager textureManager;
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHistoryBranch characterHistoryBranch;

    // Directory
    private File modelRoot;

    // Import
    private GltfImportStruct modelGltfImportStruct;
    private String modelName;
    private String[] textures;
    private MeshZone[] zones;
    private String hangBone;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.modelRoot = WorkspaceUtility.resolveFolder(internal.path, CharacterEditorSetting.MODEL_USER_DIRECTORY);
    }

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.textureManager = get(TextureManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
    }

    // Export \\

    public void exportModel() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();

        if (characterMeshDocumentInstance == null) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.MODEL_MESSAGE_NO_MESH);
            return;
        }

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int[] normals = new int[riggedMeshStruct.getFaceCount() * RenderSetting.QUAD_VERTEX_COUNT];
        String name = new File(characterMeshDocumentInstance.getMeshName()).getName();
        File file = resolveModelFile(name);

        meshManager.packRiggedNormals(riggedMeshStruct, normals);

        try {
            modelRoot.mkdirs();
            Files.write(
                    file.toPath(),
                    GltfExportUtility.export(riggedMeshStruct, riggedMeshStruct.getRigHandle(), name, normals));
            characterEditorManager.setStatusMessage(
                    CharacterEditorSetting.MODEL_MESSAGE_EXPORTED + file.getAbsolutePath());
        } catch (IOException e) {
            characterEditorManager.setStatusMessage(
                    CharacterEditorSetting.MODEL_MESSAGE_EXPORT_FAILED + file.getAbsolutePath());
        }
    }

    // Files \\

    private File resolveModelFile(String name) {

        String extension = EngineSetting.EXTENSION_SEPARATOR + CharacterEditorSetting.GLTF_FILE_EXTENSION;

        return new File(modelRoot, name.toLowerCase().endsWith(extension) ? name : name + extension);
    }

    // Import \\

    public void beginImport(File file) {

        this.modelGltfImportStruct = null;
        this.hangBone = null;
        this.modelName = file.getName();

        if (characterEditorManager.getActiveMeshDocument() == null) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.MODEL_MESSAGE_NO_MESH);
            return;
        }

        try {
            this.modelGltfImportStruct = GltfImportUtility.inspect(
                    GltfReadUtility.read(Files.readAllBytes(file.toPath())));
        } catch (IOException | InternalException e) {
            refuse(e);
            return;
        }

        this.textures = new String[modelGltfImportStruct.getMaterialCount()];
        this.zones = new MeshZone[modelGltfImportStruct.getMaterialCount()];

        for (int m = 0; m < textures.length; m++) {
            textures[m] =
                    isTexture(modelGltfImportStruct.getMaterialTexture(m))
                            ? modelGltfImportStruct.getMaterialTexture(m)
                            : null;
            zones[m] = findZone(modelGltfImportStruct.getMaterialZone(m));
        }
    }

    public boolean isImporting() {
        return modelGltfImportStruct != null;
    }

    private RigHandle getRigHandle() {
        return characterEditorManager.getActiveMeshDocument().getMesh().getRigHandle();
    }

    private void refuse(Exception failure) {

        this.modelGltfImportStruct = null;
        characterEditorManager.setStatusMessage(CharacterEditorSetting.MODEL_MESSAGE_REFUSED + failure.getMessage());
    }

    // Bones \\

    public boolean hasMissingBones() {
        return !GltfImportUtility.findMissingBones(modelGltfImportStruct, getRigHandle()).isEmpty();
    }

    public String describeMissingBones() {
        return String.join(", ", GltfImportUtility.findMissingBones(modelGltfImportStruct, getRigHandle()));
    }

    public void addMissingBones() {

        ObjectArrayList<String> names = GltfImportUtility.findMissingBones(modelGltfImportStruct, getRigHandle());
        ObjectArrayList<String> parents = new ObjectArrayList<>(names.size());
        float[] points = new float[names.size() * EngineSetting.AXIS_COUNT];

        for (int i = 0; i < names.size(); i++) {
            parents.add(modelGltfImportStruct.getJointParent(names.get(i)));
            System.arraycopy(
                    modelGltfImportStruct.getJointPoints(), modelGltfImportStruct.getJointPointOffset(names.get(i)),
                    points, i * EngineSetting.AXIS_COUNT, EngineSetting.AXIS_COUNT);
        }

        this.modelGltfImportStruct = null;
        characterEditorManager.addRigBones(names, parents, points);
        characterEditorManager.setStatusMessage(names.size() + CharacterEditorSetting.MODEL_MESSAGE_BONES_ADDED);
    }

    public boolean needsHangBone() {
        return !modelGltfImportStruct.isSkinned() && hangBone == null;
    }

    public boolean isBone(String boneName) {
        return getRigHandle().hasBone(boneName);
    }

    public void setHangBone(String boneName) {
        this.hangBone = boneName;
    }

    // Materials \\

    public boolean needsTexture() {
        return findOpenMaterial() != EngineSetting.INDEX_NOT_FOUND && textures[findOpenMaterial()] == null;
    }

    public boolean needsZone() {
        return findOpenMaterial() != EngineSetting.INDEX_NOT_FOUND;
    }

    public String getOpenMaterialName() {

        String name = modelGltfImportStruct.getMaterialName(findOpenMaterial());

        return name.isEmpty() ? CharacterEditorSetting.MODEL_UNNAMED_MATERIAL : name;
    }

    public boolean isTexture(String textureName) {
        return textureName != null && !textureName.isBlank() && textureManager.hasTexture(textureName);
    }

    public void setTexture(String textureName) {
        textures[findOpenMaterial()] = textureName;
    }

    public boolean isZone(String zoneName) {
        return findZone(zoneName) != null;
    }

    public void setZone(String zoneName) {
        zones[findOpenMaterial()] = findZone(zoneName);
    }

    private int findOpenMaterial() {

        for (int m = 0; m < textures.length; m++)
            if (modelGltfImportStruct.isMaterialUsed(m) && (textures[m] == null || zones[m] == null))
                return m;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private MeshZone findZone(String zoneName) {

        for (MeshZone zone : MeshZone.VALUES)
            if (zone.name().equalsIgnoreCase(zoneName))
                return zone;

        return null;
    }

    // Finish \\

    public void finishImport() {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = characterEditorManager.getActiveMeshDocument();
        RiggedMeshStruct riggedMeshStruct;

        try {
            riggedMeshStruct =
                    GltfImportUtility.build(modelGltfImportStruct, getRigHandle(), textures, zones, hangBone);
        } catch (InternalException e) {
            refuse(e);
            return;
        }

        this.modelGltfImportStruct = null;
        characterHistoryBranch.begin(characterMeshDocumentInstance);
        characterMeshDocumentInstance.getMesh().set(riggedMeshStruct);

        if (characterMeshBranch.finishEdit(characterMeshDocumentInstance))
            characterEditorManager.setStatusMessage(
                    CharacterEditorSetting.MODEL_MESSAGE_IMPORTED + riggedMeshStruct.getFaceCount()
                            + CharacterEditorSetting.MODEL_MESSAGE_IMPORTED_QUADS + modelName);
    }
}

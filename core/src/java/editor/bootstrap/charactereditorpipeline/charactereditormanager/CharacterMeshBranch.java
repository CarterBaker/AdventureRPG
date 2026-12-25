package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.io.File;

import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterMeshBranch extends BranchPackage {

    /*
     * Opens, saves and reverts the rigged mesh files a character wears — its
     * body and the mesh of each default feature — and rebuilds the registered
     * mesh in place after every change, so every view drawing it, this
     * editor's, the animation editors' and a running game's, shows the edit
     * at once. A mesh opens once and stays open with its edits and history
     * until saved or reverted. An edit is finished here: refused when it
     * would leave the mesh empty or past the vertex limit, committed to the
     * history otherwise. The preview leaves out every face standing on a
     * hidden vertex; the file always keeps them. When a rig's bones change,
     * every open mesh on it follows them by name, its history with it, except
     * the history of a mesh whose joined part is being undone or redone with
     * the rig, held out while that happens; a step waiting to be redone that
     * names a bone the rig no longer holds cannot be redone, and the steps
     * waiting are dropped. A workspace model's mesh is opened and written in
     * its own file there, made known here by name.
     */

    // Internal
    private MeshManager meshManager;
    private TextureManager textureManager;
    private CharacterEditorManager characterEditorManager;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterWeightBranch characterWeightBranch;

    // Directory
    private File meshRoot;

    // Palette
    private Object2ObjectOpenHashMap<String, CharacterMeshDocumentInstance> meshName2MeshDocument;
    private Object2ObjectOpenHashMap<String, File> meshName2File;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<String>> arrayName2TextureNames;

    // History
    private CharacterMeshDocumentInstance heldCharacterMeshDocumentInstance;

    // Preview
    private RiggedMeshStruct shownRiggedMeshStruct;
    private BooleanArrayList hiddenFaces;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.meshRoot = new File(EngineSetting.MESH_PATH);

        // Palette
        this.meshName2MeshDocument = new Object2ObjectOpenHashMap<>();
        this.meshName2File = new Object2ObjectOpenHashMap<>();
        this.arrayName2TextureNames = new Object2ObjectOpenHashMap<>();

        // Preview
        this.hiddenFaces = new BooleanArrayList();
    }

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.textureManager = get(TextureManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterWeightBranch = get(CharacterWeightBranch.class);
    }

    // Parts \\

    void collectPartKeys(CharacterDocumentInstance characterDocumentInstance, ObjectArrayList<String> partKeys) {

        if (!characterDocumentInstance.hasPreview())
            return;

        RaceData raceData = characterDocumentInstance.getPreviewData();

        partKeys.add(CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY);

        if (!raceData.hasAppearance())
            return;

        short genderID = characterEditorManager.getPreviewGenderID();

        for (FeatureSlot featureSlot : FeatureSlot.VALUES)
            if (raceData.getAppearanceData().getStartingFeature(genderID, featureSlot) != null)
                partKeys.add(ArpgUtility.toEnumName(featureSlot));
    }

    MeshHandle resolvePartMesh(CharacterDocumentInstance characterDocumentInstance, String partKey) {

        if (!characterDocumentInstance.hasPreview())
            return null;

        RaceData raceData = characterDocumentInstance.getPreviewData();
        short genderID = characterEditorManager.getPreviewGenderID();

        if (partKey.equals(CharacterEditorSetting.CHARACTER_EDITOR_PART_BODY))
            return raceData.getGender(genderID).getMeshHandle();

        FeatureSlot featureSlot = CharacterViewUtility.toEnumOrDefault(partKey, FeatureSlot.class, null);

        if (featureSlot == null || !raceData.hasAppearance())
            return null;

        FeatureHandle featureHandle = raceData.getAppearanceData().getStartingFeature(genderID, featureSlot);

        return featureHandle != null ? featureHandle.getMeshHandle() : null;
    }

    // Documents \\

    CharacterMeshDocumentInstance open(MeshHandle meshHandle) {

        if (meshHandle == null || !meshHandle.hasRig())
            return null;

        CharacterMeshDocumentInstance characterMeshDocumentInstance =
                meshName2MeshDocument.get(meshHandle.getMeshName());

        if (characterMeshDocumentInstance != null)
            return characterMeshDocumentInstance;

        File meshFile = getMeshFile(meshHandle.getMeshName());
        ArpgObjectStruct meshArpg = meshFile.isFile() ? ArpgUtility.tryLoadObject(meshFile) : null;

        if (meshArpg == null || !meshManager.isRiggedMesh(meshArpg))
            return null;

        characterMeshDocumentInstance = create(CharacterMeshDocumentInstance.class);
        characterMeshDocumentInstance.constructor(
                meshHandle, meshArpg, meshManager.parseRiggedMesh(meshArpg, meshFile.getName()));
        meshName2MeshDocument.put(meshHandle.getMeshName(), characterMeshDocumentInstance);

        return characterMeshDocumentInstance;
    }

    boolean save(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterMeshDocumentInstance.isEditingShape()) {
            riggedMeshStruct = new RiggedMeshStruct(riggedMeshStruct);
            CharacterMeshUtility.bakeShapeKey(
                    riggedMeshStruct, characterMeshDocumentInstance.getEditShape(),
                    characterMeshDocumentInstance.getShapeBase());
        }

        ArpgObjectStruct meshArpg =
                meshManager.toRiggedMeshArpg(riggedMeshStruct, characterMeshDocumentInstance.getSourceArpg());

        if (!ArpgUtility.tryWriteObject(getMeshFile(characterMeshDocumentInstance.getMeshName()), meshArpg))
            return false;

        characterMeshDocumentInstance.markSaved(meshArpg);

        return true;
    }

    boolean revert(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        File meshFile = getMeshFile(characterMeshDocumentInstance.getMeshName());
        ArpgObjectStruct meshArpg = meshFile.isFile() ? ArpgUtility.tryLoadObject(meshFile) : null;

        if (meshArpg == null)
            return false;

        RiggedMeshStruct riggedMeshStruct = meshManager.parseRiggedMesh(meshArpg, meshFile.getName());

        characterMeshDocumentInstance.replace(meshArpg, riggedMeshStruct);
        characterHistoryBranch.clear(characterMeshDocumentInstance);
        upload(characterMeshDocumentInstance);

        return true;
    }

    // Shape Keys \\

    void editShape(CharacterMeshDocumentInstance characterMeshDocumentInstance, int morphIndex) {

        if (characterMeshDocumentInstance.getEditShape() == morphIndex)
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (characterMeshDocumentInstance.isEditingShape())
            CharacterMeshUtility.bakeShapeKey(
                    riggedMeshStruct, characterMeshDocumentInstance.getEditShape(),
                    characterMeshDocumentInstance.getShapeBase());

        if (morphIndex != EngineSetting.INDEX_NOT_FOUND)
            CharacterMeshUtility.liftShapeKey(
                    riggedMeshStruct, morphIndex, characterMeshDocumentInstance.getShapeBase());

        characterMeshDocumentInstance.setEditShape(morphIndex);
        characterHistoryBranch.clear(characterMeshDocumentInstance);
        upload(characterMeshDocumentInstance);
        characterEditorManager.notifyChanged();
    }

    void addShape(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int number = riggedMeshStruct.getMorphCount() + 1;

        while (riggedMeshStruct.getMorphIndex(CharacterEditorSetting.CHARACTER_EDITOR_SHAPE_NAME_PREFIX + number)
                != EngineSetting.INDEX_NOT_FOUND)
            number++;

        int morphIndex =
                riggedMeshStruct.resolveMorph(CharacterEditorSetting.CHARACTER_EDITOR_SHAPE_NAME_PREFIX + number);

        characterMeshDocumentInstance.markEdited();
        editShape(characterMeshDocumentInstance, morphIndex);
    }

    void endShapeEdits() {
        for (CharacterMeshDocumentInstance characterMeshDocumentInstance : meshName2MeshDocument.values())
            editShape(characterMeshDocumentInstance, EngineSetting.INDEX_NOT_FOUND);
    }

    // Edits \\

    boolean finishEdit(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (riggedMeshStruct.isEmpty())
            return refuseEdit(
                    characterMeshDocumentInstance, CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_MESH_EMPTY);

        if (!meshManager.fitsRiggedMeshLimit(riggedMeshStruct))
            return refuseEdit(
                    characterMeshDocumentInstance, CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_MESH_LIMIT);

        riggedMeshStruct.settleTriangles();
        characterMeshDocumentInstance.syncSelection();
        characterMeshDocumentInstance.markEdited();
        characterHistoryBranch.commit(characterMeshDocumentInstance);
        upload(characterMeshDocumentInstance);
        characterEditorManager.notifyChanged();

        return true;
    }

    private boolean refuseEdit(CharacterMeshDocumentInstance characterMeshDocumentInstance, String message) {

        characterHistoryBranch.cancel(characterMeshDocumentInstance);
        upload(characterMeshDocumentInstance);
        characterEditorManager.setStatusMessage(message);

        return false;
    }

    void preview(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        characterMeshDocumentInstance.markEdited();
        upload(characterMeshDocumentInstance);
    }

    void upload(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (characterMeshDocumentInstance.getMesh().isEmpty())
            return;

        if (!characterMeshDocumentInstance.hasHidden()) {
            meshManager.updateRiggedMesh(
                    characterMeshDocumentInstance.getMeshHandle(), characterMeshDocumentInstance.getMesh());
            return;
        }

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (shownRiggedMeshStruct == null || shownRiggedMeshStruct.getRigHandle() != riggedMeshStruct.getRigHandle())
            this.shownRiggedMeshStruct = new RiggedMeshStruct(riggedMeshStruct);
        else
            shownRiggedMeshStruct.set(riggedMeshStruct);

        hiddenFaces.clear();
        hiddenFaces.size(riggedMeshStruct.getFaceCount());

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            hiddenFaces.set(f, characterMeshDocumentInstance.isFaceHidden(f));

        shownRiggedMeshStruct.removeFaces(hiddenFaces);
        meshManager.updateRiggedMesh(characterMeshDocumentInstance.getMeshHandle(), shownRiggedMeshStruct);
    }

    // Textures \\

    ObjectArrayList<String> getTextureNames(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (riggedMeshStruct.getTextureCount() == 0)
            return new ObjectArrayList<>();

        String arrayName =
                textureManager.getTextureHandleFromTextureName(riggedMeshStruct.getTextureName(0)).getArrayName();
        ObjectArrayList<String> textureNames = arrayName2TextureNames.get(arrayName);

        if (textureNames == null) {
            textureNames = textureManager.getTextureNamesInArray(arrayName);
            arrayName2TextureNames.put(arrayName, textureNames);
        }

        return textureNames;
    }

    // Bones \\

    void relayBones(RigHandle rigHandle, int[] remap) {
        for (CharacterMeshDocumentInstance characterMeshDocumentInstance : meshName2MeshDocument.values()) {

            if (characterMeshDocumentInstance.getMesh().getRigHandle() != rigHandle)
                continue;

            characterWeightBranch.remapBones(characterMeshDocumentInstance.getMesh(), remap);

            if (characterMeshDocumentInstance != heldCharacterMeshDocumentInstance)
                relayHistory(characterMeshDocumentInstance, remap);

            upload(characterMeshDocumentInstance);
        }
    }

    private void relayHistory(CharacterMeshDocumentInstance characterMeshDocumentInstance, int[] remap) {

        for (int i = 0; i < characterMeshDocumentInstance.getUndoSteps().size(); i++)
            characterWeightBranch.remapBones(characterMeshDocumentInstance.getUndoSteps().get(i).getMesh(), remap);

        for (int i = 0; i < characterMeshDocumentInstance.getRedoSteps().size(); i++)
            if (!characterWeightBranch.fitsBones(
                    characterMeshDocumentInstance.getRedoSteps().get(i).getMesh(), remap.length)) {
                characterMeshDocumentInstance.getRedoSteps().clear();
                return;
            }

        for (int i = 0; i < characterMeshDocumentInstance.getRedoSteps().size(); i++)
            characterWeightBranch.remapBones(characterMeshDocumentInstance.getRedoSteps().get(i).getMesh(), remap);
    }

    void holdHistory(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        this.heldCharacterMeshDocumentInstance = characterMeshDocumentInstance;
    }

    void releaseHistory() {
        this.heldCharacterMeshDocumentInstance = null;
    }

    // Utility \\

    private File getMeshFile(String meshName) {

        File file = meshName2File.get(meshName);

        return file != null ? file : ArpgUtility.resolveFile(meshRoot, meshName);
    }

    void addMeshFile(String meshName, File file) {
        meshName2File.put(meshName, file);
    }

    // Accessible \\

    boolean hasMeshFile(String meshName) {
        return getMeshFile(meshName).isFile();
    }

    boolean isDirty(String meshName) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = meshName2MeshDocument.get(meshName);

        return characterMeshDocumentInstance != null && characterMeshDocumentInstance.isDirty();
    }

    void collectDirtyDocuments(ObjectArrayList<CharacterMeshDocumentInstance> documents) {
        for (CharacterMeshDocumentInstance characterMeshDocumentInstance : meshName2MeshDocument.values())
            if (characterMeshDocumentInstance.isDirty())
                documents.add(characterMeshDocumentInstance);
    }
}

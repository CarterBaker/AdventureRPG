package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import java.io.File;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterModelBranch;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import engine.root.BranchPackage;
import engine.util.io.FileUtility;

public class CharacterEditorBranch extends BranchPackage {

    /*
     * Menu event handlers for the Character Editor's keys and panels, and its
     * File and Edit menu actions. Every
     * action works on the shared active character. A copy is named through
     * the name dialog, deleting a character asks for its name to be typed
     * back as confirmation, and a number's or a name's value opens in the
     * text dialog. Undo and redo step the history of what the mode edits,
     * the rig in Rig mode and the mesh being edited otherwise. Panel rows
     * hand back the key of the value they show.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private NameDialogBranch nameDialogBranch;
    private CharacterModelBranch characterModelBranch;

    // Internal \\

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
        this.characterModelBranch = get(CharacterModelBranch.class);
    }

    // Layers \\

    public void editPaintLayers(LayerEdit edit, WindowInstance windowInstance) {

        if (edit != LayerEdit.RENAME) {
            characterEditorManager.editPaintLayers(edit);
            return;
        }

        if (!characterEditorManager.canRenamePaintLayer())
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_RENAME_LAYER,
                characterEditorManager.getPaintLayerName(),
                layerName -> !layerName.isBlank(),
                characterEditorManager::renamePaintLayer);
    }

    // Characters \\

    public void copyCharacter(WindowInstance windowInstance) {

        if (!characterEditorManager.hasActiveDocument())
            return;

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_COPY_PREFIX + characterEditorManager.getActiveLocalName()
                        + EditorMenuSetting.DIALOG_TITLE_COPY_SUFFIX,
                characterEditorManager::isTemplateNameAvailable,
                characterEditorManager::copyActiveTemplate);
    }

    public void saveCharacter() {
        characterEditorManager.saveActiveTemplate();
    }

    public void revertCharacter() {
        characterEditorManager.revertActiveTemplate();
    }

    public void deleteCharacter(WindowInstance windowInstance) {

        if (!characterEditorManager.hasActiveDocument())
            return;

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_DELETE_PREFIX + characterEditorManager.getActiveLocalName()
                        + EditorMenuSetting.DIALOG_TITLE_DELETE_SUFFIX,
                characterEditorManager::isActiveTemplateName,
                confirmedName -> characterEditorManager.deleteActiveTemplate());
    }

    // History \\

    public void undo() {
        characterEditorManager.undo();
    }

    public void redo() {
        characterEditorManager.redo();
    }

    // Models \\

    public void exportModel() {
        characterModelBranch.exportModel();
    }

    public void newModel(WindowInstance windowInstance) {
        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.CHARACTER_MODEL_DIALOG_NEW,
                characterEditorManager::isModelNameAvailable,
                modelName -> nameDialogBranch.openText(
                        windowInstance,
                        EditorMenuSetting.CHARACTER_MODEL_DIALOG_RIG,
                        EditorMenuSetting.CHARACTER_MODEL_DEFAULT_RIG,
                        characterEditorManager::isModelRig,
                        rigName -> characterEditorManager.newModel(modelName, rigName)));
    }

    public void openModel(WindowInstance windowInstance) {

        File file = WorkspaceUtility.chooseFile(
                EditorMenuSetting.CHARACTER_MODEL_DIALOG_OPEN,
                characterEditorManager.getModelFolder(),
                EditorMenuSetting.WORKSPACE_MODEL_PATTERNS,
                EditorMenuSetting.WORKSPACE_MODEL_DESCRIPTION);

        if (file == null)
            return;

        if (!FileUtility.hasExtension(file, CharacterEditorSetting.GLTF_FILE_EXTENSION)) {
            characterEditorManager.openModelFile(file);
            return;
        }

        characterModelBranch.beginImport(file);
        continueImport(windowInstance);
    }

    public void importModel(WindowInstance windowInstance) {

        if (!characterEditorManager.canImportModel())
            return;

        if (characterEditorManager.isItemModel()) {
            nameDialogBranch.openText(
                    windowInstance,
                    EditorMenuSetting.CHARACTER_MODEL_DIALOG_ITEM,
                    characterEditorManager.getImportItemName(),
                    characterEditorManager::isImportItem,
                    characterEditorManager::importItemModel);
            return;
        }

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.CHARACTER_MODEL_DIALOG_RACE,
                characterEditorManager.getActiveModelStem(),
                name -> characterEditorManager.isImportWorn(name) || characterEditorManager.isImportRace(name),
                name -> {
                    if (characterEditorManager.isImportWorn(name))
                        importWornModel(windowInstance, name);
                    else
                        importRaceModel(windowInstance, name);
                });
    }

    private void importRaceModel(WindowInstance windowInstance, String raceName) {
        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.CHARACTER_MODEL_DIALOG_GENDER,
                "",
                characterEditorManager::isImportGender,
                genderName -> nameDialogBranch.openText(
                        windowInstance,
                        EditorMenuSetting.CHARACTER_MODEL_DIALOG_ENTITY,
                        "",
                        characterEditorManager::isImportEntity,
                        entityName -> characterEditorManager.importModel(
                                raceName,
                                genderName,
                                entityName)));
    }

    private void importWornModel(WindowInstance windowInstance, String itemName) {
        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.CHARACTER_MODEL_DIALOG_WORN_GENDER,
                "",
                characterEditorManager::isImportWornGender,
                genderName -> nameDialogBranch.openText(
                        windowInstance,
                        EditorMenuSetting.CHARACTER_MODEL_DIALOG_WORN_SIDE,
                        "",
                        characterEditorManager::isImportWornSide,
                        sideName -> characterEditorManager.importWornModel(itemName, genderName, sideName)));
    }

    private void continueImport(WindowInstance windowInstance) {

        if (!characterModelBranch.isImporting())
            return;

        if (characterModelBranch.hasMissingBones()) {
            nameDialogBranch.openText(
                    windowInstance,
                    EditorMenuSetting.MODEL_DIALOG_ADD_BONES_PREFIX + characterModelBranch.describeMissingBones()
                            + EditorMenuSetting.MODEL_DIALOG_ADD_BONES_SUFFIX,
                    "",
                    EditorMenuSetting.MODEL_CONFIRM_ADD_BONES::equalsIgnoreCase,
                    confirmed -> characterModelBranch.addMissingBones());
            return;
        }

        if (characterModelBranch.needsHangBone()) {
            nameDialogBranch.openText(
                    windowInstance,
                    EditorMenuSetting.MODEL_DIALOG_HANG_BONE,
                    "",
                    characterModelBranch::isBone,
                    boneName -> {
                        characterModelBranch.setHangBone(boneName);
                        continueImport(windowInstance);
                    });
            return;
        }

        if (characterModelBranch.needsTexture()) {
            nameDialogBranch.openText(
                    windowInstance,
                    EditorMenuSetting.MODEL_DIALOG_TEXTURE_PREFIX + characterModelBranch.getOpenMaterialName(),
                    "",
                    characterModelBranch::isTexture,
                    textureName -> {
                        characterModelBranch.setTexture(textureName);
                        continueImport(windowInstance);
                    });
            return;
        }

        if (characterModelBranch.needsZone()) {
            nameDialogBranch.openText(
                    windowInstance,
                    EditorMenuSetting.MODEL_DIALOG_ZONE_PREFIX + characterModelBranch.getOpenMaterialName(),
                    "",
                    characterModelBranch::isZone,
                    zoneName -> {
                        characterModelBranch.setZone(zoneName);
                        continueImport(windowInstance);
                    });
            return;
        }

        characterModelBranch.finishImport();
    }

    // Hair \\

    public void newHair(WindowInstance windowInstance) {
        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.CHARACTER_HAIR_DIALOG_NEW,
                characterEditorManager::isHairNameAvailable,
                hairName -> nameDialogBranch.openText(
                        windowInstance,
                        EditorMenuSetting.CHARACTER_HAIR_DIALOG_RIG,
                        EditorMenuSetting.CHARACTER_MODEL_DEFAULT_RIG,
                        characterEditorManager::isModelRig,
                        rigName -> characterEditorManager.newHair(hairName, rigName)));
    }

    public void openHair() {

        File file = WorkspaceUtility.chooseFile(
                EditorMenuSetting.CHARACTER_HAIR_DIALOG_OPEN,
                characterEditorManager.getHairFolder(),
                EditorMenuSetting.WORKSPACE_FILE_PATTERNS,
                EditorMenuSetting.WORKSPACE_FILE_DESCRIPTION);

        if (file != null)
            characterEditorManager.openHairFile(file);
    }

    public void saveHair() {
        characterEditorManager.saveHair();
    }

    public void revertHair() {
        characterEditorManager.revertHair();
    }

    public void undoHair() {
        characterEditorManager.undoHair();
    }

    public void redoHair() {
        characterEditorManager.redoHair();
    }

    public void exportHair() {
        characterEditorManager.exportHair();
    }

    public void importHair(WindowInstance windowInstance) {

        File file = WorkspaceUtility.chooseFile(
                EditorMenuSetting.CHARACTER_HAIR_DIALOG_IMPORT,
                characterEditorManager.getHairExportFolder(),
                EditorMenuSetting.WORKSPACE_FILE_PATTERNS,
                EditorMenuSetting.WORKSPACE_FILE_DESCRIPTION);

        if (file == null)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.CHARACTER_HAIR_DIALOG_FEATURE,
                characterEditorManager.getHairFeatureDefault(),
                characterEditorManager::isHairFeatureName,
                featureName -> nameDialogBranch.openText(
                        windowInstance,
                        EditorMenuSetting.CHARACTER_HAIR_DIALOG_SPRINGS,
                        EditorMenuSetting.CHARACTER_HAIR_ANSWER_YES,
                        this::isAnswer,
                        answer -> characterEditorManager.importHair(
                                file,
                                featureName,
                                answer.equalsIgnoreCase(EditorMenuSetting.CHARACTER_HAIR_ANSWER_YES))));
    }

    private boolean isAnswer(String text) {
        return text.equalsIgnoreCase(EditorMenuSetting.CHARACTER_HAIR_ANSWER_YES)
                || text.equalsIgnoreCase(EditorMenuSetting.CHARACTER_HAIR_ANSWER_NO);
    }

    // Rows \\

    public void selectRow(String key) {
        characterEditorManager.select(key);
    }

    public void toggleRowEye(String key) {
        characterEditorManager.toggleRowEye(key);
    }

    public void decreaseRow(String key) {
        characterEditorManager.step(key, -1);
    }

    public void increaseRow(String key) {
        characterEditorManager.step(key, 1);
    }

    public void editRow(String key, WindowInstance windowInstance) {
        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_EDIT_VALUE,
                characterEditorManager.getValueText(key),
                text -> characterEditorManager.isValueValid(key, text),
                text -> characterEditorManager.setValue(key, text));
    }

    public void previousRow(String key) {
        characterEditorManager.cycle(key, -1);
    }

    public void nextRow(String key) {
        characterEditorManager.cycle(key, 1);
    }

    public void actRow(String key) {
        characterEditorManager.act(key);
    }
}

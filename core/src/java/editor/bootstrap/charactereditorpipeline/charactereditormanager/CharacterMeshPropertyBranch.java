package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorShape;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorTransform;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterMeshPropertyBranch extends BranchPackage {

    /*
     * The one place every value of the Mesh and Weights panels is read,
     * stepped, typed, cycled or acted on, by the key its row carries, for
     * CharacterPropertyBranch to hand those keys to. Selection numbers move,
     * size or turn the selection itself; tool numbers and choices live on
     * the manager; actions run the selection, sculpt, weight and history
     * branches on the active part's mesh. Nothing here acts while a
     * transform is held in the viewport.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterSculptBranch characterSculptBranch;
    private CharacterSymmetryBranch characterSymmetryBranch;
    private CharacterWeightBranch characterWeightBranch;
    private CharacterEdgeBranch characterEdgeBranch;
    private CharacterBridgeBranch characterBridgeBranch;
    private CharacterMaskBranch characterMaskBranch;
    private CharacterStampBranch characterStampBranch;

    // Scratch
    private Vector3 centerScratch;
    private Vector3 minScratch;
    private Vector3 maxScratch;
    private Vector3 normalScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.centerScratch = new Vector3();
        this.minScratch = new Vector3();
        this.maxScratch = new Vector3();
        this.normalScratch = new Vector3();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
        this.characterSculptBranch = get(CharacterSculptBranch.class);
        this.characterSymmetryBranch = get(CharacterSymmetryBranch.class);
        this.characterWeightBranch = get(CharacterWeightBranch.class);
        this.characterEdgeBranch = get(CharacterEdgeBranch.class);
        this.characterBridgeBranch = get(CharacterBridgeBranch.class);
        this.characterMaskBranch = get(CharacterMaskBranch.class);
        this.characterStampBranch = get(CharacterStampBranch.class);
    }

    // Keys \\

    boolean handles(String keyName) {
        return isNumberKey(keyName) || isChoiceKey(keyName) || isActionKey(keyName)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_PART)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_NAME);
    }

    private boolean isNumberKey(String keyName) {
        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_CENTER,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SIZE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_ROTATE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_RADIUS,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SNAP,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_SIZE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_TARGET -> true;
            default -> false;
        };
    }

    private boolean isChoiceKey(String keyName) {
        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_PROPORTIONAL,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_SHAPE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_TEXTURE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_FACE_TEXTURE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_EDIT_SHAPE -> true;
            default -> false;
        };
    }

    private boolean isActionKey(String keyName) {
        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_ALL,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_NONE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_INVERT,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_LINKED,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_MORE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_LESS,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_MIRROR,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_BONE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_HIDE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_HIDE_UNSELECTED,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_REVEAL,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_POSE_RESET,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MASK_INVERT,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MASK_CLEAR,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_GRAB,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_ROTATE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SCALE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_EXTRUDE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_INSET,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_BEVEL,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SLIDE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_DUPLICATE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_DELETE_VERTICES,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_DELETE_FACES,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MAKE_FACE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_BRIDGE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_PART,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SAVE_PARTS,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_UPDATE_PARTS,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MERGE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SUBDIVIDE,
                    CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_MERGE_DISTANCE,
                    CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_FLIP_FACES,
                    CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_TRIANGULATE,
                    CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_JOIN_TRIANGLES,
                    CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_DELETE_DEGENERATE,
                    CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_SELECT_POLES,
                    CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_SELECT_TRIANGLES,
                    CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_SELECT_NON_MANIFOLD,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SYMMETRIZE_POSITIVE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SYMMETRIZE_NEGATIVE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_ADD_PART,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_ADD_SHAPE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SAVE_MESH,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_REVERT_MESH,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_UNDO,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_REDO,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_ASSIGN,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_ADD,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_SUBTRACT,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_REMOVE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_NORMALIZE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_SMOOTH,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_MIRROR_POSITIVE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_MIRROR_NEGATIVE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_DIGITS,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_LOCKS -> true;
            default -> false;
        };
    }

    // Selection \\

    void select(String key) {
        if (CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_PART))
            characterEditorManager.selectPart(CharacterViewUtility.getKeyArgument(key));
    }

    // Values \\

    String getValueText(String key) {

        String keyName = CharacterViewUtility.getKeyName(key);

        if (keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_NAME))
            return resolveDocument() != null ? characterStampBranch.getPartText(resolveDocument()) : "";

        if (isNumberKey(keyName))
            return CharacterViewUtility.formatNumber(getNumber(key));

        return getChoiceText(keyName);
    }

    boolean isValueValid(String key, String text) {
        return isPartName(key)
                || isNumberKey(CharacterViewUtility.getKeyName(key))
                        && hasTarget(key)
                        && CharacterViewUtility.isNumber(text);
    }

    void setValue(String key, String text) {

        if (!isValueValid(key, text))
            return;

        if (isPartName(key))
            characterStampBranch.setPart(resolveDocument(), text.trim());
        else
            writeNumber(key, CharacterViewUtility.parseNumber(text));
    }

    private boolean isPartName(String key) {
        return CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_NAME)
                && resolveDocument() != null && !characterSculptBranch.isTransforming();
    }

    void step(String key, int direction) {

        String keyName = CharacterViewUtility.getKeyName(key);

        if (!isNumberKey(keyName) || !hasTarget(key))
            return;

        if (keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_ROTATE)) {
            writeNumber(key, direction * CharacterEditorSetting.CHARACTER_EDITOR_MESH_ROTATE_STEP);
            return;
        }

        writeNumber(key, getNumber(key) + direction * getStep(keyName));
    }

    // Numbers \\

    private boolean hasTarget(String key) {

        if (characterSculptBranch.isTransforming())
            return false;

        return switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_CENTER,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SIZE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_ROTATE -> resolveDocument() != null
                            && characterSelectionBranch.getSelectedCount(resolveDocument()) > 0;
            default -> true;
        };
    }

    private float getNumber(String key) {

        int axis = CharacterViewUtility.getKeyIndex(key);
        CharacterMeshDocumentInstance characterMeshDocumentInstance = resolveDocument();

        return switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_CENTER -> characterMeshDocumentInstance != null
                    && characterSelectionBranch.resolveCenter(characterMeshDocumentInstance, centerScratch)
                            ? getAxis(centerScratch, axis)
                            : 0f;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SIZE -> characterMeshDocumentInstance != null
                    && characterSelectionBranch.resolveBounds(characterMeshDocumentInstance, minScratch, maxScratch)
                            ? getAxis(maxScratch, axis) - getAxis(minScratch, axis)
                            : 0f;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_RADIUS ->
                    characterEditorManager.getProportionalRadius();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SNAP -> characterEditorManager.getSnapStep();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_SIZE -> characterEditorManager.getPartSize();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_TARGET -> characterEditorManager.getWeightTarget();
            default -> 0f;
        };
    }

    private void writeNumber(String key, float value) {

        int axis = CharacterViewUtility.getKeyIndex(key);
        CharacterMeshDocumentInstance characterMeshDocumentInstance = resolveDocument();

        switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_CENTER -> characterSculptBranch.moveSelection(
                    characterMeshDocumentInstance, axis, value);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SIZE -> characterSculptBranch.resizeSelection(
                    characterMeshDocumentInstance, axis, value);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_ROTATE -> characterSculptBranch.rotateSelection(
                    characterMeshDocumentInstance, axis, value);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_RADIUS ->
                    characterEditorManager.setProportionalRadius(
                            CharacterViewUtility.round(
                                    CharacterViewUtility.clamp(
                                            value, CharacterEditorSetting.CHARACTER_EDITOR_MESH_RADIUS_MIN,
                                            CharacterEditorSetting.CHARACTER_EDITOR_MESH_RADIUS_MAX)));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SNAP -> characterEditorManager.setSnapStep(
                    CharacterViewUtility.round(CharacterViewUtility.clamp(
                            value,
                            0f,
                            CharacterEditorSetting.CHARACTER_EDITOR_MESH_SNAP_MAX)));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_SIZE -> characterEditorManager.setPartSize(
                    CharacterViewUtility.round(CharacterViewUtility.clamp(
                            value,
                            CharacterEditorSetting.CHARACTER_EDITOR_PART_SIZE_MIN,
                            CharacterEditorSetting.CHARACTER_EDITOR_PART_SIZE_MAX)));
            default -> characterEditorManager.setWeightTarget(
                    CharacterViewUtility.round(CharacterViewUtility.clamp(value, 0f, 1f)));
        }
    }

    private float getStep(String keyName) {
        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_CENTER ->
                    CharacterEditorSetting.CHARACTER_EDITOR_POSITION_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SIZE ->
                    CharacterEditorSetting.CHARACTER_EDITOR_SIZE_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_RADIUS ->
                    CharacterEditorSetting.CHARACTER_EDITOR_MESH_RADIUS_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_SNAP ->
                    CharacterEditorSetting.CHARACTER_EDITOR_MESH_SNAP_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_SIZE ->
                    CharacterEditorSetting.CHARACTER_EDITOR_SIZE_STEP;
            default -> CharacterEditorSetting.CHARACTER_EDITOR_WEIGHT_STEP_FINE;
        };
    }

    private float getAxis(Vector3 vector, int axis) {
        return axis == 0 ? vector.x : axis == 1 ? vector.y : vector.z;
    }

    // Choices \\

    void cycle(String key, int direction) {

        if (characterSculptBranch.isTransforming())
            return;

        switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_PROPORTIONAL ->
                    characterEditorManager.setProportional(!characterEditorManager.isProportional());
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_SHAPE -> characterEditorManager.setPartShape(
                    CharacterEditorShape.VALUES[Math.floorMod(
                            characterEditorManager.getPartShape().ordinal() + direction,
                            CharacterEditorShape.VALUES.length)]);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_TEXTURE -> cyclePartTexture(direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_FACE_TEXTURE -> cycleFaceTexture(direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_EDIT_SHAPE -> cycleShape(direction);
            default -> {
            }
        }
    }

    private String getChoiceText(String keyName) {
        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MESH_PROPORTIONAL -> toYesNo(
                    characterEditorManager.isProportional());
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_SHAPE ->
                    characterEditorManager.getPartShape().getLabel();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_PART_TEXTURE -> toTextureText(resolvePartTexture());
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_FACE_TEXTURE -> toTextureText(resolveDocument() != null
                    ? characterSculptBranch.findSelectedFaceTexture(resolveDocument())
                    : null);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_EDIT_SHAPE -> toShapeText(resolveDocument());
            default -> "";
        };
    }

    // Shape Keys \\

    private void cycleShape(int direction) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = resolveDocument();

        if (characterMeshDocumentInstance == null)
            return;

        int count = characterMeshDocumentInstance.getMesh().getMorphCount();
        int next = Math.floorMod(characterMeshDocumentInstance.getEditShape() + 1 + direction, count + 1) - 1;

        characterMeshBranch.editShape(characterMeshDocumentInstance, next);
    }

    private String toShapeText(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        return characterMeshDocumentInstance != null && characterMeshDocumentInstance.isEditingShape()
                ? characterMeshDocumentInstance.getMesh().getMorphName(characterMeshDocumentInstance.getEditShape())
                : CharacterEditorSetting.CHARACTER_EDITOR_SHAPE_BASE;
    }

    private String toYesNo(boolean value) {
        return value ? CharacterEditorSetting.CHARACTER_VIEW_YES : CharacterEditorSetting.CHARACTER_VIEW_NO;
    }

    private String toTextureText(String textureName) {
        return textureName != null
                ? textureName.substring(textureName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR) + 1)
                : CharacterEditorSetting.CHARACTER_VIEW_NONE;
    }

    // Textures \\

    String resolvePartTexture() {

        if (characterEditorManager.getPartTextureName() != null)
            return characterEditorManager.getPartTextureName();

        CharacterMeshDocumentInstance characterMeshDocumentInstance = resolveDocument();

        return characterMeshDocumentInstance != null && characterMeshDocumentInstance.getMesh().getTextureCount() > 0
                ? characterMeshDocumentInstance.getMesh().getTextureName(0)
                : null;
    }

    private void cyclePartTexture(int direction) {

        String next = resolveNextTexture(resolvePartTexture(), direction);

        if (next != null)
            characterEditorManager.setPartTextureName(next);
    }

    private void cycleFaceTexture(int direction) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = resolveDocument();

        if (characterMeshDocumentInstance == null)
            return;

        String next = resolveNextTexture(
                characterSculptBranch.findSelectedFaceTexture(characterMeshDocumentInstance), direction);

        if (next != null)
            characterSculptBranch.setFaceTexture(characterMeshDocumentInstance, next);
    }

    private String resolveNextTexture(String current, int direction) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = resolveDocument();

        if (characterMeshDocumentInstance == null)
            return null;

        ObjectArrayList<String> textureNames = characterMeshBranch.getTextureNames(characterMeshDocumentInstance);

        if (textureNames.isEmpty())
            return null;

        int index = Math.max(0, textureNames.indexOf(current));

        return textureNames.get(Math.floorMod(index + direction, textureNames.size()));
    }

    // Actions \\

    void act(String key) {

        CharacterMeshDocumentInstance characterMeshDocumentInstance = resolveDocument();
        String keyName = CharacterViewUtility.getKeyName(key);

        if (characterMeshDocumentInstance == null || !isActionKey(keyName) || characterSculptBranch.isTransforming())
            return;

        switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_UNDO -> characterEditorManager.undo();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_REDO -> characterEditorManager.redo();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SAVE_MESH ->
                    characterEditorManager.saveMesh(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_REVERT_MESH ->
                    characterEditorManager.revertMesh(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ADD_SHAPE ->
                    characterMeshBranch.addShape(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_POSE_RESET -> characterEditorManager.resetEditPose();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MASK_INVERT ->
                    characterMaskBranch.invert(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MASK_CLEAR ->
                    characterMaskBranch.clear(characterMeshDocumentInstance);
            default -> {
                if (isSelectionAction(keyName))
                    actSelection(characterMeshDocumentInstance, keyName);
                else if (isWeightAction(keyName))
                    actWeight(characterMeshDocumentInstance, keyName);
                else
                    actGeometry(characterMeshDocumentInstance, keyName);
            }
        }
    }

    private boolean isSelectionAction(String keyName) {
        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_ALL,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_NONE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_INVERT,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_LINKED,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_MORE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_LESS,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_MIRROR,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_BONE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_HIDE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_HIDE_UNSELECTED,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_REVEAL -> true;
            default -> false;
        };
    }

    private boolean isWeightAction(String keyName) {
        return keyName.startsWith(CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_PREFIX);
    }

    private void actSelection(CharacterMeshDocumentInstance characterMeshDocumentInstance, String keyName) {
        switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_ALL ->
                    characterSelectionBranch.selectAll(characterMeshDocumentInstance, true);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_NONE ->
                    characterSelectionBranch.selectAll(characterMeshDocumentInstance, false);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_INVERT ->
                    characterSelectionBranch.invert(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_LINKED ->
                    characterSelectionBranch.selectLinked(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_MORE ->
                    characterSelectionBranch.growRing(characterMeshDocumentInstance, true);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_LESS ->
                    characterSelectionBranch.growRing(characterMeshDocumentInstance, false);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_MIRROR ->
                    characterSelectionBranch.selectMirror(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_HIDE -> showHidden(characterMeshDocumentInstance,
                    characterSelectionBranch.hide(characterMeshDocumentInstance, true));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_HIDE_UNSELECTED ->
                    showHidden(
                            characterMeshDocumentInstance,
                            characterSelectionBranch.hide(characterMeshDocumentInstance, false));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_REVEAL -> showHidden(characterMeshDocumentInstance,
                    characterSelectionBranch.reveal(characterMeshDocumentInstance));
            default -> characterSelectionBranch.selectBone(
                    characterMeshDocumentInstance, characterEditorManager.getSelectedBoneIndex());
        }
    }

    private void showHidden(CharacterMeshDocumentInstance characterMeshDocumentInstance, boolean changed) {

        if (!changed)
            return;

        characterMeshBranch.upload(characterMeshDocumentInstance);
        characterEditorManager.notifyRegionsShown();
    }

    private void actWeight(CharacterMeshDocumentInstance characterMeshDocumentInstance, String keyName) {

        int boneIndex = characterEditorManager.getSelectedBoneIndex();

        switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_DIGITS ->
                    characterEditorManager.weighDigits(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_LOCKS ->
                    characterEditorManager.weighHairLocks(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_ASSIGN -> characterWeightBranch.assign(
                    characterMeshDocumentInstance, boneIndex, characterEditorManager.getWeightTarget());
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_ADD -> characterWeightBranch.add(
                    characterMeshDocumentInstance, boneIndex, CharacterEditorSetting.CHARACTER_EDITOR_WEIGHT_STEP_FINE);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_SUBTRACT ->
                    characterWeightBranch.add(
                            characterMeshDocumentInstance, boneIndex,
                            -CharacterEditorSetting.CHARACTER_EDITOR_WEIGHT_STEP_FINE);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_REMOVE -> characterWeightBranch.assign(
                    characterMeshDocumentInstance, boneIndex, 0f);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_NORMALIZE ->
                    characterWeightBranch.normalize(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_SMOOTH ->
                    characterWeightBranch.smooth(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT_MIRROR_POSITIVE -> characterWeightBranch.mirror(
                    characterMeshDocumentInstance, true);
            default -> characterWeightBranch.mirror(characterMeshDocumentInstance, false);
        }
    }

    private void actGeometry(CharacterMeshDocumentInstance characterMeshDocumentInstance, String keyName) {
        switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_GRAB -> characterEditorManager.requestTransform(
                    CharacterEditorTransform.GRAB, null);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ROTATE -> characterEditorManager.requestTransform(
                    CharacterEditorTransform.ROTATE, null);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SCALE -> characterEditorManager.requestTransform(
                    CharacterEditorTransform.SCALE, null);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_EXTRUDE -> extrude(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_INSET -> characterEditorManager.requestTransform(
                    CharacterEditorTransform.INSET, null);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_BEVEL -> characterEditorManager.requestTransform(
                    CharacterEditorTransform.BEVEL, null);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SLIDE -> characterEditorManager.requestTransform(
                    CharacterEditorTransform.SLIDE, null);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_DUPLICATE -> {
                if (characterSculptBranch.duplicate(characterMeshDocumentInstance))
                    characterEditorManager.requestTransform(CharacterEditorTransform.GRAB, null);
            }
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_DELETE_VERTICES ->
                    characterSculptBranch.deleteVertices(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_DELETE_FACES ->
                    characterSculptBranch.deleteFaces(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MAKE_FACE ->
                    characterSculptBranch.makeFace(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SELECT_PART ->
                    characterStampBranch.selectParts(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SAVE_PARTS ->
                    characterStampBranch.saveParts(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_UPDATE_PARTS ->
                    characterStampBranch.updateParts(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_BRIDGE ->
                    characterBridgeBranch.bridge(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_MERGE ->
                    characterSculptBranch.merge(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SUBDIVIDE ->
                    characterSculptBranch.subdivide(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_MERGE_DISTANCE ->
                    characterEdgeBranch.mergeByDistance(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_FLIP_FACES ->
                    characterEdgeBranch.flipFaces(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_TRIANGULATE ->
                    characterEdgeBranch.triangulate(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_JOIN_TRIANGLES ->
                    characterEdgeBranch.joinTriangles(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_DELETE_DEGENERATE ->
                    characterEdgeBranch.deleteDegenerate(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_SELECT_POLES ->
                    characterEdgeBranch.selectPoles(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_SELECT_TRIANGLES ->
                    characterEdgeBranch.selectTriangles(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_TOPOLOGY_KEY_SELECT_NON_MANIFOLD ->
                    characterEdgeBranch.selectNonManifold(characterMeshDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SYMMETRIZE_POSITIVE -> characterSymmetryBranch.symmetrize(
                    characterMeshDocumentInstance, true);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SYMMETRIZE_NEGATIVE -> characterSymmetryBranch.symmetrize(
                    characterMeshDocumentInstance, false);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ADD_PART -> addPart(characterMeshDocumentInstance);
            default -> {
            }
        }
    }

    private void extrude(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (!characterSculptBranch.extrude(characterMeshDocumentInstance, normalScratch))
            return;

        characterEditorManager.requestTransform(
                CharacterEditorTransform.GRAB,
                normalScratch.lengthSquared() > 0f ? normalScratch : null);
    }

    private void addPart(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        String textureName = resolvePartTexture();

        if (textureName == null) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_EDITOR_MESSAGE_NO_TEXTURE);
            return;
        }

        characterSculptBranch.addShape(
                characterMeshDocumentInstance,
                characterEditorManager.getPartShape(),
                characterEditorManager.getPartSize(),
                characterEditorManager.getSelectedBoneIndex(),
                textureName);
    }

    // Utility \\

    private CharacterMeshDocumentInstance resolveDocument() {
        return characterEditorManager.getActiveMeshDocument();
    }

    // Accessible \\

    String getStatsText(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        return riggedMeshStruct.getVertexCount() + CharacterEditorSetting.CHARACTER_EDITOR_LABEL_VERTICES
                + CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR + riggedMeshStruct.getFaceCount()
                + CharacterEditorSetting.CHARACTER_EDITOR_LABEL_FACES
                + CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR
                + characterSelectionBranch.getSelectedCount(characterMeshDocumentInstance)
                + CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SELECTED;
    }

    void collectActiveInfluences(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            ObjectArrayList<String> lines) {

        int activeVertex = characterMeshDocumentInstance.getActiveVertex();

        if (activeVertex == EngineSetting.INDEX_NOT_FOUND)
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        for (int i = 0; i < riggedMeshStruct.getInfluenceCount(activeVertex); i++)
            lines.add(
                    riggedMeshStruct.getRigHandle().getBone(
                            riggedMeshStruct.getInfluenceBone(activeVertex, i)).getName()
                            + CharacterEditorSetting.CHARACTER_VIEW_PAIR_SEPARATOR
                            + CharacterViewUtility.formatNumber(riggedMeshStruct.getInfluenceWeight(activeVertex, i)));
    }
}

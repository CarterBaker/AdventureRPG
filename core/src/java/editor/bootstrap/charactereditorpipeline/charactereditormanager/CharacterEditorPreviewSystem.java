package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.animationpipeline.animationmanager.AnimationManager;
import application.bootstrap.entitypipeline.animationtree.AnimationParameter;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.inventory.EquipmentAnchorStruct;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterBoneSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorPose;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterRegionStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

public class CharacterEditorPreviewSystem extends SystemPackage implements CharacterBoneSource {

    /*
     * Drives a character tool tab's viewport from the character editor. A new
     * preview of the active race is put on the animation tree of the gender
     * it is made as; that gender — the model it requires, moving by its own
     * tree, and the features it wears — the sliders,
     * the tone worn, the build and the head shape are applied whenever the
     * editor's state moves; and each frame the preview is posed — in the
     * bind pose, one of the poses the rig names, or played in the chosen
     * movement, held in the exact bind pose while its rig is edited, and
     * played with its springs simulated while Preview Springs is on — with
     * the edit pose's turns laid over it on the mesh and weights layers, and
     * given the markers of the mode: the bones in Mesh and Weights,
     * the rig's bones as they are being edited in Rig, each drawn as the
     * Properties tab's Bone Display says (CharacterBoneSource, answering for
     * whichever of the two is drawn), every equipment anchor in Equipment, the
     * selected one highlighted.
     * The window's own mode decides all of it, so two tool tabs each show
     * the character their own way side by side.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorModeSystem characterEditorModeSystem;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private CharacterViewRenderSystem characterViewRenderSystem;
    private AnimationManager animationManager;

    // Bound
    private CharacterDocumentInstance characterDocumentInstance;
    private int boundRevision;
    private int lookRevision;
    private CharacterEditorMode lookMode;

    // Bones
    private boolean drawsEditedRig;
    private CharacterRegionStruct characterRegionStruct;

    // Scratch
    private Vector3 heldSize;
    private Vector3 restTurn;

    // Internal \\

    @Override
    protected void create() {

        // Bound
        this.lookRevision = EngineSetting.INDEX_NOT_FOUND;

        // Scratch
        float size = CharacterEditorSetting.HELD_ANCHOR_MARKER_SIZE;

        this.heldSize = new Vector3(size, size, size);
        this.restTurn = new Vector3();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditorModeSystem = get(CharacterEditorModeSystem.class);
        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.characterViewRenderSystem = get(CharacterViewRenderSystem.class);
        this.animationManager = get(AnimationManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        CharacterDocumentInstance documentCharacterDocumentInstance = characterEditorManager.getActiveDocument();

        if (documentCharacterDocumentInstance == null || !documentCharacterDocumentInstance.hasPreview()) {
            characterViewPoseSystem.clear();
            this.characterDocumentInstance = null;
            return;
        }

        if (documentCharacterDocumentInstance != characterDocumentInstance
                || documentCharacterDocumentInstance.getPreviewRevision() != boundRevision)
            bind(documentCharacterDocumentInstance);

        if (characterEditorManager.getRevision() != lookRevision
                || characterEditorModeSystem.getMode() != lookMode)
            applyLook();

        applyEditPose(characterEditorModeSystem.getMode().isMeshMode()
                && characterEditorModeSystem.getMode().picksPose());
        strikePose();
        pushMarkers();
    }

    private void bind(CharacterDocumentInstance documentCharacterDocumentInstance) {

        characterViewPoseSystem.bind(
                documentCharacterDocumentInstance.getPreviewData(), characterEditorManager.getPreviewGenderID());
        this.characterDocumentInstance = documentCharacterDocumentInstance;
        this.boundRevision = documentCharacterDocumentInstance.getPreviewRevision();
        this.lookRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    // Look \\

    private void applyLook() {

        this.lookRevision = characterEditorManager.getRevision();
        this.lookMode = characterEditorModeSystem.getMode();
        characterViewPoseSystem.setGender(characterEditorManager.getPreviewGenderID());

        if (characterViewPoseSystem.hasAppearance())
            characterEditorManager.applyLook(
                    characterViewPoseSystem.getAppearanceHandle(),
                    characterViewPoseSystem.getRaceData().getAppearanceData(),
                    lookMode.isMeshMode(),
                    false);
    }

    // Pose \\

    private void strikePose() {

        CharacterEditorMode mode = characterEditorModeSystem.getMode();
        CharacterEditorPose pose = mode.getStandingPose() != null
                ? mode.getStandingPose()
                : characterEditorManager.getPose();
        boolean springs = mode.isModeling() && characterEditorManager.isSpringPreview();

        if (springs) {
            play(pose.isPlayed() ? pose : CharacterEditorPose.IDLE);
            return;
        }

        if (mode.holdsBindPose()) {
            characterViewPoseSystem.poseBind();
            return;
        }

        int clipIndex = mode.getStandingPose() == null
                ? characterEditorManager.getPoseClipIndex()
                : EngineSetting.INDEX_NOT_FOUND;

        if (clipIndex != EngineSetting.INDEX_NOT_FOUND && strikeClip(clipIndex, mode.isMeshMode()))
            return;

        if (pose.isPlayed())
            play(pose);
        else if (mode.isMeshMode())
            characterViewPoseSystem.poseBind();
        else
            characterViewPoseSystem.poseRest();
    }

    private void applyEditPose(boolean posed) {

        int boneCount = characterViewPoseSystem.getRaceData().getRigHandle().getBoneCount();

        for (int i = 0; i < boneCount; i++)
            characterViewPoseSystem.setPosture(i, posed ? characterEditorManager.getEditPoseTurn(i) : restTurn);
    }

    private boolean strikeClip(int clipIndex, boolean unshaped) {

        RigHandle rigHandle = characterViewPoseSystem.getRaceData().getRigHandle();
        String clipName = rigHandle.getPoseName(clipIndex);

        if (!animationManager.hasClip(clipName))
            return false;

        AnimationClipHandle animationClipHandle = animationManager.getClipHandleFromClipName(clipName);

        if (animationClipHandle.getRigHandle() != rigHandle)
            return false;

        if (unshaped)
            characterViewPoseSystem.poseBind();

        characterViewPoseSystem.poseClip(animationClipHandle, 0f);

        return true;
    }

    private void play(CharacterEditorPose pose) {

        characterViewPoseSystem.setParameter(AnimationParameter.SPEED, pose.getSpeed());
        characterViewPoseSystem.play(
                pose.getMovementState(), EntityAction.NONE, 0f, 0, pose.getSpeed(), internal.getDeltaTime());
    }

    // Markers \\

    private void pushMarkers() {

        CharacterEditorMode mode = characterEditorModeSystem.getMode();

        if (characterEditorManager.isDrawingBones(mode))
            pushBones(mode == CharacterEditorMode.RIG);
        else if (mode == CharacterEditorMode.EQUIPMENT)
            pushAnchorMarkers();
    }

    private void pushBones(boolean editedRig) {

        this.drawsEditedRig = editedRig;
        this.characterRegionStruct = characterEditorModeSystem.getRegion();
        characterViewRenderSystem.addBones(
                this,
                characterEditorManager.getBoneDisplay(),
                characterEditorManager.getBoneColors());

        int selected = getSelectedBone();

        if (editedRig && selected != EngineSetting.INDEX_NOT_FOUND)
            characterViewRenderSystem.addWorldBoxMarker(
                    characterEditorManager.getRigBoneWorldMatrix(selected),
                    characterEditorManager.getRigBoneSize(selected));
    }

    private void pushAnchorMarkers() {

        EquipmentBoxStruct[] equipmentBoxes = characterViewPoseSystem.getRaceData().getEquipmentBoxes();
        int anchorIndex = 0;

        for (int i = 0; i < equipmentBoxes.length; i++) {

            EquipmentAnchorStruct[] anchors = equipmentBoxes[i].getAnchors();

            for (int j = 0; j < anchors.length; j++, anchorIndex++)
                characterViewRenderSystem.addBoxMarker(
                        anchors[j].getBoneIndex(),
                        anchors[j].getPosition(),
                        anchors[j].getRotation(),
                        anchors[j].isHeld() ? heldSize : anchors[j].getSize(),
                        anchorIndex == characterEditorManager.getSelectedAnchorIndex());
        }
    }

    // Bones \\

    @Override
    public int getBoneCount() {
        return drawsEditedRig ? characterEditorManager.getRigBoneCount() : getPosedRig().getBoneCount();
    }

    @Override
    public int getBoneParent(int boneIndex) {
        return drawsEditedRig
                ? characterEditorManager.getRigBoneParent(boneIndex)
                : getPosedRig().getBone(boneIndex).getParentIndex();
    }

    @Override
    public String getBoneName(int boneIndex) {
        return drawsEditedRig
                ? characterEditorManager.getRigBoneName(boneIndex)
                : getPosedRig().getBone(boneIndex).getName();
    }

    @Override
    public Matrix4 getBoneWorldMatrix(int boneIndex) {
        return drawsEditedRig
                ? characterEditorManager.getRigBoneWorldMatrix(boneIndex)
                : characterViewPoseSystem.getWorldMatrix(getPosedRig(), boneIndex);
    }

    @Override
    public float getBoneSize(int boneIndex) {

        Vector3 size = drawsEditedRig
                ? characterEditorManager.getRigBoneSize(boneIndex)
                : getPosedRig().getBone(boneIndex).getSize();

        return (size.x + size.z) * EngineSetting.HALF;
    }

    @Override
    public boolean isBoneShown(int boneIndex) {
        return drawsEditedRig
                ? characterEditorManager.isRigBoneShown(characterRegionStruct, boneIndex)
                : characterEditorManager.isBoneShown(characterRegionStruct, getPosedRig(), boneIndex);
    }

    @Override
    public boolean isFacialPartBone(int boneIndex) {
        return characterEditorManager.isFacialPartBone(getBoneName(boneIndex));
    }

    @Override
    public int getSelectedBone() {
        return drawsEditedRig
                ? characterEditorManager.getSelectedRigBoneIndex()
                : characterEditorManager.getSelectedBoneIndex();
    }

    private RigHandle getPosedRig() {

        RigHandle rigHandle = characterEditorManager.getBoneRig();

        return rigHandle != null ? rigHandle : characterViewPoseSystem.getRaceData().getRigHandle();
    }
}

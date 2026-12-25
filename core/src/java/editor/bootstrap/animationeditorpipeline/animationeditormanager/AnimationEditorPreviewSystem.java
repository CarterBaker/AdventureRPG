package editor.bootstrap.animationeditorpipeline.animationeditormanager;

import java.util.Objects;

import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.animationeditorpipeline.animationdocument.AnimationDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterBoneKind;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterBoneSource;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewPoseSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewRenderSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

public class AnimationEditorPreviewSystem extends SystemPackage implements CharacterBoneSource {

    /*
     * Drives this tab's character viewport from the animation editor. The
     * chosen character is put on its own animation tree whenever the clip,
     * its preview or the character changes; each frame it is posed straight
     * from the preview clip at the playhead, or held at rest while the clip
     * has nothing to play or none is open, so the character — the player at
     * first — always stands in view, and every bone is drawn as the
     * Properties tab's Bone Display says, in its kind's colour, the selected
     * bone highlighted, its ghosts and motion path AnimationEditorGhostSystem's.
     */

    // Internal
    private AnimationEditorManager animationEditorManager;
    private EntityManager entityManager;
    private CharacterEditorManager characterEditorManager;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private CharacterViewRenderSystem characterViewRenderSystem;
    private AnimationEditorGhostSystem animationEditorGhostSystem;

    // Bound
    private AnimationDocumentInstance animationDocumentInstance;
    private int boundRevision;
    private String boundCharacterName;

    // Internal \\

    @Override
    protected void get() {

        this.animationEditorManager = get(AnimationEditorManager.class);
        this.entityManager = get(EntityManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.characterViewRenderSystem = get(CharacterViewRenderSystem.class);
        this.animationEditorGhostSystem = get(AnimationEditorGhostSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        AnimationDocumentInstance documentAnimationDocumentInstance = animationEditorManager.getActiveDocument();
        String characterName = animationEditorManager.getCharacterName();

        if (characterName == null) {
            characterViewPoseSystem.clear();
            this.animationDocumentInstance = null;
            this.boundCharacterName = null;
            return;
        }

        if (documentAnimationDocumentInstance != animationDocumentInstance
                || documentAnimationDocumentInstance != null
                && documentAnimationDocumentInstance.getPreviewRevision() != boundRevision
                || !Objects.equals(characterName, boundCharacterName))
            bind(documentAnimationDocumentInstance, characterName);

        if (documentAnimationDocumentInstance != null && documentAnimationDocumentInstance.hasPreviewClip()) {
            animationEditorGhostSystem.drawAround(
                    documentAnimationDocumentInstance.getPreviewClip(), animationEditorManager.getTime());
            characterViewPoseSystem.poseClip(
                    documentAnimationDocumentInstance.getPreviewClip(), animationEditorManager.getTime());
        } else
            characterViewPoseSystem.poseRest();

        pushMarkers();
    }

    private void bind(AnimationDocumentInstance documentAnimationDocumentInstance, String characterName) {

        RaceData raceData = entityManager.getEntityHandleFromTemplateName(characterName).getEntityData().getRaceData();

        characterViewPoseSystem.bind(raceData, raceData.getDefaultGenderID());
        this.animationDocumentInstance = documentAnimationDocumentInstance;
        this.boundRevision =
                documentAnimationDocumentInstance != null ? documentAnimationDocumentInstance.getPreviewRevision()
                : EngineSetting.INDEX_NOT_FOUND;
        this.boundCharacterName = characterName;
    }

    // Markers \\

    private void pushMarkers() {
        characterViewRenderSystem.addBones(
                this,
                characterEditorManager.getBoneDisplay(),
                characterEditorManager.getBoneColors());
    }

    // Bones \\

    @Override
    public int getBoneCount() {
        return getRig().getBoneCount();
    }

    @Override
    public int getBoneParent(int boneIndex) {
        return getRig().getBone(boneIndex).getParentIndex();
    }

    @Override
    public String getBoneName(int boneIndex) {
        return getRig().getBone(boneIndex).getName();
    }

    @Override
    public Matrix4 getBoneWorldMatrix(int boneIndex) {
        return characterViewPoseSystem.getAnimationStateHandle().getWorldMatrix(boneIndex);
    }

    @Override
    public float getBoneSize(int boneIndex) {

        Vector3 size = getRig().getBone(boneIndex).getSize();

        return (size.x + size.z) * EngineSetting.HALF;
    }

    @Override
    public boolean isBoneShown(int boneIndex) {
        return true;
    }

    @Override
    public boolean isFacialPartBone(int boneIndex) {
        return CharacterBoneKind.isFacialPartBone(getRig(), getBoneName(boneIndex));
    }

    @Override
    public int getSelectedBone() {
        return animationEditorManager.getSelectedBoneIndex();
    }

    private RigHandle getRig() {
        return characterViewPoseSystem.getRaceData().getRigHandle();
    }
}

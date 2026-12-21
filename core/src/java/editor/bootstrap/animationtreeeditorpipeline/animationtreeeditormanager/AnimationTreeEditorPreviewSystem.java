package editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager;

import java.util.Objects;

import application.bootstrap.entitypipeline.animationtree.AnimationLayerStruct;
import application.bootstrap.entitypipeline.animationtree.AnimationParameter;
import application.bootstrap.entitypipeline.animationtree.AnimationTreeHandle;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.animationtreeeditorpipeline.animationtreeeditor.AnimationTreeEditorView;
import editor.bootstrap.animationtreeeditorpipeline.treedocument.TreeDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewPoseSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewRenderSystem;
import engine.root.SystemPackage;

public class AnimationTreeEditorPreviewSystem extends SystemPackage {

    /*
     * Drives this tab's character viewport from the animation tree editor.
     * The chosen character is put on the preview tree whenever the tree, its
     * preview or the character changes, and each frame the tree is played
     * exactly as an entity plays it, fed the simulated movement state, every
     * simulated parameter and the action playing. While the mask is shown,
     * every joint the selected layer moves is highlighted.
     */

    // Internal
    private AnimationTreeEditorManager animationTreeEditorManager;
    private EntityManager entityManager;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private CharacterViewRenderSystem characterViewRenderSystem;

    // Bound
    private TreeDocumentInstance treeDocumentInstance;
    private int boundRevision;
    private String boundCharacterName;

    // Internal \\

    @Override
    protected void get() {

        this.animationTreeEditorManager = get(AnimationTreeEditorManager.class);
        this.entityManager = get(EntityManager.class);
        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.characterViewRenderSystem = get(CharacterViewRenderSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        TreeDocumentInstance documentTreeDocumentInstance = animationTreeEditorManager.getActiveDocument();
        String characterName = animationTreeEditorManager.getCharacterName();

        if (documentTreeDocumentInstance == null || !documentTreeDocumentInstance.hasPreviewTree()
                || characterName == null) {
            characterViewPoseSystem.clear();
            this.treeDocumentInstance = null;
            return;
        }

        if (documentTreeDocumentInstance != treeDocumentInstance
                || documentTreeDocumentInstance.getPreviewRevision() != boundRevision
                || !Objects.equals(characterName, boundCharacterName))
            bind(documentTreeDocumentInstance, characterName);

        for (AnimationParameter parameter : AnimationParameter.VALUES)
            characterViewPoseSystem.setParameter(parameter, animationTreeEditorManager.getParameter(parameter));

        characterViewPoseSystem.play(
                animationTreeEditorManager.getMovementState(),
                animationTreeEditorManager.getPlayingAction(),
                animationTreeEditorManager.getActionPhase(),
                animationTreeEditorManager.getActionSequence(),
                animationTreeEditorManager.getParameter(AnimationParameter.SPEED),
                internal.getDeltaTime());

        if (animationTreeEditorManager.getView() == AnimationTreeEditorView.MASK)
            pushMaskMarkers(documentTreeDocumentInstance.getPreviewTree());
    }

    private void bind(TreeDocumentInstance documentTreeDocumentInstance, String characterName) {

        RaceData raceData = entityManager.getEntityHandleFromTemplateName(characterName).getEntityData().getRaceData();

        characterViewPoseSystem.bind(
                raceData, raceData.getDefaultGenderID(), documentTreeDocumentInstance.getPreviewTree());
        this.treeDocumentInstance = documentTreeDocumentInstance;
        this.boundRevision = documentTreeDocumentInstance.getPreviewRevision();
        this.boundCharacterName = characterName;
    }

    // Markers \\

    private void pushMaskMarkers(AnimationTreeHandle animationTreeHandle) {

        int layerIndex = animationTreeEditorManager.getSelectedLayerIndex();

        if (layerIndex >= animationTreeHandle.getLayerCount())
            return;

        AnimationLayerStruct animationLayerStruct = animationTreeHandle.getLayer(layerIndex);
        RigHandle rigHandle = animationTreeHandle.getRigHandle();

        for (int i = 0; i < rigHandle.getBoneCount(); i++)
            characterViewRenderSystem.addJointMarker(i, animationLayerStruct.resolveBoneMask(rigHandle, i) > 0f);
    }
}

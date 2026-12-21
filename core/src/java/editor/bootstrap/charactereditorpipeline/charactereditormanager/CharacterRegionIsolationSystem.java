package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.entitypipeline.appearance.AppearanceIsolationStruct;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBoneMaskStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedMaskMode;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterRegionStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class CharacterRegionIsolationSystem extends SystemPackage {

    /*
     * Shows the region of the layer worked on alone. The whole character's
     * layers draw everything; any other draws the body only where it holds a
     * part of the rig, through a mask showing the bones the region holds —
     * on the side shown, where the part is sided — and of the worn parts only
     * those the region shows, through the same mask where it is sided, so
     * the Head shows the head with its hair, eyes and teeth, the Eyes one
     * socket with its eye, the Ears one ear, the Hands one hand, the Mouth
     * the jaw and lips with the teeth, and the Hair the hair. The isolation
     * is built again only when the editor's state or the region moves.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorModeSystem characterEditorModeSystem;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private CharacterViewRenderSystem characterViewRenderSystem;

    // Bound
    private int builtRevision;
    private CharacterRegionStruct characterRegionStruct;
    private RigHandle builtRigHandle;

    // Internal \\

    @Override
    protected void create() {

        // Bound
        this.builtRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditorModeSystem = get(CharacterEditorModeSystem.class);
        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.characterViewRenderSystem = get(CharacterViewRenderSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        CharacterRegionStruct regionCharacterRegionStruct = characterEditorModeSystem.getRegion();
        RigHandle rigHandle = characterViewPoseSystem.hasSubject()
                ? characterViewPoseSystem.getRaceData().getRigHandle()
                : null;

        if (characterEditorManager.getRevision() == builtRevision
                && regionCharacterRegionStruct == characterRegionStruct && rigHandle == builtRigHandle)
            return;

        this.builtRevision = characterEditorManager.getRevision();
        this.characterRegionStruct = regionCharacterRegionStruct;
        this.builtRigHandle = rigHandle;
        isolate(regionCharacterRegionStruct, rigHandle, characterViewRenderSystem.getIsolation());
    }

    private void isolate(
            CharacterRegionStruct characterRegionStruct,
            RigHandle rigHandle,
            AppearanceIsolationStruct appearanceIsolationStruct) {

        appearanceIsolationStruct.clear();

        if (characterRegionStruct.isWhole() || rigHandle == null)
            return;

        boolean sided = characterEditorManager.isSided(characterRegionStruct);

        appearanceIsolationStruct.setBodyShown(characterRegionStruct.holdsBody());

        for (FeatureSlot featureSlot : FeatureSlot.VALUES)
            appearanceIsolationStruct.setFeature(featureSlot, characterRegionStruct.showsFeature(featureSlot), sided);

        if (!characterRegionStruct.holdsBody())
            return;

        SkinnedBoneMaskStruct skinnedBoneMaskStruct = appearanceIsolationStruct.getBoneMask();

        skinnedBoneMaskStruct.setMode(SkinnedMaskMode.SHOW);

        for (int i = 0; i < rigHandle.getBoneCount(); i++)
            if (characterEditorManager.isBoneShown(characterRegionStruct, rigHandle, i))
                skinnedBoneMaskStruct.addBone(i);
    }
}

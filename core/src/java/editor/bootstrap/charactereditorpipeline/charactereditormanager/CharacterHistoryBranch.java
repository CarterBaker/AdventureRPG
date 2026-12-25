package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshHistoryStruct;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterHistoryBranch extends BranchPackage {

    /*
     * Records a character mesh's undo steps. An edit opens a step with a copy
     * of the mesh as it stood, its authored normals settled where the skin
     * under them stands now; committing it clears the redo history and
     * drops the oldest steps past the limit, and cancelling it puts the copy
     * back. Undo and redo swap the mesh with the step on top of one stack and
     * move the side they replaced onto the other. A step that joined a part
     * puts the rig back with the mesh while the rig still stands as the
     * joining left it, the rig first so the mesh comes back to the bones it
     * names, the open mesh's other steps held out of the rig's relay
     * meanwhile, since each was recorded against the rig it will come back
     * to; once the rig has changed some other way the mesh alone is undone,
     * the part's bones left unused, and a joining waiting to be redone can no
     * longer be.
     */

    // Internal
    private CharacterRigBranch characterRigBranch;
    private CharacterMeshBranch characterMeshBranch;
    private MeshManager meshManager;

    // Internal \\

    @Override
    protected void get() {

        this.characterRigBranch = get(CharacterRigBranch.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.meshManager = get(MeshManager.class);
    }

    // Management \\

    void clear(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        characterMeshDocumentInstance.setOpenStep(null);
        characterMeshDocumentInstance.getUndoSteps().clear();
        characterMeshDocumentInstance.getRedoSteps().clear();
    }

    private CharacterMeshHistoryStruct snapshot(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            ArpgObjectStruct rigRestore,
            ArpgObjectStruct rigExpected) {

        meshManager.settleRiggedNormals(characterMeshDocumentInstance.getMesh());

        return new CharacterMeshHistoryStruct(
                characterMeshDocumentInstance.getMesh(),
                characterMeshDocumentInstance.getSelection(),
                characterMeshDocumentInstance.getSelectionWeights(),
                characterMeshDocumentInstance.getMask(),
                characterMeshDocumentInstance.isDirty(),
                rigRestore,
                rigExpected);
    }

    // Step \\

    void begin(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        if (!characterMeshDocumentInstance.hasOpenStep())
            characterMeshDocumentInstance.setOpenStep(snapshot(characterMeshDocumentInstance, null, null));
    }

    void begin(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            ArpgObjectStruct rigBefore,
            ArpgObjectStruct rigAfter) {
        if (!characterMeshDocumentInstance.hasOpenStep())
            characterMeshDocumentInstance.setOpenStep(snapshot(characterMeshDocumentInstance, rigBefore, rigAfter));
    }

    void commit(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        CharacterMeshHistoryStruct stepCharacterMeshHistoryStruct = characterMeshDocumentInstance.getOpenStep();

        if (stepCharacterMeshHistoryStruct == null)
            return;

        ObjectArrayList<CharacterMeshHistoryStruct> undoSteps = characterMeshDocumentInstance.getUndoSteps();

        characterMeshDocumentInstance.setOpenStep(null);
        characterMeshDocumentInstance.getRedoSteps().clear();
        undoSteps.push(stepCharacterMeshHistoryStruct);

        while (undoSteps.size() > CharacterEditorSetting.CHARACTER_MESH_HISTORY_MAX_STEPS)
            undoSteps.remove(0);
    }

    void cancel(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        CharacterMeshHistoryStruct stepCharacterMeshHistoryStruct = characterMeshDocumentInstance.getOpenStep();

        if (stepCharacterMeshHistoryStruct == null)
            return;

        characterMeshDocumentInstance.setOpenStep(null);
        characterMeshDocumentInstance.restore(stepCharacterMeshHistoryStruct);
    }

    // Undo \\

    boolean undo(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        return swap(
                characterMeshDocumentInstance, characterMeshDocumentInstance.getUndoSteps(),
                characterMeshDocumentInstance.getRedoSteps());
    }

    boolean redo(CharacterMeshDocumentInstance characterMeshDocumentInstance) {
        return swap(
                characterMeshDocumentInstance, characterMeshDocumentInstance.getRedoSteps(),
                characterMeshDocumentInstance.getUndoSteps());
    }

    private boolean swap(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            ObjectArrayList<CharacterMeshHistoryStruct> from,
            ObjectArrayList<CharacterMeshHistoryStruct> to) {

        if (characterMeshDocumentInstance.hasOpenStep() || from.isEmpty())
            return false;

        CharacterMeshHistoryStruct stepCharacterMeshHistoryStruct = from.top();
        boolean paired =
                stepCharacterMeshHistoryStruct.holdsRig()
                        && characterRigBranch.matchesRig(stepCharacterMeshHistoryStruct.getRigExpected());

        if (stepCharacterMeshHistoryStruct.holdsRig() && !paired
                && from == characterMeshDocumentInstance.getRedoSteps()) {
            from.clear();
            return false;
        }

        from.pop();
        to.push(
                paired
                        ? snapshot(
                                characterMeshDocumentInstance, stepCharacterMeshHistoryStruct.getRigExpected(),
                                stepCharacterMeshHistoryStruct.getRigRestore())
                        : snapshot(characterMeshDocumentInstance, null, null));

        if (paired) {
            characterMeshBranch.holdHistory(characterMeshDocumentInstance);
            characterRigBranch.replaceRig(stepCharacterMeshHistoryStruct.getRigRestore());
            characterMeshBranch.releaseHistory();
        }

        characterMeshDocumentInstance.restore(stepCharacterMeshHistoryStruct);
        characterMeshDocumentInstance.markEdited();

        return true;
    }
}

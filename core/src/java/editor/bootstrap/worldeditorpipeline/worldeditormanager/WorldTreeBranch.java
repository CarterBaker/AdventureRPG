package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.worldpipeline.treemanager.TreeManager;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.BranchPackage;
import engine.root.UtilityPackage.InternalException;

class WorldTreeBranch extends BranchPackage {

    /*
     * Carries tree species edits from the Info Panel into the engine as they
     * are made, saved or not: an edited or reverted species is rebuilt live,
     * and every tree of it standing in the world grows again from its seed,
     * so a change shows in every window at once. An edit the engine refuses
     * leaves the species as it was and reports why, in the world editor's
     * status and the log.
     */

    // Internal
    private InfoManager infoManager;
    private TreeManager treeManager;
    private WorldEditorManager worldEditorManager;

    // Internal \\

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.treeManager = get(TreeManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
    }

    @Override
    protected void awake() {
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_TREES, this::rebuildTree);
    }

    // Live Edit \\

    private void rebuildTree(InfoEntryStruct infoEntryStruct) {
        try {
            treeManager.rebuildSpecies(infoEntryStruct.getEntryName(), infoEntryStruct.getArpg());
            worldEditorManager.setStatusMessage(
                    WorldEditorSetting.WORLD_EDITOR_MESSAGE_TREE_LIVE + infoEntryStruct.getEntryName());
        } catch (InternalException e) {
            errorLog(e.getMessage());
            worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_TREE_REFUSED + e.getMessage());
        }
    }
}

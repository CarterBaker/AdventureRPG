package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldPlacementEditStruct;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorldPlacementHistoryBranch extends BranchPackage {

    /*
     * Undo and redo for what is placed by hand on the open world. Changes
     * made in one frame, such as deleting a whole selection, are one step,
     * and a placement moved or turned again before it has rested a moment
     * stays in the step that began it, so a drag comes back in one. What a step
     * brings back is edited again by the planner that designs it. Opening
     * another world or reloading the placements starts the history afresh.
     */

    // Internal
    private WorldEditorManager worldEditorManager;
    private WorldPlacementBranch worldPlacementBranch;

    // History
    private WorldHandle historyWorldHandle;
    private ObjectArrayList<WorldPlacementEditStruct> undoEdits;
    private ObjectArrayList<WorldPlacementEditStruct> redoEdits;

    // Step
    private int step;
    private boolean stepOpen;
    private float restSeconds;

    // Internal \\

    @Override
    protected void create() {

        // History
        this.undoEdits = new ObjectArrayList<>();
        this.redoEdits = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.worldEditorManager = get(WorldEditorManager.class);
        this.worldPlacementBranch = get(WorldPlacementBranch.class);
    }

    @Override
    protected void update() {

        this.stepOpen = false;
        this.restSeconds += internal.getDeltaTime();
    }

    // History \\

    void record(
            WorldHandle worldHandle,
            WorldPlacementStruct removedWorldPlacementStruct,
            WorldPlacementStruct addedWorldPlacementStruct) {

        followWorld(worldHandle);
        redoEdits.clear();

        boolean joined = restSeconds < WorldEditorSetting.WORLD_PLACEMENT_HISTORY_REST_SECONDS
                && join(removedWorldPlacementStruct, addedWorldPlacementStruct);

        this.restSeconds = 0f;

        if (joined)
            return;

        if (!stepOpen)
            step++;

        this.stepOpen = true;
        undoEdits.add(new WorldPlacementEditStruct(removedWorldPlacementStruct, addedWorldPlacementStruct, step));
        trim();
    }

    private boolean join(
            WorldPlacementStruct removedWorldPlacementStruct,
            WorldPlacementStruct addedWorldPlacementStruct) {

        if (removedWorldPlacementStruct == null || addedWorldPlacementStruct == null)
            return false;

        for (int i = undoEdits.size() - 1; i >= 0 && undoEdits.get(i).getStep() == step; i--) {

            WorldPlacementEditStruct worldPlacementEditStruct = undoEdits.get(i);

            if (worldPlacementEditStruct.getRemoved() == null
                    || worldPlacementEditStruct.getAdded() != removedWorldPlacementStruct)
                continue;

            worldPlacementEditStruct.setAdded(addedWorldPlacementStruct);
            return true;
        }

        return false;
    }

    private void trim() {

        int count = 0;

        while (step - undoEdits.get(count).getStep() >= WorldEditorSetting.WORLD_PLACEMENT_HISTORY_MAX_STEPS)
            count++;

        undoEdits.removeElements(0, count);
    }

    boolean undo(WorldHandle worldHandle) {
        return stepBack(worldHandle, undoEdits, redoEdits, true);
    }

    boolean redo(WorldHandle worldHandle) {
        return stepBack(worldHandle, redoEdits, undoEdits, false);
    }

    private boolean stepBack(
            WorldHandle worldHandle,
            ObjectArrayList<WorldPlacementEditStruct> fromEdits,
            ObjectArrayList<WorldPlacementEditStruct> toEdits,
            boolean back) {

        followWorld(worldHandle);

        if (fromEdits.isEmpty())
            return false;

        int steppedStep = fromEdits.top().getStep();
        WorldPlacementStruct restoredWorldPlacementStruct = null;

        this.restSeconds = WorldEditorSetting.WORLD_PLACEMENT_HISTORY_REST_SECONDS;

        while (!fromEdits.isEmpty() && fromEdits.top().getStep() == steppedStep) {

            WorldPlacementEditStruct worldPlacementEditStruct = fromEdits.pop();

            restoredWorldPlacementStruct =
                    back ? worldPlacementEditStruct.getRemoved() : worldPlacementEditStruct.getAdded();

            if (!worldPlacementBranch.swap(
                    worldHandle,
                    back ? worldPlacementEditStruct.getAdded() : worldPlacementEditStruct.getRemoved(),
                    restoredWorldPlacementStruct)) {
                clear();
                return false;
            }

            toEdits.push(worldPlacementEditStruct);
        }

        if (restoredWorldPlacementStruct != null)
            worldEditorManager.editPlacement(restoredWorldPlacementStruct);

        return true;
    }

    private void followWorld(WorldHandle worldHandle) {

        if (worldHandle == historyWorldHandle)
            return;

        this.historyWorldHandle = worldHandle;
        clear();
    }

    void clear() {

        undoEdits.clear();
        redoEdits.clear();
    }
}

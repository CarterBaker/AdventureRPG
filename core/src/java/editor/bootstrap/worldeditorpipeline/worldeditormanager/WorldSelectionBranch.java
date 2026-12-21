package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldImagePointStruct;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorMode;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorldSelectionBranch extends BranchPackage {

    /*
     * Keeps the hand placements the Select tool has picked, following the
     * editor's selection conventions: a click picks the placement nearest the
     * pointer alone, or clears the selection on nothing; Shift toggles one in
     * or out and a box adds what it holds; Ctrl takes one or a box's
     * contents out. Only the kinds of placement the mode places are picked,
     * so placing settlements never takes up a camera nor placing cameras a
     * settlement. The placement picked last is handed to the planner that
     * designs its kind to edit, and letting the selection go lets it go
     * there too. Everything selected moves together by the same number of
     * blocks, every move going through WorldPlacementBranch as the planners'
     * do, and is taken away together. Placements that no longer stand drop
     * out.
     */

    // Internal
    private WorldManager worldManager;
    private WorldEditorManager worldEditorManager;
    private WorldPlacementBranch worldPlacementBranch;

    // Selection
    private ObjectArrayList<WorldPlacementStruct> selected;
    private int shownPlacementRevision;

    // Point
    private WorldImagePointStruct worldImagePointStruct;

    // Internal \\

    @Override
    protected void create() {

        // Selection
        this.selected = new ObjectArrayList<>();
        this.shownPlacementRevision = EngineSetting.INDEX_NOT_FOUND;

        // Point
        this.worldImagePointStruct = new WorldImagePointStruct();
    }

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.worldPlacementBranch = get(WorldPlacementBranch.class);
    }

    // Sync \\

    void sync(WorldHandle worldHandle) {

        int placementRevision = worldManager.getPlacementRevision();

        if (placementRevision == shownPlacementRevision)
            return;

        this.shownPlacementRevision = placementRevision;

        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);

        for (int i = selected.size() - 1; i >= 0; i--)
            if (!stands(placements, selected.get(i)))
                selected.remove(i);
    }

    private boolean stands(WorldPlacementStruct[] placements, WorldPlacementStruct worldPlacementStruct) {

        for (int i = 0; i < placements.length; i++)
            if (placements[i] == worldPlacementStruct)
                return true;

        return false;
    }

    // Pick \\

    WorldPlacementStruct findNear(WorldHandle worldHandle, double imageX, double imageY, double reachPixels) {

        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);
        WorldEditorMode mode = worldEditorManager.getMode();
        double nearestSq = reachPixels * reachPixels;
        WorldPlacementStruct nearestWorldPlacementStruct = null;

        for (int i = 0; i < placements.length; i++) {

            if (!mode.holds(placements[i].getKind()))
                continue;

            worldImagePointStruct.locateImage(worldHandle, placements[i].getWorldX(), placements[i].getWorldZ());

            double deltaX = worldImagePointStruct.imageDeltaX(worldHandle, worldImagePointStruct.getImageX(), imageX);
            double deltaY = worldImagePointStruct.imageDeltaY(worldHandle, worldImagePointStruct.getImageY(), imageY);
            double distanceSq = deltaX * deltaX + deltaY * deltaY;

            if (distanceSq > nearestSq)
                continue;

            nearestSq = distanceSq;
            nearestWorldPlacementStruct = placements[i];
        }

        return nearestWorldPlacementStruct;
    }

    // Selection \\

    void click(WorldPlacementStruct worldPlacementStruct, boolean add, boolean subtract) {

        if (worldPlacementStruct == null) {

            if (!add && !subtract)
                clear();

            return;
        }

        if (subtract) {
            deselect(worldPlacementStruct);
            return;
        }

        if (add && selected.contains(worldPlacementStruct)) {
            deselect(worldPlacementStruct);
            return;
        }

        if (!add)
            selected.clear();

        selected.add(worldPlacementStruct);
        worldEditorManager.editPlacement(worldPlacementStruct);
        describe();
    }

    void box(
            WorldHandle worldHandle,
            double minImageX,
            double minImageY,
            double maxImageX,
            double maxImageY,
            boolean add,
            boolean subtract) {

        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);
        WorldEditorMode mode = worldEditorManager.getMode();

        if (!add && !subtract)
            selected.clear();

        for (int i = 0; i < placements.length; i++) {

            if (!mode.holds(placements[i].getKind()))
                continue;

            worldImagePointStruct.locateImage(worldHandle, placements[i].getWorldX(), placements[i].getWorldZ());

            double pixelX = worldImagePointStruct.getImageX();
            double pixelY = worldImagePointStruct.getImageY();

            if (pixelX < minImageX || pixelX > maxImageX || pixelY < minImageY || pixelY > maxImageY)
                continue;

            if (subtract)
                selected.remove(placements[i]);
            else if (!selected.contains(placements[i]))
                selected.add(placements[i]);
        }

        if (selected.isEmpty())
            worldEditorManager.detachPlacement();

        describe();
    }

    private void deselect(WorldPlacementStruct worldPlacementStruct) {

        selected.remove(worldPlacementStruct);

        if (worldEditorManager.isPlacementEdited(worldPlacementStruct))
            worldEditorManager.detachPlacement();

        describe();
    }

    void clear() {

        if (selected.isEmpty())
            return;

        selected.clear();
        worldEditorManager.detachPlacement();
        describe();
    }

    // Edit \\

    void move(WorldHandle worldHandle, double deltaImageX, double deltaImageY) {

        String refusal = null;

        for (int i = 0; i < selected.size(); i++) {

            WorldPlacementStruct previousWorldPlacementStruct = selected.get(i);

            worldImagePointStruct.locateImage(
                    worldHandle, previousWorldPlacementStruct.getWorldX(), previousWorldPlacementStruct.getWorldZ());
            worldImagePointStruct.locateBlock(
                    worldHandle, worldImagePointStruct.getImageX() + deltaImageX,
                    worldImagePointStruct.getImageY() + deltaImageY);

            WorldPlacementStruct movedWorldPlacementStruct = previousWorldPlacementStruct.moveTo(
                    worldImagePointStruct.getBlockX(), worldImagePointStruct.getBlockZ());
            String moveRefusal =
                    worldPlacementBranch.replace(worldHandle, previousWorldPlacementStruct, movedWorldPlacementStruct);

            if (moveRefusal == null)
                selected.set(i, movedWorldPlacementStruct);
            else
                refusal = moveRefusal;
        }

        this.shownPlacementRevision = worldManager.getPlacementRevision();

        if (!selected.isEmpty())
            worldEditorManager.editPlacement(selected.get(selected.size() - 1));

        worldEditorManager.setStatusMessage(refusal != null ? refusal : WorldEditorSetting.WORLD_EDITOR_MESSAGE_MOVED);
    }

    void delete(WorldHandle worldHandle) {

        if (selected.isEmpty()) {
            worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_NOTHING_SELECTED);
            return;
        }

        int count = selected.size();

        worldEditorManager.detachPlacement();

        for (int i = 0; i < selected.size(); i++)
            worldPlacementBranch.remove(worldHandle, selected.get(i));

        selected.clear();
        worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_DELETED + count);
    }

    private void describe() {
        worldEditorManager.setStatusMessage(selected.size() + WorldEditorSetting.WORLD_EDITOR_MESSAGE_SELECTED);
    }

    // Accessible \\

    boolean isSelected(WorldPlacementStruct worldPlacementStruct) {
        return selected.contains(worldPlacementStruct);
    }
}

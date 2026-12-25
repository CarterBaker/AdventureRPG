package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.WorldPlacementArpgUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldImagePointStruct;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorMode;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorldPlacementBranch extends BranchPackage {

    /*
     * Hand-picks what stands where in the world, and is the one place a hand
     * placement is added, swapped or taken away. Place stands the design of
     * the planner the mode places for on the exact block column under the
     * pointer, or where it is dropped from the planner, and hands it back to
     * that planner to keep editing, and Erase takes away the placement of the
     * mode's kinds nearest the pointer. The planners' live changes to the
     * placements they edit, and every move of the Select tool's selection,
     * are swapped in here, and the placements they remove taken away.
     * A settlement cell holds one hand-placed settlement, so a second is
     * refused. Every change goes to WorldManager at once and restreams the
     * map and the preview terrain it can reach, since a settlement's roads
     * run out to its neighbours; a camera stands nothing up, so changing one
     * restreams nothing. Each is handed to WorldPlacementHistoryBranch, which
     * swaps it back here on undo. Placements are saved into and reloaded from
     * the world's companion file alongside the world image, through the
     * world's content in InfoManager, so they are checked as every other save
     * is and the Info Panel shows them.
     */

    // Internal
    private InfoManager infoManager;
    private WorldManager worldManager;
    private SettlementManager settlementManager;
    private WorldEditorManager worldEditorManager;
    private WorldPlacementHistoryBranch worldPlacementHistoryBranch;

    // Point
    private WorldImagePointStruct worldImagePointStruct;

    // Internal \\

    @Override
    protected void create() {

        // Point
        this.worldImagePointStruct = new WorldImagePointStruct();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.worldManager = get(WorldManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.worldPlacementHistoryBranch = get(WorldPlacementHistoryBranch.class);
    }

    // Placement \\

    void place(WorldHandle worldHandle, double imageX, double imageY) {

        worldImagePointStruct.locateBlock(worldHandle, imageX, imageY);

        WorldPlacementStruct worldPlacementStruct = worldEditorManager.createDesign(
                worldImagePointStruct.getBlockX(), worldImagePointStruct.getBlockZ());

        if (worldPlacementStruct == null) {
            worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_STATUS_NO_PLACEABLE);
            return;
        }

        String refusal = findRefusal(worldHandle, worldPlacementStruct, null);

        if (refusal != null) {
            worldEditorManager.setStatusMessage(refusal);
            return;
        }

        swap(worldHandle, null, worldPlacementStruct);
        worldPlacementHistoryBranch.record(worldHandle, null, worldPlacementStruct);
        worldEditorManager.editPlacement(worldPlacementStruct);
        worldEditorManager.setStatusMessage(
                WorldEditorSetting.WORLD_EDITOR_MESSAGE_PLACED + worldPlacementStruct.getName());
    }

    void clear(WorldHandle worldHandle, double imageX, double imageY) {

        WorldPlacementStruct nearestWorldPlacementStruct = worldEditorManager.findPlacementNear(
                imageX, imageY,
                WorldEditorSetting.WORLD_EDITOR_CLEAR_RADIUS_BLOCKS / worldHandle.getBlocksPerPixel());

        if (nearestWorldPlacementStruct == null) {
            worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_NOTHING_NEAR);
            return;
        }

        remove(worldHandle, nearestWorldPlacementStruct);
    }

    String remove(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {

        if (!swap(worldHandle, worldPlacementStruct, null))
            return WorldEditorSetting.WORLD_EDITOR_MESSAGE_PLACEMENT_GONE;

        worldPlacementHistoryBranch.record(worldHandle, worldPlacementStruct, null);
        worldEditorManager.setStatusMessage(
                WorldEditorSetting.WORLD_EDITOR_MESSAGE_CLEARED + worldPlacementStruct.getName());

        return null;
    }

    String replace(
            WorldHandle worldHandle,
            WorldPlacementStruct previousWorldPlacementStruct,
            WorldPlacementStruct replacementWorldPlacementStruct) {

        String refusal = findRefusal(worldHandle, replacementWorldPlacementStruct, previousWorldPlacementStruct);

        if (refusal != null)
            return refusal;

        if (!swap(worldHandle, previousWorldPlacementStruct, replacementWorldPlacementStruct))
            return WorldEditorSetting.WORLD_EDITOR_MESSAGE_PLACEMENT_GONE;

        worldPlacementHistoryBranch.record(worldHandle, previousWorldPlacementStruct, replacementWorldPlacementStruct);

        return null;
    }

    boolean swap(
            WorldHandle worldHandle,
            WorldPlacementStruct removedWorldPlacementStruct,
            WorldPlacementStruct addedWorldPlacementStruct) {

        if (removedWorldPlacementStruct == null)
            worldManager.addPlacement(worldHandle, addedWorldPlacementStruct);
        else if (addedWorldPlacementStruct == null) {
            if (!worldManager.removePlacement(worldHandle, removedWorldPlacementStruct))
                return false;
        } else if (!worldManager.replacePlacement(worldHandle, removedWorldPlacementStruct, addedWorldPlacementStruct))
            return false;

        if (removedWorldPlacementStruct != null)
            restream(worldHandle, removedWorldPlacementStruct);

        if (addedWorldPlacementStruct != null
                && !standsOnSameColumn(removedWorldPlacementStruct, addedWorldPlacementStruct))
            restream(worldHandle, addedWorldPlacementStruct);

        return true;
    }

    private boolean standsOnSameColumn(
            WorldPlacementStruct firstWorldPlacementStruct,
            WorldPlacementStruct secondWorldPlacementStruct) {
        return firstWorldPlacementStruct != null
                && firstWorldPlacementStruct.getWorldX() == secondWorldPlacementStruct.getWorldX()
                && firstWorldPlacementStruct.getWorldZ() == secondWorldPlacementStruct.getWorldZ();
    }

    private String findRefusal(
            WorldHandle worldHandle,
            WorldPlacementStruct worldPlacementStruct,
            WorldPlacementStruct ignoredWorldPlacementStruct) {

        if (!WorldWrapUtility.holdsBlock(
                worldHandle, worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ()))
            return WorldEditorSetting.WORLD_EDITOR_MESSAGE_OFF_WORLD;

        if (worldPlacementStruct.getKind() != WorldPlacementKind.SETTLEMENT)
            return null;

        WorldPlacementStruct holderWorldPlacementStruct = settlementManager.findPlacedSettlement(
                worldHandle, worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ());

        return holderWorldPlacementStruct == null || holderWorldPlacementStruct == ignoredWorldPlacementStruct
                ? null
                : WorldEditorSetting.WORLD_EDITOR_MESSAGE_CELL_HELD + holderWorldPlacementStruct.getName();
    }

    private void restream(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {

        if (!worldPlacementStruct.getKind().isGenerated())
            return;

        int reach = WorldEditorSetting.WORLD_EDITOR_PLACEMENT_REACH_PIXELS;
        int pixelX = toPixelX(worldHandle, worldPlacementStruct);
        int pixelY = toPixelY(worldHandle, worldPlacementStruct);

        worldEditorManager.restreamPixels(
                worldHandle, pixelX - reach, pixelY - reach, pixelX + reach, pixelY + reach);
    }

    // Pixel \\

    void collectInPixel(
            WorldHandle worldHandle,
            WorldEditorMode mode,
            int pixelX,
            int pixelY,
            ObjectArrayList<WorldPlacementStruct> output) {

        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);

        output.clear();

        for (int i = 0; i < placements.length; i++)
            if (mode.holds(placements[i].getKind())
                    && toPixelX(worldHandle, placements[i]) == pixelX
                    && toPixelY(worldHandle, placements[i]) == pixelY)
                output.add(placements[i]);
    }

    int toPixelX(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {

        worldImagePointStruct.locateImage(
                worldHandle, worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ());

        return (int) Math.floor(worldImagePointStruct.getImageX());
    }

    int toPixelY(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {

        worldImagePointStruct.locateImage(
                worldHandle, worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ());

        return (int) Math.floor(worldImagePointStruct.getImageY());
    }

    long toBlockX(WorldHandle worldHandle, double imageX, double imageY) {

        worldImagePointStruct.locateBlock(worldHandle, imageX, imageY);

        return worldImagePointStruct.getBlockX();
    }

    long toBlockZ(WorldHandle worldHandle, double imageX, double imageY) {

        worldImagePointStruct.locateBlock(worldHandle, imageX, imageY);

        return worldImagePointStruct.getBlockZ();
    }

    // Disk \\

    boolean save(WorldHandle worldHandle) {

        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);

        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_PLANETS,
                worldHandle.getWorldName(),
                worldHandle.getWorldName(),
                worldArpg -> WorldPlacementArpgUtility.writePlacements(worldArpg, placements));

        return infoManager.saveDocument(InfoSetting.INFO_SCHEMA_PLANETS, worldHandle.getWorldName());
    }

    String getSaveRefusal() {
        return infoManager.getRefusal();
    }

    boolean reload(WorldHandle worldHandle) {

        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_PLANETS, worldHandle.getWorldName());

        if (!worldManager.reloadPlacements(worldHandle))
            return false;

        worldPlacementHistoryBranch.clear();
        worldEditorManager.restreamWorld(worldHandle);

        return true;
    }
}
